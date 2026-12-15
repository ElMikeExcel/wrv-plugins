#!/usr/bin/env python3
"""MV4 re-run with IrisWitness 1.1.0 (JUMP handler). Based on driver5b MV4 legs, hold+sleep+stop."""
import sys, os, time, json
sys.path.insert(0, os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797021053479"))
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED)
os.chdir(PRED)
import driver as G
import driver2 as D2
from driver import T, mark, heal_tp, look, state
rc = D2.rc; raw = D2._rc_raw
def log(*a): print(*a, flush=True)
def hold_move(flags, seconds):
    T("move", flags); time.sleep(seconds); T("stop", {})
def armor():
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("time set day")
def a_MV4():
    heal_tp(3, 101, 5); look(6.5, 103, 5.5)
    hold_move({"forward": True, "jump": True}, 1.2)
    log("MV4 after jump pos:", state().get("pos"))
    heal_tp(4, 101, 5); look(5.5, 104, 5.5)
    hold_move({"forward": True}, 3.0)
    log("MV4 after climb pos:", state().get("pos"))
def main():
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    time.sleep(0.5)
    try:
        r = T("respawn", {}); log("respawn:", json.dumps(r)[:150])
    except Exception as e: log("respawn err:", e)
    time.sleep(1.0)
    armor(); G.stage_world(); raw("deop MikeExcel"); heal_tp(0, 101, 0)
    log("staged MV4")
    for n in (1,2,3):
        try:
            D2.guard()
            mark("MV4", "START", n); a_MV4(); mark("MV4", "END", n)
            log(f"DONE MV4 run {n}")
        except Exception as e:
            log(f"ERR MV4 run {n}: {e}")
            try: mark("MV4", "END", n)
            except Exception: pass
            try: T("stop", {}); T("close_screen", {})
            except Exception: pass
        time.sleep(0.3)
    log("MV4 ROUND COMPLETE")
if __name__ == "__main__":
    main()
