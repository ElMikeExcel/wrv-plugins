# ExcelBossTrial v13 — README

## What is it?
ExcelBossTrial is the family server's boss-trial plugin. Version v13
adds ONE new operator command form and changes nothing else.

## What is new in v13?
`bosstrial grantclaim <player> emlootlevel <loot-file> <level> <key>`
stores ONE EliteMobs class-loot item, generated at the exact level
named, into the player's /rewardschest claims. It exists so a quest's
owed class-loot weapon can be paid later ("retro-granted") at the
quest's own level — the older `emloot` form cannot set a level at all
(its trailing number is a copy count, not a level).

## How is it used?
Console/RCON only, one grant per quest owed, e.g.:
`bosstrial grantclaim Jester_Turtle emlootlevel GK_loot_BO_staves.yml 8 primis_quest_file.yml:primis_reward_file.yml`
The `<key>` names the quest + original reward the grant pays for.

## What does it cost / require?
Nothing. No purchase, no new dependency; it uses EliteMobs' own
ClassLootItemConstructor (NORMAL difficulty, BOSS rank), the same
generator the in-game quest-reward module uses.

## What happens to players' items?
Nothing existing is touched. A grant only ADDS one claim to the named
player's rewards chest. Exactly-once is enforced per (player, key)
by the claims ledger: running the same grant again stores nothing
new and logs "ALREADY RECORDED".

## What stays unchanged?
Every other grantclaim form (emloot, fmm, armreturn), all boss-trial
behaviour, all config and data files. Bad input refuses cleanly and
stores nothing: level outside the allowed range, a key containing
'/' or ':', or an unknown loot file.

## How do I turn it off?
It is a command form, not a feature toggle: not using it is off.
Rolling back to the v12 jar removes it entirely (see the install
packet's Rollback section); claims already stored stay valid.
