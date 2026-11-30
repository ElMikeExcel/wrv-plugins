# TEXT PACKET (LIVE-EDIT EXEMPTION) — goblin_invader_summon_2.yml chestplate typo fix
Filed: Nov 30, 2026. Backlog: P-AUDIT-EM-CONTENT-PACKS-20261130 (chestplate leg).
Mike approved by card tap Nov 30, 2026, 11:22 AM CT.
Receipts: ~/workspace/em-content-packs-update-20261130/RECEIPTS.md ("The malformed entry").
Marker on install: ~/workspace/em-content-packs-update-20261130/INSTALLED-TEXT.txt

## The fix
One word in one boss config. Live line 14 of
plugins/EliteMobs/custombosses/event_megapack_1/goblin_invader_summon_2.yml reads
"chestplate: CHAIMAIL_CHESTPLATE". CHAIMAIL is not a Bukkit Material, so EliteMobs
logs "File goblin_invader_summon_2.yml has an incorrect entry for chestplate" every
boot and the summoned Goblin Fighter spawns with no chestplate. The intended value
is CHAINMAIL_CHESTPLATE (its helmet/leggings/boots are CHAINMAIL_*; all three
sibling summon files use valid *_CHESTPLATE values — receipts in RECEIPTS.md).

## Why a separate TEXT entry
The file belongs to the Event Megapack 1 content (custombosses/event_megapack_1/),
not to the Free Goblins pack, so the pack update in INSTALL-PACKET.md does not touch
it and no pack-version mixing is involved. Pure text/config edit: reload-only,
in-place .bak as the net, no emptiness gate, no BACKUP FIRST, no restart.

## Candidate and gate
- Candidate: ~/workspace/em-content-packs-update-20261130/staged/
  goblin_invader_summon_2.yml — 438 B / SHA-256
  1598f11452b0d58a246c51f28f7b6cb3d9539f14155f234e340a37643cbec830.
  Diff vs the live pull: exactly one line (line 14), verified by diff at staging.
- Live gate (STOP on mismatch): live file = 437 B / SHA-256
  379793E1C5A2C6AA83316E573AF353E0AE3C87108529BEAC472E75AD03210609
  (receipt: live pull Nov 30, 2026, 11:23 AM CT; copy in live-pull/).

## Placement
1. Copy the live file to goblin_invader_summon_2.yml.bak-20261130-chestplatefix
   in place.
2. Place the candidate byte-exact; verify SHA-256 of the placed file = candidate hash.
3. Run: em reload
4. Verify by script output: grep -c "CHAIMAIL" on the live file = 0; grep
   "chestplate" on the live file returns "chestplate: CHAINMAIL_CHESTPLATE"; the
   reload's log shows no new "incorrect entry" line for goblin_invader_summon_2.yml
   (the WARN is emitted at boss load; if it only re-emits at boot, note that and let
   the next boot's log close it — record which case in INSTALLED-TEXT.txt).
