# excelprotect-0.1.16-20261129 — BUILD RECORD

ExcelProtect 0.1.16 — DeathRecord label fix. Built Nov 29, 2026.
Backlog: P-DEATHRECORD-COMMAND-LABEL-20261129 (Finding F2, LOW, from
the ExcelProtect 0.1.15 / ExcelDeathRecord 0.3.1 self-test).

## The conflict

- ExcelDeathRecord registers `deathrecord` in its plugin.yml with the
  full lookup/restore surface (`/deathrecord restore <player> ...`).
- ExcelProtect 0.1.15 ALSO registered `deathrecord` (usage
  `/deathrecord <player>`, permission excelprotect.admin), dispatching
  to a legacy private executor. On the live server Protect won the
  plain label for players, so `/deathrecord restore <player>` was
  answered by Protect's lookup treating "restore" as a player name.
  DeathRecord's restore was reachable in game only via
  `/exceldeathrecord:deathrecord ...`. Console reached DeathRecord
  directly. (Self-test Finding F2, proven live Nov 29, 2026.)

## Decision: RETIRE (not rename)

Protect's legacy executor did exactly one thing: it scanned Protect's
OWN deaths stream for death_snapshot and item_destroyed counts for one
name and printed a summary pointing at
`/excelprotect export stream=deaths player=<name>`. Protect already
ships a strictly better version of that lookup on its own label:
`/excelprotect deaths <player>` lists the snapshots with timestamps
and death messages AND restores from them. A rename would keep a
redundant third spelling alive; retiring removes the whole class of
mix-up. References sweep: no Guide, website, or config file directs
anyone to Protect's legacy /deathrecord lookup.

Kept on purpose: `/excelprotect import deathrecord <folder>` — a
subcommand of /excelprotect, not a label registration. The /lostfound
overlap between the two plugins is OUT OF SCOPE for F2 and unchanged.

## Changes (0.1.15 -> 0.1.16, exactly)

- `plugin.yml`: version 0.1.15 -> 0.1.16; the `deathrecord:` command
  block is REMOVED (a comment in its place states the label is
  DeathRecord's and points at /excelprotect deaths); the
  excelprotect.admin permission description no longer lists
  /deathrecord; the plugin description gains the 0.1.16 sentence.
- `src/com/winkreyes/excelprotect/ExcelProtect.java`: the
  `case "deathrecord"` dispatch is removed from onCommand; the legacy
  `deathrecord(...)` executor method is deleted; READY and status
  version strings 0.1.15 -> 0.1.16; class header gains the 0.1.16 note.
- `local-build.sh`: jar name + build fingerprint rotated to
  EXC-PROTECT-0.1.16-WRV-20261129-01-e14116 (same pinned-date
  deterministic scheme).
- NEW test `pluginYmlDoesNotRegisterDeathrecord` in
  tests/.../ProtectTest.java: parses the shipped plugin.yml and asserts
  commands.deathrecord is absent while commands.excelprotect and
  commands.lostfound remain, and the version is 0.1.16.
- NEW `README.md` (tree root): plain-language Q&A per the standing
  README rule — what changed, where the old lookup went
  (/excelprotect deaths), what happens to player stuff (nothing), how
  to turn it off (nothing to turn off), what stays unchanged.

## Tests

- Baseline first: the UNMODIFIED copied 0.1.15 lineage tree built with
  its own local-build.sh -> JUnit 135/135 and a jar byte-identical to
  the installed 0.1.15 packet jar (306,025 B, sha256 fb644613...).
- After the change: `bash local-build.sh` -> JUnit 136/136 (135
  baseline + the new registration check), fingerprint gate PASS.
  Built twice: both jars sha256
  d59057e3a6276e949017ced634d5d90a5c5d79d4cff657e8a1b417510150182a,
  cmp byte-identical (deterministic). Candidate: 305,806 B.
- Jar diff vs the 0.1.15 packet jar is exactly scoped:
  ExcelProtect.class (+ its CollectedLines inner class), plugin.yml,
  excel-build.txt. Nothing else differs. The shipped jar's plugin.yml
  contains zero `deathrecord:` registrations.
- Scratch-rig load check (local Paper 26.2-123 scratch rig):
  ExcelProtect 0.1.16 + ExcelDeathRecord 0.3.1 loaded together; boot
  Done, both enabled, no plugin SEVERE. Console probes:
  `help deathrecord` -> ExcelDeathRecord's entry;
  `deathrecord restore SomePlayer` -> answered by ExcelDeathRecord
  ("no death records on file for SomePlayer") — the exact F2 failing
  shape now reaches the right plugin;
  `excelprotect status` -> version=0.1.16;
  `excelprotect deaths SomePlayer` -> "[ExcelProtect] no death
  snapshots for SomePlayer" — the replacement lookup works.
  Rig stopped cleanly. No live server was touched by the build lane.

## Candidate

- ExcelProtect-0.1.16.jar — 305,806 B — sha256
  d59057e3a6276e949017ced634d5d90a5c5d79d4cff657e8a1b417510150182a
- Deterministic: local-build.sh run twice — byte-identical. Build
  fingerprint EXC-PROTECT-0.1.16-WRV-20261129-01-e14116.
- Jar NOT in git (hash-referenced in FINGERPRINTS.md).

## Filing / install status

- FILED: PENDING pointer entry in
  ~/workspace/wrv-install-queue/MANIFEST.md pointing at the install
  packet in the build folder. The install failsafe owns the install
  window. NOT installed at records time — see INSTALLED.txt.
  Ordering vs the pending ExcelDeathRecord 0.3.2 entry: independent,
  either order works.
- This package: packages/excelprotect-0.1.16-20261129/ in
  ElMikeExcel/wrv-plugins, branch record/excelprotect-0.1.16-20261129,
  OPEN DRAFT record PR (never merged, house rule).
- Post-install self-test is written into the install packet as part of
  the install (console trio: deathrecord restore answered by
  DeathRecord, excelprotect status = 0.1.16, excelprotect deaths still
  answers).

Full build-lane record: RECORD.md in
~/workspace/protect-deathrecord-label-fix-20261129/ (fleet workspace).
