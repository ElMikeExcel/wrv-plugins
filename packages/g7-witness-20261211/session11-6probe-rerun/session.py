#!/usr/bin/env python3
"""FO-DROP-1797041332033 phase A — canary INV2 + MV4 x3 on IrisWitness 1.1.0 (as-found).
KEY FIX: close_screen immediately after take_control (join auto-opens the Server
Menu screen; BodyCore.applyKeys suppresses ALL movement keys while a screen is
open — the session-context delta that killed every MV probe in the predecessor
sessions; the standalone diag leg ran after NPC1 close_screen calls). Also
close_screen + screen==None verification before every probe run.
Movement holds are polled (get_state every 0.4s) per the dead-man's-switch rule.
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

def a_MV4():
    p0 = pos()
    move_poll({"forward": True, "jump": True}, 2.5)
    log("MV4 pos", p0, "->", pos())

G.ACT.update({"MV4": a_MV4})
PRE_TP = {"MV4": (3, 101, 5)}
PRE_LOOK = {"MV4": (6.5, 103, 5.5)}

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
    time.sleep(settle)
    mark(pid, "END", n)
    log(f"DONE {pid} run {n}")

if __name__ == "__main__":
    print(T("take_control", {"controller": "session-1797041332033"}), flush=True)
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
    for n in (1, 2, 3): run_probe("MV4", n)
    log("PHASE A (MV4 on 1.1.0) COMPLETE")
