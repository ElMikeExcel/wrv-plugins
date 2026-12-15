import sys, os, time, json, re
BASE = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet")
sys.path.insert(0, os.path.join(BASE, "work-FO-DROP-1797013295532"))
import driver as G
from driver import heal_tp, look, rc
import iris_body_mcp as body
def T(name, args=None):
    fn = body.TOOL_FUNCS[name]
    r = fn(args or {})
    for el in r["content"]:
        if el.get("type") == "text":
            try: return json.loads(el["text"])
            except Exception: return {"raw": el["text"]}
    return {"raw": "no-text"}
def pos():
    out = rc("data get entity MikeExcel Pos")
    m = re.findall(r"(-?\d+\.\d+)d", out or "")
    return tuple(float(x) for x in m[:3]) if len(m) >= 3 else None
print("ctl:", T("take_control", {"controller": "mv4-diag"}), flush=True)
print("state0:", json.dumps(T("get_state", {"entity_radius": 8, "chat_lines": 3}))[:800], flush=True)
heal_tp(3, 101, 5); look(6.5, 103, 5.5); time.sleep(0.5)
print("move ret:", T("move", {"forward": True, "jump": True, "duration_ms": 4000}), flush=True)
for i in range(6):
    time.sleep(0.5)
    st = T("get_state", {"entity_radius": 8, "chat_lines": 1})
    print(i, "pos:", pos(), "state:", json.dumps(st)[:400], flush=True)
print("stop:", T("stop", {}), flush=True)
