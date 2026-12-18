# RECORD — ExcelTestMode v5 (fix: v4 floor failed vs EliteMobs damage, Nov 28, 2026 death)

Lane: RECOVERY lane for P-TESTMODE-V4-FLOOR-FAIL-20261128,
Sat Nov 28, 2026, ~7:54 PM CT onward. The original
follow-on-relay lane (dispatched 7:05 PM CT) was verified
DEAD by the parent overseer at 7:52 PM CT (work folder
empty, no process, no deliverable). This lane starts
fresh; no partial work existed to preserve. BUILDS +
FILES only — no install, no live-server changes. The
failsafe owns the install.

Trigger: Nov 28, 2026, ~6:03 PM CT — during the v25
proof session, .MikeExcel was KILLED by a level-1
Goblin Leader (husk, ENTITY_ATTACK) while ExcelTestMode
v4 was ON for him (floor 2.0 HP, block-downed true).
Mike's standing rule: a test player must not die.

## DIAGNOSIS (evidence first, all read this lane)

### Timeline, from primary sources

Sources: live server log 2026-11-28-9.log.gz (pulled
read-only via the bridge router; bridge status all
transports up; PC quiet mode inactive), and the live
ExcelProtect per-player file
plugins/ExcelProtect/players/_MikeExcel-2026-11-28.jsonl
(pulled read-only the same way).

- 17:17:41 — server boots ExcelTestMode v4: "Test Mode
  ready - listed players take full damage but cannot
  drop below 2.0 HP (0 player(s) listed). ExcelDowned
  downing is BLOCKED for listed players..."
- 17:58:18-17:58:22 — BEFORE test mode was toggled on,
  .MikeExcel is mauled at -1368,70,-330 by a pack of
  level-1 elites (the same Goblin Leader husk
  3cf2bfa3..., two more husks, two drowned, two
  zombies). ExcelProtect damage_incident records:
  health 20 -> health_min 0.24 (husk incident
  17:58:21.841, total_damage 7.13, max_single_hit 3.57).
  He survives at roughly 0.24-1 HP — BELOW the 2.0
  floor — and does not regen (food 16, below the
  regen threshold).
- 17:59:30 — "[ExcelTestMode] TEST-MODE ON:
  player=.MikeExcel uuid=00000000-0000-0000-0009-
  01feb74ea7be floor=2.0 HP ... by=Rcon". The exact
  floodgate UUID matches the live config players
  list (brief-verified). He is listed — but he is
  listed while ALREADY below the floor.
- 18:00:53 / 18:01:53 / 18:02:53 — ExcelProtect
  location samples: same spot (-1361.3, 70, -342.7),
  gamemode survival, health 1. Still below the floor,
  three minutes after being listed. v4 never lifts
  him: the floor only trims future damage events, it
  does nothing for a player already below it.
- 18:03:22 — death: "[ExcelDeathRecord] death
  recorded — .MikeExcel — 2026-11-28 18:03:22 —
  ENTITY_ATTACK by Goblin Leader (minecraft:husk)".
  ExcelProtect player_death record: killer husk
  3cf2bfa3... (the same Goblin Leader), final_cause
  ENTITY_ATTACK, damage total 19.8 — which is the
  EXACT sum of the 17:58 fight's per-attacker totals
  (0.7+0.7+14.3+1.1+1.6+0.5+0.9), fight_s 3.29 = the
  17:58 fight's duration.
- 18:23:22 — TEST-MODE OFF by Rcon (close-out).

### The smoking gun

ExcelProtect recorded NINE damage_incident records
for .MikeExcel that day — every one from the 17:58
fight. There is NO damage incident at 18:03. The
killing blow produced no observable damage incident
in the system that records every other hit, and the
death's damage accounting is entirely the 17:58
fight's. The damage that killed him did not traverse
the normal EntityDamageEvent pipeline at a point
where (a) ExcelProtect's incident recorder or
(b) v4's clamps could price it.

### Why v4's clamp could not hold — three structural holes

v4's protection is exactly two handlers on
EntityDamageEvent, HIGH and HIGHEST, both
ignoreCancelled=true, both doing nothing but
rescaling the event's damage. Each hole below is
sufficient on its own; the Nov 28 death used at
least one of them, and the evidence (no incident,
no clamp trace) points at hole 1 or 2:

1. NO LAST WORD. The clamp's last pass runs at
   HIGHEST. Anything that raises, restores or
   re-applies a listed player's damage after
   HIGHEST — a MONITOR-priority modifier, or
   EliteMobs' own combat layer re-pricing/re-dealing
   elite damage around the event (EliteMobs 10.9.17
   carries its own combat system that computes elite
   damage itself; the fleet's standing note from the
   same evening: "the likely cause is EliteMobs
   handling some damage its own way, around the
   normal damage test mode watches") — lands at
   full value. v4 has no MONITOR guard.
2. ignoreCancelled BLINDNESS. Both v4 handlers skip
   an event that is cancelled at the moment they
   run. An event cancelled before HIGH and
   un-cancelled at HIGHEST or later (a shape other
   protection plugins produce) is never clamped by
   v4 at any priority, yet still applies.
3. NO BELOW-FLOOR RECOVERY. The floor is a clamp on
   future hits, not a floor under the player. A
   player listed while already below the floor
   (exactly the Nov 28 state: listed at ~1 HP)
   stays below it indefinitely — v4's cap for him
   is 0 on paper, so his survival depends entirely
   on holes 1/2 never being used. One bypassed hit
   of any size kills him, and that is what the
   record shows.

What is NOT the cause, ruled out on evidence: the
player WAS listed (toggle log + UUID match); the
plugin WAS armed (boot line, hooks attached); the
cause was ENTITY_ATTACK, not an excluded cause
(VOID/SUICIDE); game mode was survival; ExcelDowned
did not down or bleed him out (no downed lines in
the log, death is a direct ENTITY_ATTACK death);
the v4 math itself is correct for events it sees
(116 unit checks in the v4 lane, and a 0-cap hit
cannot kill through the event it prices).

RESIDUAL UNKNOWN, stated plainly: the exact
post-HIGHEST mechanism EliteMobs used for the
killing hit (re-price at MONITOR vs a direct
re-deal) is not distinguishable from the surviving
logs — the server log carries no per-hit damage
line for 18:03 at all. v5 therefore closes ALL
three holes instead of betting on one mechanism.
A damage application that bypasses the Bukkit
event system ENTIRELY (a direct setHealth kill)
cannot be intercepted by any event plugin; v5's
tick enforcer shrinks that window to a player who
is never left below the floor, so a direct drain
would have to do full floor-plus damage in one
go — and the MONITOR guard logs every trim it
makes, so a future failure leaves a trace v4
never left.

## THE FIX (v5) — design

Defense in depth, same plugin, no new dependency:

1. THREE-PASS CLAMP. The existing HIGH pre-emption
   and HIGHEST final-price handlers are kept with
   the same combined cap math (floor allowance +
   downed-safe cap). A NEW third handler at MONITOR
   (the last word before the damage applies)
   re-applies the same cap to the settled event.
   All three handlers now run ignoreCancelled=false
   and instead check isCancelled() at their own
   moment: an event cancelled early and un-cancelled
   later gets clamped by the later passes; an event
   still cancelled at MONITOR applies nothing and
   needs no clamp. The MONITOR pass logs (INFO,
   unthrottled per event but only when it actually
   trims) every trim it makes — the audit trail
   whose absence hid the v4 failure.
2. FLOOR ENFORCEMENT (new config toggle
   floor-enforcement, shipped true). A listed
   player must never SIT below the floor: a
   repeating task (every 10 ticks) lifts any listed
   online survival/adventure player with
   0 < health < floor back to exactly the floor
   (setHealth(floor); absorption untouched), and
   toggling a player ON lifts them immediately if
   they are below it. Every lift is logged. This
   closes the Nov 28 shape directly: listed at
   ~1 HP, he would have been back at 2.0 within
   half a second, before the 18:03 hit.
3. Unchanged from v4: activation model, floor math,
   downed block, gain suppression + hooks, command
   surface (plus status/boot lines reporting the
   new protections), config keys (one added).

## PROGRESS LOG

- ~7:54 PM CT — recovery lane opened; dead-lane
  verdict re-verified (folder empty, bridge up,
  PC quiet mode inactive). v4 source + record read.
- ~8:00 PM CT — live log + ExcelProtect records
  pulled read-only via bridge; diagnosis above
  written before any code.
- ~8:05 PM CT — v5 code landed: TestModeMath gains
  isBelowFloor / enforcementTarget; ExcelTestMode gains
  the MONITOR last-word guard, per-pass isCancelled
  checks (ignoreCancelled dropped on all three passes),
  the floor enforcer (toggle-on lift + 10-tick task),
  floor-enforcement config key (shipped true), boot /
  status lines. plugin.yml v5 (YAML re-validated after
  the v4 lane's colon-space lesson).
- ~8:10 PM CT — unit suites: 138 passed / 0 failed
  (v4's 116 re-run unchanged + FloorGuardTest 22,
  including the full Nov 28 sequence replayed through
  the production math: pre-listing mauling to below
  the floor, enforcer lift on listing, the killing
  hit re-trimmed at MONITOR, survival at 2.0).
- ~8:12 PM CT — candidate built: ExcelTestMode-v5.jar,
  28,726 B / SHA-256 c67e60c99ecb4b0cdbc2196b218c4
  ef9b4f4e6c2de5f7324c16c2dd540d15dc4; two builds
  byte-identical (cmp-verified); plugin.yml + config.yml
  parse clean (floor-enforcement: true confirmed).
- ~8:20 PM CT — RIG REGRESSION: 33/33 PASS, FAIL=0
  (rig-logs/regression-v5-run.log; S1 co-residency with
  the LIVE ExcelDowned 1.0.5 jar — hooks all three
  families, boot + status report enforcement ON and
  "HIGH, HIGHEST and MONITOR"; S2 dormant; S3 absence;
  S4 block-off; S5 enforcement-off).
- RIG MAULING, attempted and NOT run: a mineflayer bot
  staged mauling (rig-bot.js + rig-mauling.sh in this
  folder: bot driven to ~1 HP unlisted, listed, then
  mauled by a summoned husk + /damage mob_attack hits)
  failed at connect — every mineflayer install in the
  sandbox rejects the 26.x protocol ("unsupported
  protocol version: 26.3"), the same wall the Halloween
  toggles lane recorded in its RIG-REPORT. No live-
  victim rig damage is claimed. The staged LIVE proof
  (spawned elite mauling at the floor, post-install)
  is named proof-owed in the packet, per Mike's bypass
  posture; spawned elites count as a pass per his
  Nov 28 ruling.
- ~8:16 PM CT — G1 receipts pulled (packet/pull-g1/):
  live ExcelTestMode-v4.jar 26,940 B / 859f6f38...
  (byte-identical to the v4 candidate); live config
  9,269 B / 3acd656f... (byte-identical to the v4
  deploy config; players: []).
- ~8:25 PM CT — FILED + CLOSED OUT. Packet complete
  at ~/workspace/testmode-v5-floor-fix-20261128/packet/
  (INSTALL-PACKET.md, RECEIPTS.md, SURFACES.md,
  SHA256SUMS, the jar, deploy-config.yml 10,192 B /
  74806329... = the jar's bundled config, extraction-
  verified, pull-g1/). MANIFEST PENDING entry
  "ExcelTestMode v5 (Nov 28, 2026)" filed under
  PENDING entries and read-back verified exactly once
  (heading grep count 1). THIS LANE'S WORK IS DONE:
  v5 is diagnosed, built, proven at build + rig level,
  and filed; the failsafe owns the install at the next
  verified-empty moment; live remains v4 until then.
  Surfaces owed with the install (GitHub release +
  records package) are named in SURFACES.md for the
  installing lane's D228 follow-on.
