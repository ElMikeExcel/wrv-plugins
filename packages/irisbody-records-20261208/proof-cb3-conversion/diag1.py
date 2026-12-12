#!/usr/bin/env python3
import sys, os, time, json
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED); os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, heal_tp, look, state
rc = D2.rc; raw = D2._rc_raw
def log(*a): print(*a, flush=True)
print(T("take_control", {"controller": "cb3proof"}))
D3.clear_lane(); D3.tank(5, 101, 0, "Target")
raw("effect give MikeExcel minecraft:resistance 999999 4 true")
raw("effect give MikeExcel minecraft:saturation 999999 20 true")
rc("tp MikeExcel -0.5 101 0.5"); time.sleep(0.5)
T("equip", {"item": "iron_sword"}); look(5.5, 101.8, 0.5); time.sleep(1.2)
log("zombie pos before:", rc("data get entity @e[type=minecraft:zombie,x=0,y=101,z=0,distance=..40,limit=1] Pos"))
r = T("cb3_sequence", {"name": "Target", "max_dist": 8.0, "timeout_ms": 30000})
log("cb3_sequence:", json.dumps(r))
log("zombie pos after:", rc("data get entity @e[type=minecraft:zombie,x=0,y=101,z=0,distance=..40,limit=1] Pos"))
log("all zombies near:", rc("data get entity @e[type=minecraft:zombie,x=0,y=101,z=0,distance=..40,limit=1] Health"))
st = state(); log("player state:", json.dumps({k: st.get(k) for k in ("pos","health","on_ground")}))
log("entities:", json.dumps(st.get("entities"))[:800])
