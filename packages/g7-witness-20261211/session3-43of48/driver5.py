#!/usr/bin/env python3
"""Round 5 — conversion round for the 8 remaining Partial probes
(FO-DROP-1797021053479). LF2/MV9 run separately in driver6 under the mirror
config window. Fixes vs rounds 2-4, all source/diagnosis-driven:

- MV2/MV5/MV8 (MOVE_DISTANCE order failures): WitnessListener.onMove keeps
  lastLoggedPos per player, set at JOIN and updated ONLY when MOVE_DISTANCE
  fires; teleports do NOT move it. A stale anchor fires MOVE_DISTANCE before
  SPRINT_ON / SWIM / INTERACT_BLOCK, breaking the required order. Fix:
  PRE-WINDOW anchor-sync walk that ends at the action start, so the anchor
  sits <2 blocks away when the window opens.
- CB3: single sprint swing only (detail_rule: DAMAGE #2 must be the crit),
  longer run-up, swing while sprint keys still held, NoAI target.
- US2: look at the sky while holding use (a targeted interactable block
  eats the right-click instead of eating), no saturation armor in this
  round, hunger/held/bread diagnostics logged in-window.
- MV4: jump + climb legs; JUMP has NO handler in build d51e672a
  (source-verified) — expected to stay Partial on this build.
"""
import sys, os, time, json, socket, struct
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
PRED = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797017219361-FO-DROP-1797013505247-1")
sys.path.insert(0, PRED)
os.chdir(PRED)
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, mark, heal_tp, kill_mobs, look, state
rc = D2.rc; raw = D2._rc_raw
ACT = {}
def log(*a): print(*a, flush=True)

props = {}
for line in open("/tmp/g7-server.properties"):
    if "=" in line:
        k, v = line.strip().split("=", 1); props[k] = v
def fresh(c):
    s = socket.create_connection(("127.0.0.1", 25511), timeout=15)
    def send(i, t, b):
        bb = b.encode(); s.sendall(struct.pack("<iii", len(bb) + 10, i, t) + bb + b"\x00\x00")
    def read():
        def rn(n):
            d = b""
            while len(d) < n:
                x = s.recv(n - len(d))
                if not x: raise ConnectionError("eof")
                d += x
            return d
        (ln,) = struct.unpack("<i", rn(4)); data = rn(ln); return data[8:-2].decode(errors="replace")
    send(1, 3, props["rcon.password"]); read(); send(2, 2, c); out = read(); s.close(); return out

def armor():
    # Resistance V only — NO saturation (it fights the US2 hunger leg).
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("time set day")

# ---------- pre-window anchor-sync preps (staging, outside MARK windows) ----------
def prep_MV2():
    heal_tp(-10, 101, 2); look(10.5, 101.5, 2.5)
    T("move", {"forward": True, "duration_ms": 1100}); T("stop", {})  # walk ~5 blocks east, ends at start (-5,101,2)
    time.sleep(0.4)
def a_MV2():
    look(10.5, 101.5, 2.5)
    T("move", {"forward": True, "sprint": True, "duration_ms": 2600})
    T("move", {"forward": True, "sprint": True, "jump": True, "duration_ms": 700})
    T("stop", {}); time.sleep(1.6)
ACT["MV2"] = a_MV2

def prep_MV5():
    # big pool (driver4 staging): stone slab y100 x-26..-9 z19..25, water y101-102 x-25..-10 z20..24
    rc("fill -26 100 19 -9 100 25 minecraft:stone")
    rc("fill -25 101 20 -10 102 24 minecraft:water")
    heal_tp(-25, 101, 19); look(-9.5, 101.5, 19.5)
    T("move", {"forward": True, "duration_ms": 2000}); T("stop", {})   # rim walk east ~9 blocks (anchor syncs)
    look(-24.5, 101.5, 19.5)
    T("move", {"forward": True, "duration_ms": 2000}); T("stop", {})   # rim walk back west to entry (-24,101,19)
    time.sleep(0.4)
def a_MV5():
    look(-24.5, 101.5, 21.5)  # face north into the pool
    T("move", {"forward": True, "duration_ms": 900}); T("stop", {})    # step in -> SWIM
    look(-9.5, 100.5, 20.5)   # face east along the pool
    T("move", {"forward": True, "sprint": True, "duration_ms": 3200})  # swim east >=6 blocks -> MOVE_DISTANCE
    T("stop", {}); time.sleep(0.8); heal_tp()
ACT["MV5"] = a_MV5

def prep_MV8():
    # door staged by stage_world at (0,101,-8); sync walk ends at approach (0,101,-4)
    heal_tp(0, 101, 0); look(0.5, 101.5, -7.5)
    T("move", {"forward": True, "duration_ms": 950}); T("stop", {})
    time.sleep(0.4)
def a_MV8():
    look(0.5, 101.5, -7.5); T("use", {"mode": "once"}); time.sleep(0.5)  # INTERACT_BLOCK (door)
    look(0.5, 101.5, -11.5); T("move", {"forward": True, "duration_ms": 3800}); T("stop", {})
    time.sleep(0.6)
ACT["MV8"] = a_MV8

def prep_US2():
    pass
def a_US2():
    fresh("effect clear MikeExcel minecraft:saturation")
    fresh("effect give MikeExcel minecraft:hunger 12 255")
    t0 = time.time()
    while time.time() - t0 < 13:
        st = state()
        if (st.get("hunger") or 20) < 19: break
        time.sleep(0.7)
    fresh("effect clear MikeExcel minecraft:hunger")
    st = state(); log("US2 pre-eat: hunger=", st.get("hunger"), "held=", st.get("held_item") or st.get("selected"))
    T("equip", {"item": "bread"}); time.sleep(0.4)
    st = state(); log("US2 after equip: held=", json.dumps(st)[:300])
    look(0.5, 140, 0.5)  # sky: no block can intercept the use
    T("use", {"mode": "hold"}); time.sleep(3.2); T("use", {"mode": "release"})
    time.sleep(0.6)
    st = state(); log("US2 post-eat: hunger=", st.get("hunger"))
    armor()
ACT["US2"] = a_US2

def prep_CB3():
    pass
def a_CB3():
    # leg A: ONE sprint-knockback swing, sprint keys held through the swing
    D3.clear_lane(); D3.tank(7, 101, 0, "Target"); heal_tp(-2, 101, 0); T("equip", {"item": "iron_sword"})
    look(7.5, 101.8, 0.5)
    T("move", {"forward": True, "sprint": True}); time.sleep(1.15)
    look(7.5, 101.8, 0.5); T("attack", {"mode": "once"}); time.sleep(0.25); T("stop", {})
    time.sleep(0.9)
    # leg B: falling crit (produced crit=true in predecessor round 3)
    D3.clear_lane(); D3.tank(2, 101, 0, "Target2")
    rc("fill 0 101 3 0 103 3 minecraft:stone")
    rc("tp MikeExcel 0.5 104 3.5"); time.sleep(0.6)
    look(2.5, 101.5, 0.5); T("move", {"forward": True})
    hit = False; t0 = time.time()
    while time.time() - t0 < 2.5:
        st = state(); fd = st.get("fall_distance") or 0; og = st.get("on_ground")
        if fd and float(fd) > 0.2 and not og:
            look(2.5, 101.5, 0.5); T("attack", {"mode": "once"}); hit = True; break
        time.sleep(0.05)
    T("stop", {}); log("CB3 crit swing mid-fall:", hit)
    rc("fill 0 101 3 0 103 3 minecraft:air"); heal_tp(0, 101, 0)
ACT["CB3"] = a_CB3

def prep_MV4():
    pass
def a_MV4():
    heal_tp(3, 101, 5); look(6.5, 103, 5.5)
    T("move", {"forward": True, "jump": True, "duration_ms": 1200}); T("stop", {})
    heal_tp(4, 101, 5); look(5.5, 104, 5.5)
    T("move", {"forward": True, "duration_ms": 3000}); T("stop", {})
ACT["MV4"] = a_MV4

PREP = {"MV2": prep_MV2, "MV5": prep_MV5, "MV8": prep_MV8, "US2": prep_US2, "CB3": prep_CB3, "MV4": prep_MV4}
ORDER = ["MV2", "MV5", "MV8", "US2", "CB3", "MV4"]

def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    try:
        r = T("respawn", {}); log("respawn:", json.dumps(r)[:150])
    except Exception as e: log("respawn err:", e)
    time.sleep(1.5)
    armor(); G.stage_world(); raw("deop MikeExcel"); raw("spawnpoint MikeExcel 0 101 0"); heal_tp(0, 101, 0)
    # stage_world gives saturation via driver.py give path? ensure cleared:
    fresh("effect clear MikeExcel minecraft:saturation")
    log("staged; probes:", only)
    for pid in only:
        for n in (1, 2, 3):
            try:
                D2.guard()
                PREP[pid]()
                mark(pid, "START", n); ACT[pid](); mark(pid, "END", n)
                log(f"DONE {pid} run {n}")
            except Exception as e:
                log(f"ERR {pid} run {n}: {e}")
                try: mark(pid, "END", n)
                except Exception: pass
                try: T("stop", {}); T("close_screen", {})
                except Exception: pass
            time.sleep(0.3)
    log("ROUND5 COMPLETE")

if __name__ == "__main__":
    main()
