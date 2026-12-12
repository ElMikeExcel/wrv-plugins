#!/usr/bin/env python3
"""Round 16 — CB3 ONLY, jump-crit variant, reach-geometry fix (follow-on of FO-DROP-1797024473074).
Levers applied: (1) tank zombie 1 block east: leg-B tank at x=1 (was x=0) so
eye-to-hitbox at the swing point drops from ~3.07 to ~2.1, solidly inside the
3.0 reach; (2) faster state poll in the crit loop: entity_radius 4 (was 20)
and 0.02s interval (was 0.04). Pillar stays x=4 (STONE-clip fix proven).
Gate unchanged from best rounds 11/12: fd>0.35 AND pos.x<=3.4.
Sprint leg A unchanged (tank at x=7)."""
import sys, os, time
sys.path.insert(0, os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797024473074"))
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED)
os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, mark, heal_tp, look, state
rc = D2.rc; raw = D2._rc_raw
def log(*a): print(*a, flush=True)

def state_fast():
    return T("get_state", {"entity_radius": 4, "chat_lines": 0})

def armor():
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("time set day")

def prep_CB3():
    raw("kill @e[type=minecraft:villager,distance=..30]")

def a_CB3():
    try: T("close_screen", {})
    except Exception: pass
    # leg A: sprint-knockback (unchanged)
    D3.clear_lane(); D3.tank(7, 101, 0, "Target"); heal_tp(-2, 101, 0); T("equip", {"item": "iron_sword"})
    look(7.5, 101.8, 0.5)
    T("move", {"forward": True, "sprint": True}); time.sleep(1.15)
    look(7.5, 101.8, 0.5); T("attack", {"mode": "once"}); time.sleep(0.25); T("stop", {})
    time.sleep(0.9)
    # leg B: falling crit — pillar x=4 (proven), tank zombie EAST at x=1 (reach fix)
    D3.clear_lane(); D3.tank(1, 101, 0, "Target2")
    rc("fill 4 101 0 4 103 0 minecraft:stone")
    rc("tp MikeExcel 4.5 104 0.5"); time.sleep(0.6)
    look(1.5, 101.8, 0.5); T("move", {"forward": True, "jump": True})
    hit = False; t0 = time.time()
    while time.time() - t0 < 3.0:
        st = state_fast(); fd = st.get("fall_distance") or 0; og = st.get("on_ground")
        pos = st.get("pos") or {}
        if fd and float(fd) > 0.5 and not og and (pos.get("x") or 99) <= 3.4:
            look(1.5, 101.8, 0.5); T("attack", {"mode": "once"}); hit = True
            log("CB3 crit swing at pos:", pos, "fd:", fd); break
        time.sleep(0.02)
    T("stop", {}); log("CB3 crit swing mid-fall:", hit)
    rc("fill 4 101 0 4 103 0 minecraft:air"); heal_tp(0, 101, 0)

def main():
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    time.sleep(0.5)
    try: T("close_screen", {})
    except Exception: pass
    armor(); G.stage_world(); raw("deop MikeExcel"); heal_tp(0, 101, 0)
    log("staged; probes: ['CB3']")
    for n in (1, 2, 3):
        try:
            D2.guard()
            prep_CB3()
            mark("CB3", "START", n); a_CB3(); mark("CB3", "END", n)
            log(f"DONE CB3 run {n}")
        except Exception as e:
            log(f"ERR CB3 run {n}: {e}")
            try: mark("CB3", "END", n)
            except Exception: pass
            try: T("stop", {}); T("close_screen", {})
            except Exception: pass
        time.sleep(0.3)
    log("ROUND16 COMPLETE")

if __name__ == "__main__":
    main()
