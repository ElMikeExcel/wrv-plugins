# ExcelTestMode v5

**A fleet testing tool. Not a gameplay feature.**

ExcelTestMode is a small standalone Paper plugin that gives an
operator a *damage floor* for proof and test sessions: a player on
its list takes full, real damage — every hit fires and counts
exactly as stock, and combat state, aggro and heal mechanics
engage untouched — but the portion of a hit that would carry them
below the configured health floor (shipped 2.0 HP, one heart) is
trimmed, so the hit lands them exactly **on** the floor. A listed
player can be hurt, never killed, while a mechanic is being
measured. It exists so a staged test character can survive its own
measurement.

**v2 adds gain suppression.** While a player is on the list, they
gain *nothing* from mcMMO, Jobs or EliteMobs: each gain is blocked
at the source plugin's own cancellable XP/reward event, and every
blocked gain is written — with its exact amount — to a plain-text
suppression log in the plugin folder. A proof session reads the
award amounts from the log instead of reading the player's
progression before and after, and the player's real progression
never moves. Combat itself is untouched; only the gains stop.

## Why it exists

On Nov 27, 2026, a live-proof session on the Wink Reyes Valley
server staged the owner's own character against an EliteMobs boss
to measure the boss's combat-end heal. The character **died
mid-test**, the session lane driving the test was cut by a
scheduler timeout, and the account had to be restored from
baselines before it was safe to use again. The owner's proposal
the same night: a test mode where the test player still takes
damage but cannot die. A proof session's whole value is real
numbers — real hits, real combat state, real heal timings — so
the mode must not soften the fight; it may only refuse the death.
That is why the adjustment is a floor clamp and not a damage
reduction: damage that fits above the floor passes completely
untouched, and only the lethal excess is trimmed.

The v2 half exists because the floor alone was not enough. Proof
sessions still landed real progression on the test account —
mcMMO XP, Jobs XP, Jobs payments — and every session lane then
had to restore the drift from baselines. One store, the Jobs
database, is copy-baseline-only and cannot be file-restored at
all, so a lane's +1.88 Digger XP on Nov 28, 2026 was permanent.
The owner's direction that night: while in test mode, gain
nothing from Jobs, mcMMO or EliteMobs.

## History

This code shipped for one evening as the *test-mode module*
inside **ExcelEMFixes v31** (Nov 27, 2026). Mike's ruling the
same night: ExcelEMFixes is the EliteMobs fix pack, and test mode
fixes nothing — it is a fleet testing tool, so it does not belong
in the fix pack. **ExcelEMFixes v32** removed the module, and
this standalone plugin is the code's home from v1 on. v1 was the
floor alone; v2 (Nov 28, 2026) adds the gain suppression and the
suppression log. The floor's behavior is unchanged from v1.

## How the floor works

- A victim-axis `EntityDamageEvent` handler at **HIGHEST**
  priority (the TrainingWheels shield shape — the D208
  per-player mitigation precedent): it prices the event's
  **final** damage, after armour and resistance have settled
  it, and when a hit would break the floor it rescales the
  event's base damage through the event's own final/base ratio
  (plus one settle pass) so the settled hit lands the player
  exactly on the floor.
- The event is **never cancelled**. A player already at or below
  the floor takes 0-damage hits — the events still fire — until
  they heal back above it.
- No resistance/absorption effects are granted, no side
  channels, and **outgoing damage is never touched**.
- Causes `VOID` and `SUICIDE` are excluded by shipped default
  (configurable): no floor holds the void, and `/kill` is an
  operator's own act.
- There is no world scope: the player list is the scope.

## How the suppression works

One hook per source plugin, each attached **only when that
plugin is present and enabled** (soft dependencies — the plugin
loads cleanly when any of them is absent). Suppression applies
to listed players only, and only the gains stop:

| Source | Hook point | What is blocked | Log line |
|---|---|---|---|
| mcMMO | `McMMOPlayerXpGainEvent` (cancellable) | Skill XP | `source=MCMMO kind=XP detail=<skill> amount=<exact raw XP>` |
| Jobs | `JobsExpGainEvent` (cancellable) | Job XP | `source=JOBS kind=XP detail=<job> amount=<exact XP>` |
| Jobs | `JobsPrePaymentEvent` (cancellable) | Per-action money + points | `kind=MONEY` / `kind=POINTS`, `detail=<job>` |
| Jobs | `JobsPaymentEvent` (cancellable) | A batched payout buffered before test mode was switched on (backstop) | `detail=payout` |
| EliteMobs | `EliteSkillXpGainEvent` (cancellable) | Skill/class XP | `source=ELITEMOBS kind=SKILL_XP amount=<exact XP>` |
| EliteMobs | `EliteMobDeathEvent` at LOWEST — **not cancellable** | Kill rewards (loot items + currency) | `kind=KILL_REWARDS amount=EXCLUDED` |

The Jobs split is deliberate: in Jobs' own action flow,
cancelling the pre-payment event zeroes money and points but
does **not** stop the XP (the exp event fires later in the same
flow), so XP and money are hooked — and logged — separately,
with no double counting.

**EliteMobs kill rewards have no cancellable event.** The death
event is not cancellable, and EliteMobs generates and delivers
rewards inside its own listener from the dead elite's *damagers
table*. The public API exposes that table, so a listed player is
removed from it before any reward is rolled: no entry, no loot,
no currency. Because the roll never happens, no would-have-landed
amount exists — the log line records the exclusion with the
elite's name and level and the player's damage contribution, and
its amount is honestly `EXCLUDED`. Two consequences, disclosed:
the same exclusion also pre-empts the death-awarded skill XP for
that kill before its event can fire (so that XP is blocked
without an observable amount; the skill-XP hook still logs every
award that reaches the event), and other damager-table consumers
such as quest kill objectives see the same exclusion — the
intended posture for a player who must gain nothing. When a
listed player is the killer *and* the sole damager, the mob's
vanilla drops are also cleared and logged exactly
(`kind=VANILLA_DROPS`); a shared kill's drops are never touched.

### The suppression log

`plugins/ExcelTestMode/suppressed-gains.log` (name configurable),
plain text, one line per suppressed gain, grep-friendly:

```
2026-11-28T04:30:00.123Z player=MikeExcel uuid=7401bc22-... source=MCMMO kind=XP detail=SWORDS amount=485 reason=PVE
2026-11-28T04:30:01.002Z player=MikeExcel uuid=7401bc22-... source=JOBS kind=MONEY detail=Digger amount=1.88
2026-11-28T04:31:12.441Z player=MikeExcel uuid=7401bc22-... source=ELITEMOBS kind=KILL_REWARDS detail=Charred_Construct amount=EXCLUDED eliteLevel=50 damage=123.5 rewards=loot+currency
```

Every line carries the same first seven fields in the same order
— timestamp, player, uuid, source, kind, detail, amount — plus
optional trailing pairs. This log is the measurement oracle: the
kill-pair award and the weekend-rate math read their numbers
here, not from before/after progression reads.

## Use

The plugin ships **armed at boot** (`enabled: true`) with an
**empty list**: the floor handler and the gain hooks are
registered, and with nobody listed they change nothing for
anyone. Listing a player is what turns test mode on.

1. `/testmode <player> on` — list a player (console, or in game
   with `exceltestmode.admin`, default op). The toggle takes
   effect immediately; the boot log already named every gain
   hook that attached and every source plugin that was absent.
2. Run the test. `/testmode status` shows the floor, the listed
   players, the suppression state and the log file name;
   `/testmode <player>` reads one player.
3. `/testmode <player> off` — unlist. Toggles write through to
   `config.yml` (the `players` list, stored as UUIDs) so the
   list survives restarts, and every toggle logs one line
   (player, on/off, floor, ISO timestamp, issuer).

Remove the last player and everyone is back to stock behavior
exactly. Set `enabled: false` and restart for a hard off: the
plugin loads dormant and `/testmode` refuses every toggle with
the reason.

**v4 — the downed block:** while a player is listed,
ExcelDowned cannot down them (owner's ruling, Nov 28, 2026).
ExcelDowned downs a standing player when the damage event it
reads at HIGHEST priority has final damage at or above the
player's current health — a check blind to absorption hearts,
with no cancellable veto event. The v3 floor handler shared
that priority, so registration order decided whether the
clamp or the downing read the number first, and a listed
player at the floor carrying absorption could be clamped to
an allowance that still met their bare health. v4 clamps at
HIGH — one full priority before ExcelDowned's read — to the
tighter of the floor allowance and a downed-safe cap just
below the player's health, so the number ExcelDowned reads
is always strictly below health and its lethal test is
false; the HIGHEST clamp remains as the final-price pass.
`/testmode status` reports the block. Set `block-downed:
false` to restore exact v3 behavior (for a session that
deliberately tests ExcelDowned itself).

**Why this changed in v3:** v1/v2 shipped `enabled: false`, and
in that state onEnable returned before registering the handler
or the hooks — but `/testmode` kept answering through Bukkit's
default command executor, accepting toggles and reporting ON
while nothing was running (and `status` crashed on the
never-built suppression log). A live proof session ran on that
false report: gains landed in full, no suppression log existed,
and the floor was never live either. v3 makes the states
honest: armed (machinery registered, list gates per player) or
dormant (command refuses, says why). There is no third state.


**v5 - the floor actually holds:** v4 was on for .MikeExcel on
Nov 28, 2026 and he still died to a level 1 Goblin Leader.
The record showed he had been mauled before he was listed and
was already below the 2.0 floor when test mode was turned on.
v4 only trimmed future damage events. It never lifted a player
who was already below the floor. It also had no pass after
HIGHEST, and its two passes skipped events that were cancelled
at the moment they ran. The killing hit left no damage incident
in ExcelProtect at all. v5 closes all three holes. A third clamp
pass runs at MONITOR, the last word before damage applies, and
it logs every trim it makes. All three passes now check
isCancelled at their own moment instead of using
ignoreCancelled, so an event cancelled early and un-cancelled
later still gets clamped by the later passes. Floor enforcement
(new config key floor-enforcement, shipped true) lifts a listed
player who is sitting below the floor back to exactly 2.0 HP.
It checks every 10 ticks, and it lifts right away when a player
is toggled on. Unit tests 138 passed, rig regression 33 of 33.
The staged live proof is still owed. This has not been tested
in live play yet.

## Config (config.yml, shipped defaults)

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch. True = machinery armed at boot, the players list gates per player. False + restart = dormant: no handler, no hooks, and `/testmode` refuses toggles with the reason. |
| `floor-hp` | `2.0` | Health floor in HP (one heart). Valid (0, 100]; anything else falls back to 2.0. |
| `block-downed` | `true` | v4: while true, a listed player cannot be downed by ExcelDowned (pre-emption clamp at HIGH — see the Use section). False restores exact v3 behavior. |
| `floor-enforcement` | `true` | v5: lift a listed player who is below the floor back to it, checked every 10 ticks and on toggle-on. |
| `players` | `[]` | Protected players (UUIDs; a plain name also resolves at load). Managed by `/testmode`. |
| `excluded-causes` | `[VOID, SUICIDE]` | Damage causes the floor never applies to. |
| `debug` | `false` | Log every clamped hit. |
| `suppress-gains.enabled` | `true` | Suppression master switch (only matters while the plugin is enabled). |
| `suppress-gains.mcmmo-xp` | `true` | Block mcMMO skill XP for listed players. |
| `suppress-gains.jobs-xp` | `true` | Block Jobs job XP for listed players. |
| `suppress-gains.jobs-money` | `true` | Block Jobs money + points, including the payout backstop. |
| `suppress-gains.elitemobs-skill-xp` | `true` | Block EliteMobs skill/class XP for listed players. |
| `suppress-gains.elitemobs-kill-rewards` | `true` | Block EliteMobs kill rewards by damager-table exclusion. |
| `suppress-gains.log-file` | `suppressed-gains.log` | Suppression log file name, in the plugin's data folder. |
| `suppress-gains.log-to-console` | `false` | Also mirror each suppressed-gain line to the server log. |

No shipped default names any server, world, player or content —
the list starts empty on purpose.

## Dependencies

Paper API only at the core. mcMMO, Jobs and EliteMobs are
**soft dependencies** for the suppression hooks: each hook class
compiles against that plugin's API (mcMMO 2.3, Jobs 5.2,
EliteMobs 10.9) and is loaded only when its plugin is present.
ExcelDowned is a **soft dependency for load order only** (v4):
the downed block compiles against no ExcelDowned class and
works purely through the damage event; the softdepend just
documents the interop and fixes a deterministic enable order.
Paper 26.3 (API 1.13+ declaration), Java 21.
