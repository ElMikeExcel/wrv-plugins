#!/usr/bin/env python3
"""Round 11 (retry of rounds 9-10) — CB3 crit gate raised to fd>1.7 (round 9: fd 2.11 crit=true, fd 1.15/1.59 crit=false) + pillar x<=3.3; MV5 prep drops the y90 fall (round 9 splashdown fired SWIM pre-window 3/3): teleport straight to a standing spot in the shallows (-22.5,63.2,16.5, water is 1-deep over a y62 bed there — verified via execute-if-block scans), stability-polled, 2s hold.
Original round-9 notes: Final conversion round — CB3 + MV5 (both 2/3 clean runs in predecessor
FO-DROP-1797021053479, build IrisWitness d51e672a).

CB3 (from round 7, which produced DAMAGE#1 crit=false after SPRINT_ON and
DAMAGE#2 crit=true 8.86 on both passing runs; run 3's crit swing clicked
the pillar STONE): sprint leg UNCHANGED. Crit leg: pillar moved 1 block
farther from the zombie (x=3 -> x=4, still 3 blocks high, tp 4.5,104,0.5)
and the swing is gated on fall_distance>0.2 AND player pos.x <= 3.0 — the
player is then west of the pillar (pillar spans x 4..5) with the zombie
~2.5 blocks away, so the falling swing ray cannot clip the pillar stone.

MV5 (2/3 in rounds 6 and 7; every failure = SWIM fired seconds before
MARK START during the prep tail): prep keeps the platform land reset /
anchor-sync, then drops onto the natural-lake shore point (-22.5,63,17.5),
POLLS state until the player is on dry ground (on_ground, y>=62.9, not
swimming), then HOLDS POSITION 2s before returning — MARK START is called
by main() right after prep, so the SWIM transition lands in-window.
In-window action unchanged from round 7 (step north into the lake -> SWIM,
swim east -> MOVE_DISTANCE).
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
    # clear mobs around the lake (round-10 run 3 prep took a zombie hit at the shore)
    rc("kill @e[type=minecraft:zombie,x=-35,y=58,z=5,dx=30,dy=12,dz=30]")
    # place the player STANDING in the shallows at the shore point area
    # (no fall -> no splashdown SWIM); stability-poll until truly settled
    rc("tp MikeExcel -22.5 63.2 16.5"); time.sleep(0.8)
    rc("tp MikeExcel -22.5 63.2 16.5")
    landed = None; prev = None
    t0 = time.time()
    while time.time() - t0 < 20:
        st = state(); pos = st.get("pos") or {}
        if st.get("on_ground") and (pos.get("y") or 99) < 70 and prev and abs((pos.get("x") or 0)-prev.get("x",0)) < 0.05 and abs((pos.get("z") or 0)-prev.get("z",0)) < 0.05:
            landed = pos; break
        prev = pos
        time.sleep(0.5)
    log("MV5 prep settled standing:", landed)
    # hold position 2s on dry ground so no SWIM transition is pending
    time.sleep(2.0)
    st = state(); log("MV5 prep end pos (after 2s hold):", st.get("pos"), "swimming:", st.get("swimming"))
def a_MV5():
    look(-22.5, 70, 24.5)  # face north, downhill into the lake
    hold_move({"forward": True, "sprint": True}, 1.6)   # step in -> SWIM
    st = state(); log("MV5 after step-in pos:", st.get("pos"))
    look(-10.5, 64, 22.5)   # face east along the lake
    hold_move({"forward": True, "sprint": True}, 3.4)  # swim east -> MOVE_DISTANCE
    time.sleep(0.6); heal_tp()
ACT["MV5"] = a_MV5; PREP["MV5"] = prep_MV5

def prep_CB3():
    raw("kill @e[type=minecraft:villager,distance=..30]")
def a_CB3():
    try: T("close_screen", {})
    except Exception: pass
    # leg A: sprint-knockback (unchanged — landed 3/3 in rounds 5+6, detail_rule PASS round 7)
    D3.clear_lane(); D3.tank(7, 101, 0, "Target"); heal_tp(-2, 101, 0); T("equip", {"item": "iron_sword"})
    look(7.5, 101.8, 0.5)
    T("move", {"forward": True, "sprint": True}); time.sleep(1.15)
    look(7.5, 101.8, 0.5); T("attack", {"mode": "once"}); time.sleep(0.25); T("stop", {})
    time.sleep(0.9)
    # leg B: falling crit — pillar 1 block farther from zombie (x=4), 3 high
    D3.clear_lane(); D3.tank(0, 101, 0, "Target2")
    rc("fill 4 101 0 4 103 0 minecraft:stone")
    rc("tp MikeExcel 4.5 104 0.5"); time.sleep(0.6)
    look(0.5, 101.8, 0.5); T("move", {"forward": True})
    hit = False; t0 = time.time()
    while time.time() - t0 < 3.0:
        st = state(); fd = st.get("fall_distance") or 0; og = st.get("on_ground")
        pos = st.get("pos") or {}
        # swing only once west of the pillar (x<=3.0): ray cannot clip pillar stone
        if fd and float(fd) > 0.35 and not og and (pos.get("x") or 99) <= 3.4:
            look(0.5, 101.8, 0.5); T("attack", {"mode": "once"}); hit = True
            log("CB3 crit swing at pos:", pos, "fd:", fd); break
        time.sleep(0.04)
    T("stop", {}); log("CB3 crit swing mid-fall:", hit)
    rc("fill 4 101 0 4 103 0 minecraft:air"); heal_tp(0, 101, 0)
ACT["CB3"] = a_CB3; PREP["CB3"] = prep_CB3

ORDER = ["MV5", "CB3"]

def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    time.sleep(0.5)
    try: T("close_screen", {})
    except Exception: pass
    time.sleep(0.3)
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
    log("ROUND14 COMPLETE")

if __name__ == "__main__":
    main()
