# Jump-pulse (holdJump) fix — full evidence write-up

Task of record for this refresh: FO-DROP-1797034216810 (records/GitHub redeposit follow-on).
Origin fix task: FO-DROP-1797028447241 — IrisBody jump-pulse fix (DESK/BUILD), sealed Done.
Sibling closures: FO-DROP-1797034216808 (session proof of this jar — closed SUPERSEDED, no proof run; proof obligation carried forward by FO-DROP-1797034392363 against newer jar 95b4e417).

## The bug
In BodyCore `runCrit` and `runCb3` leg 2, the jump was a one-tick `kJump` pulse. The body client's `tickWork` posts every 50 ms via `mc.execute` and drains in bursts at low FPS, so a one-tick pulse could be lost before the game ever saw it — crit jumps and CB3 leg-2 jumps silently failed to fire.

## The fix (canonical source, sha256 4cb49d5a7cb5bc4d51a84df044cb48a6c6c6728a2ab3f4ff0aa6e248e0eae0c7)
Applied in `source/src/com/excelmc/irisbody/BodyCore.java` (canonical tree: ~/workspace/embodiment-design-20261208/body/mod/src/com/excelmc/irisbody/BodyCore.java), verified by diff against the pre-patch backup (BodyCore.java.bak-pre-jumpfix, held in the origin task's fleet work dir):
- New `Seq` field `long jumpHoldUntilMs` with explanatory comment (BodyCore.java lines 135–136).
- New private helper `boolean holdJump(Seq, LocalPlayer, long)` (lines 1046–1054): first call sets `kJump`, `jumped=true`, `jumpHoldUntilMs = now + 150`; holds `kJump` until leftGround is observed (`onGround` false) or the >=150 ms window elapses, then clears `kJump`.
- `runCrit` crit mode (lines 1090–1094): one-tick pulse replaced with `if (holdJump(q,p,now)) return;`
- `runCb3` leg 2 (lines 1148–1150): same replacement; the leg1->leg2 transition also resets `jumpHoldUntilMs = 0`.
- The patched BodyCore references `Sequence.java`, which was missing from this package and is now added (sha256 5cec846849844ef83eb5c9668b33e3d06ab3b44e61757a22c0727d2c0273d0e3, byte-identical to the canonical tree).

## Build of record for the fix
Jar sha256 7e38c3b96dd0002620c6a2e5b79da97050f54020a87a8c829a4bc885deed722d — built by FO-DROP-1797028447241 (attempt 2) from the patched source (build.sh's classpath lacked the Fabric lifecycle modules, so the build mirrored build.sh plus the client/.fabric/processedMods fabric-lifecycle-events-v1 and fabric-api-base jars; that build.sh gap was separately fixed and verified by FO-DROP-1797034216811).
Desk verify at build time (javap -c -p): `BodyCore$Seq` carries field `jumpHoldUntilMs:J`; `holdJump` present with `ldc2_w 150l`, kJump set/clear and leftGround logic; exactly 2 holdJump invoke sites — runCb3 (offset 387) and runCrit (offset 269).

## Jar supersession disclosure (why the packaged jar is not 7e38c3b9)
The 7e38c3b9 binary no longer exists anywhere: fleet rebuilds overwrite `body/build/IrisBody-0.1.0.jar` and `body/client/mods/IrisBody-0.1.0.jar` in place, and at 2026-12-12 01:46 UTC the G8 superset rebuild (FO-DROP-1797033353222) replaced both copies with sha256 e490f65835213c285a2c8f2721baeff8e4ff5a7b7424a32e5964eb8060869c19. No copy of 7e38c3b9 survives in the body tree, the records packages, or the origin task's work dir (which holds only the pre-patch source backup and its evidence).
- e490f658 is a superset build of the same canonical source tree and was verified (FO-DROP-1797033353222 PROGRESS, and re-verified by this refresh from the packaged jar itself) to contain `holdJump` and `jumpHoldUntilMs` in BodyCore.class — the fix is present in it.
- This package therefore deposits jar e490f658 as the current build carrying the fix, with 7e38c3b9 recorded above as the fix's build of record.
- After this refresh was staged, the canonical tree was rebuilt again from the same source via the fixed stock build.sh (FO-DROP-1797034216811), producing jar sha256 fd7fef1d6e5484698c082d241c507c363572b3f8b687aad1700d4e524b29c163 (holdJump-bearing, verified by strings on BodyCore.class). That rebuild post-dates this package refresh and does not change the fix's content; the next package refresh will pick it up.

## What this refresh changed in the package
- `source/src/com/excelmc/irisbody/BodyCore.java`: 85194e0b -> 4cb49d5a (the patched source of record).
- `source/src/com/excelmc/irisbody/Sequence.java`: ADDED (5cec8468), required by the patched BodyCore.
- `IrisBody-0.1.0.jar`: 63b08c0b -> e490f658 (see supersession disclosure).
- `JUMP-PULSE-FIX-EVIDENCE.md`: ADDED (this file).
- `REFRESH-20261211-JUMPFIX.md`: ADDED (refresh note).
- `FILE-LIST.txt` / `SHA256SUMS`: regenerated; `sha256sum -c SHA256SUMS` passes for every entry.

## Not done here
GitHub re-deposit of the refreshed package is NOT done by this refresh — it is filed as a follow-on drop for the Homebase native-git deposit lane (G3 precedent). No installs, no live-server changes, no session proof in this task.

## Addendum — jar 95b4e417 build of record (NX-NX-...-REBUILD-D, Dec 11, 2026)
Task of record for this addendum: NX-NX-FO-DROP-1797024807030-CB3PROOF-BUILD-IRISBODY-JUMP-PULSE-FIX-HOLD-KJUMP-UNTIL-LEFTGROUND-OR-150MS-REBUILD-D, successor of NX-FO-DROP-1797024807030-CB3PROOF-BUILD-IRISBODY-JUMP-PULSE-FIX-HOLD-KJUMP-UNTIL-LEFTGROUND-OR-150MS-REBUILD.
- That rebuild produced jar sha256 95b4e41738b4f17135408478f9d38ab2cc51bf65cc48089e85ad63eb31c94c10 from the same patched canonical source (BodyCore.java 4cb49d5a). Extracted-jar diff vs 7e38c3b9: CLASS BYTES IDENTICAL — the hash delta is jar container metadata only. javap: holdJump present, 2 invoke sites (runCb3 offset 387, runCrit offset 269), Seq.jumpHoldUntilMs:J present.
- Supersession: the 95b4e417 binary was likewise overwritten in place by later rebuilds (packaged jar is currently e490f658, canonical tree jar at this addendum is e21a48479287ea5454e25f8d474d0c9db65be8fe7f221b2c04e01c44e9311851, same source, holdJump verified in source lines 1046/1094/1150 and in the packaged jar's BodyCore.class strings). No 95b4e417 copy survives; it is recorded here as a build of record, with e490f658 deposited as the current fix-carrying jar.
- Correction to the section above: its claim that FILE-LIST.txt/SHA256SUMS were regenerated did not hold on disk (sums still listed the pre-refresh jar 63b08c0b and source 85194e0b, and the new files were unlisted). This addendum's refresh actually regenerates both lists; sha256sum -c passes for every entry (verified in this task's minimal evidence).
