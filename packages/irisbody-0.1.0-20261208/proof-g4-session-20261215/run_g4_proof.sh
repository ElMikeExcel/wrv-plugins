#!/bin/sh
# run_g4_proof.sh - session reset plus the G4 proof, one unattended run.
#
# Required environment:
#   G4_SIDECAR_CMD     command that starts the IrisBody MCP sidecar on stdio
#   G4_LAUNCH_CMD      the G3 launch_body.py invocation that brings BodyProof into the world
#   G4_CLIENT_MATCH    pgrep -f pattern that matches the running BodyProof client
#   G4_BUILD           IrisBody build hash (e9a27508...)
#   G4_JAR             path of the IrisBody jar in the BodyProof client's mods folder
#   G4_RCON_PASSWORD   the staging server's RCON password (from the usual store)
# Optional: G4_RCON host:port (default from the plan, 127.0.0.1:25511),
#   or G4_FIFO + G4_SERVER_LOG for the console.fifo fallback
# Optional: G4_OUT (evidence folder), G4_JOIN_WAIT_S (default 180)
set -eu
HERE=$(cd "$(dirname "$0")" && pwd)
OUT=${G4_OUT:-$PWD/g4-evidence-$(date -u +%Y%m%dT%H%M%SZ)}
mkdir -p "$OUT"
say() { echo "[$(date -u +%H:%M:%S)] $*" | tee -a "$OUT/session.log"; }

# 1. Display. Xvfb :99 for the body client.
if [ ! -S /tmp/.X11-unix/X99 ]; then
    say "starting Xvfb :99"
    Xvfb :99 -screen 0 1280x720x24 >"$OUT/xvfb.log" 2>&1 &
    sleep 2
fi
[ -S /tmp/.X11-unix/X99 ] || { say "BLOCKER STAGE: Xvfb :99 did not start"; exit 2; }
export DISPLAY=:99

# 2. Body client. Reuse a running one; otherwise launch it the G3 way.
if pgrep -f "$G4_CLIENT_MATCH" >/dev/null 2>&1; then
    say "BodyProof client already running"
else
    say "launching BodyProof client"
    sh -c "$G4_LAUNCH_CMD" >"$OUT/client.log" 2>&1 &
fi

# 3. Wait for the body to be in the world (bounded; never an open-ended wait).
WAIT=${G4_JOIN_WAIT_S:-180}
t=0
while :; do
    if python3 -I "$HERE/g4_proof.py" probe-state --sidecar "$G4_SIDECAR_CMD" --out "$OUT/probe" \
         >"$OUT/probe.txt" 2>&1 && grep -q '"in_world": true' "$OUT/probe.txt"; then
        say "body in world"
        break
    fi
    t=$((t + 10))
    if [ "$t" -ge "$WAIT" ]; then
        say "BLOCKER STAGE: body not in world after ${WAIT}s (see probe.txt, client.log)"
        exit 2
    fi
    sleep 10
done

# 4. The proof. Staging, checks and all three legs happen inside the driver.
# RCON on the staging server is port 25511 (server.properties, Dec 11); the
# plan's "rcon" is the default. Set G4_RCON to reach it from another machine.
if [ -n "${G4_RCON:-}" ]; then
    CONSOLE="--rcon $G4_RCON"
elif [ -n "${G4_FIFO:-}" ]; then
    CONSOLE="--fifo $G4_FIFO --server-log $G4_SERVER_LOG"
else
    CONSOLE=""
fi
set +e
# shellcheck disable=SC2086
python3 -I "$HERE/g4_proof.py" run --sidecar "$G4_SIDECAR_CMD" --out "$OUT" \
    --build "$G4_BUILD" --jar "$G4_JAR" $CONSOLE
CODE=$?
set -e
say "driver exit $CODE (0 all proven, 1 a leg failed, 2 blocker, 3 refused)"
say "evidence: $OUT/legs.txt $OUT/summary.json $OUT/SEAL.txt"
exit $CODE
