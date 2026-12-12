#!/usr/bin/env python3
"""FO-DROP-1797060041086 — MV4 real session 3/3 on mirror, IrisWitness 1.1.0 (01af694e).
MV4 = JUMP then CLIMB in order between MARK START/END. Ladder wall from driver.stage_world
(support x=6, ladder x=5 facing east, y101-107, z=5). Start (3,101,5) facing east.
Fix vs prior sessions: POLLED holds (get_state every 0.4s) so the 1s body dead-man
switch never clears keys mid-move (proven diag leg FO-DROP-1797038315574)."""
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
G.T = T
def log(*a): print(*a, flush=True)
def pos():
    out = rc("data get entity MikeExcel Pos")
    m = re.findall(r"(-?\d+\.\d+)d", out or "")
    return tuple(float(x) for x in m[:3]) if len(m) >= 3 else None
def polled_move(args, seconds):
    T("move", args)
    t0 = time.time()
    last = None
    while time.time() - t0 < seconds:
        time.sleep(0.4)
        st = T("get_state", {"entity_radius": 8, "chat_lines": 1})
        last = pos()
    return last

print(T("take_control", {"controller": "mv4-1797060041086"}), flush=True)
stage_world()
rc("gamemode survival MikeExcel")
log("staged; pos:", pos())

for n in (1, 2, 3):
    heal_tp(3, 101, 5)
    look(6.5, 103, 5.5)
    time.sleep(0.5)
    log(f"RUN {n} start pos:", pos())
    mark("MV4", "START", n)
    # phase 1: forward+jump (polled) — JUMP must fire, approach ladder
    p = polled_move({"forward": True, "jump": True, "duration_ms": 9000}, 3.5)
    log(f"RUN {n} after jump-phase pos:", p)
    # phase 2: forward only (polled) — press into ladder and climb; CLIMB on transition
    p = polled_move({"forward": True, "jump": False, "duration_ms": 9000}, 4.0)
    log(f"RUN {n} after climb-phase pos:", p)
    T("stop", {})
    mark("MV4", "END", n)
    log(f"RUN {n} DONE final pos:", pos())
print("MV4 SESSION COMPLETE", flush=True)
