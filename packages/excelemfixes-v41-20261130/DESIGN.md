# ExcelEMFixes v41 — fall-return module: DESIGN

Mike's decision, Nov 30, 2026, 6:50 PM CT (card tap): "Do both:
switch now, module as the general guard." This lane is the MODULE.
The sanctum switch flip (allowExplosionBlockDamage) is a separate
lane; nothing here touches the sanctum descriptor.

## The defect (verified Nov 30, 2026 — Jester's report)

In the Primis Blood Temple sanctum the final boss's own fireballs
break the arena floor at point-blank range (the sanctum package
ships allowExplosionBlockDamage: true). The boss falls through its
own holes, is fall-damage-invulnerable, and ends up buried under
the arena — ExcelProtect streams show its height stepping
y=22 -> 16 over ~a minute, the final phase spawning at y=16, seven
blocks under its y=23 arena, frozen, never dying. The fight
softlocks: players cannot reach it, it cannot reach players.
Evidence: ~/workspace/jester-bug-20261130/REPORT.md.

The switch flip fixes that one arena's cause. This module is the
general guard for the whole class of failure: ANY EliteMobs boss
or elite that falls out of its arena mid-fight gets put back, so
no pack's terrain-breaking power, knockback quirk, or geometry bug
can softlock a fight this way again.

## Why the leash module does not already cover this

The leash module (D183) triggers on HORIZONTAL distance from home
(> 96 blocks). A boss that falls straight down through its own
arena floor barely moves horizontally — the specimen fell ~7
blocks almost directly below its spawn — so the leash never
engages. Fall-return is the complementary VERTICAL guard. The two
compose safely: a leash return deaggroes (the elite leaves
combat), which drops fall-return eligibility, so they never
double-handle; a fall-return teleports to the anchor, where the
leash distance is zero.

## Research (live jar first, per standing law)

Live artifacts pulled fresh Nov 30, 2026 ~6:51 PM CT via bridge:
- plugins/ExcelEMFixes-v39.jar — 814,577 B / SHA-256
  6d16f021095b3dcac333572e2c419da5eade0d2c59f6335752550a7ae323512b
  (byte-identical to the v39 candidate: live lineage = v39 tree).
- plugins/ExcelEMFixes/config.yml — 116,060 B; contains no
  "fall-return" key (insertion premise holds); its only top-level
  section is modules:, ending at EOF inside the test-mode block,
  so the new block appends at EOF.
- plugins/EliteMobs-10.9.10.jar (the 10.9.17 test build) —
  14,618,592 B / SHA-256
  594c74bb9655281b7d027efb1a5751b20728cf07c5794ab6433e6391f2df5b58.

API facts read from the live jar with javap (and confirmed present
in the pack's compile-time EliteMobs jar, the fleet's standing
posture — compile against libs, verify against live):
- EliteEntity.getSpawnLocation() — every elite carries the
  location it spawned at.
- CustomBossEntity.getPersistentLocation() — the PLACED point for
  custom bosses (regional / instanced / phase), stable across
  phases and respawns. This matters: the specimen's final phase
  spawned at y=16 (a phase spawns where the previous phase died),
  so a per-spawn anchor would have followed the boss down and seen
  a drop of zero. The persistent location stays at the arena.
- EntityTracker.getEliteMobEntities() — the live elite registry
  the leash poll already iterates.
- EliteEntity.isInCombat() / hasDamagers() / getHealth() — fight
  state and health, readable without touching anything.
- EliteMobSpawnEvent — the spawn hook the leash bridge uses to
  record anchors.

## Anchor rule

- CustomBossEntity: getPersistentLocation() when non-null, else
  getSpawnLocation().
- Any other elite: getSpawnLocation().
Recorded on EliteMobSpawnEvent and lazily on first poll sight
(the leash module's pattern). Anchors are per tracker key (EM's
elite UUID — for regional bosses a persistent identity, NOT the
Bukkit entity UUID; the leash module's rig-found lesson).

## Detection rule (the poll, default every 10 ticks)

An elite is a RETURN CANDIDATE only while ALL of these hold:
- its body is valid and alive, in the same world as its anchor;
- it is IN COMBAT: EM isInCombat(), or damagers present, or a
  Bukkit target set (a wandering non-combat elite never triggers);
- it is not a flying kind: entity type not in the flying set
  (ghast, blaze, phantom, bee, bat, allay, vex, ender dragon,
  wither), gravity on, not riding a vehicle;
- its boss file is not in excluded-boss-files (owner escape hatch
  for a boss designed around dropping between floors);
- its world is in worlds, when that allowlist is non-empty.

For a candidate, drop = anchorY - bodyY:
- Below threshold: drop >= y-drop-threshold (default 6.0; the
  specimen's drop was 7).
- VOID fast path: bodyY <= world min height + void-margin
  (default 2.0) AND drop >= threshold: return immediately, no
  sustain window — nothing legit fights from the void band.
- Otherwise the elite must stay below threshold CONTINUOUSLY for
  sustain-millis (default 3000) while:
  - drifting no more than drift-allowance blocks horizontally
    (default 2.5) from where the window started — more drift
    restarts the window (it is navigating, e.g. a designed
    descent or a boss pacing a lower floor);
  - and at decision time no player is within player-near-radius
    blocks 3D (default 6.0) — if players are right there, the
    fight is reachable where it stands and is left alone (the
    window keeps aging; it fires only if the boss is still
    stranded below after the players are no longer near).

On RETURN: teleport the body to the anchor (its own current
yaw/pitch kept), zero its velocity and fall distance. NOTHING
else is touched: health is exactly preserved, damagers/target/
phase state are EliteMobs' own and are never cleared or reset —
the fight continues from the top of the arena.

Per-fight limits: after a return, a cooldown (default 10 s)
before the same elite can be returned again, and at most
max-returns-per-fight returns (default 5) per fight; the counter
resets after the elite has been out of combat continuously for
30 s. A capped elite is logged once and left alone — the module
never fights a designed mechanic forever.

## Observability

Every return logs one INFO line (boss file or entity type, world,
from/to, drop, health before/after — read across the teleport so
the unchanged health is on the record) and, when log-returns is
on (default), appends the same line to fall-return-returns.log in
the plugin data folder. The cap-hit is logged once per fight.

## Config (modules.fall-return — all generic, zero WRV content)

enabled (module toggle), y-drop-threshold 6.0,
check-interval-ticks 10, sustain-millis 3000, drift-allowance 2.5,
player-near-radius 6.0, cooldown-millis 10000,
max-returns-per-fight 5, fight-reset-millis 30000, void-margin
2.0, excluded-boss-files [], worlds [], log-returns true,
debug false.

## Version + lineage

v40 is already built by the ghast-settle lane (mount settle fix;
jar 817,139 B / 3b781a8e..., rig-verified, not yet filed). This
build is v41, based on the v40 tree, so the jar is a superset:
v39 -> v40 (settle) -> v41 (fall-return). The packet states the
ordering plainly for the failsafe.
