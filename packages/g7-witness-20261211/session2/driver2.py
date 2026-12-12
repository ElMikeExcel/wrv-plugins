#!/usr/bin/env python3
"""Session driver for FO-DROP-1797017219361-FO-DROP-1797013505247-1.
Reuses canonical G7 driver (work-FO-DROP-1797013365723/driver.py) ACT set;
overrides combat-gated probes with raw body attacks (mirror TestMode v5
cannot arm Combat Mode; raw `attack` click is ungated) and adds
CB3 / NPC3 / MV9. LF1/LF4 (rejoin probes) are handled by rejoin.py.
All actions run INSIDE witness mark START/END windows, 3 runs each.
"""
import sys, os, time, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import driver as G
from driver import T, mark, snap, heal_tp, kill_mobs, summon, look, state

# WORLD FIX (found live this session): console RCON world-edits (fill/setblock/
# summon/kill/item) land in the server's default level, which on this mirror is
# NOT the player's minecraft:overworld — the G7 platform was built in the wrong
# world and the body fell to the real ground (y=65). Prefix all world edits
# with the player's dimension. mark/snap/heal_tp target the player/console
# witness and stay unprefixed.
_rc_raw = G.rc
def rc(c):
    return _rc_raw("execute in minecraft:overworld run " + c)
G.rc = rc

def log(*a): print(*a, flush=True)

def tank_zombie(x, y, z, name=None):
    nm = f',CustomName:\'{{"text":"{name}"}}\',CustomNameVisible:1b' if name else ""
    rc(f'summon minecraft:zombie {x} {y} {z} {{PersistenceRequired:1b,NoAI:0b,Health:200f,Attributes:[{{id:"minecraft:max_health",base:200}}],ArmorItems:[{{}},{{}},{{}},{{id:"minecraft:iron_helmet",Count:1b}}]{nm}}}')

def raw_hit(times=1, gap=0.8):
    for i in range(times):
        T("attack", {"mode": "once"}); time.sleep(gap)

# ---------- overrides ----------
def a_CB1():
    kill_mobs(); tank_zombie(3,101,2,"Target"); tank_zombie(3,101,-2); tank_zombie(4,101,0)
    heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    look(3.5,101.8,2.5); time.sleep(0.3); raw_hit(2, 0.8)
G.ACT["CB1"]=a_CB1

def a_CB2():
    kill_mobs(); tank_zombie(2,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    look(2.5,101.8,0.5); time.sleep(0.3); raw_hit(5, 0.85)
G.ACT["CB2"]=a_CB2

def a_TM3():
    kill_mobs(); tank_zombie(3,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    look(3.5,101.8,0.5); time.sleep(0.3); raw_hit(2, 0.85)
    time.sleep(5.0)  # no model calls for 5s per body_steps
G.ACT["TM3"]=a_TM3

def a_CB3():
    # leg A: sprint-knockback — hold sprint keys, swing while sprinting
    kill_mobs(); tank_zombie(4,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    T("move", {"forward": True, "sprint": True}); time.sleep(0.55)
    look(4.5,101.8,0.5); T("attack", {"mode":"once"}); time.sleep(0.2); T("stop", {})
    time.sleep(0.9)
    # leg B: falling crit — stand on 3-block pillar next to fresh zombie, step off, swing mid-fall
    kill_mobs(); tank_zombie(2,101,0,"Target2")
    rc("fill 0 101 3 0 103 3 minecraft:stone")
    rc("tp MikeExcel 0.5 104 3.5"); time.sleep(0.6)
    look(2.5,101.5,0.5)
    T("move", {"forward": True}); 
    hit=False
    t0=time.time()
    while time.time()-t0 < 2.5:
        st = state()
        fd = st.get("fall_distance") or 0; og = st.get("on_ground")
        if fd and float(fd) > 0.2 and not og:
            look(2.5,101.5,0.5); T("attack", {"mode":"once"}); hit=True; break
        time.sleep(0.05)
    T("stop", {})
    log("CB3 crit swing attempted mid-fall:", hit)
    rc("fill 0 101 3 0 103 3 minecraft:air"); heal_tp(0,101,0)
G.ACT["CB3"]=a_CB3

def a_NPC3():
    # staged dialog: try vanilla server dialog, press its button, snap at press moment
    _rc_raw("dialog show MikeExcel minecraft:server_links")
    time.sleep(1.0)
    r = T("press_button", {"match": ""})
    log("NPC3 press_button:", json.dumps(r)[:300])
    snap("DIALOG_BUTTON")
    try: T("close_screen", {})
    except Exception: pass
G.ACT["NPC3"]=a_NPC3

def a_MV9():
    # EliteMobs teleporter not staged on the mirror platform; body route used:
    # nether portal — use flint&steel on obsidian frame (INTERACT_BLOCK), step in (WORLD_CHANGE).
    rc("give MikeExcel minecraft:flint_and_steel")
    rc("fill 8 101 -10 8 105 -8 minecraft:air")
    rc("setblock 8 101 -9 minecraft:obsidian"); rc("setblock 8 102 -10 minecraft:obsidian")
    rc("setblock 8 102 -8 minecraft:obsidian"); rc("setblock 8 103 -10 minecraft:obsidian")
    rc("setblock 8 103 -8 minecraft:obsidian"); rc("setblock 8 104 -9 minecraft:obsidian")
    rc("setblock 8 101 -10 minecraft:obsidian"); rc("setblock 8 101 -8 minecraft:obsidian")
    rc("setblock 8 104 -10 minecraft:obsidian"); rc("setblock 8 104 -8 minecraft:obsidian")
    heal_tp(7,101,-9); T("equip", {"item":"flint_and_steel"})
    look(8.5,101.5,-8.5); T("use", {"mode":"once"}); time.sleep(0.8)
    T("move_to", {"x":8.5,"z":-8.5,"timeout_ms":8000}); time.sleep(5.0)
    heal_tp(0,101,0)
G.ACT["MV9"]=a_MV9

def a_MV4():
    # jump at ledge, then climb the staged ladder (x=5,z=5 facing east, wall x=6)
    heal_tp(3,101,5); look(6.5,103,5.5)
    T("move", {"forward":True,"jump":True,"duration_ms":1200}); T("stop", {})
    heal_tp(4,101,5); look(5.5,104,5.5)
    T("move", {"forward":True,"duration_ms":3000}); T("stop", {})
G.ACT["MV4"]=a_MV4

def a_US3():
    rc("setblock -3 101 -3 minecraft:dirt"); heal_tp(-3,101,-1)
    T("equip", {"item":"iron_hoe"})
    for i in range(3):
        rc("setblock -3 101 -3 minecraft:dirt"); look(-2.5,101.5,-2.5); T("use", {"mode":"once"}); time.sleep(0.5)
G.ACT["US3"]=a_US3

def a_VIS7():
    _rc_raw("effect clear MikeExcel minecraft:resistance")
    rc("tp MikeExcel 0 115 0"); time.sleep(2.2)  # fall -> DAMAGE_TAKEN
    try: T("get_frame", {"age_ms":0})
    except Exception as e: log("VIS7 get_frame (non-fatal):", e)
    snap("FRAME_REQUEST")
    heal_tp(); armor()
G.ACT["VIS7"]=a_VIS7

def a_LF2():
    _rc_raw("effect clear MikeExcel minecraft:resistance")
    rc("tp MikeExcel 0 115 0"); time.sleep(2.5)
    rc("tp MikeExcel 0 160 0"); time.sleep(4.0)
    try: T("respawn", {})
    except Exception: pass
    time.sleep(1.0); heal_tp(); armor()
G.ACT["LF2"]=a_LF2

ORDER = ["BK1","CB1","CB2","CB4","CB5","ENT2","GUI1","GUI2","GUI3","GUI4","GUI5","GUI8",
         "INV2","INV3","INV6","LF2","LK3","MV1","MV2","MV4","MV5","MV8","MV9",
         "NPC1","NPC3","TM2","TM3","US1","US2","US3","VIS7","CB3"]

def armor():
    # ExcelDowned blocks ALL actions once the player is downed/dead — the root
    # cause of the empty MARK windows in every prior session. Resistance V =
    # 100% damage reduction; re-applied after any respawn (death clears effects).
    _rc_raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    _rc_raw("effect give MikeExcel minecraft:saturation 999999 20 true")
    _rc_raw("time set day")

def guard():
    st = state()
    scr = st.get("screen") or {}
    if st.get("health") == 0 or "Death" in str(scr.get("class", "")):
        log("guard: player dead/downed -> respawn + re-armor")
        try: T("respawn", {})
        except Exception as e: log("guard respawn err:", e)
        time.sleep(1.5); armor(); heal_tp(0,101,0)

def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller":"g7-session"}), flush=True)
    # SESSION RESET: player data persisted DEAD from the prior session's LF2
    # lethal-fall leg (DeathScreen, health=0) — respawn before anything.
    try:
        r = T("respawn", {}); log("respawn:", json.dumps(r)[:200])
    except Exception as e:
        log("respawn err:", e)
    time.sleep(2.0)
    armor()
    G.stage_world(); _rc_raw("deop MikeExcel")
    _rc_raw("spawnpoint MikeExcel 0 101 0"); heal_tp(0,101,0)
    st = state(); log("post-reset state: health=", st.get("health"), "pos=", st.get("pos"), "screen=", st.get("screen"))
    log("staged + deopped; probes:", only)
    for pid in only:
        for n in (1,2,3):
            try:
                guard()
                mark(pid, "START", n); G.ACT[pid](); mark(pid, "END", n)
                log(f"DONE {pid} run {n}")
            except Exception as e:
                log(f"ERR {pid} run {n}: {e}")
                try: mark(pid, "END", n)
                except Exception: pass
                try: T("stop", {}); T("close_screen", {})
                except Exception: pass
            time.sleep(0.3)
    log("ALL RUNS COMPLETE")

if __name__ == "__main__":
    main()
