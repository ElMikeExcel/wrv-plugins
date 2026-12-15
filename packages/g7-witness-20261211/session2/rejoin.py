#!/usr/bin/env python3
"""LF1 (JOIN+RESOURCE_PACK) and LF4 (QUIT+JOIN): the body must disconnect and
rejoin INSIDE the MARK window. Cycle: mark START -> kill body client (QUIT) ->
relaunch client (JOIN + resource pack) -> mark END. 3 runs each."""
import sys, os, time, subprocess, signal
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import socket, struct

def mark(pid, kind, n):
    # fresh RCON connection per mark — the shared long-lived socket in
    # driver.py went EOF mid-rejoin (LF1 run 1 END lost; window stays unclosed)
    s = socket.create_connection(("127.0.0.1", 25511), timeout=15)
    props = {}
    for line in open("/tmp/g7-server.properties"):
        if "=" in line:
            k, v = line.strip().split("=", 1); props[k] = v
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
    send(1, 3, props["rcon.password"]); read()
    send(2, 2, f"witness mark {kind} {pid} run {n}"); out = read(); s.close(); return out

LAUNCH = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/work-FO-DROP-1797013365723/launch_mirror.py")
WD = os.path.dirname(os.path.abspath(__file__))

props = {}
for line in open("/tmp/g7-server.properties"):
    if "=" in line:
        k, v = line.strip().split("=", 1); props[k] = v

def rcon_list():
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
    send(1, 3, props["rcon.password"]); read(); send(2, 2, "list"); out = read(); s.close(); return out

def players_online():
    try: return "§c1§6" in rcon_list()
    except Exception: return False

def kill_client():
    out = subprocess.run(["bash", "-c", "pkill -f 'fabric-loader-0.19.5-26.3' ; sleep 2; pgrep -f fabric-loader | wc -l"], capture_output=True, text=True)
    print("kill_client remaining:", out.stdout.strip(), flush=True)

def launch_client(tag):
    f = open(os.path.join(WD, f"client-rejoin-{tag}.log"), "wb")
    p = subprocess.Popen([sys.executable, LAUNCH], stdout=f, stderr=subprocess.STDOUT, start_new_session=True)
    print("launched client pid", p.pid, flush=True)

def wait_join(timeout_s=170):
    t0 = time.time()
    while time.time() - t0 < timeout_s:
        if players_online(): return True
        time.sleep(5)
    return False

def wait_leave(timeout_s=40):
    t0 = time.time()
    while time.time() - t0 < timeout_s:
        if not players_online(): return True
        time.sleep(3)
    return False

for pid in ("LF1", "LF4"):
    for n in (1, 2, 3):
        mark(pid, "START", n)
        kill_client()
        print(pid, n, "left:", wait_leave(), flush=True)
        launch_client(f"{pid}{n}")
        ok = wait_join()
        print(pid, n, "joined:", ok, flush=True)
        time.sleep(3)  # let RESOURCE_PACK lines land inside the window
        mark(pid, "END", n)
        print(f"DONE {pid} run {n}", flush=True)
print("REJOIN RUNS COMPLETE", flush=True)
