#!/usr/bin/env python3
"""CB3 re-proof with the NEW cb3_sequence primitive (IrisBody jar
2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9).

One round = 3 runs. Per run, inside the MARK window:
  - one durable NoAI tank zombie named "Target" staged at (5,101,0)
  - player staged at (-0.5,101,0.5) with iron_sword, full charge
  - cb3_sequence(name="Target") does BOTH legs tick-timed in-body:
    leg0 sprint-knockback, leg1 charge recovery + re-approach,
    leg2 jump falling crit.
Staging (summon/tp/give) happens BEFORE mark START (admin staging is
allowed pre-window per the probe setup). The sequence itself is the
only in-window action.
"""
import sys, os, time, json
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED)
os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, mark, heal_tp, look, state
rc = D2.rc; raw = D2._rc_raw

def log(*a): print(*a, flush=True)

def stage_run():
    D2.guard()
    D3.clear_lane()
    rc("kill @e[type=minecraft:villager,distance=..30]")
    D3.tank(5, 101, 0, "Target")
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("effect give MikeExcel minecraft:saturation 999999 20 true")
    rc("tp MikeExcel -0.5 101 0.5")
    time.sleep(0.5)
    T("equip", {"item": "iron_sword"})
    look(5.5, 101.8, 0.5)
    time.sleep(1.2)  # let attack charge refill to full before the window
    st = state()
    log("staged pos:", st.get("pos"), "health:", st.get("health"))

def main():
    print(T("take_control", {"controller": "cb3proof"}), flush=True)
    time.sleep(0.5)
    try: T("close_screen", {})
    except Exception: pass
    D2.armor(); G.stage_world(); raw("deop MikeExcel")
    raw("spawnpoint MikeExcel 0 101 0")
    heal_tp(0, 101, 0)
    log("world staged")
    for n in (1, 2, 3):
        try:
            stage_run()
            mark("CB3", "START", n)
            r = T("cb3_sequence", {"name": "zombie", "max_dist": 8.0,
                                   "min_fall": 0.15, "min_charge": 0.9,
                                   "swing_dist": 3.4, "timeout_ms": 30000})
            log(f"CB3 run {n} cb3_sequence:", json.dumps(r))
            time.sleep(0.4)
            mark("CB3", "END", n)
            log(f"DONE CB3 run {n}")
        except Exception as e:
            log(f"ERR CB3 run {n}: {e}")
            try: mark("CB3", "END", n)
            except Exception: pass
            try: T("stop", {})
            except Exception: pass
        time.sleep(0.5)
    log("CB3 ROUND COMPLETE")

if __name__ == "__main__":
    main()
