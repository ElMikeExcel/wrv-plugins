# RECEIPTS - ExcelEMFixes v46 (gear-sets auto-register + sweep-reply fix)

All live pulls Dec 1, 2026, 23:40 UTC (5:40 PM CT) via the
bridge router (bridge status: all 5 transports up; chisel
served the copy legs; no fallback used). Mirror proof ran
Dec 1, 2026, 23:51-23:59 UTC on the PC mirror refreshed
from snapshot-12012026.1638 (Dec 1, 2026, 4:38 PM CT).

## Live-premise receipts (G1)

- Live jar claim: plugins/ExcelEMFixes-v45.jar is the sole
  live ExcelEMFixes jar, 898,461 B / SHA-256
  77c5b8b402a25e9e70d2bcbe44bab1324de42810a47bd5d9e172e841b28369aa
  - receipt: packet-v46/live-pull/ExcelEMFixes-v45-LIVE.jar
  (bridge copy from pc:D:/muse-servers/wrv/plugins/
  ExcelEMFixes-v45.jar, pulled 2026-12-01 23:40 UTC;
  matches INSTALLED-V45.txt). Positive listing receipt:
  bridge run Get-ChildItem of D:/muse-servers/wrv/plugins/
  ExcelEMFixes*.jar at 2026-12-01 23:40 UTC returned
  exactly one jar: ExcelEMFixes-v45.jar, 898,461 B,
  mtime 12/1/2026 12:57:34 PM.
- Live config claim: plugins/ExcelEMFixes/config.yml is
  131,396 B / SHA-256
  b1c3a9e885f2207a9571e0b8c05225857b2e9f2632a65855bfceb1f12aeacbc6
  - receipt: packet-v46/live-pull/config-LIVE.yml (bridge
  copy, 2026-12-01 23:40 UTC). NOTE: this differs from
  the v45 install record (130,487 B / 64a969c4...) - the
  live config gained ~909 B from a later install; the
  v46 config candidate is built on THIS pull, and the
  gear-sets section in it still reads tricksters
  enabled: false (line 2536 of the pull).
- Pack-state premises (the auto-register inputs, live):
  - ExcelExpansions overlay: plugins/ExcelExpansions/
    release-state.txt, 709 B / SHA-256
    a8908f66f2ee1233e74721435a0aa62584669a73efe635b1c02073787c2152c5
    - receipt: live-pull/release-state-LIVE.txt (bridge
    copy, 2026-12-01 23:40 UTC). Rows: M-02 released;
    M-30 released (unrelated pack); no M-06/M-08/M-11/
    M-12 rows.
  - Descriptor flags (bridge copies, 2026-12-01 23:40
    UTC, first isEnabled line of each file):
    primis_meta_pack.yml = true (1,611 B /
    070618da...); free_story_mode_dungeon_meta_pack.yml
    = true (869 B / fd532a2a...);
    oasis_meta_pack.yml = true (1,086 B / 69eb8a20...);
    goblin_kingdom.yml = true (1,241 B / 0bbf3081...);
    yggdrasil_realm.yml = false (1,770 B / 805451a4...).
    Receipts: live-pull/desc-*.yml.
  - Consequence, verified by the mirror boot below: on
    live state, v46 registers 8 active sets; Trickster's
    (Yggdrasil: overlay unreleased + descriptor false)
    stays inactive until Yggdrasil goes live.

## Candidate artifacts (in this folder)

- ExcelEMFixes-v46.jar - 910,300 B / SHA-256
  201b1742322cdf0af83f948a3d3ae680df561d927d1fdef56c7d5a38087f20e0
  (copy of emfixes-v46-gearsets-autoregister/
  ExcelEMFixes-v46.jar; deterministic build: two builds
  byte-identical, this lane, Dec 1, 2026).
- config-v46-candidate.yml - 132,399 B / SHA-256
  3f81e558be29694d40b3556e8880699c7aa63d79fd3758be969fe4a1b009c9b1
  (= the live config pull above with ONLY the gear-sets
  changes: new auto-register block (enabled, recheck 60s)
  and tricksters enabled false -> true with its comment
  updated; comment-stripped diff vs the live pull shows
  exactly those two changes, this lane, Dec 1, 2026).

## Proof receipts

- Tests: emfixes-v46-gearsets-autoregister/run-tests.sh -
  grand total 3,063 checks, 0 failures (TestMain 2,847;
  GearSetsTest 20 incl. the 2 updated Trickster's pins;
  GearSetGrantTest 79 incl. the sweep-reply cases;
  GearSetAutoRegisterTest 39, NEW; bedrock-abilities
  sections 78). Log: ~/workspace/gear-sets-build-20261201/
  run-tests-v46.log. Known-flaky note: TestMain's
  "Jester-shaped: armor named first on the tie" check
  failed 2 of 3 runs this lane (pre-existing flake, on
  the record since the fold-in); the canonical saved run
  is fully green.
- Mirror proof (PC mirror, refreshed from snapshot
  snapshot-12012026.1638 per MIRROR-BOOT-PROCEDURE.md;
  mirror paper jar name updated to the snapshot's
  paper-26.3-272.jar; mirror ports re-pointed to
  25566 / RCON 25511 after the snapshot's live ports
  conflicted; ExcelRestartCountdown held and restored;
  DungeonRig absent from the snapshot, nothing to hold):
  boot Done (46.001s); "ExcelEMFixes v46 ready" (31
  modules); exactly 9 "Gear Sets auto-register" lines -
  8 sets ACTIVE (pontis-mille, eternity, 5x oasis,
  kingdom-miners), tricksters -> inactive
  (ExcelExpansions=unreleased, descriptor=disabled);
  "Gear Sets ready - 8 quest-line sets active";
  grant service ready; SEVERE 0 in the boot log; a
  second read 75 s later still showed 9 auto-register
  lines (the 60 s recheck stays silent when nothing
  changed). Log: packet-v46/mirror-boot-v46.log
  (147,466 B / c74ec6bd... at first copy; final copy in
  folder). Mirror stopped by RCON; held jar restored;
  no .held files remain (verified by bridge listing).
- Build record: ~/workspace/gear-sets-build-20261201/
  BUILD-RECORD-V46.md.
