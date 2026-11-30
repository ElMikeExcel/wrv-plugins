# CENSUS DIFF SUMMARY — EliteMobs content pack update window 20261130-1130

Method: full hash census of the live EliteMobs plugin folder taken on the PC before the
window (fs1130-census-pre.txt, 4,591 rows) and after it (fs1130-census-post.txt, 4,601
rows); the diff is fs1130-census-diff.txt in
~/workspace/wrv-install-queue/runs/20261130-1130-failsafe/. Every number below comes from
that diff file and the run record — nothing is estimated. (One census caveat from the run
record: data\player_data.db's hash was blank in the pre-census because the file was
live-locked; its size, 131,072 B, was recorded. It is not pack scope.)

## Totals
- Rows: 4,591 → 4,601 (+10)
- ADDED: 10
- REMOVED: 0
- CHANGED: 157

## ADDED (10)
- 7 new class-trial boss files under custombosses\adventurers_guild\class_trials\:
  class_trial_abyssal_servant.yml, class_trial_lich_phylactery.yml,
  class_trial_lich_wight.yml, class_trial_plague_carrier.yml,
  class_trial_shepherd_lamb.yml, class_trial_spirit_eidolon.yml,
  class_trial_summoner_servitor.yml — the player-visible new content of the hub v28 update.
- 2 fleet backup files created by the lockout restore:
  content_packages\adventurers_guild_hub.yml.bak-20261130-prelockout120 and
  content_packages\free_goblins_event_pack.yml.bak-20261130-prelockout120.
- 1 backup from the TEXT entry:
  custombosses\event_megapack_1\goblin_invader_summon_2.yml.bak-20261130-chestplatefix.

## REMOVED (0)
- Nothing was deleted from the EliteMobs folder by this window.

## CHANGED (157) — by scope
- custombosses\adventurers_guild\: 76 files (incl. the existing class_trials files).
- powers\adventurers_guild\: 76 files.
- customarenas\wood_league.yml: 1 file (the Wood League arena).
- content_packages\: both descriptors —
  adventurers_guild_hub.yml (872 → 925 B; dungeonVersion 26 → 28, lockout restored to 120)
  and free_goblins_event_pack.yml (944 → 1,846 B; version field added at 10, lockout
  restored to 120).
- nightbreak-changelogs.yml: 1 file (importer bookkeeping).
- custombosses\event_megapack_1\goblin_invader_summon_2.yml: 1 file — the TEXT entry's
  chestplate fix (CHAIMAIL_CHESTPLATE → CHAINMAIL_CHESTPLATE).

## Notable non-change
- Goblin pack content folders (custombosses\, customevents\, customitems\ under
  em_events_goblins_free): 0 files changed. The v10 content bytes were already live
  (early-access arrival, per the Nov 26 finding); this update caught the pack
  descriptor/version up from 0 to 10 only. Any wording that says the goblin bosses,
  powers, sounds or loot were "updated" in this window is not supported by this diff.
- Hub world folder (outside the plugin-folder census): em_adventurers_guild was
  re-imported by the v28 update — 47 files pre → 37 files post (live dimensions folder,
  per the run record).
