# Gear Sets — README Q&A

*Final version, published Dec 1, 2026 with the ExcelEMFixes v42 surfaces pass. Supersedes `README-gear-sets-draft.md`. Kingdom Miner's publish-time check RESOLVED: its 4 piece names + slots were verified from the actual Goblin Kingdom pack files on Dec 1, 2026 — Claim-Jumper's Lampguard (GK_loot_C_dps_helmets.yml, DIAMOND_HELMET / HEAD), Vein-Chaser's Vest (GK_loot_C_dps_chestplates.yml, DIAMOND_CHESTPLATE / CHEST), Tunnel Dispute Trousers (GK_loot_C_dps_leggings.yml, DIAMOND_LEGGINGS / LEGS), Deep-Shift Boots (GK_loot_C_tank_boots.yml, DIAMOND_BOOTS / FEET) — matching the shipped v42 registry exactly, so the set is named in this README.*

**What is it?** A part of ExcelEMFixes. When you wear all 4 armour pieces of a quest-line set (helmet, chest, legs, boots from the same quest line), the set gives you a small bonus. Only quest-line sets count — gear that drops from dungeons and events gets no set bonus.

**How do I use it?** Just wear the full set. There is nothing to turn on and no command. A chat message tells you when a set completes.

**Which sets are in v1?** Eight enabled sets: the five Oasis sets (Sand, Desert, Guard, Military, Zanerun), the "of Eternity" set (Story Mode), Pontis Mille (Primis), and the Kingdom Miner's set (Goblin Kingdom). (The shipped registry holds one further set that is switched off; it is not part of v1 and is not named here.)

**What does the bonus do?** Two parts, and each set has its own mix of them: your hits land a little harder (up to +5% damage dealt) and/or hits on you land a little softer (up to 5% less damage taken). The cap is a hard 5% for every set — even the "of Eternity" capstone set was trimmed to the same +5% — because a set is a reward, never a requirement. On top of that, striking an enemy can trigger the set's effect: a burst of speed, a small heal (heal echo), or a damage mark that makes your follow-up hits on that target hurt more. Each effect waits a short while between triggers.

**What does it cost?** Nothing. No items, no currency.

**What happens to my items?** Nothing. The module only reads the names of the armour you are wearing. It never takes, changes, enchants, or renames any item.

**Can I turn it off?** In game, just wear a different piece — the bonus needs all 4 pieces, so it stops the moment one piece changes. Server-side, the whole module has an on/off switch in the config, and each set can be switched off on its own.

**What stays unchanged?** How you earn the pieces (quests grant them exactly as before), every other module, and your class abilities — no set changes how your class abilities work.

---

## v45 addendum — milestone grants (STAGED Dec 1, 2026; ships with the v45 records pass)

*This addendum corrects the v42 README above for ExcelEMFixes v45. The v45 tree README (emfixes-v45-gearsets-milestone/README.md, 96,105 B) contains zero "milestone" mentions; this staged file is the corrected gear-sets README for v45.*

**How do I earn the pieces? (v45 — milestone grants)** You earn set pieces one at a time as you work through the set's quest line — you no longer wait until the very end. The pieces are spread evenly across the line: the spacing is the line's total quest count divided by the number of pieces. Example: a 100-quest line with a 4-piece set grants a piece at quests 25, 50, 75, and 100. For Primis (31 quests, 4 pieces) the milestones are quests 8, 16, 24, and 31. Each earned piece goes into your /bossrewards chest — claim it there. It is never handed to you directly and never replaces anything you carry.

**I already finished a quest line before v45 — do I lose out?** No. When you log in, the plugin reads your quest-completion record and backfills every piece whose milestone you have already passed. If you finished the whole line, you get all of its pieces — the completion grant still exists as the end-state catch-up, it is just no longer the only way pieces arrive. Anyone who already received pieces keeps everything: they had finished the line, so they are past every milestone.

**Can a piece be granted twice?** No. Each piece is granted exactly once per player, recorded in a persisted ledger (gear-set-grants.yml), and a piece is only marked granted after the plugin verifies the claim actually landed in the rewards storage. Pieces you already own are skipped.

**What stays unchanged in v45?** The bonuses themselves, the 4-of-4 wearing rule, the set list, and every other module. Only the way pieces are earned changed: progressively, at milestones, instead of all at the end.

---

## v46 addendum — auto-register + sweep-reply fix

*This addendum corrects the v42/v45 README above for ExcelEMFixes v46. It carries the corrected PUBLISH-READY-V46.md section 4 text; the staged v46 addendum's unsupported history sentence was cut in that verification and does not appear here.*

**What changed in v46?** Gear sets now switch themselves on when their expansion pack goes live. Every set ships ready, and the plugin rechecks the pack's live state every minute: once a pack is released, its set's bonus starts working within a minute for anyone wearing all 4 pieces — no extra step, nothing for players to do. A set whose pack is not live gives no bonus.

**Which sets does that affect?** All nine quest-line sets. Eight are live today (Primis, Story Mode, the five Oasis sets, Goblin Kingdom). The ninth, Trickster's (Yggdrasil), is ready and waiting: it turns itself on when Yggdrasil releases.

**Anything else?** The /gearsets sweep reply now counts pieces that are still being verified instead of leaving them out, so the number it reports is the real number. A piece that is still being verified arrives with a "You earned" message once its check finishes.

**What stays unchanged in v46?** The bonuses, the 5% cap, the 4-of-4 wearing rule, milestone earning (v45) — now spaced from each line's loaded quest count — exactly-once granting, and every other module. No player items or data change.
