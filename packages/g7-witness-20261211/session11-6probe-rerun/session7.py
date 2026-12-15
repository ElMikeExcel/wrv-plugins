#!/usr/bin/env python3
"""FO-DROP-1797041332033 session7 — MV4 x3 marked, diagonal approach.
Phase A run 1 (the only marked MV4 PASS) approached the ladder from a
z-offset position (3.94,101,4.63): the ladder slab (facing=east) sits on the
WEST edge of cell (5,*,5) and blocks a head-on ground approach at x=4.7, but
a diagonal approach crosses the slab plane while z is still off-column, then
steers z into the cell with x already past the slab -> feet enter LADDER ->
CLIMB transition in-window, then climb. Recipe: stage (3,101,3), look
(6.5,103,5.5), forward+jump polled 2.8s. Peaceful (mirror only, restored)."""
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
from driver import mark, heal_tp, look, state, rc

def pos():
    out = rc("data get entity MikeExcel Pos")
    m = re.findall(r"(-?\d+\.\d+)d", out or "")
    return tuple(float(x) for x in m[:3]) if len(m) >= 3 else None

def screen_closed():
    T("close_screen", {}); time.sleep(0.3)
    st = state(); log("screen after close:", st.get("screen")); return st

def move_poll(keys, seconds):
    T("move", dict(keys, duration_ms=int(seconds * 1000) + 600))
    t0 = time.time()
    while time.time() - t0 < seconds:
        time.sleep(0.4); state()
    T("stop", {})

def a_MV4():
    p0 = pos()
    move_poll({"forward": True, "jump": True}, 2.8)
    log("MV4 pos", p0, "->", pos())

G.ACT.update({"MV4": a_MV4})

def run_probe(pid, n, settle=3.0):
    heal_tp(3, 101, 3); time.sleep(0.6); look(6.5, 103, 5.5)
    screen_closed()
    mark(pid, "START", n)
    try: G.ACT[pid]()
    except Exception as e:
        log(f"ERR {pid} run {n}: {e}")
        try: T("stop", {}); T("close_screen", {})
        except Exception: pass
    time.sleep(settle)
    mark(pid, "END", n)
    log(f"DONE {pid} run {n}")

if __name__ == "__main__":
    print(T("take_control", {"controller": "session-1797041332033-g"}), flush=True)
    for i in range(40):
        if "MikeExcel" in rc("list"): break
        time.sleep(3)
    else:
        log("ABORT: body never joined"); sys.exit(2)
    screen_closed()
    log("difficulty peaceful:", rc("difficulty peaceful"))
    for n in (1, 2, 3): run_probe("MV4", n)
    log("difficulty restored:", rc("difficulty normal"))
    log("SESSION7 (MV4 diagonal) COMPLETE")
