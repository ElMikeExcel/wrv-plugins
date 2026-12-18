# INSTALL PACKET — EliteMobs content packs update (Free Goblins v0→10 + Guild Hub v26→28)
Filed: Nov 30, 2026. Backlog: P-AUDIT-EM-CONTENT-PACKS-20261130.
Mike approved by card tap Nov 30, 2026, 11:22 AM CT ("Update both packs and fix the chestplate").
Lint: 6195 B / max line 97 / non-ASCII 12
Receipts: ~/workspace/em-content-packs-update-20261130/RECEIPTS.md (live census, hashes,
WARN lines, link state, pack scopes — read it before opening the window).
Marker on install: ~/workspace/em-content-packs-update-20261130/INSTALLED.txt

## What this is
A content update delivered by EliteMobs' own updater inside a normal failsafe window.
No jar changes, no fleet-built artifact. The server is linked to Nightbreak at the
MagmaCore layer (token present, length 36; value in RECEIPTS by length only), and
/em updatecontent updates ONLY packages that are installed and outdated. The Nov 30
boot log flags exactly two: Free Goblins Events Pack 0→10 and Adventurers Guild Hub
26→28. Player-visible effect: the 10 goblin world events get their current published
build (bosses, powers, sounds, signature loot, relic loot tables), and the guild hub
gets its current build (hub content files + hub world as shipped in v28). No public
per-version changelog exists; the window's pre/post census diff is the delta record.

## Live-premise gate (STOP on any mismatch; receipts in RECEIPTS.md)
- Live plugins/EliteMobs/content_packages/adventurers_guild_hub.yml = 872 B /
  3A8292AF... with "dungeonVersion: 26" and dungeonLockoutMinutes: 120.
- Live plugins/EliteMobs/content_packages/free_goblins_event_pack.yml = 944 B /
  722454A5... with NO version field (= version 0) and dungeonLockoutMinutes: 120.
- Fresh boot log still shows both "is outdated" WARN lines (2 per boot) before the window.
- plugins/EliteMobs/imports is empty before the window.
Re-pull and re-verify these in the window; a mismatch means the premise moved — STOP
and re-file, do not improvise.

## Scope
CHANGES: EliteMobs content files belonging to the two packs (folders enumerated in
RECEIPTS), possibly the em_adventurers_guild world folder if v28 re-imports the world,
plus MagmaCore import manifests/outdated-files bookkeeping the importer writes itself.
DOES NOT CHANGE: any plugin jar; any other content pack (updatecontent touches only
installed+outdated, and only these two are outdated); player data; Excel* plugin files;
the event_megapack_1 folder (the chestplate fix is the separate TEXT entry).

## Procedure (failsafe window, standard marker discipline)
1. BACKUP FIRST: window snapshot per standing discipline (cap-at-6, name prunees).
   The packet's own pack-scope net is live-backup-20261130.zip in this folder
   (191 files, SHA-256 in RECEIPTS) — verify its hash before starting.
2. Emptiness gate: list = 0 players, twice. (A world-replacing hub import moves
   players out or aborts; the gate makes that moot.)
3. Pre-step census: hash-census the two pack scopes (same folder list as RECEIPTS)
   into the run record. This is the "before" half of the delta record.
4. From console/RCON, run exactly: em updatecontent
   Watch the console output. Expected: download + import of the two packs, then an
   EliteMobs reload. If the output reports NOT LINKED or NO ACCESS for either pack:
   STOP the leg, leave the server exactly as found, and use the Fallback below on a
   later window — do not retry with other bulk commands (downloadallcontent would
   pull unrelated missing content; do not run it).
5. Re-apply fleet deltas: read both content_packages files. dungeonLockoutMinutes
   must read 120 in each (the fleet value). If the stock file reset it, restore 120
   in place with an in-place .bak of the stock file, then em reload. Record which
   case happened for each file.
6. Restart the server (fleet verify path) and run the Boot verify checks below.
7. Post-step census of the same scopes; diff vs step 3; write the changed-file list
   (added / changed / moved-to-outdated) into the run record and INSTALLED.txt.
   That diff is the player-visible delta record for the close-out.

## Fallback (only if step 4 reports an access/link failure)
Manual import, on a later window: Mike downloads the two free zips from his
Nightbreak library (the goblin pack is also on magmaguy.itch.io) — this download is
Mike's step, it needs his account. Zips go into plugins/EliteMobs/imports STILL
ZIPPED, then em reload, then steps 5–7 unchanged. Success check: imports folder is
empty again after the reload (a zip left behind = import failed; console says why).

## Rollback
Restore the two pack scopes from live-backup-20261130.zip (hash in RECEIPTS) and,
if the hub world was re-imported, restore the em_adventurers_guild dimension folder
from the window snapshot; restart; confirm the boot log shows the pre-update state
(dungeonVersion: 26 back; the outdated WARNs returning is the expected rollback
signature, not a new fault).

## Boot verify (by script output, after the step-6 restart)
- grep -c "is outdated" on the new boot's log = 0 (was 2 per boot).
- grep "dungeonVersion" plugins/EliteMobs/content_packages/adventurers_guild_hub.yml
  = 28.
- Boot Done line present; SEVERE 0 attributable; guild state as found.
- em_adventurers_guild dimension folder present; EliteMobs enabled with no new
  content ERROR lines.
- The goblin_invader chestplate WARN is NOT this packet's verify line — it belongs
  to the TEXT entry (event_megapack_1 folder); it clears once that entry lands and
  EliteMobs reloads. Do not chase it inside this window.

## Same-pass surfaces
Player-visible content refresh. Owed via D228 drops filed with this packet:
post-install self-test in EM worlds (hub visit + goblin event spot-check +
screenshots), What's New entries (website + in-game) and Guide/website check,
records package. Surfaces are follow-ons, not window steps.

## Proof owed after install
Self-test lane (D228 drop): join as MikeExcel with Test Mode ON, /ag to the hub,
confirm NPCs and transporter respond, confirm one goblin event boss file loads by
spawning or inspecting a goblin event in an EM world, screenshots per the hygiene
standard, restore-first close-out byte-identical.
