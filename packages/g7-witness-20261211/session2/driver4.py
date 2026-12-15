#!/usr/bin/env python3
"""Round 4 — final targeted fixes: MV2 settle sleep (move durations don't block),
NPC1 settle after 2nd use, US3 place against dirt side, MV5 big pool,
US2 hunger poll, LF2 fresh-connection effect clear + verify damage,
CB2 extra runs (was 2/6, needs 1 more pass)."""
import sys, os, time, json, socket, struct
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import driver as G
import driver2 as D2
import driver3 as D3
from driver import T, mark, heal_tp, kill_mobs, look, state
rc = D2.rc; raw = D2._rc_raw
ACT = G.ACT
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

def a_MV2():
    heal_tp(-5,101,2); look(10.5,101.5,2.5)
    T("move", {"forward":True,"sprint":True,"duration_ms":2000})
    T("move", {"forward":True,"sprint":True,"jump":True,"duration_ms":600})
    T("stop", {}); time.sleep(1.8)
ACT["MV2"]=a_MV2

def a_NPC1():
    D3.clear_lane(); D3.tank(3,101,0); heal_tp(1,101,0)
    look(3.5,101.8,0.5); time.sleep(0.3); T("use", {"mode":"once"}); time.sleep(0.6)
    T("sneak_tap", {"taps":1,"tap_ms":120}); time.sleep(0.4)
    T("use", {"mode":"once"}); time.sleep(0.8)
ACT["NPC1"]=a_NPC1

def a_US3():
    rc("setblock -3 101 -3 minecraft:dirt"); rc("give MikeExcel minecraft:dirt 3")
    heal_tp(-3,101,-1); T("equip", {"item":"iron_hoe"}); look(-2.5,101.5,-2.5)
    T("use", {"mode":"once"}); time.sleep(0.5)
    T("equip", {"item":"dirt"}); look(-2.5,101.5,-2.5); T("use", {"mode":"once"}); time.sleep(0.6)
ACT["US3"]=a_US3

def a_MV5():
    rc("fill -26 100 19 -9 100 25 minecraft:stone")
    rc("fill -25 101 20 -10 102 24 minecraft:water")
    rc("tp MikeExcel -24 102 22"); time.sleep(1.2)
    look(-10.5,100.5,22.5); T("move", {"forward":True,"duration_ms":3500})
    look(-24.5,100.5,22.5); T("move", {"forward":True,"duration_ms":3500})
    T("stop", {}); heal_tp()
ACT["MV5"]=a_MV5

def a_US2():
    fresh("effect clear MikeExcel minecraft:saturation")
    fresh("effect give MikeExcel minecraft:hunger 12 255")
    t0=time.time()
    while time.time()-t0 < 13:
        st=state()
        if (st.get("hunger") or 20) < 19: break
        time.sleep(0.7)
    log("US2 hunger now:", state().get("hunger"))
    fresh("effect clear MikeExcel minecraft:hunger")
    T("equip", {"item":"bread"}); T("use", {"mode":"hold"}); time.sleep(3.0); T("use", {"mode":"release"}); time.sleep(0.5)
    D2.armor()
ACT["US2"]=a_US2

def a_LF2():
    print("clear:", fresh("effect clear MikeExcel minecraft:resistance"), flush=True)
    rc("tp MikeExcel 0 115 0"); time.sleep(2.5)
    st=state(); log("LF2 health after fall1:", st.get("health"))
    rc("tp MikeExcel 0 170 0"); time.sleep(4.5)
    G.chat("/giveup"); time.sleep(1.5)
    try: T("respawn", {})
    except Exception as e: log("LF2 respawn:", e)
    time.sleep(1.0); heal_tp(); D2.armor()
ACT["LF2"]=a_LF2

ACT["CB2"]=D3.ACT["CB2"]

ORDER=["CB2","MV2","NPC1","US3","MV5","US2","LF2"]
def main():
    only = sys.argv[1:] or ORDER
    print(T("take_control", {"controller":"g7-session"}), flush=True)
    try: T("respawn", {})
    except Exception: pass
    time.sleep(1.5); D2.armor(); G.stage_world(); raw("deop MikeExcel"); heal_tp(0,101,0)
    for pid in only:
        for n in (1,2,3):
            try:
                D2.guard(); mark(pid, "START", n); ACT[pid](); mark(pid, "END", n)
                log(f"DONE {pid} run {n}")
            except Exception as e:
                log(f"ERR {pid} run {n}: {e}")
                try: mark(pid, "END", n)
                except Exception: pass
                try: T("stop", {}); T("close_screen", {})
                except Exception: pass
            time.sleep(0.3)
    log("ROUND4 COMPLETE")
if __name__ == "__main__":
    main()
