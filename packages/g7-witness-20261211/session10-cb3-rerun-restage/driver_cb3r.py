#!/usr/bin/env python3
"""CB3 re-run x3 at RE-STAGED base (30,101,0) — FO-DROP-1797039025236.
Uses proven CB3PROOF raised-lane geometry shifted +30x: lane y=103 x28..37,
zombie tank at (37,101,0) on the re-staged platform (x18..42, floor y=100).
Phase A (outside judged windows): cb3_sequence name-match test
  ("Target" plain-name vs "zombie" type-id) + fresh move_to re-check.
Phase B: judged runs 1-3 with the winning name, witness marks CB3 START/END.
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
BX = 30

def stage_lane():
    G.rcon = G.Rcon()
    D2.guard()
    rc("kill @e[type=minecraft:zombie,distance=..40]")
    rc("fill 18 100 -12 42 100 12 minecraft:stone")
    rc(f"fill {BX-2} 103 -1 {BX+7} 103 1 minecraft:stone")
    rc(f"fill {BX-2} 104 -1 {BX+7} 106 1 minecraft:air")
    D3.tank(BX+7, 101, 0, "Target")
    raw("effect give MikeExcel minecraft:resistance 999999 4 true")
    raw("effect give MikeExcel minecraft:saturation 999999 20 true")
    raw("give MikeExcel minecraft:wooden_axe")
    rc(f"tp MikeExcel {BX-1} 104 0.5")
    time.sleep(0.5)
    T("equip", {"item": "wooden_axe"})
    look(BX+7.5, 102.8, 0.5)
    time.sleep(1.3)
    st = state()
    log("staged pos:", st.get("pos") or st.get("position"), "health:", st.get("health"))

def try_seq(name, timeout_ms=20000):
    try:
        r = T("cb3_sequence", {"name": name, "max_dist": 8.0, "min_fall": 0.15,
                               "min_charge": 0.9, "swing_dist": 3.4, "timeout_ms": timeout_ms})
        log(f"cb3_sequence name={name!r}:", json.dumps(r)[:600])
        return r
    except Exception as e:
        log(f"cb3_sequence name={name!r} ERR:", e)
        return {"err": str(e)}

def main():
    print(T("take_control", {"controller": "cb3rerun-1797039025236"}), flush=True)
    time.sleep(0.5)
    try: T("close_screen", {})
    except Exception: pass
    for i in range(40):
        if "MikeExcel" in rc("list"): break
        time.sleep(3)
    else:
        log("ABORT: body never joined"); sys.exit(2)
    D2.armor(); G.stage_world(); raw("deop MikeExcel")
    raw("spawnpoint MikeExcel 30 101 0")
    heal_tp(BX, 101, 0)
    st = state(); log("CANARY health:", st.get("health"))
    if not st.get("health") or float(st["health"]) <= 0:
        log("CANARY FAIL — ABORT"); sys.exit(2)
    # ---- Phase A1: move_to fresh re-check (short, 4-block target) ----
    heal_tp(BX, 101, 0); time.sleep(0.4)
    p0 = state().get("pos") or state().get("position")
    try:
        r = T("move_to", {"x": BX+4.5, "z": 0.5, "timeout_ms": 8000})
        log("move_to result:", json.dumps(r)[:400])
    except Exception as e:
        log("move_to ERR:", e)
    time.sleep(0.5)
    p1 = state().get("pos") or state().get("position")
    log("move_to pos before/after:", p0, "->", p1)
    # ---- Phase A2: name-match test ----
    stage_lane()
    r_target = try_seq("Target")
    stage_lane()
    r_zombie = try_seq("zombie")
    winner = None
    def ok(r): return isinstance(r, dict) and (r.get("status") == "done" or r.get("swings") == 2 or "done" in json.dumps(r))
    if ok(r_zombie): winner = "zombie"
    elif ok(r_target): winner = "Target"
    log("NAME-MATCH winner:", winner)
    if not winner:
        log("ABORT: cb3_sequence matched neither name form"); sys.exit(3)
    # ---- Phase B: judged runs ----
    for n in (1, 2, 3):
        try:
            stage_lane()
            mark2("CB3", "START", n)
            r = T("cb3_sequence", {"name": winner, "max_dist": 8.0, "min_fall": 0.15,
                                   "min_charge": 0.9, "swing_dist": 3.4, "timeout_ms": 30000})
            log(f"CB3 run {n} cb3_sequence:", json.dumps(r)[:600])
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
    heal_tp(BX, 101, 0)
    log("CB3 RERUN COMPLETE winner=" + str(winner))

if __name__ == "__main__":
    main()
