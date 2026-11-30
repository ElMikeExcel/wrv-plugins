# SURFACES PREP — EliteMobs content packs update (P-AUDIT-EM-CONTENT-PACKS-20261130)

Desk legs only, prepared by the surfaces worker lane dispatched by the follow-on relay (D228).
Prepared: Nov 30, 2026, ~11:42 AM CT (re-checked at prep time).
Scope of this file: read-only current-state checks + one DRAFT website What's New entry.
Nothing in this file is published, installed, or placed in game.

## 1. Install status (re-checked by this lane)

- `~/workspace/em-content-packs-update-20261130/INSTALLED.txt`: **ABSENT** at prep time.
  The install has NOT landed yet.
- `~/workspace/wrv-install-queue/MANIFEST.md`: the pack update entry is still
  **PENDING** — heading at line 35: "PENDING — EliteMobs content packs update:
  Free Goblins v0→10 + Adventurers Guild Hub v26→28 (Nov 30, 2026)", with the
  packet pointer, live-jar gate, scope, and marker
  (`~/workspace/em-content-packs-update-20261130/INSTALLED.txt`) as filed.
- The install window's pre/post census diff — the only authoritative record of
  what actually changes in v0→10 and v26→28 — does **not exist yet**. No public
  per-version changelog exists for either pack (per RECEIPTS.md), so no final
  surface wording can be written until that diff exists.

## 2. Current-state checks (read-only)

Search method: targeted text searches for "goblin", "Adventurers Guild",
"Adventurer's Guild", "Guild Hub", "Free Goblins", and pack-version patterns
(v10 / v26 / v28 / dungeonVersion) in each surface source below. Paths were
found by searching the workspace, not guessed.

### 2a. WRV website source

- Most recent live website snapshot in the workspace:
  `~/workspace/dest15-website-20261126/work/live-index-after.html`
  (816,135 B; the Nov 26, 2026 published state — the latest live pull on file).
- Mentions found: "goblin" ×19, "Adventurers Guild" ×45, "Adventurer's Guild"
  ×10, "Guild Hub" ×7. Includes a What's New / change-log entry
  `id="cl-free-goblins"`: "Goblin events are live: 10 goblin bosses roam the
  world. Added November 15, 2026. The Free Goblins Events Pack added 10 timed
  goblin events…" — descriptive only.
- Pack versions: **none**. No v0, v10, v26, v28, or dungeonVersion string
  anywhere in the file.
- Stale content needing an update after the refresh: none that states a pack
  version. The Nov 15 goblin entry stays historically accurate as written.
  What is owed after install is a NEW What's New entry (draft in §3 below),
  not a correction to existing copy — unless the census diff shows a described
  behaviour changed, which only the diff can tell.
- Note: `~/workspace/website-publish/index.html` is an older (Oct 2026)
  snapshot and was not used as the current-state source.

### 2b. Guide knowledge source

- `~/workspace/site-ai/ai-knowledge.json` (668,479 B) — the Guide's knowledge
  file (the wrv-site-ai Worker knowledge; the website is the canon it is
  built from).
- Mentions found: "goblin" ×18, "Adventurers Guild" ×43, "Adventurer's Guild"
  ×8, "Guild Hub" ×7, "Free Goblins" ×1 — the same Nov 15, 2026 goblin-events
  entry as the website ("10 goblin bosses roam the world… 10 timed goblin
  events"), plus extensive Adventurers Guild / Guild Hub teaching (e.g. /ag
  travel, "Finding the AG!" first quest, Casus).
- Pack versions: **none** (no v10 / v26 / v28 / dungeonVersion).
- Stale content: none stating pack versions. Guide copy is descriptive, so it
  likely needs **no change** for a pure content refresh — final call is gated
  on the census diff: if the diff shows hub NPCs, quests, or goblin event
  behaviour changed in ways the Guide teaches, those entries get updated in
  the post-install surfaces pass; if not, this check closes as "no change
  needed" with the diff as evidence.
- Older/secondary file also checked: `~/workspace/site-ai/knowledge.txt`
  (142,758 B) — "Adventurers Guild" ×7, "Guild Hub" ×1, "goblin" ×0, no pack
  versions.

### 2c. AutoBroadcaster tips (rotation tips)

- Live config copy on file: `~/workspace/autobroadcaster/config.yml`
  (also `~/workspace/autobroadcaster/config-12-tips-2026-10-21.yml`).
- Mentions found: "goblin" ×0 in both files. No tip mentions the goblin
  events at all, and no tip mentions pack versions.
- Guild mention: exactly one tip, and it is **already stale, independent of
  this pack update**: "The guild hall stays sealed until the family breaks
  all five seals… We are at 0 of 5 — the first seal is up for grabs."
  The guild has been open since Nov 14, 2026 (5 of 5 seals broken, per the
  website and Guide knowledge above). This tip does NOT need updating
  *because of* the pack refresh, but it is recorded here as pre-existing
  stale content in a checked surface for the post-install surfaces pass to
  disposition.
- Verdict for this pack update: no tip change is required by the refresh
  itself (no goblin tip exists to update, no version is stated). Adding a
  new goblin-events tip is optional and is NOT drafted here — it would be a
  separate decision in the post-install pass.

### 2d. In-game menu sources (ExcelMenu + ExcelBedrockMenu)

- ExcelMenu (Java) menu definitions:
  `~/workspace/excelmenu/src/ExcelMenu/menus/` — the guild appears as a
  travel destination only: `teleport_confirm_guild.yml` ("Teleport to the
  Guild?", "Adventurers Guild", "Take me to the guild hall"), plus guild
  references in `server_menu.yml` and `commands_menu.yml`.
  "goblin": **×0** across all menu .yml files in that folder.
- ExcelBedrockMenu (Bedrock), latest build on file (1.5.29):
  `~/workspace/excelbedrockmenu-1.5.29/config.yml` and `plugin.yml` —
  no "goblin" and no "guild" mention in either file. The menu itself is
  built in code, and the Java source does carry the guild as a travel
  destination only: `~/workspace/excelbedrockmenu-1.5.29/src/com/winkreyes/excelbedrockmenu/ExcelBedrockMenu.java`
  — a dynamic "Adventurers Guild" button (label computed from guild lock
  state at menu-open time), a "Teleport to the Adventurers Guild?" form,
  and the `/ag` catalogue entry {"ag", "Teleport to the Adventurers
  Guild"}. "goblin": **×0** in the BedrockMenu source.
- Pack versions: **none** in any menu source checked.
- Stale content: none relating to the two packs. The menus point players at
  the guild (/ag travel) and do not describe goblin events or pack builds,
  so the refresh needs **no menu change** — subject to the same census-diff
  gate (if the diff were to move/rename a hub destination the menus point
  to, that would reopen this check; nothing in the known scope suggests it).

### 2e. In-game What's New (ExcelWhatsNew) — NOT this lane's

- The in-game ExcelWhatsNew entry for this update is already filed in
  `~/workspace/wrv-install-queue/MANIFEST.md` (lines 50–56) as a separate
  **PENDING (TEXT — LIVE-EDIT EXEMPTION)** entry
  (id `2026-11-30-em-content-packs`), conditioned on INSTALLED.txt existing
  and the census diff being read, for the install failsafe to place.
  This lane does not draft, place, or duplicate it.

## 3. DRAFT website What's New entry — DO NOT PUBLISH

> **DRAFT — DO NOT PUBLISH.** Final wording is gated on the install window's
> pre/post census diff in INSTALLED.txt / the install run record, which does
> not exist yet. This draft is limited to the known scope only: the goblin
> events refreshed to v10 and the Adventurers Guild hub refreshed to v28.
> If the census diff shows only one pack updated, or different content than
> the known scope, this draft must be re-written to match the diff before
> anything is published.

Draft entry (website What's New, newest first):

---

**Goblin events and the Adventurers Guild hub — refreshed**

The goblin world events and the Adventurers Guild hub have been refreshed to
their latest builds: the Free Goblins events are now on v10 and the
Adventurers Guild Hub on v28.

What that means in game: the 10 goblin events out in the world run their
current build, and the guild hub at /ag runs its current build. Nothing about
how you play changes — events still start near a player out in the world and
are announced in chat, and /ag still takes you to the guild hall.

---

## 4. Close-out note

- Publishing the website What's New entry above, and finalizing every check
  in §2, happen **only after** `~/workspace/em-content-packs-update-20261130/INSTALLED.txt`
  exists **with the install window's pre/post census diff** (also in the
  install run record). Until then this file is prep only.
- After INSTALLED.txt lands, the post-install surfaces pass must:
  1. Read the census diff first; confirm both packs actually updated
     (Free Goblins v0→10, Adventurers Guild Hub v26→28) or re-draft §3 to
     match the diff only.
  2. Publish the website What's New entry (website = full-detail canon).
  3. Re-run the §2b Guide check against the diff and update Guide knowledge
     only if the diff changed something the Guide teaches.
  4. Disposition the pre-existing stale AutoBroadcaster guild tip recorded
     in §2c (stale since the guild opened Nov 14, 2026; not caused by this
     update).
  5. Confirm the in-game ExcelWhatsNew entry was placed by the install
     failsafe under its own TEXT PENDING MANIFEST entry — it is not this
     lane's and not this file's to place.
- Hard limits observed by this lane: no installs, no live-server edits, no
  website publishing, no GitHub pushes, no messages/posts, no edits to
  MANIFEST.md, MEMORY.md, or AGENTS.md. This file is the lane's only write.
