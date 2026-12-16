#!/usr/bin/env python3
"""deepdive_fixes.py — BRIEF-DEEPDIVE-001 ranked fixes (FO-DROP-1797387300000, Dec 15, 2026).

Implements the three structural fixes from FINDINGS-FROM-DUET.md:
1. RELAY/SUCCESSOR: 'send brief', 'hand off', 'escalate', 're-file' are
   state transitions on the parent row, not new rows. A relay-only
   `next` declaration is refused at Done time (validate_next_decl in
   ledger_lib calls is_relay_transition); the caller advances the
   parent via Ledger.advance_step() instead. A row closes terminally
   only with a deliverable (existing evidence gate) + terminal/non-relay
   next declaration.
2. SEAT-SESSION SCHEDULER + AGING: seat_queue() classifies rows whose
   blocker/work needs a parent-seat or Duet attended session into an
   explicit queue (stamped seat_queue='parent-seat'|'duet').
   waiting_age_alarms() returns Waiting rows older than 24h regardless
   of cutoff_deaths (incl. 0/None). circular_blocker_reason() rejects
   blockers whose recheck can only fire after the row itself completes
   (own id in trigger, ATTENDED-DONE.txt own-output file, or an
   event:<...-session> trigger that IS the session the row requests).
   install_window_blocker() models 'verified-empty install window' as
   an evaluable event blocker (event:server-empty signal).
3. DEDUP + READ-BACK: deliverable_key() keys a row/drop on its actual
   deliverable (artifact hash, PR number, diff/jar filename, else
   normalized core title) — the G4 pair (ea47944c, titles differing by
   'PR #381' wording) maps to ONE key. drop_ingest dedupes on it.
   apply_outbox_report() reflects a Duet outbox report into the matching
   ledger row (note + duet_report_* fields + remaining-leg note).
Pure helpers here; ledger_lib / drop_ingest / picker wire them in.
"""
import re
from datetime import datetime, timezone

RELAY_PREFIXES = (
    "send brief", "send the duet brief", "send duet brief", "hand off",
    "handoff", "hand-off", "escalate", "escalated", "re-file", "refile",
    "re file", "parent seat: send", "parent seat sends", "relay",
)
RELAY_KINDS = {"relay", "handoff", "hand-off", "escalation", "escalate",
               "send-brief", "re-file", "refile", "triage-relay"}

def _norm(s):
    return re.sub(r"\s+", " ", str(s or "")).strip().lower()

def is_relay_transition(kind=None, title=None):
    k = _norm(kind).replace("_", "-")
    if k in RELAY_KINDS:
        return True
    t = _norm(title)
    # strip leading markers like "duet handoff:" / "escalated after 3 cutoffs —"
    t2 = re.sub(r"^(duet\s+)?", "", t)
    if any(t2.startswith(p) for p in RELAY_PREFIXES):
        return True
    if t.startswith("parent seat: send") or t.startswith("parent seat sends"):
        return True
    if "duet handoff" in t[:40]:
        return True
    return False

def deliverable_key(title=None, note=None, source=None, explicit=None):
    """Normalized deliverable identity. Priority: explicit key >
    artifact hash (7-40 hex) > PR number > diff/jar filename >
    normalized core title (relay prefixes and PR phrasing stripped)."""
    if explicit and str(explicit).strip():
        return "explicit:" + _norm(explicit)
    blob = " ".join(str(x or "") for x in (title, note, source))
    low = blob.lower()
    hashes = re.findall(r"\b[0-9a-f]{7,40}\b", low)
    # prefer a hash that looks like a commit/artifact id (len>=7, has digit+letter or len>=8)
    art = None
    for h in hashes:
        if len(h) >= 7 and any(c.isalpha() for c in h) and any(c.isdigit() for c in h):
            art = h; break
    files = re.findall(r"[\w./-]+\.(?:diff|jar|zip)\b", low)
    prs = re.findall(r"pr\s*#?\s*(\d+)", low)
    if art:
        # repo/context token: first distinctive word cluster — use known contexts
        ctx = ""
        for token in ("irisbody", "g4", "bodyguard", "exceldrops"):
            if token in low:
                ctx = token; break
        return f"artifact:{art}" + (f":{ctx}" if ctx else "")
    if files:
        return "file:" + sorted(files)[0].split("/")[-1]
    if prs and not art:
        # PR alone is weak; combine with title core
        pass
    core = _norm(title)
    for p in RELAY_PREFIXES:
        if core.startswith(p):
            core = core[len(p):].strip(" :—-")
    core = re.sub(r"\b(via|through)\s+pr\s*#?\d+.*$", "", core)
    core = re.sub(r"\bpr\s*#?\d+\b", "", core)
    core = re.sub(r"[^a-z0-9 ]+", " ", core)
    core = re.sub(r"\s+", " ", core).strip()
    return "title:" + core[:120]

def circular_blocker_reason(blocker, task_id=None, title=None):
    """Return a reason string if the blocker is circular (its recheck
    can only fire as a result of this row's own completion), else None.
    Specimens: file:.../ATTENDED-DONE.txt (ExcelDrops retest);
    event:cb3-crit-duet-session (CB3 — trigger IS the requested session);
    any trigger naming the row's own id."""
    if not isinstance(blocker, dict):
        return None
    trig = str(blocker.get("recheck_trigger") or "").strip()
    unblock = str(blocker.get("unblock_file") or "").strip()
    name = _norm(blocker.get("name"))
    for cand, label in ((trig, "recheck_trigger"), (unblock, "unblock_file")):
        if not cand:
            continue
        if task_id and task_id in cand:
            return f"{label} {cand!r} names the row's own id {task_id} — circular: it fires only when this row completes"
        base = cand.rsplit("/", 1)[-1].lower()
        if base in ("attended-done.txt", "attended_done.txt"):
            return f"{label} {cand!r} is the row's own attended-run output file — circular: it exists only after the blocked work is done"
        if cand.startswith("event:"):
            ev = cand[len("event:"):].strip().lower()
            if (ev.endswith("-duet-session") or ev.endswith("-session")) and ("session" in name or "session" in _norm(title)):
                return f"recheck_trigger {cand!r} is the attended session this row itself requests — circular: the session is the work, not an external trigger"
    return None

def is_seat_session_row(task):
    """'parent-seat' | 'duet' | None — rows whose real work/blocker is an
    attended parent-seat or Duet session, not a fleet-worker pick."""
    blob = _norm(" ".join(str((task.get("blocker") or {}).get(k) or "") if isinstance(task.get("blocker"), dict) else "" for k in ("name", "recheck_trigger")))
    title = _norm(task.get("title"))
    hay = blob + " " + title
    if task.get("state") not in ("Waiting", "Doing"):
        return None
    if "duet" in hay and ("session" in hay or "parent-seat" in hay or "parent seat" in hay):
        return "duet"
    if "parent-seat" in hay or "parent seat" in hay or "attended" in hay:
        return "parent-seat"
    if task.get("resource_class") == "session" and isinstance(task.get("blocker"), dict) and task.get("blocker"):
        return "parent-seat"
    return None

def seat_queue(tasks):
    """Explicit seat queue: [{id, seat, age_hours}] for seat-session rows."""
    out = []
    now = datetime.now(timezone.utc)
    for t in tasks or []:
        seat = is_seat_session_row(t)
        if not seat:
            continue
        age = None
        try:
            from ledger_lib import parse_iso
            c = parse_iso(t.get("created_at"))
            if c: age = round((now - c).total_seconds()/3600.0, 1)
        except Exception:
            pass
        out.append({"id": t.get("id"), "seat": seat, "age_hours": age})
    return out

WAITING_AGE_ALARM_H = 24.0

def waiting_age_alarms(tasks, now=None, threshold_h=WAITING_AGE_ALARM_H):
    """Waiting rows older than threshold_h — escalates EVEN at
    cutoff_deaths 0/None (the starved seat-session rows never increment
    cutoffs, so the cutoff alarm never saw them)."""
    now = now or datetime.now(timezone.utc)
    out = []
    try:
        from ledger_lib import parse_iso
    except Exception:
        return out
    for t in tasks or []:
        if t.get("state") != "Waiting":
            continue
        c = parse_iso(t.get("created_at")) or parse_iso(t.get("state_changed_at"))
        if not c:
            continue
        age_h = (now - c).total_seconds()/3600.0
        if age_h > threshold_h:
            out.append({"id": t.get("id"), "age_hours": round(age_h, 1),
                        "cutoff_deaths": t.get("cutoff_deaths"),
                        "seat": is_seat_session_row(t)})
    return out

def run_waiting_age(led, now=None):
    """Picker-cycle wiring: stamp seat_queue + waiting_age_escalated_at on
    aged Waiting rows (once per 24h per row) and return action lines.
    Mutates rows inside the caller's open Ledger transaction."""
    actions = []
    now = now or datetime.now(timezone.utc)
    try:
        from ledger_lib import parse_iso, now_iso
    except Exception:
        return actions
    queue = {q["id"]: q["seat"] for q in seat_queue(led.data.get("tasks", []))}
    for t in led.data.get("tasks", []):
        if t.get("id") in queue and t.get("seat_queue") != queue[t["id"]]:
            t["seat_queue"] = queue[t["id"]]
            led.log_event("seat-queue", t["id"], f"seat-session row queued for {queue[t['id']]} (deepdive fix 2)")
            actions.append(f"SEAT-QUEUE {t['id']} -> {queue[t['id']]}")
    for a in waiting_age_alarms(led.data.get("tasks", []), now=now):
        t = led.task(a["id"])
        if t is None:
            continue
        last = parse_iso(t.get("waiting_age_escalated_at"))
        if last and (now - last).total_seconds() < 24*3600:
            continue
        t["waiting_age_escalated_at"] = now_iso()
        t["waiting_age_hours"] = a["age_hours"]
        led.log_event("alarm", t["id"], f"WAITING-AGE ALARM: Waiting {a['age_hours']}h (>24h) cutoff_deaths={a['cutoff_deaths']} seat={a['seat']} — escalated independent of cutoffs (deepdive fix 2)")
        actions.append(f"WAITING-AGE-ALARM {t['id']} age={a['age_hours']}h cutoff_deaths={a['cutoff_deaths']} seat={a['seat']}")
    return actions

def install_window_blocker():
    """Model 'verified-empty install window' as a real blocker with an
    external, script-testable trigger (signal file dropped when player
    count is verified 0), instead of blocker=None dying at cutoff."""
    return {"type": "event", "name": "verified-empty install window (0 players)",
            "recheck_trigger": "event:server-empty"}

def apply_outbox_report(task, report_text, report_path=None, now=None):
    """Reflect a Duet outbox report into its ledger row. Returns True if
    applied. Sets duet_report_seen_at/summary, appends a read-back note,
    and records a remaining leg when the report names one (live/attended/
    seat). Does NOT close the row — closure still needs its deliverable."""
    if not isinstance(task, dict) or not report_text:
        return False
    if task.get("id") and task["id"] not in report_text and not report_path:
        return False
    from ledger_lib import now_iso
    task["duet_report_seen_at"] = now_iso()
    task["duet_report_path"] = report_path
    # summary: first PASS/sha-bearing line, else first non-empty line
    lines = [l.strip() for l in report_text.splitlines() if l.strip()]
    summary = next((l for l in lines if "PASS" in l or "sha" in l.lower()), lines[0] if lines else "")
    task["duet_report_summary"] = summary[:300]
    remaining = next((l for l in lines if any(k in l.lower() for k in ("remaining", "live leg", "live quit", "needs iris", "attended"))), None)
    if remaining:
        task["duet_report_remaining"] = remaining[:300]
    prev = str(task.get("note") or "")
    marker = f"[duet outbox read-back {task['duet_report_seen_at']}: {summary[:160]}]"
    if marker not in prev:
        task["note"] = (prev + " " + marker).strip()
    return True
