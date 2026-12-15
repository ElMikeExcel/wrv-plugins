#!/usr/bin/env python3
"""Round 6 — retries for MV2 (2/3), MV5 (0/3), MV8 (1/3), CB3 (detail_rule
run3 crit=false), MV4 (CLIMB leg only; JUMP gap stands) after round-5
window forensics:
- The sidecar `move` with duration_ms returns immediately and a following
  `stop` can cancel it (race) -> several round-5 moves never happened.
  All moves here use hold+sleep+stop (the driver2/3 pattern).
- MV8: door state forced closed in prep; player starts 2.5 blocks from the
  door (inside interact reach); state pos logged at prep/window end.
- MV5: step-in verified via state() (z>=20.5) before the swim leg.
- CB3: villagers cleared from the arena in prep (a villager absorbed the
  crit swing in all 3 round-5 runs); pillar raised to 4 blocks for a
  longer airborne crit window; swing at fall_distance>0.3.
- MV2: hunger topped to 20 in prep (sprint gate), hold+sleep sprint.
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
ACT = {}; PREP = {}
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

def hold_move(flags, seconds):
    T("move", flags); time.sleep(seconds); T("stop", {})

def armor():
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("time set day")

def feed():
    st = state()
    if (st.get("hunger") or 0) < 18:
        fresh("effect give MikeExcel minecraft:saturation 3 20")
        time.sleep(3.2)
        fresh("effect clear MikeExcel minecraft:saturation")
        log("feed: hunger now", state().get("hunger"))

# ---------- MV2 ----------
def prep_MV2():
    feed()
    heal_tp(-10, 101, 2); look(10.5, 101.5, 2.5)
    hold_move({"forward": True}, 1.2)  # anchor-sync walk east, ends at start (-5,101,2)
    time.sleep(0.4)
def a_MV2():
    look(10.5, 101.5, 2.5)
    hold_move({"forward": True, "sprint": True}, 2.6)
    hold_move({"forward": True, "sprint": True, "jump": True}, 0.7)
    time.sleep(1.2)
ACT["MV2"] = a_MV2; PREP["MV2"] = prep_MV2

# ---------- MV5 ----------
def prep_MV5():
    rc("fill -26 100 19 -9 100 25 minecraft:stone")
    rc("fill -25 101 20 -10 102 24 minecraft:water")
    heal_tp(-25, 101, 19); look(-9.5, 101.5, 19.5)
    hold_move({"forward": True}, 2.0)   # rim walk east (anchor sync, land -> swimming=false)
    look(-24.5, 101.5, 19.5)
    hold_move({"forward": True}, 2.0)   # rim walk back west to entry (-24,101,19)
    time.sleep(0.4)
    log("MV5 prep end pos:", state().get("pos"))
def a_MV5():
    look(-24.5, 101.5, 21.5)  # face north into the pool
    hold_move({"forward": True}, 1.2)   # step in -> SWIM
    st = state(); log("MV5 after step-in pos:", st.get("pos"))
    look(-9.5, 100.5, 20.5)   # face east along the pool
    hold_move({"forward": True, "sprint": True}, 3.4)  # swim east >=6 blocks -> MOVE_DISTANCE
    time.sleep(0.6); heal_tp()
ACT["MV5"] = a_MV5; PREP["MV5"] = prep_MV5

# ---------- MV8 ----------
def prep_MV8():
    # force the staged door closed (staging, pre-window)
    rc("setblock 0 101 -8 minecraft:oak_door[facing=south,half=lower,open=false]")
    rc("setblock 0 102 -8 minecraft:oak_door[facing=south,half=upper,open=false]")
    heal_tp(0, 101, -2); look(0.5, 101.5, -7.5)
    hold_move({"forward": True}, 0.85)  # anchor-sync walk, ends at approach (0,101,-5.5)
    time.sleep(0.4)
    log("MV8 prep end pos:", state().get("pos"))
def a_MV8():
    look(0.5, 101.5, -7.5); T("use", {"mode": "once"}); time.sleep(0.6)  # INTERACT_BLOCK (door opens)
    look(0.5, 101.5, -11.5); hold_move({"forward": True}, 3.6)           # walk through -> MOVE_DISTANCE
    log("MV8 window end pos:", state().get("pos"))
ACT["MV8"] = a_MV8; PREP["MV8"] = prep_MV8

# ---------- CB3 ----------
def prep_CB3():
    feed()
    raw("kill @e[type=minecraft:villager,distance=..30]")  # a villager absorbed round-5 crit swings
def a_CB3():
    D3.clear_lane(); D3.tank(7, 101, 0, "Target"); heal_tp(-2, 101, 0); T("equip", {"item": "iron_sword"})
    look(7.5, 101.8, 0.5)
    T("move", {"forward": True, "sprint": True}); time.sleep(1.15)
    look(7.5, 101.8, 0.5); T("attack", {"mode": "once"}); time.sleep(0.25); T("stop", {})
    time.sleep(0.9)
    D3.clear_lane(); D3.tank(2, 101, 0, "Target2")
    rc("fill 0 101 3 0 104 3 minecraft:stone")
    rc("tp MikeExcel 0.5 105 3.5"); time.sleep(0.6)
    look(2.5, 101.5, 0.5); T("move", {"forward": True})
    hit = False; t0 = time.time()
    while time.time() - t0 < 2.5:
        st = state(); fd = st.get("fall_distance") or 0; og = st.get("on_ground")
        if fd and float(fd) > 0.3 and not og:
            look(2.5, 101.5, 0.5); T("attack", {"mode": "once"}); hit = True; break
        time.sleep(0.04)
    T("stop", {}); log("CB3 crit swing mid-fall:", hit)
    rc("fill 0 101 3 0 104 3 minecraft:air"); heal_tp(0, 101, 0)
ACT["CB3"] = a_CB3; PREP["CB3"] = prep_CB3

# ---------- MV4 (CLIMB leg; JUMP has no handler in this build) ----------
def prep_MV4(): pass
def a_MV4():
    heal_tp(3, 101, 5); look(6.5, 103, 5.5)
    hold_move({"forward": True, "jump": True}, 1.2)
    heal_tp(4, 101, 5); look(5.5, 104, 5.5)
    hold_move({"forward": True}, 3.0)
ACT["MV4"] = a_MV4; PREP["MV4"] = prep_MV4

ORDER = ["MV2", "MV5", "MV8", "CB3", "MV4"]

def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller": "g7-session"}), flush=True)
    time.sleep(0.5)
    armor(); G.stage_world(); raw("deop MikeExcel"); heal_tp(0, 101, 0)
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
    log("ROUND6 COMPLETE")

if __name__ == "__main__":
    main()
