# Website texts — staged for the v50 surfaces pass

Status: STAGED Dec 3, 2026 with the ExcelEMFixes v50 build. Publication route: the post-install surfaces lane publishes these on the wrv-site (Homebase native git, same as the v46/v49 passes) once the install is live. No em dashes in player-facing copy.

## What's New entry (website)

Title: Dungeon armour sets, the Vault, and a new name for your rewards chest
Date: December 3, 2026

The armour that dungeon bosses drop now counts as real gear sets. Wearing pieces of the same dungeon family gives set bonuses, starting with the packs already out and growing as new dungeons open.

Some authored pieces never actually dropped. Once you own every piece of a set that does drop, the missing pieces are sent to your rewards chest so the set can always be finished.

New: the Vault. Boss kills now bank per boss and never expire. On Wednesdays and Sundays, 30 banked kills of a boss lets you pick one piece of that boss set you are still missing.

Your rewards chest has a new command name: /rewardschest. The old /bossrewards still works.

## ExcelEMFixes plugin page — lines to add under the gear-sets coverage

- Farmable gear sets (v50): the ladder packs' dropped armour families are registered as sets with small bonuses (capped at about 5 percent, damage and survival only). Sets switch on automatically when their pack releases.
- Unwired-slot grants: pieces a pack authored but never wired to a drop are delivered through the rewards chest once a player owns every dropping piece of the set.
- The Vault: per-boss kill counters that never expire; on Wednesdays and Sundays, 30 banked kills buys a pick of one missing piece of that boss's set, delivered through the rewards chest.
- Class-loot packs (Hallosseum, Beasts Sanctuary) match pieces by EliteMobs' stamped template identity, so randomised class loot still counts toward the set.

## ExcelBossTrial plugin page — line to add

- 0.5.10 renames the rewards chest command to /rewardschest; /bossrewards keeps working as an alias.
