# Changelog — ExcelBossTrial v13 (Dec 7, 2026)

One change over v12:

- grantclaim learns a fifth form:
  `bosstrial grantclaim <player> emlootlevel <loot-file> <level> <key>`
  (console/RCON only). It builds ONE EliteMobs class-loot item at the
  exact level named via EliteMobs' ClassLootItemConstructor (NORMAL
  difficulty, BOSS rank — the same construction the ExcelEMFixes
  quest-class-rewards module uses) and stores it in the player's
  /rewardschest claims, exactly once per (player, key) under the claims
  ledger; a repeat stores nothing new and logs ALREADY RECORDED.
- Why: the older emloot form's trailing number is a copy count, not a
  level, so an owed quest reward could not be retro-paid at the quest's
  own level. First use: the 10 retro grants to Jester_Turtle
  (GK_loot_BO_staves.yml at levels 2, 2, 3, 4, 8, 8, 8, 11, 14, 14).
- Bad input refuses cleanly and stores nothing: level out of range
  (LEVEL), a key containing '/' or ':' or otherwise malformed (KEY),
  an unknown loot file (UNKNOWN_LOOT).
- Unchanged: every other grantclaim form (emloot, fmm, armreturn), all
  boss-trial behaviour, all config and data files. Claims stored by v13
  stay claimable under v12.
