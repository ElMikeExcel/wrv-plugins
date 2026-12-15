#!/usr/bin/env python3
import sys, os, time, json
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED); os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, look, state
sys.path.insert(0, os.path.expanduser("~/workspace/embodiment-design-20261208/body/sidecar"))
import iris_body_mcp as body
rc = D2.rc; raw = D2._rc_raw
def log(*a): print(*a, flush=True)
print(T("take_control", {"controller": "cb3proof"}))
D3.clear_lane(); D3.tank(5, 101, 0, "Target")
raw("effect give MikeExcel minecraft:resistance 999999 4 true")
raw("effect give MikeExcel minecraft:saturation 999999 20 true")
rc("tp MikeExcel 3.5 101 0.5"); time.sleep(0.5)
T("equip", {"item": "iron_sword"}); look(5.5, 101.8, 0.5); time.sleep(1.2)
r = body.authed("sequence_start", {"kind": "crit_attack", "name": "zombie", "max_dist": 8.0, "timeout_ms": 6000})
log("seq start:", r)
sid = r.get("id")
t0 = time.time(); last = None
while time.time() - t0 < 5:
    st = state()
    pos = st.get("pos") or {}
    cur = (round(pos.get("y", 0), 2), st.get("on_ground"), st.get("fall_distance"))
    if cur != last:
        log(f"t={time.time()-t0:.2f} y={cur[0]} on_ground={cur[1]} fd={cur[2]}")
        last = cur
    time.sleep(0.05)
st2 = body.authed("sequence_status", {"id": sid})
log("seq status:", json.dumps(st2))
