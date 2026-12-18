# excelemfixes-v74-20261207 — BUILD RECORD

Build lane: P-JESTER-MAGE-QUEST-LOOT-BUILD-20261206
(Dec 6, 2026). Install lane:
P-JESTER-MAGE-QUEST-LOOT-INSTALL-20261206, installed by
failsafe run 20261207-0007 (Dec 7, 2026).

- Desk leg: census + class-loot coverage + fix design in
  ~/workspace/jester-mage-quest-loot-20261206/ (RECORD.md /
  CENSUS.md / CLASS-LOOT-COVERAGE.md) — melee skew
  confirmed: 56 guaranteed quest weapons, 34 melee / 13
  ranged / 7 trident / 2 caster.
- Module sources: 5 files at build time under
  src/src/excelemfixes/questclassrewards/, plus the config
  section and plugin.yml description; jar class census at
  install: 7 questclassrewards class entries (inner classes
  included).
- Builds: v72 (f0753c5d23767af9…), v73
  (dcce1fa94717e50e…), v74 final
  (5e423cba4fdb876468369bad5b395b778f07aa3d7e0ae8dd9343bad4a9507abb,
  1,385,296 B). The two module bugs fixed in v74 (reward
  filename parse; family resolve argument) are detailed in
  CHANGELOG.md.
- Tests on v74: full pack suite 2,935 passed, 0 failed
  (version pins updated v72 -> v73 -> v74 in
  TimedEventGuideTest + BridgeStatusTestMain).
- Mirror proof on v74 (bot-qcr13): swap proven
  2026-12-06T23:50:11-06:00 and exactly-once proven
  2026-12-06T23:50:30-06:00, both on build 5e423cba….
  Evidence: ~/workspace/jester-mage-build-20261206/evidence/
  P-JESTER-MAGE-QUEST-LOOT-BUILD-20261206-evidence.md.
- Jar diff vs live v71 at install: ONLY additions are the
  7 questclassrewards class entries; bundled config.yml
  grows 175,939 -> 177,254 B (adds the quest-class-rewards
  section); no v71 entry removed (packet RECEIPTS.md).
- Install: packets/v74/INSTALLED.txt in this package is
  the window's marker (window, gate, swap, boot verify,
  same-window TEXT surfaces, end state).
