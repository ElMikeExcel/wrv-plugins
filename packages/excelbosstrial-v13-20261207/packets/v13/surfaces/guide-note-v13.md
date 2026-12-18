# ExcelGuide knowledge note for ExcelBossTrial v13.
# Filed as a MANIFEST TEXT entry: append the note below at the
# END of the ExcelBossTrial chunk (all-plugins-5) text in
# plugins/ExcelGuide/knowledge.yml, .bak first, then `guide reload`.
# Jar installed + boot-verified Dec 7, 2026 (failsafe 20261207-1022).

--- NOTE v13 ---
ExcelBossTrial v13 (Dec 7, 2026): grantclaim gains a fifth form, bosstrial grantclaim <player> emlootlevel <loot-file> <level> <key> (console/RCON only), which builds ONE EliteMobs class-loot item at the exact level named via EliteMobs' ClassLootItemConstructor (NORMAL difficulty, BOSS rank — the same construction the ExcelEMFixes quest-class-rewards module uses) and stores it in the player's /rewardschest claims, exactly once per (player, key) under the claims ledger; a repeat logs ALREADY RECORDED and stores nothing new. It exists to retro-pay owed quest class-loot at the quest's own level — the older emloot form's trailing number is a copy count, not a level. Bad input refuses cleanly and stores nothing: level out of range, a key containing '/' or ':', or an unknown loot file. Every other grantclaim form (emloot, fmm, armreturn), all boss-trial behaviour, and all config and data files are unchanged; claims stored by v13 stay claimable under v12 (the storage format is unchanged). First use owed: the 10 retro grants to Jester_Turtle (GK_loot_BO_staves.yml at levels 2, 2, 3, 4, 8, 8, 8, 11, 14, 14), their own fleet follow-on.
