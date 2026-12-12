#!/usr/bin/env python3
"""FO-DROP-1797041332033 phase B — MV1 MV2 MV5 MV8 x3 + CB2 x3 on IrisWitness d51e.
Fixes vs predecessor:
- close_screen after take_control AND before every run (join auto-opens Server
  Menu screen; applyKeys suppresses all movement keys while a screen is open).
- MV5: tp INSIDE the window (SWIM is a transition event).
- MV8: use-once (INTERACT_BLOCK) first, then polled walk (MOVE_DISTANCE after).
- CB2: kill ALL leftover mobs incl husk; summon Target, then attribute base set
  max_health 1024 + data modify Health 1024, VERIFY HP via RCON data-get before
  attacks and before every attack; re-summon + re-verify on 'none'.
All key holds polled (get_state every 0.4s).
"""
import sys, os, time, json, re
BASE = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet")
sys.path.insert(0, os.path.join(BASE, "work-FO-DROP-1797013295532"))
import driver as G
import iris_body_mcp as body

def log(*a): print(*a, flush=True)

def T_fixed(name, args=None):
    fn = body.TOOL_FUNCS[name]
    r = fn(args or {})
    for el in r["content"]:
        if el.get("type") == "text":
            txt = el["text"]
            try: return json.loads(txt)
            except Exception: return {"raw": txt}
    return {"raw": "no-text-element"}
G.T = T_fixed
T = T_fixed
from driver import mark, heal_tp, kill_mobs, look, state, rc

def pos():
    out = rc("data get entity MikeExcel Pos")
    m = re.findall(r"(-?\d+\.\d+)d", out or "")
    return tuple(float(x) for x in m[:3]) if len(m) >= 3 else None

def screen_closed():
    T("close_screen", {})
    time.sleep(0.3)
    st = state()
    log("screen after close:", st.get("screen"))
    return st

def move_poll(keys, seconds):
    T("move", dict(keys, duration_ms=int(seconds * 1000) + 600))
    t0 = time.time()
    while time.time() - t0 < seconds:
        time.sleep(0.4); state()
    T("stop", {})

def a_MV1():
    p0 = pos()
    move_poll({"forward": True}, 2.0)
    move_poll({"left": True}, 1.0)
    move_poll({"right": True}, 1.0)
    move_poll({"back": True}, 1.0)
    log("MV1 pos", p0, "->", pos())

def a_MV2():
    p0 = pos()
    move_poll({"forward": True, "sprint": True}, 2.0)
    log("MV2 sprinting readback:", state().get("sprinting"))
    move_poll({"forward": True, "sprint": True, "jump": True}, 0.9)
    log("MV2 pos", p0, "->", pos())

def a_MV5():
    heal_tp(-7, 103, 7); look(-7.5, 101, 20.5); time.sleep(0.4); state()
    move_poll({"forward": True}, 4.0)
    log("MV5 pos ->", pos()); heal_tp()

def a_MV8():
    T("use", {"mode": "once"}); time.sleep(0.4); state()
    p0 = pos()
    move_poll({"forward": True}, 3.2)
    log("MV8 pos", p0, "->", pos())

TARGET_SEL = "@e[type=minecraft:zombie,name=Target,limit=1]"

def target_hp():
    out = rc(f"data get entity {TARGET_SEL} Health")
    m = re.search(r"entity data: ([\d.]+)f", out or "")
    log("CB2 target Health data-get:", out, "->", m.group(1) if m else None)
    return float(m.group(1)) if m else None

def summon_target():
    rc("summon minecraft:zombie 2 101 0 {CustomName:'{\"text\":\"Target\"}',CustomNameVisible:1b,PersistenceRequired:1b,NoAI:1b,Health:1024f,Attributes:[{Name:\"minecraft:max_health\",Base:1024f}],ArmorItems:[{},{},{},{id:\"minecraft:iron_helmet\",Count:1b}]}")
    time.sleep(0.4)
    rc(f"execute as {TARGET_SEL} run attribute @s minecraft:max_health base set 1024")
    rc(f"data modify entity {TARGET_SEL} Health set value 1024.0f")
    time.sleep(0.3)
    return target_hp()

def a_CB2():
    for t in ("zombie", "husk", "zombie_villager", "skeleton", "villager", "item"):
        rc(f"kill @e[type=minecraft:{t}]")
    hp = summon_target()
    log("CB2 verified target HP before attacks:", hp)
    heal_tp(0, 101, 0); T("equip", {"item": "iron_sword"}); look(2.5, 101.8, 0.5)
    for i in range(5):
        hp = target_hp()
        if hp is None or hp < 100:
            log("CB2 target missing/low before attack", i + 1, "— re-summon")
            hp = summon_target(); heal_tp(0, 101, 0); look(2.5, 101.8, 0.5)
            log("CB2 re-summoned target HP:", hp)
        r = T("attack_entity", {"name": "Target", "max_dist": 8.0}); log("CB2 attack", i + 1, r)
        if isinstance(r, dict) and r.get("acted") in (None, "none"):
            hp = summon_target(); heal_tp(0, 101, 0); look(2.5, 101.8, 0.5)
            log("CB2 re-summon after 'none', HP:", hp)
        t0 = time.time()
        while time.time() - t0 < 1.05:
            time.sleep(0.4); state()

G.ACT.update({"MV1": a_MV1, "MV2": a_MV2, "MV5": a_MV5, "MV8": a_MV8, "CB2": a_CB2})
PRE_TP = {"MV1": (-5, 101, 2), "MV2": (-5, 101, 2), "MV8": (0, 101, -4)}
PRE_LOOK = {"MV1": (10.5, 101.5, 2.5), "MV2": (10.5, 101.5, 2.5), "MV8": (0.5, 101.5, -7.5)}
SETTLE = {"CB2": 6.0}

def run_probe(pid, n, settle=3.0):
    if pid in PRE_TP:
        heal_tp(*PRE_TP[pid]); time.sleep(0.6)
        if pid in PRE_LOOK: look(*PRE_LOOK[pid])
    screen_closed()
    mark(pid, "START", n)
    try:
        G.ACT[pid]()
    except Exception as e:
        log(f"ERR {pid} run {n}: {e}")
        try: T("stop", {}); T("close_screen", {})
        except Exception: pass
    time.sleep(SETTLE.get(pid, settle))
    mark(pid, "END", n)
    log(f"DONE {pid} run {n}")

if __name__ == "__main__":
    print(T("take_control", {"controller": "session-1797041332033-b"}), flush=True)
    for i in range(40):
        if "MikeExcel" in rc("list"): break
        time.sleep(3)
    else:
        log("ABORT: body never joined"); sys.exit(2)
    time.sleep(2)
    st = state(); log("state at join: screen=", st.get("screen"))
    screen_closed()
    G.stage_world()
    rc("deop MikeExcel")
    st = state(); health = st.get("health")
    log("CANARY health:", health, "screen:", st.get("screen"))
    if not health or float(health) <= 0:
        log("CANARY FAIL: body not alive — ABORT"); sys.exit(2)
    run_probe("INV2", 1)
    log("CANARY PROBE DONE")
    for pid in ["MV1", "MV2", "MV5", "MV8"]:
        for n in (1, 2, 3): run_probe(pid, n)
    log("TM on:", rc("testmode MikeExcel on"))
    log("TM combat on:", rc("testmode MikeExcel combat on"))
    log("TM combat acc:", rc("testmode MikeExcel combat accuracy 90"))
    for n in (1, 2, 3): run_probe("CB2", n)
    log("TM combat off:", rc("testmode MikeExcel combat off"))
    log("PHASE B COMPLETE")
