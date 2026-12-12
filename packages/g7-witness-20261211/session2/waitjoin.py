import socket,struct,time,sys
props={}
for line in open("/tmp/g7-server.properties"):
    if "=" in line:
        k,v=line.strip().split("=",1); props[k]=v
def rcon():
    s=socket.create_connection(("127.0.0.1",25511),timeout=15)
    def send(i,t,b):
        bb=b.encode(); s.sendall(struct.pack("<iii",len(bb)+10,i,t)+bb+b"\x00\x00")
    def read():
        def rn(n):
            d=b""
            while len(d)<n:
                c=s.recv(n-len(d))
                if not c: raise ConnectionError("eof")
                d+=c
            return d
        (ln,)=struct.unpack("<i",rn(4)); data=rn(ln); return data[8:-2].decode(errors="replace")
    send(1,3,props["rcon.password"]); read(); send(2,2,"list"); out=read(); s.close(); return out
for i in range(30):
    try:
        out=rcon()
        if "§c1§6" in out: print("JOINED at", i); sys.exit(0)
    except Exception as e: print(i,"err",e,flush=True)
    time.sleep(5)
print("NOT JOINED"); sys.exit(1)
