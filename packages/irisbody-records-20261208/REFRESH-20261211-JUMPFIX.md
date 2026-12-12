# REFRESH-20261211-JUMPFIX — IrisBody records package refresh for the jump-pulse fix

Executed by FINISH pass FO-DROP-1797052115764 (origin FO-DROP-1797034216810 Stages 3-4), per DUET-VERDICT-FO-DROP-1797034216810.md.

## What changed in the package
- source/src/com/excelmc/irisbody/BodyCore.java -> canonical sha256 4cb49d5a7cb5bc4d51a84df044cb48a6c6c6728a2ab3f4ff0aa6e248e0eae0c7 (was stale 3032d0f8d886ec7028e65c97d1b1735f960b0167bfbe5ec6158621001048e4c4).
- source/src/com/excelmc/irisbody/Sequence.java ADDED — sha256 5cec846849844ef83eb5c9668b33e3d06ab3b44e61757a22c0727d2c0273d0e3. The patched BodyCore references Sequence; the package previously had no Sequence.java.
- IrisBody-0.1.0.jar -> jar current at refresh time, sha256 c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2 (was stale 2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9, the pre-jumpfix G7-era build).
- Added JUMP-PULSE-FIX-EVIDENCE.md (full write-up) and this REFRESH-20261211-JUMPFIX.md.
- FILE-LIST.txt and SHA256SUMS regenerated; verified with sha256sum -c.

## Full jar chain disclosure (do NOT claim the packaged jar is 7e38c3b9)
- 7e38c3b96dd0002620c6a2e5b79da97050f54020a87a8c829a4bc885deed722d — the build OF RECORD for the jump-pulse fix (FO-DROP-1797028447241). Its binary no longer exists: it was overwritten by superset rebuilds.
- e490f658 — G8 superset rebuild (FO-DROP-1797033353222) that overwrote 7e38c3b9 in build/ and client/mods/ at 2026-12-12 01:46 UTC; strings-verified to contain holdJump.
- c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2 — current canonical build jar at this refresh (mtime 2026-12-12 03:05 UTC); unpacked and strings-verified at refresh time to contain holdJump AND jumpHoldUntilMs, plus sequence_start and swap_hands, and to carry Sequence.class / Sequence$Step / Sequence$Body. A verified superset of 7e38c3b9, not a regression.
Chain: 7e38c3b9 (jump-fix build of record) -> e490f658 (G8 superset) -> c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2 (current).
