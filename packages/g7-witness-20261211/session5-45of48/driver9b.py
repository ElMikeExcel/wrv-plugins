#!/usr/bin/env python3
"""MV9 retry round for FO-DROP-1797024473073.
Round-1 run 3 failed MISSING_EVENT INTERACT_BLOCK: a STRAY intercepted the
in-window flint use (INTERACT_ENTITY). Fix: hostile-clear + time set day in
prep before every run, and the action re-aims from a half-block closer.
Portal frame persists from driver9 (lit pre-window in prep)."""
import sys, os, time, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED)
os.chdir(PRED)
import driver as G
import driver2 as D2
import driver9 as D9
from driver import T, mark, heal_tp, look, state
rc = D2.rc; raw = D2._rc_raw

def log(*a): print(*a, flush=True)

def prep_MV9():
    D9.prep_common()
    raw("time set day")
    for mob in ("stray", "skeleton", "zombie", "spider", "creeper"):
        rc(f"kill @e[type=minecraft:{mob},distance=..40]")
    time.sleep(0.4)
    D9.light_portal()
    heal_tp(7, 101, -8)

def main():
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    time.sleep(0.5)
    for n in (1, 2, 3):
        try:
            prep_MV9()
            mark("MV9", "START", n); D9.a_MV9(); mark("MV9", "END", n)
            log(f"DONE MV9 run {n}")
        except Exception as e:
            log(f"ERR MV9 run {n}: {e}")
            try: mark("MV9", "END", n)
            except Exception: pass
            try: T("stop", {}); T("close_screen", {})
            except Exception: pass
        time.sleep(0.3)
    log("MV9 RETRY ROUND COMPLETE")

if __name__ == "__main__":
    main()
