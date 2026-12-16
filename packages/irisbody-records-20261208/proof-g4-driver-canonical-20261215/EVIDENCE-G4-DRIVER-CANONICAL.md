# Evidence — adopted canonical G4 driver (Dec 15, 2026)

Task: FO-DROP-1797376958568
Title: Deposit the adopted canonical G4 driver (ea47944c, Duet d6aa patch + player-synonym one-line fix) plus g4_proof-yawsync.diff into IrisBody records on branch record/irisbody-records

## What is deposited here

- `g4_proof.py` — sha256 ea47944c6c75ce7ee8a406477f99fa32817644aa1817be967ee3db31199d6a69, 65080 bytes.
  This is the ADOPTED canonical G4 proof driver. Lineage:
  - Base landed driver 85d4cf32ed074cb2cb83e7873ffc3574d21bf92342607ab72ec4a997c02a51f9 (Count: re.IGNORECASE fix, line 354).
  - Duet patch d6aa627febc81eb58bfaf71901cede811c172b968345feaecc6b026a2c60ac16 (`g4_proof-patched.py` in the Duet conference folder) — folds in the place_block yaw-sync fix described in `g4_proof-yawsync.diff`.
  - One-line player-synonym fix on top of d6aa, line 742: `facing_param_means` accepts `"player"` as a synonym for `"body"`:
    `return f if self.plan.get("facing_param_means", "block") in ("body", "player") else OPPOSITE[f]`
    (d6aa had only `== "body"`). Verified by direct diff of the ea47944c file against the d6aa patched file in this run: that line is the ONLY difference.
  - py_compile OK on the deposited copy in this run.
  - Canonical copies before this deposit (verified in this run, both byte-identical, 65080 B):
    - `~/workspace/proactivity/g4-driver-v2-20261215/g4_proof.py`
    - `~/workspace/irisbody-records-deposit-20261209/irisbody-records-20261208/proof-g4/g4_proof.py`
- `g4_proof-yawsync.diff` — sha256 86e830bde2d9357a0d4d9162d5e9ca2c703c7d4b5799e2c0e44c215c83f28bba. The yaw-sync diff whose content the Duet d6aa patch implements.
- `SHA256SUMS-duet.txt` — sha256 c127c2e905ed8e00df791adff477f540275c03969da8277103d02eb0addab676. Duet's own sums file from `~/workspace/duet-conference-20261215-g4-driver-count-fix/`; it records g4_proof.py = d6aa627f… (the patched file before the one-line synonym fix) and g4_proof-yawsync.diff = 86e830bd…, matching the diff deposited here.

## Notes

- REPLY2.md from the Duet conference was absent (per origin evidence); nothing else was owed from that folder for this deposit.
- This deposit does NOT replace the earlier proof driver copy in `proof-g4-session-20261215/g4_proof.py` (85d4cf32, the driver that ran the 5/5 passing proof); the canonical adopted driver is deposited alongside it as the current source of truth going forward.
- Records branch: record/irisbody-records (package branch record/irisbody-records-20261208, PR #381, open draft, never merged).
