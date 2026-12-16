# Refresh 2026-12-15 — Adopted canonical G4 driver (ea47944c) + yawsync diff

Adds to proof-g4/: the adopted canonical G4 driver g4_proof.py (sha256 ea47944c6c75ce7ee8a406477f99fa32817644aa1817be967ee3db31199d6a69, 65,080 B, selftest 35/35 on the real g4_plan.json), Duet's yawsync diff g4_proof-yawsync.diff (sha256 86e830bde2d9357a0d4d9162d5e9ca2c703c7d4b5799e2c0e44c215c83f28bba), Duet's SHA256SUMS-duet.txt (sha256 c127c2e905ed8e00df791adff477f540275c03969da8277103d02eb0addab676), and the predecessor minimal evidence minimal-evidence-FO-DROP-1797375225279.md.

Lineage: Duet patched driver d6aa627f (Count fix + yawsync) scored 31/35 because body_facing accepted only facing_param_means=="body" while the real plan uses "player". Canonical ea47944c = d6aa + that one-line fix (accept "body" or "player"), scoring 35/35 including the Rotation-reply yaw parse (first bracket number) and the unreadable-yaw yaw-stale failsafe. Both canonical copies on disk (fleet DUET-REWORK-G4 work dir and ~/workspace/proactivity/g4-driver-v2-20261215/) carry ea47944c, with the prior 85d4cf32 driver preserved alongside as g4_proof.py.orig-85d4cf32.

Note: REPLY2.md cited in the originating task does not exist on disk; the on-disk Duet evidence deposited here is SHA256SUMS-duet.txt + g4_proof-yawsync.diff, per the follow-on drop.
