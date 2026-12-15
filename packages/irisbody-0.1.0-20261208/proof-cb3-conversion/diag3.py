#!/usr/bin/env python3
import sys, os, time, json
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED); os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, look, state
rc = D2.rc; raw = D2._rc_raw
def log(*a): print(*a, flush=True)
print(T("take_control", {"controller": "cb3proof"}))
# raw jump test: hold jump via move tool, sample state fast
T("move", {"jump": True})
seen_air = False
for i in range(10):
    st = state()
    if not st.get("on_ground"): seen_air = True
    log("jump sample", i, "on_ground:", st.get("on_ground"), "pos:", st.get("pos"))
    time.sleep(0.12)
T("stop", {})
log("raw jump left ground:", seen_air)
time.sleep(0.8)
# crit_attack single jump crit against the staged zombie
D3.clear_lane(); D3.tank(5, 101, 0, "Target")
raw("effect give MikeExcel minecraft:resistance 999999 4 true")
raw("effect give MikeExcel minecraft:saturation 999999 20 true")
rc("tp MikeExcel 3.5 101 0.5"); time.sleep(0.5)
T("equip", {"item": "iron_sword"}); look(5.5, 101.8, 0.5); time.sleep(1.2)
r = T("crit_attack", {"name": "zombie", "timeout_ms": 8000})
log("crit_attack:", json.dumps(r))
