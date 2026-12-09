# ExcelTestMode v6 — Combat Mode — README / Full Record

**What is it?**
ExcelTestMode is the fleet's internal testing tool (not a gameplay feature).
v6 adds Combat Mode: a player already on the Test Mode list can be armed
for machine-style combat so the IrisBody test body can fight on command
during staged proofs. Design: Mike's direction, Dec 8, 2026 —
~/workspace/embodiment-design-20261208/combat-mode/DESIGN.md ("The body
doesn't need to be accurate for combat… a combat mode if you will… built
into your test mode… has to be togglable… maybe something you can set an
accuracy percentage on even").

**How do I use it?**
From the console (or as an operator):
- `/testmode <player> on|off` — list/unlist a player for Test Mode (v1–v5 behavior, unchanged).
- `/testmode <player> combat on|off` — arm/disarm Combat Mode for a listed player.
- `/testmode <player> combat accuracy <0-100>` — set the accuracy dial (100 = terminator; below 100 the body deliberately misses at the set rate).
- `/testmode status` — current state.

Arming is refused for players not on the Test Mode list ("Combat Mode only
exists inside a Test Mode session"). Arming/disarming sends the player a
plain chat marker — `[ExcelTestMode] COMBATMODE ARMED accuracy=<n>` /
`[ExcelTestMode] COMBATMODE DISARMED` — which the IrisBody mod reads as
its orders. Every ARM/REARM/DISARM/ACCURACY event is logged to the server
log and to `combat-mode.log` in the plugin folder.

**What does it require / cost?**
Nothing extra. It is a single jar swap from v5 in a normal verified-empty
install window. No purchases, no new dependencies (mcMMO, Jobs, EliteMobs
and ExcelDowned remain soft dependencies, hooked only when present).

**What happens to players' items / progress?**
Nothing. Combat state is session-scoped and in-memory only: default OFF,
never written to any file, and cleared when a player is delisted, quits,
or the server stops. Unlisted players cannot be armed at all. Accuracy is
clamped to [0,100]; NaN falls back to 100.0. All v5 protections (damage
floor, gain suppression for listed players) behave exactly as before.

**How do I turn it off?**
Per player: `/testmode <player> combat off` (or delist them). Globally:
the v3 hard-off still applies — set `enabled: false` in the config and
restart, and the command refuses toggles outright.

**What stays unchanged?**
Everything else on the server: no config values change except one added
`combat-mode:` block (default-accuracy 100.0, log-file combat-mode.log),
no player data, no other plugin, no gameplay rules. ExcelTestMode is an
internal fleet testing tool, so there are no player-facing surfaces for
this change: no What's New entry, no Guide knowledge, no in-game menus,
no announcement (same treatment as v1–v5).

**Status at this record (Dec 8, 2026):**
- Build verified: tests 157/157 pass (including 19 CombatModeTest checks);
  deterministic rebuild byte-identical to the shipped jar.
- Jar: ExcelTestMode-v6.jar — 34,488 B / SHA-256
  ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78
- Install packet filed (PENDING in the install queue MANIFEST):
  packets/v6/ in this package. The install itself is a separate
  verified-empty window; this record is not an install.
- Proof owed after install (separate ledger row, "Atom B"): a listed test
  player is armed from the console, the ARMED marker + accuracy dial are
  observed, combat-mode.log records the events, and disarm/delist/quit
  each clear the session state; then the staging hit-rate-vs-dial proof
  with the body, then the Binder clear re-run under Combat Mode.
