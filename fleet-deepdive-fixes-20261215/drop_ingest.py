#!/usr/bin/env python3
"""Follow-on drop ingest (Fable field report #6 repair — SYSFIX-DROP-INGEST-20261207).

Before Dec 6 restructure a relay hook consumed D228 drops from
~/hooks/state/followon-drops/. The restructure retired the relay and left
conversion to the parent seat by hand; a drop sat 71 min on Dec 7, 2026
(FIELD-REPORT-6). Fable verdict: structural. Repair (candidate c, as the net):
the PICKER — a script that already runs every cycle — ingests the drops
folder BEFORE picking, under the ledger lock:

- valid drop -> ONE Waiting ledger row (title from follow_on, origin=item,
  evidence path carried in source/note, drop_key/drop_origin/drop_file
  stamped on the row), then the file moves to processed-by-picker/.
- duplicate (same drop id already cited by a row, same drop_key, same
  origin+title, or follow_on prefix already in a row's title/note/source)
  -> NO new row; file still moves to processed-by-picker/.
- malformed drop (unparseable / missing item or follow_on) -> left in
  place, recorded in drop-ingest-state.json; exhaustion_check names it.
- class: owner_lane mapping (session/panel keywords, else desk default).
- priority: "parked" (lowest rank — auto-generated work starts low).
- chain depth: origin task that is itself drop-ingested adds depth;
  depth > 2 -> waiting_on_mike=True (Fable: chains deeper than two go to Mike).
No new hook, no dispatcher seat, no relay resurrection.
"""
import hashlib, json, os, re
from ledger_lib import now_iso

DROPS_DIR = os.path.expanduser("~/hooks/state/followon-drops")
PROCESSED_DIR = os.path.join(DROPS_DIR, "processed-by-picker")
STATE_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "drop-ingest-state.json")

def _norm(s): return re.sub(r"\s+", " ", (s or "")).strip().lower()
def drop_key(item, follow_on): return hashlib.sha256((item + "\n" + follow_on).encode()).hexdigest()[:16]

def _class_for(owner_lane, follow_on="", data=None):
    """Class of the FOLLOW-ON work (FO-DROP-1797298638091): explicit
    drop resource_class > follow_on content signals > owner_lane.
    Before this fix only owner_lane was consulted, so a drop filed by
    a desk lane carrying session work landed as a desk row."""
    try:
        from class_infer import derive_resource_class
        cls, _how = derive_resource_class(
            explicit=(data or {}).get("resource_class"),
            kind=(data or {}).get("kind"),
            title=follow_on, note=(data or {}).get("note"),
            owner_lane=owner_lane)
        return cls
    except Exception:
        o = _norm(owner_lane)
        if "session" in o: return "session"
        if "panel" in o: return "panel"
        return "desk"

def _deliverable_key_for(title, follow_on):
    try:
        from deepdive_fixes import deliverable_key
        return deliverable_key(title=title, note=follow_on)
    except Exception:
        return None

def _slug(text, n=40):
    s = re.sub(r"[^A-Za-z0-9]+", "-", text or "").strip("-").upper()
    return (s[:n].strip("-") or "ITEM")

def scan_drops(drops_dir=DROPS_DIR):
    """Return (valid, malformed): valid=[(path,data)], malformed=[{file,error}]."""
    valid, malformed = [], []
    if not os.path.isdir(drops_dir): return valid, malformed
    for name in sorted(os.listdir(drops_dir)):
        if not (name.startswith("drop-") and name.endswith(".json")): continue
        path = os.path.join(drops_dir, name)
        try:
            with open(path, encoding="utf-8") as fh: data = json.load(fh)
            if not isinstance(data, dict): raise ValueError("drop is not a JSON object")
            if not str(data.get("item") or "").strip(): raise ValueError("missing/empty item")
            if not str(data.get("follow_on") or "").strip(): raise ValueError("missing/empty follow_on")
            valid.append((path, data))
        except Exception as e:
            malformed.append({"file": name, "error": str(e)})
    return valid, malformed

def _is_duplicate(tasks, stem, key, item, title, follow_on):
    # DEEPDIVE FIX 3: dedup keyed on the DELIVERABLE (artifact hash /
    # diff / normalized core), not just title — the G4 pair
    # FO-DROP-1797376958568 + NX-FO-DROP-1797375225279-* had different
    # titles (one mentions PR #381) for the same ea47944c deliverable.
    try:
        from deepdive_fixes import deliverable_key as _dk
        _want = _dk(title=title, note=follow_on)
        for t in tasks:
            if t.get("state") in ("Waiting", "Doing"):
                _have = t.get("deliverable_key") or _dk(title=t.get("title"), note=t.get("note"), source=t.get("source"))
                if _want and _have == _want and _want.startswith(("artifact:", "file:", "explicit:")):
                    return t["id"]
    except Exception:
        pass
    prefix = _norm(follow_on)[:50]
    for t in tasks:
        blob = _norm(" ".join(str(t.get(k) or "") for k in ("source", "note", "title")))
        if stem and stem in blob: return t["id"]
        if t.get("drop_key") == key: return t["id"]
        if t.get("drop_origin") == item and t.get("title") == title: return t["id"]
        if prefix and len(prefix) >= 50 and prefix in blob and _norm(item)[:30] in blob: return t["id"]
        # FUZZY LIVE-ROW DEDUPE (FO-DROP-1797298638091): same follow-on
        # already live under a longer/shorter title (containment/core).
        if t.get("state") in ("Waiting", "Doing"):
            try:
                from class_infer import titles_match_fuzzy
                if titles_match_fuzzy(t.get("title"), title): return t["id"]
            except Exception:
                pass
    return None

def _depth(tasks, item):
    depth, seen = 1, set()
    cur = next((t for t in tasks if t["id"] == item), None)
    while cur is not None and cur.get("drop_origin") and cur["id"] not in seen:
        seen.add(cur["id"]); depth += 1
        cur = next((t for t in tasks if t["id"] == cur.get("drop_origin")), None)
    return depth

def ingest(led, now=None, drops_dir=None):
    """Run inside an open Ledger context. Returns action lines."""
    if drops_dir is None: drops_dir = DROPS_DIR
    actions = []
    valid, malformed = scan_drops(drops_dir)
    # record malformed for exhaustion_check (atomic, fleet-local state)
    try:
        tmp = STATE_PATH + ".tmp"
        with open(tmp, "w", encoding="utf-8") as fh:
            json.dump({"at": now_iso(), "malformed": malformed,
                       "pending_valid": [os.path.basename(p) for p, _ in valid]}, fh, indent=1)
        os.rename(tmp, STATE_PATH)
    except OSError: pass
    for m in malformed:
        actions.append(f"DROP-MALFORMED {m['file']} ({m['error']}) — left in place")
    processed_dir = os.path.join(drops_dir, "processed-by-picker")
    if valid:
        os.makedirs(processed_dir, exist_ok=True)
    for path, data in valid:
        name = os.path.basename(path); stem = name[:-5]
        item, follow_on = str(data["item"]).strip(), str(data["follow_on"]).strip()
        evidence = str(data.get("evidence") or "").strip()
        key = drop_key(item, follow_on)
        title = follow_on[:180]
        dup = _is_duplicate(led.data["tasks"], stem, key, item, title, follow_on)
        if dup:
            os.rename(path, os.path.join(processed_dir, name))
            actions.append(f"DROP-DUPLICATE {name} — already converted as {dup}; file moved to processed-by-picker/")
            continue
        depth = _depth(led.data["tasks"], item)
        task_id = f"FO-{stem.upper()}"
        if led.task(task_id) is not None: task_id = f"{task_id}-{key[:6].upper()}"
        row = {
            "id": task_id, "title": title, "state": "Waiting", "substage": None,
            "resource_class": _class_for(data.get("owner_lane"), follow_on, data), "secondary_resource_class": None,
            "priority": "parked", "blocked": False, "blocker": None,
            "waiting_on_mike": bool(depth > 2 and str(data.get("mike_question") or "").strip() and str(data.get("no_doctrine_reason") or "").strip()), "hibernated": False, "after": None, "worker": None,
            "lease_expires_at": None, "last_alarm_at": None,
            "created_at": now_iso(), "updated_at": now_iso(), "state_changed_at": now_iso(),
            "evidence": None,
            "source": f"D228 drop {stem} ingested by picker (SYSFIX-DROP-INGEST-20261207); origin item: {item}; evidence: {evidence or 'none'}",
            "note": f"Follow-on from {item}: {follow_on}" + (f" Evidence: {evidence}" if evidence else ""),
            "drop_origin": item, "drop_key": key, "drop_file": name, "drop_depth": depth,
            # MINT-TIME DEDUPE (DUET-LEG-7): stamp the successor identity/key
            # at THIS mint too, so the Done --next mint path (ledger_lib
            # find_existing_successor, ledger-wide) can see this row and a
            # second mint of the same leg links it instead of minting an NX- twin.
            "successor_kind": "follow-on",
            "successor_identity": "kind-title:follow-on|" + _norm(title),
            "successor_key": f"{item}|kind-title:follow-on|" + _norm(title),
            "successor_title_norm": _norm(title),
            "deliverable_key": _deliverable_key_for(title, follow_on),
            "mike_question": (str(data.get("mike_question") or "").strip() or None) if depth > 2 else None,
            "no_doctrine_reason": (str(data.get("no_doctrine_reason") or "").strip() or None) if depth > 2 else None,
        }
        if depth > 2 and not row["waiting_on_mike"]:
            # WAITING_ON_MIKE FILING GATE: no exact question + no-doctrine
            # reason supplied -> NOT parked on Mike; filed decide-and-log.
            row["note"] += " [filing gate: depth>2 drop carried no gated Mike question/why-no-doctrine, so filed decide-and-log, not waiting_on_mike (SYSFIX-NO-DONE-WITHOUT-NEXT-20261208)]"
        led.data["tasks"].append(row)
        led.log_event("drop-ingest", task_id, f"picker ingested {name} (origin {item}, depth {depth})")
        os.rename(path, os.path.join(processed_dir, name))
        actions.append(f"DROP-INGESTED {name} -> {task_id} ({row['resource_class']}, parked, depth {depth}" + (", waiting-on-Mike: chain>2 + gated question" if row["waiting_on_mike"] else (", decide-and-log (filing gate)" if depth > 2 else "")) + ")")
    return actions
