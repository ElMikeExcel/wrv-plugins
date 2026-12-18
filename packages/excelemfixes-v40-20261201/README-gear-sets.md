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
