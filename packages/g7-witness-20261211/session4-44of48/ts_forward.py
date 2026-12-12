#!/usr/bin/env python3
"""Local TCP forwarder: 127.0.0.1:25566 -> tailscale proxy CONNECT -> 100.72.156.1:25566 (mirror)."""
import os, socket, threading, sys
PROXY = os.environ["HTTPS_PROXY"].rsplit(":",1)[0].replace("http://","")  # user:pass@host
# parse proxy url properly
from urllib.parse import urlparse
u = urlparse(os.environ["HTTPS_PROXY"])
PHOST, PPORT = u.hostname, 3130
AUTH = ""
if u.username:
    import base64
    AUTH = "Proxy-Authorization: Basic " + base64.b64encode(f"{u.username}:{u.password}".encode()).decode() + "\r\n"
DEST = os.environ.get("FWD_DEST","100.72.156.1:25566")
def pump(a,b):
    try:
        while True:
            d = a.recv(65536)
            if not d: break
            b.sendall(d)
    except Exception: pass
    try: b.shutdown(socket.SHUT_WR)
    except Exception: pass
def handle(c):
    try:
        p = socket.create_connection((PHOST, PPORT), timeout=30)
        req = f"CONNECT {DEST} HTTP/1.1\r\nHost: {DEST}\r\n{AUTH}\r\n"
        p.sendall(req.encode())
        buf = b""
        while b"\r\n\r\n" not in buf:
            chunk = p.recv(4096)
            if not chunk: raise ConnectionError("proxy closed")
            buf += chunk
        head, _, rest = buf.partition(b"\r\n\r\n")
        if b" 200" not in head.split(b"\r\n")[0]:
            print("CONNECT failed:", head[:200], flush=True); c.close(); p.close(); return
        if rest: c.sendall(rest)
        threading.Thread(target=pump, args=(p,c), daemon=True).start()
        pump(c,p)
    except Exception as e:
        print("forward err:", e, flush=True)
    finally:
        try: c.close()
        except Exception: pass
srv = socket.socket(); srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
srv.bind(("127.0.0.1", int(os.environ.get("FWD_PORT","25566")))); srv.listen(5)
print("forwarder listening 127.0.0.1:25566 ->", DEST, "via", PHOST, PPORT, flush=True)
while True:
    c,_ = srv.accept()
    threading.Thread(target=handle, args=(c,), daemon=True).start()
