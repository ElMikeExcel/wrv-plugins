# INSTALL PACKET — ExcelEMFixes v50 (farmable gear sets + the Vault) + text placements (whatsnew, tips, ExcelMenu)

- **P3 lint (this packet file):** bytes 5,453 / max line 721 / non-ASCII lines 7.
- **Item:** P-FARMABLE-SETS-BUILD-20261203 (Mike approved Dec 3, 2026, ~2:17 AM CT, "Build it").
- **Build record:** ~/workspace/farmable-sets-build-20261203/BUILD-RECORD.md (spike verdict, census, test tallies, mirror proof).
- **Candidate jar (in this folder):** ExcelEMFixes-v50.jar — 965,734 bytes — sha256 0ee4937848e775fc1998f44777a8a45ecfeaabe69aa9add13d0b909090efcc1d (deterministic: two builds byte-identical).
- **Candidate config (in this folder):** config.yml — 134,710 bytes — sha256 63f6bd9da3ba169a07d1b88fd4daae31272729723fb4eba82829190c7ea0698b1. It is the LIVE config with only the gear-sets section advanced (see RECEIPTS.md).
- **Live-premise receipts:** RECEIPTS.md beside this file (same-day pulls, Dec 3, 2026).

## What v50 does

1. **Farmable gear sets.** 21 new set definitions for the ladder packs' dropped armour families (Sewers x2, Invasion, Steamworks, Knight's Castle "Charlemagne's Regalia", Hallosseum x2, Bone Monastery x2, Dark Cathedral, Beasts Sanctuary x2, Under Grove, Frost Palace x2, Dark Spire, Pirate Ship, Airship, Craftenmine's Lab x2, Vampire Manor). Each is flagged farmable and bound to its pack; all ship INACTIVE and auto-register when their pack releases at its ladder gate. Bonuses are damage/survival types only, capped at the program's 5 percent ceiling. Class-loot packs (Hallosseum, Beasts Sanctuary) match pieces by EliteMobs' stamped template identity (PDC elitemobs:custom_item_id) — proven on the mirror (below).
2. **Unwired-slot grants.** Pieces a pack authored but never wired to a drop (Bone Monastery helmet+boots for both lines, Frost helmet + Frost chestplate + Blizzard helmet, the Lab's helmet+leggings+boots for both lines, the Steamworks helmet) are delivered through the rewards chest once a player owns every dropping piece of the set — verified claims route, exactly once per player+set+piece. Config: gear-sets.farmable-grants (enabled, retired: []).
3. **The Vault.** Per-player per-boss kill counters (banked on the killing blow, never expire). On Wednesdays and Sundays (America/Chicago), a player with 30 banked kills of a boss who still misses a piece of that boss's farmable set opens /vault (Java chest GUI; Bedrock form via floodgate/Cumulus, same Excel menu family) and picks ONE missing piece; the pick spends 30 kills only after the piece's delivery into the rewards chest is verified in the claims file. Config: gear-sets.vault.enabled.
4. **Rename support.** All ExcelEMFixes player-facing text now says /rewardschest (the command itself belongs to ExcelBossTrial — the companion packet PENDING-20261203-BOSSTRIAL-0510 performs the rename; install both in the same window, this packet first or either order, they are independent jars). The internal config key bossrewards-command-template deliberately keeps its name so the live config carries over untouched.

## Install steps (failsafe lane)

1. Standard window backup first (server snapshot per standing procedure).
2. Replace plugins/ExcelEMFixes-v49.jar with the candidate ExcelEMFixes-v50.jar (keep the v49 jar as the rollback backup per standing naming).
3. Replace plugins/ExcelEMFixes/config.yml with the candidate config.yml in this folder (premise-checked against the same-day live pull in RECEIPTS.md; if the live config hash differs from the receipt, STOP and re-merge rather than placing blind).
4. Text placements (live-edit exemption legs, same window):
   a. In-game What's New: prepend the staged entry (~/workspace/farmable-sets-build-20261203/surfaces/whatsnew-ingame-entry.yml) to plugins/ExcelWhatsNew/changelog.yml, newest first.
   b. Tips: apply the one-line replacement in ~/workspace/farmable-sets-build-20261203/surfaces/tips-replacement.md to plugins/ExcelTips/tips.yml (premise: live tips sha256 c3076319dcb1226ae7d5485e15003ece564b40e27b8d9f8ff02c312c6b051924).
   c. ExcelMenu: add the Vault button per ~/workspace/farmable-sets-build-20261203/surfaces/excelmenu-entry.md to plugins/ExcelMenu/menus/server-menu.yml (verify the slot against the then-live file; the spec's slot 43 was free in the Dec 2, 2026 pull).
5. Boot and verify from the log: "ExcelEMFixes v50 ready", "Vault ready", "Farmable unwired-slot grants ready", 30 "Gear Sets auto-register" lines with the 21 farmable sets inactive and the 9 live sets ACTIVE, SEVERE count 0.
6. Beacon-sync section: NOT APPLICABLE — this install flips no pack state and touches no ExcelExpansions data; the farmable sets read pack state live at every boot.

## Rollback

Restore the backed-up ExcelEMFixes-v49.jar and the pre-install config.yml, remove the three text placements (changelog entry, tip line, menu button), restart. Vault and grant ledgers live in plugins/ExcelEMFixes/gear-sets-data/ (vault-kills.tsv, farmable-grants.tsv) and are inert files under v49.

## Proof owed after install

Post-install LIVE self-test (standing exception 1) is a separate follow-on lane (D228 drop filed by the build lane): in game on live, /vault opens on both platforms' menu paths, a staged Vault pick delivers into /rewardschest and spends exactly 30, /rewardschest answers as primary and /bossrewards as alias, screenshots to Mike in the Minecraft chat. NOT part of this packet's install steps.
