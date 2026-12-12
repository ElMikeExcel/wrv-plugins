#!/usr/bin/env python3
"""Round 3 fixes for the still-Partial probes, per-window diagnosis from
witness-fresh.log + IrisWitness source:
- staged zombies get NoAI:1b (wandering targets caused swing/use misses)
- BK1 stone cleared from combat lanes (it ate CB2's swings)
- GUI5/GUI8: verify screen actually closed (CLOSE_INVENTORY was racing END)
- CB5/LK3: kill mobs, restock arrows, longer draw + settle after release
- LF2: ExcelDowned intercepts death -> /giveup inside window produces DEATH
- US2: saturation armor must be cleared before hunger/eat can work
- US3: BLOCK_CHANGE is BlockPlaceEvent only -> hoe (INTERACT_BLOCK) + place dirt
- US1: button restaged attached to a real backing block
- MV5: diagonal laps in the basin (>=2-block MOVE_DISTANCE while swimming)
- MV8: walk keys through the door (move_to stalled at the door)
- MV9: portal-interior target + longer stand time
- INV3: pre-select a different slot so equip always changes held item
- INV6: modern item NBT (count) + verify entity exists
- MV4: CLIMB leg only — JUMP has NO handler in IrisWitness 1.0.0 (source-verified
  gap); MV4 stays Partial honestly.
"""
import sys, os, time, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import driver as G
import driver2 as D2
from driver import T, mark, snap, heal_tp, kill_mobs, look, state
rc = D2.rc; raw = D2._rc_raw
ACT = G.ACT

def log(*a): print(*a, flush=True)

def tank(x, y, z, name=None, ai=False):
    nm = f',CustomName:\'{{"text":"{name}"}}\',CustomNameVisible:1b' if name else ""
    noai = "0b" if ai else "1b"
    rc(f'summon minecraft:zombie {x} {y} {z} {{PersistenceRequired:1b,NoAI:{noai},Health:200f,Attributes:[{{id:"minecraft:max_health",base:200}}],ArmorItems:[{{}},{{}},{{}},{{id:"minecraft:iron_helmet",Count:1b}}]{nm}}}')

def clear_lane():
    rc("setblock 1 101 0 minecraft:air"); kill_mobs()

def a_CB2():
    clear_lane(); tank(3,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    look(3.5,101.8,0.5); time.sleep(0.3)
    for i in range(5):
        T("attack", {"mode":"once"}); time.sleep(0.85)
ACT["CB2"]=a_CB2

def a_CB3():
    clear_lane(); tank(5,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    T("move", {"forward": True, "sprint": True}); time.sleep(0.6)
    look(5.5,101.8,0.5); T("attack", {"mode":"once"}); time.sleep(0.2); T("stop", {})
    time.sleep(0.9)
    clear_lane(); tank(2,101,0,"Target2")
    rc("fill 0 101 3 0 103 3 minecraft:stone")
    rc("tp MikeExcel 0.5 104 3.5"); time.sleep(0.6)
    look(2.5,101.5,0.5); T("move", {"forward": True})
    hit=False; t0=time.time()
    while time.time()-t0 < 2.5:
        st = state(); fd = st.get("fall_distance") or 0; og = st.get("on_ground")
        if fd and float(fd) > 0.2 and not og:
            look(2.5,101.5,0.5); T("attack", {"mode":"once"}); hit=True; break
        time.sleep(0.05)
    T("stop", {}); log("CB3 crit swing mid-fall:", hit)
    rc("fill 0 101 3 0 103 3 minecraft:air"); heal_tp(0,101,0)
ACT["CB3"]=a_CB3

def a_bow3():
    kill_mobs(); heal_tp(0,101,0)
    rc("give MikeExcel minecraft:arrow 64")
    T("equip", {"item":"bow"}); look(0.5,102,20.5)
    T("use", {"mode":"hold"}); time.sleep(1.6); T("use", {"mode":"release"}); time.sleep(0.6)
ACT["CB5"]=a_bow3; ACT["LK3"]=a_bow3

def a_ENT2():
    clear_lane(); tank(3,101,0); heal_tp(1,101,0)
    T("equip", {"item":"name_tag"}); look(3.5,101.8,0.5); time.sleep(0.3)
    T("use", {"mode":"once"}); time.sleep(0.4); T("use", {"mode":"once"})
ACT["ENT2"]=a_ENT2

def close_verified():
    for i in range(3):
        T("close_screen", {}); time.sleep(0.7)
        st = state()
        if not st.get("screen"): return
    log("close_verified: screen still open:", state().get("screen"))

def a_GUI5():
    rc("item replace block 2 101 -3 container.0 with minecraft:apple 3")
    D2.open_chest() if hasattr(D2, "open_chest") else None
    heal_tp(2,101,-1); look(2.5,101.5,-2.5); T("use", {"mode":"once"}); time.sleep(0.7)
    T("click_slot", {"slot":0}); close_verified()
ACT["GUI5"]=a_GUI5

def a_GUI8():
    heal_tp(2,101,-1); look(2.5,101.5,-2.5); T("use", {"mode":"once"}); time.sleep(0.7)
    close_verified()
ACT["GUI8"]=a_GUI8

def a_INV3():
    T("select_hotbar", {"slot": 3}); time.sleep(0.3)
    T("equip", {"item":"iron_sword"}); time.sleep(0.3)
ACT["INV3"]=a_INV3

def a_INV6():
    kill_mobs()
    rc('summon minecraft:item 2 101 0 {Item:{id:"minecraft:apple",count:1}}')
    heal_tp(0,101,0); time.sleep(0.3)
    T("move_to", {"x":2.5,"z":0.5,"timeout_ms":8000}); time.sleep(0.5)
    T("move_to", {"x":0.5,"z":0.5,"timeout_ms":8000})
ACT["INV6"]=a_INV6

def a_LF2():
    raw("effect clear MikeExcel minecraft:resistance")
    rc("tp MikeExcel 0 115 0"); time.sleep(2.5)   # DAMAGE_TAKEN (fall)
    rc("tp MikeExcel 0 170 0"); time.sleep(4.5)   # lethal fall -> Downed
    G.chat("/giveup"); time.sleep(1.5)           # Downed giveup -> DEATH
    try: T("respawn", {})
    except Exception as e: log("LF2 respawn:", e)
    time.sleep(1.0); heal_tp(); D2.armor()
ACT["LF2"]=a_LF2

def a_MV2():
    heal_tp(-5,101,2); look(10.5,101.5,2.5)
    r1 = T("move", {"forward":True,"sprint":True,"duration_ms":2000}); log("MV2 move1:", json.dumps(r1)[:200])
    r2 = T("move", {"forward":True,"sprint":True,"jump":True,"duration_ms":600}); log("MV2 move2:", json.dumps(r2)[:200])
    T("stop", {})
ACT["MV2"]=a_MV2

def a_MV5():
    heal_tp(-7,103,7); time.sleep(1.2)  # drop into basin -> SWIM
    look(-8.5,100.5,8.5); T("move", {"forward":True,"duration_ms":2200})
    look(-6.5,100.5,6.5); T("move", {"forward":True,"duration_ms":2200})
    T("stop", {}); heal_tp()
ACT["MV5"]=a_MV5

def a_MV8():
    heal_tp(0,101,-4); look(0.5,101.5,-7.5); T("use", {"mode":"once"}); time.sleep(0.5)
    look(0.5,101.5,-11.5); T("move", {"forward":True,"duration_ms":3500}); T("stop", {})
ACT["MV8"]=a_MV8

def a_MV9():
    rc("give MikeExcel minecraft:flint_and_steel")
    heal_tp(7,101,-9); T("equip", {"item":"flint_and_steel"})
    look(8.5,101.5,-8.5); T("use", {"mode":"once"}); time.sleep(0.8)
    T("move_to", {"x":8.5,"z":-9.0,"timeout_ms":8000}); time.sleep(6.0)
    heal_tp(0,101,0)
ACT["MV9"]=a_MV9

def a_NPC1():
    clear_lane(); tank(3,101,0); heal_tp(1,101,0)
    look(3.5,101.8,0.5); time.sleep(0.3); T("use", {"mode":"once"}); time.sleep(0.4)
    T("sneak_tap", {"taps":1,"tap_ms":120}); time.sleep(0.3)
    T("use", {"mode":"once"})
ACT["NPC1"]=a_NPC1

def a_US1():
    rc("setblock 3 102 -6 minecraft:stone")
    rc("setblock 3 102 -5 minecraft:stone_button[face=wall,facing=south]")
    heal_tp(3,101,-3); look(3.5,102.5,-4.5); time.sleep(0.3)
    T("use", {"mode":"once"}); time.sleep(0.4)
    heal_tp(0,101,-6); look(0.5,101.5,-7.5); T("use", {"mode":"once"})  # door as second interact
ACT["US1"]=a_US1

def a_US2():
    raw("effect clear MikeExcel minecraft:saturation")
    rc("effect give MikeExcel minecraft:hunger 3 255"); time.sleep(3.5)
    rc("effect clear MikeExcel minecraft:hunger")
    T("equip", {"item":"bread"}); T("use", {"mode":"hold"}); time.sleep(2.8); T("use", {"mode":"release"})
    D2.armor()
ACT["US2"]=a_US2

def a_US3():
    rc("setblock -3 101 -3 minecraft:dirt"); rc("give MikeExcel minecraft:dirt 3")
    heal_tp(-3,101,-1); T("equip", {"item":"iron_hoe"}); look(-2.5,101.5,-2.5)
    T("use", {"mode":"once"}); time.sleep(0.5)
    T("equip", {"item":"dirt"}); look(-2.5,100.5,-1.5); T("use", {"mode":"once"}); time.sleep(0.4)
ACT["US3"]=a_US3

def a_MV4():
    heal_tp(4,101,5); look(5.5,104,5.5)
    T("move", {"forward":True,"duration_ms":3000}); T("stop", {})
ACT["MV4"]=a_MV4

ORDER = ["CB2","CB3","CB5","LK3","ENT2","NPC1","GUI5","GUI8","INV3","INV6","LF2","MV2","MV5","MV8","MV9","US1","US2","US3","MV4"]

def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller":"g7-session"}), flush=True)
    try:
        r = T("respawn", {}); log("respawn:", json.dumps(r)[:150])
    except Exception as e: log("respawn err:", e)
    time.sleep(1.5)
    D2.armor(); G.stage_world(); raw("deop MikeExcel"); raw("spawnpoint MikeExcel 0 101 0"); heal_tp(0,101,0)
    log("staged; probes:", only)
    for pid in only:
        for n in (1,2,3):
            try:
                D2.guard()
                mark(pid, "START", n); ACT[pid](); mark(pid, "END", n)
                log(f"DONE {pid} run {n}")
            except Exception as e:
                log(f"ERR {pid} run {n}: {e}")
                try: mark(pid, "END", n)
                except Exception: pass
                try: T("stop", {}); T("close_screen", {})
                except Exception: pass
            time.sleep(0.3)
    log("ROUND3 COMPLETE")

if __name__ == "__main__":
    main()
