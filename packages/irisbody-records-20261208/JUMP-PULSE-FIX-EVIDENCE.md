# JUMP-PULSE-FIX-EVIDENCE — IrisBody holdJump fix (FO-DROP-1797028447241)

Task of record: FO-DROP-1797028447241. Records refresh: FO-DROP-1797034216810 Stages 3-4, executed by FINISH pass FO-DROP-1797052115764 per DUET-VERDICT-FO-DROP-1797034216810.md (FINISH).

## Problem
In BodyCore runCrit and runCb3 leg2, the jump was a one-tick kJump pulse, lost on the low-FPS body client (tickWork posts every 50ms via mc.execute and drains in bursts), so crit/CB3 jumps silently failed.

## Patch (canonical BodyCore.java sha256 4cb49d5a7cb5bc4d51a84df044cb48a6c6c6728a2ab3f4ff0aa6e248e0eae0c7)
- New Seq field `long jumpHoldUntilMs` (line 136) with explanatory comment (line 135).
- New `private boolean holdJump(Seq, LocalPlayer, long)` (line 1046): first call sets kJump, jumped=true, jumpHoldUntilMs=now+150; holds kJump until leftGround observed (onGround false) or the >=150ms window elapses (line 1054), then clears kJump.
- Call site 1 — runCb3 leg2 (line 1094): `if (holdJump(q, p, now)) return;` replacing the one-tick pulse; leg1->leg2 transition (line 1090) also resets jumpHoldUntilMs=0.
- Call site 2 — runCrit crit mode (line 1150): same replacement (comment line 1148).

## Verification (from FO-DROP-1797028447241 minimal evidence, desk verify on build of record 7e38c3b9)
javap -c -p on the built jar: BodyCore$Seq has field jumpHoldUntilMs:J; holdJump method present with ldc2_w 150l, kJump set/clear, leftGround logic; exactly 2 holdJump invoke sites — one in runCb3 (offset 387) and one in runCrit (offset 269). Build: javac --release 21 clean (build.sh plus Fabric lifecycle/api-base jars on classpath, mirroring build.sh).

## Refresh-time re-verification (FO-DROP-1797052115764)
Packaged jar at refresh time sha256 c8794bd980086275f797f3ba802586a96be1309853deedb856e4c7fd0a8f57f2: unpacked and strings-verified — BodyCore.class contains holdJump and jumpHoldUntilMs, plus sequence_start and swap_hands; jar carries Sequence.class / Sequence$Step / Sequence$Body. Verified superset of 7e38c3b9.
