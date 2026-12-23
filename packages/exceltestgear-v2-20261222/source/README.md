# ExcelTestGear — README Q&A

**What is it?** ExcelTestGear v2 is an internal, tester-only proof tool for the Wink Reyes Valley server. It provides one full TEST GEAR set:
- a huge-damage test sword ("[TEST] Test Sword of Doom": +1000 attack damage, Sharpness 255, Looting 10);
- a long-range test bow ("[TEST] Test Bow": Power 255, Flame 10, Infinity 1);
- four near-immunity netherite armor pieces (helm, chestplate, leggings, boots: Protection 255, +100 armor and +100 toughness per piece);
- one stack of 64 plain arrows to shoot the bow with.

Wearing any tagged armor piece also cuts incoming damage to 1% (armor-damage-multiplier 0.01 = 99% reduction). The kit exists so testers can run server proofs on demand instead of grinding real gear: one-hit kills, surviving boss hits, and tagging a boss from range before it moves away (the bow). It is NOT player content and is never announced to players.

**What's new in v2?** The bow and the arrows. Nothing else changes in what the kit does. v2 is also the first build that uses the plain build number: 0.1.0 was build 1, and this is build 2, so it ships as v2.

**How do I use it?** Join with a tester account (see below), then run `/testgear give`. It gives you everything in one go: the sword, the bow, the 4 armor pieces, and 64 arrows. Equip the armor, then hold the sword or the bow like normal gear. Infinity means one arrow in your inventory is enough to keep shooting. `/testgear status` shows how many tagged items you hold and the current damage multiplier. `/testgear clear` removes all tagged items from your inventory.

**Who can use it (the lock)?** Only tester accounts. A player counts as a tester if their exact name is in the config lock list, their UUID is in the config lock list, or they hold the `exceltestgear.use` permission (default: op). The lock list in this build is:
- MikeExcel (Java), UUID `7401bc22-d42a-4492-a451-374bd12d9e2c`
- ".MikeExcel" (Bedrock), UUID `00000000-0000-0000-0009-01feb74ea7be`
- RigBot (the offline rig/test bot), UUID `954ada36-c87f-37b8-a996-14b0fe20cb4b` (offline-mode UUID derived from "OfflinePlayer:RigBot")

Everyone else is refused the command. The guard also removes tagged TEST GEAR items from a non-tester's inventory on sight, through event checks plus a sweep every 100 ticks (5 seconds). The bow is locked the same way as the sword and armor. On top of that, a non-tester who somehow fires a tagged bow has the shot cancelled and the bow removed.

**Requirements / costs?** None for players. No cost, no currency, no unlock, no crafting. It needs a Paper 26.3 server (the plugin declares api-version 1.21) and nothing else: no other plugin, database, or service.

**What happens to a player's items?** Nothing happens to normal items.
- `/testgear give` only adds the 6 tagged test items plus the 64 arrows. Any overflow drops at the player's feet, like a normal give into a full inventory.
- The arrows are plain, untagged, ordinary `minecraft:arrow` ammo. The lock protects the bow, not the arrows, so anyone can hold or use them like any other arrows.
- `/testgear clear` removes only items carrying the TEST GEAR tag. The sword, bow and armor go; the arrows are ordinary items, so they stay in your inventory. Drop or use them yourself if you want them gone.
- If a non-tester somehow gets a tagged item (trade, pickup, hopper), the guard removes only that tagged item. Their own gear is untouched.
- Test items are unbreakable, so they never wear out.

**How do I turn it off?** Remove `plugins/ExcelTestGear-v2.jar` (and optionally its `plugins/ExcelTestGear/` config folder) and restart the server, or disable the plugin with your plugin manager. Once the plugin is gone, any test items still in a tester's inventory become plain (still strong-looking) netherite items and a plain enchanted bow, because the damage cut and the lock only work while the plugin is running. If you want them gone cleanly, run `/testgear clear` on tester accounts before removing it. When upgrading from 0.1.0, remove the old `ExcelTestGear-0.1.0.jar` so only one copy is loaded.

**What stays unchanged?** Everything else on the server. ExcelTestGear touches no other plugin, no player data, no economy, no quests, and no world files. It adds exactly one command (`/testgear`), one permission (`exceltestgear.use`), and its own config file. The config file, the lock list, the sword, the armor, `/testgear status`, and `/testgear clear` all work exactly as they did in 0.1.0. Real gear, EliteMobs content, and normal combat balance are untouched. The overpowered numbers exist only on the 6 tagged test items, which only tester accounts can hold.

**Files:**
- `plugins/ExcelTestGear-v2.jar`: the plugin (sword, bow and armor factory, tester lock, inventory guard, damage cut).
- `plugins/ExcelTestGear/config.yml`: the tester lock list (names + UUIDs), `armor-damage-multiplier: 0.01`, `sweep-period-ticks: 100`. It is created from the jar's bundled default on first boot. To add or remove a tester, edit that live copy (not the jar), then restart. v2 does not change it.
