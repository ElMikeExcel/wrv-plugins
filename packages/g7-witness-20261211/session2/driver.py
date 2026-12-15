#!/usr/bin/env python3
import sys, os, json, time, socket, struct
sys.path.insert(0, os.path.expanduser("~/workspace/embodiment-design-20261208/body/sidecar"))
import iris_body_mcp as body

def T(name, args=None):
    fn = body.TOOL_FUNCS[name]
    r = fn(args or {})
    txt = r["content"][0]["text"]
    try: return json.loads(txt)
    except Exception: return {"raw": txt}

# ---- RCON ----
props = {}
for line in open("/tmp/g7-server.properties"):
    if "=" in line:
        k, v = line.strip().split("=", 1); props[k] = v
class Rcon:
    def __init__(self):
        self.s = socket.create_connection(("127.0.0.1", 25511), timeout=15)
        self.i = 0
        self._send(3, props["rcon.password"])
        rid, _ = self._read()
        assert rid != -1, "rcon auth failed"
    def _send(self, typ, body_):
        self.i += 1
        b = body_.encode()
        pkt = struct.pack("<iii", len(b) + 10, self.i, typ) + b + b"\x00\x00"
        self.s.sendall(pkt); return self.i
    def _read(self):
        def recvn(n):
            d = b""
            while len(d) < n:
                c = self.s.recv(n - len(d))
                if not c: raise ConnectionError("rcon eof")
                d += c
            return d
        (ln,) = struct.unpack("<i", recvn(4))
        data = recvn(ln)
        rid, typ = struct.unpack("<ii", data[:8])
        return rid, data[8:-2].decode(errors="replace")
    def cmd(self, c):
        self._send(2, c)
        _, out = self._read()
        return out
rcon = Rcon()
def rc(c):
    out = rcon.cmd(c)
    return out
def mark(pid, kind, n):
    rc(f"witness mark {kind} {pid} run {n}")
def snap(kind, player="MikeExcel"):
    rc(f"witness snap {kind} {player}")

if __name__ == "__main__":
    print(T("take_control", {"controller": "g7-session"}))
    st = T("get_state", {"entity_radius": 16, "chat_lines": 5})
    print(json.dumps(st, indent=1)[:1500])
    print("RCON list:", rc("list"))

# ================= G7 probe runner =================
import threading
def chat(text): return body.authed("send_chat", {"command": text})
def respawn(): 
    try: return body.authed("respawn", {})
    except Exception as e: return {"err": str(e)}
def state(): return T("get_state", {"entity_radius": 20, "chat_lines": 3})

PX, PY, PZ = 0, 101, 0  # platform top y=100, stand y=101
def stage_world():
    rc("time set night"); rc("weather clear")
    rc(f"fill -12 100 -12 12 100 12 minecraft:stone")
    rc(f"fill -12 101 -12 12 112 12 minecraft:air")
    rc(f"fill -12 100 -12 12 100 12 minecraft:stone")
    # ladder wall east: support x=6, ladder x=5 facing east
    for y in range(101, 108):
        rc(f"setblock 6 {y} 5 minecraft:stone")
        rc(f"setblock 5 {y} 5 minecraft:ladder[facing=east]")
    # water pool west: basin x -9..-6, z 6..9, water y101-102, rim
    rc("fill -10 101 5 -5 103 10 minecraft:stone")
    rc("fill -9 101 6 -6 102 9 minecraft:water")
    rc("fill -9 103 6 -6 103 9 minecraft:air")
    # door in wall at x=-5..-5? wall along z=-8, door at (0,101,-8)
    rc("fill -3 101 -8 3 103 -8 minecraft:stone")
    rc("setblock 0 101 -8 minecraft:oak_door[facing=south,half=lower]")
    rc("setblock 0 102 -8 minecraft:oak_door[facing=south,half=upper]")
    # button block
    rc("setblock 3 101 -5 minecraft:stone")
    rc("setblock 3 102 -5 minecraft:stone_button[face=wall,facing=south]")
    # chest
    rc("setblock 2 101 -3 minecraft:chest[facing=south]")
    rc("item replace block 2 101 -3 container.0 with minecraft:apple 3")
    # gold block for look
    rc("setblock 3 102 -6 minecraft:gold_block")
    # dirt for hoe
    rc("setblock -3 101 -3 minecraft:dirt")
    # stone block for BK1 (reset per run)
    rc("gamemode survival MikeExcel")
    rc("effect give MikeExcel minecraft:saturation 2 20")
    give_all()

def give_all():
    rc("clear MikeExcel")
    for it in ["minecraft:iron_pickaxe","minecraft:iron_sword","minecraft:bow","minecraft:arrow 64","minecraft:shield","minecraft:bread 8","minecraft:iron_hoe","minecraft:name_tag","minecraft:stone_sword"]:
        rc(f"give MikeExcel {it}")

def heal_tp(x=PX, y=PY, z=PZ):
    rc(f"tp MikeExcel {x} {y} {z}")
    rc("effect give MikeExcel minecraft:saturation 1 20")
    rc("effect give MikeExcel minecraft:regeneration 3 255")
    time.sleep(0.3)

def summon(kind, x, y, z, name=None):
    nm = f',CustomName:\'{{"text":"{name}"}}\',CustomNameVisible:1b' if name else ""
    rc(f"summon minecraft:{kind} {x} {y} {z} {{PersistenceRequired:1b,ArmorItems:[{{}},{{}},{{}},{{id:\"minecraft:iron_helmet\",Count:1b}}]{nm}}}")
def kill_mobs():
    rc("kill @e[type=minecraft:zombie]"); rc("kill @e[type=minecraft:skeleton]"); rc("kill @e[type=minecraft:item]")

def look(x,y,z): T("look_at", {"x":x,"y":y,"z":z})

ACT = {}
def act(pid):
    f = ACT.get(pid)
    if f: f()

# --- probe actions (called inside mark segment) ---
def a_BK1():
    rc("setblock 1 101 0 minecraft:stone"); heal_tp(-1,101,0)
    T("equip", {"item": "iron_pickaxe"}); look(1.5,101.5,0.5)
    T("attack", {"mode":"hold"}); time.sleep(3.0); T("attack", {"mode":"release"}); T("stop", {})
ACT["BK1"]=a_BK1
def a_CB1():
    kill_mobs(); summon("zombie",3,101,2,"Target"); summon("zombie",3,101,-2); summon("zombie",4,101,0)
    heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    T("attack_entity", {"name":"Target","max_dist":8.0})
ACT["CB1"]=a_CB1
def a_CB2():
    kill_mobs(); summon("zombie",2,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    for i in range(5):
        T("attack_entity", {"name":"Target","max_dist":8.0}); time.sleep(0.75)
ACT["CB2"]=a_CB2
def a_CB4():
    kill_mobs(); heal_tp(0,101,0)
    T("equip", {"item":"shield"}); T("swap_hands", {})
    summon("skeleton",0,101,6); look(0.5,102,6.5)
    T("use", {"mode":"hold"}); time.sleep(4.0); T("use", {"mode":"release"})
    T("swap_hands", {})
ACT["CB4"]=a_CB4
def a_bow():
    heal_tp(0,101,0); T("equip", {"item":"bow"}); look(0.5,102,20.5)
    T("use", {"mode":"hold"}); time.sleep(1.2); T("use", {"mode":"release"})
ACT["CB5"]=a_bow; ACT["LK3"]=a_bow
def a_CH1():
    T("send_command", {"command":"me g7probe"})
    chat("g7 CH1 marker")
ACT["CH1"]=a_CH1
def a_chat():
    chat("g7 staged marker")
ACT["CH2"]=a_chat; ACT["NPC4"]=a_chat
def a_ENT1():
    kill_mobs(); summon("zombie",3,101,3); heal_tp(0,101,0); state(); snap("ENTITIES_SNAPSHOT")
ACT["ENT1"]=a_ENT1; ACT["VIS2"]=a_ENT1
def a_ENT2():
    kill_mobs(); summon("zombie",2,101,0); heal_tp(0,101,0)
    T("equip", {"item":"name_tag"}); look(2.5,101.8,0.5); T("use", {"mode":"once"})
ACT["ENT2"]=a_ENT2
def open_chest():
    heal_tp(2,101,-1); look(2.5,101.5,-2.5); T("use", {"mode":"once"}); time.sleep(0.6)
def a_GUI1(): open_chest(); T("close_screen", {})
ACT["GUI1"]=a_GUI1
def a_GUI2(): open_chest(); state(); T("close_screen", {})
ACT["GUI2"]=a_GUI2
def a_GUI3():
    open_chest(); T("click_slot", {"slot":0}); T("close_screen", {})
ACT["GUI3"]=a_GUI3
def a_GUI4():
    open_chest(); T("click_slot", {"slot":0}); T("close_screen", {}); open_chest(); T("close_screen", {})
ACT["GUI4"]=a_GUI4
def a_GUI5():
    rc("item replace block 2 101 -3 container.0 with minecraft:apple 3")
    open_chest(); T("click_slot", {"slot":0}); T("close_screen", {})
ACT["GUI5"]=a_GUI5
def a_GUI8(): open_chest(); T("close_screen", {})
ACT["GUI8"]=a_GUI8
def a_INV1(): heal_tp(); state(); snap("INVENTORY_SNAPSHOT")
ACT["INV1"]=a_INV1
def a_INV2():
    for s in range(9): T("select_hotbar", {"slot": s})
ACT["INV2"]=a_INV2
def a_INV3():
    T("select_hotbar", {"slot": 0}); T("equip", {"item":"iron_sword"})
ACT["INV3"]=a_INV3
def a_INV6():
    kill_mobs(); rc("summon minecraft:item 2 102 0 {Item:{id:\"minecraft:apple\",Count:1b}}")
    heal_tp(0,101,0); T("move_to", {"x":2.5,"z":0.5,"timeout_ms":8000})
ACT["INV6"]=a_INV6
def a_LF2():
    rc("tp MikeExcel 0 115 0"); time.sleep(2.5)
    rc("tp MikeExcel 0 160 0"); time.sleep(4.0)
    respawn(); time.sleep(1.0); heal_tp()
ACT["LF2"]=a_LF2
def a_LK1():
    heal_tp(0,101,-3); look(3.5,102.5,-5.5); time.sleep(0.4); snap("CROSSHAIR_BLOCK")
ACT["LK1"]=a_LK1
def a_LK2():
    kill_mobs(); summon("zombie",4,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    th = threading.Thread(target=lambda: T("combat_start", {"name":"Target","timeout_ms":5000,"max_swings":2}), daemon=True)
    th.start(); time.sleep(1.5); snap("TRACK_TICK"); th.join(timeout=8)
ACT["LK2"]=a_LK2
def a_MV1():
    heal_tp(-5,101,2); look(10.5,101.5,2.5)
    T("move", {"forward":True,"duration_ms":2000}); T("move", {"left":True,"duration_ms":1000})
    T("move", {"right":True,"duration_ms":1000}); T("move", {"back":True,"duration_ms":1000}); T("stop", {})
ACT["MV1"]=a_MV1
def a_MV2():
    heal_tp(-5,101,2); look(10.5,101.5,2.5)
    T("move", {"forward":True,"sprint":True,"duration_ms":2000})
    T("move", {"forward":True,"sprint":True,"jump":True,"duration_ms":600}); T("stop", {})
ACT["MV2"]=a_MV2
def a_MV3():
    heal_tp(); T("sneak_tap", {"taps":2,"tap_ms":120,"gap_ms":400,"hold_after_ms":0})
ACT["MV3"]=a_MV3
def a_MV4():
    heal_tp(3,101,5); look(6.5,103,5.5)
    T("move", {"forward":True,"jump":True,"duration_ms":2500}); T("stop", {})
ACT["MV4"]=a_MV4
def a_MV5():
    heal_tp(-7,103,7); look(-7.5,101,20.5)
    T("move", {"forward":True,"duration_ms":3000}); T("stop", {}); heal_tp()
ACT["MV5"]=a_MV5
def a_MV8():
    heal_tp(0,101,-4); look(0.5,101.5,-7.5); T("use", {"mode":"once"})
    T("move_to", {"x":0.5,"z":-11.5,"timeout_ms":10000})
ACT["MV8"]=a_MV8
def a_NPC1():
    kill_mobs(); summon("zombie",2,101,0); heal_tp(0,101,0)
    look(2.5,101.8,0.5); T("use", {"mode":"once"})
    T("sneak_tap", {"taps":1,"tap_ms":120})
    T("use", {"mode":"once"})
ACT["NPC1"]=a_NPC1
def a_NPC2(): T("sneak_tap", {"taps":1,"tap_ms":120,"gap_ms":150})
ACT["NPC2"]=a_NPC2
def a_ST1(): heal_tp(); state(); snap("STATE_SNAPSHOT")
ACT["ST1"]=a_ST1
def a_TM1():
    heal_tp(2,101,-1); look(2.5,101.5,-2.5)
    T("use", {"mode":"hold"}); time.sleep(0.4); snap("USE_HOLD"); time.sleep(0.3); T("use", {"mode":"release"}); T("close_screen", {})
ACT["TM1"]=a_TM1
def a_TM2():
    heal_tp(2,101,-4); look(3.5,102.5,-4.5)
    T("move", {"sneak":True}); time.sleep(0.3); T("use", {"mode":"once"}); time.sleep(0.3); T("stop", {})
ACT["TM2"]=a_TM2
def a_TM3():
    kill_mobs(); summon("zombie",3,101,0,"Target"); heal_tp(0,101,0); T("equip", {"item":"iron_sword"})
    T("combat_start", {"name":"Target","timeout_ms":6000,"max_swings":3})
ACT["TM3"]=a_TM3
def a_TM4():
    heal_tp(); T("move", {"forward":True})
    T("release_control", {}); time.sleep(1.5); snap("ALL_KEYS_UP")
    T("take_control", {"controller":"g7-session"})
ACT["TM4"]=a_TM4
def a_US1():
    heal_tp(2,101,-4); look(3.5,102.5,-4.5); T("use", {"mode":"once"})
ACT["US1"]=a_US1
def a_US2():
    rc("effect give MikeExcel minecraft:hunger 3 255"); time.sleep(3.5); rc("effect clear MikeExcel minecraft:hunger")
    T("equip", {"item":"bread"}); T("use", {"mode":"hold"}); time.sleep(2.5); T("use", {"mode":"release"})
ACT["US2"]=a_US2
def a_US3():
    rc("setblock -3 101 -3 minecraft:dirt"); heal_tp(-3,101,-1)
    T("equip", {"item":"iron_hoe"}); look(-2.5,101.5,-2.5); T("use", {"mode":"once"})
ACT["US3"]=a_US3
def a_VIS1(): heal_tp(); T("get_frame", {"age_ms":0}); snap("FRAME_REQUEST")
ACT["VIS1"]=a_VIS1
def a_VIS7():
    rc("tp MikeExcel 0 108 0"); time.sleep(1.8); heal_tp()
    T("get_frame", {"age_ms":0}); snap("FRAME_REQUEST")
ACT["VIS7"]=a_VIS7

ORDER = ["ST1","INV1","ENT1","VIS2","LK1","VIS1","CH2","NPC4","CH1","MV1","MV2","MV3","INV2","INV3","BK1","US1","TM2","GUI1","GUI2","GUI3","GUI4","GUI5","GUI8","CB1","CB2","TM3","ENT2","NPC1","NPC2","INV6","MV4","MV5","MV8","US3","CB5","LK3","LK2","TM1","US2","CB4","VIS7","LF2","TM4"]

def run_all():
    print(T("take_control", {"controller":"g7-session"}), flush=True)
    stage_world()
    rc("deop MikeExcel")
    print("staged + deopped", flush=True)
    for pid in ORDER:
        for n in (1,2,3):
            try:
                mark(pid, "START", n)
                ACT[pid]()
                mark(pid, "END", n)
                print(f"DONE {pid} run {n}", flush=True)
            except Exception as e:
                print(f"ERR {pid} run {n}: {e}", flush=True)
                try: mark(pid, "END", n)
                except Exception: pass
                try: T("stop", {}); T("close_screen", {})
                except Exception: pass
    print("ALL RUNS COMPLETE", flush=True)

if __name__ == "__main__" and len(sys.argv) > 1 and sys.argv[1] == "run":
    run_all()
