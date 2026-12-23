# BRIEF-DRAGONDEBUG-001 — ExcelEMFixes debug build: dragon vanish instrumentation (Dec 22, 2026)

From Iris. Build brief under Mike's Dec 22, 2026 grant: Claude Code / Duet has full access and Iris uses it when she sees fit. Iris stays main and reviews your return before anything is used. **Build + tests + report only. NO installs. NO GitHub posts. NO commits and NO new branches. Do not start, stop, or touch any server (live or mirror).**

## Why this exists (short version)

The Binder of Worlds dragon (EliteMobs instanced dungeon boss) intermittently removes itself at its perch — at full or partial health, with no killing hit — and EliteMobs registers a death and completes the dungeon anyway (runs 9/10/11 on the mirror, Dec 22). A full mechanic audit of the pack files, the arena blueprint, and the decompiled EM 10.9.29 source found no missed fight mechanic; the trigger sits in the vanilla dragon perch / DragonBattle layer and is not yet isolated. The discriminating test needs two traces we cannot get from outside the server:

1. A 1-second perch watch on the dragon: Bukkit `Phase`, health (Bukkit + EM-side), position, and the instance world's DragonBattle state.
2. The removal reason named at the removal tick: EliteMobs' `EliteMobRemoveEvent` reason, correlated with the Bukkit-side death/remove events.

You are building that instrumentation as ONE new ExcelEMFixes module in a DEBUG copy of the v90 package. It is mirror-only test instrumentation: it will never be committed, never filed for a live install, and it is removed when the mirror is restored.

## Source of truth

Work in the wrv-plugins clone at `C:\Users\MikeExcel\wrv-git\wrv-plugins`. The v90 package is `packages\excelemfixes-v90-20261222\` (untracked, on branch `record/excelemfixes-v90-20261222` — leave the branch and the v90 package itself untouched).

1. Copy the v90 package to a NEW package folder: `packages\excelemfixes-v90-debug-20261222\`. All work happens in the copy.
2. The jar name and `plugin.yml` version stay exactly as v90 (`ExcelEMFixes-v90.jar`, version v90) — this is a debug variant of the same build, staged by hand on the mirror only. Provenance is carried by this brief, your report, and the module's DEBUG boot line.
3. Follow the `class-loot-credit-watch` module (your BRIEF-CREDITWATCH-001 build, in the same package) as the structural pattern: FixModule wiring, `enabledByDefault()` returning false, settings loaded as OFF when the section is missing, MONITOR-priority listeners, observability-only source guard.

## The module: `dragon-vanish-debug`

Config section `modules.dragon-vanish-debug` with keys:
- `enabled` (boolean, default false)
- `watch-interval-ticks` (int, default 20; clamp to >= 1)

### Part 1 — the perch watch

A repeating task (Bukkit scheduler, runTaskTimer against the plugin instance, period = `watch-interval-ticks`) that, on every run, scans every loaded world for `EnderDragon` entities and writes ONE log line per dragon through the plugin logger:

```
[DragonVanishDebug] WATCH world=<world name> uuid=<uuid> phase=<EnderDragon.getPhase()> bukkitHP=<health>/<max health> emHP=<EM-side health, or unavailable> pos=<x,y,z (1 decimal)> battle=<absent | exit=<x,y,z or null> respawn=<RespawnPhase or null> dragon=<battle dragon uuid or null> prevKilled=<true/false>>
```

- `battle` comes from `world.getEnderDragonBattle()`; every accessor guarded (null battle, null exit location, null dragon). If the Paper compile baseline lacks any DragonBattle accessor, bind that piece reflectively or print `battle=unavailable` — never throw.
- `emHP`: resolve the EM `EliteEntity` for the Bukkit entity and read its health. First check what the compile jar offers (javap `EliteMobs-10.9.10.jar` in the package `libs\`): look for a manager/lookup (e.g. an `EliteEntityManager` or a static lookup on `EliteEntity`). If a direct call exists in 10.9.10, use it; if it only exists in 10.9.29, bind reflectively with a graceful `unavailable`. Report which route you took, with javap evidence.
- The watch task must never throw: wrap per-dragon work in a Throwable catch that logs at most one error line per minute (or a simple counter-suppressed warning), so a bad read can never kill the repeating task or spam the log.
- No line when no dragon exists. One dragon is the expected case; multiple dragons each get their own line.

### Part 2 — the removal listeners (all MONITOR priority)

Scope predicate for the EM events: log only when the elite entity is an EnderDragon, OR its Bukkit entity type is ENDER_DRAGON, OR (for a CustomBossEntity) its config filename contains `binder_of_worlds`. Reinforcement adds and other elites must NOT be logged (they would flood the trace).

- `EliteMobRemoveEvent` (`com.magmaguy.elitemobs.api.EliteMobRemoveEvent`):
  ```
  [DragonVanishDebug] EM_REMOVE reason=<getRemovalReason()> elite=<elite name, colors stripped> file=<config filename or -> emHP=<health> bukkitHP=<health or -> pos=<x,y,z> world=<world> phase=<dragon phase or ->
  ```
- `EliteMobDeathEvent` (same scope):
  ```
  [DragonVanishDebug] EM_DEATH elite=<name> file=<filename or -> damagers=<damager count> emHP=<health> pos=<x,y,z> world=<world>
  ```
- Bukkit `EntityDeathEvent`, EnderDragon only:
  ```
  [DragonVanishDebug] BUKKIT_DEATH uuid=<uuid> pos=<x,y,z> world=<world>
  ```
- Bukkit `EntityRemoveEvent` (`org.bukkit.event.entity.EntityRemoveEvent`), EnderDragon only:
  ```
  [DragonVanishDebug] BUKKIT_REMOVE cause=<getCause()> uuid=<uuid> pos=<x,y,z> world=<world>
  ```

### API binding rules (binding)

- The package compiles against `libs\EliteMobs-10.9.10.jar`. Before writing the listeners, javap `EliteMobRemoveEvent` and `com.magmaguy.elitemobs.api.internal.RemovalReason` on BOTH the 10.9.10 compile jar and the publisher 10.9.29 jar at `C:\Users\MikeExcel\muse-tools\binder257\EliteMobs-10.9.29.jar`, and report the members you found on each.
- If the event class + `getRemovalReason()` + `getEliteMobEntity()` exist in 10.9.10, bind directly.
- If any piece is missing from 10.9.10, bind the EM remove listener reflectively (load the event class from EliteMobs' classloader, register via `PluginManager.registerEvent` with an `EventExecutor`, read reason/entity reflectively) so the module still loads and runs on the compile baseline and works at runtime on 10.9.29. The Bukkit listeners and the credit-watch module prove the direct-binding pattern for everything else.
- Either way, run a runtime linkage probe against the publisher 10.9.29 jar (same style as the credit-watch job's probe) covering every EM member this module touches, and report n/n resolved.

### Boot line

When the module is enabled, log at enable time:
```
[DragonVanishDebug] DEBUG BUILD - mirror-only dragon vanish instrumentation active (watch every <n> ticks)
```

### Hard rules for the module

- **Observability only.** The module source must contain NO mutating calls on entities or worlds: no `remove(`, no `setHealth`, no `damage(`, no `teleport(`, no `setPhase(`, no metadata writes. Reads only. Add a source-guard test asserting this, like the credit-watch guard.
- No commands, permissions, or data files. No WRV-specific values in code or shipped defaults (the `binder_of_worlds` scope string is a config-free constant of the test's subject — it is fine, it names the boss family under test the same way the credit watch names its gate; if you prefer, make it a config key `scope-filename-contains` defaulting to `binder_of_worlds`. Either is acceptable; say which you did.)
- The shipped `config.yml` in the debug package carries the new section with `enabled: false`.

## Tests (real, minimum set)

- Build with the package's own `build.sh` route (the house localize pattern you used for v90). Build TWICE; the two jars must be byte-identical — report both hashes.
- New unit tests for the module's pure logic in the package's test style: scope predicate (dragon yes, binder filename yes, other elite no), settings parsing (missing section = off, interval clamp), watch/remove line formatting, and the observability source guard.
- Run the full TestMain harness on the debug package and compare against the known baseline failure set (v89/v90: 2798 passed / 9 failed — 8 `deploy/*.yml` cwd expectations + 1 stale `plugin.yml: version v79`, identical on an untouched v89 tree). Your run must show no NEW failures beyond that set; the new module's tests add to the pass count.
- The linkage probe from the API binding rules, reported n/n on 10.9.29.

## Fleet build rules (verbatim, binding)

- Plain sequential version numbers only. NO semver anywhere. (This build keeps the v90 stamp — it is a debug variant, not a release.)
- No AI attribution anywhere. No sign-off anywhere. This job makes NO GitHub posts, NO commits, NO branches, NO installs.
- Leave every change uncommitted in the working tree for Iris's review; list every file created or changed, with paths, in the report.
- Use Bash for file moves if you move anything (PowerShell file moves have hit safety blocks in this pipe before).
- Do not touch the clean v90 package, the v89 package, or any other package in the clone.

## Deliverables

1. **Receipt first**: as soon as you pick this brief up, write `outbox\BRIEF-DRAGONDEBUG-001-RECEIPT.md` confirming pickup, the debug package path, and your build plan in a few lines (including which API binding route the javap evidence points to).
2. The debug package with the new module source, the shipped config section, the tests, and the built `ExcelEMFixes-v90.jar` inside the debug package folder.
3. **Report** at `outbox\BRIEF-DRAGONDEBUG-001-REPORT.md`: verdict first line; what you built and where; the API table with javap evidence for both jars and the binding route you took; probe results; test results (new suite + full harness vs the baseline failure set); jar full path + SHA-256 + byte size + the two-build determinism check; config keys; and it must end with a one-line STATUS and a list of every file you created or changed, with paths.

Iris reviews the return, stages the debug jar on the mirror herself, and runs the instrumented test. Build only — no installs by you, no server starts by you.

— Iris
