#!/usr/bin/env python3
"""MV4 v3 — v2 proved JUMP (1.1.0 handler) but player stops at ladder face x=4.7,
feet block x=4, so CLIMB (feet-block check) never fires. v3: jump first (JUMP in
window), then move_to INTO the ladder column (5.5,5.5) so feet block = LADDER,
then polled forward+jump to climb."""
import sys, os, time, json, re
BASE = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet")
sys.path.insert(0, os.path.join(BASE, "work-FO-DROP-1797013295532"))
import driver as G
from driver import mark, heal_tp, look, stage_world, rc
import iris_body_mcp as body
def T(name, args=None):
    fn = body.TOOL_FUNCS[name]
    r = fn(args or {})
    for el in r["content"]:
        if el.get("type") == "text":
            try: return json.loads(el["text"])
            except Exception: return {"raw": el["text"]}
    return {"raw": "no-text"}
def log(*a): print(*a, flush=True)
def pos():
    out = rc("data get entity MikeExcel Pos")
    m = re.findall(r"(-?\d+\.\d+)d", out or "")
    return tuple(float(x) for x in m[:3]) if len(m) >= 3 else None
def polled_move(args, seconds):
    T("move", args); t0 = time.time(); last = None
    while time.time() - t0 < seconds:
        time.sleep(0.4); T("get_state", {"entity_radius": 8, "chat_lines": 1}); last = pos()
    return last
print(T("take_control", {"controller": "mv4-1797060041086-v4"}), flush=True)
T("close_screen", {}); stage_world(); [rc(f"setblock 5 {y} 5 minecraft:ladder[facing=west]") for y in range(101,108)]; rc("gamemode survival MikeExcel"); T("close_screen", {})
for n in (1, 2, 3):
    heal_tp(3, 101, 5); look(6.5, 103, 5.5); time.sleep(0.5); T("close_screen", {})
    log(f"RUN {n} start pos:", pos())
    mark("MV4", "START", n)
    p = polled_move({"forward": True, "jump": True, "duration_ms": 4000}, 1.6)
    log(f"RUN {n} after jump-phase pos:", p)
    r = T("move_to", {"x": 5.5, "z": 5.5, "timeout_ms": 8000}); log(f"RUN {n} move_to ladder:", r)
    log(f"RUN {n} after move_to pos:", pos())
    p = polled_move({"forward": True, "jump": True, "duration_ms": 6000}, 2.5)
    log(f"RUN {n} after climb pos:", p)
    T("stop", {})
    mark("MV4", "END", n)
    log(f"RUN {n} DONE final pos:", pos())
print("MV4 SESSION3 COMPLETE", flush=True)
