# ExcelEMFixes v86 — ExcelDrops automatic coverage for future packs

Date: Dec 10, 2026
Jar: ExcelEMFixes-v86.jar — 1,480,851 bytes — sha256 5fe36e985d2f79bb5c3ec6df422c2c3f1649a87f2b27c49215528188408251f6
Previous: v85 — sha256 7b1efbb9cb750f9f1bcfef21882e06e89c1a7426571c6c5cf07da5a63c2101ea

## What changed

ExcelDrops no longer keeps a hand-maintained list of tracked bosses. v86 adds
automatic coverage, so a future content pack's bosses are covered as soon as
they exist — no code change and no list edit needed when a new pack lands.

- New pure core `AutoCoverage.java` (excel-drops module): census classification
  of every custom boss, with precedence:
  1. explicit opt-out (config `opt-out-bosses`) wins over everything;
  2. a `.lua` REVIEW signal excludes the boss;
  3. summoned-by-power bosses are excluded;
  4. arena-referenced bosses are excluded;
  5. quest targets whose loot is a quest item are excluded (and named);
  6. bosses with an empty loot table are skipped.
  Anything else — any custom boss with a non-empty loot table — is COVERED by
  default (timed-event bosses are counted separately as COVERED_EVENT).
- Glue `ExcelDropsSpawnListener`: at boot and after reload it runs a census
  scan of the live EliteMobs registry plus on-disk signals; at spawn time it
  snapshots each covered boss's uniqueLootList (first snapshot wins) and
  suppresses the live list so the group chest is the single delivery path;
  `restoreAll()` on disable puts every list back; entity removals are marked.
- `ExcelDropsBossListener` death guard: the chest fires exactly once per
  entity UUID (tryFireDeath) and never after a recorded removal.
- Boss-file hash watch: hashes are taken at boot, shutdown, and census; a
  foreign (non-ExcelDrops) change to a boss file raises an alarm.
- Config: `auto-coverage: true` and `opt-out-bosses: []` (the mechanism is
  config-driven; the opt-out list ships empty), present in both the canonical
  `config.yml` (`modules.excel-drops:` section) and `exceldrops.yml`. The
  legacy `tracked-bosses` list is retained only as a fallback.
- `plugin.yml` version bumped to v86; `build.sh` builds
  ExcelEMFixes-v86.jar.

## Tests

- ExcelDrops harness: 42/42 PASS.
- Wiring test: 47/47 PASS, including all 17 v86 checks (census gate, spawn
  suppression, restore-on-disable, death guard once/removed, snapshot
  first-wins, hash watch, future-pack covered, and the opt-out / lua /
  summoned / quest-item / empty classification cases).
- Deterministic build: `bash build.sh` reproduced ExcelEMFixes-v86.jar
  byte-identical.

## Install / rollback

- Jar-only swap v85 -> v86 at the next verified-empty moment, filed as packet
  `2026-12-10-excelemfixes-v86-autocoverage` in the WRV install queue
  (keys-only config placement for `auto-coverage` / `opt-out-bosses`; no
  wholesale config replacement). Rollback is restoring the v85 jar.
