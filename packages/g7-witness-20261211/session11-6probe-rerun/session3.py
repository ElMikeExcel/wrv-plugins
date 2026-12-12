#!/usr/bin/env python3
"""FO-DROP-1797041332033 session3 — MV8 x3 re-run on d51e (runs 1-3 in a fresh
segment). Phase-B run 3 failed because a wandering zombie stood in the
crosshair (INTERACT_ENTITY instead of INTERACT_BLOCK on the door). Fix:
difficulty peaceful for the segment (mirror only, restored to Normal after),
door reset to CLOSED before every run, close_screen before every run."""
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

def a_MV8():
    T("use", {"mode": "once"}); time.sleep(0.4); state()
    p0 = pos()
    move_poll({"forward": True}, 3.2)
    log("MV8 pos", p0, "->", pos())

G.ACT.update({"MV8": a_MV8})

def run_probe(pid, n, settle=3.0):
    rc("setblock 0 101 -8 minecraft:oak_door[facing=south,half=lower]")
    rc("setblock 0 102 -8 minecraft:oak_door[facing=south,half=upper]")
    heal_tp(0, 101, -4); time.sleep(0.6); look(0.5, 101.5, -7.5)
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
    print(T("take_control", {"controller": "session-1797041332033-c"}), flush=True)
    for i in range(40):
        if "MikeExcel" in rc("list"): break
        time.sleep(3)
    else:
        log("ABORT: body never joined"); sys.exit(2)
    screen_closed()
    log("difficulty peaceful:", rc("difficulty peaceful"))
    for n in (1, 2, 3): run_probe("MV8", n)
    log("difficulty restored:", rc("difficulty normal"))
    log("SESSION3 (MV8 re-run) COMPLETE")
