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
no announcement (same treatment as v1–v5). See SURFACES.md.

**Status at this record (updated Dec 8, 2026, after the plugin.yml fix):**
- Combat Mode substance verified (Atom A, FO-DROP-1796793226025):
  157/157 tests passed on the original v6 build; deterministic rebuild
  byte-identical. Original jar: 34,488 B / SHA-256
  ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78.
- Staging proof passed (Atom B, FO-DROP-1796793226026): IrisBody rebuilt
  against v6; staging proof 7/7 legs PASS, including hit-rate vs the
  accuracy dial (dial 100: 10/10 gated swings on a spawned ender dragon;
  dial 50: landed ratio 0.54 over 50 gated swings) and disarm refusal.
- PACKAGING DEFECT FOUND AND FIXED (FO-DROP-1796794291159): the original
  v6 jar's plugin.yml carried the Combat Mode paragraph as an unquoted
  multi-line plain scalar after the permissions block, so SnakeYAML /
  Paper refused to load the plugin (InvalidDescriptionException) and the
  first install attempt rolled back to v5. Fix: the description is now a
  YAML block scalar (`description: |`) containing all paragraphs; no
  other keys changed. A new PluginYmlParseTest (12 checks: raw SnakeYAML
  parse + Bukkit PluginDescriptionFile parse, incl. description contains
  "Combat Mode (v6") guards it. Tests now 169/169 pass.
- CURRENT JAR (the one installed live): ExcelTestMode-v6.jar — 34,547 B /
  SHA-256 99cf7211878c91ac43e0839aba48ebc21a8445a1b860e462f34ba018663ab8c4.
  Rebuild deterministic (two consecutive builds byte-identical);
  jar-internal plugin.yml parse-verified.
- INSTALLED LIVE Dec 8, 2026 (install failsafe run 20261208-2337):
  v5 jar renamed to ExcelTestMode-v5.jar.bak-20261208-prev6, combat-mode
  config block appended only (live players list preserved), exactly one
  ExcelTestMode jar in the census. Install packet: packets/v6/ in this
  package (includes INSTALLED.txt).
- This record package was first deposited as draft PR #374 with the
  original (defective) jar and pre-install status; this update commit
  corrects the package to the fixed jar, the 169-test record, and the
  installed-live status.
