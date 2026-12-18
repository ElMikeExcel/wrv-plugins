# ExcelLoginGrace 1.0.0 — SPEC

- **Decision:** D132 (Mike, Nov 19, 2026, 6:26 PM CST) + 6:27 PM addendum.
  Marvin's proposal (crashed in a mob-heavy EliteMobs area, relogged
  into instant aggro) APPROVED: on login/reconnect a player gets a
  10-second grace window in ALL worlds (Mike widened the fleet's
  EliteMobs-only recommendation to all worlds). Grace ends early on
  the player's first move or attack, so it protects a reconnect and
  cannot be used as a combat trick.
- **Nether precedent (D132 addendum, Mike's words):** "protection
  holds until the player hits something; the moment they hit something
  they can take damage again." Build to that pattern: while graced
  the player takes NO damage from any cause; the first attack they
  land ends the grace (the attack itself goes through), and from
  that moment incoming damage applies normally again.
- **Implementation choice:** a small NEW standalone plugin,
  ExcelLoginGrace 1.0.0. No existing plugin owns login damage
  immunity: ExcelDowned owns the downed state, ExcelProtect owns
  logging/rollback, ExcelTDGuard is Tower-Defense-scoped, and
  ExcelMobVeil owns mob-aggro veiling (a different mechanic — veil
  hides the player from mobs; grace blocks damage). A standalone
  plugin is the smallest reversible unit (remove the jar and the
  feature is off; no other plugin's code changes) and carries no
  dependency (no ExcelItems, no softdepend).
- **Nether-precedent source note:** no Excel plugin source on disk
  implements a Nether grace to copy — the build follows Mike's
  stated pattern (D132 + addendum) as written, not a recovered
  implementation. A bounded source grep (Nov 19, 6:35 PM) over the
  Excel build trees found no Nether-damage-immunity mechanic.

## Rules (all worlds, all damage causes)

1. On `PlayerJoinEvent` the player is granted grace until
   now + `grace-seconds` (default 10). A rejoin while graced
   restarts the window. A join message is sent (configurable,
   `message-on-join`, default true).
2. While graced, every `EntityDamageEvent` with the player as
   victim is cancelled — mob, player, fall, fire, lava, void,
   drowning, all causes. Mobs may still aggro and approach; their
   hits deal nothing.
3. Grace ends early on the player's FIRST MOVE (a
   `PlayerMoveEvent` whose from/to block coordinates differ;
   looking around does not count) or FIRST ATTACK (dealing
   damage via `EntityDamageByEntityEvent`, or firing a bow via
   `EntityShootBowEvent`). The triggering attack itself is NOT
   cancelled — it lands, and from then on the player can take
   damage again.
4. Teleports do NOT end grace (a teleport is server-directed
   movement, not the player's own move; the player still cannot
   move or attack without ending it, so there is no exploit in
   keeping it). Respawns do NOT grant grace — this is login-only
   per D132.
5. Grace state is in-memory only (no file, no persistence). A
   restart clears it; players rejoin and are granted fresh grace
   anyway. `PlayerQuitEvent` purges the entry. A 1-second sweep
   purges expired entries.
6. Config: `grace-seconds` (default 10, clamped 1–120),
   `message-on-join` (default true), `join-message` (default
   "Login grace: no damage for %seconds% seconds. It ends when
   you move or attack."), `debug` (default false).
   `/logingrace status [player]` and `/logingrace reload`
   (`excelgrace.admin`, default op).

## Explicitly NOT in this build

- No damage-type allow-list: every cause is blocked while graced
  (D132 says "a 10-second grace window", no carve-outs).
- No per-world or per-permission gating: Mike widened it to ALL
  worlds; there is no exempt-world list and no bypass permission.
- No grace on respawn, no grace on world change, no stacking
  with MobVeil (the two mechanics are independent; veil still
  hides, grace still blocks — they compose, neither depends on
  the other).
- No player-facing countdown or action bar — one join chat line
  only. No sounds, no particles.

## Verification

- Automated suite: pure-JVM `GraceState` + `GraceSettings` +
  `plugin.yml` guard tests (house Check harness, `run-tests.sh`).
- Mirror rig (D122 ship-it gate): candidate loads clean on the
  Homebase mirror (Done line, SEVERE 0, enabling lines) —
  `RIG-RESULTS.md`.
- Post-release proof (NOT a gate, per D122): a player logs out in
  a mob-heavy area, logs back in, stands still while a mob hits
  them (no damage), then moves (grace ends) — any player, Needs
  Testing. The in-client move/attack flow itself was NOT run on
  the mirror in this build (the rig is a load check only, per the
  G-4 convention); the automated suite covers the state machine
  and the listener wiring is pinned by source pins.
