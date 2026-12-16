"""Shared ledger access for the WRV fleet ledger (Dec 6, 2026 restructure).

The ledger is ONE JSON file: fleet-ledger.json in this folder.
All writes are atomic (tmp file + rename) and guarded by an flock so the
picker, the dispatch agent's workers, and the renderer never interleave.
"""
import fcntl
import json
import os
import re
import tempfile
from datetime import datetime, timezone

FLEET_DIR = os.path.dirname(os.path.abspath(__file__))
LEDGER_PATH = os.path.join(FLEET_DIR, "fleet-ledger.json")
LOCK_PATH = os.path.join(FLEET_DIR, "fleet-ledger.lock")

# WORKER HEARTBEAT FILE (DUET-LEG-10, Dec 10, 2026): each worker heartbeat
# also writes heartbeats/<task_id>.json {task_id, at, step, generation,
# worker} — timestamp + current step label at each step. Before this leg,
# heartbeat() DROPPED its CLI note argument entirely: the lease renewed
# but no step label was stored anywhere, so render_board's "latest
# heartbeat note verbatim" actually read the stale creation/breaker note.
# The file is the proof source SYSFIX-BOARD-TRUTHFUL-DOING reads.
HEARTBEATS_DIR = os.path.join(FLEET_DIR, "heartbeats")

def heartbeat_file_path(task_id, base_dir=None):
    safe = re.sub(r"[^A-Za-z0-9_.-]+", "_", str(task_id))
    return os.path.join(base_dir or HEARTBEATS_DIR, safe + ".json")

def write_heartbeat_file(task, at, step):
    """Atomically write this task's heartbeat file. Best-effort: a file
    error must never fail the ledger heartbeat itself."""
    try:
        os.makedirs(HEARTBEATS_DIR, exist_ok=True)
        payload = {"task_id": task.get("id"), "at": at, "step": step or "",
                   "generation": task.get("assignment_generation"),
                   "worker": task.get("worker")}
        path = heartbeat_file_path(task.get("id"))
        fd, tmp = tempfile.mkstemp(dir=HEARTBEATS_DIR, suffix=".tmp")
        with os.fdopen(fd, "w", encoding="utf-8") as fh:
            json.dump(payload, fh, ensure_ascii=False); fh.write("\n")
        os.rename(tmp, path)
        return path
    except Exception:
        return None

def read_heartbeat_file(task_id, base_dir=None):
    """Return the parsed heartbeat file dict for task_id, or None."""
    try:
        with open(heartbeat_file_path(task_id, base_dir), encoding="utf-8") as fh:
            d = json.load(fh)
        return d if isinstance(d, dict) else None
    except Exception:
        return None

LEASE_CAPS = {"session": 1, "panel": 1, "desk": 4}
PRIORITY_RANK = {"P1": 0, "system": 1, "normal": 2, "parked": 3}

# DURATION ESTIMATES + SHORTEST-FIRST (Fable #3, EXPERIMENTAL, Dec 6, 2026):
# Fable's example showed shortest-first on the single session slot beating
# oldest-first (27.5 vs 47.5 min mean wait) ONLY when tasks carry rough
# duration estimates. Measurement at filing time (Dec 6, 2026): 0 of 55
# ledger tasks carried any estimate and 0 session tasks had ever completed,
# so there was no dataset to enable it on. The mechanism therefore lands in
# two parts:
#  1. ESTIMATE CAPTURE AT CLOSE-OUT: `estimate_min` is a task's rough
#     expected duration (minutes, set via the set-estimate CLI or the
#     `done --est=<min>` close-out flag). mark_done stamps the attempt's
#     ACTUAL duration (Doing flip -> Done) as `actual_duration_min` plus
#     the estimate-vs-actual pair (`estimate_at_closeout_min`,
#     `estimate_error_min`), so every completion grows the dataset the
#     ordering decision needs.
#  2. CONDITIONAL ORDERING (picker.py): shortest-first applies ONLY to
#     session-slot tasks that carry a valid estimate, and ONLY until the
#     age cap: a session task waiting >= SESSION_AGE_CAP_MIN minutes is
#     promoted ahead of all estimated ordering, oldest capped task first —
#     no estimated task can starve, because once it hits the cap nothing
#     newer can jump it. Unestimated session tasks keep plain FIFO (they
#     never jump an estimated task, and the cap still rescues them).
ESTIMATE_MIN_LOW = 1
ESTIMATE_MIN_HIGH = 1440
SESSION_AGE_CAP_MIN = 120


def validate_estimate(value):
    """Validate a rough duration estimate in minutes. Returns it as a
    float, or raises ValueError. Estimates are deliberately rough — any
    positive value up to a day is accepted; precision is not policed."""
    try:
        est = float(value)
    except (TypeError, ValueError):
        raise ValueError(f"estimate {value!r} is not a number of minutes")
    if not (ESTIMATE_MIN_LOW <= est <= ESTIMATE_MIN_HIGH):
        raise ValueError(
            f"estimate {est} min outside [{ESTIMATE_MIN_LOW}, {ESTIMATE_MIN_HIGH}]")
    return est


def valid_estimate(task):
    """The task's usable estimate in minutes, or None (missing/invalid
    values are treated as 'no estimate' by the picker — never guessed)."""
    est = task.get("estimate_min")
    if est is None:
        return None
    try:
        return validate_estimate(est)
    except ValueError:
        return None


def task_resource_classes(task):
    """All resource classes a task leases (Fable #13, Dec 6, 2026): the
    primary `resource_class` plus `secondary_resource_class` when set.
    Order is [primary, secondary]; duplicates/invalid values are NOT
    silently dropped here — validate_resource_classes() is the gate,
    and callers that count leases use only the valid unique classes."""
    classes = [task.get("resource_class")]
    sec = task.get("secondary_resource_class")
    if sec:
        classes.append(sec)
    return classes


def valid_resource_classes(task):
    """The valid, de-duplicated lease classes of a task, in order."""
    out = []
    for cls in task_resource_classes(task):
        if cls in LEASE_CAPS and cls not in out:
            out.append(cls)
    return out


# FENCE / FREE (Fable field-report-2 Gap 1, Dec 6, 2026 —
# SYSFIX-FABLE3-FENCE-AND-FREE-20261206): lease release is split in two.
# FENCE bumps the generation immediately (ledger protected from that
# instant) and returns the task to Waiting at once — but the resource
# SLOT stays occupied. FREE releases the slot, and only when (a) the
# worker registry shows the fenced worker has ended, or (b) its declared
# call maximum has elapsed since the fence. Until FREE, the picker
# counts the fence's classes against LEASE_CAPS and never re-picks the
# fenced task — a zombie and its replacement can never act on the same
# session/panel/desk target at once.
CALL_MAX_MIN = {"session": 60, "panel": 45, "desk": 90}

# TOTAL BUDGET (Fable field-report #4 deadline model, Dec 6, 2026 —
# SYSFIX-FABLE4-DEADLINE-MODEL-COMPLETION-20261206): distinct from the
# per-CALL maximum above. A slot occupant's TOTAL budget is the clock a
# queued row waits on: the occupant carries the clock, and a queued row
# is never red by its own age. Session total = 90 min (the session-job
# budget, Fable report #3); desk/panel totals = 90 min. A task's own
# max_call_min, when set, is its declared maximum and wins here too.
TOTAL_BUDGET_MIN = {"session": 90, "panel": 90, "desk": 90}


def total_budget_min(task):
    v = task.get("max_call_min")
    if isinstance(v, (int, float)) and v > 0:
        return float(v)
    return float(TOTAL_BUDGET_MIN.get(task.get("resource_class"), 90))


# SLOTS() — ONE CANONICAL SLOT VIEW (Duet leg 8 spec, landed by leg 9,
# DUET-LEG-9-EXHAUSTION-SLOTS-1796889126182, Dec 10, 2026): slots() is
# the ONLY function that answers "who holds each resource slot". It
# returns, for every class in LEASE_CAPS, the slot's cap, how many
# holders it has, and one holder entry per lease: the holder task id,
# its worker, its ledger state/substage, its lease expiry + whether
# that lease has expired or is flagged, and its heartbeat age (minutes
# since the row's updated_at stamp, the ledger heartbeat proxy) with
# the stamp itself. Occupancy holders are: every Doing row (in each of
# its valid resource classes) and every pending fence (in the fence's
# classes, holder worker = the fenced worker). Callers decide what
# counts as ALIVE from these facts (lease_live below is the ledger-only
# heuristic: lease present, unexpired, unflagged); registry-aware
# callers (exhaustion_check) refine it with registry freshness. Neither
# the picker nor the exhaustion check should keep a private copy of
# slot state built any other way.
def slots(tasks=None, now=None):
    """Canonical slot view: {slot: {slot, cap, used, free, holders}}.

    tasks=None loads the current ledger from disk. now defaults to
    utcnow. Holder entries are plain JSON-serialisable dicts."""
    from datetime import datetime, timezone
    now = now or datetime.now(timezone.utc)
    if tasks is None:
        with open(LEDGER_PATH, encoding="utf-8") as fh:
            tasks = json.load(fh)["tasks"]
    out = {cls: {"slot": cls, "cap": LEASE_CAPS[cls], "used": 0,
                 "free": LEASE_CAPS[cls], "holders": []}
           for cls in LEASE_CAPS}
    def _age(ts):
        p = parse_iso(ts) if ts else None
        return (round((now - p).total_seconds() / 60.0, 2)
                if p is not None else None)
    for t in tasks:
        if t.get("state") == "Doing":
            lease_exp = t.get("lease_expires_at")
            exp_p = parse_iso(lease_exp) if lease_exp else None
            expired = exp_p is None or exp_p <= now
            flagged = bool(t.get("lease_flagged"))
            for cls in valid_resource_classes(t):
                out[cls]["holders"].append({
                    "task_id": t["id"], "worker": t.get("worker"),
                    "state": t.get("state"), "substage": t.get("substage"),
                    "lease_expires_at": lease_exp,
                    "lease_expired": bool(expired),
                    "lease_flagged": flagged,
                    "lease_live": bool(not expired and not flagged),
                    "heartbeat_age_min": _age(t.get("updated_at")),
                    "last_heartbeat_at": t.get("updated_at"),
                    "doing_since": t.get("doing_since"),
                    "fenced": False, "fence_at": None})
        _f = pending_fence(t) if "pending_fence" in globals() else None
        if _f is not None:
            for cls in (_f.get("resource_classes") or []):
                if cls not in out:
                    continue
                out[cls]["holders"].append({
                    "task_id": t["id"], "worker": _f.get("worker"),
                    "state": t.get("state"), "substage": t.get("substage"),
                    "lease_expires_at": None, "lease_expired": False,
                    "lease_flagged": False, "lease_live": False,
                    "heartbeat_age_min": _age(t.get("updated_at")),
                    "last_heartbeat_at": t.get("updated_at"),
                    "doing_since": t.get("doing_since"),
                    "fenced": True, "fence_at": _f.get("at")})
    for info in out.values():
        info["used"] = len(info["holders"])
        info["free"] = max(0, info["cap"] - info["used"])
    return out


# CLOCK-ON-RELEASE (Fable field-report-3, Dec 6, 2026 —
# SYSFIX-FABLE3-CLOCK-ON-RELEASE-20261206): every lease release records
# WHICH clock ended the attempt on the task row, so sizing-vs-budget
# questions are answerable from the ledger. Canonical clocks:
#   parent-run-timeout — the spawning/parent run's timeout killed it
#   worker-budget      — the worker's own declared call maximum / budget
#   spawner-timeout    — spawner/pick/first-heartbeat clock expired
#   clean-finish       — worker ended voluntarily (Done or Block write)
#   other              — any other release (liveness kill, manual, ...)
# A task that loses CLOCK_HOLD_THRESHOLD attempts to the SAME loss clock
# (any clock except clean-finish) is HELD via the breaker-hold mechanism
# (_trip_breaker, cause clock:<clock>) tied to a named system-fix task,
# instead of being re-picked into attempts that cannot finish.
# EXEMPTION (SYSFIX-BREAKER-CLOCK-OTHER, Dec 7, 2026): "other" is NOT a
# loss clock. It is the classify_clock FALLBACK for unclassified releases
# (liveness fences with no --clock, manual releases, ...), so two "other"
# losses are not two losses to the same cause — they are two UNCLASSIFIED
# endings sharing only the absence of a classification. Counting them
# tripped clock:other on FO-DROP-1796661100002 after two liveness fences
# (watcher-verified "worker gone", slot freed by registry proof) — the
# fence is the recovery mechanism, not evidence the task cannot finish.
# "other" releases are still recorded (clock + history) for visibility.
CLOCKS = ("parent-run-timeout", "worker-budget", "spawner-timeout", "clean-finish", "other")
LOSS_CLOCKS = tuple(c for c in CLOCKS if c not in ("clean-finish", "other"))
CLOCK_HOLD_THRESHOLD = 2

# SEAL-LESS DEATH BREAKER (SYSFIX-BREAKER-SEALLESS-OTHER-CLOCK-20261207,
# Dec 7, 2026 — Duet recurrence verdict, Iris check 3): the CLOCK-OTHER
# exemption above created a blind spot. Test-gear attempts 1-2 (Dec 7
# evening) died heartbeat-stale mid-paperwork with NO seal, were fenced
# as liveness kills, and landed on clock "other" — so NO breaker ever
# saw them: the clock breaker exempts "other" (correctly, per-clock),
# and no other counter keyed on the seal. But "attempt ended WITHOUT a
# seal" is itself a failure signature, independent of which clock ended
# it: a sealed death is recoverable (the closer applies the seal), a
# seal-less death means the work must be re-run from scratch. So a
# SEPARATE counter counts seal-less deaths on ANY clock (including
# "other"): SEALLESS_HOLD_THRESHOLD such deaths trip the breaker with
# cause "sealless:death-without-seal" (see breaker_cause). Kinds that
# never had a live worker to seal — pick-expired, spawn-failed,
# first-heartbeat-miss — are NOT seal-less deaths (they carry their own
# no-strike / dispatch-failure handling); voluntary done/block ends
# reset the counter. Seal presence is proven by attempt_had_seal():
# the row's seal stamp, a ledger "seal" event for that generation, or
# a seal file (pending / processed / rejected) for that generation.
SEALLESS_HOLD_THRESHOLD = 2
SEALLESS_KINDS = ("fence", "release")

# SHORT-ATTEMPT EXEMPTION (SYSFIX-BREAKER-SEALLESS-DEATH-WITHOUT-SEAL,
# Dec 7, 2026): the seal-less counter as first built counted EVERY
# fence/release death of a live worker, including deaths that arrived
# barely one lease period (10 min) after spawn. Specimen: FO-DROP-
# 1796704453813 — attempt 1 spawned 04:35:24Z, first heartbeat 04:35:27Z,
# fenced 04:46:16Z (10.9 min); attempt 2 spawned 04:47:32Z, first
# heartbeat 04:47:36Z, fenced 04:58:11Z (10.7 min). Both workers were
# mid-investigation (exec logs + a created work dir prove applied
# progress), died after a SINGLE heartbeat with no renewal, and the
# second such death quarantined the task. That re-trips, via the seal
# key, the exact failure SYSFIX-BREAKER-CLOCK-OTHER already ruled out
# via the clock key: a liveness fence after one lease period is the
# recovery mechanism firing (one missed renewal, one long call, one
# platform hiccup), not evidence the task cannot finish — and under
# SEAL-AFTER-SUBSTANCE a seal can only exist at the very end of a
# task, so for any task longer than one lease EVERY fence is
# automatically "seal-less"; the counter then adds no signal beyond
# the fence count itself. Fix: a seal-less death only counts toward
# the HOLD when the attempt demonstrably had a fair chance to seal —
# it survived at least SEALLESS_MIN_ATTEMPT_MIN minutes (two full
# lease periods = at least two missed renewal opportunities, or one
# full bounded call chunk cycle). Shorter seal-less deaths are still
# recorded (sealless_short_deaths + last_sealless_check=
# "sealless-short-attempt") for visibility, but never increment
# sealless_deaths and never trip the breaker. An attempt whose start
# cannot be determined counts as before (conservative: unknown age is
# not proof of a short attempt).
SEALLESS_MIN_ATTEMPT_MIN = 20.0

# THREE-CUTOFF ESCALATION (SYSFIX-THREE-CUTOFF-ESCALATION-20261211,
# Dec 11, 2026 — Mike-directed): the seal-less breaker holds at 2, but
# a task whose workers keep getting CUT OFF (attempt ended by fence/
# release, live worker, no seal) must not cycle through worker
# generations forever. A CUTOFF is counted in record_attempt_release
# alongside the seal-less counter, with two deliberate differences:
# (1) SHORT attempts count — a run-timeout / liveness cutoff is a
# cutoff however brief (Mike's spec), so there is no SEALLESS_MIN_
# ATTEMPT_MIN floor here; (2) banked-progress attempts are exempt
# (banked_exempt, same as seal-less/empty-diff): a continuation that
# banked progress is normal work, not a cutoff. Worker-less kinds
# (pick-expired / spawn-failed / first-heartbeat-miss) never count —
# no worker was cut off. Voluntary done/block ends reset the counter.
# At CUTOFF_ESCALATION_THRESHOLD the task is ESCALATED, exactly once
# (guard: cutoff_escalated_at): the row is stamped, the picker never
# picks it again (no fourth worker generation), render_board labels
# it, and ONE hand-off drop is written to ~/hooks/state/followon-
# drops/ for the escalation seat.
# ROUTING (PRIORITY AMENDMENT, Mike, Dec 11, 2026, 8:11 AM CT): the
# hand-off routes to DUET by default whenever live-testing work is
# open — Iris (parent seat) is the only seat that can run live server
# testing, so live testing outranks picking up an escalated task.
# Only when NO live-testing work is open does the hand-off route to
# the parent seat (Iris takes it herself when she is free).
CUTOFF_ESCALATION_THRESHOLD = 3
CUTOFF_KINDS = ("fence", "release")


def live_testing_open(tasks, exclude_id=None):
    """Ids of open (Waiting/Doing) tasks that are live server testing:
    session-class rows (the session seat joins the live server) and
    rows whose id/title names live testing/proof work. [] = none."""
    out = []
    for t in tasks or []:
        if not isinstance(t, dict) or t.get("id") == exclude_id:
            continue
        if t.get("state") not in ("Waiting", "Doing"):
            continue
        if t.get("resource_class") == "session" or \
                t.get("secondary_resource_class") == "session":
            out.append(t["id"])
            continue
        blob = ((t.get("id") or "") + " " + (t.get("title") or "")).lower()
        if "live" in blob and ("test" in blob or "proof" in blob):
            out.append(t["id"])
    return out


def escalation_route(tasks, task):
    """(route, live_ids): 'duet' whenever live-testing work is open,
    else 'parent-seat' (PRIORITY AMENDMENT, Dec 11, 2026)."""
    live_ids = live_testing_open(tasks, exclude_id=(task or {}).get("id"))
    return ("duet", live_ids) if live_ids else ("parent-seat", live_ids)


def reserved_blocker(task, route):
    """Belt-and-braces blocker stamped by a cutoff-escalation verdict
    (SYSFIX-EXHAUSTION-RESERVED-20261215): names the reserved lane so
    the row buckets as Blocked even in a checker without the reserved
    bucket. Type 'mike' is deliberate: it is the one human-seat blocker
    type — evaluable as a human review (picker stamps
    blocker_checked_at every cycle, category 'review', no 72h timed
    escalation), and the reserved lane IS a human seat (parent seat /
    Duet). 'reserved_lane' + 'cutoff_escalated' also mark the row
    reserved for any checker that reads the blocker."""
    route = route or "parent-seat"
    lane = "Duet (escalation seat)" if route == "duet" else "parent seat (Iris)"
    return {
        "type": "mike",
        "name": f"reserved-parent-or-duet ({route})",
        "what": (f"ESCALATED after {task.get('cutoff_deaths')} cutoffs — "
                 f"reserved for {lane}; no fourth fleet-worker generation. "
                 f"The reserved lane carries this row to Done or a true blocker."),
        "reserved_lane": route,
        "cutoff_escalated": True,
    }


def write_cutoff_escalation_drop(task, route, live_ids):
    """Write the ONE escalation hand-off drop (D228 shape) into
    ~/hooks/state/followon-drops/. Returns the path, or None on OSError
    (the ledger stamp + feed line still carry the escalation)."""
    import time as _time
    try:
        drops = os.path.join(os.path.expanduser("~"),
                             "hooks/state/followon-drops")
        os.makedirs(drops, exist_ok=True)
        progress_path = os.path.join(
            FLEET_DIR, f"work-{task['id']}", "PROGRESS.md")
        progress_state = "no PROGRESS.md on file"
        try:
            with open(progress_path, encoding="utf-8") as fh:
                progress_state = fh.read()[-2000:]
        except OSError:
            pass
        if route == "duet":
            follow_on = (
                f"ESCALATED after {task.get('cutoff_deaths')} cutoffs — "
                f"{task['id']} ({task.get('title') or ''}): NO fourth "
                f"fleet-worker generation. Route: DUET (priority rule, "
                f"Mike Dec 11, 2026: live-testing work is open "
                f"[{', '.join(live_ids) or 'none'}], and live server "
                f"testing outranks the escalated task at the parent "
                f"seat, so Duet takes the escalation). Duet: inspect "
                f"the task's PROGRESS.md state (carried in this drop's "
                f"evidence note / the work dir), decide finish-or-"
                f"rework, and hand the parent seat a verdict.")
            owner_lane = "duet (escalation seat — live testing open)"
        else:
            follow_on = (
                f"ESCALATED after {task.get('cutoff_deaths')} cutoffs — "
                f"{task['id']} ({task.get('title') or ''}): NO fourth "
                f"fleet-worker generation. Route: PARENT SEAT / Iris "
                f"(priority rule, Mike Dec 11, 2026: no live-testing "
                f"work is open, so Iris is free and takes the escalated "
                f"task herself; if live-testing work opens, hand it to "
                f"Duet instead). Inspect the task's PROGRESS.md state "
                f"and carry it to Done or a true blocker.")
            owner_lane = "parent-seat (Iris — no live testing open)"
        drop = {
            "item": task["id"],
            "follow_on": follow_on,
            "owner_lane": owner_lane,
            "evidence": progress_path,
            "created_at": now_iso(),
            "cutoff_escalation": {
                "cutoffs": task.get("cutoff_deaths"),
                "route": route,
                "live_testing_open": live_ids,
                "progress_state_tail": progress_state,
            },
        }
        path = os.path.join(drops, f"drop-{int(_time.time() * 1000)}.json")
        tmp = path + ".tmp"
        with open(tmp, "w", encoding="utf-8") as fh:
            json.dump(drop, fh, indent=1)
        os.rename(tmp, path)
        return path
    except OSError:
        return None

# GIT CHECKPOINT + EMPTY-DIFF COUNTER (SYSFIX-GIT-CHECKPOINT-20261207,
# Dec 7, 2026 — Duet consultation, Mike-directed): build-task progress
# lives in the source tree. A build worker records its attempt-start
# HEAD via `checkpoint-baseline` (task["checkpoint_baseline"]) and each
# git checkpoint commit via `checkpoint` (task["checkpoint"], see
# git_checkpoint.py). An attempt on such a checkpoint-tracked task that
# ends by fence/release with NO checkpoint advancement — no checkpoint
# stamp for that generation with a head != baseline head, and the repo
# HEAD (when readable) still == baseline head — is an EMPTY-DIFF death:
# the worker's progress, if any, lived only in its uncommitted tree
# and died with it. It counts on its OWN counter (empty_diff_attempts),
# independent of clock AND of the seal-less counter (a build attempt
# can be both seal-less and empty-diff; they are different signatures
# with different fixes). At EMPTYDIFF_HOLD_THRESHOLD the breaker trips
# with the single deduped cause "empty-diff:no-checkpoint"
# (breaker_cause checks empty-diff BEFORE its clock scan, like
# seal-less). The durable signature for the recurrence counter is the
# release_history entry's `empty_diff: true` stamp ->
# `empty-diff:<clock>`. Tasks with no checkpoint_baseline are not
# build-tracked and never count; worker-less kinds never count;
# voluntary done/block ends reset the counter, as does _release_hold.
# Unlike seal-less there is NO short-attempt exemption: a baseline is
# recorded before the first edit, so even a short build attempt had
# the chance to checkpoint its first verified sub-step.
EMPTYDIFF_HOLD_THRESHOLD = 2
EMPTYDIFF_KINDS = ("fence", "release")


# PROGRESS-RENEWAL (SYSFIX-PROGRESS-RENEWAL-20261210, Dec 10, 2026;
# design: ~/workspace/progress-renewal-20261210/BRIEF.md + PROGRESS.md,
# structural hardening from attempt 2): a build attempt that BANKS real
# progress in a ~3-min window renews its lease instead of dying on the
# clock. Signals, strongest first:
#   strong "checkpoint" — the generation's git checkpoint HEAD advanced
#       past the head recorded at the last progress check (a real diff
#       is already enforced by record_checkpoint: head != baseline).
#   strong "artifact" — the task's registered progress artifact
#       (task["progress_artifact"], or the path passed to
#       progress-check) changed content hash since the last check. The
#       artifact must be a substantive file (>= PROGRESS_MIN_ARTIFACT_
#       BYTES); PROGRESS.md itself NEVER counts (its hash churn is the
#       bookkeeping, not the work). First sighting in a generation only
#       counts when the file was modified at/after this attempt's start.
#   weak "step" — a heartbeat carrying a NEW step label. NEVER renews
#       two windows in a row: if the previous renewal for this
#       generation was the weak signal, a step change alone does not
#       renew again (label rotation is gameable; real work is not).
# All progress state is GENERATION-SCOPED (task["progress_renewal"]
# carries the generation it belongs to): a zombie generation's signals
# never renew a successor's lease, and every progress-check write goes
# through check_generation, so a stale gen is REFUSED outright.
# CAP: PROGRESS_MAX_WINDOWS consecutive renewed windows per generation
# (~90 min at one window per ~3 min — today's TOTAL_BUDGET_MIN shape);
# at the cap, progress-check reports CAP-REACHED and does not renew —
# the parent seat decides from the progress file. One window with NO
# progress signal resets consecutive_windows to 0 and normal rules
# resume (fence / breaker as before).
# BREAKER INTERACTION: an attempt that banked progress (any renewed
# window this generation, or a checkpoint advance) is EXEMPT from the
# seal-less and empty-diff counters in record_attempt_release — banked
# progress is a normal attempt end, not a strike.
PROGRESS_WINDOW_MIN = 3
PROGRESS_MAX_WINDOWS = 30
PROGRESS_MIN_ARTIFACT_BYTES = 200
PROGRESS_ARTIFACT_EXCLUDE = ("PROGRESS.md",)


def _progress_sha256(path):
    import hashlib
    try:
        h = hashlib.sha256()
        with open(path, "rb") as fh:
            for chunk in iter(lambda: fh.read(65536), b""):
                h.update(chunk)
        return h.hexdigest()
    except OSError:
        return None


def progress_state(task, generation):
    """The generation-scoped progress_renewal dict for `generation`,
    or a fresh zero state when the row's state belongs to another
    generation (a successor never inherits a zombie's renewals)."""
    try:
        gen = int(generation)
    except (TypeError, ValueError):
        gen = -1
    pr = task.get("progress_renewal")
    if isinstance(pr, dict) and int(pr.get("generation") or -1) == gen:
        return pr
    return {"generation": gen, "windows": 0, "consecutive_windows": 0,
            "last_signal": None, "last_at": None, "last_step": None,
            "last_checkpoint_head": None, "last_artifact_hash": None,
            "last_artifact_path": None, "banked": False}


def attempt_banked_progress(led_data, task, generation):
    """True iff THIS generation banked progress: a renewed progress
    window, or a git checkpoint advance (attempt_had_checkpoint)."""
    pr = progress_state(task, generation)
    if pr.get("banked") or int(pr.get("windows") or 0) > 0:
        return True
    return attempt_had_checkpoint(led_data, task, generation)


def evaluate_progress(led_data, task, generation, artifact_path=None, now=None):
    """Evaluate one progress window for `generation`. PURE (no row
    mutation): returns {progress, signal, strong, detail, artifact_hash,
    artifact_path, checkpoint_head}. Ledger.record_progress applies it."""
    from datetime import datetime, timezone
    now = now or datetime.now(timezone.utc)
    pr = progress_state(task, generation)
    try:
        gen = int(generation)
    except (TypeError, ValueError):
        gen = -1
    # strong: checkpoint HEAD advanced past the last recorded check
    cp = task.get("checkpoint") if isinstance(task.get("checkpoint"), dict) else {}
    cp_head = None
    if int(cp.get("generation") or -1) == gen and cp.get("head") \
            and cp.get("head") != pr.get("last_checkpoint_head") \
            and attempt_had_checkpoint(led_data, task, gen):
        cp_head = cp.get("head")
    # strong: registered artifact content changed
    art = artifact_path or task.get("progress_artifact")
    art_hash = art_path = None
    if art:
        p = os.path.expanduser(str(art))
        base = os.path.basename(p)
        if base not in PROGRESS_ARTIFACT_EXCLUDE and os.path.isfile(p) \
                and os.path.getsize(p) >= PROGRESS_MIN_ARTIFACT_BYTES:
            h = _progress_sha256(p)
            if h and h != pr.get("last_artifact_hash"):
                if pr.get("last_artifact_hash") is not None:
                    art_hash, art_path = h, p
                else:
                    # first sighting this generation: counts only when
                    # the file moved at/after this attempt's start
                    start = parse_iso(task.get("doing_since")) if task.get("doing_since") else None
                    if start is None or os.path.getmtime(p) >= start.timestamp():
                        art_hash, art_path = h, p
    if cp_head:
        return {"progress": True, "signal": "checkpoint", "strong": True,
                "detail": f"checkpoint head advanced to {cp_head}",
                "artifact_hash": art_hash, "artifact_path": art_path,
                "checkpoint_head": cp_head}
    if art_hash:
        return {"progress": True, "signal": "artifact", "strong": True,
                "detail": f"artifact content changed: {art_path}",
                "artifact_hash": art_hash, "artifact_path": art_path,
                "checkpoint_head": cp_head}
    # weak: new step label — never two windows in a row. Requires a
    # recorded baseline (pr["last_step"] set by a prior progress-check
    # or by the heartbeat baseline capture): with no baseline there is
    # no observed CHANGE, only the label the row was created with —
    # a creation label is not progress (SYSFIX-PROGRESS-RENEWAL fix,
    # attempt 4: the PROGRESS.md-exclusion test caught exactly this —
    # the excluded artifact fell through to the weak signal on the
    # row's untouched "boot" step).
    step = task.get("current_step")
    if step and pr.get("last_step") is not None and step != pr.get("last_step") and pr.get("last_signal") != "step":
        return {"progress": True, "signal": "step", "strong": False,
                "detail": f"new step label: {str(step)[:80]}",
                "artifact_hash": None, "artifact_path": None,
                "checkpoint_head": None}
    return {"progress": False, "signal": None, "strong": False,
            "detail": "no checkpoint advance, no artifact change, no usable step change",
            "artifact_hash": None, "artifact_path": None, "checkpoint_head": None}


def progress_renewal_live(task, now=None):
    """True iff this row's CURRENT generation has an unbroken chain of
    renewed progress windows whose last renewal landed within two
    progress windows (2 x PROGRESS_WINDOW_MIN). The picker must not
    lease-flag such a row: its worker is banking progress on schedule,
    and the renewal — not a heartbeat — is its liveness proof."""
    from datetime import datetime, timezone
    pr = progress_state(task, task.get("assignment_generation"))
    if int(pr.get("consecutive_windows") or 0) <= 0 or not pr.get("last_at"):
        return False
    last = parse_iso(pr["last_at"])
    if last is None:
        return False
    now = now or datetime.now(timezone.utc)
    return (now - last).total_seconds() <= PROGRESS_WINDOW_MIN * 2 * 60


def attempt_had_checkpoint(led_data, task, generation):
    """True iff this attempt advanced the source tree past its
    checkpoint baseline: a ledger checkpoint stamp for `generation`
    whose head differs from the baseline head, or the baseline repo's
    live HEAD differing from the baseline head. False when the task
    is not checkpoint-tracked (no baseline) — callers must check the
    baseline separately before treating False as an empty diff."""
    base = task.get("checkpoint_baseline")
    if not isinstance(base, dict):
        return False
    base_head = base.get("head")
    try:
        gen = int(generation)
    except (TypeError, ValueError):
        gen = None
    cp = task.get("checkpoint")
    if isinstance(cp, dict) and gen is not None \
            and int(cp.get("generation") or -1) == gen \
            and cp.get("head") and cp.get("head") != base_head:
        return True
    repo = base.get("repo")
    if repo:
        try:
            import subprocess as _sp
            r = _sp.run(["git", "-C", str(repo), "rev-parse", "HEAD"],
                        capture_output=True, text=True, timeout=5)
            live = r.stdout.strip() if r.returncode == 0 else None
            if live and live != base_head:
                return True
        except Exception:
            pass
    return False


def attempt_age_min(task, at=None):
    """Minutes from THIS attempt's start to `at` (default now).

    ATTEMPT SCOPING (SYSFIX-BREAKER-SEALLESS-DEATH-WITHOUT-SEAL-R3,
    Dec 10, 2026): spawned_at / first_heartbeat_at are only stamped at
    spawn / first heartbeat and are NOT cleared when an attempt ends,
    so after a re-pick they still carry the PREVIOUS attempt's times.
    The original priority order (spawned_at first) therefore measured
    a fresh attempt from its predecessor's spawn: specimen
    FO-DROP-1796891273469 gen 8 was picked 14:51:05Z, never spawned,
    and liveness-fenced 14:54:43Z — a 3.6-min worker-less pick — but
    attempt_age_min read the gen-6 spawned_at (14:34:10Z), computed
    20.5 min, passed the 20-min fair-chance floor, and counted a full
    seal-less death that tripped the breaker. Fix: doing_since is
    re-stamped at every Doing flip (the current attempt's start);
    spawn/heartbeat stamps OLDER than doing_since belong to a previous
    attempt and are ignored. When a stamp for the current attempt
    exists it is the attempt start (spawn follows the pick); otherwise
    doing_since itself is. None when no usable start stamp exists."""
    from datetime import datetime, timezone
    doing = parse_iso(task.get("doing_since")) if task.get("doing_since") else None
    start = None
    stamp = task.get("spawn_stamp") if isinstance(task.get("spawn_stamp"), dict) else {}
    for cand in (stamp.get("at"), task.get("spawned_at"),
                 task.get("first_heartbeat_at")):
        c = parse_iso(cand) if cand else None
        if c is not None and (doing is None or c >= doing):
            start = c
            break
    if start is None:
        start = doing
    if start is None:
        return None
    end = at or datetime.now(timezone.utc)
    return (end - start).total_seconds() / 60.0


def attempt_had_live_worker(task):
    """True iff THIS attempt demonstrably had a live worker: a worker
    handle on the row, a spawn stamp, or a first heartbeat stamped at
    or after this attempt's doing_since. A picked-but-never-spawned
    attempt (picker pick, session seat busy, spawner never stamped it)
    has none of these — its ending is a dispatch gap, not a worker
    death (R3, same specimen as attempt_age_min above: gen 8's fence
    record carried worker=None and no spawn ever occurred)."""
    if task.get("worker"):
        return True
    # FENCE-RECORD EVIDENCE (R3 completion, parent seat, Dec 10, 2026):
    # fence() preserves the worker in the pending fence record BEFORE
    # clearing worker/spawn_stamp, then calls record_attempt_release —
    # so by release time the row's own stamps are gone and only the
    # fence record (and first_heartbeat_at, never cleared) still prove
    # the attempt had a worker. Without this check every fenced death
    # of a spawned-but-never-heartbeated worker was misread as
    # worker-less and never counted.
    pf = pending_fence(task)
    if pf is not None and pf.get("worker"):
        return True
    if isinstance(task.get("spawn_stamp"), dict) and task["spawn_stamp"].get("at"):
        return True
    fh = parse_iso(task.get("first_heartbeat_at")) if task.get("first_heartbeat_at") else None
    if fh is None:
        return False
    doing = parse_iso(task.get("doing_since")) if task.get("doing_since") else None
    return doing is None or fh >= doing

def _seal_filename(task_id, generation):
    import re as _re
    safe = _re.sub(r"[^A-Za-z0-9_.-]+", "-", str(task_id)).strip("-")
    return f"seal-{safe}-g{int(generation)}.json"

def attempt_had_seal(led_data, task, generation):
    """True iff the attempt at `generation` left a seal: row stamp,
    ledger seal event, or seal file in seals/ (any closer subdir)."""
    try:
        gen = int(generation)
    except (TypeError, ValueError):
        return False
    stamp = task.get("seal")
    if isinstance(stamp, dict) and int(stamp.get("generation") or -1) == gen:
        return True
    if int(task.get("sealed_generation") or -1) == gen:
        return True
    for ev in (led_data or {}).get("events", []):
        if ev.get("task_id") == task.get("id") and ev.get("kind") == "seal" \
                and f"gen {gen} " in str(ev.get("detail") or ""):
            return True
    fname = _seal_filename(task.get("id"), gen)
    seals_root = os.path.join(FLEET_DIR, "seals")
    for sub in ("", "processed-by-closer", "rejected-by-closer"):
        if os.path.exists(os.path.join(seals_root, sub, fname)):
            return True
    return False
_CLOCK_ALIASES = {"parent": "parent-run-timeout", "parent-timeout": "parent-run-timeout",
  "parent_run_timeout": "parent-run-timeout", "worker": "worker-budget",
  "call-timeout": "worker-budget", "call_timeout": "worker-budget", "timed-call": "worker-budget",
  "spawner": "spawner-timeout", "pick-expiry": "spawner-timeout", "first-heartbeat": "spawner-timeout",
  "clean": "clean-finish", "done": "clean-finish", "finished": "clean-finish"}

def normalize_clock(value):
    if not value: return None
    v = str(value).strip().lower().replace("_", "-")
    if v in CLOCKS: return v
    return _CLOCK_ALIASES.get(v)

def classify_clock(text, default="other"):
    """Map free release text to a canonical clock (deterministic)."""
    e = (text or "").lower()
    if "spawner" in e or "unspawned pick" in e or "first-heartbeat" in e or "first heartbeat" in e: return "spawner-timeout"
    if "parent" in e: return "parent-run-timeout"
    if "clean" in e or "done" in e and "finish" in e: return "clean-finish"
    if "worker-budget" in e or "call-timeout" in e or "call timeout" in e or "timed_call" in e or "timed call" in e or "hung" in e or "budget" in e: return "worker-budget"
    if "timeout" in e or "timed out" in e: return "parent-run-timeout"
    return default

def declared_call_max_min(task):
    v = task.get("max_call_min")
    if isinstance(v, (int, float)) and v > 0:
        return float(v)
    return float(CALL_MAX_MIN.get(task.get("resource_class"), 90))


def pending_fence(task):
    f = task.get("fence")
    if isinstance(f, dict) and f.get("at") and not f.get("freed_at"):
        return f
    return None


ENDED_REGISTRY_STATUSES = ("ended", "gone", "done", "closed", "completed",
                           "failed", "interrupted", "cancelled", "canceled")

# FENCE-WHY EVIDENCE (SYSFIX-WATCHER-FENCE-FREE-GAP-20261206): a fence is
# only stamped after a liveness verdict. When that verdict — recorded in
# the fence's own `why` — was "the worker is gone/ended", the fence
# itself IS registry evidence that the worker has ended: the same check
# that justified FENCE satisfies FREE condition (a). Without this, a
# fence stamped *because* the worker was verified gone could sit unfreed
# until the call-max fallback merely because no later seat re-observed
# the (already vanished) worker in a scope-limited registry view.
_FENCE_WHY_ENDED = ("worker gone", "worker ended", "worker finished",
                    "worker not found", "worker is gone", "worker has ended",
                    "no longer running", "not in registry", "absent from registry")


def fence_why_says_ended(fence):
    why = str((fence or {}).get("why") or "").lower()
    return any(p in why for p in _FENCE_WHY_ENDED)


def fence_free_due(task, now=None, registry=None):
    """(due, reason): FREE is due when (a) the registry shows the fenced
    worker ended (registry maps worker_id -> status; any terminal status
    in ENDED_REGISTRY_STATUSES counts — a failed/interrupted worker has
    ended and cannot act), (b) the fence's own recorded liveness verdict
    says the worker was already gone/ended when the fence was stamped, or
    (c) the declared call maximum has elapsed since the fence.
    Registry-alive or unknown + no ended verdict + max not elapsed = NOT due."""
    from datetime import datetime, timezone
    f = pending_fence(task)
    if f is None:
        return (False, "no pending fence")
    worker = f.get("worker")
    if registry and worker and str(registry.get(worker, "")).lower() in ENDED_REGISTRY_STATUSES:
        return (True, f"registry shows worker {worker} ended")
    if fence_why_says_ended(f):
        return (True, f"fence verdict already recorded worker ended: {f.get('why')}")
    now = now or datetime.now(timezone.utc)
    fat = parse_iso(f.get("at")) if "parse_iso" in globals() else None
    if fat is not None:
        elapsed = (now - fat).total_seconds() / 60.0
        max_min = float(f.get("call_max_min") or declared_call_max_min(task))
        if elapsed >= max_min:
            return (True, f"declared call maximum elapsed since fence ({elapsed:.1f}m >= {max_min:.0f}m)")
        return (False, f"worker not shown ended; {elapsed:.1f}m of {max_min:.0f}m call maximum elapsed")
    return (False, "fence has no timestamp")


def validate_resource_classes(primary, secondary):
    """Validate a (primary, secondary) pair (Fable #13). Raises ValueError
    unless: primary is a known class; secondary is None or a known class;
    and secondary != primary (a task never leases the same slot twice —
    that would either double-count one cap or grant itself a phantom
    second lease)."""
    if primary not in LEASE_CAPS:
        raise ValueError(f"resource_class {primary!r} not in {sorted(LEASE_CAPS)}")
    if secondary is not None:
        if secondary not in LEASE_CAPS:
            raise ValueError(f"secondary_resource_class {secondary!r} not in {sorted(LEASE_CAPS)}")
        if secondary == primary:
            raise ValueError(
                f"secondary_resource_class {secondary!r} duplicates resource_class — "
                "a dual-resource task must name two DIFFERENT classes")
    return True
# FIRST-HEARTBEAT DEADLINE (Fable #5, Dec 6, 2026): after a worker is
# spawned (mark-spawned), its FIRST heartbeat must land within this many
# minutes. A spawn that never heartbeats is indistinguishable from a
# silent spawn failure, so the picker watch reverts such a task to
# Waiting and counts a strike (dispatch_failures; 2 strikes trip the
# shared circuit breaker). This is the ONE case the watch reverts
# without a liveness check: no heartbeat ever arrived, so there is no
# proven-live worker to protect (contrast Duet correction 1, which
# covers stale heartbeats AFTER a first heartbeat was received).
FIRST_HEARTBEAT_MIN = 3

# SPAWNER/WATCHER SPLIT (Fable round 2, Dec 6, 2026 —
# SYSFIX-FABLE2-SPAWNER-WATCHER-SPLIT-20261206): the old fleet-dispatch
# seat both spawned workers AND watched them, so a run waited on / was
# coupled to the workers it spawned. The split:
# - SPAWNER (cron fleet-spawner, 2 min, hard timeout 120 s): picker ->
#   handoff -> per pick, under the ledger lock: confirm the pick's
#   generation is current AND no spawn stamp exists -> write the spawn
#   stamp FIRST (spawn_stamp {at, run_id, generation}) -> spawn the
#   worker -> mark-spawned records the handle into the stamp. Stamp
#   BEFORE spawn: a death between stamp and spawn leaves a
#   stamp-with-no-worker (reverted by the pick expiry below, NO strike);
#   the reverse order risks two workers on one task.
# - FIRST-HEARTBEAT CLOCK STARTS AT THE SPAWN STAMP: stamp_spawn stamps
#   spawned_at + first_heartbeat_deadline_at = stamp + FIRST_HEARTBEAT_MIN,
#   so a worker's deadline never predates its stamp.
# - UNSPAWNED PICK EXPIRY: a Doing/awaiting-dispatch row (picked, no
#   worker) older than PICK_EXPIRY_MIN minutes reverts to Waiting with
#   NO strike (picker.py) — a Spawner outage must not quarantine
#   innocent tasks. Its handoff pick is pruned in the same picker run.
# - WATCHER (cron fleet-watcher, 2 min offset 1 min, hard timeout 180 s):
#   liveness sweep on flagged leases -> kill/reset/release via the
#   recorded handles -> Done rows carrying evidence but no reported
#   stamp (reported_at) get ONE batched report -> mark-reported stamps
#   them. Reports come from a ledger diff, so a Watcher outage delays
#   reports but never loses them.
# - STALE-GENERATION WRITES: heartbeat/done/block already refuse a
#   --gen that differs from the current assignment generation (Fable
#   #7); stamp-spawn refuses the same way, so a zombie Spawner run from
#   an older generation cannot stamp over the current assignee.
PICK_EXPIRY_MIN = 4

# BLOCKER MAX AGE + REVIEW DATES (Fable #11, Dec 6, 2026): the 6h
# recheck-stale alarm (Duet correction 4) only catches rechecks that STOP
# RUNNING. A person/outside/event blocker whose recheck keeps succeeding
# could otherwise sit forever. So:
# - TIMED blockers (person / outside / event — every non-date,
#   non-mike blocker on a non-parked row) get a hard max age: at
#   BLOCKER_MAX_AGE_H hours after blocked_at the picker watch escalates
#   the row to Mike (escalated_to_mike + waiting_on_mike, one alarm
#   event + feed line). The blocker itself is NOT cleared — Mike decides.
# - REVIEW blockers (type mike, any blocker on a parked-priority row,
#   and Waiting rows with waiting_on_mike=True) are intentional
#   long-holds, so instead of the 72h escalation they carry a
#   script-visible review_at date: MIKE_REVIEW_DAYS for mike /
#   waiting-on-Mike rows, PARKED_REVIEW_DAYS for parked rows. When
#   review_at passes, the watch stamps a review-due alarm (max 1/day/row)
#   and rolls review_at forward by the same period, so the row is
#   re-surfaced on a cadence instead of sitting silently forever (the
#   money-sinks parked row had no review date and no nudge).
# - DATE blockers are exempt from both: their date IS the testable
#   recheck and the picker auto-unblocks when it passes.
BLOCKER_MAX_AGE_H = 72
MIKE_REVIEW_DAYS = 7
PARKED_REVIEW_DAYS = 30


def parse_iso(ts):
    if not ts:
        return None
    try:
        return datetime.fromisoformat(str(ts).replace("Z", "+00:00"))
    except ValueError:
        return None


def first_heartbeat_deadline(task):
    """The deadline for a spawned task's first heartbeat, or None when the
    task was never recorded as spawned via mark-spawned (legacy rows are
    never reverted on a deadline nobody stamped for them)."""
    dl = parse_iso(task.get("first_heartbeat_deadline_at"))
    if dl is not None:
        return dl
    spawned = parse_iso(task.get("spawned_at"))
    if spawned is None:
        return None
    from datetime import timedelta
    return spawned + timedelta(minutes=FIRST_HEARTBEAT_MIN)


def first_heartbeat_overdue(task, now=None):
    """True iff the task is Doing/working with a named worker, was
    recorded spawned, has NEVER heartbeated, and its ~3-min first-
    heartbeat deadline has passed."""
    if task.get("state") != "Doing" or task.get("substage") != "working":
        return False
    if not task.get("worker") or task.get("first_heartbeat_at"):
        return False
    dl = first_heartbeat_deadline(task)
    if dl is None:
        return False
    return (now or datetime.now(timezone.utc)) > dl


def now_iso():
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


# ---- DONE GATE (Fable #9, Dec 6, 2026) ----
# mark_done used to check only that the evidence path EXISTS: an empty,
# stale, shared, or wrong-task record passed. The strengthened gate
# requires ALL of the following, and refuses the write otherwise:
#   1. the path is a regular file that exists at write time;
#   2. NON-EMPTY: size > 0 and the content is not whitespace-only;
#   3. FRESH: the file's mtime is NEWER than the task's Doing flip
#      (the moment this attempt started — picker pick / Doing set_state
#      stamps `doing_since`; legacy rows fall back to state_changed_at
#      while still Doing, then spawned_at / created_at);
#   4. CARRIES THE TASK ID: the file's text contains the task id verbatim
#      (a record written for another task, or for no task, fails);
#   5. UNIQUE: the resolved path is not the evidence of any OTHER Done
#      task (the V67/V69 specimen: two Done rows, one shared record).
# validate_done_evidence() is the single implementation: mark_done
# enforces it at write time, and done_recheck.py audits Done rows with
# it (in audit mode a Done row has no live Doing flip, so freshness is
# evaluated against its stamped doing_since when one was recorded).

def doing_flip_at(task):
    """When the task's current/last attempt flipped to Doing, or None."""
    for key in ("doing_since", "state_changed_at", "spawned_at", "created_at"):
        dt = parse_iso(task.get(key))
        if dt is not None:
            # state_changed_at only means the Doing flip while the task
            # is still Doing; for a Done row it is the Done time, so a
            # Done row without doing_since has no known flip.
            if key == "state_changed_at" and task.get("state") == "Done":
                continue
            return dt
    return None


# ---------------------------------------------------------------------------
# NO DONE WITHOUT A NEXT (SYSFIX-NO-DONE-WITHOUT-NEXT-20261208, Dec 8, 2026;
# Duet verdict, poke investigation). RELABELLED per Fable's final opinion
# (FO-DROP-1796775164246, Dec 8, 2026): this build is a DONE GATE PLUS A
# BYPASS DETECTOR -- nothing more. The watcher orphan scan only detects
# gate bypass; terminal counting cannot work with derived goal keys
# (goal_key falls back to the row's own id, so there is no still-open
# goal for a terminal close to count against). The actual backstop for
# rowless work, unfiled legs and parked chains is the Fable amendment
# programme in fable_amendments.py (goal rows, plans filed whole,
# delivery gate, parked=pushed, unknown-next triage, break-glass,
# dedupe hardening). Every Done -- from ANY author, parent
# seat included -- must declare `next` in the SAME locked write:
#   {"terminal": true, "reason": "<why nothing follows>"}
# or
#   {"successors": [{"kind": "<kind>", "title": "<title>", ...}, ...]}
# Successor rows are created in that same write, linked to the same parent
# goal (goal_key), deduped on (goal + kind): an existing row with the same
# goal+kind is linked, never duplicated. A second Done on a goal MERGES
# into the first's declaration -- it can never overwrite/drop successors.
# Terminal closes are COUNTED (meta.terminal_closes, and
# meta.terminal_closes_on_open_goal when sibling rows are still open) so
# terminal cannot become the escape hatch; the watcher orphan check is
# the backstop. Proofs/verdicts closed at the parent seat must run as
# ledger rows (this gate only sees rows) -- that precondition is doctrine
# for the parent seat, recorded in README.

def goal_key(task):
    """The parent-goal key a row's successors link to: explicit parent_goal,
    else the drop origin chain root, else the row's own id."""
    return str(task.get("parent_goal") or task.get("drop_origin") or task.get("id") or "")

def _successor_id(task_id, kind, all_tasks):
    base = "NX-" + re.sub(r"[^A-Za-z0-9]+", "-", f"{task_id}-{kind}").strip("-").upper()[:110]
    cand, n = base, 2
    ids = {t.get("id") for t in all_tasks or []}
    while cand in ids:
        cand = f"{base}-{n}"; n += 1
    return cand


# MINT-TIME DEDUPE (DUET-LEG-7-MINT-DEDUPE, Dec 10, 2026): the successor
# key is parent goal + leg/kind -- stored on every minted successor row
# as successor_key = "<parent_goal>|<successor_identity>", where the
# identity is (kind, cleaned normalized title) or an explicit key (Fable
# amendment 7: kind ALONE is never identity -- two distinct successors
# sharing a kind under one goal must NOT merge; test_fable_amendments
# case 10 guards this). The dedupe CHECK runs inside the same locked
# write that would mint (apply_next_decl is only called under the Ledger
# flock) and is LEDGER-WIDE, not goal-scoped: the DUET-FIX-4 twin-close
# finding proved goal_key fragmentation (twin parents carrying different
# parent_goal/drop_origin values) defeats a goal-scoped check, and the
# dual mint paths (D228 drop ingest -> FO-DROP row with no
# successor_identity, Done --next -> NX- row) are invisible to each
# other unless legacy/drop rows are matched by computed identity and
# cleaned title too. A second mint returns/links the existing row and
# creates NOTHING. The exhaustion check is NOT taught to discount twins
# (explicit leg-7 fence): dedupe happens at mint, never at counting.
_LEDGER_ROW_REF = re.compile(r"ledger row\s+([A-Za-z0-9][A-Za-z0-9\-_]*)", re.I)

def clean_successor_title(title):
    """Normalized successor title for identity: whitespace/case folded,
    and the '(ledger row <id>, already waiting)'-style suffix stripped --
    that suffix is a pointer to an existing row, not part of the work's
    identity (DUET-FIX-4 finding (c))."""
    t = re.sub(r"\s+", " ", str(title or "")).strip()
    t = re.sub(r"\s*\(ledger row [^)]*\)\s*$", "", t, flags=re.I)
    t = re.sub(r"\s*\([^)]*already waiting[^)]*\)\s*$", "", t, flags=re.I)
    return t.strip().lower()

def successor_key_for(parent_goal, succ):
    """The stored successor key: parent goal + leg/kind identity."""
    from fable_amendments import successor_identity as _si
    ident_succ = dict(succ)
    if not str(ident_succ.get("key") or "").strip():
        ident_succ["title"] = clean_successor_title(ident_succ.get("title"))
    return f"{parent_goal}|{_si(ident_succ)}"

def _row_successor_identity(row):
    """A row's successor identity: stored, else computed from its
    successor_kind + cleaned title (legacy and drop-ingested rows)."""
    if row.get("successor_identity"):
        return str(row["successor_identity"])
    kind = row.get("successor_kind")
    if kind:
        from fable_amendments import successor_identity as _si
        return _si({"kind": kind, "title": clean_successor_title(row.get("title"))})
    return None

def find_existing_successor(tasks, succ, parent_goal, declaring_id=None):
    """Ledger-wide mint-time dedupe lookup. Returns the existing row a
    successor declaration must LINK instead of minting, or None.
    Order: (1) kind 'existing-row' / an explicit row reference links the
    NAMED row; (2) exact successor_identity (ledger-wide); (3) stored
    successor_key (parent goal + leg/kind); (4) computed legacy identity;
    (5) cleaned-title match (len>=15) against successor/drop rows -- the
    cross-path FO-DROP <-> NX- twin catcher."""
    tasks = tasks or []
    by_id = {t.get("id"): t for t in tasks}
    kind = str(succ.get("kind") or "").strip()
    # (1) existing-row is a LINK, not a mint (DUET-FIX-4 finding (c)).
    named = None
    for field in ("existing_id", "row_id", "task_id", "id", "key"):
        v = str(succ.get(field) or "").strip()
        if v and v in by_id and v != declaring_id:
            named = by_id[v]; break
    if named is None:
        m = _LEDGER_ROW_REF.search(str(succ.get("title") or "") + " " + str(succ.get("note") or ""))
        if m and m.group(1) in by_id and m.group(1) != declaring_id:
            named = by_id[m.group(1)]
    if named is not None and (kind.lower() == "existing-row" or named is not None and _LEDGER_ROW_REF.search(str(succ.get("title") or ""))):
        return named
    from fable_amendments import successor_identity as _si
    ident_succ = dict(succ)
    if not str(ident_succ.get("key") or "").strip():
        ident_succ["title"] = clean_successor_title(ident_succ.get("title"))
    ident = _si(ident_succ)
    skey = successor_key_for(parent_goal, succ)
    title_norm = clean_successor_title(succ.get("title"))
    for t in tasks:
        if declaring_id and t.get("id") == declaring_id:
            continue
        if t.get("successor_key") and t.get("successor_key") == skey:
            return t
        rident = _row_successor_identity(t)
        if rident and rident == ident:
            return t
    if len(title_norm) >= 15:
        for t in tasks:
            if declaring_id and t.get("id") == declaring_id:
                continue
            if not (t.get("successor_kind") or t.get("drop_origin") or str(t.get("id") or "").startswith(("FO-", "NX-"))):
                continue
            if clean_successor_title(t.get("title")) == title_norm:
                return t
        # (6) FUZZY LIVE-ROW DEDUPE (FO-DROP-1797298638091): the
        # specimen FO-DROP-1797296602994 carried the same session work
        # under a LONGER title (short successor title + elaboration),
        # so exact identity/title missed it and a desk NX- twin was
        # minted. Containment/core-title match, LIVE rows only
        # (Waiting/Doing) -- a Done historical row must not swallow a
        # genuinely new mint via fuzzy matching.
        try:
            from class_infer import titles_match_fuzzy as _fuzzy
        except Exception:
            _fuzzy = None
        if _fuzzy is not None:
            for t in tasks:
                if declaring_id and t.get("id") == declaring_id:
                    continue
                if t.get("state") not in ("Waiting", "Doing"):
                    continue
                if not (t.get("successor_kind") or t.get("drop_origin") or str(t.get("id") or "").startswith(("FO-", "NX-"))):
                    continue
                if _fuzzy(clean_successor_title(t.get("title")), title_norm):
                    return t
    return None

def validate_next_decl(task, nxt, all_tasks):
    """Return problems with a `next` declaration (empty = valid)."""
    if nxt is None:
        return ["no next declaration: a Done must declare next -- successors or terminal with a reason (SYSFIX-NO-DONE-WITHOUT-NEXT-20261208). Fix in-run: re-run with --next='{\"terminal\": true, \"reason\": \"<why nothing follows>\"}' (or a successors declaration), or seal-done with --next first — the seal stashes it for the done fast path. This refusal records no strike (SYSFIX-BREAKER-REFUSED-NO-NEXT-DECLARATION)."]
    if not isinstance(nxt, dict):
        return ["next declaration is not a JSON object"]
    if nxt.get("terminal"):
        if not str(nxt.get("reason") or "").strip():
            return ["next.terminal requires a non-empty reason"]
        return []
    if nxt.get("unknown"):
        # Fable amendment 5 (SMALLER): "next: unknown" is a valid
        # declaration -- it files a leased triage row to the parent seat
        # in apply_next_decl instead of pretending an answer exists.
        return []
    succ = nxt.get("successors")
    if not isinstance(succ, list) or not succ:
        return ["next must be {terminal:true, reason}, {unknown:true}, or {successors:[{kind,title},...]} with at least one successor"]
    probs = []
    for i, s in enumerate(succ):
        if not isinstance(s, dict) or not str(s.get("kind") or "").strip() or not str(s.get("title") or "").strip():
            probs.append(f"successor {i} needs a non-empty kind and title")
    # DEEPDIVE FIX 1 (FO-DROP-1797387300000): relay steps are transitions,
    # not successors. A declaration whose successors are ALL relays
    # ('send brief'/'hand off'/'escalate'/'re-file') is refused: the
    # caller advances the parent row via Ledger.advance_step() and the
    # parent does NOT close — a row closes terminally only when its
    # deliverable exists (terminal reason or a real successor).
    if succ and all(isinstance(s, dict) for s in succ):
        try:
            from deepdive_fixes import is_relay_transition as _is_relay
            if all(_is_relay(s.get("kind"), s.get("title")) for s in succ):
                probs.append("relay-only next refused: 'send brief'/'hand off'/'escalate'/'re-file' are state transitions on the parent row, not successor rows (deepdive fix 1, FO-DROP-1797387300000) — advance the parent with advance_step instead of closing it")
        except ImportError:
            pass
    return probs

def apply_next_decl(led, task, nxt):
    """Apply a VALID next declaration inside the open Ledger write: create
    (deduped) successor rows or record the terminal close + counters.
    Merges into any prior declaration on this row; never overwrites it.
    Returns the stored declaration."""
    gk = goal_key(task)
    prior = task.get("next") if isinstance(task.get("next"), dict) else {}
    if nxt.get("terminal"):
        stored = dict(prior)
        stored.update({"terminal": True, "reason": str(nxt.get("reason") or "").strip(), "goal": gk})
        meta = led.data.setdefault("meta", {})
        meta["terminal_closes"] = int(meta.get("terminal_closes") or 0) + 1
        open_sibs = [t["id"] for t in led.data.get("tasks", [])
                     if t.get("id") != task.get("id") and goal_key(t) == gk
                     and t.get("state") in ("Waiting", "Doing")]
        if open_sibs:
            meta["terminal_closes_on_open_goal"] = int(meta.get("terminal_closes_on_open_goal") or 0) + 1
            led.log_event("terminal-open-goal", task["id"],
                          f"terminal close while goal {gk} still has open rows: {open_sibs}")
        task["next"] = stored
        led.log_event("next", task["id"], f"Done declares TERMINAL for goal {gk}: {stored['reason']}")
        return stored
    if nxt.get("unknown"):
        # Fable amendment 5: unknown next -> ONE leased triage row to
        # the parent seat (deduped per task), filed in this same write.
        tid = _successor_id(task["id"], "triage-unknown", led.data.get("tasks", []))
        existing = next((t for t in led.data.get("tasks", [])
                         if t.get("successor_kind") == "triage-unknown"
                         and t.get("drop_origin") == task["id"]), None)
        if existing is not None:
            tid = existing["id"]
        else:
            led.data["tasks"].append({
                "id": tid, "title": f"Triage: unknown next after {task['id']} — parent seat to determine the follow-on",
                "state": "Waiting", "substage": None, "resource_class": "desk",
                "secondary_resource_class": None, "priority": "system",
                "blocked": False, "blocker": None, "waiting_on_mike": False,
                "hibernated": False, "after": None, "worker": None,
                "lease_expires_at": None, "last_alarm_at": None,
                "created_at": now_iso(), "updated_at": now_iso(), "state_changed_at": now_iso(),
                "evidence": None,
                "source": f"next:unknown triage of {task['id']} (Fable amendment 5, FO-DROP-1796775164246)",
                "note": (f"{task['id']} ended declaring next: unknown"
                         + (f" ({str(nxt.get('reason') or '').strip()})" if str(nxt.get('reason') or '').strip() else "")
                         + ". Parent seat (Iris): determine the real follow-on, file it, and close this triage row."),
                "parent_goal": gk, "goal_id": gk, "successor_kind": "triage-unknown",
                "successor_key": f"triage:{task['id']}", "drop_origin": task["id"],
                "owner_lane": "parent-seat",
            })
            led.log_event("next", task["id"], f"next:unknown -> triage row {tid} filed to parent seat (goal {gk})")
        stored = dict(prior)
        stored.update({"terminal": False, "unknown": True, "goal": gk, "successors": [tid]})
        task["next"] = stored
        return stored
    linked = list(prior.get("successors") or [])
    for s in nxt.get("successors") or []:
        kind = str(s.get("kind")).strip()
        # DEDUPE HARDENING (Fable amendment 7): successor identity is
        # (goal, kind, normalized title) or an explicit key — kind is
        # free text, so kind alone must NOT merge two distinct
        # successors that happen to share a kind under one goal.
        from fable_amendments import successor_identity as _succ_identity
        ident = _succ_identity({**s, "title": clean_successor_title(s.get("title"))}) if not str(s.get("key") or "").strip() else _succ_identity(s)
        # MINT-TIME DEDUPE (DUET-LEG-7): ledger-wide, inside this locked
        # write; a second mint links the existing row, creates nothing.
        dup = find_existing_successor(led.data.get("tasks", []), s, gk, declaring_id=task["id"])
        if dup is not None:
            if dup["id"] not in linked:
                linked.append(dup["id"])
            led.log_event("next", task["id"], f"successor deduped at mint (key {gk}+{ident}) -> existing {dup['id']}")
            continue
        sid = _successor_id(task["id"], kind + "-" + str(s.get("title") or ""), led.data.get("tasks", []))
        # CLASS DERIVED FROM THE FOLLOW-ON WORK (FO-DROP-1797298638091):
        # explicit > kind-is-class > title/note content > owner_lane >
        # desk fallback. Never the predecessor's class, never a blind
        # desk default when kind/content say session/panel (specimen:
        # kind=session successor minted desk, burned 3 desk workers).
        try:
            from class_infer import derive_resource_class as _derive
            _rclass, _rhow = _derive(explicit=s.get("resource_class"), kind=kind,
                                     title=s.get("title"), note=s.get("note"),
                                     owner_lane=s.get("owner_lane"))
        except Exception:
            _rclass, _rhow = (str(s.get("resource_class") or "desk")), "fallback-import-failed"
        row = {
            "id": sid, "title": str(s.get("title")).strip()[:180], "state": "Waiting",
            "substage": None, "resource_class": _rclass,
            "resource_class_how": _rhow,
            "secondary_resource_class": None, "priority": s.get("priority") or "parked",
            "blocked": False, "blocker": None, "waiting_on_mike": False,
            "hibernated": False, "after": None, "worker": None,
            "lease_expires_at": None, "last_alarm_at": None,
            "created_at": now_iso(), "updated_at": now_iso(), "state_changed_at": now_iso(),
            "evidence": None,
            "source": f"no-done-without-next successor of {task['id']} (SYSFIX-NO-DONE-WITHOUT-NEXT-20261208)",
            "note": str(s.get("note") or f"Successor of {task['id']} for goal {gk} (kind {kind})."),
            "parent_goal": gk, "goal_id": gk, "successor_kind": kind,
            "successor_identity": ident, "successor_key": successor_key_for(gk, s),
            "drop_origin": task["id"],
        }
        led.data["tasks"].append(row)
        linked.append(sid)
        led.log_event("next", task["id"], f"successor written in Done write: {sid} (goal {gk}, kind {kind}, identity {ident})")
    stored = dict(prior)
    stored.update({"terminal": False, "goal": gk, "successors": linked})
    task["next"] = stored
    return stored

def validate_waiting_on_mike(question, why_no_doctrine, d_ref=None):
    """WAITING_ON_MIKE FILING GATE (same SYSFIX): a filing must state the
    exact question AND why no standing doctrine answers it. Fable
    amendment 4 (PARKED = PUSHED): a filing must ALSO cite the nearest
    D-number (d_ref, e.g. D210) so the parked question is traceable to
    the decision line it sits nearest."""
    probs = []
    if not str(question or "").strip():
        probs.append("waiting_on_mike filing needs the exact question for Mike (mike_question)")
    if not str(why_no_doctrine or "").strip():
        probs.append("waiting_on_mike filing needs why no standing doctrine answers it (no_doctrine_reason); doctrine-decided outcomes file as decide-and-log")
    if not str(d_ref or "").strip():
        probs.append("waiting_on_mike filing needs the nearest D-number citation (d_ref, e.g. D210) (Fable amendment 4)")
    else:
        import re as _re
        if not _re.match(r"^D\d{1,4}$", str(d_ref).strip()):
            probs.append(f"waiting_on_mike d_ref {d_ref!r} is not a D-number (expected e.g. D210)")
    return probs


def validate_done_evidence(task, evidence, all_tasks, require_fresh=True):
    """Return the list of Done-gate problems with `evidence` for `task`
    (empty list = the record passes all four Fable #9 checks)."""
    problems = []
    if not evidence:
        return ["evidence path does not exist: (empty)"]
    path = os.path.expanduser(str(evidence))
    if not os.path.exists(path):
        return [f"evidence path does not exist: {evidence}"]
    if not os.path.isfile(path):
        return [f"evidence is not a regular file: {evidence}"]
    # 2. non-empty (bytes and non-whitespace content)
    try:
        with open(path, "rb") as fh:
            raw = fh.read()
    except OSError as e:
        return [f"evidence unreadable: {evidence}: {e}"]
    if len(raw) == 0 or not raw.strip():
        problems.append(f"evidence empty: {evidence} has no content")
        text = ""
    else:
        text = raw.decode("utf-8", errors="ignore")
    # 3. fresh: newer than the Doing flip
    if require_fresh:
        flip = doing_flip_at(task)
        if flip is not None:
            mtime = datetime.fromtimestamp(os.path.getmtime(path), tz=timezone.utc)
            if not mtime > flip:
                problems.append(
                    f"evidence stale: {evidence} mtime {mtime.isoformat(timespec='seconds')} "
                    f"is not newer than the Doing flip {flip.isoformat(timespec='seconds')}")
    # 4. carries the task ID
    if task.get("id") and task["id"] not in text:
        problems.append(f"evidence does not carry task id {task['id']}: {evidence}")
    # 5. unique: no OTHER Done task claims the same resolved file
    real = os.path.realpath(path)
    for other in all_tasks or []:
        if other.get("id") == task.get("id") or other.get("state") != "Done":
            continue
        oev = other.get("evidence")
        if not oev:
            continue
        opath = os.path.expanduser(str(oev))
        if os.path.exists(opath) and os.path.realpath(opath) == real:
            problems.append(
                f"evidence not unique: {evidence} is already the evidence "
                f"for Done task {other['id']}")
            break
    return problems



# ---------------------------------------------------------------------------
# BLOCKER RECHECK EVALUABILITY (SYSFIX-BLOCKER-RECHECK-EVALUABILITY-20261207,
# Dec 7, 2026 — Mike catch 7:16 AM). Before this fix the picker evaluated
# exactly three recheck forms (blocker.date, unblock_file, and a
# recheck_trigger of event:task-done:<id>) but ledger_lib.set_blocker
# accepted ANY non-empty recheck_trigger string as "script-testable", and
# direct/legacy rows could carry blocked=True with blocker=None (a
# "boolean blocker"). Those rows could NEVER auto-discharge, yet the
# picker stamped blocker_checked_at=now every cycle, so even the 6h
# recheck-stale alarm and the exhaustion Blocked bucket stayed green
# while the condition had in fact discharged hours earlier (three rows
# hand-unblocked by the parent seat Dec 7: teleporter/Bedrock relay,
# GAP4 party proof, v75 announce).
#
# The fix, in one place so every consumer agrees:
#  * EVALUABLE recheck forms (the ONLY forms set_blocker accepts for a
#    non-mike blocker, and the only forms the picker can discharge):
#      - date:            blocker["date"] = YYYY-MM-DD (or ISO date)
#      - unblock_file:    blocker["unblock_file"] = path; exists -> fire
#      - task-done:       recheck_trigger "event:task-done:<task-id>"
#      - signal:          recheck_trigger "event:<name>" — fires when the
#                         signal file signals/<name>.signal exists in the
#                         fleet dir (dropped by whoever observes the
#                         event, or via `ledger_lib.py signal <name>`);
#                         the picker consumes the signal file on firing.
#                         This turns the previously decorative event:
#                         names already on live rows into a real,
#                         script-evaluable mechanism.
#      - file trigger:    recheck_trigger "file:<path>" / "file-exists:<path>"
#      - date trigger:    recheck_trigger "date:YYYY-MM-DD"
#    The human-prose blocker["recheck"] field is documentation ONLY and
#    is never evaluable by itself.
#  * Everything else — free-text triggers, "reply_watch:...", bare prose,
#    an empty/missing blocker on a blocked row (boolean blocker) — is
#    UNEVALUABLE. The picker does NOT stamp blocker_checked_at for it
#    (no fake "evaluated" stamp), alarms immediately (throttled 1h) with
#    a feed line (active push, not silent ageing), and the exhaustion
#    check buckets it as unbucketed/red. Type "mike" remains the sole
#    intentional exception: a human decision, covered by review_at +
#    the daily nudge, classified evaluable-by-review.
import re as _re

SIGNAL_DIRNAME = "signals"
_SIGNAL_NAME_RE = _re.compile(r"^[A-Za-z0-9][A-Za-z0-9._-]{0,120}$")


def signal_path(name, fleet_dir=None):
    """Path of the signal file for event:<name>, or None if the name is
    not a safe signal name (no path traversal, no separators)."""
    if not name or not _SIGNAL_NAME_RE.match(str(name)) or ".." in str(name):
        return None
    base = fleet_dir or FLEET_DIR
    return os.path.join(base, SIGNAL_DIRNAME, f"{name}.signal")


def _parse_blocker_date(value):
    """Parse a blocker date (YYYY-MM-DD or ISO datetime) -> date or None."""
    if not value:
        return None
    try:
        from datetime import date as _date
        return _date.fromisoformat(str(value)[:10])
    except ValueError:
        return None


def blocker_evaluability(task):
    """Classify a task's blocker recheck. Returns a dict:
    {evaluable, kind, detail} where kind is one of
    date / unblock_file / task-done / signal / file / date-trigger /
    mike-review / none / unevaluable.
    Pure/read-only: firing is evaluate_blocker()'s job."""
    if not task.get("blocked"):
        return {"evaluable": True, "kind": "none", "detail": "not blocked"}
    b = task.get("blocker")
    if not isinstance(b, dict) or not b:
        return {"evaluable": False, "kind": "unevaluable",
                "detail": "boolean blocker: blocked=True with no blocker dict — no recheck exists for the picker to evaluate"}
    if b.get("type") == "mike":
        return {"evaluable": True, "kind": "mike-review",
                "detail": "mike blocker: human decision, covered by review_at + daily nudge"}
    if b.get("date"):
        if _parse_blocker_date(b.get("date")) is not None:
            return {"evaluable": True, "kind": "date", "detail": f"date {b['date']}"}
        return {"evaluable": False, "kind": "unevaluable",
                "detail": f"blocker date {b.get('date')!r} is not a parseable YYYY-MM-DD date"}
    if b.get("unblock_file"):
        return {"evaluable": True, "kind": "unblock_file",
                "detail": f"unblock_file {b['unblock_file']}"}
    trig = str(b.get("recheck_trigger") or "").strip()
    if trig.startswith("event:task-done:"):
        dep = trig.split(":", 2)[2].strip()
        if dep:
            return {"evaluable": True, "kind": "task-done", "detail": f"task {dep} Done"}
        return {"evaluable": False, "kind": "unevaluable",
                "detail": "event:task-done: trigger with no task id"}
    if trig.startswith("event:"):
        name = trig[len("event:"):].strip()
        if signal_path(name):
            return {"evaluable": True, "kind": "signal",
                    "detail": f"signal file signals/{name}.signal"}
        return {"evaluable": False, "kind": "unevaluable",
                "detail": f"event name {name!r} is not a safe signal name"}
    if trig.startswith("file:") or trig.startswith("file-exists:"):
        path = trig.split(":", 1)[1].strip()
        if path:
            return {"evaluable": True, "kind": "file", "detail": f"file {path}"}
        return {"evaluable": False, "kind": "unevaluable",
                "detail": "file: trigger with no path"}
    if trig.startswith("date:"):
        dval = trig[len("date:"):].strip()
        if _parse_blocker_date(dval) is not None:
            return {"evaluable": True, "kind": "date-trigger", "detail": f"date {dval}"}
        return {"evaluable": False, "kind": "unevaluable",
                "detail": f"date: trigger value {dval!r} is not a parseable date"}
    if trig:
        return {"evaluable": False, "kind": "unevaluable",
                "detail": f"recheck_trigger {trig!r} matches no evaluable form "
                          "(allowed: event:task-done:<id>, event:<signal-name>, "
                          "file:<path>, date:YYYY-MM-DD; or use date / unblock_file)"}
    return {"evaluable": False, "kind": "unevaluable",
            "detail": "no script-testable recheck (date / unblock_file / recheck_trigger in an evaluable form); "
                      "the prose 'recheck' field is documentation only"}


def evaluate_blocker(task, tasks_by_id=None, now=None, fleet_dir=None):
    """Actually evaluate a blocked task's recheck once.
    Returns a dict {evaluated, fired, kind, detail, consume_path}:
      evaluated=False -> the picker CANNOT evaluate this recheck; the
        caller must not stamp blocker_checked_at and must surface it.
      fired=True -> the condition discharged; caller unblocks and
        removes consume_path (trigger file) when set."""
    from datetime import datetime as _dt, timezone as _tz
    ev = blocker_evaluability(task)
    out = {"evaluated": ev["evaluable"], "fired": False, "kind": ev["kind"],
           "detail": ev["detail"], "consume_path": None}
    if not ev["evaluable"] or ev["kind"] in ("none", "mike-review"):
        return out
    b = task.get("blocker") or {}
    now = now or _dt.now(_tz.utc)
    try:
        from zoneinfo import ZoneInfo
        local_today = now.astimezone(ZoneInfo("America/Chicago")).date()
    except Exception:
        local_today = now.date()
    kind = ev["kind"]
    if kind == "date":
        out["fired"] = _parse_blocker_date(b.get("date")) <= local_today
    elif kind == "date-trigger":
        dval = str(b.get("recheck_trigger"))[len("date:"):].strip()
        out["fired"] = _parse_blocker_date(dval) <= local_today
    elif kind == "unblock_file":
        path = os.path.expanduser(str(b["unblock_file"]))
        if os.path.exists(path):
            out["fired"] = True; out["consume_path"] = path
    elif kind == "file":
        path = os.path.expanduser(str(b.get("recheck_trigger")).split(":", 1)[1].strip())
        if os.path.exists(path):
            out["fired"] = True; out["consume_path"] = path
    elif kind == "signal":
        name = str(b.get("recheck_trigger"))[len("event:"):].strip()
        path = signal_path(name, fleet_dir)
        if path and os.path.exists(path):
            out["fired"] = True; out["consume_path"] = path
    elif kind == "task-done":
        dep_id = str(b.get("recheck_trigger")).split(":", 2)[2].strip()
        dep = (tasks_by_id or {}).get(dep_id)
        out["fired"] = bool(dep is not None and dep.get("state") == "Done")
    return out


def normalize_blocker(blocker):
    """SYSFIX-BREAKER-REFUSED-BLOCKER-NAME-MISSING-R2 (Dec 11, 2026):
    derive a missing 'name' IN PLACE from prose the dict already carries.

    Recurrence specimen: the held task's gen6 and gen9 workers each first
    tried a direct block with a nameless dict, were refused, then
    self-corrected within seconds via a named seal — but the two
    cumulative refusal strikes tripped the breaker anyway. The Dec 8 fix
    only moved the refusal earlier (seal time); the direct-block path
    still refused a shape whose label is mechanically derivable. When a
    dict carries 'blocker' (legacy prose) or 'note' prose but no 'name',
    the short label the board renders IS that prose, truncated: first
    sentence/line, max 80 chars. Returns True when a name was derived.
    A dict with NO prose source is left nameless — validate_blocker
    still refuses it (and _record_refusal now exempts that refusal from
    breaker strikes; see there)."""
    if not isinstance(blocker, dict):
        return False
    if str(blocker.get("name") or "").strip():
        return False
    for _key in ("blocker", "note"):
        _prose = str(blocker.get(_key) or "").strip()
        if not _prose:
            continue
        _label = _prose.split("\n")[0].strip()
        for _sep in (". ", ": "):
            if _sep in _label:
                _label = _label.split(_sep)[0].strip()
                break
        _label = " ".join(_label.split())[:80].rstrip(" .:") or _label[:80]
        if _label:
            blocker["name"] = _label
            blocker["name_derived"] = True
            return True
    return False


def validate_blocker(blocker, task_id="task"):
    """Validate a blocker dict; raise ValueError with the canonical
    BLOCKED REFUSED message on any problem. May NORMALIZE the dict in
    place via normalize_blocker (R2, Dec 11, 2026): a missing 'name' is
    derived from 'blocker'/'note' prose when present, instead of
    refusing a mechanically-fixable shape.

    SYSFIX-BREAKER-REFUSED-BLOCKER-NAME-MISSING (Dec 8, 2026): this is the
    SINGLE validation used by Ledger.set_blocker, by the seal-block
    pre-validation in the ledger CLI, and by closer.write_seal. Before
    this fix, set_blocker validated but write_seal did not: a worker
    could SEAL a nameless blocker (the Dec 8 attempt-5 seal for
    P-DENFRY-INVENTORY-FIX-20261207 used the legacy shape
    {"type": "mike", "blocker": "<prose>", "recheck_trigger": ...}
    with no "name" key), the seal was stamped as sealed, and the
    refusal only surfaced on the worker's later block fast path —
    where _record_refusal counted it as strike 2 and tripped the
    circuit breaker, quarantining a task whose only fault was a
    malformed blocker key. Validating at seal time refuses the seal
    with NO refusal strike (the write_seal exception path in the CLI
    records none), while the worker is still alive to fix the shape.
    Canonical shape: {"type": <allowed>, "name": "<short label the
    board renders>", ...} — long prose belongs in the task note /
    evidence, NOT in a "blocker" key inside the blocker dict."""
    if not isinstance(blocker, dict):
        raise ValueError(f"BLOCKED REFUSED for {task_id}: blocker is not an object")
    allowed = {"person", "outside", "date", "event", "mike"}
    if blocker.get("type") not in allowed:
        raise ValueError(f"BLOCKED REFUSED for {task_id}: type {blocker.get('type')!r} not in {sorted(allowed)}")
    normalize_blocker(blocker)
    if not str(blocker.get("name") or "").strip():
        hint = (" — the blocker dict carries a 'blocker' prose key but no 'name'; "
                "put a short label in 'name' (that is what the board renders) "
                "and keep the prose in the task note/evidence"
                if "blocker" in blocker else
                " — add a short 'name' label (that is what the board renders)")
        raise ValueError(f"BLOCKED REFUSED for {task_id}: blocker without a name (the board renders blocker['name']; a nameless blocker crashed render_board.py Dec 6, 2026){hint}")
    if blocker["type"] == "date" and not blocker.get("date"):
        raise ValueError(f"BLOCKED REFUSED for {task_id}: date blocker without a date")
    if blocker["type"] != "mike":
        _probe = {"blocked": True, "blocker": blocker}
        _ev = blocker_evaluability(_probe)
        if not _ev["evaluable"]:
            raise ValueError(
                f"BLOCKED REFUSED for {task_id}: recheck is not picker-evaluable — {_ev['detail']}. "
                "Use date, unblock_file, or a recheck_trigger of event:task-done:<id> / "
                "event:<signal-name> / file:<path> / date:YYYY-MM-DD (or type mike).")
    # DEEPDIVE FIX 2: reject circular blockers at filing — a recheck
    # may not be the row's own output / own requested session.
    try:
        from deepdive_fixes import circular_blocker_reason as _circ
        _reason = _circ(blocker, task_id=task_id if task_id != "task" else None)
        if _reason:
            raise ValueError(f"BLOCKED REFUSED for {task_id}: circular blocker — {_reason} (deepdive fix 2, FO-DROP-1797387300000)")
    except ImportError:
        pass
    return blocker


def blocker_category(task):
    """Fable #11: classify a task's hold for max-age / review purposes.
    Returns 'date' (exempt — the date is the recheck), 'review'
    (mike-type blocker, parked-priority row, or waiting_on_mike row),
    'timed' (person/outside/event blocker — 72h max age), or None
    (not blocked and not waiting on Mike)."""
    b = task.get("blocker") or {}
    if task.get("blocked") and not b:
        # Boolean blocker (SYSFIX-BLOCKER-RECHECK-EVALUABILITY-20261207):
        # blocked with no blocker dict at all. Previously category None,
        # so it escaped even the 72h max-age escalation. It is a timed
        # hold: ageing/escalation applies, and evaluability flags it.
        return "timed"
    if task.get("blocked") and b:
        if b.get("type") == "date":
            return "date"
        if b.get("type") == "mike" or task.get("priority") == "parked":
            return "review"
        return "timed"
    if task.get("waiting_on_mike") or task.get("priority") == "parked":
        return "review"
    return None


def blocker_since(task):
    """When the current hold began: the explicit blocked_at stamp, else
    the row's state_changed_at, else created_at (legacy rows predate the
    blocked_at stamp; the picker backfills blocked_at from this)."""
    return (parse_iso(task.get("blocked_at"))
            or parse_iso(task.get("state_changed_at"))
            or parse_iso(task.get("created_at")))


def review_period_days(task):
    return PARKED_REVIEW_DAYS if task.get("priority") == "parked" else MIKE_REVIEW_DAYS


def blocker_age_info(task, now=None):
    """Fable #11 script-testable hold ageing. Returns a dict:
    {category, blocked_at, age_hours, escalate_at, review_at,
     escalated, overdue, review_due}. escalate_at is set only for
    'timed' rows (blocked_at + 72h); review_at only for 'review' rows
    (the stored stamp, or blocked_at + the review period when the row
    predates stamping). Pure/read-only — the picker persists stamps."""
    from datetime import timedelta
    now = now or datetime.now(timezone.utc)
    cat = blocker_category(task)
    since = blocker_since(task)
    info = {"category": cat, "blocked_at": since,
            "age_hours": ((now - since).total_seconds() / 3600.0 if since else None),
            "escalate_at": None, "review_at": None,
            "escalated": bool(task.get("escalated_to_mike")),
            "overdue": False, "review_due": False}
    if cat == "timed" and since:
        info["escalate_at"] = since + timedelta(hours=BLOCKER_MAX_AGE_H)
        info["overdue"] = now > info["escalate_at"]
    elif cat == "review":
        ra = parse_iso(task.get("review_at"))
        if ra is None and since:
            ra = since + timedelta(days=review_period_days(task))
        info["review_at"] = ra
        info["review_due"] = bool(ra and now > ra)
    return info


# ---------------------------------------------------------------------------
# WRITE-TIME ROW SCHEMA VALIDATION (SYSFIX-LEDGER-SCHEMA-VALIDATION-20261207,
# Dec 7, 2026 — Duet recurrence verdict, specimen fixes for shape defects:
# "schema check inside ledger_lib at WRITE time, every author incl. parent
# seat; no raw edits; each refusal becomes a counted event").
#
# Before this fix, field-level validators existed only on the dedicated
# setters (set_blocker rechecks, set_after existence/cycle, set_estimate,
# resource classes). Row-shape fields written any other way — a direct
# dict assignment inside a Ledger transaction, a hand-built row appended
# by an ingest script, a parent-seat edit — landed unvalidated. Both of
# Iris's Dec 7, 2026 shape defects were exactly that: `after` written as
# a LIST ([]) on four rows and `blocked` left as None on 34 legacy rows;
# consumers keyed on truthiness/types they could not rely on.
#
# The gate lives in Ledger.save(), the ONE choke point every author
# passes through (picker, closer, watcher, fence/hung checks, drop
# ingest, done-recheck, CLI, parent seat — all writes are Ledger writes):
#  * NEW rows are validated in full.
#  * CHANGED rows are validated on every field the write changed, plus
#    the cross-field groups those fields belong to (blocked<->blocker,
#    resource_class<->secondary_resource_class) — a write may not leave
#    a row in a shape its own changes made invalid.
#  * UNCHANGED rows are NOT re-validated: a pre-existing legacy defect
#    on a row this write never touched must not brick unrelated work.
#    `ledger_lib.py validate-schema all` audits the whole ledger
#    read-only and names every such defect for cleanup.
#  * A refusal is atomic and counted: the invalid rows are restored to
#    their loaded state (new invalid rows are dropped), a
#    "schema-refusal" event carrying the validator rule ids is appended,
#    each restored row's write_refusals counter is incremented (the same
#    counter the refused-write loop uses), an activity-feed line is
#    emitted, the sanitized ledger IS saved, and save() then raises
#    ValueError — the caller sees the refusal, the bad shape never lands.
# Rule ids are stable ("schema:<field>") so the recurrence counter can
# key refusals by signature (validator rule id), per the Duet design.
STATES = ("Waiting", "Doing", "Done")
BLOCKER_TYPES = ("person", "outside", "date", "event", "mike")
_SCHEMA_BOOL_FIELDS = ("blocked", "waiting_on_mike", "hibernated")
_SCHEMA_TS_FIELDS = ("created_at", "updated_at", "state_changed_at",
                     "doing_since", "spawned_at", "blocked_at", "review_at",
                     "lease_expires_at", "last_alarm_at", "reported_at",
                     "last_heartbeat_at", "first_heartbeat_at")
_SCHEMA_GROUPS = ({"blocked", "blocker"}, {"resource_class", "secondary_resource_class"})


def _is_int(v):
    return isinstance(v, int) and not isinstance(v, bool)


def _is_num(v):
    return isinstance(v, (int, float)) and not isinstance(v, bool)


def validate_row(task, all_tasks=None, only_fields=None):
    """Validate one ledger row's shape. Returns a list of problems, each
    prefixed with its stable rule id ("schema:<field>: ..."); empty = valid.
    only_fields (a set of field names this write changed) restricts the
    check to those fields plus their cross-field groups; None = full row.
    Pure/read-only."""
    problems = []

    def want(field):
        if only_fields is None:
            return True
        if field in only_fields:
            return True
        return any(field in g and g & only_fields for g in _SCHEMA_GROUPS)

    tid = task.get("id")
    if want("id"):
        if not isinstance(tid, str) or not tid.strip():
            problems.append(f"schema:id: id {tid!r} is not a non-empty string")
        elif all_tasks is not None and sum(1 for t in all_tasks if t.get("id") == tid) > 1:
            problems.append(f"schema:id: duplicate task id {tid!r}")
    if want("title"):
        if not isinstance(task.get("title"), str) or not task.get("title", "").strip():
            problems.append("schema:title: title is not a non-empty string")
    if want("state"):
        if task.get("state") not in STATES:
            problems.append(f"schema:state: state {task.get('state')!r} not in {list(STATES)}")
    if want("substage"):
        ss = task.get("substage")
        if ss is not None and (not isinstance(ss, str) or not ss.strip()):
            problems.append(f"schema:substage: substage {ss!r} is not None or a non-empty string")
    if want("resource_class"):
        try:
            validate_resource_classes(task.get("resource_class"),
                                      task.get("secondary_resource_class"))
        except ValueError as e:
            problems.append(f"schema:resource_class: {e}")
    if want("priority"):
        p = task.get("priority")
        if not ((isinstance(p, str) and p.strip()) or (_is_int(p) and p > 0)):
            problems.append(f"schema:priority: priority {p!r} is not a non-empty string or positive int")
    for f in _SCHEMA_BOOL_FIELDS:
        if want(f) and not isinstance(task.get(f), bool):
            problems.append(f"schema:{f}: {f} {task.get(f)!r} is not a bool")
    if want("blocked"):
        blocked, blocker = task.get("blocked"), task.get("blocker")
        if blocked is True:
            if not isinstance(blocker, dict) or not blocker:
                problems.append("schema:blocker: blocked=True but blocker is not a non-empty dict "
                                "(boolean blocker — no recheck exists)")
            else:
                if blocker.get("type") not in BLOCKER_TYPES:
                    problems.append(f"schema:blocker: blocker type {blocker.get('type')!r} "
                                    f"not in {list(BLOCKER_TYPES)}")
                if not str(blocker.get("name") or "").strip():
                    problems.append("schema:blocker: blocker without a name")
                if blocker.get("type") == "date" and not blocker.get("date"):
                    problems.append("schema:blocker: date blocker without a date")
        elif blocked is False and blocker is not None:
            problems.append("schema:blocker: blocked=False but blocker is set "
                            "(stale blocker dict on an unblocked row)")
    if want("after"):
        dep = task.get("after")
        if dep is not None:
            if not isinstance(dep, str) or not dep.strip():
                problems.append(f"schema:after: after {dep!r} is not None or a task-id string")
            elif dep == tid:
                problems.append("schema:after: a task cannot depend on itself")
            elif all_tasks is not None and not any(t.get("id") == dep for t in all_tasks):
                problems.append(f"schema:after: dependency task does not exist: {dep}")
    if want("worker"):
        w = task.get("worker")
        if w is not None and (not isinstance(w, str) or not w.strip()):
            problems.append(f"schema:worker: worker {w!r} is not None or a non-empty string")
    if want("assignment_generation"):
        g = task.get("assignment_generation")
        if g is not None and not (_is_int(g) and g >= 0):
            problems.append(f"schema:assignment_generation: {g!r} is not an int >= 0")
    if want("attempt"):
        a = task.get("attempt")
        if a is not None and not (_is_int(a) and a >= 1):
            problems.append(f"schema:attempt: attempt {a!r} is not None or an int >= 1")
    if want("estimate_min"):
        if task.get("estimate_min") is not None:
            try:
                validate_estimate(task["estimate_min"])
            except ValueError as e:
                problems.append(f"schema:estimate_min: {e}")
    if want("max_call_min"):
        m = task.get("max_call_min")
        if m is not None and not (_is_num(m) and m > 0):
            problems.append(f"schema:max_call_min: {m!r} is not None or a positive number")
    if want("evidence"):
        ev = task.get("evidence")
        if ev is not None and not isinstance(ev, str):
            problems.append(f"schema:evidence: evidence {ev!r} is not None or a string path")
    for f in ("note", "source", "current_step"):
        if want(f):
            v = task.get(f)
            if v is not None and not isinstance(v, str):
                problems.append(f"schema:{f}: {f} is not None or a string")
    for f in _SCHEMA_TS_FIELDS:
        if want(f):
            v = task.get(f)
            if v is not None and parse_iso(v) is None:
                problems.append(f"schema:{f}: {f} {v!r} is not an ISO timestamp")
    return problems


def validate_ledger(tasks):
    """Read-only audit of EVERY row in full (the cleanup view). Returns
    {task_id: [problems]} for rows with problems only."""
    out = {}
    for t in tasks or []:
        probs = validate_row(t, tasks)
        if probs:
            out[str(t.get("id"))] = probs
    return out


# ---------------------------------------------------------------------------
# ROW NORMALIZATION (DUET-LEG-5-NORMALIZE-ROW, Dec 10, 2026 — Duet leg 5):
# normalize_row() applies ONE table of field defaults on every load and
# before every write, whoever the author is, so no field can sit
# explicitly None where code assumes a type.
#
# Why: the load path had grown scattered setdefaults plus two ad-hoc
# migrations (blocked None, after []), and writers that bypassed them
# still landed explicit Nones in typed fields — live specimens at filing
# time: release_history None on 9 rows, attempt_clock_losses None on 10,
# held_task_ids None on 9, is_breaker_fix None on 9. Consumers iterate,
# .append(), .setdefault() and truthiness-test these fields assuming
# list/dict/bool/str/int; an explicit None is a latent crash/shape defect
# that truthiness often masks until a stricter consumer hits it.
#
# Tables:
#  * ROW_FIELD_DEFAULTS — core fields: default applied when the field is
#    MISSING or explicitly None.
#  * ROW_CONDITIONAL_DEFAULTS — optional fields carried only by some row
#    kinds (breaker fixes, seal/exit accounting): default applied ONLY
#    when the field is present and explicitly None, so normalization
#    never mints new keys on unrelated rows.
#  * ROW_NULLABLE_FIELDS — fields whose legitimate value IS None (no
#    value / not applicable); normalization only ensures the key exists
#    (the pre-leg-5 setdefault migrations), never replaces None.
# Non-None values are NEVER touched, however odd — shape policing of
# real values stays with validate_row / the write-time schema gate.
# Mutable defaults are deep-copied per row (no shared list/dict).
# Special cases (not expressible as a plain default):
#  * blocked None -> True when a non-empty blocker dict is present,
#    else False (a present blocker means the row IS held).
#  * after == [] -> None (empty list meant "no dependency"; after is a
#    nullable field, so [] normalizes to its null, not to a string).
# normalize_row(task) mutates in place and returns the list of field
# names it changed (leg 6's repair pass logs exactly that per row).
# It is idempotent: a second call on a normalized row changes nothing.
ROW_FIELD_DEFAULTS = {
    "assignment_generation": 0,
    "blocked": False,
    "waiting_on_mike": False,
    "hibernated": False,
    "note": "",
    "source": "",
    "resource_class": "desk",
    "priority": "parked",
    "release_history": [],
    "attempt_clock_losses": {},
}
ROW_CONDITIONAL_DEFAULTS = {
    # attempt is conditional, NOT core: a MISSING attempt means "never
    # attempted" (attempt counters read `int(task.get("attempt") or 0)`,
    # and test_dual_resource asserts an ungranted row stays at 0) — only
    # an explicit None is a defect, normalized to the _base_row value 1.
    "attempt": 1,
    "sealless_deaths": 0,
    "sealless_short_deaths": 0,
    "cutoff_deaths": 0,
    "empty_diff_attempts": 0,
    "dispatch_failures": 0,
    "hung_kills": 0,
    "write_refusals": 0,
    "exit_strikes": 0,
    "exit_escalated_at_strikes": 0,
    "exit_continuations": 0,
    "acceptance_timing_refusals": 0,
    "drop_depth": 0,
    "lease_flagged": False,
    "breaker_hold": False,
    "quarantined": False,
    "is_breaker_fix": False,
    "escalated_to_mike": False,
    "blocker_unevaluable": False,
    "fence_history": [],
    "progress_paths": [],
    "recheck_findings": [],
    "held_task_ids": [],
    "current_step": "",
}
ROW_NULLABLE_FIELDS = (
    "secondary_resource_class", "estimate_min", "actual_duration_min",
    "fence", "last_release_clock", "cutoff_escalated_at",
    "cutoff_escalated_route", "cutoff_escalation_drop",
)


def normalize_row(task):
    """Apply ROW_FIELD_DEFAULTS / ROW_CONDITIONAL_DEFAULTS to one row
    in place. Returns the list of changed field names ([] = already
    normalized). Non-dict rows are left alone and return []."""
    import copy as _copy
    if not isinstance(task, dict):
        return []
    changed = []
    for field, default in ROW_FIELD_DEFAULTS.items():
        if task.get(field) is None:
            # blocked is blocker-aware (see header): a row carrying a
            # real blocker dict is held, even if blocked itself is None.
            if field == "blocked":
                blocker = task.get("blocker")
                task[field] = bool(isinstance(blocker, dict) and blocker)
            else:
                task[field] = _copy.deepcopy(default)
            changed.append(field)
    for field, default in ROW_CONDITIONAL_DEFAULTS.items():
        if field in task and task.get(field) is None:
            task[field] = _copy.deepcopy(default)
            changed.append(field)
    for field in ROW_NULLABLE_FIELDS:
        if field not in task:
            task[field] = None
            changed.append(field)
    if task.get("after") == []:
        task["after"] = None
        changed.append("after")
    return changed


def normalize_rows(tasks):
    """Normalize every row in a list; returns {task_id: [changed fields]}
    for rows that changed (the leg-6 repair-pass logging shape)."""
    out = {}
    for t in tasks or []:
        changed = normalize_row(t)
        if changed:
            out[str(t.get("id"))] = changed
    return out


class Ledger:
    def __enter__(self):
        self._lock = open(LOCK_PATH, "a+")
        fcntl.flock(self._lock, fcntl.LOCK_EX)
        with open(LEDGER_PATH, "r", encoding="utf-8") as fh:
            self.data = json.load(fh)
        # DUET LEG 5: every load normalizes every row through the one
        # table (normalize_row above) — this replaces the scattered
        # setdefault migrations (Fable #13 secondary class, Fable #3
        # estimate/actual, fence/last_release_clock/release_history/
        # attempt_clock_losses) and the schema-validation load
        # migrations (blocked None, after []) that used to live here.
        for _t in self.data.get("tasks", []):
            normalize_row(_t)
        # Snapshot for save()'s write-time schema gate: what each row
        # looked like when this transaction loaded it (post-migration).
        import copy as _copy
        self._snapshot = {t.get("id"): _copy.deepcopy(t)
                          for t in self.data.get("tasks", [])}
        return self

    def __exit__(self, *exc):
        try:
            if exc[0] is None:
                self.save()
        finally:
            fcntl.flock(self._lock, fcntl.LOCK_UN)
            self._lock.close()
        return False

    def _write_data(self, data):
        fd, tmp = tempfile.mkstemp(dir=FLEET_DIR, suffix=".tmp")
        with os.fdopen(fd, "w", encoding="utf-8") as fh:
            json.dump(data, fh, indent=1, ensure_ascii=False)
            fh.write("\n")
        os.rename(tmp, LEDGER_PATH)

    def save(self):
        # WRITE-TIME SCHEMA GATE (see the schema section above): validate
        # every row this transaction created or changed. On any problem,
        # restore the offending rows, record the counted refusal event,
        # persist the sanitized ledger, and raise — the invalid shape
        # never lands, for any author.
        snap = getattr(self, "_snapshot", None)
        if snap is not None:
            tasks = self.data.get("tasks", [])
            bad = {}  # id -> problems
            for t in tasks:
                tid = t.get("id")
                old = snap.get(tid) if isinstance(tid, str) else None
                if old is None:
                    probs = validate_row(t, tasks)  # new row: full check
                elif old != t:
                    changed = {k for k in set(old) | set(t)
                               if old.get(k) != t.get(k)}
                    probs = validate_row(t, tasks, only_fields=changed)
                else:
                    probs = []
                if probs:
                    bad[str(tid)] = probs
            if bad:
                import copy as _copy
                clean = _copy.deepcopy(self.data)
                kept = []
                for t in clean.get("tasks", []):
                    tid = str(t.get("id"))
                    if tid in bad and t.get("id") in snap:
                        restored = _copy.deepcopy(snap[t.get("id")])
                        restored["write_refusals"] = int(restored.get("write_refusals") or 0) + 1
                        kept.append(restored)
                    elif tid in bad:
                        pass  # invalid NEW row: dropped, event below is its record
                    else:
                        kept.append(t)
                clean["tasks"] = kept
                detail = "; ".join(f"{tid}: " + "; ".join(p) for tid, p in bad.items())
                clean.setdefault("events", []).append(
                    {"at": now_iso(), "kind": "schema-refusal",
                     "task_id": next(iter(bad)), "detail": detail[:900]})
                clean["events"] = clean["events"][-500:]
                self.data = clean
                # DUET LEG 5: even the sanitized refusal ledger is a
                # write — normalize it before it lands.
                normalize_rows(clean.get("tasks", []))
                self._write_data(clean)
                _feed(f"[fleet-ledger] SCHEMA REFUSED WRITE — {detail[:300]}")
                raise ValueError(f"SCHEMA REFUSED: {detail}")
        # DUET LEG 5 — NORMALIZE BEFORE EVERY WRITE: the schema gate
        # above runs first on the author's own values (so a deliberate
        # blocked=None changed-field write is still a counted refusal,
        # per SYSFIX-LEDGER-SCHEMA-VALIDATION-20261207), then EVERY row
        # — changed, unchanged, or newly appended raw by any author —
        # is normalized, so nothing this write persists can sit as an
        # explicit None in a typed field. Defaults are known-valid
        # types, so normalization itself needs no re-validation.
        normalize_rows(self.data.get("tasks", []))
        self._write_data(self.data)

    def task(self, task_id):
        for t in self.data["tasks"]:
            if t["id"] == task_id:
                return t
        return None

    def log_event(self, kind, task_id, detail):
        self.data.setdefault("events", []).append(
            {"at": now_iso(), "kind": kind, "task_id": task_id, "detail": detail}
        )
        # keep the event tail bounded
        self.data["events"] = self.data["events"][-500:]

    def touch(self, task):
        task["updated_at"] = now_iso()

    def set_state(self, task, state, note=None):
        task["state"] = state
        task["state_changed_at"] = now_iso()
        task["updated_at"] = now_iso()
        if state == "Doing":
            # Fable #9: stamp the Doing flip; the Done gate requires the
            # evidence record to be newer than this moment. Preserved
            # through the later Done write as the attempt's flip time.
            task["doing_since"] = task["state_changed_at"]
        if note:
            task["note"] = note
        self.log_event("state", task["id"], f"-> {state}" + (f": {note}" if note else ""))

    # ---- Duet efficiency amendments (Dec 6, 2026, 7:54 PM CT) ----
    # ---- Fable amendment programme (FO-DROP-1796775164246) ----
    def _base_row(self, row_id, title, **kw):
        row = {
            "id": row_id, "title": str(title)[:180], "state": "Waiting",
            "substage": None, "resource_class": kw.pop("resource_class", "desk"),
            "secondary_resource_class": None, "priority": kw.pop("priority", "parked"),
            "blocked": False, "blocker": None, "waiting_on_mike": False,
            "hibernated": False, "after": kw.pop("after", None), "worker": None,
            "lease_expires_at": None, "last_alarm_at": None,
            "created_at": now_iso(), "updated_at": now_iso(), "state_changed_at": now_iso(),
            "evidence": None, "attempt": 1,
            "source": kw.pop("source", "fable-amendments (FO-DROP-1796775164246)"),
            "note": kw.pop("note", ""),
        }
        row.update(kw)
        return row

    def file_goal(self, goal_id, title, note=""):
        """AMENDMENT 1 — GOALS AS REAL ROWS: a goal is a Waiting row,
        blocked on 'has a runnable child' with the script-testable
        recheck event:goal-has-runnable-child:<goal_id> (evaluated by
        fable_amendments.goal_has_runnable_child via the exhaustion
        check). Only Mike closes a goal row (close_goal)."""
        if self.task(goal_id) is not None:
            raise ValueError(f"GOAL REFUSED: row {goal_id} already exists")
        row = self._base_row(goal_id, title, priority="system",
                             note=note or f"Goal row {goal_id}: held open by the exhaustion check until Mike closes it.")
        row["is_goal"] = True
        row["goal_id"] = goal_id
        row["blocked"] = True
        row["blocker"] = {"type": "event", "name": "has a runnable child",
                          "recheck_trigger": f"event:goal-has-runnable-child"}
        row["blocked_at"] = now_iso()
        validate_blocker(row["blocker"], goal_id)
        self.data["tasks"].append(row)
        self.log_event("goal", goal_id, "goal filed as a real Waiting row, blocked on has-a-runnable-child")
        return row

    def file_row(self, spec):
        """AMENDMENT 1 (enforcement): a NEW non-goal row must name a
        goal — goal_id/parent_goal must be the id of an existing goal
        row (is_goal). Refused otherwise: rowless work is the census /
        BodyGuard leak shape."""
        row_id = str(spec.get("id") or "").strip()
        if not row_id:
            raise ValueError("FILE-ROW REFUSED: row needs an id")
        if self.task(row_id) is not None:
            raise ValueError(f"FILE-ROW REFUSED: row {row_id} already exists")
        if spec.get("is_goal"):
            return self.file_goal(row_id, spec.get("title") or row_id, spec.get("note") or "")
        gid = str(spec.get("goal_id") or spec.get("parent_goal") or "").strip()
        grow = self.task(gid) if gid else None
        if grow is None or not grow.get("is_goal"):
            raise ValueError(f"FILE-ROW REFUSED for {row_id}: new rows must name a goal — goal_id must be an existing goal row (is_goal), got {gid!r} (Fable amendment 1)")
        row = self._base_row(row_id, spec.get("title") or row_id,
                             resource_class=spec.get("resource_class") or "desk",
                             priority=spec.get("priority") or "parked",
                             after=spec.get("after"),
                             note=spec.get("note") or "",
                             source=spec.get("source") or "file-row (Fable amendment 1)")
        row["goal_id"] = gid
        row["parent_goal"] = gid
        if spec.get("after"):
            self.data["tasks"].append(row)
            try:
                self.set_after(row, spec["after"])
            except ValueError:
                self.data["tasks"].remove(row)
                raise
        else:
            self.data["tasks"].append(row)
        self.log_event("file-row", row_id, f"row filed under goal {gid}")
        return row

    def file_plan(self, plan):
        """AMENDMENT 2 — PLANS FILED WHOLE: every leg of a plan is
        filed in ONE locked write, with after: links, at planning
        time. A plan declaring legs_total != the legs it files is
        refused (the leg-(a) leak: legs defined together, only one
        filed). All validation happens before any row is appended, so
        a refused plan files NOTHING."""
        gid = str(plan.get("goal") or plan.get("goal_id") or "").strip()
        grow = self.task(gid) if gid else None
        if grow is None or not grow.get("is_goal"):
            raise ValueError(f"PLAN REFUSED: goal {gid!r} is not an existing goal row (file the goal first, Fable amendment 1)")
        legs = plan.get("legs")
        if not isinstance(legs, list) or not legs:
            raise ValueError("PLAN REFUSED: plan needs a non-empty legs list")
        declared = plan.get("legs_total")
        if declared is not None and int(declared) != len(legs):
            raise ValueError(f"PLAN REFUSED: plan declares {declared} legs but files {len(legs)} — plans are filed whole (Fable amendment 2)")
        ids = []
        for i, leg in enumerate(legs):
            lid = str(leg.get("id") or "").strip()
            if not lid or not str(leg.get("title") or "").strip():
                raise ValueError(f"PLAN REFUSED: leg {i} needs a non-empty id and title")
            if lid in ids or self.task(lid) is not None:
                raise ValueError(f"PLAN REFUSED: leg id {lid} duplicates an existing/planned row")
            ids.append(lid)
        idset = set(ids)
        for leg in legs:
            dep = leg.get("after")
            if dep and dep not in idset and self.task(dep) is None:
                raise ValueError(f"PLAN REFUSED: leg {leg['id']} after:{dep} names no planned or existing row")
            if dep == leg["id"]:
                raise ValueError(f"PLAN REFUSED: leg {leg['id']} depends on itself")
        # cycle check across the plan's own after links
        after_map = {leg["id"]: leg.get("after") for leg in legs}
        for lid in ids:
            seen, cur = set(), lid
            while after_map.get(cur):
                cur = after_map[cur]
                if cur == lid:
                    raise ValueError(f"PLAN REFUSED: after cycle through {lid}")
                if cur in seen:
                    break
                seen.add(cur)
        rows = []
        for leg in legs:
            row = self._base_row(leg["id"], leg["title"],
                                 resource_class=leg.get("resource_class") or "desk",
                                 priority=leg.get("priority") or "parked",
                                 after=leg.get("after"),
                                 note=leg.get("note") or f"Plan leg of goal {gid}, filed whole at planning time (Fable amendment 2).",
                                 source="file-plan (Fable amendment 2, FO-DROP-1796775164246)")
            row["goal_id"] = gid
            row["parent_goal"] = gid
            rows.append(row)
        for row in rows:
            self.data["tasks"].append(row)
        self.log_event("plan", gid, f"plan filed whole: {len(rows)} leg(s) {ids} with after links")
        return rows

    def close_goal(self, goal_id, by=None):
        """AMENDMENT 1: only Mike closes a goal row. `by` must be the
        Mike token ('mike'); anything else is refused."""
        if str(by or "").strip().lower() != "mike":
            raise ValueError(f"GOAL CLOSE REFUSED for {goal_id}: only Mike closes a goal row (Fable amendment 1)")
        grow = self.task(goal_id)
        if grow is None or not grow.get("is_goal"):
            raise ValueError(f"GOAL CLOSE REFUSED: {goal_id} is not a goal row")
        grow["blocked"] = False
        grow["blocker"] = None
        grow["closed_by"] = "mike"
        self.set_state(grow, "Done", "goal closed by Mike")
        self.log_event("goal", goal_id, "goal row closed by Mike")
        return grow

    def end_failed(self, task, ending, note=""):
        """AMENDMENT 5 (gate extension): a FAILED or TIMED-OUT ending
        passes the same next gate as a Done. If the row already carries
        a valid next declaration it is applied; otherwise a
        next:unknown triage row is filed to the parent seat in this
        same write — a failed/timed-out ending never just evaporates
        (the row returns to Waiting for the picker/breaker machinery;
        this records the ending + guarantees a declared next)."""
        if ending not in ("failed", "timed-out"):
            raise ValueError(f"END-FAILED REFUSED for {task['id']}: ending must be 'failed' or 'timed-out', got {ending!r}")
        nxt = task.get("next")
        probs = validate_next_decl(task, nxt, self.data.get("tasks", []))
        if probs:
            apply_next_decl(self, task, {"unknown": True,
                                         "reason": f"{ending} ending carried no next declaration ({note})".strip()})
            self.log_event("end-failed", task["id"], f"{ending} ending: no next declared — triage row filed (Fable amendment 5)")
        else:
            apply_next_decl(self, task, nxt)
            self.log_event("end-failed", task["id"], f"{ending} ending: stored next declaration applied (Fable amendment 5)")
        task["last_ending"] = ending
        return task.get("next")

    def mark_done(self, task, evidence, note=None, next_decl=None, break_glass=None):
        """DONE WRITE RULE (amendment 5, strengthened by Fable #9): the
        evidence record must (1) exist as a regular file at write time,
        (2) be non-empty, (3) be newer than the task's Doing flip,
        (4) carry the task ID in its text, and (5) be unique — not the
        evidence of any other Done task. Refused otherwise; a refusal
        counts toward the shared 2-strike circuit breaker."""
        problems = validate_done_evidence(task, evidence, self.data.get("tasks", []))
        if problems:
            raise ValueError(f"DONE REFUSED for {task['id']}: " + "; ".join(problems))
        # NO DONE WITHOUT A NEXT: an explicit declaration wins; otherwise a
        # declaration already stored on the row (seal / declare-next) is used.
        # BREAK-GLASS (Fable amendment 6): a non-empty break_glass reason
        # forces the Done through WITHOUT a next declaration, and files a
        # mandatory incident row in this SAME write — the bypass is never
        # silent and never free.
        if break_glass is not None and str(break_glass).strip():
            _reason = str(break_glass).strip()
            _gk = goal_key(task)
            _iid = _successor_id(task["id"], "break-glass-incident", self.data.get("tasks", []))
            self.data["tasks"].append({
                "id": _iid, "title": f"Break-glass incident: {task['id']} forced Done — {_reason}"[:180],
                "state": "Waiting", "substage": None, "resource_class": "desk",
                "secondary_resource_class": None, "priority": "system",
                "blocked": False, "blocker": None, "waiting_on_mike": False,
                "hibernated": False, "after": None, "worker": None,
                "lease_expires_at": None, "last_alarm_at": None,
                "created_at": now_iso(), "updated_at": now_iso(), "state_changed_at": now_iso(),
                "evidence": None,
                "source": "break-glass Done (Fable amendment 6, FO-DROP-1796775164246)",
                "note": f"{task['id']} was forced to Done via break-glass: {_reason}. Parent seat: review why the gate had to be bypassed and file the real follow-on.",
                "parent_goal": _gk, "goal_id": _gk, "successor_kind": "break-glass-incident",
                "successor_identity": f"break-glass:{task['id']}", "drop_origin": task["id"],
            })
            _meta = self.data.setdefault("meta", {})
            _meta["break_glass_uses"] = int(_meta.get("break_glass_uses") or 0) + 1
            task["break_glass"] = {"reason": _reason, "incident": _iid, "at": now_iso()}
            task["next"] = {"terminal": False, "break_glass": True, "goal": _gk, "successors": [_iid]}
            self.log_event("break-glass", task["id"], f"BREAK-GLASS Done forced: {_reason}; incident row {_iid} filed in same write")
            _feed(f"[fleet-ledger] BREAK-GLASS {task['id']} forced Done ({_reason}); incident {_iid}")
        else:
            _nxt = next_decl if next_decl is not None else task.get("next")
            _nprobs = validate_next_decl(task, _nxt, self.data.get("tasks", []))
            if _nprobs:
                raise ValueError(f"DONE REFUSED for {task['id']}: " + "; ".join(_nprobs))
            apply_next_decl(self, task, _nxt)
        flip = doing_flip_at(task)
        # ESTIMATE CAPTURE AT CLOSE-OUT (Fable #3): record how long this
        # attempt actually took (Doing flip -> now) and pair it with the
        # task's rough estimate, so the estimate dataset grows with every
        # completion and the shortest-first decision can be re-measured
        # against real estimate-vs-actual data instead of Fable's example.
        if flip is not None:
            task["actual_duration_min"] = round(
                (datetime.now(timezone.utc) - flip).total_seconds() / 60.0, 1)
        else:
            task["actual_duration_min"] = None
        est = valid_estimate(task)
        task["estimate_at_closeout_min"] = est
        task["estimate_error_min"] = (
            round(task["actual_duration_min"] - est, 1)
            if est is not None and task["actual_duration_min"] is not None else None)
        task["duration_captured_at"] = now_iso()
        task["doing_flip_at"] = flip.isoformat(timespec="seconds") if flip else None
        task["evidence_mtime"] = datetime.fromtimestamp(
            os.path.getmtime(os.path.expanduser(str(evidence))),
            tz=timezone.utc).isoformat(timespec="seconds")
        task["evidence_checked_at"] = now_iso()
        task["evidence"] = evidence
        self.record_attempt_release(task, "clean-finish", note or "worker completed (done)", kind="done")
        task["worker"] = task.get("worker")
        task["lease_expires_at"] = None
        task["substage"] = None
        self.set_state(task, "Done", note)

    def advance_step(self, task, step_title):
        """DEEPDIVE FIX 1: a relay step ('send brief', 'hand off',
        'escalate', 're-file') advances THIS row's step instead of
        spawning a successor row. Row state is unchanged (it does not
        close); step_history records the transition."""
        step_title = str(step_title or "").strip()
        if not step_title:
            raise ValueError(f"ADVANCE-STEP REFUSED for {task['id']}: empty step")
        hist = task.setdefault("step_history", [])
        if not isinstance(hist, list):
            hist = task["step_history"] = []
        hist.append({"at": now_iso(), "step": step_title})
        task["current_step"] = step_title
        self.touch(task)
        self.log_event("step-advance", task["id"], f"relay transition advanced parent step (no successor row minted): {step_title}")
        return task

    def set_blocker(self, task, blocker):
        """BLOCKED WRITE RULE (amendment 1): a blocker needs (a) an allowed
        D210 type AND (b) a script-testable recheck: a date, an unblock_file,
        or a named recheck_trigger. Refused otherwise. Type 'mike' is the one
        untestable blocker; it is covered by the picker's daily nudge."""
        # Validation lives in the module-level validate_blocker() so
        # set_blocker, the seal-block CLI pre-check and closer.write_seal
        # all enforce the identical rule (incl. the name rule and the
        # recheck-evaluability rule of SYSFIX-BLOCKER-RECHECK-
        # EVALUABILITY-20261207 — mere presence of a recheck_trigger
        # string is NOT testable).
        validate_blocker(blocker, task["id"])
        task["blocked"] = True
        task["blocker"] = blocker
        # Fable #11 stamps: a (re)block restarts the hold clock and
        # clears any prior escalation. Timed rows get their 72h
        # escalation deadline derivable from blocked_at; review rows
        # (mike / parked) get an explicit review_at date.
        from datetime import timedelta
        task["blocked_at"] = now_iso()
        task["escalated_to_mike"] = False
        task["blocker_escalated_at"] = None
        cat = blocker_category(task)
        if cat == "review":
            task["review_at"] = (datetime.now(timezone.utc)
                                  + timedelta(days=review_period_days(task))
                                  ).isoformat(timespec="seconds")
        else:
            task["review_at"] = None

    def set_waiting_on_mike(self, task, question, why_no_doctrine, d_ref=None):
        """File a row waiting_on_mike ONLY with the exact question + why no
        standing doctrine answers it (filing gate, SYSFIX-NO-DONE-WITHOUT-
        NEXT-20261208). Refused otherwise. PARKED = PUSHED (Fable
        amendment 4): the filing IS the push — it stamps mike_pushed_at
        and parked_at and emits the activity-feed line carrying the exact
        question at filing time, so a parked row is never filed silently;
        the board renders its age from parked_at."""
        probs = validate_waiting_on_mike(question, why_no_doctrine, d_ref)
        if probs:
            raise ValueError(f"WAITING_ON_MIKE REFUSED for {task['id']}: " + "; ".join(probs))
        task["waiting_on_mike"] = True
        task["mike_question"] = str(question).strip()
        task["no_doctrine_reason"] = str(why_no_doctrine).strip()
        task["d_ref"] = str(d_ref).strip()
        task["parked_at"] = now_iso()
        task["mike_pushed_at"] = task["parked_at"]
        self.log_event("wait-mike", task["id"], f"filed waiting_on_mike ({task['d_ref']}), pushed to Mike at filing: {task['mike_question']}")
        _feed(f"[fleet-ledger] PARKED ON MIKE {task['id']} ({task['d_ref']}) — pushed at filing {task['parked_at']}: {task['mike_question']}")

    def set_secondary_resource_class(self, task, secondary):
        """SECONDARY RESOURCE CLASS (Fable #13): set/clear a task's second
        lease class. Validated via validate_resource_classes (known class,
        different from the primary). secondary None/'none' clears it.
        The picker grants BOTH classes atomically or neither."""
        if secondary in ("none", ""):
            secondary = None
        validate_resource_classes(task.get("resource_class"), secondary)
        task["secondary_resource_class"] = secondary
        self.touch(task)
        self.log_event("resource", task["id"],
                       f"secondary_resource_class -> {secondary} "
                       f"(classes: {valid_resource_classes(task)})")
        return secondary

    def set_estimate(self, task, minutes):
        """DURATION ESTIMATE (Fable #3): set/clear a task's rough expected
        duration in minutes. minutes None/'none' clears it. Validated via
        validate_estimate. The picker reads it through valid_estimate();
        mark_done pairs it with the actual duration at close-out."""
        if minutes in (None, "none", ""):
            task["estimate_min"] = None
        else:
            task["estimate_min"] = validate_estimate(minutes)
        self.touch(task)
        self.log_event("estimate", task["id"],
                       f"estimate_min -> {task['estimate_min']}")
        return task["estimate_min"]

    def set_after(self, task, dep_id):
        """DEPENDENCY FIELD (Fable #1, Dec 6, 2026): `after` names ONE task
        id that must be Done before this task may be picked. This is the
        fleet-internal sequencing mechanism — distinct from a D210 blocker,
        which must be OUTSIDE the fleet's power. Validation: the dependency
        must exist, must not be the task itself, and must not create a cycle
        (following the `after` chain from the dependency must never return
        to this task). dep_id None clears the dependency."""
        if dep_id is not None:
            if dep_id == task["id"]:
                raise ValueError(f"AFTER REFUSED for {task['id']}: a task cannot depend on itself")
            dep = self.task(dep_id)
            if dep is None:
                raise ValueError(f"AFTER REFUSED for {task['id']}: dependency task does not exist: {dep_id}")
            seen = set()
            cur = dep
            while cur is not None:
                if cur["id"] == task["id"]:
                    raise ValueError(f"AFTER REFUSED for {task['id']}: dependency cycle via {dep_id}")
                if cur["id"] in seen:
                    break  # pre-existing loop not involving this task; not ours to fix here
                seen.add(cur["id"])
                nxt = cur.get("after")
                cur = self.task(nxt) if nxt else None
        task["after"] = dep_id
        self.touch(task)
        self.log_event("dependency", task["id"],
                       f"after -> {dep_id}" if dep_id else "after cleared")

    # ---- Blocker max age + review dates (Fable #11, Dec 6, 2026) ----
    def escalate_blocker(self, task, info):
        """72H MAX AGE HIT: escalate a timed blocker to Mike. Sets
        escalated_to_mike + waiting_on_mike (so the row lands in the
        board's needs-Mike list and the picker's daily nudge), stamps
        blocker_escalated_at, and alarms (event + feed). The blocker is
        deliberately NOT cleared and the row is NOT unblocked — only
        Mike decides what happens next. Idempotent: a row already
        escalated is never re-escalated."""
        task["escalated_to_mike"] = True
        task["waiting_on_mike"] = True
        task["blocker_escalated_at"] = now_iso()
        self.touch(task)
        age_h = info.get("age_hours")
        detail = (f"BLOCKER MAX AGE {BLOCKER_MAX_AGE_H}h EXCEEDED — escalated to Mike: "
                  f"blocker type {(task.get('blocker') or {}).get('type')} held "
                  f"{age_h:.1f}h since {task.get('blocked_at')}; blocker kept, decision is Mike's")
        self.log_event("alarm", task["id"], detail)
        _feed(f"[fleet-ledger] BLOCKER MAX-AGE ESCALATION {task['id']} — {detail}")
        return detail

    def note_review_due(self, task, info):
        """REVIEW DATE HIT (mike / parked rows): stamp the review-due
        alarm (event + feed; the picker throttles to 1/day/row via
        blocker_review_nudged_at) and roll review_at forward by the
        row's review period until it is in the future, so the hold is
        re-surfaced on cadence rather than once-ever."""
        from datetime import timedelta
        period = timedelta(days=review_period_days(task))
        ra = info.get("review_at") or parse_iso(task.get("review_at"))
        now = datetime.now(timezone.utc)
        while ra is not None and ra <= now:
            ra = ra + period
        task["review_at"] = ra.isoformat(timespec="seconds") if ra else None
        task["blocker_review_nudged_at"] = now_iso()
        self.touch(task)
        detail = (f"BLOCKER REVIEW DUE — {task['id']} hold review date passed; "
                  f"next review {task['review_at']}")
        self.log_event("alarm", task["id"], detail)
        _feed(f"[fleet-watch] BLOCKER REVIEW DUE {task['id']} — hold past its review date; next review {task['review_at']}")
        return detail

    # ---- Assignment generations (Fable #7, Dec 6, 2026) ----
    def bump_generation(self, task, why):
        """Every (re)assignment bumps the task's generation stamp. Any write
        carrying an older generation is a zombie write and is REFUSED."""
        task["assignment_generation"] = int(task.get("assignment_generation") or 0) + 1
        self.log_event("generation", task["id"],
                       f"generation -> {task['assignment_generation']} ({why})")
        return task["assignment_generation"]

    def check_generation(self, task, gen):
        """Refuse a write whose generation stamp is stale. gen=None is the
        legacy/no-stamp path (allowed, for callers predating Fable #7);
        a supplied gen MUST equal the task's current generation."""
        if gen is None:
            return
        cur = int(task.get("assignment_generation") or 0)
        if int(gen) != cur:
            raise ValueError(
                f"STALE GENERATION REFUSED for {task['id']}: write carries "
                f"generation {gen}, current assignment generation is {cur} "
                f"— the writer is not the current assignee (zombie write)")

    def record_attempt_release(self, task, clock=None, why="", kind="release", attempt_generation=None):
        """Record WHICH clock ended this attempt on the task row and,
        on the 2nd loss to the SAME loss clock, HOLD the task via the
        breaker (named system-fix task) instead of letting it re-pick.

        EXEMPTION (SYSFIX-BREAKER-CLOCK-SPAWNER-TIMEOUT, Dec 7, 2026):
        kind="pick-expired" is recorded (clock + history, for visibility)
        but NEVER counts as a loss and NEVER trips the breaker. A pick
        expiry means no worker ever ran — the failure is the consumer
        seat's timing (e.g. the single session seat, a spawn-and-wait job
        with a 90-min budget, cycling slower than the 4-min pick expiry),
        not the task's. Counting it contradicted the picker's documented
        NO-strike design ("a Spawner outage must not quarantine innocent
        tasks") and quarantined P-BINDER-LEG4-LIVE-PROOF-20261207 after
        two consecutive 4-min expiries while the session seat was busy.
        Real spawner-timeout losses (spawn failures) keep their own
        kind and still count.

        EXEMPTION (SYSFIX-BREAKER-CLOCK-SPAWNER-TIMEOUT-R2, Dec 10,
        2026): kind="first-heartbeat-miss" is likewise recorded but
        NEVER counts as a loss and NEVER trips the breaker. A first-
        heartbeat miss means no worker ever proved alive and zero task
        work ran — the same worker-less shape as pick-expired; the
        fault is dispatch infrastructure (spawner/platform spawn that
        never took, a worker killed with its spawner run, or a
        reconciled placeholder handle), not the task. Specimen: held
        task NX-P-REWARDS-INBOX-V88-VIEWCHOICE-20261210-SESSION-MIRROR-
        TEST-V88 lost two spawns in 4 min (one a reconciled-<run_id>
        placeholder) and was quarantined; this fix task itself then
        missed its first heartbeat on attempt 2 the same hour. The
        Dec 7 assumption that first-heartbeat misses are task-specific
        repeat failures is disproven. Explicit spawn-failed errors
        (a spawner-reported failure, kind="spawn-failed") still count
        and still trip at the threshold.

        EXEMPTION (SYSFIX-BREAKER-CLOCK-OTHER, Dec 7, 2026): clock
        "other" likewise NEVER counts as a loss and NEVER trips the
        breaker (see LOSS_CLOCKS). "other" is classify_clock's fallback,
        not a mechanism: a liveness fence ("worker gone", no --clock),
        a manual release, and any future unclassified ending all land
        in the same bucket, so the same-clock premise (same failure
        mode, twice) is false for it. Specimen: FO-DROP-1796661100002
        was quarantined after two watcher liveness fences, each
        registry-verified ended and slot-freed — recovery working as
        designed, counted as a task failure. Explicit clocks keep
        counting on the fence path too (release-lease --clock=
        parent-run-timeout, hung_check's worker-budget text), so real
        repeat failure modes still hold at 2."""
        clk = normalize_clock(clock) or classify_clock(why)
        task["last_release_clock"] = clk
        task["last_release_at"] = now_iso()
        task["last_release_why"] = str(why)[:300]
        if not isinstance(task.get("release_history"), list):
            task["release_history"] = []
        task["release_history"].append(
            {"at": task["last_release_at"], "clock": clk, "why": str(why)[:300], "kind": kind})
        task["release_history"] = task["release_history"][-20:]
        self.log_event("release-clock", task["id"], f"attempt ended by clock {clk}: {why}")
        if clk in LOSS_CLOCKS and kind not in ("pick-expired", "first-heartbeat-miss"):
            losses = task.setdefault("attempt_clock_losses", {})
            losses[clk] = int(losses.get(clk) or 0) + 1
            if losses[clk] >= CLOCK_HOLD_THRESHOLD and not task.get("quarantined"):
                _trip_breaker(self, task, "clock",
                              f"clock {clk} ended {losses[clk]} attempts (same-clock hold)")
        # SEAL-LESS DEATH BREAKER (SYSFIX-BREAKER-SEALLESS-OTHER-CLOCK-
        # 20261207): independent of the per-clock counter above — a
        # live-worker's attempt that ends (fence/release) with NO seal
        # counts on ANY clock, "other" included; that is the blind spot
        # this fix closes. Voluntary ends reset; worker-less kinds
        # (pick-expired/spawn-failed/first-heartbeat-miss) never count.
        if kind in ("done", "block") or clk == "clean-finish":
            task["sealless_deaths"] = 0
            task["sealless_short_deaths"] = 0
            task["empty_diff_attempts"] = 0
            task["cutoff_deaths"] = 0
        # PROGRESS-RENEWAL BREAKER EXEMPTION (SYSFIX-PROGRESS-RENEWAL-
        # 20261210): an attempt that BANKED progress this generation
        # (renewed progress windows, or a checkpoint advance) is a
        # normal attempt end, not a strike — it never counts toward
        # the empty-diff or seal-less counters below. Computed BEFORE
        # both counters, for fence/release kinds only.
        _banked_gen = attempt_generation if attempt_generation is not None \
            else task.get("assignment_generation")
        banked_exempt = kind in ("fence", "release") and \
            attempt_banked_progress(self.data, task, _banked_gen)
        if banked_exempt:
            task["last_banked_progress_check"] = "banked-progress-exempt"
            task["last_empty_diff_check"] = "banked-progress-exempt"
            if task.get("release_history"):
                task["release_history"][-1]["empty_diff"] = False
            self.log_event("heartbeat", task["id"],
                           f"BANKED-PROGRESS EXEMPTION: attempt gen {_banked_gen} banked progress (progress windows/checkpoint) — empty-diff and seal-less counters do not count this {kind} end")
        # THREE-CUTOFF ESCALATION COUNTER (see constants block):
        # fence/release, live worker, no seal, not banked-exempt.
        # Short attempts DO count (no SEALLESS_MIN_ATTEMPT_MIN floor).
        if kind in CUTOFF_KINDS:
            _cgen = attempt_generation if attempt_generation is not None else task.get("assignment_generation")
            if banked_exempt:
                task["last_cutoff_check"] = "banked-progress-exempt"
            elif not attempt_had_live_worker(task):
                task["last_cutoff_check"] = "cutoff-no-live-worker"
            elif attempt_had_seal(self.data, task, _cgen):
                task["last_cutoff_check"] = "sealed"
            else:
                task["cutoff_deaths"] = int(task.get("cutoff_deaths") or 0) + 1
                task["last_cutoff_at"] = task["last_release_at"]
                task["last_cutoff_check"] = "cutoff"
                if task.get("release_history"):
                    task["release_history"][-1]["cutoff"] = True
                self.log_event("alarm", task["id"], f"CUTOFF ({task['cutoff_deaths']} of {CUTOFF_ESCALATION_THRESHOLD}): attempt gen {_cgen} ended by clock {clk} with no seal: {why}")
                if task["cutoff_deaths"] >= CUTOFF_ESCALATION_THRESHOLD and not task.get("cutoff_escalated_at"):
                    _route, _live = escalation_route(self.data.get("tasks", []), task)
                    task["cutoff_escalated_at"] = task["last_release_at"]
                    task["cutoff_escalated_route"] = _route
                    # RESERVED-LANE BLOCKER (SYSFIX-EXHAUSTION-RESERVED-20261215):
                    # belt-and-braces: stamp an evaluable (type mike) blocker
                    # naming the reserved lane, so the row buckets Blocked in
                    # any checker without the reserved bucket and Reserved in
                    # exhaustion_check (which checks is_reserved first).
                    task["blocked"] = True
                    task["blocker"] = reserved_blocker(task, _route)
                    task["note"] = ((task.get("note") or "") + f" ESCALATED after {task['cutoff_deaths']} cutoffs \u2014 no fourth worker generation; route: {_route}.").strip()
                    self.log_event("alarm", task["id"], f"ESCALATED after {task['cutoff_deaths']} cutoffs \u2014 no fourth worker generation; route: {_route}; live-testing open: {_live}")
                    _feed(f"[fleet-ledger] ESCALATED {task['id']} after {task['cutoff_deaths']} cutoffs \u2014 route {_route} (live-testing open: {', '.join(_live) or 'none'})")
                    task["cutoff_escalation_drop"] = write_cutoff_escalation_drop(task, _route, _live)
                # EMPTY-DIFF COUNTER (SYSFIX-GIT-CHECKPOINT-20261207): a
        # checkpoint-tracked build attempt ending fence/release with
        # no checkpoint advancement. Runs alongside (not instead of)
        # the seal-less block below; stamps the release_history entry
        # just appended so recurrence_counter can derive the durable
        # cross-row signature empty-diff:<clock>.
        if kind in EMPTYDIFF_KINDS and isinstance(task.get("checkpoint_baseline"), dict) and not banked_exempt:
            gen_ed = attempt_generation if attempt_generation is not None \
                else task.get("assignment_generation")
            if attempt_had_checkpoint(self.data, task, gen_ed):
                task["last_empty_diff_check"] = "checkpointed"
                if task.get("release_history"):
                    task["release_history"][-1]["empty_diff"] = False
            else:
                task["empty_diff_attempts"] = int(task.get("empty_diff_attempts") or 0) + 1
                task["last_empty_diff_clock"] = clk
                task["last_empty_diff_at"] = task["last_release_at"]
                task["last_empty_diff_check"] = "empty-diff"
                if task.get("release_history"):
                    task["release_history"][-1]["empty_diff"] = True
                self.log_event("alarm", task["id"],
                               f"EMPTY-DIFF DEATH ({task['empty_diff_attempts']}): attempt gen {gen_ed} ended by clock {clk} with empty git diff (no checkpoint past baseline): {why}")
                if task["empty_diff_attempts"] >= EMPTYDIFF_HOLD_THRESHOLD and not task.get("quarantined"):
                    _trip_breaker(self, task, "empty-diff",
                                  f"empty-diff death without checkpoint: {task['empty_diff_attempts']} build attempts ended with an empty git diff (no checkpoint past baseline, last clock {clk})")
        if kind in ("done", "block") or clk == "clean-finish":
            pass
        elif kind in SEALLESS_KINDS:
            gen = attempt_generation if attempt_generation is not None \
                else task.get("assignment_generation")
            if banked_exempt:
                task["last_sealless_clock"] = clk
                task["last_sealless_at"] = task["last_release_at"]
                task["last_sealless_check"] = "banked-progress-exempt"
                self.log_event("seal", task["id"],
                               f"BANKED-PROGRESS (not counted): attempt gen {gen} ended by clock {clk} after banking progress — no seal-less strike: {why}")
            elif not attempt_had_live_worker(task):
                # WORKER-LESS PICK (R3): this attempt was picked but
                # never spawned — no worker ever existed to seal.
                # Recorded for visibility; never counts, like the
                # other worker-less kinds (pick-expired / spawn-failed
                # / first-heartbeat-miss).
                task["last_sealless_clock"] = clk
                task["last_sealless_at"] = task["last_release_at"]
                task["last_sealless_check"] = "sealless-no-live-worker"
                self.log_event("alarm", task["id"],
                               f"SEAL-LESS NO-LIVE-WORKER (not counted): attempt gen {gen} ended by clock {clk} but was never spawned (no worker, no spawn stamp, no first heartbeat this attempt): {why}")
            elif attempt_had_seal(self.data, task, gen):
                task["last_sealless_check"] = "sealed"
                self.log_event("seal", task["id"],
                               f"attempt gen {gen} ended by clock {clk} WITH a seal — not a seal-less death")
            elif (age := attempt_age_min(task)) is not None and age < SEALLESS_MIN_ATTEMPT_MIN:
                # SHORT-ATTEMPT EXEMPTION (SYSFIX-BREAKER-SEALLESS-
                # DEATH-WITHOUT-SEAL, Dec 7, 2026): died within two
                # lease periods of spawn — a single missed heartbeat
                # renewal. Recorded for visibility; never counts
                # toward the seal-less hold (see constants block).
                task["sealless_short_deaths"] = int(task.get("sealless_short_deaths") or 0) + 1
                task["last_sealless_clock"] = clk
                task["last_sealless_at"] = task["last_release_at"]
                task["last_sealless_check"] = "sealless-short-attempt"
                self.log_event("alarm", task["id"],
                               f"SEAL-LESS SHORT ATTEMPT (not counted): attempt gen {gen} ended by clock {clk} after {age:.1f} min (< {SEALLESS_MIN_ATTEMPT_MIN:.0f} min fair-chance floor) with no seal: {why}")
            else:
                task["sealless_deaths"] = int(task.get("sealless_deaths") or 0) + 1
                task["last_sealless_clock"] = clk
                task["last_sealless_at"] = task["last_release_at"]
                task["last_sealless_check"] = "sealless"
                self.log_event("alarm", task["id"],
                               f"SEAL-LESS DEATH ({task['sealless_deaths']}): attempt gen {gen} ended by clock {clk} with no seal: {why}")
                if task["sealless_deaths"] >= SEALLESS_HOLD_THRESHOLD and not task.get("quarantined"):
                    _trip_breaker(self, task, "sealless",
                                  f"sealless death without seal: {task['sealless_deaths']} attempts ended with no seal (last clock {clk})")
        return clk

    def fence(self, task, why="liveness check: worker gone", clock=None):
        """FENCE (Fable field-report-2 Gap 1): bump the generation NOW
        (the zombie's writes refuse from this instant), clear worker/
        lease/substage, return the task to Waiting at once — and record
        a PENDING fence carrying the worker + leased classes + declared
        call maximum. The SLOT is NOT freed here: the picker counts a
        pending fence against LEASE_CAPS and never re-picks the task
        until free() runs. Idempotent-ish: re-fencing replaces the
        pending fence (worker already cleared, so worker=None).

        DUPLICATE-FENCE GUARD (SYSFIX-BREAKER-SEALLESS-DEATH-WITHOUT-
        SEAL-R2, Dec 10, 2026): a fence only ends a LIVE attempt when
        the task is Doing. Re-fencing an already-fenced task (state
        Waiting, worker already cleared) is NOT a new attempt death:
        the first fence already bumped the generation, so each re-fence
        presented a NEW attempt_generation, and attempt_age_min still
        read the ORIGINAL spawned_at — so one physical death was
        counted once per re-fence. Specimen: SYSFIX-BOARD-TRUTHFUL-
        DOING-1796887549716, spawned 07:27Z, exit-closer fence 07:51:52Z
        counted death 1 (24.6 min, legit), then two liveness re-fences
        at 07:51:53Z and 07:52:14Z counted phantom deaths 2 and 3 and
        tripped the seal-less breaker on a single attempt. A duplicate
        fence now changes NOTHING: no generation bump, no fence-record
        replacement (the original worker evidence survives), and no
        record_attempt_release — so no clock / seal-less / empty-diff
        counter can increment for an attempt that already ended."""
        if task.get("state") != "Doing":
            self.log_event("fence", task["id"],
                           f"DUPLICATE FENCE SUPPRESSED: task is {task.get('state')}, not Doing — "
                           f"the live attempt (if any) already ended at an earlier fence; "
                           f"no generation bump, no release counting: {why}")
            return task.get("assignment_generation")
        if not attempt_had_live_worker(task):
            # WORKER-LESS FENCE SUPPRESSED (R3): a Doing row with no
            # worker / spawn stamp / first heartbeat this attempt is a
            # pick awaiting dispatch, not a live attempt — the picker's
            # pick-expiry (no strike, no counting) owns its return to
            # Waiting. Fencing it here bumped the generation and, via
            # record_attempt_release, counted a phantom seal-less death
            # (specimen FO-DROP-1796891273469 gen 8, Dec 10, 2026).
            self.log_event("fence", task["id"],
                           f"WORKER-LESS FENCE SUPPRESSED: Doing but no live worker this attempt "
                           f"(worker=None, no spawn stamp, no first heartbeat) — pick awaiting "
                           f"dispatch; no generation bump, no release counting: {why}")
            return task.get("assignment_generation")
        worker = task.get("worker")
        classes = valid_resource_classes(task)
        attempt_gen = task.get("assignment_generation")
        self.bump_generation(task, f"fence: {why}")
        task["kill_requested_at"] = now_iso()
        self.log_event("kill", task["id"],
                       f"KILL/FENCE: assignment generation invalidated; worker={worker}")
        task["worker"] = None
        task["lease_expires_at"] = None
        task["substage"] = None
        task["lease_flagged"] = False
        task["spawn_stamp"] = None
        self.log_event("reset", task["id"], "RESET: worker/lease/substage cleared")
        task["fence"] = {"at": now_iso(), "worker": worker, "why": why,
                         "resource_classes": classes,
                         "call_max_min": declared_call_max_min(task),
                         "generation": task["assignment_generation"],
                         "freed_at": None, "free_reason": None}
        self.set_state(task, "Waiting",
                       "fenced: generation bumped, returned to Waiting; slot held until FREE (worker ended or call maximum elapsed)")
        self.log_event("fence", task["id"],
                       f"FENCE: slot(s) {classes} HELD pending FREE; worker={worker}")
        self.record_attempt_release(task, clock, why, kind="fence", attempt_generation=attempt_gen)
        return task["assignment_generation"]

    def free(self, task, reason):
        """FREE: release the fenced slot. Only valid with a pending
        fence; stamps freed_at + reason and logs the release event.
        After FREE the picker no longer counts the fence and the task
        is pickable again."""
        f = pending_fence(task)
        if f is None:
            raise ValueError(f"FREE REFUSED for {task['id']}: no pending fence")
        f["freed_at"] = now_iso()
        f["free_reason"] = reason
        task.setdefault("fence_history", []).append(dict(f))
        self.log_event("release", task["id"], f"FREE: slot released — {reason}")
        self.log_event("free", task["id"], f"FREE: {reason}")
        self.touch(task)
        return f

    def kill_reset_release(self, task, why="liveness check: worker gone", clock=None):
        """Back-compat name (Fable #7 callers: watcher release-lease,
        hung_check --execute). Since the Fence/Free split this performs
        FENCE only: generation bump + reset + task -> Waiting in one
        locked write. The slot FREE is deferred to fence_check.py /
        `ledger_lib.py free` under the free conditions — no path frees
        a slot at kill time any more."""
        return self.fence(task, why, clock=clock)

    def heartbeat(self, task, step=None):
        """HEARTBEAT LEASE (amendment 4): renews the lease to now + 10 min.
        FIRST HEARTBEAT (Fable #5): the first heartbeat a task ever
        receives is stamped in first_heartbeat_at — that stamp is what
        proves a spawn actually took, and clears the first-heartbeat
        deadline.
        STEP LABEL (DUET-LEG-10): when step is given, it is stored as
        current_step AND note (render_board reads note as the latest
        heartbeat step verbatim), stamped with last_heartbeat_at, and
        written to heartbeats/<task_id>.json — the board's proof source.
        A heartbeat without a step keeps the previous step label."""
        from datetime import datetime, timedelta, timezone
        if not task.get("first_heartbeat_at"):
            task["first_heartbeat_at"] = now_iso()
            task["first_heartbeat_deadline_at"] = task.get("first_heartbeat_deadline_at")
            self.log_event("heartbeat", task["id"], "first heartbeat received (spawn proven)")
        task["lease_expires_at"] = (datetime.now(timezone.utc) + timedelta(minutes=10)).isoformat(timespec="seconds")
        task["updated_at"] = now_iso()
        _at = now_iso()
        task["last_heartbeat_at"] = _at
        if step and str(step).strip():
            # PROGRESS-RENEWAL baseline capture: the FIRST heartbeat of
            # a generation that carries a step records the PRE-change
            # label as the progress baseline, so progress-check can
            # tell an observed step change during this attempt from
            # the label the row was created with.
            try:
                _gen = int(task.get("assignment_generation") or 0)
            except (TypeError, ValueError):
                _gen = -1
            _pr = task.get("progress_renewal")
            if not (isinstance(_pr, dict) and int(_pr.get("generation") or -1) == _gen):
                _base = progress_state(task, _gen)
                _base["last_step"] = task.get("current_step")
                task["progress_renewal"] = _base
            task["current_step"] = str(step)
            task["note"] = str(step)
        write_heartbeat_file(task, _at, task.get("current_step") or step or task.get("note") or "")
        self.log_event("heartbeat", task["id"],
                       f"heartbeat step: {task.get('current_step') or step or ''}" if (step or task.get("current_step")) else "heartbeat")
        # LIVENESS-CLEAR (SYSFIX-WATCHER-LIVENESS-CLEAR-20261208): a
        # generation-checked heartbeat IS liveness proof from the worker
        # itself — the strongest evidence there is. It MUST clear a stale
        # lease_flagged: before this, heartbeat renewed the lease but left
        # the flag set by picker.py forever (no code path cleared it), so
        # a worker that heartbeated fresh after a long call stayed flagged
        # and exhaustion_check stayed RED on a working row.
        if task.get("lease_flagged"):
            task["lease_flagged"] = False
            self.log_event("heartbeat", task["id"],
                           "LIVENESS CLEARED by heartbeat — lease_flagged cleared (worker proved alive by its own generation-checked heartbeat)")

    def record_progress(self, task, artifact_path=None):
        """PROGRESS-RENEWAL: evaluate one ~3-min progress window for the
        task's CURRENT generation and, when progress landed and the cap
        is not reached, RENEW the lease (now + 10 min, the heartbeat
        lease shape) and clear lease_flagged. Generation fencing is the
        caller's job (CLI progress-check runs check_generation first);
        the state written here is stamped with the current generation,
        so a later generation starts from a fresh zero state. Returns
        the evaluation dict plus {renewed, windows, cap_reached}."""
        from datetime import datetime, timedelta, timezone
        gen = int(task.get("assignment_generation") or 0)
        ev = evaluate_progress(self.data, task, gen, artifact_path=artifact_path)
        pr = progress_state(task, gen)
        pr["generation"] = gen
        pr["last_checked_at"] = now_iso()
        # always track the latest observed anchors so the NEXT window
        # measures change from here, progress or not
        if ev.get("checkpoint_head"):
            pr["last_checkpoint_head"] = ev["checkpoint_head"]
        if ev.get("artifact_hash"):
            pr["last_artifact_hash"] = ev["artifact_hash"]
            pr["last_artifact_path"] = ev.get("artifact_path")
        if task.get("current_step"):
            pr["last_step"] = task.get("current_step")
        renewed = False
        cap_reached = False
        if ev["progress"]:
            if int(pr.get("consecutive_windows") or 0) >= PROGRESS_MAX_WINDOWS:
                cap_reached = True
                self.log_event("alarm", task["id"],
                               f"PROGRESS-RENEWAL CAP REACHED: {PROGRESS_MAX_WINDOWS} consecutive renewed windows for gen {gen} — no further renewal; parent seat decides from the progress file (signal was {ev['signal']}: {ev['detail']})")
            else:
                pr["windows"] = int(pr.get("windows") or 0) + 1
                pr["consecutive_windows"] = int(pr.get("consecutive_windows") or 0) + 1
                pr["last_signal"] = ev["signal"]
                pr["last_at"] = now_iso()
                pr["banked"] = True
                task["lease_expires_at"] = (datetime.now(timezone.utc) + timedelta(minutes=10)).isoformat(timespec="seconds")
                if task.get("lease_flagged"):
                    task["lease_flagged"] = False
                renewed = True
                self.log_event("heartbeat", task["id"],
                               f"PROGRESS-RENEWAL gen {gen}: window {pr['consecutive_windows']}/{PROGRESS_MAX_WINDOWS} renewed on {ev['signal']} signal ({ev['detail']}); lease -> {task['lease_expires_at']}")
        else:
            # one window with NO progress: normal rules resume
            pr["consecutive_windows"] = 0
            pr["last_signal"] = None
            self.log_event("heartbeat", task["id"],
                           f"PROGRESS-CHECK gen {gen}: no progress this window ({ev['detail']}); consecutive renewed windows reset to 0 — normal fence/breaker rules resume")
        task["progress_renewal"] = pr
        self.touch(task)
        ev.update({"renewed": renewed, "cap_reached": cap_reached,
                   "windows": int(pr.get("windows") or 0),
                   "consecutive_windows": int(pr.get("consecutive_windows") or 0)})
        return ev

    def clear_lease_flag(self, task, reason):
        """LIVENESS-CLEAR (SYSFIX-WATCHER-LIVENESS-CLEAR-20261208): clear
        lease_flagged for a Doing row whose worker a caller has VERIFIED
        alive (liveness_clear.py: fresh heartbeat lease and/or fresh
        registry activity — including fleet-session-owned workers, which
        appear in registry-snapshot.json like any other worker). Renews
        the lease to now+10 min when it has already expired (the
        flagged-alive long-call case: the worker is alive but inside a
        call, so its lease lapsed — 'keep the lease' means a live lease).
        Refused for non-Doing / unflagged rows. NEVER releases, fences,
        or bumps the generation — a dead worker keeps its flag and is
        handled by release-lease, not here."""
        from datetime import datetime, timedelta, timezone
        if task.get("state") != "Doing":
            raise ValueError(f"clear-flag refused for {task['id']}: state is {task.get('state')}, not Doing")
        if not task.get("lease_flagged"):
            raise ValueError(f"clear-flag refused for {task['id']}: lease is not flagged")
        task["lease_flagged"] = False
        exp = task.get("lease_expires_at")
        renewed = False
        try:
            exp_dt = datetime.fromisoformat(str(exp).replace("Z", "+00:00")) if exp else None
        except ValueError:
            exp_dt = None
        if exp_dt is None or exp_dt <= datetime.now(timezone.utc):
            task["lease_expires_at"] = (datetime.now(timezone.utc) + timedelta(minutes=10)).isoformat(timespec="seconds")
            renewed = True
        self.touch(task)
        self.log_event("heartbeat", task["id"],
                       f"LIVENESS CLEARED — lease_flagged cleared: {reason}" + ("; lease renewed to +10 min" if renewed else ""))
        return renewed

    def set_checkpoint_baseline(self, task, repo, head_value):
        """GIT CHECKPOINT (SYSFIX-GIT-CHECKPOINT-20261207): record the
        build repo HEAD at attempt start. One baseline per generation:
        re-recording for the same generation is refused so a worker
        cannot move its own baseline past its progress."""
        gen = int(task.get("assignment_generation") or 0)
        base = task.get("checkpoint_baseline")
        if isinstance(base, dict) and int(base.get("generation") or -1) == gen:
            raise ValueError(f"checkpoint baseline already recorded for {task['id']} gen {gen}")
        task["checkpoint_baseline"] = {"repo": str(repo),
                                       "head": None if head_value in (None, "none", "") else str(head_value),
                                       "generation": gen, "at": now_iso()}
        self.log_event("checkpoint", task["id"],
                       f"checkpoint baseline gen {gen}: repo={repo} head={task['checkpoint_baseline']['head']}")
        self.touch(task)
        return task["checkpoint_baseline"]

    def record_checkpoint(self, task, repo, head_value):
        """GIT CHECKPOINT: record one checkpoint commit's HEAD for the
        current generation. Refused when no baseline exists for this
        generation or the head equals the baseline head (an empty
        diff is not a checkpoint)."""
        gen = int(task.get("assignment_generation") or 0)
        base = task.get("checkpoint_baseline")
        if not isinstance(base, dict) or int(base.get("generation") or -1) != gen:
            raise ValueError(f"checkpoint refused for {task['id']}: no checkpoint baseline for gen {gen} (run git_checkpoint.py baseline first)")
        if not head_value or head_value == "none" or head_value == base.get("head"):
            raise ValueError(f"checkpoint refused for {task['id']}: head {head_value!r} does not advance past baseline (empty diff is not a checkpoint)")
        prev = task.get("checkpoint") if isinstance(task.get("checkpoint"), dict) else {}
        count = int(prev.get("count") or 0) + 1 if int(prev.get("generation") or -1) == gen else 1
        task["checkpoint"] = {"repo": str(repo), "head": str(head_value),
                              "generation": gen, "at": now_iso(), "count": count}
        self.log_event("checkpoint", task["id"],
                       f"checkpoint #{count} gen {gen}: repo={repo} head={head_value}")
        self.touch(task)
        return task["checkpoint"]

    def stamp_spawn(self, task, run_id):
        """SPAWN STAMP (Fable round 2): written by the Spawner BEFORE it
        spawns, under the ledger lock, only when the task carries no
        live stamp for the current generation. Records {at, run_id,
        generation, worker: None}; stamps spawned_at and the
        first-heartbeat deadline FROM THE STAMP (the first-heartbeat
        clock starts here, not at the pick). Returns the stamp. A stamp
        whose worker never appears is reverted by the picker's
        PICK_EXPIRY_MIN expiry with no strike."""
        from datetime import timedelta
        now = datetime.now(timezone.utc)
        stamp = {"at": now.isoformat(timespec="seconds"),
                 "run_id": run_id,
                 "generation": int(task.get("assignment_generation") or 0),
                 "worker": None}
        task["spawn_stamp"] = stamp
        task["first_heartbeat_at"] = None
        task["spawned_at"] = stamp["at"]
        task["first_heartbeat_deadline_at"] = (
            now + timedelta(minutes=FIRST_HEARTBEAT_MIN)).isoformat(timespec="seconds")
        task["updated_at"] = now_iso()
        self.log_event("spawn-stamp", task["id"],
                       f"spawn stamp written by spawner run {run_id} "
                       f"(generation {stamp['generation']}); first heartbeat due by "
                       f"{task['first_heartbeat_deadline_at']}")
        return stamp

    def mark_reported(self, task):
        """WATCHER REPORT STAMP (Fable round 2): after the Watcher's
        batched report includes this Done row, stamp reported_at so no
        later Watcher run reports it again. A Done row with evidence
        and no reported_at is exactly the Watcher's report queue."""
        task["reported_at"] = now_iso()
        self.touch(task)
        self.log_event("report", task["id"], "Done row included in Watcher batched report")
        return task["reported_at"]

    def mark_spawned(self, task, worker_id):
        """Record a spawn (Fable #5 + #7): bumps the assignment generation
        (invalidating any previous/zombie assignee), names the worker,
        stamps spawned_at and the first-heartbeat deadline
        (now + FIRST_HEARTBEAT_MIN). Deliberately does NOT stamp
        first_heartbeat_at and does NOT call heartbeat(): the dispatch
        agent recording the spawn is not proof the worker is alive —
        only the worker's own first heartbeat proves the spawn took.
        Returns the new assignment generation."""
        from datetime import timedelta
        now = datetime.now(timezone.utc)
        # Fable round 2: record the handle into the spawn stamp when one
        # exists (the Spawner stamped before spawning); the stamp's
        # spawned_at/deadline stand — the first-heartbeat clock started
        # at the stamp, so mark-spawned must NOT restart it.
        # SYSFIX-BREAKER-FIRST-HEARTBEAT-NO-FIRST-HEARTBEAT-WITHIN (Dec 6):
        # when a spawn stamp exists, mark-spawned must NOT bump the
        # generation. The worker is ALREADY RUNNING and reads its
        # generation from the ledger (its brief's first step); a bump
        # here races that read — the worker heartbeats with the stamped
        # generation, is REFUSED as stale, self-terminates per its brief,
        # and the first-heartbeat deadline then trips on a healthy spawn
        # (specimen: P-JESTER-MAGE-QUEST-LOOT-BUILD-20261206 gen16 stamp
        # 04:37:50Z, mark-spawned bump to gen17 04:38:26Z, worker write
        # with gen16 REFUSED 04:38:32Z, miss + strike 2 at 04:40:53Z).
        # The stamp already reserved this generation under the lock; the
        # handle record changes nothing about assignment identity.
        stamp = task.get("spawn_stamp")
        if isinstance(stamp, dict) and stamp.get("at"):
            new_gen = int(task.get("assignment_generation") or 0)
            stamp["worker"] = worker_id
            stamp["generation"] = new_gen
            task["worker"] = worker_id
            task["substage"] = "working"
            task["lease_expires_at"] = (now + timedelta(minutes=10)).isoformat(timespec="seconds")
            task["updated_at"] = now_iso()
            self.log_event("spawn", task["id"],
                           f"worker {worker_id} spawned (generation {new_gen}); handle recorded in spawn stamp; first heartbeat due by {task['first_heartbeat_deadline_at']}")
            return new_gen
        # Legacy (pre-split, no spawn stamp): assign IS the assignment
        # action, so it still bumps the generation (Fable #7).
        new_gen = self.bump_generation(task, f"assign worker {worker_id}")
        task["worker"] = worker_id
        task["substage"] = "working"
        task["spawned_at"] = now.isoformat(timespec="seconds")
        task["first_heartbeat_at"] = None
        task["first_heartbeat_deadline_at"] = (
            now + timedelta(minutes=FIRST_HEARTBEAT_MIN)).isoformat(timespec="seconds")
        task["lease_expires_at"] = (now + timedelta(minutes=10)).isoformat(timespec="seconds")
        task["updated_at"] = now_iso()
        self.log_event("spawn", task["id"],
                       f"worker {worker_id} spawned (generation {new_gen}); first heartbeat due by {task['first_heartbeat_deadline_at']}")
        return new_gen

    def revert_no_first_heartbeat(self, task):
        """FIRST-HEARTBEAT MISS (Fable #5): Doing/working, worker named,
        deadline passed, no heartbeat ever -> back to Waiting and ONE
        counted dispatch failure (dispatch_failures, kept for visibility
        and alarming). It NEVER trips the circuit breaker
        (SYSFIX-BREAKER-CLOCK-SPAWNER-TIMEOUT-R2, Dec 10, 2026): no
        worker ever proved alive, so this is a dispatch-infrastructure
        failure, not a task failure — see record_attempt_release."""
        err = (f"no first heartbeat within {FIRST_HEARTBEAT_MIN} min after spawn "
               f"(worker {task.get('worker')}, spawned {task.get('spawned_at')})")
        # Kill first (Fable #7): bump the generation so a late-arriving
        # zombie worker's writes are refused from this instant.
        self.bump_generation(task, "first-heartbeat miss: kill")
        task["dispatch_failures"] = task.get("dispatch_failures", 0) + 1
        task["first_heartbeat_missed_at"] = now_iso()
        task["worker"] = None
        task["lease_expires_at"] = None
        task["substage"] = None
        task["lease_flagged"] = False
        task["spawn_stamp"] = None
        task["spawned_at"] = None
        task["first_heartbeat_deadline_at"] = None
        self.set_state(task, "Waiting",
                       f"first-heartbeat deadline missed ({task['dispatch_failures']}): reverted for re-dispatch")
        self.record_attempt_release(task, "spawner-timeout", err, kind="first-heartbeat-miss")
        self.log_event("alarm", task["id"],
                       f"FIRST-HEARTBEAT MISS ({task['dispatch_failures']}): {err}")
        _feed(f"[fleet-ledger] FIRST-HEARTBEAT MISS {task['id']} ({task['dispatch_failures']}): {err}")
        # NO breaker trip here (SYSFIX-BREAKER-CLOCK-SPAWNER-TIMEOUT-R2):
        # dispatch_failures is a visibility counter only on this path.
        return err


def breaker_cause(kind, err):
    """Fable #10 (Dec 6, 2026): normalise a breaker error to a CAUSE key so a
    storm (e.g. one mirror outage striking every session task) dedupes to ONE
    fix row per cause, not one fix row per task. Deterministic + testable."""
    e = (err or "").lower()
    # SEAL-LESS (SYSFIX-BREAKER-SEALLESS-OTHER-CLOCK-20261207): checked
    # BEFORE the clock scan — a seal-less err names its (possibly
    # "other") clock for context, and keying it clock:other would both
    # resurrect the exempted clock:other cause and split one signature
    # across clocks. All seal-less deaths share ONE cause.
    if kind == "sealless" or "sealless" in e or "seal-less" in e or "without seal" in e or "no seal" in e:
        return "sealless:death-without-seal"
    # EMPTY-DIFF (SYSFIX-GIT-CHECKPOINT-20261207): checked BEFORE the
    # clock scan for the same reason — an empty-diff err names its
    # clock for context, and all empty-diff deaths share ONE cause.
    if kind == "empty-diff" or "empty-diff" in e or "empty diff" in e:
        return "empty-diff:no-checkpoint"
    # NO-NEXT-DECLARATION (SYSFIX-BREAKER-REFUSED-SESSION, Dec 9, 2026):
    # checked BEFORE the clock scan AND the keyword scan below, for the
    # same reason — a Done refusal embeds the task id ("DONE REFUSED
    # for <id>: no next declaration: ..."), and a SESSION-named task id
    # made the "session" keyword branch claim the cause, minting a
    # phantom refused:session fix row and splitting the real signature
    # (specimen: NX-NX-FO-DROP-1796844138942-SESSION-BINDER-LOOT-...,
    # two no-next refusals -> breaker cause refused:session). All
    # no-next-declaration refusals share ONE cause.
    if "no next declaration" in e:
        return "refused:no-next-declaration"
    for _clk in CLOCKS:
        if _clk in e:
            sig = _clk; break
    else:
        sig = None
    if sig is not None:
        return f"clock:{sig}"
    if "stale generation" in e:
        sig = "stale-generation"
    elif "evidence path does not exist" in e:
        sig = "evidence-missing"
    elif "evidence empty" in e:
        sig = "evidence-empty"
    elif "evidence stale" in e:
        sig = "evidence-stale"
    elif "does not carry task id" in e:
        sig = "evidence-no-task-id"
    elif "evidence not unique" in e:
        sig = "evidence-shared"
    elif "not a regular file" in e:
        sig = "evidence-not-file"
    elif "not in" in e and "blocked refused" in e:
        sig = "blocker-type-invalid"
    elif "no script-testable recheck" in e:
        sig = "blocker-no-recheck"
    elif "date blocker without a date" in e:
        sig = "blocker-date-missing"
    elif "blocker without a name" in e:
        sig = "blocker-name-missing"
    elif "mirror" in e:
        sig = "mirror"
    elif "session" in e:
        sig = "session"
    elif "panel" in e:
        sig = "panel"
    elif "timeout" in e or "timed out" in e:
        sig = "timeout"
    elif "rate" in e and "limit" in e:
        sig = "rate-limit"
    elif "network" in e or "connection" in e or "connect" in e:
        sig = "network"
    else:
        import re as _re
        words = _re.sub(r"[^a-z0-9 ]", " ", e).split()
        sig = "-".join(words[:4]) or "unknown"
    return f"{kind}:{sig}"


def _cause_slug(cause):
    import re as _re
    return _re.sub(r"[^A-Z0-9]+", "-", cause.upper()).strip("-")[:48] or "UNKNOWN"


def _is_breaker_fix(t):
    return bool(t.get("is_breaker_fix")) or t.get("source") == "circuit-breaker" \
        or t["id"].startswith("SYSFIX-SPAWN-") or t["id"].startswith("SYSFIX-REFUSED-") \
        or t["id"].startswith("SYSFIX-BREAKER-")


def _feed(line):
    try:
        feed_path = os.path.join(os.path.dirname(FLEET_DIR),
                                 "activity-feed-2026-12-06.log")
        with open(feed_path, "a", encoding="utf-8") as fh:
            fh.write(line + "\n")
    except OSError:
        pass


def _trip_breaker(led, t, kind, err):
    """Fable #2 + #10 (Dec 6, 2026): EXPLICIT BREAKER HOLD tied to its fix task,
    storm dedupe by cause, and a failed fix task escalates to Mike.

    - The held task gets quarantined=True (picker already skips it) PLUS the
      explicit, named hold fields: breaker_hold=True, held_by_fix=<fix id>,
      breaker_cause=<cause key>. render_board shows the hold by name.
    - Dedupe by cause: if an open (non-Done) breaker-fix row already exists
      for the same cause, the task is held by THAT row; no new row is minted.
    - If the tripping task is itself a breaker-fix row, NO nested
      SYSFIX-...-SYSFIX row is created: it is escalated to Mike instead
      (escalated_to_mike=True, waiting_on_mike=True, event + feed line).
    Returns the fix id the task is held by, or None when escalated."""
    cause = breaker_cause(kind, err)
    t["breaker_cause"] = cause
    if _is_breaker_fix(t):
        t["quarantined"] = True
        t["breaker_hold"] = True
        t["held_by_fix"] = None
        t["escalated_to_mike"] = True
        t["waiting_on_mike"] = True
        led.log_event("alarm", t["id"],
                      f"BREAKER FIX FAILED — ESCALATED TO MIKE (cause {cause}): {err}")
        _feed(f"[fleet-ledger] BREAKER FIX FAILED — ESCALATED TO MIKE {t['id']} cause={cause}: {err}")
        return None
    # Storm dedupe: reuse an open fix row for the same cause.
    fix = None
    for cand in led.data["tasks"]:
        if cand["id"] != t["id"] and _is_breaker_fix(cand) \
                and cand.get("breaker_cause") == cause and cand.get("state") != "Done":
            fix = cand
            break
    if fix is None:
        fix_id = f"SYSFIX-BREAKER-{_cause_slug(cause)}"
        # RECURRENCE COLLISION (Dec 9, 2026): the deterministic id is
        # derived from the cause alone, so when the same cause trips
        # again after its fix row already closed Done, the dedupe above
        # (open rows only) finds nothing and this mint produced a SECOND
        # row with the identical id. led.task() resolves the first
        # match, so the new row could never be claimed or spawned
        # (specimen: SYSFIX-BREAKER-REFUSED-DONE-REFUSED-FOR-FO, minted
        # Dec 9 00:33 UTC and again Dec 9 18:13 UTC). If the base id is
        # taken by ANY row, suffix the recurrence ordinal instead.
        _existing_ids = {cand["id"] for cand in led.data["tasks"]}
        if fix_id in _existing_ids:
            _n = 2
            while f"{fix_id}-R{_n}" in _existing_ids:
                _n += 1
            fix_id = f"{fix_id}-R{_n}"
        fix = {
            "id": fix_id, "title": f"System fix: circuit-breaker cause {cause}",
            "state": "Waiting", "substage": None, "resource_class": "desk", "secondary_resource_class": None,
            "priority": "system", "blocked": False, "blocker": None,
            "waiting_on_mike": False, "hibernated": False, "after": None, "worker": None,
            "lease_expires_at": None, "last_alarm_at": None,
            "created_at": now_iso(), "updated_at": now_iso(),
            "state_changed_at": now_iso(), "evidence": None,
            "note": f"Breaker cause {cause}: {err}. Held tasks are listed in held_task_ids; completing this fix releases their holds (done on this row auto-releases, or ledger_lib.py clear-breaker <held_id>).",
            "source": "circuit-breaker", "is_breaker_fix": True,
            "breaker_cause": cause, "held_task_ids": []}
        led.data["tasks"].append(fix)
    held = fix.setdefault("held_task_ids", [])
    if t["id"] not in held:
        held.append(t["id"])
    led.touch(fix)
    t["quarantined"] = True
    t["breaker_hold"] = True
    t["held_by_fix"] = fix["id"]
    led.log_event("alarm", t["id"],
                  f"CIRCUIT BREAKER HOLD: held by {fix['id']} (cause {cause})")
    return fix["id"]


def _release_hold(led, held_task):
    """Clear one task's breaker hold (used by clear-breaker and by a fix
    row's Done auto-release). Resets strike counters."""
    fix_id = held_task.get("held_by_fix")
    held_task["quarantined"] = False
    held_task["breaker_hold"] = False
    held_task["held_by_fix"] = None
    held_task["dispatch_failures"] = 0
    held_task["write_refusals"] = 0
    held_task["attempt_clock_losses"] = {}
    held_task["sealless_deaths"] = 0
    held_task["sealless_short_deaths"] = 0
    held_task["empty_diff_attempts"] = 0
    led.touch(held_task)
    if fix_id:
        fix = led.task(fix_id)
        if fix is not None and held_task["id"] in fix.get("held_task_ids", []):
            fix["held_task_ids"].remove(held_task["id"])
    led.log_event("release", held_task["id"], f"breaker hold released (was held by {fix_id})")


def dependency_status(task, by_id):
    """Script-testable dependency check (Fable #1): returns (satisfied, why).
    Satisfied iff the task has no `after`, or the named task exists and is
    Done. A missing dependency is NOT satisfied (and is a data bug the
    picker alarms on, never a silent pass)."""
    dep_id = task.get("after")
    if not dep_id:
        return True, "no dependency"
    dep = by_id.get(dep_id)
    if dep is None:
        return False, f"dependency {dep_id} does not exist"
    if dep.get("state") != "Done":
        return False, f"dependency {dep_id} is {dep.get('state')}, not Done"
    return True, f"dependency {dep_id} Done"


def retry_info(task):
    """RETRY FLAG (Fable #8, Dec 6, 2026): a task is a RETRY when the picker
    has dispatched it more than once (`attempt` > 1 — incremented by picker.py
    under the ledger lock on every pick and persisted on the task). Returns
    {"attempt": int, "is_retry": bool}. A retry worker must inspect the
    applied state (prior note, ledger events, target artifacts) BEFORE
    applying anything, so a half-finished attempt is never double-applied.
    The dispatch brief carries this flag verbatim (fleet-dispatch cron body,
    step 4b)."""
    attempt = int(task.get("attempt") or 0)
    return {"attempt": attempt, "is_retry": attempt > 1}


def _record_refusal(led, t, err):
    """REFUSED-WRITE LOOP (Duet second-look correction 3): a refused
    Done/Blocked write counts toward the same 2-strike circuit breaker as
    spawn failures and alerts loudly (event + activity feed).

    EXEMPTION (SYSFIX-BREAKER-REFUSED-STALE-GENERATION, Dec 9, 2026):
    a STALE-GENERATION refusal records NO strike and NEVER trips the
    breaker. That refusal is the generation fence WORKING, not a fault
    of the task or its current assignee: the writer is by definition a
    superseded/zombie worker (its assignment was already killed by a
    generation bump and the task already returned to Waiting for
    re-pick), so counting it punishes the victim row for the zombie's
    late write. Specimen: NX-FO-DROP-1796801066080-BINDER-CLEAR-RERUN
    attempt gen7 was fenced to gen8 at 17:35:59Z and its zombie write
    landed 17:36:00Z (strike 1); attempt gen9 was fenced to gen10 at
    17:41:52Z and its zombie write landed 17:43:04Z (strike 2) — two
    individually correct refusals across two different attempts
    quarantined a healthy Waiting row. The refusal is still logged
    loudly (event + feed) so recurrence counting keeps visibility."""
    if "STALE GENERATION REFUSED" in str(err):
        led.log_event("alarm", t["id"],
                      f"REFUSED WRITE (no strike — stale generation): {err}")
        _feed(f"[fleet-ledger] REFUSED WRITE {t['id']} (no strike — stale generation): {err}")
        return
    # EXEMPTION (SYSFIX-BREAKER-REFUSED-NO-NEXT-DECLARATION, Dec 10,
    # 2026): a NO-NEXT-DECLARATION refusal records NO strike and NEVER
    # trips the breaker. Same shape as the stale-generation exemption
    # above and the Dec 8 seal-time rule: the gate is WORKING, and the
    # omission is fixable by the SAME live worker in the SAME run —
    # re-run done with --next, or seal-done with --next (the seal
    # stashes it and the closer applies it). Specimen:
    # FO-DROP-1796856118986 — one no-next done refusal in an earlier
    # attempt (strike 1, that attempt then blocked voluntarily) plus
    # one at 2026-12-10T06:48:41Z in attempt 5 (strike 2) tripped the
    # breaker and quarantined the row; 13 seconds later the same
    # worker sealed WITH a terminal next declaration and the closer
    # closed the task cleanly to Done. Two individually fixable
    # omissions across two attempts must not quarantine a healthy,
    # completable row — the cumulative counter made one in-run
    # correction path look like a repeated fault. The refusal is
    # still logged loudly (event + feed) so recurrence counting keeps
    # visibility, and the Done gate itself is unchanged: a Done
    # without a next declaration still does not land.
    if "no next declaration" in str(err):
        led.log_event("alarm", t["id"],
                      f"REFUSED WRITE (no strike — no-next-declaration, fixable in-run): {err}")
        _feed(f"[fleet-ledger] REFUSED WRITE {t['id']} (no strike — no-next-declaration, fixable in-run): {err}")
        return
    # EXEMPTION (SYSFIX-BREAKER-REFUSED-BLOCKER-NAME-MISSING-R2, Dec 11,
    # 2026): a BLOCKER-WITHOUT-A-NAME refusal records NO strike and NEVER
    # trips the breaker. Same shape as the two exemptions above: the
    # omission is fixable by the SAME live worker in the SAME run (add
    # 'name', or seal-block — and since R2, validate_blocker auto-derives
    # 'name' from 'blocker'/'note' prose, so this refusal now only fires
    # when the dict carries no prose at all). Specimen: held task
    # NX-FO-DROP-1796978874414-PROOF-FAILSAFE-...-ALR — gen6 direct-block
    # refusal 2026-12-11T09:45:49Z (strike 1), corrected by a named seal
    # 4s later; gen9 direct-block refusal 09:54:54Z (strike 2, dict with
    # 'blocker' prose, no 'name'), corrected by a named seal 13s later —
    # two in-run corrections across attempts quarantined a healthy row.
    # The refusal is still logged loudly for recurrence visibility, and
    # the gate itself is unchanged: a nameless, prose-less blocker still
    # does not land.
    if "blocker without a name" in str(err):
        led.log_event("alarm", t["id"],
                      f"REFUSED WRITE (no strike — blocker-name-missing, fixable in-run): {err}")
        _feed(f"[fleet-ledger] REFUSED WRITE {t['id']} (no strike — blocker-name-missing, fixable in-run): {err}")
        return
    t["write_refusals"] = t.get("write_refusals", 0) + 1
    led.log_event("alarm", t["id"], f"REFUSED WRITE ({t['write_refusals']}): {err}")
    _feed(f"[fleet-ledger] REFUSED WRITE {t['id']} ({t['write_refusals']}): {err}")
    if t["write_refusals"] >= 2 and not t.get("quarantined"):
        _trip_breaker(led, t, "refused", err)


def _cli(argv):
    import sys
    if len(argv) < 3:
        print("usage: ledger_lib.py <heartbeat|progress-check|done|block|seal-done|seal-block|spawn-failed|release-lease|clear-flag|kill-reset-release|assign|generation|propose-blocker|set-after|set-secondary|set-estimate|clear-breaker|mark-spawned|stamp-spawn|mark-reported|first-heartbeat-miss|blocker-status> <task_id> [arg] [--gen=<n>] [--est=<minutes>]")
        return 2
    cmd, task_id = argv[1], argv[2]
    # Fable #7: an optional --gen=<n> stamp may appear anywhere after the
    # task id; positional args are the remaining argv in order.
    # Fable #3: an optional --est=<minutes> close-out estimate rides the
    # same way (currently consumed by `done`).
    gen = None
    clock_flag = None
    est_flag = None
    artifact_flag = None
    next_flag = None
    break_glass_flag = None
    pos = []
    for _a in argv[3:]:
        if _a.startswith("--gen="):
            gen = int(_a.split("=", 1)[1])
        elif _a.startswith("--break-glass="):
            break_glass_flag = _a.split("=", 1)[1]
        elif _a.startswith("--clock="):
            clock_flag = _a.split("=", 1)[1]
        elif _a.startswith("--est="):
            est_flag = _a.split("=", 1)[1]
        elif _a.startswith("--next="):
            _raw = _a.split("=", 1)[1]
            if os.path.exists(os.path.expanduser(_raw)):
                with open(os.path.expanduser(_raw), encoding="utf-8") as _fh:
                    next_flag = json.load(_fh)
            else:
                next_flag = json.loads(_raw)
        elif _a.startswith("--artifact="):
            # SCRIPT-CLOSER (SYSFIX-SCRIPT-CLOSER-FLEET-BUILD, Dec 8,
            # 2026): seal-done's seal-manifest — a path to a JSON file
            # or an inline JSON object (jar_path, sha256, prev_jar_path,
            # source_dir, expect_absent/present, paired_rule, proof_owed).
            _raw = _a.split("=", 1)[1]
            if os.path.exists(os.path.expanduser(_raw)):
                with open(os.path.expanduser(_raw), encoding="utf-8") as _fh:
                    artifact_flag = json.load(_fh)
            else:
                artifact_flag = json.loads(_raw)
        else:
            pos.append(_a)
    argv = [argv[0], cmd, task_id] + pos
    if cmd == "validate-schema":
        # ledger_lib.py validate-schema all|<task_id> — READ-ONLY audit:
        # full validate_row on every row (or one row), naming each defect
        # with its schema:<field> rule id. Writes nothing. Exit 3 when
        # any problem is found, so scripts can gate on it.
        with open(LEDGER_PATH, "r", encoding="utf-8") as fh:
            _data = json.load(fh)
        _tasks = _data.get("tasks", [])
        if task_id == "all":
            _bad = validate_ledger(_tasks)
            if not _bad:
                print(f"schema ok: all {len(_tasks)} rows valid")
                return 0
            for _tid, _probs in _bad.items():
                print(f"schema INVALID {_tid}: " + "; ".join(_probs))
            print(f"schema: {len(_bad)} of {len(_tasks)} rows invalid")
            return 3
        _t = next((x for x in _tasks if x.get("id") == task_id), None)
        if _t is None:
            print(f"no such task: {task_id}")
            return 2
        _probs = validate_row(_t, _tasks)
        if _probs:
            print(f"schema INVALID {task_id}: " + "; ".join(_probs))
            return 3
        print(f"schema ok {task_id}")
        return 0
    if cmd == "signal":
        # ledger_lib.py signal <event-name> — not a task command: drop a
        # signal file discharging every blocker whose recheck_trigger is
        # event:<name> on the next picker cycle (continuous re-check).
        sp = signal_path(task_id)
        if not sp:
            print(f"REFUSED: signal name {task_id!r} is not a safe signal name")
            return 3
        os.makedirs(os.path.dirname(sp), exist_ok=True)
        with open(sp, "w", encoding="utf-8") as fh:
            fh.write(now_iso() + "\n")
        print(f"signal ok {task_id} -> {sp}")
        return 0
    with Ledger() as led:
        t = led.task(task_id)
        if t is None:
            print(f"no such task: {task_id}")
            return 2
        if cmd == "set-estimate":
            # ledger_lib.py set-estimate <task_id> <minutes|none>
            raw = argv[3] if len(argv) > 3 else None
            try:
                led.set_estimate(t, raw)
            except ValueError as e:
                print(f"REFUSED: {e}")
                return 3
            print(f"estimate ok {task_id} -> {t.get('estimate_min')}")
        elif cmd == "checkpoint-baseline":
            # ledger_lib.py checkpoint-baseline <task_id> <repo> <head|none> [--gen=<n>]
            # GIT CHECKPOINT (SYSFIX-GIT-CHECKPOINT-20261207): called by
            # git_checkpoint.py baseline; records the attempt-start HEAD.
            repo = argv[3] if len(argv) > 3 else None
            head_value = argv[4] if len(argv) > 4 else None
            if not repo:
                print("REFUSED: checkpoint-baseline needs a repo path")
                return 3
            try:
                led.check_generation(t, gen)
                led.set_checkpoint_baseline(t, repo, head_value)
            except ValueError as e:
                print(f"REFUSED: {e}")
                return 3
            print(f"checkpoint baseline ok {task_id} gen {t['checkpoint_baseline']['generation']} head={t['checkpoint_baseline']['head']}")
        elif cmd == "checkpoint":
            # ledger_lib.py checkpoint <task_id> <repo> <head> [--gen=<n>]
            # GIT CHECKPOINT: called by git_checkpoint.py checkpoint after
            # it commits; records the advancing HEAD. An empty diff (head
            # == baseline head) is refused by record_checkpoint.
            repo = argv[3] if len(argv) > 3 else None
            head_value = argv[4] if len(argv) > 4 else None
            if not repo or not head_value:
                print("REFUSED: checkpoint needs a repo path and a head")
                return 3
            try:
                led.check_generation(t, gen)
                led.record_checkpoint(t, repo, head_value)
            except ValueError as e:
                print(f"REFUSED: {e}")
                return 3
            print(f"checkpoint ok {task_id} #{t['checkpoint']['count']} gen {t['checkpoint']['generation']} head={t['checkpoint']['head']}")
        elif cmd == "set-secondary":
            # ledger_lib.py set-secondary <task_id> <class|none>
            sec = argv[3] if len(argv) > 3 else None
            try:
                led.set_secondary_resource_class(t, sec)
            except ValueError as e:
                print(f"REFUSED: {e}")
                return 3
            print(f"secondary ok {task_id} -> {t.get('secondary_resource_class')} (classes: {valid_resource_classes(t)})")
        elif cmd == "set-after":
            # ledger_lib.py set-after <task_id> <dep_task_id|none>
            dep = argv[3] if len(argv) > 3 else None
            if dep in (None, "none", ""):
                dep = None
            try:
                led.set_after(t, dep)
            except ValueError as e:
                print(f"REFUSED: {e}")
                return 3
            print(f"after ok {task_id} -> {dep}")
        elif cmd == "progress-check":
            # ledger_lib.py progress-check <task_id> [artifact_path] [--gen=<n>]
            # PROGRESS-RENEWAL (SYSFIX-PROGRESS-RENEWAL-20261210): one
            # ~3-min progress window — generation-checked (a stale gen
            # is a zombie: REFUSED, never renews a successor's lease).
            try:
                led.check_generation(t, gen)
            except ValueError as e:
                _record_refusal(led, t, str(e))
                print(f"REFUSED: {e}")
                print(f"SELF-TERMINATE {task_id}: your assignment generation was bumped (you were killed / superseded). Stop work immediately, make no further ledger writes, and end your run.")
                return 3
            _art = argv[3] if len(argv) > 3 else None
            _ev = led.record_progress(t, artifact_path=_art)
            print(f"progress-check {task_id} gen {int(t.get('assignment_generation') or 0)}: "
                  f"progress={_ev['progress']} signal={_ev['signal']} renewed={_ev['renewed']} "
                  f"windows={_ev['windows']} consecutive={_ev['consecutive_windows']} "
                  f"cap_reached={_ev['cap_reached']} lease -> {t.get('lease_expires_at')} ({_ev['detail']})")
        elif cmd == "heartbeat":
            try:
                led.check_generation(t, gen)
            except ValueError as e:
                _record_refusal(led, t, str(e))
                print(f"REFUSED: {e}")
                # HEARTBEAT-SIDE GENERATION CHECK (SYSFIX-WATCHER-KILL-
                # GENERATION-ONLY-20261206): a heartbeat is the one ledger
                # touch every live worker makes at least every 5 min, so
                # it is where a generation-bumped (killed) worker learns
                # of its kill. The signal below is an instruction to the
                # calling worker: stop NOW instead of burning compute
                # until its next substantive ledger write.
                print(f"SELF-TERMINATE {task_id}: your assignment generation "
                      f"was bumped (you were killed / superseded). Stop work "
                      f"immediately, make no further ledger writes, and end "
                      f"your run — do not retry this heartbeat.")
                return 3
            _step = argv[3] if len(argv) > 3 else None
            led.heartbeat(t, step=_step)
            print(f"heartbeat ok {task_id} lease -> {t['lease_expires_at']} step={t.get('current_step') or ''}")
        elif cmd == "generation":
            print(f"{task_id} generation={int(t.get('assignment_generation') or 0)} worker={t.get('worker')}")
        elif cmd == "assign":
            # ledger_lib.py assign <task_id> <worker_id> — the dispatch
            # agent's spawn stamp: bumps the generation (invalidating any
            # previous/zombie assignee), names the worker, sets substage
            # working + a 10-min heartbeat lease. Prints the NEW generation;
            # the worker must carry it (--gen=<n>) on its ledger writes.
            worker_id = argv[3] if len(argv) > 3 else None
            if not worker_id:
                print("REFUSED: assign needs a worker id")
                return 3
            # Fable #5: assign IS the spawn stamp — it also stamps
            # spawned_at + the first-heartbeat deadline, and does NOT
            # itself count as a heartbeat (see mark_spawned).
            new_gen = led.mark_spawned(t, worker_id)
            led.touch(t)
            print(f"assigned {task_id} worker={worker_id} generation={new_gen} first-heartbeat due {t['first_heartbeat_deadline_at']}")
        elif cmd == "mark-spawned":
            # Alias of assign (Fable #5 name for the same spawn stamp).
            worker_id = argv[3] if len(argv) > 3 else None
            if not worker_id:
                print("REFUSED: mark-spawned needs a worker id")
                return 3
            new_gen = led.mark_spawned(t, worker_id)
            print(f"mark-spawned ok {task_id} worker={worker_id} generation={new_gen} first-heartbeat due {t['first_heartbeat_deadline_at']}")
        elif cmd in ("stamp-spawn", "claim-spawn"):
            # ledger_lib.py stamp-spawn|claim-spawn <task_id> <spawner_run_id> [--gen=<n>]
            # claim-spawn is the FR7 name for the same atomic claim: this
            # call runs under the Ledger flock, confirms Doing + current
            # generation + no existing stamp, then stamps — the spawner
            # calls it per pick IMMEDIATELY before that pick's spawn,
            # never batch-claiming ahead (SYSFIX-SPAWNER-BOUND-ATOMIC-
            # CLAIM-20261207).
            # Fable round 2: the Spawner writes this BEFORE spawning.
            # Refused (stale-generation rules) when --gen is stale, and
            # refused when a live stamp for the current generation
            # already names/records a spawn in flight — a second stamp
            # would mean a second worker on the task.
            run_id = argv[3] if len(argv) > 3 else None
            if not run_id:
                print("REFUSED: stamp-spawn needs a spawner run id")
                return 3
            try:
                led.check_generation(t, gen)
            except ValueError as e:
                _record_refusal(led, t, str(e))
                print(f"REFUSED: {e}")
                return 3
            stamp = t.get("spawn_stamp")
            if isinstance(stamp, dict) and stamp.get("generation") == int(t.get("assignment_generation") or 0) \
                    and t.get("substage") in ("awaiting-dispatch", "working"):
                print(f"REFUSED: {task_id} already carries a spawn stamp for generation "
                      f"{stamp.get('generation')} (run {stamp.get('run_id')}, worker {stamp.get('worker')})")
                return 3
            stamp = led.stamp_spawn(t, run_id)
            print(f"spawn-stamp ok {task_id} run={run_id} generation={stamp['generation']} first-heartbeat due {t['first_heartbeat_deadline_at']}")
        elif cmd == "mark-reported":
            # ledger_lib.py mark-reported <task_id> — Watcher report stamp.
            ra = led.mark_reported(t)
            print(f"reported ok {task_id} reported_at={ra}")
        elif cmd == "first-heartbeat-miss":
            # Manual/test invocation of the Fable #5 revert; the picker
            # watch applies the same path automatically every cycle.
            if not first_heartbeat_overdue(t):
                print(f"not overdue {task_id} (no revert)")
                return 0
            err = led.revert_no_first_heartbeat(t)
            print(f"first-heartbeat miss recorded {task_id} count={t['dispatch_failures']}: {err}")
        elif cmd == "blocker-status":
            # Fable #11 read-only hold ageing: category, age, deadlines.
            info = blocker_age_info(t)
            print(f"{task_id} category={info['category']} "
                  f"blocked_at={info['blocked_at'].isoformat(timespec='seconds') if info['blocked_at'] else None} "
                  f"age_hours={info['age_hours']:.1f}" if info['age_hours'] is not None else
                  f"{task_id} category={info['category']} blocked_at=None age_hours=None")
            print(f"  escalate_at={info['escalate_at'].isoformat(timespec='seconds') if info['escalate_at'] else None} "
                  f"overdue={info['overdue']} escalated={info['escalated']} "
                  f"review_at={(info['review_at'].isoformat(timespec='seconds') if info['review_at'] else None)} "
                  f"review_due={info['review_due']}")
            _ev = blocker_evaluability(t)
            print(f"  evaluable={_ev['evaluable']} kind={_ev['kind']} — {_ev['detail']}")
        elif cmd == "fence":
            new_gen = led.fence(t, argv[3] if len(argv) > 3 else "liveness check: worker gone", clock=clock_flag)
            print(f"fence ok {task_id} -> Waiting generation={new_gen} (slot HELD pending FREE)")
        elif cmd == "free":
            try:
                f = led.free(t, argv[3] if len(argv) > 3 else "free conditions met")
            except ValueError as e:
                print(f"REFUSED: {e}")
                return 3
            print(f"free ok {task_id} slot released ({f['free_reason']})")
        elif cmd == "verify-gen":
            # Companion rule (Gap 1a): a worker re-reads its generation
            # BEFORE every outside-world change (server action, repo
            # push, shared-file write), not only at heartbeat. Exit 0 =
            # current; exit 3 + SELF-TERMINATE = stale, stop now.
            try:
                led.check_generation(t, gen)
            except ValueError as e:
                print(f"REFUSED: {e}")
                print(f"SELF-TERMINATE {task_id}: generation stale — do NOT make the outside-world change; stop work immediately.")
                return 3
            print(f"gen-current ok {task_id} generation={int(t.get('assignment_generation') or 0)}")
        elif cmd == "kill-reset-release":
            # Fable #7 ordered teardown; see Ledger.kill_reset_release.
            new_gen = led.kill_reset_release(t, argv[3] if len(argv) > 3 else "liveness check: worker gone", clock=clock_flag)
            print(f"kill-reset-release ok {task_id} -> Waiting generation={new_gen}")
        elif cmd == "clear-breaker":
            # Release a breaker hold: on a held task, releases that task; on a
            # fix task, releases every task it holds.
            targets = []
            if _is_breaker_fix(t) and t.get("held_task_ids"):
                targets = [led.task(i) for i in list(t["held_task_ids"])]
            else:
                targets = [t]
            for ht in targets:
                if ht is not None:
                    _release_hold(led, ht)
                    print(f"breaker hold released {ht['id']}")
            if _is_breaker_fix(t):
                t["quarantined"] = False
                t["breaker_hold"] = False
                t["escalated_to_mike"] = False
                t["waiting_on_mike"] = False
            print(f"clear-breaker ok {task_id}")
        elif cmd == "validate-evidence":
            # Fable #9 pre-flight: check a candidate evidence path against
            # the strengthened Done gate WITHOUT writing (no refusal is
            # recorded — this is how a worker fixes its record before the
            # real done write). Exit 3 + the problems when it would fail.
            probs = validate_done_evidence(t, argv[3] if len(argv) > 3 else None,
                                           led.data.get("tasks", []))
            if probs:
                print(f"evidence INVALID for {task_id}: " + "; ".join(probs))
                return 3
            print(f"evidence ok {task_id}")
        elif cmd in ("seal-done", "seal-block"):
            # SEAL (SYSFIX-SEAL-AND-CLOSER-20261207): the worker's last
            # substantive act BEFORE its done/block call. Generation is
            # checked under the lock (a stale seal is refused with the
            # SELF-TERMINATE signal, exactly like a stale heartbeat) and
            # a done seal's evidence is pre-validated against the Fable
            # #9 gate, so a seal the closer would reject is refused HERE,
            # while the worker is still alive to fix it. The seal itself
            # is one atomic file in seals/ (closer.write_seal); the
            # picker-run closer applies it if the worker dies before its
            # own done/block lands. Sealing does NOT close the task —
            # the worker still attempts done/block as the fast path.
            try:
                led.check_generation(t, gen)
            except ValueError as e:
                _record_refusal(led, t, str(e))
                print(f"REFUSED: {e}")
                print(f"SELF-TERMINATE {task_id}: seal refused — if the "
                      f"generation is stale your assignment was killed / "
                      f"superseded; stop work and make no further writes.")
                return 3
            if cmd == "seal-done":
                # SYSFIX-BREAKER-REFUSED-DONE-REFUSED-FOR-FO (Dec 8, 2026):
                # seal-time pre-validation is refused with NO refusal
                # strike — same rule as the write_seal exception path
                # below and the SYSFIX-BREAKER-REFUSED-BLOCKER-NAME-
                # MISSING precedent. A seal is NOT a Done write: the
                # worker is still alive to fix the evidence / next
                # declaration and re-seal. Counting it as a strike meant
                # ONE omission (no --next) scored strike 1 at seal time
                # and strike 2 on the done fast path, tripping the
                # breaker on a task whose seal the closer could have
                # applied cleanly (FO-DROP-1796775164246, Dec 8, 2026:
                # refused-done strike landed at write_refusals=2 with a
                # prior stale-generation strike already on the row).
                probs = validate_done_evidence(
                    t, argv[3] if len(argv) > 3 else None,
                    led.data.get("tasks", []))
                _nxt = next_flag if next_flag is not None else t.get("next")
                probs = probs + validate_next_decl(t, _nxt, led.data.get("tasks", []))
                if probs:
                    print(f"REFUSED: SEAL REFUSED for {task_id}: "
                          + "; ".join(probs))
                    print(f"seal not written and NO refusal strike recorded "
                          f"for {task_id} — fix the seal arguments and re-seal.")
                    return 3
            import closer as _closer
            try:
                if cmd == "seal-done":
                    path = _closer.write_seal(
                        task_id, int(t.get("assignment_generation") or 0), "done",
                        evidence=argv[3], note=argv[4] if len(argv) > 4 else None,
                        worker=t.get("worker"), artifact=artifact_flag,
                        next_decl=(next_flag if next_flag is not None else t.get("next")))
                else:
                    path = _closer.write_seal(
                        task_id, int(t.get("assignment_generation") or 0), "blocked",
                        blocker=json.loads(argv[3]),
                        note=argv[4] if len(argv) > 4 else None,
                        worker=t.get("worker"))
            except (ValueError, json.JSONDecodeError) as e:
                print(f"REFUSED: seal not written: {e}")
                return 3
            # Stamp the row itself (SYSFIX-BREAKER-SEALLESS-OTHER-CLOCK-
            # 20261207): the seal-less breaker reads this stamp (plus
            # events / seal files) to prove an attempt sealed before it
            # died — the row stamp survives event-tail trimming.
            if cmd == "seal-done":
                # SYSFIX-BREAKER-REFUSED-DONE-REFUSED-FOR-FO (Dec 8,
                # 2026): STASH the validated next declaration on the row.
                # mark_done's contract already says it falls back to "a
                # declaration already stored on the row (seal /
                # declare-next)", but the seal path never stored it —
                # the declaration lived ONLY in the seal file, which the
                # closer reads but the worker's own done fast path does
                # not. So a worker that sealed correctly WITH --next was
                # still refused on `done` (no --next in the standard
                # close-out brief) for "no next declaration"
                # (FO-DROP-1796775164246 gen 5, Dec 8, 2026 — the seal
                # carried terminal+reason, the closer applied it 1s
                # after the refused done tripped the breaker). Storing
                # the validated declaration here makes the documented
                # fallback real: seal with --next, then done with or
                # without --next both land.
                _stash = next_flag if next_flag is not None else t.get("next")
                if isinstance(_stash, dict):
                    t["next"] = _stash
            t["sealed_generation"] = int(t.get("assignment_generation") or 0)
            t["sealed_at"] = now_iso()
            t["seal"] = {"generation": t["sealed_generation"],
                         "sealed_at": t["sealed_at"], "worker": t.get("worker"),
                         "outcome": cmd[5:]}
            led.log_event("seal", task_id,
                          f"worker sealed {cmd[5:]} gen "
                          f"{int(t.get('assignment_generation') or 0)} -> {path}")
            print(f"sealed ok {task_id} -> {path}")
        elif cmd == "done":
            try:
                led.check_generation(t, gen)
                # Fable #3 close-out estimate capture: `done --est=<min>`
                # records the closing worker's rough duration estimate on
                # the task BEFORE mark_done pairs it with the actual.
                if est_flag is not None:
                    led.set_estimate(t, est_flag)
                led.mark_done(t, argv[3], argv[4] if len(argv) > 4 else None, next_decl=next_flag)
            except ValueError as e:
                _record_refusal(led, t, str(e))
                print(f"REFUSED: {e}")
                return 3
            # A completed breaker-fix row auto-releases every hold tied to it.
            if _is_breaker_fix(t):
                for hid in list(t.get("held_task_ids", [])):
                    ht = led.task(hid)
                    if ht is not None:
                        _release_hold(led, ht)
                t["held_task_ids"] = []
            print(f"done ok {task_id}")
        elif cmd == "block":
            # argv[3] = blocker JSON. Refusals follow the refused-write loop.
            try:
                led.check_generation(t, gen)
                blocker = json.loads(argv[3])
                led.set_blocker(t, blocker)
            except ValueError as e:
                _record_refusal(led, t, str(e))
                print(f"REFUSED: {e}")
                return 3
            led.set_state(t, "Waiting", argv[4] if len(argv) > 4 else "blocked")
            t["worker"] = None
            t["lease_expires_at"] = None
            t["substage"] = None
            led.record_attempt_release(t, "clean-finish", "worker blocked the task (voluntary end)", kind="block")
            print(f"blocked ok {task_id}")
        elif cmd == "clear-flag":
            # ledger_lib.py clear-flag <task_id> "<liveness evidence>"
            # LIVENESS-CLEAR (SYSFIX-WATCHER-LIVENESS-CLEAR-20261208):
            # watcher-side clear for a VERIFIED-alive flagged worker
            # (see Ledger.clear_lease_flag). No generation check: the
            # caller is the watcher seat, not the worker.
            reason = argv[3] if len(argv) > 3 else "liveness verified alive by watcher"
            try:
                led.clear_lease_flag(t, reason)
            except ValueError as e:
                print(f"REFUSED: {e}")
                return 3
            print(f"clear-flag ok {task_id} lease -> {t['lease_expires_at']}")
        elif cmd == "release-lease":
            # Liveness-checked release ONLY (Duet correction 1): the caller
            # (dispatch agent / Iris) has verified the worker is actually
            # gone. The watch never calls this on a stale heartbeat alone.
            # Fable #7: release is step 3 of kill -> reset -> release; this
            # command performs the full ordered sequence in one locked
            # write (kill bumps the generation, so a returning zombie's
            # writes are refused).
            new_gen = led.kill_reset_release(t, clock=clock_flag)
            print(f"fenced {task_id} -> Waiting generation={new_gen} (kill->reset->FENCE; slot freed only at FREE)")
        elif cmd == "wait-mike":
            # ledger_lib.py wait-mike <task_id> "<exact question>" "<why no doctrine answers it>" [D-ref]
            try:
                led.check_generation(t, gen)
                led.set_waiting_on_mike(t, argv[3] if len(argv) > 3 else None,
                                        argv[4] if len(argv) > 4 else None,
                                        argv[5] if len(argv) > 5 else None)
            except ValueError as e:
                _record_refusal(led, t, str(e))
                print(f"REFUSED: {e}")
                return 3
            print(f"wait-mike ok {task_id}: {t.get('mike_question')}")
        elif cmd == "propose-blocker":
            # PROPOSE-A-NEW-BLOCKER-TYPE PATH (Duet correction 3): instead of
            # a flat refusal, route the proposal to Iris as a Waiting row.
            pid = f"PROPOSE-BLOCKER-{task_id}"
            if led.task(pid) is None:
                led.data["tasks"].append({
                    "id": pid, "title": f"Blocker-type proposal for {task_id} — Iris to rule",
                    "state": "Waiting", "substage": None, "resource_class": "desk", "secondary_resource_class": None,
                    "priority": "system", "blocked": False, "blocker": None,
                    "waiting_on_mike": False, "hibernated": False, "after": None, "worker": None,
                    "lease_expires_at": None, "last_alarm_at": None,
                    "created_at": now_iso(), "updated_at": now_iso(),
                    "state_changed_at": now_iso(), "evidence": None,
                    "note": (argv[3] if len(argv) > 3 else "no rationale given")[:200],
                    "source": "propose-blocker"})
            led.log_event("proposal", task_id, "new blocker type proposed; routed to Iris")
            print(f"proposal filed {pid}")
        elif cmd == "spawn-failed":
            err = argv[3] if len(argv) > 3 else "unknown spawn error"
            t["dispatch_failures"] = t.get("dispatch_failures", 0) + 1
            led.set_state(t, "Waiting", f"dispatch spawn failed ({t['dispatch_failures']}): {err}")
            t["worker"] = None
            t["lease_expires_at"] = None
            t["substage"] = None
            led.log_event("alarm", task_id, f"DISPATCH SPAWN FAILED ({t['dispatch_failures']}): {err}")
            led.record_attempt_release(t, clock_flag or classify_clock(err, default="spawner-timeout"), err, kind="spawn-failed")
            if t["dispatch_failures"] >= 2 and not t.get("quarantined"):
                # CIRCUIT BREAKER: explicit hold tied to its (cause-deduped)
                # fix task; a failed fix task escalates to Mike (_trip_breaker).
                _trip_breaker(led, t, "spawn", err)
            print(f"spawn-failed recorded {task_id} count={t['dispatch_failures']}")
        elif cmd == "clock-status":
            print(f"{task_id} last_release_clock={t.get('last_release_clock')} losses={t.get('attempt_clock_losses')} sealless_deaths={t.get('sealless_deaths') or 0} held={bool(t.get('breaker_hold'))} held_by={t.get('held_by_fix')} history={len(t.get('release_history') or [])}")
        else:
            print(f"unknown command {cmd}")
            return 2
    return 0


if __name__ == "__main__":
    import sys
    sys.exit(_cli(sys.argv))
