# Sequence build record — G8 session (FO-DROP-1797031125567, Dec 11, 2026)

Deposited by FO-DROP-1797032823719 from the origin session's evidence-record.md
and the live body source tree at deposit time.

## What was built
Sequence tool per kit-canonical body/INTEGRATION.md, applied to
~/workspace/embodiment-design-20261208/body (pre-build jar backed up in the
origin work dir build-backup/, sha256
2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9):

- Sequence.java added verbatim from the kit to mod/src/com/excelmc/irisbody/
  (sha256 5cec846849844ef83eb5c9668b33e3d06ab3b44e61757a22c0727d2c0273d0e3).
- BodyCore.java: gseq fields (ids from 900001), busy guard, run_sequence case,
  sequence_status/sequence_cancel canonical-first routing, startSequence,
  SeqBody adapter, stopAll + dead-man integration, onClientTickStart.
- IrisBodyMod.java: ClientTickEvents.START_CLIENT_TICK hook registered.
- fabric.mod.json: depends += "fabric-lifecycle-events-v1": "*".
- Compiled clean (javac --release 21) against the real 26.3 client jar +
  Fabric lifecycle module jar. New jar at origin-session time:
  IrisBody-0.1.0.jar sha256
  64cff3fc2cceedb975292b720e9f7a80637761a40e47d8c1623530293ff895a6,
  deployed to body/client/mods/.
- Acceptance 3 PASS: run_sequence sneak on/off with delay 2 -> witness
  SNEAK_ON tick=26141, SNEAK_OFF tick=26144 (3 ticks apart, within ±1).

## Deposit contents (this folder)
- sequence-build.diff — unified diff, build-backup/ -> patched/, for
  BodyCore.java, IrisBodyMod.java, fabric.mod.json, plus Sequence.java as a
  new file (514 lines).
- patched/ — the four patched source files as found on disk at deposit time.
- build-backup/ — the three pre-build source files from the origin session's
  build-backup/ (the pre-sequence jar itself stays in the origin work dir).

## Honest deposit-time notes
- fabric.mod.json diff is exactly the one-line depends addition, and
  IrisBodyMod.java diff is exactly the ClientTickEvents import + registration
  — both match the origin evidence verbatim.
- BodyCore.java diff (141 diff lines) is the Sequence integration PLUS one
  extra hunk present in the current source but not in build-backup: the
  jump-pulse timed-HOLD fix (comment header cites FO-DROP-1797028447241,
  Dec 11, 2026). It is included in the diff as-found; it is not part of the
  Sequence build proper.
- The origin session's built jar (sha256 64cff3fc…) is NOT on disk at deposit
  time: the body jar was rebuilt by a later lane (current build/ and
  client/mods/ jar sha256
  95b4e41738b4f17135408478f9d38ab2cc51bf65cc48089e85ad63eb31c94c10,
  built Dec 12 00:12 CT). The 64cff3fc hash stands as the origin session's
  proven build per its evidence record; this deposit preserves the source
  record, not that jar binary.
