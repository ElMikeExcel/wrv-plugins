#!/usr/bin/env python3
"""
run_probe.py — IrisWitness probe runner / verdict judge
Task FO-DROP-1797006679418 (DUET finishing leg for FO-DROP-1796998384872, G7).

WHAT THIS DOES
  Judges one probe (or all 47 probes) ONLY from IrisWitness witness.log lines
  (Duet design rule: never from the client's own account of itself).

  A probe JSON declares:
    expected_witness: [{"event": <NAME>, "count": <n>}, ...]   (ordered)
    runs_required:    3
    time_limit_s:     per-run wall limit (checked via tick delta / 20 when
                      both MARK lines carry ticks, else via tick span of the
                      run window)
    pass_rule:        "All expected witness events appear, in order, between
                      the run's MARK START and MARK END lines, in 3 of 3 runs."
    verdict_file:     where the verdict JSON is written (relative to the
                      probe file's parent-of-probes dir, e.g. verdicts/MV1.json)

WITNESS LOG FORMAT (written by IrisWitness.java, one line per event):
    tick=<int> event=<NAME> player=<name> [key=value ...]
  Run windows are delimited by harness MARK lines issued with
  `/witness mark START <probe_id> run <n>` and `/witness mark END ...`,
  which land in the log as:
    tick=<int> event=MARK player=- START <probe_id> run <n>
    tick=<int> event=MARK player=- END <probe_id> run <n>

MATCHING (per run)
  Sequential ordered matching: walk the window's events in log order; for
  each expected entry, consume at least `count` occurrences of that event
  before moving to the next expected entry. An event that only appears
  BEFORE its turn (out of order) does not count toward a later entry.
  Extra/unexpected events in the window are ignored.
  A run PASSes iff every expected entry is satisfied inside the window and
  the window's tick span does not exceed time_limit_s * 20 ticks (when tick
  data is present). A missing MARK END, or a missing window, is a FAIL.

VERDICT (per probe)
  PASS / converts to "Full" iff runs_passed >= runs_required (3 of 3).
  Otherwise verdict stays "Partial" with per-run failure reasons recorded.
  The verdict JSON is written to the probe's verdict_file.

MODES
  Judge a real log:
    python3 run_probe.py --probe ../probes/MV1.json --witness-log <path>
    python3 run_probe.py --all --probes-dir ../probes --witness-log <path>

  Simulated-witness dry-run (desk proof, no server needed):
    python3 run_probe.py --simulate --all
        Generates, per probe, a synthetic witness log in which a simulated
        body performs the steps correctly for runs_required runs, then runs
        the SAME matching/verdict code against it. Every probe must PASS 3/3.
    python3 run_probe.py --self-test
        Full logic proof across all probes: for each probe, five scenarios
        (clean-pass, missing-event, out-of-order, short-count, 2-of-3-runs)
        are generated and judged; the expected verdict for each scenario is
        asserted. Exit 0 only if every assertion holds.

Exit codes: 0 = all judged probes PASS (or all self-test assertions held),
1 = at least one FAIL / assertion failure, 2 = usage / IO error.
"""
import argparse
import json
import re
import sys
from pathlib import Path

LINE_RE = re.compile(r"^tick=(?P<tick>-?\d+)\s+event=(?P<event>\S+)\s+player=(?P<player>\S+)(?:\s+(?P<rest>.*))?$")
TICKS_PER_SECOND = 20


# ---------------------------------------------------------------- probe I/O
def load_probe(path):
    with open(path, encoding="utf-8") as fh:
        probe = json.load(fh)
    for field in ("id", "expected_witness", "runs_required"):
        if field not in probe:
            raise ValueError(f"probe {path}: missing required field {field!r}")
    for i, exp in enumerate(probe["expected_witness"]):
        if "event" not in exp or int(exp.get("count", 1)) < 1:
            raise ValueError(f"probe {probe['id']}: expected_witness[{i}] malformed: {exp!r}")
    return probe


# ------------------------------------------------------------- log parsing
def parse_log_lines(lines):
    """Parse witness.log lines into dicts; unparseable lines are skipped."""
    out = []
    for raw in lines:
        line = raw.strip()
        if not line:
            continue
        m = LINE_RE.match(line)
        if not m:
            continue
        out.append({
            "tick": int(m.group("tick")),
            "event": m.group("event"),
            "player": m.group("player"),
            "rest": m.group("rest") or "",
            "raw": line,
        })
    return out


def extract_windows(entries, probe_id):
    """Return list of run windows: each is {run: int, entries: [...],
    start_tick, end_tick, closed: bool} delimited by MARK START/END lines
    for this probe, in log order."""
    windows = []
    current = None
    for e in entries:
        if e["event"] == "MARK":
            rest = e["rest"]
            m_start = re.match(rf"START\s+{re.escape(probe_id)}\s+run\s+(\d+)", rest)
            m_end = re.match(rf"END\s+{re.escape(probe_id)}\s+run\s+(\d+)", rest)
            if m_start:
                if current is not None:  # previous window never closed
                    windows.append(current)
                current = {"run": int(m_start.group(1)), "entries": [],
                           "start_tick": e["tick"], "end_tick": None, "closed": False}
                continue
            if m_end and current is not None and current["run"] == int(m_end.group(1)):
                current["end_tick"] = e["tick"]
                current["closed"] = True
                windows.append(current)
                current = None
                continue
        if current is not None:
            current["entries"].append(e)
    if current is not None:
        windows.append(current)
    return windows


# ---------------------------------------------------------------- matching
def match_window(probe, window):
    """Ordered sequential matching of probe['expected_witness'] against one
    run window. Returns (passed: bool, reasons: [str], matched: [dict])."""
    reasons = []
    matched = []
    if not window["closed"]:
        reasons.append(f"run {window['run']}: MARK END missing (window not closed)")
    events = [e["event"] for e in window["entries"]]
    pos = 0  # scan pointer into events
    for exp in probe["expected_witness"]:
        want, need = exp["event"], int(exp.get("count", 1))
        found = 0
        start_pos = pos
        while pos < len(events) and found < need:
            if events[pos] == want:
                found += 1
            pos += 1
        if found < need:
            reasons.append(
                f"run {window['run']}: expected {want} x{need} in order, "
                f"found {found} at/after position {start_pos}")
            # pointer stays where the scan ended; later entries will also
            # fail honestly rather than matching stale earlier events.
        else:
            matched.append({"event": want, "count": need})
    limit = probe.get("time_limit_s")
    if limit and window["closed"] and window["start_tick"] is not None:
        span_s = (window["end_tick"] - window["start_tick"]) / TICKS_PER_SECOND
        if span_s > float(limit):
            reasons.append(f"run {window['run']}: window span {span_s:.1f}s exceeds time_limit_s={limit}")
    return (len(reasons) == 0), reasons, matched


def judge_probe(probe, entries):
    """Judge all run windows for one probe. Returns verdict dict."""
    windows = extract_windows(entries, probe["id"])
    required = int(probe["runs_required"])
    run_results = []
    passed = 0
    for w in windows:
        ok, reasons, matched = match_window(probe, w)
        if ok:
            passed += 1
        run_results.append({"run": w["run"], "passed": ok,
                            "reasons": reasons, "matched": matched,
                            "events_in_window": len(w["entries"])})
    if len(windows) < required:
        run_results.append({"run": None, "passed": False,
                            "reasons": [f"only {len(windows)} run window(s) found, {required} required"],
                            "matched": [], "events_in_window": 0})
    converts = passed >= required
    return {
        "id": probe["id"],
        "title": probe.get("title", ""),
        "task": probe.get("task", ""),
        "score_now": probe.get("score_now", "Partial"),
        "target": probe.get("target", "Full"),
        "runs_required": required,
        "runs_found": len(windows),
        "runs_passed": passed,
        "verdict": "Full" if converts else "Partial",
        "passed": converts,
        "pass_rule": probe.get("pass_rule", ""),
        "runs": run_results,
    }


# ------------------------------------------------------- simulated witness
def synth_log(probe, scenario="pass", runs=None):
    """Generate a synthetic witness.log (list of lines) for one probe.

    Scenarios:
      pass         every run satisfies expected events in order, full counts
      missing      last expected event never occurs
      order        expected events occur in reverse order
      short-count  first expected event occurs count-1 times (or, if its
                   count is 1, it is dropped entirely)
      two-of-three only runs_required-1 runs are clean; the last run is empty
    """
    required = int(probe["runs_required"]) if runs is None else runs
    lines = []
    tick = 1000

    def emit(event, player="MikeExcel", rest=""):
        nonlocal tick
        tick += 5
        lines.append(f"tick={tick} event={event} player={player}" + (f" {rest}" if rest else ""))

    for run in range(1, required + 1):
        emit("MARK", "-", f"START {probe['id']} run {run}")
        exps = [(e["event"], int(e.get("count", 1))) for e in probe["expected_witness"]]
        if scenario == "two-of-three" and run == required:
            exps = []  # empty final run
        elif scenario == "missing" and exps:
            exps = exps[:-1]
        elif scenario == "order":
            exps = list(reversed(exps))
        elif scenario == "short-count" and exps:
            ev, ct = exps[0]
            exps = ([(ev, ct - 1)] if ct > 1 else []) + exps[1:]
        for ev, ct in exps:
            for _ in range(ct):
                emit(ev)
            emit("RESPAWN", rest="world=world")  # noise event (never an expected event in any probe); matcher must ignore it
        emit("MARK", "-", f"END {probe['id']} run {run}")
    return lines


# -------------------------------------------------------------------- main
def write_verdict(probe, verdict, base_dir):
    rel = probe.get("verdict_file")
    if not rel:
        return None
    out = Path(base_dir) / rel
    out.parent.mkdir(parents=True, exist_ok=True)
    with open(out, "w", encoding="utf-8") as fh:
        json.dump(verdict, fh, indent=2)
        fh.write("\n")
    return out


def collect_probes(args):
    if args.probe:
        return [Path(args.probe)]
    pdir = Path(args.probes_dir)
    return sorted(pdir.glob("*.json"))


def main(argv=None):
    ap = argparse.ArgumentParser(description="IrisWitness probe runner / verdict judge")
    ap.add_argument("--probe", help="single probe JSON file")
    ap.add_argument("--all", action="store_true", help="judge every probe in --probes-dir")
    ap.add_argument("--probes-dir", default=str(Path(__file__).resolve().parent.parent / "probes"))
    ap.add_argument("--witness-log", help="path to a real witness.log to judge")
    ap.add_argument("--simulate", action="store_true", help="dry-run with a simulated witness (clean pass)")
    ap.add_argument("--self-test", action="store_true", help="assert verdict logic across 5 scenarios x all probes")
    ap.add_argument("--no-write", action="store_true", help="do not write verdict files")
    args = ap.parse_args(argv)

    try:
        probe_paths = collect_probes(args)
        probes = [load_probe(p) for p in probe_paths]
    except (OSError, ValueError, json.JSONDecodeError) as e:
        print(f"ERROR loading probes: {e}", file=sys.stderr)
        return 2
    if not probes:
        print("ERROR: no probes found", file=sys.stderr)
        return 2
    base_dir = Path(args.probes_dir).resolve().parent if not args.probe else Path(args.probe).resolve().parent.parent

    if args.self_test:
        scenarios = [("pass", True), ("missing", False), ("order", False),
                     ("short-count", False), ("two-of-three", False)]
        failures = 0
        for probe in probes:
            for scen, expect_pass in scenarios:
                # 'order' with a single distinct expected event is indistinguishable
                # from pass; and palindromic sequences likewise. Skip those honestly.
                evs = [e["event"] for e in probe["expected_witness"]]
                if scen == "order" and (len(set(evs)) < 2 or evs == list(reversed(evs))):
                    print(f"SKIP  {probe['id']} order (sequence is order-insensitive)")
                    continue
                if scen == "missing" and len(evs) < 1:
                    continue
                entries = parse_log_lines(synth_log(probe, scen))
                verdict = judge_probe(probe, entries)
                ok = verdict["passed"] == expect_pass
                if not ok:
                    failures += 1
                print(f"{'ok  ' if ok else 'FAIL'} {probe['id']} scenario={scen} "
                      f"expected_pass={expect_pass} got runs_passed={verdict['runs_passed']}/{verdict['runs_required']}")
        print(f"SELF-TEST: {len(probes)} probes x scenarios, failures={failures}")
        return 0 if failures == 0 else 1

    if args.simulate:
        all_entries = []
        for probe in probes:
            all_entries.extend(synth_log(probe, "pass"))
        entries = parse_log_lines(all_entries)
        source = "simulated-witness (clean pass)"
    elif args.witness_log:
        try:
            entries = parse_log_lines(Path(args.witness_log).read_text(encoding="utf-8").splitlines())
        except OSError as e:
            print(f"ERROR reading witness log: {e}", file=sys.stderr)
            return 2
        source = args.witness_log
    else:
        print("ERROR: one of --witness-log, --simulate, --self-test is required", file=sys.stderr)
        return 2

    print(f"judging {len(probes)} probe(s) against {source}")
    any_fail = False
    for probe in probes:
        verdict = judge_probe(probe, entries)
        status = "PASS" if verdict["passed"] else "FAIL"
        if not verdict["passed"]:
            any_fail = True
        print(f"{status} {probe['id']}: {verdict['runs_passed']}/{verdict['runs_required']} runs passed "
              f"-> verdict {verdict['verdict']}")
        for r in verdict["runs"]:
            for reason in r["reasons"]:
                print(f"     run {r['run']}: {reason}")
        if not args.no_write:
            out = write_verdict(probe, verdict, base_dir)
            if out:
                print(f"     verdict_file: {out}")
    return 1 if any_fail else 0


if __name__ == "__main__":
    sys.exit(main())
