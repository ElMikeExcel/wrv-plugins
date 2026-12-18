# RECEIPTS — EliteMobs content pack update (Free Goblins v0→10, Guild Hub v26→28) + chestplate fix
Filed: Nov 30, 2026. Backlog: P-AUDIT-EM-CONTENT-PACKS-20261130. Mike approved by card tap
Nov 30, 2026, 11:22 AM CT ("Update both packs and fix the chestplate").

## Live pull (G1) — method and times
- Route: Homebase bridge router (all 5 transports up at pull time), PowerShell scripts run
  PC-side, output files copied back. No fallback route was used.
- Census pull: 2026-11-30T11:23:08-06:00 (PC local). Full census of the EliteMobs content
  folders (content_packages, custombosses, customevents, customitems, customspawns,
  customquests, npcs, world_blueprints, schematics, customarenas, customtreasurechests):
  2,775 file rows. File: live-pull/census.txt — 368,619 B / SHA-256
  2aba3d3962f4db94c89a2d3d3daf6b91548f0885052528824c9ade0ca3b67b45.
- Backup zip made: 2026-11-30T11:27:00-06:00 (PC local). Byte-exact copies of both packs'
  enumerated scopes (191 files): live-backup-20261130.zip — 182,990 B / SHA-256
  895459506bd0cac946c13711478560db2c1f047ced2279b3705372376b0f1b2c. The SHA-256 was computed
  PC-side at creation and re-computed on the VM copy after transfer: match.

## Live-state claims and their receipts (all pulled Nov 30, 2026, ~11:23 AM CT)
Live root: D:\muse-servers\wrv\plugins\EliteMobs\
- content_packages\free_goblins_event_pack.yml — 944 B / SHA-256
  722454A5493EE0EAF09EF076D817D0CAD49661B714656D7B838E861F9949DE02 (copy in live-pull/).
  The file carries NO version field, which is why EM reports the pack as version 0.
  It lists 10 customEventFilenames (the 10 goblin events) and dungeonLockoutMinutes: 120
  (a fleet edit; .bak-20261122-lockout120 sits beside it).
- content_packages\adventurers_guild_hub.yml — 872 B / SHA-256
  3A8292AF9802E431918B667E30FDC5EEED9623F9888899E05B2CEF267668B1D6 (copy in live-pull/).
  Contains the line "dungeonVersion: 26" (the live version) and dungeonLockoutMinutes: 120
  (fleet edit; .bak-20261122-lockout120 beside it). worldName: em_adventurers_guild;
  the live world folder is D:\muse-servers\wrv\world\dimensions\minecraft\em_adventurers_guild
  (positive directory listing, Nov 30 pull).
- custombosses\event_megapack_1\goblin_invader_summon_2.yml — 437 B / SHA-256
  379793E1C5A2C6AA83316E573AF353E0AE3C87108529BEAC472E75AD03210609 (copy in live-pull/).
  Line 14 reads "chestplate: CHAIMAIL_CHESTPLATE" — the malformed entry (see below).
- Sibling receipts (same folder, same pull, from census): goblin_invader_summon_1.yml
  447 B / 58AD9E23... chestplate IRON_CHESTPLATE; goblin_invader_summon_3.yml 415 B /
  E29DEAF0... chestplate LEATHER_CHESTPLATE; goblin_invader_summon_4.yml 450 B /
  61853D48... chestplate IRON_CHESTPLATE; goblin_invader.yml 1,724 B / 5AB96F09...
  chestplate DIAMOND_CHESTPLATE. Only summon_2 is malformed.

## Boot-log evidence (live latest.log, Nov 30, 2026 boot, 05:22:45-47 CT)
- "[EliteMobs] File goblin_invader_summon_2.yml has an incorrect entry for chestplate"
- "[EliteMobs] Content Free Goblins Events Pack is outdated! ... Your version: 0 /
  remote version: 10 / Link: https://nightbreak.io/plugin/elitemobs/#10-free-elitemobs-goblin-events"
- "[EliteMobs] Content Adventurers Guild Hub! is outdated! ... Your version: 26 /
  remote version: 28 / Link: https://nightbreak.io/plugin/elitemobs/#the-adventurers-guild"
These are the only two outdated-content WARNs in the boot log.

## The malformed entry
- File: custombosses\event_megapack_1\goblin_invader_summon_2.yml (Event Megapack 1 content,
  NOT the Free Goblins pack folder — the audit grouped it with the goblins; the pack refresh
  does not touch this folder, so the fix is filed as its own TEXT entry).
- Defect: "chestplate: CHAIMAIL_CHESTPLATE" — CHAIMAIL is not a Bukkit Material, so EM logs
  "incorrect entry for chestplate / Entry: null" every boot and the summoned Goblin Fighter
  spawns with no chestplate. Its other three armor slots are CHAINMAIL_* and every sibling
  file uses a valid *_CHESTPLATE, so the intended value is CHAINMAIL_CHESTPLATE.
- Staged fix: staged/goblin_invader_summon_2.yml — 438 B / SHA-256
  1598f11452b0d58a246c51f28f7b6cb3d9539f14155f234e340a37643cbec830. Diff vs live: exactly
  one line (line 14), verified by diff at staging time.

## Pack file scopes (from the live census, .bak files excluded)
- Free Goblins Events Pack: 59 files — content_packages\free_goblins_event_pack.yml (1),
  custombosses\em_events_goblins_free\ (12), customevents\em_events_goblins_free\ (10),
  customitems\em_events_goblins_free\ (36, incl. 19 loot files).
- Adventurers Guild Hub: content_packages\adventurers_guild_hub.yml (1) +
  custombosses\adventurers_guild\ (131 files, incl. class_trials) + the live world folder
  above. The hub's NPC/quest/menu files live in shared folders (npcs\, customquests\,
  menus\) and are not manifest-tracked for this pack; the window snapshot is the net for
  those, and the post-import census diff enumerates whatever actually changed.
- MagmaCore import manifests on live: 20 manifests; NONE exists for the free goblin pack
  or the guild hub (they predate the current importer tracking). Manifests DO exist for
  event_megapack_1 and event_megapack_2 (the megapack imports).
- plugins\EliteMobs\imports: EMPTY — positive listing Nov 30 (Get-ChildItem count 0).

## Nightbreak link state (values never recorded, lengths only)
- plugins\MagmaCore\nightbreak.yml has exactly one key, "token", value length 36
  (UUID-shaped): the server IS linked to a Nightbreak account at the shared MagmaCore
  layer, which is the layer that performs content downloads (wiki, below).
- plugins\EliteMobs\config.yml: nightbreak section present, its own token value empty
  (legacy spot), autoDownloadPluginUpdates: false, applyPluginUpdatesWithoutRestart: never.

## Research sources (read Nov 30, 2026)
- https://nightbreak.io/install/?plugin=elitemobs — install/update guide: /em updatecontent
  updates installed outdated content and reloads the plugin; manual route = zip in
  plugins/EliteMobs/imports + /em reload; an update overwrites the item's files (back up
  local edits first); files the new version drops are moved to plugins/MagmaCore/
  outdated files, not deleted; a world-replacing import moves players out first or aborts.
- https://wiki.nightbreak.io/EliteMobs/content_management/ — /em updatecontent targets
  only packages that are already installed and outdated; downloads check account access
  server-side; bulk ops reload EliteMobs afterward.
- https://nightbreak.io/content/10-free-elitemobs-goblin-events/ — the current pack:
  10 handcrafted goblin encounters, unique powers, custom animations, original sounds,
  1 signature weapon drop per goblin + shared armor drops, scripted custom weapons;
  FreeMinecraftModels required (already live on WRV).
- https://nightbreak.io/content/the-adventurers-guild/ — the hub: NPC areas for every
  EliteMobs feature, Wood League Arena, /ag access, transporter NPC.
- Neither item page publishes a per-version changelog; the exact file-level delta of
  v0→10 and v26→28 is therefore established in the install window by the pre/post
  census diff the packet requires, not asserted here.
