#!/usr/bin/env python3
import sys, os, time, json
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED); os.chdir(PRED)
import driver as G
import driver2 as D2
from driver import T, state
print(T("take_control", {"controller": "cb3proof"}))
st = state()
print(json.dumps({k: st.get(k) for k in ("pos","health","on_ground","fall_distance","sprinting","screen")}, indent=1))
for e in (st.get("entities") or [])[:6]:
    print(e.get("type"), e.get("name"), e.get("distance"), e.get("pos"), e.get("health"))
