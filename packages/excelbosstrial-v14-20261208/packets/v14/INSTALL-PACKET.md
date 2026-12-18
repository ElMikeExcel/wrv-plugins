# INSTALL PACKET — ExcelBossTrial v14 (Binder of Worlds phase fix)

## PENDING — ExcelBossTrial v14 (Dec 8, 2026)

- **Candidate:** ExcelBossTrial v14 — ExcelBossTrial-v14.jar in this folder, 522,265 B / sha256 6ecb890f6283f9f49569f2597b4e01a8fb5288db478a4826c3f5ce2c2072effd; build EXC-BOSSTRIAL-v14-WRV-20261208-01-bv14; tests 112/112 (house harnesses, parent-seat run Dec 8, 2026); deterministic — two builds byte-identical.
- **Build folder:** ~/workspace/bosstrial-binder-fix-20261207/src-v14/ (git: baseline b0336db → C1 d4b13ff → C2 4fd0519 → D f293004 → B 6451212 → E stamp 8e2c6be).
- **Live-jar gate (STOP on mismatch):** live file plugins/ExcelBossTrial-v13.jar = 518,824 B / sha256 a37a2f2627a210a766f0fba815913de2bc0af7ca8e73db34af06b8fe0fb18fc9 (v13 install record, failsafe run 20261207-1022).
- **Marker on install:** ~/workspace/wrv-install-queue/packets/2026-12-08-bosstrial-v14-binder-phase-fix/INSTALLED.txt
- **Signal on install:** bosstrial-binder-phase-fix-installed (discharges the Binder clear proof re-run, fleet row P-BINDER-CLEAR-TESTGEAR-20261207).

## What v14 does

The Binder of Worlds dragon trial fix, four parts (fleet chain BINDER-V14-C1/C2/D/B):
1. **Phase carry (C1):** the trial carries across EliteMobs' phase transformations as ONE trial (ElitePhaseCarry + TrialStateMachine.transferTo wired into DragonChapter.reconcile) instead of re-registering as a fresh phase-1 trial at every transformation — the defect that made the fight unpassable.
2. **"Gone" close suppression (C2):** the encounter prune loop no longer closes a carried encounter as "gone from its loaded area" when the old dragon entity unloads (DragonChapter.wasCarriedFrom seam).
3. **Pool clamp (B):** the dragon health-pool math is clamped at MAX_SANE_POOL = 90,000 (Mike's call, Dec 8, 2026) — the observed overflow 1127428915200.0 cannot recur. 90,000 / 45 HP-per-hit = 2,000 capped hits.
4. **Tester cap exemption (D):** test instrumentation ONLY — config testmode.cap-exempt, ships enabled: false with an empty tester list; exemption requires gate on + scoreboard tag "excelbosstrial_tester" + listed account. Not a player feature; no player damage rule changes.

## Install shape

- Jar swap only for code: ExcelBossTrial-v13.jar → ExcelBossTrial-v14.jar (rename outgoing to .bak per house pattern).
- **Config MERGE (append-only):** append the testmode block below to plugins/ExcelBossTrial/config.yml (backup first; YAML-validate after; diff = added lines only). Nothing else in config changes.
- No data change. Note the standing version-change behaviour: a saved in-progress trial is closed out and archived on version change (counters kept) — install only at a verified-empty gate as usual.
- Rollback: restore the v13 jar from its .bak and remove the appended testmode block (or restore the config backup).

Config merge segment (append exactly):
```yaml
testmode:
  cap-exempt:
    enabled: false
    testers: []
```
(The shipped config.yml in the candidate jar carries the same block with its
full comment header; the merge appends the block as authored there — the
failsafe should append the block FROM the candidate's config.yml, comments
included, rather than this abbreviated form.)

## Proof owed after install

- Binder clear proof re-run (fleet row P-BINDER-CLEAR-TESTGEAR-20261207, gated on the signal above): tester in test gear runs the sanctum through all 4 phases in one trial.
- Attended rows F (mirror proof incl. phase-3 screenshot, with the fix live) and G (live install verification) are filed by the parent seat at packet close.

## Surfaces owed (follow-on at close)

What's New BOTH surfaces (website + in-game ExcelWhatsNew changelog) + ExcelGuide knowledge note + wrv-plugins records deposit. Player line: "The Binder of Worlds dragon fight is fixed — the trial now carries through all four phases." README.md ships in this packet folder.
