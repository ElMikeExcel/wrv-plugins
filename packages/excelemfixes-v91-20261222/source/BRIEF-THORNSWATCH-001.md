# BRIEF-THORNSWATCH-001 — Build the `thorns-hit-watch` module for ExcelEMFixes v91 (Dec 22, 2026)

From Iris. Build under Mike's Dec 22, 2026 grant: Duet / Claude Code has full access; Iris stays main and reviews your return before anything installs. **Build + tests + report only. NO installs. NO GitHub posts. Do not start, stop, or touch the live server or the mirror server.**

## Why this exists (short version; full trace in the ref file)

Read `REF-THORNS-TRACE.md` in the inbox next to this brief before building. Summary: in our Binder of Worlds tests, the phase dragon repeatedly vanished at its perch with Thorns 10 test armor worn, and never vanished thorns-free. But the code trace (TRACE.md §2) proves a single thorns proc computes to only ~0.28% of the phase max HP for this config — about 3 orders of magnitude short of the damage needed to enter EliteMobs' dragon DYING branch (`livingEntity.getHealth() - damage < 1.0` in `EliteMobDamagedByPlayerEventFilter.onEliteMobAttacked`, which cancels the event, sets the dragon DYING, and schedules `EliteMobDeathEvent.callAndRemove` exactly 200 ticks later — the exact signature captured on tape). No log anywhere records a damage amount for the killing moment: the credit-watch only reports class-loot bosses, and the dragon-vanish-debug module watches removals, not damage events. **This module is the missing instrument: it logs every damage event against elites with amounts, so one instrumented reproduction names the exact event and damage that enters the DYING branch.**

## Base package and version

- Base: copy the existing package `C:\Users\MikeExcel\wrv-git\wrv-plugins\packages\excelemfixes-v90-debug-20261222\` (the v90 DEBUG tree, which already carries `class-loot-credit-watch` and `dragon-vanish-debug`) to a NEW package `packages\excelemfixes-v91-20261222\`. The clean v90 package and the v90-debug package stay byte-untouched.
- This build is **v91**: `plugin.yml version: v91`, jar name `ExcelEMFixes-v91.jar`, following the existing package layout. Mark the package records (BUILD-RECORD / CHANGELOG / SOURCE headers, following the v90-debug precedent) as an observability build carrying the three watch modules, based on the v90-debug tree.
- Leave everything **uncommitted** in the working tree. Do not create or switch branches. (The clone is on `record/excelemfixes-v90-20261222`; leave git state exactly as found.)

## The build: `thorns-hit-watch`, a new ExcelEMFixes module

Follow the existing module pattern (`class-loot-credit-watch` and `dragon-vanish-debug` are the models: FixModule wiring, one import + one line in ModuleRegistry, pure settings/lines classes, EM types isolated in one listener class loaded only when EliteMobs is present).

1. **Module id `thorns-hit-watch`**, own config section `modules.thorns-hit-watch`. **Default OFF** (`enabledByDefault()` false; a missing section or key is OFF). No WRV hardcoding: scope and thresholds are config-driven.
2. **Listener A — EliteMobs API damage event.** Listen to `EliteMobDamagedByPlayerEvent` at **MONITOR** priority, only when the module is on. For each event, log one line carrying:
   - server tick (`Bukkit.getCurrentTick()`) and wall time,
   - elite identity: EM name (color-stripped), boss config filename if a CustomBossEntity, phase number if a PhaseBossEntity, whether the living entity is an EnderDragon,
   - damager: player name (or damager description the API exposes),
   - **damage amount** from the event (this is the value EM's filter reads for the DYING-branch check — the number we have never captured),
   - the elite's tracked HP at event time and max HP (`EliteEntity.getHealth()` / `getMaxHealth()`, behind the living-entity guard the dragon-vanish-debug job established: only call `getHealth()` when `getLivingEntity() != null`, otherwise print `unavailable(...)`),
   - computed `remainingAfter = hp - damage`,
   - the damager's **total worn thorns level** (sum of vanilla `Enchantment.THORNS` levels over the player's armor contents — plain Bukkit API) when the damager is a player, else `-`.
   - Verify every accessor against the real jars (javap, compile 10.9.10 + publisher 10.9.29) before using it, exactly as the previous two jobs did. If the EM event does not expose something (e.g. a DamageCause), say so in the report — do not guess. Bind directly where signatures match both jars; reflection only where forced, and report it.
3. **Listener B — Bukkit damage events.** Listen to `EntityDamageByEntityEvent` AND `EntityDamageEvent` at **MONITOR** priority. When the victim resolves to an elite (via `EntityTracker.getEliteMobEntity`, read-only), log one line carrying: tick, elite identity (as above), **DamageCause**, damager identity (entity type + player name when a player or a player-owned projectile), **base damage and final damage** (`getDamage()` at MONITOR is the final value; also log `getOriginalDamage(DamageModifier.BASE)` if cheap), elite tracked HP/max as above, and the damager player's total thorns level when applicable. **THORNS-cause events are always logged, even when tiny** — the proc rate and amounts are part of the evidence. (Note: EM fires its synthetic thorns hit through its own caller, so it may or may not cross the Bukkit bus; Listener A is the guaranteed capture for it. Log both layers; duplicates between A and B are acceptable and expected — Iris correlates by tick.)
4. **The loud marker.** When a single event's damage satisfies the DYING-branch entry condition for the victim elite — `hp - damage < 1.0` using the tracked HP read at that event — emit an unmissable line beginning `[ThornsHitWatch] DYING_ENTRY` carrying the full event context (layer A or B, cause if known, damager, damage, hp, max, elite identity). This is the line the whole investigation is built to capture. For EnderDragon victims use exactly EM's condition; for other elites the same arithmetic is fine (it marks a one-shot event).
5. **Scope config.** Key `scope` with values `all-elites` (default), `phase-bosses`, `dragons`. Applies to both listeners (THORNS-cause events against any elite are logged under every scope — they are the subject of the investigation). Out-of-scope events log nothing.
6. **Observability ONLY.** MONITOR priority everywhere; the module never modifies, cancels, or re-fires any event; never sets damage, health, or phase; generates/moves no loot. Include the same style of observability source-guard test the dragon-vanish-debug job used (no `setDamage`, `setCancelled`, `setHealth`, `remove(`, etc. anywhere in the module's sources, outside test code).
7. **Boot line.** When enabled, log one line at enable: `[ThornsHitWatch] thorns-hit-watch active (scope=<scope>)` so a mirror boot proves the instrument is live. When the module is enabled in config but EliteMobs is absent, log one INERT line and do nothing else.

## Fleet build rules (verbatim, binding)

- Plain sequential version numbers only (v91 here). NO semver.
- Every plugin ships a plain-language README Q&A in the same pass (what it is, how to use it, requirements/costs, what happens to player items, how to turn it off, what stays unchanged) — follow the v90 package's README treatment for the new module.
- Changelog entry in the package's existing format, same pass.
- No AI attribution anywhere. No sign-off. This job makes NO GitHub posts and NO installs.
- Tests must be real and headless, same harness as the v90 jobs.

## Tests (real, minimum set)

- Settings: defaults OFF, scope default `all-elites`, missing section/keys degrade to OFF/defaults, bad scope value degrades to default with no crash.
- DYING_ENTRY condition math at Binder scale: hp 845,571,686,400 with damage 3,131,746,987 → NO marker (the code-traced thorns proc); damage 845,571,686,400 → marker; damage exactly hp - 1 → NO marker (condition is `< 1.0` on hp - damage, so hp - damage = 1.0 does not enter); damage hp - 0.5 → marker.
- Line formats: exact-string checks for the layer A line, layer B line, THORNS line, DYING_ENTRY line, and boot line, including boss-scale numbers printed without exponents/grouping (follow the dragondebug formatting convention).
- Thorns total: a stub armor set summing Thorns levels (e.g. 10+10+10+10 = 40; 3+3+3+3 = 12; empty = 0).
- Scope checks: dragon in scope under every scope value; phase boss out of `dragons` scope; plain elite out of `phase-bosses` scope; THORNS events bypass scope as specified.
- Observability source guard over the module sources (as in §6).
- Shipped config.yml parses (SnakeYAML) with the new section present, `enabled: false`, `scope: all-elites`; registry lists the module.
- Full TestMain: no new failures vs the v90-debug baseline (2881 passed / 9 failed, the named baseline set). Report the diff explicitly.
- EM linkage probe against 10.9.29 (and 10.9.10) for every EM member used, like the previous jobs.

## Deliverables

1. **Receipt first**: as soon as you pick this brief up, write `outbox\BRIEF-THORNSWATCH-001-RECEIPT.md` confirming pickup, the design source (this brief + REF-THORNS-TRACE.md), and your build plan in a few lines. (Use Bash for file moves if you move anything — PowerShell file moves have hit safety blocks in this pipe before.)
2. The module source in the new v91 package (uncommitted), the built jar (full path + SHA-256 in the report), changelog entry, README Q&A — all in the same pass. Build determinism check (two builds byte-identical) as in the previous jobs.
3. **Report** at `outbox\BRIEF-THORNSWATCH-001-REPORT.md`: verdict first line; the API surface actually used (and every approximation or unavailable value, with why); config keys with defaults; test command + full results including the baseline diff; jar path + SHA-256; and it must end with a one-line STATUS and a list of every file you created or changed, with paths.

Iris reviews the return, verifies the jar herself, then runs the instrumented reproduction on the mirror herself. Build only — no installs by you, no server starts by you.

— Iris
