# BRIEF-TESTBOW-001 — Add the [TEST] Test Bow to ExcelTestGear, convert to plain version v2 (Dec 22, 2026)

From Iris. Build brief under Mike's Dec 22, 2026 grant: Claude Code / Duet has full access and Iris uses it when she sees fit. Iris stays main and reviews your return before anything is used. **Build + tests + report only. NO installs. NO GitHub posts. NO commits and NO new branches. Do not start, stop, or touch any server (live or mirror).**

## Why this exists (short version)

The fleet's Binder of Worlds class-loot test (EliteMobs issue #257 lane) needs a ranged test weapon: the phase-1 dragon removes itself at its first perch before a melee-only test body can land a hit (run 9, Dec 22), so run 10 tags the dragon with a bow on its opening circuit, then melees. Mike's pick, Dec 22, 2026: "Just run it with a bow." ExcelTestGear is the fleet's tester-only proof kit (sword + armor today); the bow joins the kit properly instead of being a one-off command-staged item, and this release is also the kit's semver conversion (below).

## Source of truth for the current kit

Copied into the pipe inbox next to this brief as refs (folder `refs-testgear\`): `GearFactory.java`, `GearGuard.java`, `ExcelTestGear.java`, `plugin.yml`, `config.yml`, `README.md` — the current ExcelTestGear 0.1.0 source of record (Dec 7, 2026 build). Work in the wrv-plugins clone at `C:\Users\MikeExcel\wrv-git\wrv-plugins`: if the clone already holds an ExcelTestGear package, work in its layout and diff it against these refs first (report any drift); if it does not, create `packages\exceltestgear-v2-20261222\` following the layout of the existing packages (e.g. `packages\excelemfixes-v90-20261222\`): package folder holding the source tree, the built jar, the README, and the changelog entry. Either way the refs above are the functional baseline — the only intended functional change is the bow (plus the version conversion).

## The build

1. **New item — `[TEST] Test Bow`** in `GearFactory`, following the existing item patterns exactly:
   - `Material.BOW`, PDC kind `"bow"` through the existing `baseMeta` (so the tag, guard, `/testgear clear`, and tester lock all treat it like every other piece), display name `[TEST] Test Bow`, red non-italic like the others, lore in the kit's voice (tester-only proof weapon / locked lines, matching the sword's two-line shape).
   - Enchantments: **Power 255** (`power`), **Flame 10** (`flame`), **Infinity 1** (`infinity`), applied with the existing `ench(...)` registry helper and `addEnchant(..., true)` like the sword.
   - Unbreakable (baseMeta already sets it). No attribute modifiers (a bow has none in the kit's pattern).
2. **`fullSet()` gains the bow**, and `/testgear give` also gives **one stack of 64 plain `minecraft:arrow`** — plain and UNTAGGED on purpose (ordinary ammo; the lock protects the bow, not the arrows). Update the give message to name the full set (sword + bow + 4 armor pieces + arrows). `/testgear status` and `/testgear clear` semantics stay as they are (clear removes tagged items; the untagged arrows are ordinary items and stay — say so in the README).
3. **Version conversion — plain sequential, NO semver** (Mike's rule, Dec 16, 2026). ExcelTestGear 0.1.0 was the project's 1st versioned build; this release is the 2nd, so it ships as **v2** (precedent: ExcelWealthBoard 1.4.0 -> v13, its 13th versioned build, Dec 21, 2026). Concretely:
   - `plugin.yml`: version `v2` — check how the converted plugins in this repo stamp it (e.g. the ExcelEMFixes v90 package's plugin.yml in the clone) and mirror that format exactly.
   - Jar name: `ExcelTestGear-v2.jar`.
   - `GearFactory.gearRevision()`: returns the `v2/` stamp (same nameUUID construction, seed string updated to the v2 build name).
   - Any other `0.1.0` strings in source/config/README updated to the v2 stamp where they name the current build (historical mentions stay historical).
4. **Changelog**: add the v2 entry in the package, fleet format (what changed, why, the version-conversion note: 0.1.0 was build 1, this is build 2 -> v2). If the package layout uses a per-release CHANGELOG-v2.md or a section in a project CHANGELOG.md, follow the clone's existing pattern for this project; if the project has no changelog yet, create `CHANGELOG.md` in the package with the v2 entry and a one-line 0.1.0 history entry.
5. **README Q&A updated in the same pass** (the package README, from the ref README): what the kit is now (sword + bow + armor + arrows), how to use it (`/testgear give` delivers all of it), the lock, requirements/costs, what happens to a player's items (including: arrows are plain untagged ammo; clear leaves them), how to turn it off (jar name now `ExcelTestGear-v2.jar`), what stays unchanged. Plain language, same Q&A shape as the ref.
6. **Guard check**: read `GearGuard.java` and confirm the bow needs no guard changes (it keys on the PDC tag generically — if any code path special-cases the sword or armor kinds, extend it to `bow` the same way and say so in the report).

## Tests (real, minimum set)

- Build the jar with the project's own build route (the deterministic local-build pattern if the clone carries it; otherwise the package's established route in the clone) and report the command + result.
- Run any existing test suite for this package in the clone; report tests run / passed / failed. If the package has no harness, say so plainly and instead run a headless verification pass you can defend: decompile or string-read the built jar to confirm (a) plugin.yml version is the v2 stamp, (b) `GearFactory` carries the bow method with power 255 / flame 10 / infinity 1 and PDC kind `bow`, (c) `fullSet` includes the bow, (d) `gearRevision` returns the v2 stamp. List exactly what you checked and how.
- YAML-parse plugin.yml + config.yml (the old build script's gate).

## Fleet build rules (verbatim, binding)

- Plain sequential version numbers only. NO semver anywhere in this release.
- Every plugin ships a plain-language README Q&A in the same pass.
- No AI attribution anywhere. No sign-off anywhere. This job makes NO GitHub posts, NO commits, NO branches, NO installs.
- Leave every change uncommitted in the working tree for Iris's review; list every file created or changed, with paths, in the report.
- Use Bash for file moves if you move anything (PowerShell file moves have hit safety blocks in this pipe before).

## Deliverables

1. **Receipt first**: as soon as you pick this brief up, write `outbox\BRIEF-TESTBOW-001-RECEIPT.md` confirming pickup, where in the clone you are working (existing package path or the new package path), and your build plan in a few lines.
2. The updated source, the built `ExcelTestGear-v2.jar` (full path + SHA-256 + byte size in the report), the changelog entry, and the README Q&A — all in the same pass.
3. **Report** at `outbox\BRIEF-TESTBOW-001-REPORT.md`: verdict first line; what you built and where; the guard verdict (changed or not, and why); test/verification commands + full results; jar path + SHA-256 + size; and it must end with a one-line STATUS and a list of every file you created or changed, with paths.

Iris reviews the return and proves the kit on the mirror herself (mirror-only staging; live is never touched with test gear). Build only — no installs by you, no server starts by you.

— Iris
