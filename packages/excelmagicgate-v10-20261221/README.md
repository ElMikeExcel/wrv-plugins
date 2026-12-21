# ExcelMagicGate — plain-language Q&A

## What is this plugin?
ExcelMagicGate is the bridge between the guild seal stages and the
Magic plugin on Wink Reyes Valley. It watches how many seals the
guild has opened, applies each Magic stage's settings when it
unlocks, keeps every mage's wand rank matched to what they have
earned, fills in missing spells for their rank, and carries the
wand safety nets (owner repair + the wand-loss restore net).

## What changed in 0.3.6?
Only how chatty the server log is. Before 0.3.6, every 60-second
watch sweep wrote a `Rank reconcile (watch sweep: ...)` line to
the log even when nothing changed — hundreds of lines a day,
including all night with nobody online. From 0.3.6, that summary
line is written only when a sweep actually did something: stepped
a wand up, demoted a wand, or demotions are still pending.

## Is anything about the game different?
No. Ranks, spells, mana, seals, stages, and the wand safety nets
all work exactly as in 0.3.5. The reconcile still runs on the
same schedule and still does the same work; only the log line
is gated.

## Can I still see the reconcile summary?
Yes. The summary is still updated in memory on every sweep.
`/magicgate status` shows it as "Last reconcile:", and
`/magicgate reconcile` shows the run it just did. Nothing was
removed — it just is not printed to the log every minute.

## What is the new config key?
`floor-reconcile.log-sweep-summary`, default `false`.
- `false` (default): the summary line logs only on change
  (stepped up + demoted + demotions pending > 0).
- `true`: the old behavior — the line logs on every sweep.
The fix works with the jar swap alone, because the code default
is `false` when the key is absent from the live config. Adding
the line to the live config just makes the knob visible.

## How do I turn features off?
Each feature has its own switch in config.yml and all of them
stay as they were: `enabled` (whole bridge), `floor-reconcile.enabled`,
`wand-owner-repair.enabled`, `wand-owner-repair.restore-missing-bound.enabled`
(the 0.3.5 wand-loss restore net), and `earning.enabled`.
0.3.6 adds no new feature to turn off — only the log key above.

## What happens to players' items and data?
Nothing. 0.3.6 touches no wand, no player data, no earned.yml
ledger, and no stage packet. Wands keep their owner, spells,
and rank exactly as before.

## What stays unchanged?
Everything else: the seal watch, stage applies, rank reconcile
(up and down), the spell-inventory sync, wand lore, the
wand-owner repair (0.3.4), and the wand-loss safety net (0.3.5)
— including its `wand-owner-repair.restore-missing-bound`
config block, which is still in the bundled config.

## What changed in 0.3.8?
Only where MagicGate reads guild seals. The seal watch now reads seals from the guild-gate module inside ExcelEMFixes (the standalone route is still tried first); the retired standalone ExcelGuildGate plugin is no longer needed. ExcelEMFixes joins the softdepend list. Nothing about stages, wands, spells, ranks or the wand safety nets changes, and no config or data files changed. See CHANGELOG-0.3.8.md for the build record.

## How do I turn it off?
Disable the guild-gate module in ExcelEMFixes and MagicGate falls back to the standalone route; there is no separate switch for the companion route.

## What changed in v10?
The wand-loss safety net's "is the bound wand carried?" check. The old check compared the wand item rebuilt from Magic's mage record against the items in the player's inventory and only counted an exact match — but a live wand's data changes constantly (its mana timestamp, its active spell, its credited-cast lore), so a wand resting in a storage slot (for example slots 30 or 35) could read as "not carried" even though it was sitting right there. The check now reads the identity off the live items themselves — wand template, owner id, and wand id — and counts the wand as carried when those agree. A second wand that is not the bound wand can no longer stand in for it, either: the carried verdict is about the bound wand itself. See CHANGELOG-v10.md for the build record.

## Does v10 change anything for players?
No new behavior a player can see. A carried bound wand is left exactly as it was (the mirror proof showed the item byte-for-byte untouched), and a genuinely missing bound wand is still re-issued exactly once by the wand-loss net, from Magic's mage record, the same as v9.

## What happens to players' items and data?
Nothing changes hands. No wand, player file, earned.yml ledger, or stage data is edited by the fix itself; the net only ever re-issues a wand that is truly absent, as before.

## How do I turn it off?
The same switches as before: `wand-owner-repair.restore-missing-bound.enabled` turns the restore net off, and `floor-reconcile.enabled` turns the rank reconcile off. v10 adds no new switch.

## What stays unchanged?
Everything else: the seal watch, stage applies, rank reconcile (up and down), the spell-inventory sync, wand lore, the wand-owner repair, and the ender-chest rule — a wand in an ender chest still does not count as carried, by design.
