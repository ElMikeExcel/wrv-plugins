#!/usr/bin/env python3
"""MV4 round 2 — fixes vs round 1 (this work dir, run-mv4.log):
- Server Menu screen open at join blocked ALL movement (state pos never changed; witness segment had no JUMP/CLIMB). Fix: close_screen after take_control and before every run.
- stage_world ladder is facing=east against support at x=6 (sheet on west face of block 5; player collides at x=4.7, can never enter the ladder block, CLIMB impossible — verified interactively). Fix (staging, pre-window): re-place ladder facing=west on the same support; verified interactively: player enters block, climbs ~1.4 blocks/0.5s.
"""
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
def restage_ladder():
    for y in range(101, 108):
        rc(f"setblock 6 {y} 5 minecraft:stone")
        rc(f"setblock 5 {y} 5 minecraft:ladder[facing=west]")
def a_MV4():
    T("close_screen", {})
    heal_tp(3, 101, 5); look(6.5, 103, 5.5)
    hold_move({"forward": True, "jump": True}, 1.2)
    log("MV4 after jump pos:", state().get("pos"))
    heal_tp(4, 101, 5); look(5.5, 104, 5.5)
    hold_move({"forward": True}, 2.2)
    log("MV4 after climb pos:", state().get("pos"))
def main():
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    T("close_screen", {})
    time.sleep(0.5)
    armor(); G.stage_world(); restage_ladder(); raw("deop MikeExcel"); heal_tp(0, 101, 0)
    log("staged MV4 round2")
    for n in (1,2,3):
        try:
            D2.guard()
            T("close_screen", {})
            mark("MV4", "START", n); a_MV4(); mark("MV4", "END", n)
            log(f"DONE MV4 run {n}")
        except Exception as e:
            log(f"ERR MV4 run {n}: {e}")
            try: mark("MV4", "END", n)
            except Exception: pass
            try: T("stop", {}); T("close_screen", {})
            except Exception: pass
        time.sleep(0.3)
    log("MV4 ROUND2 COMPLETE")
if __name__ == "__main__":
    main()
