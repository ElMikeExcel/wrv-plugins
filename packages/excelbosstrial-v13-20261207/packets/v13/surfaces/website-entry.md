# Website What's New entry for ExcelBossTrial v13 (grantclaim emlootlevel form)
# index.html <li> id: cl-bosstrial-v13-emlootlevel, top of the Dec 7, 2026 list.
# ai-knowledge.json: mirrored entry in the "changelog" chunk under a Dec 7, 2026
# heading; ExcelBossTrial plugin row + ai all-plugins-4 chunk gain the v13
# Update note (pv stays 0.5.10, following the v12 companion-build precedent).

Title: Owed Quest Rewards Can Now Be Paid at Their Own Level (ExcelBossTrial v13).
Body: Added December 7, 2026. Behind the scenes, ExcelBossTrial (the plugin behind the seal boss trials and the rewards chest) learned a new staff-only grant form: it stores one EliteMobs class-loot item into a player's /rewardschest at the exact level named. It exists so a quest reward that was owed can be paid later at the quest's own level — the older grant form could not set a level at all (its last number was a copy count, not a level). Nothing changes in play: no new player commands, no items moved, and every grant is recorded exactly once, so running it again stores nothing new.
Plugin-row Update note: Update (December 7, 2026): companion build v13 (installed December 7, 2026) - grantclaim learns the emlootlevel form: staff can store one EliteMobs class-loot item into a player's /rewardschest at the exact level named, exactly once per owed quest, so owed quest rewards can be retro-paid at the quest's own level; boss trials and seal credit work exactly as before.
