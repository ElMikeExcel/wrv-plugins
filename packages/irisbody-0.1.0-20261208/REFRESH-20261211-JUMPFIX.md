# Records refresh — jump-pulse (holdJump) fix (Dec 11, 2026)

Task: FO-DROP-1797034216810 (records/GitHub redeposit follow-on of FO-DROP-1797028447241, the IrisBody jump-pulse fix).

What was refreshed in this package:
- `source/src/com/excelmc/irisbody/BodyCore.java` — replaced with the patched source of record (sha256 4cb49d5a7cb5bc4d51a84df044cb48a6c6c6728a2ab3f4ff0aa6e248e0eae0c7), carrying the holdJump fix: new `Seq.jumpHoldUntilMs` field, new `holdJump()` helper holding kJump until leftGround or >=150 ms, called from `runCrit` and `runCb3` leg 2 (leg1->2 transition resets the hold timer). Previously packaged source was stale at 85194e0b.
- `source/src/com/excelmc/irisbody/Sequence.java` — ADDED (sha256 5cec846849844ef83eb5c9668b33e3d06ab3b44e61757a22c0727d2c0273d0e3); the patched BodyCore references it and it was missing from the package.
- `IrisBody-0.1.0.jar` — replaced with sha256 e490f65835213c285a2c8f2721baeff8e4ff5a7b7424a32e5964eb8060869c19. Full disclosure: the fix's build of record, jar 7e38c3b96dd0002620c6a2e5b79da97050f54020a87a8c829a4bc885deed722d, was overwritten in place by the G8 superset rebuild e490f658 (2026-12-12 01:46 UTC) and no copy survives; e490f658 is a superset build of the same source and is verified to contain holdJump/jumpHoldUntilMs. Previously packaged jar was stale at 63b08c0b. (The canonical tree has since been rebuilt from the same source as fd7fef1d via the fixed build.sh — next refresh picks it up.)
- `JUMP-PULSE-FIX-EVIDENCE.md` — ADDED: the full evidence write-up for the fix (bug, patch, build of record, desk verify, supersession disclosure).
- `SHA256SUMS` and `FILE-LIST.txt` regenerated for the refreshed package; all entries verify.

GitHub re-deposit of the refreshed package is NOT done by this refresh — it is filed as a follow-on drop for the Homebase native-git deposit lane.
