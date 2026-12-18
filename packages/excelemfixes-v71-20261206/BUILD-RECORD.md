# excelemfixes-v71-20261206 — BUILD RECORD

Cumulative chain v70→v71 on the rebased v69 lineage,
each built x2 byte-identical (v70 detail:
V70-REBASE-RECORD.md; v71 detail: packets/v71/RECEIPTS.md).

Tests:
- v70: run-tests.sh TOTAL 2915 passed, 0 failed;
  expansions suite 197/0 (WatcherTest 60/0,
  FixedBandAutoReleaseTest 29/0, ReconcileTest 15/0
  included); eliteladder 278/0; guildgate / rewardguard /
  seallog / shareddungeonloot exit 0.
- v71: run-tests.sh TOTAL 2915 passed, 0 failed;
  expansions suite 201/0 (WatcherTest 60,
  FixedBandAutoReleaseTest 33 incl. 4 new M-11 checks,
  ReconcileTest + MigrationTest included); eliteladder
  278/0; guildgate / rewardguard / seallog /
  shareddungeonloot exit 0.
- sealalerts suite: 24 pass / 4 fail on both versions —
  the known seat loopback environment fault
  (WebhookSenderTest receives no bytes), pre-existing,
  in a module neither version touches.

Installs:
- v70: window wrv-install-failsafe-20261205-0334,
  Sat Dec 5, 2026 — Done (31.045s), SEVERE 0,
  "ExcelEMFixes v70 ready", RECONCILE rows 57 drift 0,
  guild OPEN 5 of 5. Marker: packets/v70/INSTALLED.txt.
- v71: window wrv-install-failsafe-20261206-1341,
  Sun Dec 6, 2026 — Done (32.422s), SEVERE 0,
  "ExcelEMFixes v71 ready", RECONCILE rows 57 drift 0,
  guild OPEN 5 of 5. Marker: packets/v71/INSTALLED.txt.

Live boot lines (v71): expansions-releases load failed 0;
bundled entry landed 60,008 B /
c5943741cb4bbfb7c048f4d5fd72ba66ba935522cc559065635453d1aa842c55;
release-state unchanged (2517 B /
20fdf15a469c733390fe80a00927ae40f6be2aa327f14cb813ca7972803d5fd9).
