# BRIEF-TESTGEAR-THORNSFREE-001 — ExcelTestGear v3: test armor ships thorns-free (Dec 22, 2026)

From Iris. Build brief under Mike's Dec 22, 2026 grant: Claude Code / Duet has full access and Iris uses it when she sees fit. Iris stays main and reviews your return before anything is used. **Build + verification + report only. NO installs. NO GitHub posts. NO commits and NO new branches. Do not start, stop, or touch any server (live or mirror).**

## Why this exists (short version)

Binder of Worlds test runs 12–13 (Dec 22, 2026) proved the dragon "vanish" was our own test armor: the ExcelTestGear set carries **Thorns 10 on all four armor pieces**. When a scaled EliteMobs phase dragon hit the armored test body at the perch, EliteMobs' thorns proc (guaranteed at that level) scaled past the dragon's whole health pool and EliteMobs synthetic-killed it — dungeon completion and lockout included, with zero credited weapon damage. Run 14 fought with thorns stripped by hand in staging and landed the honest kill. The permanent fix belongs in the plugin build itself: **the test armor ships thorns-free from v3 on**, so no staging step has to remember to strip it.

## Source of truth for the current kit

The current build of record is the v2 package you built this morning:

`C:\Users\MikeExcel\wrv-git\wrv-plugins\packages\exceltestgear-v2-20261222\`

(jar `ExcelTestGear-v2.jar`, SHA-256 `bfe244a38991fbed1bfa723758a0fbdb2b9cee01e10825b92f29c38231fcd7e8`, 12,217 bytes, gearRevision `v2/dcf4cc6b`; source under its `source\` tree, `GearFactory.java` is where the armor specs live). Work in that same clone. Create the new package `packages\exceltestgear-v3-20261222\` in the same layout as the v2 package (BUILD-RECORD.md, CHANGELOG.md, SOURCE.md, FILE-LIST.txt, SHA256SUMS, jar at package root, `source\` tree). The v2 source is the functional baseline — the ONLY intended functional change is the thorns removal (plus the version bump and the docs below). Report any drift you find between the v2 package source and its shipped jar before building.

Note the v2 build's path quirk: the clone resolves through a symlink to `D:\muse-servers\...`, outside the Edit tool's writable dirs — the v2 build worked from a scratch tree under `C:\Users\MikeExcel\muse-tools\` and copied results in with Bash. Same approach is fine here.

## The build

1. **Remove Thorns from all four armor pieces** in `GearFactory` (the `armorPiece` specs / wherever the armor enchantments are applied): the `thorns` enchantment at level 10 comes off the helmet, chestplate, leggings, and boots. **Everything else about the armor stays exactly as v2**: Protection 255, +100 armor / +100 toughness / +1.0 knockback resistance per piece, unbreakable, same PDC tags, same lore shape (if a lore line names thorns, adjust only that wording to stay truthful; keep the kit's voice).
2. **Everything else in the plugin is unchanged**: `[TEST] Test Sword of Doom`, `[TEST] Test Bow` + the 64 plain arrows on `/testgear give`, `/testgear give|status|clear`, the tester-lock list in config.yml, the GearGuard behavior including the `EntityShootBowEvent` bow lock and the armor damage-cut. `config.yml` stays byte-identical to v2 unless the version stamp lives there (it does not in v2 — confirm and say so).
3. **Version bump — plain sequential, NO semver** (Mike's rule, Dec 16, 2026). v2 was the kit's 2nd versioned build; this is the 3rd, so it ships as **v3**:
   - `plugin.yml`: `version: v3` (unquoted, same format as v2's `version: v2`) in both plugin.yml copies, following the v2 package layout.
   - Jar name: `ExcelTestGear-v3.jar`.
   - `GearFactory.gearRevision()`: the `v3/` stamp, same nameUUID construction with the seed updated to the v3 build name (`ExcelTestGear-v3`), exactly as v2 did for its stamp.
   - Any other `v2` strings that name the current build updated to v3 (historical mentions stay historical).
   - The plugin.yml description: if it describes the armor in a way that implies thorns, adjust only that; otherwise leave it.
4. **CHANGELOG**: add the v3 entry in the new package's CHANGELOG.md, fleet format, following the v2 entry's shape: what changed (thorns removed from all four armor pieces, nothing else functional), why (thorns against a scaled boss can end the boss without real damage, which ruins damage-credit tests — plain language), the version note.
5. **README Q&A updated in the same pass** (the package README, from the v2 package README): the armor no longer carries thorns, with the plain-language why in the Q&A shape (a "What's new in v3?" entry is the natural home, matching v2's pattern); the jar name in the turn-it-off answer is now `ExcelTestGear-v3.jar` with the usual remove-the-old-jar upgrade note; everything else carried over truthful to v3.

## Tests / verification (real, minimum set)

There is no test suite for this plugin (v2 shipped none) — headless verification stands in, as it did for v2. Required:

- Build the jar with the package's own build route (the deterministic local-build pattern from v2's `build.sh`, adapted to the v3 tree) and report the command + result.
- **Build twice and prove the two jars byte-identical** (`cmp` + SHA-256 printed for both).
- **Thorns proof, two ways**: (a) source grep over the shipped v3 source showing NO `thorns` enchantment applied anywhere in the armor specs (historical/doc mentions in CHANGELOG or README explaining the removal are fine and expected — distinguish them); (b) the built jar's `GearFactory` class read back (javap or string read) showing no thorns enchantment applied in the armor methods.
- **Jar read-back**: plugin.yml parsed from inside the built jar showing `version=v3`; `gearRevision()` resolved (reflective call or the nameUUID computed from the v3 seed) and reported; jar contents listed (`jar tf`).
- YAML-parse plugin.yml + config.yml (the standing gate).
- `sha256sum -c SHA256SUMS` in the package, 0 failures.

## Fleet build rules (verbatim, binding)

- Plain sequential version numbers only. NO semver anywhere in this release.
- Every plugin ships a plain-language README Q&A in the same pass.
- No AI attribution anywhere. No sign-off anywhere. This job makes NO GitHub posts, NO commits, NO branches, NO installs.
- Leave every change uncommitted in the working tree for Iris's review; list every file created or changed, with paths, in the report.
- Use Bash for file moves if you move anything (PowerShell file moves have hit safety blocks in this pipe before).

## Deliverables

1. **Receipt first**: as soon as you pick this brief up, write `outbox\BRIEF-TESTGEAR-THORNSFREE-001-RECEIPT.md` confirming pickup, where in the clone you are working, and your build plan in a few lines.
2. The v3 package at `C:\Users\MikeExcel\wrv-git\wrv-plugins\packages\exceltestgear-v3-20261222\`: updated source, built `ExcelTestGear-v3.jar`, CHANGELOG v3 entry, README Q&A — all in the same pass.
3. **Report** at `outbox\BRIEF-TESTGEAR-THORNSFREE-001-REPORT.md`: verdict first line; what you built and where; the thorns proof (source grep + jar read-back, with the actual output); the double-build determinism result; jar full path + SHA-256 + byte size; gearRevision value; and it must end with a one-line STATUS and a list of every file you created or changed, with paths.
4. Move this brief to `archive\` when done (Bash for the move).

Iris reviews the return and proves the kit on the mirror herself. Build only — no installs by you, no server starts by you.

— Iris
