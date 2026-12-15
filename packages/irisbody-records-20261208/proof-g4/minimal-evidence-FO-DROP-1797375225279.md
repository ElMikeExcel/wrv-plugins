# Minimal evidence — FO-DROP-1797375225279
Task: Adopt Duet's patched G4 driver as canonical (patched file ~/workspace/duet-conference-20261215-g4-driver-count-fix/g4_proof-patched.py, 65,068 B, sha256 d6aa627febc81eb58bfaf71901cede811c172b968345feaecc6b026a2c60ac16, verified).
Already-applied found on inspect (attempt 3): attempt 2 had already replaced both canonical copies at 23:09 with backups g4_proof.py.orig-85d4cf32 preserved in both dirs. No blind re-apply done.
Canonical copies (both sha256 ea47944c6c75ce7ee8a406477f99fa32817644aa1817be967ee3db31199d6a69, 65,080 B):
- fleet/work-NX-FO-DROP-1797015474987-DUET-REWORK-G4/g4_proof.py
- ~/workspace/proactivity/g4-driver-v2-20261215/g4_proof.py
ea479 = Duet d6aa patch + ONE line: body_facing accepts facing_param_means in ("body","player") instead of =="body" only. Required: the real g4_plan.json uses "player".
Checks (attempt 3, real plan copied alongside, python3 g4_proof.py selftest):
- Duet literal d6aa: 31 of 35 passed; 4 FAILs all yaw legs (stale in-call look, slow yaw sync, yaw never syncs, unreadable yaw) because body_facing flipped wrong for "player".
- Canonical ea479: 35 of 35 passed, including Rotation-reply yaw parse (first bracket number) and unreadable-yaw yaw-stale failsafe.
Gap noted: REPLY2.md cited as evidence in the task does not exist on disk; on-disk Duet evidence is SHA256SUMS-duet.txt (d6aa listed as g4_proof.py) + g4_proof-yawsync.diff (86e830bd...).
Paperwork still owed: deposit patched file + diff into IrisBody records (branch record/irisbody-records-20261208 / PR #381) via Homebase git — filed as follow-on drop.
