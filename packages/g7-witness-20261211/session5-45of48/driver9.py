#!/usr/bin/env python3
"""Config-window round for FO-DROP-1797024473073: LF2 + MV9 x3 each.
Mirror config state for this window (applied before mirror restart):
ExcelDowned-1.0.7.jar.disabled + ExcelDeathProtection-0.2.2.jar.disabled,
allow-nether=true (already true on the mirror as found), TestMode for
MikeExcel toggled OFF for the window (found ON, floor 2.0 HP — death is
impossible while ON; restored ON in cleanup).
LF2: staged fall (DAMAGE_TAKEN) then lethal fall (DEATH), real death with
Downed/DeathProtection disabled and TestMode floor off.
MV9: proper 4x5 obsidian portal (interior 2x3), bottom row sunk to y100 so
the body walks in at platform level. Lit pre-window; in-window the body
uses flint&steel on the frame (INTERACT_BLOCK) then walks in (WORLD_CHANGE).
"""
import sys, os, time, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED)
os.chdir(PRED)
import driver as G
import driver2 as D2
from driver import T, mark, heal_tp, look, state
rc = D2.rc; raw = D2._rc_raw

def log(*a): print(*a, flush=True)

def guard():
    D2.guard()

def prep_common():
    guard()
    raw("gamemode survival MikeExcel")
    raw("effect give MikeExcel minecraft:regeneration 3 255 true")
    raw("effect give MikeExcel minecraft:saturation 2 20 true")
    heal_tp(0, 101, 0)
    time.sleep(0.5)

# ---------------- LF2 ----------------
def a_LF2():
    raw("effect clear MikeExcel")
    rc("tp MikeExcel 0 115 0"); time.sleep(2.5)   # fall ~14 onto platform -> DAMAGE_TAKEN
    st = state(); log("LF2 after fall1 health:", st.get("health"))
    rc("tp MikeExcel 0 160 0"); time.sleep(4.0)   # fall ~59 -> lethal -> DEATH
    st = state(); log("LF2 after fall2 health:", st.get("health"), "screen:", (st.get("screen") or {}))
    try:
        r = T("respawn", {}); log("LF2 respawn:", json.dumps(r)[:160])
    except Exception as e:
        log("LF2 respawn err:", e)
    time.sleep(1.2)
    heal_tp(0, 101, 0)

# ---------------- MV9 ----------------
def build_portal():
    # frame plane x=8, width along z: -10..-7, height y100..104, interior z -9..-8, y101..103
    rc("fill 8 100 -10 8 104 -7 minecraft:air")
    for z in (-10, -9, -8, -7):
        rc(f"setblock 8 100 {z} minecraft:obsidian")
        rc(f"setblock 8 104 {z} minecraft:obsidian")
    for y in (101, 102, 103):
        rc(f"setblock 8 {y} -10 minecraft:obsidian")
        rc(f"setblock 8 {y} -7 minecraft:obsidian")
    log("portal frame built")

def light_portal():
    rc("give MikeExcel minecraft:flint_and_steel")
    heal_tp(7, 101, -8)
    T("equip", {"item": "flint_and_steel"})
    look(8.5, 100.5, -8.5)
    T("use", {"mode": "once"})
    time.sleep(1.0)
    log("portal light attempted")

def prep_MV9():
    prep_common()
    # if a previous run left the portal unlit (e.g. frame rebuilt), relight pre-window
    light_portal()
    heal_tp(7, 101, -8)

def a_MV9():
    T("equip", {"item": "flint_and_steel"})
    look(8.5, 100.5, -8.5)
    T("use", {"mode": "once"})            # INTERACT_BLOCK on the frame
    time.sleep(0.6)
    T("move_to", {"x": 8.5, "z": -8.5, "timeout_ms": 8000})  # walk into the portal
    # poll for dimension change (POLL-DON'T-BLOCK: ~30s max in short checks)
    for i in range(10):
        time.sleep(2.0)
        st = state()
        dim = str(st.get("dimension") or st.get("world") or "")
        log("MV9 poll", i, "pos:", st.get("pos"), "dim-field:", dim[:60])
        if "nether" in dim.lower():
            break
    time.sleep(1.0)
    raw("tp MikeExcel 0 101 0")           # back to the overworld platform
    time.sleep(1.2)
    heal_tp(0, 101, 0)

ACT = {"LF2": a_LF2, "MV9": a_MV9}
PREP = {"LF2": prep_common, "MV9": prep_MV9}
ORDER = ["LF2", "MV9"]

def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    time.sleep(0.5)
    # SESSION RESET: respawn if dead from a prior session, stage, deop
    try:
        r = T("respawn", {}); log("respawn:", json.dumps(r)[:160])
    except Exception as e:
        log("respawn err:", e)
    time.sleep(1.5)
    out = raw("testmode MikeExcel off"); log("testmode off:", out)
    out = raw("testmode MikeExcel"); log("testmode status:", out)
    G.stage_world(); raw("deop MikeExcel"); raw("spawnpoint MikeExcel 0 101 0")
    heal_tp(0, 101, 0)
    if "MV9" in only:
        build_portal(); light_portal(); heal_tp(0, 101, 0)
    st = state(); log("staged; health:", st.get("health"), "pos:", st.get("pos"), "probes:", only)
    for pid in only:
        for n in (1, 2, 3):
            try:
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
    log("CONFIG-WINDOW ROUND COMPLETE")

if __name__ == "__main__":
    main()
