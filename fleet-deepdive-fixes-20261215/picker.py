#!/usr/bin/env python3
"""WRV fleet picker + watch (Dec 6, 2026 restructure — plain script, no LLM).

Runs every cycle (invoked by the fleet-spawner cron as step 1 of each run, and runnable
by hand). Duties, in order:

WATCH
- Doing/awaiting-dispatch pick unspawned for >4 min (Fable round 2)
  -> back to Waiting with NO strike; its handoff pick is pruned.
- Doing/working task whose worker never sent a FIRST heartbeat within
  ~3 min of spawn (Fable #5)              -> back to Waiting + a strike.
- Doing task whose lease expired        -> FLAGGED only (liveness check
  by the dispatch agent decides release; Duet correction 1).
- Doing task with no state change 30 min -> stall alarm recorded (max 1/hr/task).
- Blocked task whose date blocker passed -> unblocked.
- Blocked task whose recheck is UNEVALUABLE (boolean blocker, free-text
  trigger) -> immediate BLOCKER-UNEVALUABLE alarm (throttled 1h), NO
  blocker_checked_at stamp; event:<name> blockers discharge via a
  signal file (ledger_lib signal), file:/date: triggers likewise.
- Blocked task whose unblock_file exists -> unblocked (file consumed).
- Blocked task with a NON-date, non-mike blocker held >72h (Fable #11)
  -> escalated to Mike (escalated_to_mike + waiting_on_mike; blocker
  kept). Mike-type / parked rows instead carry a review_at date
  (7d / 30d): passing it stamps a review-due alarm (max 1/day) and
  rolls the date forward. Non-blocked Waiting-on-Mike rows get the
  same review_at stamp. Date blockers are exempt (date = recheck).

PICK
- A Waiting task whose `after` dependency is not Done is never picked
  (Fable #1); a missing dependency alarms (max 1/hr/task) instead of passing.
- For every free resource slot (leases: session=1, panel=1, desk=4), pick the
  highest-priority unblocked Waiting task for that class and reserve it:
  state -> Doing with substage "awaiting-dispatch" and a 10-minute dispatch
  lease, and append the pick to handoff.json for the dispatch agent.
- DUAL-RESOURCE TASKS (Fable #13): a task may carry a
  `secondary_resource_class` alongside its primary `resource_class`
  (e.g. panel+session: install, then in-game test in the same lease).
  The picker grants BOTH leases together or NEITHER, atomically under
  the ledger lock: if any class the task needs is full, the task is
  skipped this cycle with NO slot reserved for it (no partial grant,
  no deadlock where it holds one slot while waiting for the other),
  and lower-priority tasks that fit the remaining slots are still
  considered. A Doing dual task counts against BOTH class caps.
- RETRY FLAG (Fable #8): every pick increments the task's persistent
  `attempt` counter (under the ledger lock, so it survives re-dispatch) and
  the handoff pick carries `attempt`, `is_retry` (attempt > 1), the task's
  pre-pick `prior_note`, and `prior_worker`. A retry worker starts BLIND
  unless told what the previous attempt already applied — the dispatch
  agent's brief template turns is_retry into a mandatory
  inspect-applied-state-first step (see the fleet-spawner cron body).
- ACCEPTANCE-TIMING GATE (SYSFIX-ACCEPTANCE-COMMAND-TIMED-20261208,
  Fable rule, Binder escalation Dec 8, 2026): a BUILD row — resource
  class desk or session (primary or secondary) whose note declares an
  acceptance command ("Acceptance command ...: <cmd>") — is pickable
  ONLY when its note also carries a recorded timing for THAT command
  in that tree, a line of the form
  "acceptance timed: <cmd> = <result> in <Ns> on <YYYY-MM-DD>".
  Nothing sizes a row before dispatch: the parent seat runs the
  command once at filing time (Step 0 pattern) and records the timing.
  An untimed build row stays Waiting; the picker logs a REFUSED-style
  event naming the missing timing ONCE per row per untimed episode
  (flag `acceptance_timing_refused_at`, counted in
  `acceptance_timing_refusals`) — counted, never silent, never spammed.
  Non-build rows (no declared acceptance command, or no desk/session
  class) are unaffected.
- Pick order: P1 (player help) -> system (system/workflow fixes) -> oldest,
  with the Fable #3 session-slot amendment (see pick_sort_key): within one
  priority, session tasks carrying a duration estimate go shortest-first,
  session tasks waiting >= SESSION_AGE_CAP_MIN (120 min) are promoted
  ahead of that ordering oldest-first (the anti-starvation age cap), and
  unestimated session tasks keep FIFO. Estimates are captured at close-out
  (ledger_lib mark_done: actual_duration_min + estimate-vs-actual pair).

Invariant it enforces: a free slot and an unblocked Waiting task for that
class never coexist beyond one picker cycle.

Output: prints one line per action taken; appends pick/alarm lines to the
goal activity feed. Exit 0 always unless the ledger is unreadable (exit 2).
"""
import json
import os
import re
import sys
from datetime import datetime, timedelta, timezone

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ledger_lib import FLEET_DIR, LEASE_CAPS, PICK_EXPIRY_MIN, PRIORITY_RANK, SESSION_AGE_CAP_MIN, Ledger, dependency_status, evaluate_blocker, first_heartbeat_overdue, now_iso, progress_renewal_live, slots, valid_estimate, valid_resource_classes, validate_resource_classes, blocker_age_info, blocker_since, review_period_days

HANDOFF_PATH = os.path.join(FLEET_DIR, "handoff.json")
FEED_PATH = os.path.join(
    os.path.dirname(FLEET_DIR), "activity-feed-2026-12-06.log"
)
STALL_MIN = 30
DISPATCH_LEASE_MIN = 10
WORK_LEASE_MIN = 120


def pick_sort_key(t, now):
    """Pick order (Fable #3 amendment to the original priority->oldest rule).

    Returns a tuple (priority_rank, bucket, value, created_at):
    - Priority ALWAYS dominates: P1 -> system -> normal -> parked, exactly
      as before; estimates never reorder across priorities.
    - SESSION-slot tasks (primary or secondary class == session):
      * bucket 0 — AGE CAP: waiting >= SESSION_AGE_CAP_MIN minutes.
        Capped tasks sort purely by created_at (oldest first) ahead of
        every estimated ordering, so no session task can starve: once it
        hits the cap, only older capped tasks and higher priorities can
        precede it, and both sets only shrink.
      * bucket 1 — SHORTEST-FIRST: tasks carrying a valid estimate_min,
        ordered by estimate ascending (Fable's 27.5 vs 47.5 min example).
      * bucket 2 — NO ESTIMATE: plain FIFO by created_at. An unestimated
        task never jumps an estimated one; the age cap still rescues it.
    - Non-session tasks: bucket 2, value 0, created_at — plain FIFO within
      their priority, unchanged among themselves. Sharing bucket 2 with
      unestimated session tasks (instead of sitting ahead of them) is
      load-bearing: a dual-resource task (Fable #13) must be considered
      in created order, or a younger single-class task would take one of
      its two slots first and the atomic grant would never fire. Only
      estimated session tasks (bucket 1) and capped tasks (bucket 0) sit
      ahead of the FIFO bucket.
    """
    prio = PRIORITY_RANK.get(t.get("priority", "normal"), 2)
    created = t.get("created_at", "")
    # AGE IN THE ORDER FOR EVERY CLASS (Fable field-report #4 point 3 —
    # SYSFIX-FABLE4-DEADLINE-MODEL-COMPLETION-20261206): any task, of any
    # class, waiting >= SESSION_AGE_CAP_MIN is promoted to bucket 0
    # (oldest first) ahead of every within-priority ordering, so no row
    # can be passed over forever. Priority still dominates: the cap
    # rescues a row inside its own priority, it does not jump P1/system.
    try:
        _age_min = (now - parse(created)).total_seconds() / 60.0
    except Exception:
        _age_min = 0.0
    if _age_min >= SESSION_AGE_CAP_MIN:
        return (prio, 0, 0.0, created)
    if "session" in valid_resource_classes(t):
        try:
            age_min = (now - parse(created)).total_seconds() / 60.0
        except Exception:
            age_min = 0.0
        if age_min >= SESSION_AGE_CAP_MIN:
            return (prio, 0, 0.0, created)
        est = valid_estimate(t)
        if est is not None:
            return (prio, 1, est, created)
        return (prio, 2, 0.0, created)
    return (prio, 2, 0.0, created)


def parse(ts):
    return datetime.fromisoformat(ts.replace("Z", "+00:00"))


# ---------- ACCEPTANCE-TIMING GATE ----------
_DECL_RE = re.compile(r"acceptance\s+command\b[^:\n]*:\s*([^\n]+)", re.I)
_TIMED_RE = re.compile(
    r"acceptance\s+timed\s*:\s*(.+?)\s*=\s*(.+?)\s+in\s+"
    r"([0-9]+(?:\.[0-9]+)?)\s*s\s+on\s+(\d{4}-\d{2}-\d{2})", re.I)


def declared_acceptance_command(note):
    """The command declared after 'Acceptance command ...:' in a note,
    trimmed at the em-dash / 'currently' annotation Binder-style notes
    carry, or None when the note declares no acceptance command."""
    if not note:
        return None
    m = _DECL_RE.search(note)
    if not m:
        return None
    cmd = m.group(1).strip()
    cmd = re.split(r"\s+[—–-]\s+currently\b|\s+—\s*|\s+–\s*", cmd)[0].strip()
    # A quoted placeholder form ("<cmd> = <result> in <Ns>") is
    # documentation ABOUT the rule, not a declaration — never gate on it.
    if not cmd or "<" in cmd or ">" in cmd:
        return None
    return cmd


def acceptance_timing(note):
    """Parse 'acceptance timed: <cmd> = <result> in <Ns> on <date>'.
    Returns dict(cmd, result, seconds, date) or None (malformed dates
    and non-numeric durations simply do not match / do not count)."""
    if not note:
        return None
    m = _TIMED_RE.search(note)
    if not m:
        return None
    try:
        datetime.strptime(m.group(4), "%Y-%m-%d")
    except ValueError:
        return None
    return {"cmd": m.group(1).strip(), "result": m.group(2).strip(),
            "seconds": float(m.group(3)), "date": m.group(4)}


def _cmd_matches(timed_cmd, declared_cmd):
    """A timing counts only for the DECLARED command in that tree: the
    declared command's first token (the script/binary path, or its
    basename) must appear in the timed command, and when the declared
    command carries a second path-like token (the tree argument) that
    token (or its basename) must appear too."""
    if not timed_cmd or not declared_cmd:
        return False
    toks = declared_cmd.split()
    timed = timed_cmd.strip()
    first = toks[0]
    if first not in timed and os.path.basename(first) not in timed:
        return False
    for tok in toks[1:]:
        if "/" in tok:
            if tok not in timed and os.path.basename(tok) not in timed:
                return False
            break
    return True


def acceptance_gate(t):
    """(is_build, timed_ok, detail). Build = desk/session class AND a
    declared acceptance command. timed_ok only when a timing line for
    that declared command exists."""
    classes = valid_resource_classes(t)
    if not ({"desk", "session"} & set(classes)):
        return (False, True, "non-build class")
    declared = declared_acceptance_command(t.get("note"))
    if not declared:
        return (False, True, "no acceptance command declared")
    timing = acceptance_timing(t.get("note"))
    if timing and _cmd_matches(timing["cmd"], declared):
        return (True, True, f"timed {timing['seconds']}s on {timing['date']}")
    if timing:
        return (True, False,
                f"timing recorded for a DIFFERENT command ({timing['cmd']!r}), "
                f"not the declared acceptance command {declared!r}")
    return (True, False,
            f"no 'acceptance timed: <cmd> = <result> in <Ns> on <date>' line "
            f"for declared acceptance command {declared!r}")


def feed(line):
    try:
        with open(FEED_PATH, "a", encoding="utf-8") as fh:
            fh.write(line + "\n")
    except OSError:
        pass


def main():
    actions = []
    expired_pick_ids = []
    now = datetime.now(timezone.utc)
    with Ledger() as led:
        # ---------- DROP INGEST (Fable field report #6 — SYSFIX-DROP-INGEST-20261207) ----------
        # Before watch/pick, every cycle: convert ~/hooks/state/followon-drops/
        # files into Waiting rows under this same lock (see drop_ingest.py),
        # so a follow-on becomes pickable work within one picker cycle and
        # never waits on a human conversion step. Malformed drops stay in
        # place and are named by exhaustion_check.
        try:
            from drop_ingest import ingest as _ingest_drops
            for _a in _ingest_drops(led):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:  # ingest failure must not kill picking
            actions.append(f"DROP-INGEST-ERROR {_e}")
            feed(f"[fleet-picker] DROP-INGEST-ERROR {_e}")
        # ---------- SEAL CLOSER (SYSFIX-SEAL-AND-CLOSER-20261207) ----------
        # Same seat, same lock, every cycle: apply worker completion
        # seals (see closer.py) BEFORE picking, so a task whose worker
        # died after sealing is closed here and never re-picked, and a
        # sealed task is never picked in the same cycle it closes.
        try:
            from closer import close as _close_seals
            for _a in _close_seals(led):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:  # closer failure must not kill picking
            actions.append(f"CLOSER-ERROR {_e}")
            feed(f"[fleet-picker] CLOSER-ERROR {_e}")
        # ---------- ALARM ESCALATION (SYSFIX-IDLE-PATTERN-20261209) ----------
        # Same seat, every cycle: alarm STATES become obligations in the
        # script layer — a flagged lease >=5 min files its own liveness
        # follow-on drop, >=10 min wakes Mike via the silence-watch drops,
        # a parent claim referencing a flagged row wakes immediately, and
        # an unreported Done >=10 min wakes Mike. Before this, alarms were
        # feed lines only: they compelled nothing and reached nobody
        # (occurrence 4, Dec 9 02:44 CT — Mike's eyes found it first).
        try:
            from alarm_escalation import run as _escalate
            for _a in _escalate(FLEET_DIR, tasks=led.data["tasks"], now=now):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:  # escalation failure must not kill picking
            actions.append(f"ALARM-ESCALATION-ERROR {_e}")
            feed(f"[fleet-picker] ALARM-ESCALATION-ERROR {_e}")
        # ---------- DEEPDIVE: SEAT QUEUE + WAITING-AGE ALARM (fix 2) ----------
        try:
            from deepdive_fixes import run_waiting_age as _dd_age
            for _a in _dd_age(led, now=now):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:
            actions.append(f"DEEPDIVE-AGE-ERROR {_e}")
            feed(f"[fleet-picker] DEEPDIVE-AGE-ERROR {_e}")
        # ---------- STATUS PUSH (SYSFIX-IDLE-STATUS-PUSH-20261209) ----------
        # Same seat, every cycle: ledger-rendered status pushes to Mike
        # via silence-watch wake drops (kind "status") — event pushes on
        # banked/Done/needs-Mike and cadence pushes at delivery+10 then
        # every 15 min for watched rows. Removes the Iris turn from the
        # loop (Fable change 3 / Duet mechanism 3).
        try:
            from status_push import run as _status_push
            for _a in _status_push(FLEET_DIR, tasks=led.data["tasks"], now=now):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:  # status-push failure must not kill picking
            actions.append(f"STATUS-PUSH-ERROR {_e}")
            feed(f"[fleet-picker] STATUS-PUSH-ERROR {_e}")
        # ---------- SEND GATE (SYSFIX-IDLE-SEND-GATE-20261209) ----------
        # Same seat, every cycle: audit the latest delivered snapshot —
        # a delivery naming a Doing row whose heartbeat was past 2x the
        # 5-min interval (10 min) is refused back to Iris as a wake drop
        # (kind "send-gate"); fresh deliveries log their live-status
        # footer. The pre-send path is send_gate.py --body (exit 3 =
        # refused). Duet mechanism 4.
        try:
            from send_gate import run as _send_gate
            for _a in _send_gate(FLEET_DIR, tasks=led.data["tasks"], now=now):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:  # send-gate failure must not kill picking
            actions.append(f"SEND-GATE-ERROR {_e}")
            feed(f"[fleet-picker] SEND-GATE-ERROR {_e}")
        # ---------- NIGHTLY DROP SWEEP (DUET-LEG-12, Dec 10, 2026) ----------
        # Backstop to the DUET-FIX-3 send-time drop check: drop_sweep
        # runs drop_check on a nightly gate (>=20 h since last sweep,
        # stamped in drop-sweep-state.json) regardless of whether any
        # drop is ever delivered, retires drops whose rows are
        # Done/terminal/missing, and reports the retired count as a
        # DROP-SWEEP action + a drop-sweep-log.jsonl record. Not due =
        # no-op, so this costs nothing on ordinary cycles.
        try:
            from drop_sweep import run as _drop_sweep
            for _a in _drop_sweep(FLEET_DIR, tasks=led.data["tasks"], now=now):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:  # sweep failure must not kill picking
            actions.append(f"DROP-SWEEP-ERROR {_e}")
            feed(f"[fleet-picker] DROP-SWEEP-ERROR {_e}")
        # ---------- PROMISE ROWS (SYSFIX-IDLE-PROMISE-ROWS-20261209) ----------
        # Same seat, every cycle: audit the ledger for conditional promises
        # that exist only as prose — a live row promising "once X, then Y"
        # with no covering after: row is reported ONCE per signature as
        # PROMISE-UNCOVERED; after: gate-state changes are logged. The
        # turn-end gate is promise_rows.py check (exit 3 = refused) and
        # file_promise() files the promise as a real Waiting after: row;
        # the DEPENDENCY GATE below then starts it the cycle its dep is
        # Done (poke.sh fires on the Done write). Duet mechanism 5.
        try:
            from promise_rows import run as _promise_rows
            for _a in _promise_rows(FLEET_DIR, tasks=led.data["tasks"]):
                actions.append(_a)
                feed(f"[fleet-picker] {_a}")
        except Exception as _e:  # promise-rows failure must not kill picking
            actions.append(f"PROMISE-ROWS-ERROR {_e}")
            feed(f"[fleet-picker] PROMISE-ROWS-ERROR {_e}")
        tasks = led.data["tasks"]

        # ---------- WATCH ----------
        for t in tasks:
            if t["state"] == "Doing" and t.get("substage") == "awaiting-dispatch":
                # UNSPAWNED PICK EXPIRY (Fable round 2, Dec 6, 2026): a
                # pick no Spawner consumed within PICK_EXPIRY_MIN (4)
                # minutes — including a spawn stamp whose worker never
                # appeared — reverts to Waiting with NO strike: a
                # Spawner outage must not quarantine innocent tasks.
                # NO strike includes the clock-loss counter: the
                # record_attempt_release call below passes
                # kind="pick-expired", which ledger_lib exempts from
                # attempt_clock_losses / the breaker (Dec 7, 2026,
                # SYSFIX-BREAKER-CLOCK-SPAWNER-TIMEOUT — two expiries
                # had quarantined an innocent session task whose sole
                # consumer seat cycles slower than 4 min when busy).
                # state_changed_at is the pick time (set_state on pick).
                picked_at = parse(t.get("state_changed_at") or t["updated_at"])
                if (now - picked_at) > timedelta(minutes=PICK_EXPIRY_MIN):
                    stamp = t.get("spawn_stamp")
                    # STRANDED CLAIM (Fable FR7, Dec 7, 2026 —
                    # SYSFIX-SPAWNER-BOUND-ATOMIC-CLAIM-20261207): a stamp
                    # with NO worker handle recorded means a spawner claimed
                    # the pick and died/hung before (or without) spawning.
                    # That is a SPAWNER fault, never a worker fault: it is
                    # reverted here strike-free, exactly like an unclaimed
                    # pick expiry, and is DISTINCT from "handle recorded,
                    # no heartbeat" (first-heartbeat miss, which counts).
                    stranded = isinstance(stamp, dict) and not stamp.get("worker") and not t.get("worker")
                    # ATTEMPT ROLLBACK (Fable FR7): the pick incremented
                    # `attempt` optimistically; an expiry/stranded claim
                    # means no worker ever ran, so roll it back — expiries
                    # must not inflate the retry counter or feed any
                    # breaker/quarantine logic (specimen FO-DROP-
                    # 1796658407544 reached attempt 4 on 2 expiries + 2
                    # real attempts). A real spawn keeps its increment.
                    if int(t.get("attempt") or 0) > 0:
                        _rolled_back = int(t["attempt"]) - 1
                        # SYSFIX-PICKER-ATTEMPT-FLOOR-20261212 (Iris, parent seat,
                        # Mike's "fix whatever needed" Dec 12, 2026): the ledger
                        # schema refuses attempt=0 (must be None or int >= 1);
                        # rolling a first pick back to 0 crashed the whole
                        # picker transaction (specimen Dec 11, 2026, 8:55 PM).
                        # Floor: a rolled-back first pick returns to None.
                        t["attempt"] = _rolled_back if _rolled_back >= 1 else None
                    led.bump_generation(t, "unspawned pick expired: kill stamp")
                    t["worker"] = None
                    t["lease_expires_at"] = None
                    t["substage"] = None
                    t["lease_flagged"] = False
                    t["spawn_stamp"] = None
                    t["spawned_at"] = None
                    t["first_heartbeat_deadline_at"] = None
                    # NOTE PRESERVATION (SYSFIX-SPAWN-PROMPT-NOTE-20261208):
                    # same overwrite defect as the pick path — passing the
                    # expiry stub as the note destroyed the row's full note,
                    # so a re-picked task's spawn brief carried the stub.
                    # The expiry reason is recorded in the pick-expired
                    # event below; the row's note is left untouched.
                    led.set_state(t, "Waiting")
                    led.record_attempt_release(t, "spawner-timeout", f"unspawned pick expired after {PICK_EXPIRY_MIN} min", kind="pick-expired")
                    led.log_event("pick-expired", t["id"],
                                  f"PICK EXPIRED — unspawned for >{PICK_EXPIRY_MIN} min, reverted to Waiting, NO strike (dispatch_failures unchanged at {t.get('dispatch_failures', 0)}); attempt rolled back to {t.get('attempt')}"
                                  + (f"; STRANDED CLAIM — stamp from run {stamp.get('run_id')} had no worker handle (spawner fault, strike-free)" if stranded else ""))
                    expired_pick_ids.append(t["id"])
                    actions.append(f"{'STRANDED-CLAIM' if stranded else 'PICK-EXPIRED'} {t['id']} (unspawned >{PICK_EXPIRY_MIN} min -> Waiting, no strike, attempt rolled back to {t.get('attempt')})")
                    feed(f"[fleet-watch] {'STRANDED CLAIM' if stranded else 'PICK EXPIRED'} {t['id']} — unspawned >{PICK_EXPIRY_MIN} min, back to Waiting, no strike")
                    continue
            if t["state"] == "Doing":
                # FIRST-HEARTBEAT DEADLINE (Fable #5): Doing/working with a
                # named worker, spawned via assign/mark-spawned, and NO
                # heartbeat ever received within ~3 min of spawn -> the
                # spawn silently never took. Revert to Waiting + count a
                # dispatch failure for visibility — NEVER a breaker trip
                # (SYSFIX-BREAKER-CLOCK-SPAWNER-TIMEOUT-R2: worker-less
                # miss = dispatch infrastructure, not the task). This is the
                # one watch revert that needs no liveness check: no worker
                # has ever proven itself alive, and the revert bumps the
                # assignment generation so a late zombie's writes refuse.
                if first_heartbeat_overdue(t, now):
                    err = led.revert_no_first_heartbeat(t)
                    actions.append(f"FIRST-HEARTBEAT-MISS {t['id']} (strike {t.get('dispatch_failures')}) -> Waiting")
                    feed(f"[fleet-watch] FIRST-HEARTBEAT MISS {t['id']} — reverted to Waiting, strike {t.get('dispatch_failures')}: {err}")
                    continue
                lease_exp = t.get("lease_expires_at")
                if t.get("lease_flagged") and lease_exp and parse(lease_exp) > now:
                    # LIVENESS-CLEAR (SYSFIX-WATCHER-LIVENESS-CLEAR-20261208):
                    # flagged, but the lease is LIVE again — a heartbeat
                    # landed after the flag was set (stale-then-fresh).
                    # That heartbeat is liveness proof; clear the flag
                    # here so no row waits on the watcher seat for a
                    # clear its own heartbeat already earned. (heartbeat()
                    # also clears at the source; this leg covers flags set
                    # between heartbeats / legacy rows.)
                    t["lease_flagged"] = False
                    led.touch(t)
                    led.log_event("heartbeat", t["id"],
                                  "LIVENESS CLEARED by picker — lease live again after flag (fresh heartbeat landed); lease_flagged cleared")
                    actions.append(f"LIVENESS-CLEARED {t['id']} (fresh heartbeat lease live, flag cleared)")
                    feed(f"[fleet-watch] LIVENESS CLEARED {t['id']} — fresh heartbeat landed after flag; flag cleared")
                if lease_exp and parse(lease_exp) < now and not t.get("lease_flagged") and not progress_renewal_live(t, now):
                    # HEARTBEAT FLAG ONLY (Duet second-look correction 1,
                    # Dec 6, 8:12 PM): a stale heartbeat NEVER frees the slot
                    # by itself — a worker inside one long tool call cannot
                    # heartbeat, and freeing the session lease under a live
                    # worker would start a second session lane on the same
                    # mirror/client. Flag it; the dispatch agent runs a
                    # liveness check and releases via ledger_lib release-lease
                    # only when the worker is actually gone.
                    t["lease_flagged"] = True
                    led.touch(t)
                    led.log_event("alarm", t["id"],
                                  "HEARTBEAT STALE — lease FLAGGED, slot NOT freed; liveness check required before release")
                    actions.append(f"LEASE-FLAGGED {t['id']} (liveness check required)")
                    feed(f"[fleet-watch] HEARTBEAT STALE {t['id']} — lease flagged, NOT freed; liveness check required")
                last_change = parse(t.get("state_changed_at") or t["updated_at"])
                if (now - last_change) > timedelta(minutes=STALL_MIN):
                    last_alarm = t.get("last_alarm_at")
                    if not last_alarm or (now - parse(last_alarm)) > timedelta(hours=1):
                        t["last_alarm_at"] = now_iso()
                        led.touch(t)
                        led.log_event("alarm", t["id"],
                                      f"STALL — Doing with no state change for {int((now-last_change).total_seconds()//60)} min")
                        actions.append(f"STALL-ALARM {t['id']}")
                        feed(f"[fleet-watch] STALL ALARM {t['id']} — Doing, no state change >{STALL_MIN} min")
            if t["state"] == "Waiting" and t.get("blocked"):
                # BLOCKED RECHECK HEALTH (Duet second-look correction 4):
                # alarm if this row's recheck has not been evaluated in 6h —
                # a broken recheck must not let a Blocked row go quiet.
                # (Blocked rows are otherwise exempt from the stall alarm.)
                # BLOCKER RECHECK EVALUABILITY
                # (SYSFIX-BLOCKER-RECHECK-EVALUABILITY-20261207): evaluate
                # via the ONE classifier in ledger_lib. An UNEVALUABLE
                # recheck (boolean blocker, free-text trigger, reply_watch,
                # prose) gets NO blocker_checked_at stamp — stamping it
                # was the Dec 7 bug: the row looked freshly rechecked
                # while nothing had ever been evaluated — and instead
                # alarms immediately (throttled 1h) + a feed line, so it
                # is actively pushed, never silently aged. An evaluable
                # recheck is evaluated EVERY picker cycle (continuous
                # re-check, ~2 min cadence + poke): date, unblock_file,
                # event:task-done:<id>, event:<signal-name> (signal file),
                # file:<path>, date:YYYY-MM-DD triggers all discharge
                # here, consuming their trigger file.
                _res = evaluate_blocker(t, {x["id"]: x for x in tasks}, now)
                unblock = False
                if not _res["evaluated"]:
                    t["blocker_unevaluable"] = _res["detail"]
                    _last_u = t.get("blocker_unevaluable_alarm_at")
                    if not _last_u or (now - parse(_last_u)) > timedelta(hours=1):
                        t["blocker_unevaluable_alarm_at"] = now_iso()
                        led.touch(t)
                        led.log_event("alarm", t["id"],
                                      f"BLOCKER UNEVALUABLE — {_res['detail']}; convert the blocker to date / unblock_file / event:task-done:<id> / event:<signal-name> / file:<path> / date:YYYY-MM-DD, or type mike")
                        actions.append(f"BLOCKER-UNEVALUABLE {t['id']} ({_res['detail']})")
                        feed(f"[fleet-watch] BLOCKER UNEVALUABLE {t['id']} — {_res['detail']}")
                else:
                    checked = t.get("blocker_checked_at")
                    if checked and (now - parse(checked)) > timedelta(hours=6):
                        last_alarm = t.get("last_alarm_at")
                        if not last_alarm or (now - parse(last_alarm)) > timedelta(hours=6):
                            t["last_alarm_at"] = now_iso()
                            led.log_event("alarm", t["id"], "BLOCKED RECHECK STALE >6h — recheck path may be broken")
                            actions.append(f"RECHECK-STALE {t['id']}")
                            feed(f"[fleet-watch] BLOCKED RECHECK STALE {t['id']} — no recheck evaluation in >6h")
                    t["blocker_checked_at"] = now_iso()
                    if t.get("blocker_unevaluable"):
                        t["blocker_unevaluable"] = None
                    unblock = bool(_res["fired"])
                    if unblock and _res.get("consume_path"):
                        try:
                            os.remove(_res["consume_path"])
                        except OSError:
                            pass
                if unblock:
                    t["blocked"] = False
                    t["blocker"] = None
                    # Fable #11: the hold ended — clear its ageing stamps.
                    t["blocked_at"] = None
                    t["blocker_escalated_at"] = None
                    t["review_at"] = None
                    t["blocker_unevaluable"] = None
                    t["blocker_unevaluable_alarm_at"] = None
                    led.touch(t)
                    led.log_event("unblock", t["id"], "blocker trigger fired/date passed")
                    actions.append(f"UNBLOCKED {t['id']}")
                    feed(f"[fleet-watch] UNBLOCKED {t['id']}")
                else:
                    # BLOCKER MAX AGE + REVIEW DATES (Fable #11): the 6h
                    # recheck-stale alarm above only fires when rechecks
                    # STOP; a healthy recheck could let a hold sit forever.
                    # Backfill blocked_at on legacy rows (from
                    # state_changed_at/created_at), then:
                    # - timed rows (person/outside/event): at 72h the hold
                    #   escalates to Mike (blocker kept; Mike decides).
                    # - review rows (mike / parked): stamp review_at if
                    #   missing; when it passes, alarm (max 1/day) and roll
                    #   it forward by the review period.
                    if not t.get("blocked_at"):
                        _since = blocker_since(t)
                        if _since:
                            t["blocked_at"] = _since.isoformat(timespec="seconds")
                            led.touch(t)
                    _info = blocker_age_info(t, now)
                    if _info["category"] == "timed" and _info["overdue"] \
                            and not t.get("escalated_to_mike"):
                        led.escalate_blocker(t, _info)
                        actions.append(f"BLOCKER-MAX-AGE-ESCALATED {t['id']} ({_info['age_hours']:.0f}h > 72h) -> Mike")
                    elif _info["category"] == "review":
                        if not t.get("review_at") and _info["review_at"]:
                            t["review_at"] = _info["review_at"].isoformat(timespec="seconds")
                            led.touch(t)
                            led.log_event("review", t["id"],
                                          f"review date stamped: {t['review_at']} (Fable #11 backfill)")
                        _nudged = t.get("blocker_review_nudged_at")
                        if _info["review_due"] and (
                                not _nudged or parse(_nudged).date() < now.date()):
                            led.note_review_due(t, _info)
                            actions.append(f"BLOCKER-REVIEW-DUE {t['id']} (next review {t.get('review_at')})")
            if t["state"] == "Waiting" and t.get("waiting_on_mike") and not t.get("blocked"):
                # WAITING-ON-MIKE REVIEW DATE (Fable #11): a non-blocked
                # Waiting-on-Mike row (e.g. the Binder legs) gets the same
                # review_at stamp as mike blockers, backfilled from its
                # state change + MIKE_REVIEW_DAYS, so it carries a visible
                # review date alongside the daily nudge below.
                if not t.get("review_at"):
                    _since = blocker_since(t)
                    if _since:
                        from datetime import timedelta as _td
                        t["review_at"] = (_since + _td(days=review_period_days(t))).isoformat(timespec="seconds")
                        led.touch(t)
                        led.log_event("review", t["id"],
                                      f"review date stamped: {t['review_at']} (Fable #11 backfill)")

        # ---------- PICK ----------
        # SLOT STATE COMES ONLY FROM ledger_lib.slots() (Duet leg 8,
        # DUET-LEG-8-SLOTS-FUNCTION-1796889126182, Dec 10, 2026): slots()
        # is the canonical view — every Doing task occupies a slot in
        # EVERY class it leases (DUAL-RESOURCE, Fable #13), and a pending
        # fence still OCCUPIES its slot(s) even though the task is back
        # in Waiting (FENCE/FREE, Gap 1 — the slot frees only at FREE:
        # worker ended / call max elapsed). The picker keeps NO private
        # copy of slot state; in_use starts as slots()'s used counts and
        # is only incremented locally for picks granted THIS cycle.
        _slot_view = slots(tasks, now)
        in_use = {k: _slot_view[k]["used"] for k in LEASE_CAPS}

        # DEPENDENCY GATE (Fable #1): a Waiting task with an `after`
        # dependency is pickable only when that task is Done. This is
        # evaluated fresh every cycle, and poke.sh fires the picker the
        # moment a worker writes Done — so a satisfied dependency unblocks
        # its dependent on the very next pick, with no human in the loop.
        by_id = {t["id"]: t for t in tasks}
        waiting = []
        for t in tasks:
            if not (t["state"] == "Waiting" and not t.get("blocked")
                    and not t.get("waiting_on_mike") and not t.get("quarantined") and not t.get("cutoff_escalated_at")):
                continue
            _pf = t.get("fence")
            if isinstance(_pf, dict) and _pf.get("at") and not _pf.get("freed_at"):
                continue  # fenced: Waiting but NOT pickable until FREE
            satisfied, why = dependency_status(t, by_id)
            if not satisfied:
                if "does not exist" in why:
                    last_alarm = t.get("last_alarm_at")
                    if not last_alarm or (now - parse(last_alarm)) > timedelta(hours=1):
                        t["last_alarm_at"] = now_iso()
                        led.touch(t)
                        led.log_event("alarm", t["id"], f"BROKEN DEPENDENCY — {why}; task will never be picked until fixed")
                        actions.append(f"BROKEN-DEPENDENCY {t['id']} ({why})")
                        feed(f"[fleet-watch] BROKEN DEPENDENCY {t['id']} — {why}")
                continue
            # ACCEPTANCE-TIMING GATE: an untimed build row stays Waiting.
            # Log the refusal ONCE per row per untimed episode (flag on
            # the row; cleared when a valid timing lands), counted in
            # acceptance_timing_refusals — never silent, never per-cycle.
            _is_build, _timed_ok, _gate_why = acceptance_gate(t)
            if _is_build and not _timed_ok:
                if not t.get("acceptance_timing_refused_at"):
                    t["acceptance_timing_refused_at"] = now_iso()
                    t["acceptance_timing_refusals"] = int(t.get("acceptance_timing_refusals") or 0) + 1
                    led.touch(t)
                    led.log_event("pick-refused", t["id"],
                                  f"ACCEPTANCE-UNTIMED REFUSED — build row not picked: missing acceptance timing ({_gate_why}); parent seat must run the acceptance command once (Step 0) and record 'acceptance timed: <cmd> = <result> in <Ns> on <date>' in the note")
                    actions.append(f"ACCEPTANCE-UNTIMED-REFUSED {t['id']} ({_gate_why}; refusals {t['acceptance_timing_refusals']})")
                    feed(f"[fleet-picker] ACCEPTANCE-UNTIMED REFUSED {t['id']} — {_gate_why}")
                continue
            if _is_build and t.get("acceptance_timing_refused_at"):
                t["acceptance_timing_refused_at"] = None
                led.touch(t)
                led.log_event("pick", t["id"],
                              f"acceptance timing now recorded ({_gate_why}); refusal flag cleared")
            waiting.append(t)
        waiting.sort(key=lambda t: pick_sort_key(t, now))

        picks = []
        for t in waiting:
            cls = t["resource_class"]
            # DUAL-RESOURCE ATOMIC GRANT (Fable #13): validate the pair,
            # then grant ALL of the task's classes together or NONE.
            # An invalid pair alarms (max 1/hr/task, same throttle as a
            # broken dependency) and is never picked — never silently
            # degraded to a single-class grant, which would run the task
            # unleased on its second resource.
            try:
                validate_resource_classes(cls, t.get("secondary_resource_class"))
            except ValueError as e:
                last_alarm = t.get("last_alarm_at")
                if not last_alarm or (now - parse(last_alarm)) > timedelta(hours=1):
                    t["last_alarm_at"] = now_iso()
                    led.touch(t)
                    led.log_event("alarm", t["id"], f"INVALID RESOURCE CLASSES — {e}; task will never be picked until fixed")
                    actions.append(f"INVALID-RESOURCE {t['id']} ({e})")
                    feed(f"[fleet-watch] INVALID RESOURCE CLASSES {t['id']} — {e}")
                continue
            classes = valid_resource_classes(t)
            if all(in_use.get(c, 0) < LEASE_CAPS[c] for c in classes):
                for c in classes:
                    in_use[c] += 1
                # RETRY FLAG (Fable #8): count this dispatch attempt on the
                # task itself and carry the row's full current note + the
                # previous attempt's worker into the handoff so a retry
                # worker can inspect what was already applied instead
                # of starting blind and double-applying it. (The pick no
                # longer overwrites the note — SYSFIX-SPAWN-PROMPT-NOTE-
                # 20261208 — so prior_note here IS the row's live note.)
                prior_note = t.get("note")
                prior_worker = t.get("worker")
                t["attempt"] = int(t.get("attempt") or 0) + 1
                is_retry = t["attempt"] > 1
                t["substage"] = "awaiting-dispatch"
                t["lease_expires_at"] = (now + timedelta(minutes=DISPATCH_LEASE_MIN)).isoformat(timespec="seconds")
                # Fable #7: a pick is a new assignment — stamp a fresh
                # generation; dispatch's assign bumps it again, and only
                # writes carrying the current generation land.
                pick_gen = led.bump_generation(t, "picked by picker")
                # NOTE PRESERVATION (SYSFIX-SPAWN-PROMPT-NOTE-20261208):
                # do NOT pass the status stub as set_state's note argument —
                # set_state(note=...) OVERWRITES the row's note, and
                # pick_query.py reconstructs spawn briefs from the ledger
                # row, so workers received only "picked by picker;
                # awaiting dispatch-agent spawn" instead of the task's
                # full note (attempt-6 transcript specimen). The pick
                # status lives in state/substage + this event log; the
                # row's note stays the task's full current note verbatim.
                led.set_state(t, "Doing")
                led.log_event("pick", t["id"],
                              "picked by picker; awaiting dispatch-agent spawn")
                picks.append({"task_id": t["id"], "resource_class": cls,
                              "secondary_resource_class": t.get("secondary_resource_class"),
                              "resource_classes": classes,
                              "picked_at": now_iso(), "generation": pick_gen,
                              "estimate_min": valid_estimate(t),
                              "attempt": t["attempt"], "is_retry": is_retry,
                              "note": prior_note,
                              "prior_note": prior_note,
                              "prior_worker": prior_worker})
                actions.append(f"PICKED {t['id']} ({'+'.join(classes)}, prio {t.get('priority')}, attempt {t['attempt']}" + (", RETRY" if is_retry else "") + ")")
                feed(f"[fleet-picker] PICKED {t['id']} ({'+'.join(classes)}) — handoff written for dispatch agent")

        # HANDOFF ORPHAN CLEANUP (SYSFIX-HANDOFF-PICK-DONE-CLEANUP-20261207):
        # a task closed out-of-band (e.g. ledger_lib done by hand / another
        # lane) never passes through post_spawn, so its handoff pick was
        # never removed — it sat in handoff.json forever and picker_watch
        # re-alarmed it as spawner-stale every cycle. Prune ANY existing
        # pick whose task is no longer Doing/awaiting-dispatch (Done,
        # Blocked, Waiting, missing) or whose generation is superseded.
        orphan_pick_ids = []
        _existing_handoff = {"picks": []}
        if os.path.exists(HANDOFF_PATH):
            try:
                with open(HANDOFF_PATH, encoding="utf-8") as fh:
                    _existing_handoff = json.load(fh)
            except (OSError, json.JSONDecodeError):
                _existing_handoff = {"picks": []}
        _by_id_now = {t["id"]: t for t in tasks}
        for _p in _existing_handoff.get("picks", []):
            _tid = _p.get("task_id")
            _t = _by_id_now.get(_tid)
            _gen = _p.get("generation")
            if _t is None or _t.get("state") != "Doing" \
                    or _t.get("substage") != "awaiting-dispatch" \
                    or (_gen is not None and int(_t.get("assignment_generation") or 0) != int(_gen)):
                if _tid and _tid not in expired_pick_ids and _tid not in orphan_pick_ids:
                    orphan_pick_ids.append(_tid)
                    actions.append(f"HANDOFF-ORPHAN-CLEARED {_tid} (task state {_t.get('state') if _t else 'missing'}, pick no longer live)")
                    feed(f"[fleet-picker] HANDOFF ORPHAN CLEARED {_tid} — task is {_t.get('state') if _t else 'missing'}, pick removed from handoff.json (no spawner-stale alarm)")
        if picks or expired_pick_ids or orphan_pick_ids:
            handoff = _existing_handoff
            _drop = set(expired_pick_ids) | set(orphan_pick_ids)
            if _drop:
                handoff["picks"] = [p for p in handoff.get("picks", [])
                                     if p.get("task_id") not in _drop]
            handoff["picks"].extend(picks)
            tmp = HANDOFF_PATH + ".tmp"
            with open(tmp, "w", encoding="utf-8") as fh:
                json.dump(handoff, fh, indent=1)
            os.rename(tmp, HANDOFF_PATH)

    # WATCH HEARTBEAT (amendment 8): every picker/watch run stamps this file;
    # the nightly pass / Iris daily check alarms if it goes stale.
    hb = os.path.join(FLEET_DIR, "watch-heartbeat.json")
    tmp = hb + ".tmp"
    with open(tmp, "w", encoding="utf-8") as fh:
        json.dump({"at": now_iso(), "actions": actions}, fh)
    os.rename(tmp, hb)

    # ---------- SCRIPT-CLOSER TAIL (SYSFIX-SCRIPT-CLOSER-FLEET-BUILD) ----------
    # After the main lock is released: artifact seals deferred by
    # closer.close() run their deterministic tail in script_closer
    # (tests / evidence / packet from the sealed hash, NO agent), then
    # each verdict is applied under its own short ledger lock. A tail
    # failure must not kill picking.
    try:
        from script_closer import process_pending as _run_script_tail
        for _a in _run_script_tail():
            actions.append(_a)
            feed(f"[fleet-picker] {_a}")
    except Exception as _e:
        actions.append(f"SCRIPT-CLOSER-ERROR {_e}")
        feed(f"[fleet-picker] SCRIPT-CLOSER-ERROR {_e}")

    # WAITING-ON-MIKE DAILY NUDGE (amendment 1): Blocked-on-Mike is the one
    # untestable blocker — surface it once a day so it never sits quietly.
    try:
        from zoneinfo import ZoneInfo
        today_local = datetime.now(ZoneInfo("America/Chicago")).date().isoformat()
    except Exception:
        today_local = now.date().isoformat()
    with Ledger() as led:
        mike_tasks = [t for t in led.data["tasks"]
                      if t["state"] == "Waiting" and t.get("waiting_on_mike")]
        meta = led.data.setdefault("meta", {})
        if mike_tasks and meta.get("last_mike_nudge") != today_local:
            meta["last_mike_nudge"] = today_local
            names = ", ".join(t["id"] for t in mike_tasks)
            led.log_event("nudge", None, f"WAITING-ON-MIKE daily nudge: {names}")
            feed(f"[fleet-watch] WAITING-ON-MIKE nudge ({today_local}): {names} — decision owed by Mike")
            actions.append(f"MIKE-NUDGE {names}")

    for a in actions:
        print(a)
    if not actions:
        print("picker: no actions (slots full or nothing unblocked waiting)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
