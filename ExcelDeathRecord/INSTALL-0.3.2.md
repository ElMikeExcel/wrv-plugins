# ExcelDeathRecord 0.3.2 (name-collision fix): install record

Jar: `ExcelDeathRecord-0.3.2.jar`
SHA-256: `69587c09b38a521352ba2841938d7c25f0e13af04d45b29a7e299703f2eb0421`
(149,887 B; deterministic — A/B builds byte-identical.)
Built with `./build.sh` from this tree (a clean copy of the verified
0.3.1 lineage recorded in PR #331; before any change, that tree rebuilt
a jar byte-identical to the installed 0.3.1 jar in every class and
resource — the only differing entry was the MANIFEST `Created-By` JDK
stamp, 25.0.5.1 vs 25.0.4.1).
Status: INSTALLED LIVE Nov 29, 2026 (window
wrv-install-failsafe-20261129-2309, Install 1 of 2, chained with
ExcelProtect 0.1.16). Window backup: snapshot-11292026.2313.
Outgoing 0.3.1 jar renamed to
`ExcelDeathRecord-0.3.1.jar.bak-20261129-pre032` (rollback artifact).
No config change, no data change.

## What 0.3.2 changes (full notes in CHANGELOG.md)

Finding F1 (MEDIUM) from the 0.3.1 self-test: name resolution for a
death ledger used to return the first folder whose stored name matched
the typed name with dots ignored. A Java account and its Floodgate
Bedrock twin (MikeExcel / .MikeExcel) keep separate ledgers, and the
Bedrock folder enumerated first — so every lookup or restore for
"MikeExcel" silently opened .MikeExcel's ledger, and the Java ledger
was unreachable by name.

- Name resolution now runs in a fixed order (new core
  `NameResolution`, unit-tested on the plain JVM): (1) an EXACT
  dot-sensitive stored-name match (case-insensitive only), (2) the
  online player of that exact name when they have a deaths folder,
  (3) the old dot-insensitive scan as a fallback only, then Bukkit's
  offline name-to-UUID knowledge as before.
- A Java name can no longer open its Floodgate twin's ledger. Typing
  the name without the dot for a Bedrock-only player still finds that
  ledger (fallback), and typing it with the dot for a Java-only player
  likewise.
- Nothing else changes: record format, restore rules, Lost & Found,
  and config are untouched. README Q&A ("Same name on Java and
  Bedrock?") added in the Restore -> Rules section.

## Tests

- `./run-tests.sh`: 281 passed / 0 failed (266 baseline + 15 new
  NameResolutionTest checks covering both enumeration orders, exact
  beating online, online UUID beating the dot-insensitive fallback,
  and the fallback still working both directions).
- Jar diff vs the 0.3.1 packet jar is exactly scoped: RecordStore
  changed, core/NameResolution added, plugin.yml version, MANIFEST
  stamp. Nothing else differs.

## Live self-test (in the install window, PASSED)

From console, after the chained ExcelProtect 0.1.16 install retired
the competing legacy /deathrecord registration that had been
swallowing the plain label:
- `deathrecord MikeExcel` -> "ExcelDeathRecord: 81 death(s) on file
  for MikeExcel (page 1/9...)" — the JAVA ledger.
- `deathrecord .MikeExcel` -> "ExcelDeathRecord: 16 death(s) on file
  for .MikeExcel (page 1/2...)" — the BEDROCK ledger.
The two listings differ; the exact F1 case resolves to the correct
ledger live. Disk evidence agrees: Java folder
7401bc22-d42a-4492-a451-374bd12d9e2c holds 81 records (player
"MikeExcel"); Bedrock folder 00000000-0000-0000-0009-01feb74ea7be
holds 16 records (player ".MikeExcel").
Boot: Done (32.280s); "Enabling ExcelDeathRecord v0.3.2"; SEVERE 0.
Known cosmetic rider for the next build: the enabled log line still
reads "ExcelDeathRecord 0.3.1 enabled" — a stale version literal in
the ready line only; the enabling line and plugin list read 0.3.2.

Record PR — stays an open draft, never merged (house rule).
