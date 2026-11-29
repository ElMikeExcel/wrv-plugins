# BUILD RECORD — ExcelSharedDungeonLoot 0.1.0 (D139 Unit B)

Built Nov 19, 2026 (desk build lane, supervisor run 618, worker W6).
Commission: D139 Unit B — shared dungeon loot for everyone (no split),
decisions D142 (identical copy per eligible participant) + D143 (new
small Excel plugin). **Not installed. Nothing filed to the MANIFEST.
No panel touch.** Filing is the supervisor/parent seat's step.

## What it does (one paragraph)

On an instanced dungeon boss death, EliteMobs rolls the boss loot and
routes equipment into a party Need/Greed vote. This plugin snapshots
eligibility at LOWEST priority (before EliteMobs' LOW lockout handler
mutates lockout state), then at MONITOR +1 tick rolls the boss equipment
table exactly ONCE (reference player = top damager), suppresses the vote
table through a verified reflection seam, and delivers identical clones
to every eligible participant (inventory, overflow dropped at the
player). Any failure stands down without delivering and without
suppressing, so stock behaviour proceeds and loot is never duplicated
or destroyed. Coins, Elite Scrolls and custom non-equipment items are
never touched. Full mechanism + bytecode citations: DESIGN.md.

## Base proof

- Compile dependency: the LIVE EliteMobs bytes, pulled fresh Nov 19,
  2026 (W5 pull, reused — RECEIPTS.md §A2):
  `EliteMobs-10.9.10.jar`, 14,563,211 B, SHA-256
  `4a6bc4a74e382942e39961e9a25a231deb46cea34379d40bc63ae9a9328c44bd`.
  The jar's internal version is 10.9.14 (plugin.yml `version: 10.9.14`;
  rig boot line "Enabling EliteMobs v10.9.14"). Build scripts pin the
  SHA-256 and refuse to build/test against anything else.
- Every EliteMobs member the plugin uses was verified by javap against
  that exact jar AND the 10.9.12 jar (RECEIPTS.md §B, 26 pins).
- This is a NEW plugin: no live jar exists (live plugins lsjson, 548
  entries, same-day pull — RECEIPTS.md §A1), so there is no live version
  to re-base against. Version 0.1.0 is live + first.

## Candidate

- `ExcelSharedDungeonLoot-0.1.0.jar` — **18,101 B** — SHA-256
  `a24f5410f234e11f33d8ca9a4faaa4a61071f1ce0cad9e742e7acc0c00ffa49d`
- Deterministic double-build byte-identical (shipped-path build +
  rebuild to `/tmp/rebuild-check2.jar`, same hash).
- `ExcelSharedDungeonLoot-0.1.0-source.zip` — see SHA256SUMS (whole
  `ExcelSharedDungeonLoot/` tree, `build/` excluded). Zip entry
  timestamps are the files' mtimes (not pinned); the zip is a source
  record, not a reproducibility artifact — the JAR is the deterministic
  one.
- Jar contents (7 classes + plugin.yml + config.yml): main, listener,
  pure core, reflection seam. No EliteMobs classes packaged.

## Tests — 26/26 PASS

- Run A CoreTestMain 21/21: eligibility 9, roll filter 8, delivery plan 4.
- Run A2 PluginYmlTestMain 2/2: plugin.yml + config.yml parse (SnakeYAML).
- Run B SeamBindTestMain 3/3: positive bind vs the pinned live jar,
  negative bind fails closed, null-table calls fail closed.
- Full output: run `./run-tests.sh` in `ExcelSharedDungeonLoot/`.

## Rig — PASS (run 2; run 1 caught a real bug)

- Paper 26.3-231 scratch rig + live EliteMobs bytes + candidate jar.
- Run 2: Done (49.399s), SEVERE 0, seam binds OK at runtime,
  `/sharedloot status` answers from console, clean stop. Full record:
  `rig-0.1.0/RIG-RESULTS.md` + `boot.log`.
- Run 1: candidate rejected at load — invalid plugin.yml (unquoted
  colon in the description). Fixed (quoted) + regression test added.
- NOT rig-proven: the boss-kill intercept itself (no player, no boss
  spawn in the rig). Live player proof owed post-install (DESIGN.md §7).

## Files in this folder

- `DESIGN.md` — mechanism, decisions, deviations, proof owed.
- `RECEIPTS.md` — G1 live-pull receipts + API pins + build/test/rig.
- `INSTALL-PACKET.md` — file-ready packet (NOT filed).
- `ExcelSharedDungeonLoot-0.1.0.jar` — candidate.
- `ExcelSharedDungeonLoot-0.1.0-source.zip` — source.
- `SHA256SUMS` — jar + source zip hashes.
- `ExcelSharedDungeonLoot/` — source tree (build.sh, run-tests.sh).
- `rig-0.1.0/` — rig results, boot.log, cmdfile.txt, rig-run.sh.
- `live-pull-20261119/w6-r618-sharedloot-pull/` — W6 live pull bytes.
- `w6-pull.ps1` — W6 pull script.
