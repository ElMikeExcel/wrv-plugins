#!/usr/bin/env python3
"""Round 7 — MV5 (2/3 in round 6; run 2 lost SWIM because prep ended with
the player already in the water) and CB3 (round 6 crit swing missed:
pillar geometry put the zombie ~3.3 blocks from the swing point).
MV5: guaranteed land reset on the platform before every run (swimming
state=false, anchor synced), then drop onto the lakeshore point that
worked in round-6 runs 1/3; in-window step north into the lake (SWIM),
swim east (MOVE_DISTANCE). The staged y101 pool fills do not land at
x<-12 (outside the stage_world platform footprint) — the natural lake
west of the platform is the working swim route, as proven in round 6.
CB3: sprint leg unchanged (DAMAGE #1 landed 3/3 in rounds 5 and 6);
crit leg geometry fixed — zombie directly west of a 3-block pillar,
player steps off toward it and swings at fall_distance>0.2 with the
zombie ~1.8 blocks from the swing point.
"""
import sys, os, time, json, socket, struct
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED)
os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, mark, heal_tp, kill_mobs, look, state
rc = D2.rc; raw = D2._rc_raw
ACT = {}; PREP = {}
def log(*a): print(*a, flush=True)

def hold_move(flags, seconds):
    T("move", flags); time.sleep(seconds); T("stop", {})

def armor():
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("time set day")

def prep_MV5():
    # land reset on the platform: swimming=false + anchor sync
    heal_tp(0, 101, 0); look(10.5, 101.5, 0.5)
    hold_move({"forward": True}, 0.8)
    look(0.5, 101.5, 0.5)
    hold_move({"forward": True}, 0.8)
    # drop onto the lakeshore start (round-6 runs 1/3 start area)
    rc("tp MikeExcel -22.5 90 17.5"); time.sleep(1.8)
    st = state(); log("MV5 prep end pos:", st.get("pos"))
def a_MV5():
    look(-22.5, 70, 24.5)  # face north, downhill into the lake
    hold_move({"forward": True}, 1.6)   # step in -> SWIM
    st = state(); log("MV5 after step-in pos:", st.get("pos"))
    look(-10.5, 64, 22.5)   # face east along the lake
    hold_move({"forward": True, "sprint": True}, 3.4)  # swim east -> MOVE_DISTANCE
    time.sleep(0.6); heal_tp()
ACT["MV5"] = a_MV5; PREP["MV5"] = prep_MV5

def prep_CB3():
    raw("kill @e[type=minecraft:villager,distance=..30]")
def a_CB3():
    # leg A: sprint-knockback (unchanged — landed 3/3 in rounds 5+6)
    D3.clear_lane(); D3.tank(7, 101, 0, "Target"); heal_tp(-2, 101, 0); T("equip", {"item": "iron_sword"})
    look(7.5, 101.8, 0.5)
    T("move", {"forward": True, "sprint": True}); time.sleep(1.15)
    look(7.5, 101.8, 0.5); T("attack", {"mode": "once"}); time.sleep(0.25); T("stop", {})
    time.sleep(0.9)
    # leg B: falling crit — zombie directly west of the pillar
    D3.clear_lane(); D3.tank(0, 101, 0, "Target2")
    rc("fill 3 101 0 3 102 0 minecraft:stone")
    rc("tp MikeExcel 3.5 103 0.5"); time.sleep(0.6)
    look(0.5, 101.8, 0.5); T("move", {"forward": True})
    hit = False; t0 = time.time()
    while time.time() - t0 < 2.5:
        st = state(); fd = st.get("fall_distance") or 0; og = st.get("on_ground")
        if fd and float(fd) > 0.2 and not og:
            look(0.5, 101.8, 0.5); T("attack", {"mode": "once"}); hit = True; break
        time.sleep(0.04)
    T("stop", {}); log("CB3 crit swing mid-fall:", hit)
    rc("fill 3 101 0 3 102 0 minecraft:air"); heal_tp(0, 101, 0)
ACT["CB3"] = a_CB3; PREP["CB3"] = prep_CB3

ORDER = ["MV5", "CB3"]

def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    time.sleep(0.5)
    armor(); G.stage_world(); raw("deop MikeExcel"); heal_tp(0, 101, 0)
    log("staged; probes:", only)
    for pid in only:
        for n in (1, 2, 3):
            try:
                D2.guard()
                PREP[pid]()
                mark(pid, "START", n); ACT[pid](); mark(pid, "END", n)
                log(f"DONE {pid} run {n}")
            except Exception as e:
                log(f"ERR {pid} run {n}: {e}")
                try: mark(pid, "END", n)
                except Exception: pass
                try: T("stop", {}); T("close_screen", {})
                except Exception: pass
            time.sleep(0.3)
    log("ROUND8 COMPLETE")

if __name__ == "__main__":
    main()
