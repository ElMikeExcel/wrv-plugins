# ExcelEMFixes v91 — CHANGELOG

Single-version increment v90 -> v91. v91 is an observability build:
the v90-debug tree (class-loot-credit-watch and dragon-vanish-debug)
plus one new module, thorns-hit-watch. All three watch modules ship
OFF. Built Dec 22, 2026 for review (BRIEF-THORNSWATCH-001); not
installed.

## Added
- Module `thorns-hit-watch`, shipped OFF (no commands, no
  permissions, no data files). It logs every damage event against
  EliteMobs elites with its amount, so one instrumented reproduction
  names the hit that enters EliteMobs' dragon DYING branch
  (`health - damage < 1.0`):
  - `HIT layer=A`: EliteMobs' `EliteMobDamagedByPlayerEvent` at
    MONITOR, with the damage EliteMobs reads back for the DYING
    check, crit, class-ability bonus, cancelled and dying flags.
  - `HIT layer=B`: Bukkit `EntityDamageByEntityEvent` and
    `EntityDamageEvent` at MONITOR for tracked elites, with the
    DamageCause, damager, base, current and final damage.
  - Every line has the tick, wall time, elite name, boss file, phase
    number, dragon flag, tracked HP and max, `remainingAfter`, and
    the attacking player's total worn Thorns level.
  - `THORNS` lines replace `HIT` for Thorns-cause events. They are
    logged under every scope.
  - `DYING_ENTRY`: an extra warning line when one event's damage meets
    the DYING-branch condition against the tracked HP at that event.
  - Boot line `[ThornsHitWatch] thorns-hit-watch active
    (scope=<scope>)`. One INERT line when it is enabled without
    EliteMobs.
- Config: section `modules.thorns-hit-watch` with `enabled: false`
  and `scope: all-elites` (also `phase-bosses`, `dragons`; a bad value
  falls back to `all-elites` with a warning).
- Observability only. All listeners run at MONITOR and only read. A
  source-guard test asserts that the module contains no mutating
  calls.

## Changed
- Version stamp v90 -> v91 (`plugin.yml`, `ExcelEMFixes.VERSION`,
  jar name `ExcelEMFixes-v91.jar`).

---- v90 debug variant changelog (unchanged below) ----

# ExcelEMFixes v90 DEBUG VARIANT — CHANGELOG

Mirror-only debug variant of v90 (BRIEF-DRAGONDEBUG-001, Dec 22,
2026). It is not a release: the version stamp stays v90, it is never
committed, and it is never installed live.

## Added (debug only)
- Module `dragon-vanish-debug`, shipped OFF (no commands, no
  permissions, no data files). It instruments the Binder of Worlds
  dragon that vanishes at its perch:
  - WATCH line every `watch-interval-ticks` for each EnderDragon in
    every loaded world: phase, Bukkit health/max, EM health,
    position, and the world's DragonBattle state.
  - EM_REMOVE (with EliteMobs' RemovalReason) and EM_DEATH, scoped to
    dragons and to boss config filenames containing
    `scope-filename-contains`.
  - BUKKIT_DEATH and BUKKIT_REMOVE (with EntityRemoveEvent.Cause),
    for EnderDragons only.
- Config: section `modules.dragon-vanish-debug` with
  `enabled: false`, `watch-interval-ticks: 20` and
  `scope-filename-contains: "binder_of_worlds"`.
- Observability only. All listeners run at MONITOR and only read.
  A source-guard test asserts that the module contains no mutating
  calls.

---- v90 changelog (unchanged below) ----

# ExcelEMFixes v90 — CHANGELOG

Single-version increment v89 -> v90 on the cumulative ExcelEMFixes
lineage. v90 is v89 plus one new module, class-loot-credit-watch,
shipped OFF. Built Dec 22, 2026 for review; not installed (no
install packet in this package).

## Added
- Module `class-loot-credit-watch` (no commands, no permissions, no
  data files). On each death of an instanced boss whose config has
  classLoot on (and EliteMobs' global class loot on), it writes one
  log line per damager: boss id and name, player, recorded damage,
  encounter max health, the denominator's source, the damager's
  share, PASS/FAIL/UNKNOWN against the gate, and the damager's
  dungeon lockout state for that kill (FRESH / ALREADY_LOCKED /
  NONE / UNKNOWN). Makes EliteMobs 10.9.29's silent class-loot
  contribution gate (`ClassLootCoverage.dropLoot`: recorded damage /
  encounter max health >= 0.1) visible in the log.
- Optional player warning (`warn-players`, default false): each
  damager who FAILED the gate and was freshly locked out by the kill
  (or whose lockout state cannot be read) gets one chat message with
  their exact share and the required share.
- Config: new section `modules.class-loot-credit-watch` with
  `enabled: false`, `gate-share: 0.1`, `warn-players: false`,
  `warn-message: "..."`.
- Core: `FixModule.enabledByDefault()` (default true). The core now
  uses it when `modules.<id>.enabled` is absent; only
  class-loot-credit-watch returns false, so a live config without
  the new section keeps the module off. Every other module's
  behaviour is unchanged (they all still default to true).

## Unchanged / safety
- Observability only: the module generates, moves and duplicates no
  loot, changes no loot, damage or lockout behaviour, and never
  cancels or modifies any event (MONITOR priority, read-only).
- EliteMobs stays a softdepend; the module's EliteMobs-typed listener
  is loaded only when EliteMobs is present and enabled.
- No other module's source changed. Compile baseline unchanged
  (EliteMobs 10.9.10 compile jar); `getEncounterMaxHealth()` (10.9.29)
  is bound by reflection and degrades to "share unavailable" when
  missing.
- Rollback = restore the v89 jar; the new config section can stay
  (harmless) or be removed.

## Tests (local Windows build, Dec 22, 2026)
- ClassLootCreditWatchTest: 95/95 PASS (Binder scale: exactly 10%
  PASS, 9% FAIL, 11% PASS; zero damagers; zero/unavailable
  denominators; toggle off; scope; warnings; settings; shipped
  config; observability source guard).
- Full run-tests.sh: TestMain 2798 passed / 9 failed — the same 9
  pre-existing harness failures as v89 (8x deploy/*.yml cwd + 1 stale
  v79 version expectation); failure set identical to an untouched
  v89 baseline run on the same machine. Gear-set suites all pass.
- API linkage probe: all 12 EliteMobs members used resolve on the
  publisher EliteMobs-10.9.29.jar; getEncounterMaxHealth found.
- Build deterministic: two consecutive builds byte-identical.
