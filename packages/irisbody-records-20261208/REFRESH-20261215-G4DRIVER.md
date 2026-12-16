# Refresh — adopted canonical G4 driver (Dec 15, 2026)

Task: FO-DROP-1797376958568

## What this refresh does

- Adds `proof-g4-driver-canonical-20261215/` to the IrisBody records package:
  - `g4_proof.py` — the adopted canonical G4 driver, sha256 ea47944c6c75ce7ee8a406477f99fa32817644aa1817be967ee3db31199d6a69 (Duet d6aa patch + player-synonym one-line fix, line 742).
  - `g4_proof-yawsync.diff` — sha256 86e830bde2d9357a0d4d9162d5e9ca2c703c7d4b5799e2c0e44c215c83f28bba.
  - `SHA256SUMS-duet.txt` — Duet's sums file for the patch set.
  - `EVIDENCE-G4-DRIVER-CANONICAL.md` — full lineage and verification notes.
- SHA256SUMS + FILE-LIST regenerated and verified after this refresh.
- The earlier session-proof driver copy (`proof-g4-session-20261215/g4_proof.py`, 85d4cf32) is unchanged; it is the driver that ran the 5/5 passing G4 proof.
