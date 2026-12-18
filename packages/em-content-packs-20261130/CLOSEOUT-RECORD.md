# CLOSE-OUT RECORD — EliteMobs content pack update (Free Goblins v0→10, Adventurers Guild Hub v26→28) + goblin chestplate TEXT fix

- Backlog item: P-AUDIT-EM-CONTENT-PACKS-20261130
- Approval: Mike, by card tap Nov 30, 2026, 11:22 AM CT ("Update both packs and fix the chestplate") — method: options card in chat, recorded in RECEIPTS.md.
- Window / run: wrv-install-failsafe run 20261130-1130 (run_id wrv-install-failsafe-20261130-1130), Nov 30, 2026, 11:34–11:46 CT (marker 11:34:22 → close ~11:52 CT). Two entries chained in one window, TEXT first: Install 1 of 2 = chestplate TEXT fix; Install 2 of 2 = content pack update.
- Lane / method: Homebase lane via the bridge router (hostname DESKTOP-IL05DQR, attempt 1); all live reads and writes were PC-side PowerShell/RCON scripts whose output files were copied back and are the evidence of record.
- Run record: ~/workspace/wrv-install-queue/runs/20261130-1130-failsafe/RUN-RECORD.md
- Pre-install receipts: RECEIPTS.md in this folder (live pull Nov 30, 2026, ~11:23 AM CT, Homebase bridge router).

## What was installed

### 1. TEXT fix — goblin_invader_summon_2.yml chestplate typo (Install 1 of 2)
- File: plugins/EliteMobs/custombosses/event_megapack_1/goblin_invader_summon_2.yml, line 14.
- Change: `chestplate: CHAIMAIL_CHESTPLATE` → `chestplate: CHAINMAIL_CHESTPLATE` (one line; CHAIMAIL is not a Bukkit Material, so EliteMobs logged "incorrect entry for chestplate" every boot and the summoned Goblin Fighter spawned with no chestplate).
- Method: live-edit TEXT exemption — in-place placement with byte-identical .bak, then RCON `em reload`.
- Pre: 437 B / SHA-256 379793E1C5A2C6AA83316E573AF353E0AE3C87108529BEAC472E75AD03210609.
- In-place backup: goblin_invader_summon_2.yml.bak-20261130-chestplatefix — 437 B / 379793E1… (byte-identical to pre-placement live).
- Placed: 438 B / SHA-256 1598F11452B0D58A246C51F28F7B6CB3D9539F14155F234E340A37643CBEC830 (byte-equal to the staged candidate; grep CHAIMAIL on placed file = 0).
- Marker: INSTALLED-TEXT.txt in this folder.

### 2. Content pack update — Free Goblins v0→10 + Adventurers Guild Hub v26→28 (Install 2 of 2)
- Method: RCON `em updatecontent` (Nightbreak bulk selection: mode=update, outdated=2, accessDenied=0, selected=2). Imported 10-free-elitemobs-goblin-events.zip and the-adventurers-guild.zip; hub world em_adventurers_guild was unloaded, replaced, re-imported and loaded. No NOT LINKED / NO ACCESS — the manual-import fallback was not used.
- Fleet delta re-applied: the import reset dungeonLockoutMinutes to the stock 4320 in both package descriptors; restored to the fleet value 120 in place, with the stock copies kept as .bak-20261130-prelockout120 beside each file. The packet's step-5 `em reload` was superseded by the window's restart (reload-equivalent, recorded in the run record).
- Final package files (post-window, read back PC-side):
  - content_packages/adventurers_guild_hub.yml — 925 B / SHA-256 56C51E021D7713339B009FE61403BBB4D0C099B547A87297D27FCF567BC5C534; dungeonVersion: 28; dungeonLockoutMinutes: 120.
  - content_packages/free_goblins_event_pack.yml — 1,846 B / SHA-256 7AD07B8E6AC2ED95FB26B12B8F3E0B89BF4EEF6F4F900B2E6E86573DA0D17956; dungeonVersion: 10; dungeonLockoutMinutes: 120.
- Note on the goblin pack: the v10 content bytes were already live (early-access arrival, per the Nov 26 finding); this update caught the descriptor/version up 0→10. Zero goblin content files changed — see the census summary.
- Marker: INSTALLED.txt in this folder.

## Backup / snapshot
- Panel snapshot: snapshot-11302026.1134 — ONE panel backup for the chained window (completed 11:35:55 CT, last_result ok; 4 known live-locked non-world files skipped, no world data lost). Retention pruned snapshot-11302026.0341; post-backup store 6 snapshots — cap PASS. Method: panel POST /api/snapshot, verified in the run record.
- Pack-scope net: live-backup-20261130.zip — 182,990 B / SHA-256 895459506bd0cac946c13711478560db2c1f047ced2279b3705372376b0f1b2c (191 files, both packs' enumerated scopes; SHA-256 computed PC-side at creation and re-computed on the VM copy after transfer: match).

## Gates and boot verify
- Emptiness gate: RCON `list` twice ~60 s apart, both "There are 0 out of maximum 10 players online." Live gates fresh on PC matched RECEIPTS.md exactly (hub pkg 872 B / 3A8292AF… dungeonVersion 26, lockout 120; goblin pkg 944 B / 722454A5…, no version field, lockout 120; imports folder empty; boot-log outdated WARN count 2).
- Restart: stop verified (online=false, last_exit 2026-11-30T11:41:42-06:00); start 11:42:17 CT, pid 25168; boot Done (35.440s) at 11:42:53. Downtime ~35 s at 0 players.
- Boot verify (method: grep/read-back of the new boot's latest.log, fs1130-verify.txt in the run folder):
  - "is outdated" WARN count = 0 (was 2 before the window).
  - dungeonVersion hub = 28.
  - SEVERE = 0; EliteMobs ERROR = 0; "EliteMobs fully initialized!" present (EliteMobs v10.9.17).
  - goblin_invader_summon_2 mentions in the new boot log = 0 — the "incorrect entry for chestplate" WARN is gone at boot, closing the TEXT packet's boot-case verify.
  - Guild state unchanged: "ExcelGuildGate enabled: 5 of 5 seals broken, guild OPEN".
  - em_adventurers_guild dimension present (37 files post re-import; 47 pre).
- End state: server ONLINE (pid 25168), 0 players, white-list=false exactly as arrived.

## Census diff summary
Full summary in CENSUS-DIFF-SUMMARY.md in this folder (grounded in the run record and fs1130-census-diff.txt). Headline: full EliteMobs-folder hash census 4,591 → 4,601 rows; ADDED 10 / REMOVED 0 / CHANGED 157.

## Rollback
- Content packs: restore live-backup-20261130.zip (both packs' pre-update scopes, byte-exact) and/or panel snapshot snapshot-11302026.1134, then restart. The pre-lockout stock descriptors are also preserved live as .bak-20261130-prelockout120 beside each package file.
- TEXT fix: restore goblin_invader_summon_2.yml.bak-20261130-chestplatefix (byte-identical to pre-fix live) in place and reload EliteMobs.
- No rollback was needed; the window closed clean.

## Surfaces / proof follow-ons (status as stated in the INSTALLED markers and run record)
- Owed via D228 drops filed at filing time (drop-1796059711448/449/450, already claimed by the follow-on relay); follow-on lanes own these, not the install window:
  - Post-install self-test in EM worlds (hub visit + goblin event spot-check + screenshots) — OWED, owner: self-test lane via relay.
  - What's New (website) + Guide/website check — OWED, owner: surfaces lane via relay.
  - Records package (this record + census summary + draft record PR) — this lane.
- What's New in-game: filed mid-window as its own PENDING TEXT entry (2026-11-30-em-content-packs) for the next failsafe fire. FLAG carried from the run record: that entry's mandated wording claims "updated goblin event bosses, powers, sounds and loot," but the census diff shows 0 goblin content files changed (descriptor-only catch-up). Per the entry's own condition, the placing lane must STOP and re-draft the wording to match the diff before placing.
- Publication claim (G2) for the install lane: no GitHub or Drive write was made by the install window. This records lane's GitHub write is the draft record PR below.

## Draft record PR
- Repo: ElMikeExcel/wrv-plugins (Homebase checkout D:\muse-servers\wrv-git\wrv-plugins; GitHub writes via the Homebase native-git lane through the bridge router).
- Branch: record/em-content-packs-20261130
- Package path: packages/em-content-packs-20261130/
- PR: (filled in below once opened — this PR stays an OPEN DRAFT and is never merged, per house rule.)
