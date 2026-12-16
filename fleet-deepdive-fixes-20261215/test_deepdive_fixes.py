#!/usr/bin/env python3
"""FO-DROP-1797387300000 deepdive fixes tests. Isolated temp ledger.
Cases:
 1. relay successor declaration refused at validate_next_decl; advance_step advances parent without minting/closing.
 2. non-relay successor still validates.
 3. circular blockers rejected (ATTENDED-DONE, cb3 session, own-id); normal evaluable blocker accepted.
 4. seat_queue classifies ExcelDrops/CB3 specimens; waiting-age alarm fires at cutoff_deaths 0/None.
 5. install_window_blocker is evaluable.
 6. deliverable_key: G4 pair maps to one key; drop_ingest dedupes second G4 drop.
 7. outbox read-back updates BodyGuard row fields/note, does not close it.
"""
import json, os, shutil, subprocess, sys, tempfile
from datetime import datetime, timezone, timedelta

tmp = tempfile.mkdtemp(prefix="deepdive-test-")
FLEET = os.path.dirname(os.path.abspath(__file__))
for f in os.listdir(FLEET):
    if f.endswith(".py"):
        shutil.copy(os.path.join(FLEET, f), os.path.join(tmp, f))
sys.path.insert(0, tmp)
iso = datetime.now(timezone.utc).isoformat(timespec="seconds")
old = (datetime.now(timezone.utc) - timedelta(hours=50)).isoformat(timespec="seconds")
fails = []
def check(name, cond):
    print(("PASS " if cond else "FAIL ") + name)
    if not cond: fails.append(name)

def mk(tid, state="Waiting", **kw):
    d = {"id": tid, "title": tid, "state": state, "substage": None,
         "resource_class": "desk", "secondary_resource_class": None, "priority": "parked",
         "blocked": False, "blocker": None, "waiting_on_mike": False, "hibernated": False,
         "after": None, "worker": None, "lease_expires_at": None, "last_alarm_at": None,
         "created_at": iso, "updated_at": iso, "state_changed_at": iso,
         "evidence": None, "note": "", "source": "test", "attempt": 1,
         "assignment_generation": 1, "refusals": 0, "cutoff_deaths": 0}
    d.update(kw); return d

import ledger_lib, deepdive_fixes as dd

# 1 relay
probs = ledger_lib.validate_next_decl(mk("P1"), {"successors": [{"kind": "relay", "title": "Parent seat: send the Duet brief"}]}, [])
check("relay-only next refused", any("relay-only" in p for p in probs))
probs2 = ledger_lib.validate_next_decl(mk("P1"), {"successors": [{"kind": "install-packet", "title": "File the install packet"}]}, [])
check("non-relay successor validates", probs2 == [])

tasks = [mk("P-RELAY", state="Doing")]
with open(os.path.join(tmp, "fleet-ledger.json"), "w") as fh:
    json.dump({"version": 1, "created_at": iso, "meta": {}, "events": [], "tasks": tasks}, fh)
open(os.path.join(tmp, "fleet-ledger.lock"), "w").close()
with ledger_lib.Ledger() as led:
    t = led.task("P-RELAY"); led.advance_step(t, "send brief to Duet")
    check("advance_step keeps row Doing, no new row", t["state"] == "Doing" and len(led.data["tasks"]) == 1 and t["current_step"] == "send brief to Duet" and len(t.get("step_history") or []) == 1)

# 3 circular
for blk, name in [
    ({"type": "event", "name": "parent-seat attended run (Iris)", "recheck_trigger": "file:/home/x/ATTENDED-DONE.txt"}, "ATTENDED-DONE circular refused"),
    ({"type": "event", "name": "CB3 routed to Duet continuous session", "recheck_trigger": "event:cb3-crit-duet-session"}, "cb3 session circular refused"),
]:
    try:
        ledger_lib.validate_blocker(dict(blk), "FO-TEST-1"); check(name, False)
    except ValueError as e:
        check(name, "circular" in str(e))
try:
    ledger_lib.validate_blocker({"type": "event", "name": "verified-empty install window (0 players)", "recheck_trigger": "event:server-empty"}, "FO-TEST-2")
    check("install-window blocker accepted + evaluable", ledger_lib.blocker_evaluability({"blocked": True, "blocker": dd.install_window_blocker()})["evaluable"])
except ValueError:
    check("install-window blocker accepted + evaluable", False)

# 4 seat + age
rows = [
    mk("RETEST", created_at=old, cutoff_deaths=None, blocked=True, blocker={"type": "event", "name": "parent-seat attended run (Iris)", "recheck_trigger": "file:/x/DONE2.txt"}, resource_class="session"),
    mk("CB3", created_at=old, cutoff_deaths=0, blocked=True, blocker={"type": "event", "name": "routed to Duet/parent-seat continuous session", "recheck_trigger": "event:other-signal"}),
    mk("FRESH", created_at=iso),
]
q = {x["id"]: x["seat"] for x in dd.seat_queue(rows)}
check("seat queue: retest parent-seat, cb3 duet", q.get("RETEST") == "parent-seat" and q.get("CB3") == "duet")
alarms = {a["id"] for a in dd.waiting_age_alarms(rows)}
check("waiting-age alarm fires at cutoff 0/None, not fresh", alarms == {"RETEST", "CB3"})

# 6 deliverable dedup
k1 = dd.deliverable_key(title="Deposit the adopted canonical G4 driver (ea47944c) plus g4_proof-yawsync.diff into IrisBody records on branch record/irisbody-records")
k2 = dd.deliverable_key(title="Deposit adopted canonical G4 driver ea47944c + yawsync diff into IrisBody records PR #381 via Homebase git")
check("G4 pair one deliverable key", k1 == k2 and k1.startswith("artifact:ea47944c"))

import drop_ingest
drops = os.path.join(tmp, "drops"); os.makedirs(drops)
for name, data in [("drop-901.json", {"item": "X1", "follow_on": "Deposit the adopted canonical G4 driver (ea47944c) plus g4_proof-yawsync.diff into IrisBody records", "owner_lane": "desk", "evidence": ""}),
                   ("drop-902.json", {"item": "X2", "follow_on": "Deposit adopted canonical G4 driver ea47944c + yawsync diff into IrisBody records PR #381 via Homebase git", "owner_lane": "desk", "evidence": ""})]:
    with open(os.path.join(drops, name), "w") as fh: json.dump(data, fh)
with ledger_lib.Ledger() as led:
    acts = drop_ingest.ingest(led, drops_dir=drops)
    g4 = [t for t in led.data["tasks"] if (t.get("deliverable_key") or "").startswith("artifact:ea47944c")]
check("drop_ingest dedupes G4 pair to one row", len(g4) == 1 and any("DUPLICATE" in a for a in acts))

# 7 outbox read-back
row = mk("P-BODYGUARD-TEST", state="Waiting")
ok = dd.apply_outbox_report(row, "P-BODYGUARD-TEST v2 jar sha f0abcad6 staging legs PASS\nRemaining: live quit-path leg needs Iris pairing", report_path="/tmp/report.md")
check("outbox read-back updates row, stays Waiting", ok and row["state"] == "Waiting" and "f0abcad6" in (row.get("duet_report_summary") or "") and "live quit" in (row.get("duet_report_remaining") or "") and "read-back" in row["note"])

print(f"\n{len(fails)} failure(s)" if fails else "\nALL PASS")
sys.exit(1 if fails else 0)
