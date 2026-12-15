#!/usr/bin/env python3
"""Canonical-kit G8 checklist runner for FO-DROP-1797031125567.
Harness role (kit's g8_harness.py was never delivered): RCON setup/reset +
witness MARKs around each g8_driver.py chain-mode run, in plan order
MV3, NPC2, CB3 x3 each. Judging is proof_check.py afterwards.
"""
import importlib.util, json, os, subprocess, sys, time

FLEET = os.path.expanduser("~/workspace/goals/family-minecraft-server-build/hidden_files/fleet")
PRED = os.path.join(FLEET, "work-FO-DROP-1797013365723")
KIT = os.path.join(FLEET, "work-FO-DROP-1797026133736", "kit-canonical")
ME = os.path.join(FLEET, "work-FO-DROP-1797031125567")
sys.path.insert(0, PRED)
os.chdir(PRED)
spec = importlib.util.spec_from_file_location("g8pred_driver", os.path.join(PRED, "driver.py"))
G = importlib.util.module_from_spec(spec); spec.loader.exec_module(G)
rc, mark, T = G.rc, G.mark, G.T

sys.path.insert(0, os.path.join(KIT, "driver"))
import g8_driver as GD

PLAYER = "MikeExcel"
MODE = os.environ.get("G8_MODE", "chain")
SITE = "0,101,0"
NPC = "2.5,101,0.5"

def log(*a): print(*a, flush=True)

def filled_cmds(cmds, plan_name):
    env = GD.parse_vars(PLAYER, site=SITE, npc=NPC)
    return GD.fill(cmds, env)

def run_plan(probe, extra_pre=None):
    plan = json.load(open(os.path.join(KIT, "plans", f"{probe}.plan.json")))
    for n in (1, 2, 3):
        if n == 1 and plan.get("setup_console_once"):
            for c in filled_cmds(plan["setup_console_once"], probe):
                log("setup:", c, "->", rc(c)[:80])
            time.sleep(0.5)
        # pre-run body hygiene via sidecar (before g8_driver takes control)
        try: T("close_screen", {})
        except Exception: pass
        try: T("stop", {})
        except Exception: pass
        if extra_pre: extra_pre(n)
        for c in filled_cmds(plan.get("reset_console_each_run", []), probe):
            log("reset:", c, "->", rc(c)[:80])
        time.sleep(plan.get("settle_ms", 1500) / 1000.0)
        mark(probe, "START", n)
        cmd = [sys.executable, os.path.join(KIT, "driver", "g8_driver.py"), "run",
               "--plan", os.path.join(KIT, "plans", f"{probe}.plan.json"),
               "--player", PLAYER, "--site", SITE, "--npc", NPC,
               "--mode", MODE, "--send-log", os.path.join(ME, f"sendlog-{probe}.jsonl")]
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=180)
        log(f"{probe} run {n} driver rc={r.returncode}")
        log((r.stdout or "")[-600:])
        if r.returncode != 0: log("STDERR:", (r.stderr or "")[-600:])
        time.sleep(0.4)  # let final OFF/state events land in the witness before END
        mark(probe, "END", n)
        time.sleep(0.4)
    try: T("close_screen", {})
    except Exception: pass

def sanitize():
    rc("time set day"); rc("weather clear")
    for m in ("zombie","husk","skeleton","creeper","spider","drowned"):
        rc(f"kill @e[type=minecraft:{m},distance=..40]")

def npc_pre(n):
    sanitize()
    rc("fill 0 100 -2 5 100 4 minecraft:stone")  # re-lay floor MV3 setup cleared under the NPC spot
    rc("kill @e[type=minecraft:villager,distance=..30]")
    rc("summon minecraft:villager 2 101 0 {PersistenceRequired:1b,NoAI:1b,PersistenceRequired:1b,Silent:1b}")
    time.sleep(0.3)

if __name__ == "__main__":
    which = sys.argv[1] if len(sys.argv) > 1 else "all"
    print(T("take_control", {"controller": "g8-canonical"}), flush=True)
    st = T("get_state", {"entity_radius": 8, "chat_lines": 3})
    log("body state:", st.get("in_world"), st.get("pos"), "health", st.get("health"))
    rc("deop MikeExcel")
    sanitize()
    if which in ("all", "MV3"): run_plan("MV3")
    if which in ("all", "NPC2"): run_plan("NPC2", extra_pre=npc_pre)
    if which in ("all", "CB3"): run_plan("CB3")
    log("RUN_G8 DONE", which)
