#!/usr/bin/env python3
"""CB3 re-proof round 3 — cb3_sequence (jar 2f461bba) with raised-lane
geometry that routes around the jar's lost one-pulse jump:

- Lane: stone y=103, x -2..7, z -1..1 (stand y=104). Zombie tank on the
  platform at (7,101,0), 3 blocks below lane level, east end.
- Leg0: player sprints east on the lane from (-1,104,0.5); swing fires
  at eye-to-zombie bbox<=3.4 (player x~4.6) while sprinting.
- Leg1: walk (no sprint) continues east; charge (wooden_axe, speed 0.8)
  reaches 0.9 at ~1.125s — AFTER the player walks off the lane end
  (~0.79s) and BEFORE landing (~1.34s) — so the leg1->leg2 transition
  fires mid-fall and leg2's falling gate opens in the same fall.
- Leg2: swing is a direct gameMode.attack in tickWork (not a key
  pulse), so it fires once the gate opens mid-fall.
All staging pre-window; in-window action is cb3_sequence only.
Marks use a fresh RCON connection per call (round-2 EOF lesson).
"""
import sys, os, time, json, socket, struct
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED); os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, heal_tp, look, state
rc = D2.rc; raw = D2._rc_raw

PROPS = {}
for line in open("/tmp/g7-server.properties"):
    if "=" in line:
        k, v = line.strip().split("=", 1); PROPS[k] = v

def mark2(pid, kind, n):
    s = socket.create_connection(("127.0.0.1", 25511), timeout=15)
    def send(i, t, b):
        bb = b.encode(); s.sendall(struct.pack("<iii", len(bb) + 10, i, t) + bb + b"\x00\x00")
    def read():
        def rn(n):
            d = b""
            while len(d) < n:
                c = s.recv(n - len(d))
                if not c: raise ConnectionError("eof")
                d += c
            return d
        (ln,) = struct.unpack("<i", rn(4)); data = rn(ln); return data[8:-2].decode(errors="replace")
    send(1, 3, PROPS["rcon.password"]); read()
    send(2, 2, f"witness mark {kind} {pid} run {n}"); out = read(); s.close(); return out

def log(*a): print(*a, flush=True)

def stage_run():
    G.rcon = G.Rcon()  # refresh long-lived rcon (round-2 EOF lesson)
    D2.guard()
    D3.clear_lane()
    rc("kill @e[type=minecraft:villager,distance=..30]")
    # raised lane (surface y=104) + clear air above it
    rc("fill -2 103 -1 7 103 1 minecraft:stone")
    rc("fill -2 104 -1 7 106 1 minecraft:air")
    D3.tank(7, 101, 0, "Target")
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("effect give MikeExcel minecraft:saturation 999999 20 true")
    raw("give MikeExcel minecraft:wooden_axe")
    rc("tp MikeExcel -1 104 0.5")
    time.sleep(0.5)
    T("equip", {"item": "wooden_axe"})
    look(7.5, 102.8, 0.5)
    time.sleep(1.3)  # full attack charge before the window
    st = state()
    log("staged pos:", st.get("pos"), "health:", st.get("health"))

def main():
    print(T("take_control", {"controller": "cb3proof"}), flush=True)
    time.sleep(0.5)
    try: T("close_screen", {})
    except Exception: pass
    D2.armor(); G.stage_world(); raw("deop MikeExcel")
    raw("spawnpoint MikeExcel 0 101 0")
    heal_tp(0, 101, 0)
    log("world staged")
    for n in (1, 2, 3):
        try:
            stage_run()
            mark2("CB3", "START", n)
            r = T("cb3_sequence", {"name": "zombie", "max_dist": 8.0,
                                   "min_fall": 0.15, "min_charge": 0.9,
                                   "swing_dist": 3.4, "timeout_ms": 30000})
            log(f"CB3 run {n} cb3_sequence:", json.dumps(r))
            time.sleep(0.4)
            mark2("CB3", "END", n)
            log(f"DONE CB3 run {n}")
        except Exception as e:
            log(f"ERR CB3 run {n}: {e}")
            try: mark2("CB3", "END", n)
            except Exception: pass
            try: T("stop", {})
            except Exception: pass
        time.sleep(0.5)
    log("CB3 ROUND3 COMPLETE")

if __name__ == "__main__":
    main()
