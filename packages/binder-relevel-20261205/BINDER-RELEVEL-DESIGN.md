# Binder of Worlds — Re-Level Design (M-29, 100 → 140–180)

- Item: P-BINDER-RELEVEL-20261205
- Claim handle: drop-1796462914497.json, claimer board-supervisor,
  run 1584, item P-BINDER-RELEVEL-20261205
  (claimed 2026-12-05T09:29:26Z — verified in the brief before starting)
- Lane: Board Supervisor run 1584 design worker. DESIGN ONLY — no
  build, no pack/config/live file was changed by this lane.
- Ruling implemented: Mike, Dec 5, 2026, 03:28 CT (gear audit
  proposal 1, option a): re-level Binder of Worlds' content from its
  uniform level 100 up into its asserted 140–180 band, so the finale
  is self-consistent and completing it no longer yields gear 40
  levels below the player's entry kit.
- Base census sources: Dec 3, 2026 investigation
  (~/workspace/binder-of-worlds-investigation-20261203/REPORT.md) +
  gear audit GAP #28 (~/workspace/board-r1584-wave/GEAR-AUDIT-RECORD.md)
  + this lane's read-only extraction of the as-downloaded pack zip
  (~/workspace/user/files/em-free-content-binder-of-worlds_23_o643.zip,
  md5 b35d47daaa8484839493a2d40e75d066, byte-identical to the _20_
  download per the Dec 3 report) for per-file names, multipliers,
  loot wiring, and power references. No live pull was needed: the
  pack is not installed live (descriptor `isEnabled: false`, gear
  audit live-premise check Dec 5, 2026), so the zip IS the content
  that will be imported at setup.

---

## 1. Base census — what exists today (all level 100)

Binder is a **single instanced sanctum boss fight**, not a multi-zone
pack: one Ender Dragon boss fought in 4 sequential phases (phase
files trigger at 0.75 / 0.50 / 0.25 HP from phase 1), with authored
reinforcements and minibosses, and all unique loot wired to the
**phase 4** file only. There are no quests.

### 1a. Bosses — 18 files, 18/18 at `level: 100`

| # | File (custombosses/the_binder_of_worlds/) | Entity / role | HP mult | DMG mult |
|---|---|---|---|---|
| 1 | em_id_binder_of_worlds_phase_1.yml | ENDER_DRAGON — Binder, phase 1 | 120 | 1.8 |
| 2 | em_id_binder_of_worlds_phase_2.yml | ENDER_DRAGON — phase 2 (75% HP) | 120 | 1.8 |
| 3 | em_id_binder_of_worlds_phase_3.yml | ENDER_DRAGON — phase 3 (50% HP) | 120 | 1.8 |
| 4 | em_id_binder_of_worlds_phase_4.yml | ENDER_DRAGON — phase 4 (25% HP), finale; carries uniqueLootList + classLoot | 120 | 1.8 |
| 5 | em_id_binder_of_worlds_phase_1_melee_miniboss.yml | RAVAGER — Reality Uprooter (miniboss) | 1.0 | 1.0 |
| 6 | em_id_binder_of_worlds_phase_1_ranged_miniboss.yml | BLAZE — Reality Ruiner (miniboss) | 1.0 | 1.0 |
| 7 | em_id_binder_of_worlds_phase_1_status_miniboss.yml | WITCH — Reality Wrencher (miniboss) | 1.0 | 1.0 |
| 8 | em_id_binder_of_worlds_phase_1_melee_reinforcement.yml | HUSK — Reality Waster (trash) | 1.0 | 1.0 |
| 9 | em_id_binder_of_worlds_phase_1_ranged_reinforcement.yml | SKELETON — Reality Ruiner (trash) | 1.0 | 1.0 |
| 10 | em_id_binder_of_worlds_phase_1_status_reinforcement.yml | WITHER_SKELETON — Reality Rupturer (trash) | 1.0 | 1.0 |
| 11 | em_id_binder_of_worlds_phase_1_parkour_reinforcement.yml | SHULKER — Reality Harbinger (trash) | 1.0 | 1.0 |
| 12 | binder_of_worlds_phase_1_endermite_reinforcement.yml | ENDERMITE — Reality Corruptor (trash) | 0.25 | 0.6 |
| 13 | em_id_binder_of_worlds_phase_3_enderman_reinforcement.yml | ENDERMAN — Reality Slayer (trash) | 1.0 | 1.0 |
| 14 | em_id_binder_of_worlds_phase_3_ghast_reinforcement.yml | GHAST — Reality Shredder (trash; also summoned by phase 4) | 1.0 | 1.0 |
| 15 | em_id_binder_of_worlds_phase_3_shulker_reinforcement.yml | SHULKER — Reality Riftrender (trash) | 1.0 | 1.0 |
| 16 | em_id_binder_of_worlds_phase_3_zapper_reinforcement_normal.yml | RABBIT — ray-tower zapper, normal | 120.0 | 0.1 |
| 17 | em_id_binder_of_worlds_phase_3_zapper_reinforcement_hard.yml | RABBIT — ray-tower zapper, hard | 120.0 | 0.1 |
| 18 | em_id_binder_of_worlds_phase_3_zapper_reinforcement_mythic.yml | RABBIT — ray-tower zapper, mythic | 120.0 | 0.1 |

Spawn mechanics that matter for the design:

- Phase 1 summons every phase-1 reinforcement/miniboss with
  `inheritLevel: true` — in-fight spawns take the **summoning
  boss's** level, whatever their own file says. Their file levels
  still govern any direct/scripted spawn and are the value a census
  or audit reads, so the patch sets them explicitly anyway.
- Phase 3's ray-tower power scripts summon the zapper file **by
  name** (`SUMMON_REINFORCEMENT sValue: …zapper_reinforcement_
  normal.yml`, and the hard/mythic power variants likewise) with no
  inherit flag visible in the script — the zapper's own file level
  is the operative one there.
- Phase 4 summons the phase-3 ghast with `inheritLevel: true`.

### 1b. Fixed drop items — 34 files, 34/34 at `level: 100`

All in customitems/the_binder_of_worlds/{normal,hard,mythic}/, all
`itemType: unique`, `scalability: scalable`, all wired at
`chance: 0.02` per item in phase 4's uniqueLootList, gated by
difficultyID (0 normal / 1 hard / 2 mythic). Names are the authored
display names (DPS pieces carry the &d colour, tank pieces &5).

| Slot / role | Normal (diff 0) | Hard (diff 1) | Mythic (diff 2) |
|---|---|---|---|
| Sword DPS | [Normal] Shadow Carver | [Hard] Enduring Shadow Carver | [Mythic] Radiant Shadow Carver |
| Axe tank | [Normal] Shadow Executioner | [Hard] Enduring Shadow Executioner | [Mythic] Radiant Shadow Executioner |
| Helmet DPS | [Normal] Shadow Headgear | [Hard] Enduring Shadow Headgear | [Mythic] Radiant Shadow Headgear |
| Helmet tank | [Normal] Shadow Headgear | [Hard] Enduring Shadow Headgear | [Mythic] Radiant Shadow Headgear |
| Chestplate DPS | [Normal] Shadow Mail | [Hard] Enduring Shadow Mail | [Mythic] Radiant Shadow Mail |
| Chestplate tank | [Normal] Shadow Mail | [Hard] Enduring Shadow Mail | [Mythic] Radiant Shadow Mail |
| Leggings DPS | [Normal] Shadow Breeches | [Hard] Enduring Shadow Breeches | [Mythic] Radiant Shadow Breeches |
| Leggings tank | [Normal] Shadow Breeches | [Hard] Enduring Shadow Breeches | [Mythic] Radiant Shadow Breeches |
| Boots DPS | [Normal] Shadow Greaves | [Hard] Enduring Shadow Greaves | [Mythic] Radiant Shadow Greaves |
| Boots tank | [Normal] Shadow Greaves | [Hard] Enduring Shadow Greaves | [Mythic] Radiant Shadow Greaves |
| Shield tank | [Normal] Shadow Bracelet | [Hard] Enduring Shadow Bracelet | [Mythic] Radiant Shadow Bracelet |
| Shield DPS | — (not authored for normal) | — (not authored for hard) | [Mythic] Radiant Shadow Bracelet |

Count check: normal 11 + hard 11 + mythic 12 = **34** ✓ (matches
the Dec 3 census). The mythic-only DPS shield is an authored
asymmetry of the upstream pack; this design does not add or remove
items. Phase 4 also drops `unbind_scroll.yml` at chance 0.25 on
mythic (difficultyID 2) — that file is not part of this pack's 34
(it is a shared EliteMobs item) and is **out of scope**: no change.

### 1c. Class-loot templates — 19 files, NO level field (not in the 34)

customitems/the_binder_of_worlds/loot/cl_binder_of_worlds_unbound_*.yml
— CLASS_LOOT templates (Worldwedge axe, Last Orbit bow, Riftcatcher
crossbow, Severed Horizon sword, Collapsed Star mace, Far Shore
spear, Axis of the End staff, Unravelling Thread wand, Eventide
Reaper hoe, Three Endings trident, Unbound Aegis shield, and the
DPS/tank helmet/chestplate/leggings/boots families). They carry
**no `level:` field at all**: EliteMobs generates the actual item
at the dropping boss's level. Phase 4 has `classLoot: true`,
`classLootRank: BOSS`, `classLootDifficulty: AUTO`, and all 19
templates are wired in its uniqueLootList at chance 1.0.

Consequence: these items need **no file edit** — re-levelling
phase 4 to 180 makes the generated class loot generate at ~180
automatically. This is a mechanism claim the proof plan (§6, leg 4)
must verify on the mirror, not assume.

### 1d. Descriptor

content_packages/binder_of_worlds_sanctum.yml (live pull Dec 5,
2026, banked at ~/workspace/board-r1584-wave/gear-pulls/
binder-package-live-20261205.yml, 1,201 B / SHA-256 226dc99b…):

- name: `&2[lvl 100] &5The Binder Of Worlds`
- `contentLevel: 50` — upstream's stale metadata (Dec 3 report §3:
  matches nothing in the pack; no WRV machinery reads it)
- difficulties levelSync: normal 205 / hard 200 / mythic 195
- `dungeonLockoutMinutes: 120` (our D190 edit — the patch must
  preserve it; it is a pre-existing local divergence, see §5)

### 1e. Powers — 12 files, no level fields

powers/the_binder_of_worlds/{normal,hard,mythic}/ — harm sphere
(phase 1), suppression barrier (phase 2), ray towers (phase 3),
pull sphere (phase 4), each per difficulty. They carry scripted
effects (HARM potion applications, PUSH, block placement, summons),
no `level:` fields, and are **not edited** by this design. Their
non-scaling behaviour is a named break risk in §4.

---

## 2. The scaling rule (explicit)

Binder's internal order has exactly two axes, and the design uses
both — nothing else:

- **Axis 1 — encounter order (bosses).** The fight is a fixed
  sequence: phase-1 trash → phase-1 minibosses → dragon phases
  1→2→3→4, with phase-3 adds arriving in their phase. The sequence
  is grouped into **5 tiers of 10 levels, 140–180**:
  tier T(n) = 140 + 10×(n−1), n = 1..5.
- **Axis 2 — difficulty tier (items).** All fixed items drop from
  the single finale boss, so items cannot scale by encounter
  position; they scale by the pack's own authored difficulty axis:
  **mythic = the finale boss's level (180); hard = −10 (170);
  normal = −20 (160)**. Every difficulty's drops stay strictly
  above the entry tier (140), so no clear of Binder — on any
  difficulty — yields gear at or below the gear the player
  brought in.

Everything in Part A (§7) is a mechanical application of these two
rules. Anything that required a judgment beyond them is in Part B.

### 2a. Boss targets (current → target)

| Tier | Target | Files |
|---|---|---|
| T1 | 100 → **140** | phase_1_melee_reinforcement, phase_1_ranged_reinforcement, phase_1_status_reinforcement, phase_1_parkour_reinforcement, phase_1_endermite_reinforcement (5 trash) |
| T2 | 100 → **150** | phase_1_melee_miniboss, phase_1_ranged_miniboss, phase_1_status_miniboss, em_id_binder_of_worlds_phase_1 (dragon P1) (4) |
| T3 | 100 → **160** | em_id_binder_of_worlds_phase_2 (dragon P2), phase_3_enderman_reinforcement, phase_3_ghast_reinforcement, phase_3_shulker_reinforcement (4) |
| T4 | 100 → **170** | em_id_binder_of_worlds_phase_3 (dragon P3), phase_3_zapper_reinforcement_normal, phase_3_zapper_reinforcement_hard, phase_3_zapper_reinforcement_mythic (4) |
| T5 | 100 → **180** | em_id_binder_of_worlds_phase_4 (dragon P4, finale) (1) |

Count check: 5 + 4 + 4 + 4 + 1 = **18** ✓.

Notes on the grouping (all consequences of Axis 1, not new
choices): the dragon's own phases climb 150 → 160 → 170 → 180, so
the fight escalates inside itself; phase-3 trash sits at the
phase-2 dragon's tier (160) because it is encountered between
phases 2 and 3; zappers sit at the phase-3 dragon's tier (170)
because the ray towers are a phase-3 mechanic and the tower script
spawns them by file level. Phase-1 in-fight spawns inherit the
phase-1 dragon's 150 regardless (§1a) — the T1/T2 file levels
govern direct spawns and keep the census honest; the proof plan
checks the inherited value in-fight (§6, leg 2).

### 2b. Item targets (current → target)

| Difficulty | Target | Files |
|---|---|---|
| Normal (diff 0) | 100 → **160** | all 11 normal drop files |
| Hard (diff 1) | 100 → **170** | all 11 hard drop files |
| Mythic (diff 2) | 100 → **180** | all 12 mythic drop files |

Count check: 11 + 11 + 12 = **34** ✓.

### 2c. Everything else — target = unchanged

- 19 class-loot templates: no edit (no level field; generation
  follows the phase-4 boss to ~180 — §1c, proof leg 4).
- Descriptor name: `[lvl 100]` → `[lvl 140-180]` (a label stating
  the pack's real levels after the re-level; mechanical).
- Descriptor `levelSync` 205/200/195: **unchanged**. The caps sit
  above the new band top (180 < 195), so they keep working exactly
  as authored — effectively no cap on normal, ceiling caps on
  hard/mythic. Raising them is impossible past EliteMobs' ~200
  ceiling on hard and pointless on the others; lowering them would
  be a difficulty redesign, not a re-level.
- `healthMultiplier`, `damageMultiplier`, enchantment lists,
  potion effects, drop chances (0.02 unique / 1.0 class / 0.25
  unbind scroll), lockout, spawn mechanics: **unchanged** in
  Part A. The multiplier question is real but it is a balance
  choice — it is staged in Part B (§7), not smuggled into A.
- Descriptor `contentLevel: 50`: Part B (§7) — changing upstream
  metadata we previously resolved to leave alone is a judgment
  call, even though 50 is provably wrong.

---

## 3. Item-level consequences

- **Entry side.** Vampire Manor (M-28, dynamic, band 120–140)
  exit gear reaches ~140 (gear audit GAP #28). Binder's entry
  content is now 140 (T1 trash) with the first dragon phase at
  150: a player arriving in full Vampire-exit gear is at-level
  for the trash and 10 under the boss — a normal finale step-up,
  not a wall, and exactly the relationship the 140–180 band
  asserts. Before this re-level the same player fought level-100
  content: 40 levels of over-gear, no challenge, no reward.
- **Exit side.** A normal-difficulty clear yields 160 uniques
  (+20 over entry gear); hard yields 170; mythic yields 180, plus
  class loot generated at ~180 on every difficulty. Binder is the
  last headline pack (phase 7, nothing releases after it), so
  there is no next-expansion entry obligation — the gear-sufficiency
  principle (complete a pack → hold entry gear for the next) is
  satisfied trivially, and the finale's own rewards are now the
  top of the ladder instead of 40 levels below its door.
- **Within-pack progression is difficulty progression.** Because
  all unique loot is wired to phase 4 only, there is no
  phase-by-phase gear ramp inside Binder and this design does not
  invent one: the ramp a player experiences is normal 160 → hard
  170 → mythic 180 across repeat clears, which matches how the
  pack's lockout + difficulty structure already works.
- **HLK side effect.** Killing the re-levelled bosses raises
  HighestLevelKilled to as high as 180. Binder is last in
  storyline order and its own release gate (asserted band
  140–180, DUE floor 140) is upstream of the fight, so no later
  gate is distorted; Diamond League's 100–200 band already spans
  the range. No action needed; noted so it is not a surprise.
- **Economy side effect.** EliteMobs loot/XP/currency scale with
  mob level, so the finale becomes the best per-kill farm on the
  server. It is gated by the 120-minute dungeon lockout and is
  the endgame's terminal content — accepted as designed in Part A;
  flagged here so the build lane's self-test records observed
  payout rather than discovering it later.

---

## 4. Where straight scaling breaks — named risks + handling

EliteMobs level is not a cosmetic label: with `normalizedCombat:
true` on all four dragon files, mob health and damage are computed
from level, then multiplied by the file's multipliers. Four places
where that does **not** scale linearly, with the design's handling:

1. **Dragon health pool (healthMultiplier 120 × level scaling).**
   The dragon's effective HP at level 150–180 with a ×120
   multiplier will grow far more than the +50–80% the level numbers
   suggest, because EM's per-level health curve is itself
   compounding. Risk: a finale that is not harder, just longer —
   time-to-kill ballooning past fun in ~140 entry gear.
   Handling: **do not pre-trim in Part A.** The mirror proof
   (§6, leg 3) measures TTK per phase in staged Vampire-exit
   (~140) gear and reports the numbers; any multiplier trim is
   Part B decision B2, taken with those numbers in hand.
2. **Dragon damage (damageMultiplier 1.8 × level scaling) vs
   scripted power damage (fixed).** The dragon's contact/bombardment
   damage scales with level; the scripted powers do not — the harm
   spheres apply HARM amplifier 0 for fixed ticks, the pull sphere
   and suppression barrier do positional effects, the ray towers
   place blocks and summon zappers. Risk: the fight's damage
   profile tilts — level-scaled hits may one-shot a ~140-geared
   player while the scripted mechanics (the fight's actual
   signature) become relatively weaker noise. Handling: proof
   leg 3 measures hits-to-kill against the tester in ~140 gear
   and in Binder normal-clear (160) gear; if level-scaled damage
   one-shots at entry gear, that is a Part B finding (B2 covers
   the damage multiplier under the same decision).
3. **Zapper rabbits (healthMultiplier 120.0, damageMultiplier 0.1).**
   Zappers are a tower mechanic mob, not a combat mob — but at
   tier 170 with a ×120 health multiplier their HP pool is
   dragon-class in miniature, and the ray-tower phase could stall
   on killing rabbits. Their file level cannot simply be left at
   100 either: the tower scripts summon them by filename, so a
   100 would be a real in-fight inconsistency. Handling: Part A
   sets them to 170 per the rule; proof leg 5 times a zapper kill
   explicitly; a zapper-specific carve-out (e.g. level 170 with a
   reduced healthMultiplier) is Part B decision B3, only if the
   timing proves bad.
4. **Item stat generation vs fixed enchantment lists.** The 34
   uniques are `scalability: scalable`, so EM regenerates their
   level-based stats at 160/170/180 — but their authored
   enchantment lists and potion effects were tuned at level 100
   (e.g. mythic Shadow Carver: DAMAGE_ALL 11, hunter 3). The
   *relative* gap between difficulties may widen or compress once
   level-stats move and enchants don't. Handling: no enchant
   edits in this design (editing them is re-authoring, Part B
   territory if ever); proof leg 4 inspects one generated item
   per difficulty and records its full stat block so any
   compression is on the record.

Also noted, not a break: reinforcements summoned with
`inheritLevel: true` will fight at their summoner's tier (150 in
phase 1, 180 for phase-4 ghasts), not their file tier. That is the
pack's authored behaviour at any level and is consistent within
each phase; the design accepts it and the proof checks it.

---

## 5. Maintained local patch design

The re-level is implemented as a **data patch on the pack files**,
never as hand-edits to a live folder, so an upstream pack update
can never silently overwrite it: it either reapplies cleanly or
halts loudly.

### 5a. Where the patch lives

New working folder (created by the build lane, not this lane):
`~/workspace/binder-relevel-patch-20261205/` containing:

- `PATCH-MANIFEST.yml` — the patch's source of truth. One entry
  per touched file (53 entries: 18 bosses + 34 items + 1
  descriptor): pack-relative path, the field changed (`level`, or
  descriptor `name`), current upstream value, target value, the
  file's SHA-256 **before** patching (upstream state) and
  **after** patching (patched state). Plus pack-level anchors:
  the source zip's md5 (b35d47daaa8484839493a2d40e75d066) and the
  descriptor's pre-existing local divergence
  (`dungeonLockoutMinutes: 120`, D190) recorded as an already-known
  local edit the patch must preserve, not "fix".
- `apply_patch.py` — the idempotent applier (below).
- `verify_patch.py` — the drift checker (below).
- `PATCH-RECORD.md` — build lane's record (created at build time).
- A records package for wrv-plugins (draft PR, never merged, per
  standing routing rules) depositing PATCH-MANIFEST.yml + both
  scripts after the build lands — publication follows the G2
  duplicate-guard + claim-line discipline at that time.

### 5b. Reapplication mechanism (apply_patch.py)

For each manifest entry, against a target tree (a fresh pack
extraction or the live EliteMobs folders):

1. Hash the target file.
   - Hash == patched SHA-256 → already applied; no-op (idempotent).
   - Hash == upstream SHA-256 → apply: a line-anchored replacement
     of the file's single top-level `level: 100` line (or the
     descriptor name string) with the target value; assert exactly
     one replacement occurred; re-hash and assert it equals the
     manifest's patched SHA-256. Any assertion failure aborts the
     whole run with no partial writes (apply to a temp tree, swap
     on success).
   - Hash == **neither** → **HALT, write nothing.** The upstream
     pack changed underneath us. The script writes a divergence
     flag (below) naming the file and both expected hashes vs the
     found hash, and exits non-zero.
2. Files not in the manifest are never touched. New upstream files
   (a boss/item the manifest doesn't know) are reported as
   UNPATCHED-NEW by verify_patch.py — a new level-100 boss in a
   140–180 pack is drift by definition.

Because the patch keys on content hashes rather than on "whatever
is there", an upstream update that re-downloads the pack over the
live folders returns files to their upstream hashes → the next
apply run reapplies cleanly. An upstream update that *changes*
content trips the halt instead of being silently absorbed or
silently overwritten.

### 5c. Drift detection

- `verify_patch.py` (read-only): compares a target tree against
  PATCH-MANIFEST.yml and prints one line per file —
  PATCHED / UPSTREAM (patch lost, reappliable) / DIVERGED
  (unknown hash) / MISSING / UNPATCHED-NEW — plus a summary count.
  Exit 0 only when all 53 are PATCHED and no UNPATCHED-NEW exist.
- **When it runs:** (i) as a step in the build lane's install
  packet verification; (ii) as an added leg of the nightly plugin
  audit's config-parse census for the Binder files specifically
  (the audit already parses live configs nightly per the Dec 4,
  2026 ruling — the build lane files this as that audit's
  Binder addendum, it does not create a new cron); (iii) as a
  mandatory step in any future Binder pack-update packet — the
  elitemobs content-drop check that spots a new Binder zip
  version must route through apply_patch.py before install, and
  the packet's verification section names the verify output.
- **Divergence flag:** on DIVERGED or UPSTREAM-after-install,
  verify writes `~/workspace/binder-relevel-patch-20261205/
  DIVERGENCE.md` (timestamp, file, expected vs found hash, state)
  and the finding surfaces as a board/backlog item — the pack is
  never left quietly at level 100 again. That silent-revert state
  is exactly the Dec 3 failure shape (content contradicting its
  asserted band with nothing flagging it).

### 5d. Install path (for the build lane, not executed here)

The patched files reach the server only through the normal route:
build lane applies the patch to a staging tree → packet filed in
the MANIFEST as a pointer stub with live-premise receipts (G1) →
failsafe installs (backup-first; the pre-patch live files are the
rollback). This design lane files nothing in the MANIFEST.

---

## 6. Proof plan (for the build lane — NOT executed here)

Venue: **MIRROR** for every leg (mirror refreshed from the latest
snapshot before the run; the brief names the snapshot used). This
is OUR modification of the pack, so it is tested like our own
content — full self-test with screenshots; the Dec 2, 2026
third-party-content scope exception does not apply. Proof-approach
timebox ~20 min per approach, one switch, then declare
tooling-blocked, per standing rules.

- **Leg 1 — Census gate (scripted).** verify_patch.py against the
  patched staging tree: 53/53 PATCHED; a level-field census over
  all 52 level-bearing files prints current values matching §2a/§2b
  exactly (18 bosses, 34 items); YAML parse of every touched file.
- **Leg 2 — Spawn & inheritance check.** Mirror boot with the
  patched pack set up; enter the sanctum on normal; screenshots of
  the phase-1 dragon's boss bar/name (level 150) and of phase-1
  adds in-fight (inheritance: fighting at 150); force/advance to
  phase 3 and screenshot a ray-tower zapper (file level 170) and
  the phase-3 dragon (170); phase 4 dragon screenshot (180).
- **Leg 3 — TTK / damage measurement (feeds Part B decision B2).**
  Tester staged in Vampire-exit-equivalent gear (~140): time to
  kill per dragon phase; hits-to-kill the tester from dragon
  contact/bombardment; repeat the damage check in Binder
  normal-clear gear (160). Numbers recorded in the build record,
  not impressions.
- **Leg 4 — Full self-test clear + loot verification.** Iris
  plays the fight end-to-end on normal difficulty in an EliteMobs
  world (the sanctum itself), screenshots per phase, through the
  phase-4 kill. Verify from the actual drops / generated items:
  one normal unique shows level 160 with its full stat block
  recorded (§4.4); class loot generated at ~180 (§1c mechanism);
  unbind-scroll behaviour unchanged on mythic spot-check.
- **Leg 5 — Hard/mythic spot checks.** Hard clear (or staged
  phase-4 kill): one hard unique at 170. Mythic: one mythic
  unique at 180; zapper kill timing in the mythic ray-tower phase
  (§4.3, feeds B3 if triggered). levelSync behaviour observed:
  tester gear above/below caps behaves as authored (205/200/195
  unchanged).
- **Leg 6 — Patch-mechanics proof.** On a scratch copy: run
  apply_patch.py against a pristine upstream extraction (applies
  clean, hashes match manifest), run it again (no-op), corrupt
  one file's level line to a third value and run verify_patch.py
  (DIVERGED + flag written), restore. This proves the §5 mechanism
  before it is trusted with the live pack.
- **Post-install leg (after the failsafe installs, separate
  step):** live census re-run (verify_patch.py against the live
  pull) + one live sanctum entry screenshot — exception (1),
  post-install verification of the build that just installed.

---

## 7. Mike-review split

### Part A — straight scaling per the stated rule (NO extra tap)

Mike's Dec 5, 2026 ruling already authorizes all of this; the
build lane proceeds on it once Part B is cleared (the build is
one chain — B is staged first only because B2/B3 may change
numbers inside A's files, not because A needs approval):

- A1. All 18 boss `level:` values → §2a tiers (140/150/160/170/180
  by encounter order).
- A2. All 34 item `level:` values → §2b (normal 160 / hard 170 /
  mythic 180 by the pack's own difficulty axis).
- A3. Descriptor name `[lvl 100]` → `[lvl 140-180]`.
- A4. Class-loot templates untouched (no level field; generation
  follows the boss — §1c).
- A5. `levelSync` 205/200/195 untouched (§2c reasoning).
- A6. Enchantments, potion effects, drop chances, multipliers,
  lockout, and all 12 power files untouched.
- A7. The §5 patch mechanism, §6 proof plan, and §8 surfaces as
  designed.

### Part B — non-obvious balance choices (STAGED FOR MIKE'S REVIEW)

Part B is **not empty**. Three decisions, each with the lane's
recommendation; none is acted on by this design:

- **B1 — Descriptor `contentLevel: 50` → 140?** The Dec 3
  investigation recommended leaving upstream's stale field alone
  (nothing reads it; the Dec 3 upstream draft about it stays
  declined/unsent and this project sends nothing to MagmaGuy).
  But once we maintain a local patch anyway, the marginal cost of
  correcting the field locally is one manifest line, and leaving
  a provably-wrong 50 in a pack we now actively maintain invites
  the next audit to re-litigate it. Options: (a) set `contentLevel:
  140` in the patch (the band floor; the descriptor takes a single
  number and 140 is the entry level); (b) leave it at 50 and note
  it in PATCH-MANIFEST.yml as known-upstream-stale.
  **Recommendation: (a)** — with the patch in place, local
  correctness beats upstream purity, and the divergence is exactly
  what the manifest exists to record.
- **B2 — Dragon multipliers if the mirror numbers say the fight
  is broken.** If leg 3 shows TTK or incoming damage outside a
  sane finale envelope in ~140 entry gear (the lane proposes the
  build lane report raw numbers against: phase TTK, total fight
  time, hits-to-kill at 140 and at 160), do we (a) ship the pure
  re-level with authored multipliers (120 HP / 1.8 DMG) regardless,
  (b) trim healthMultiplier and/or damageMultiplier on the four
  dragon files to land the measured envelope, or (c) hold the
  build for a fuller balance pass? **Recommendation: (b) if the
  numbers demand it, decided by Mike from the leg-3 measurements**
  — which means the practical sequence is: build + mirror proof
  first, B2 decided on the proof numbers, then install. The
  alternative (deciding blind now) is why this is in B and not A.
- **B3 — Zapper health carve-out, only if leg 5 proves it needed.**
  If the ray-tower zappers at 170 with healthMultiplier 120.0 take
  disproportionately long to kill, options: (a) leave as authored;
  (b) reduce zapper healthMultiplier (level stays 170) so the
  mechanic reads as a mechanic, not a sponge. **Recommendation:
  (a) unless leg 5 timing is plainly broken; then (b) with the
  timing numbers in front of Mike.**

No other balance choices were found. In particular: the
difficulty-offset choice for items (−20/−10/0) is presented as
part of the stated scaling rule in §2 (Axis 2), not hidden — if
Mike prefers a different spread (e.g. normal at the 140 floor),
that is a one-line change to §2b before the build, and his review
of this design is the moment to say so.

---

## 8. Surfaces plan (same pass as the build)

Surfaces that state or imply Binder's levels, per the FINAL-BANDS
record's per-surface sweep (~/workspace/board-r1584-wave/
FINAL-BANDS-RECORD.md §4) updated for the re-level. The asserted
band (140–180) does **not** change — what changes is that the
pack content now matches it, plus any text still quoting the old
uniform 100:

1. **In-game pack name** — descriptor `[lvl 140-180]` (A3, part of
   the patch itself).
2. **Guide knowledge (ExcelGuide)** — campaign entry's Binder line
   "a sanctum for level 100 and beyond" → wording stating the real
   progression (levels 140–180, phases climb to the 180 finale).
   Sweep the legacy EliteMobs entry and the adventure-path entry
   for any Binder level claim at build time; text placements are
   live-edits filed as a PENDING (TEXT — LIVE-EDIT EXEMPTION)
   MANIFEST entry in the same pass.
3. **Website** — progression.html Binder card and roadmap.html
   Binder row already state "Levels 140–180" (final-bands pass,
   Dec 5, 2026): verify both still read exactly that and that no
   other Binder text on either page quotes 100 (the old roadmap
   "Band disputed — the pack name says 100, its content says 50"
   line is already replaced; re-verify, don't assume). Any change
   found goes through the website PR route with the G2/G3 checks.
4. **What's New, both surfaces** — website What's New section +
   in-game ExcelWhatsNew changelog: one entry for the re-level
   (Binder's content now actually spans 140–180; drops re-levelled
   by difficulty), placed with the build, verified against the
   live in-game file per the two-surfaces rule.
5. **Menus** — Java ExcelMenu + ExcelBedrockMenu Binder slots:
   the final-bands sweep found capstone prose with no band claim;
   re-sweep both at build time and record hits/none-found; correct
   any level claim found.
6. **ExcelExpansions releases data** — M-29's band stays 140–180;
   its `band_source`/`band_note` text citing the old uniform-100
   discrepancy is updated to cite this design + the patch (the
   discrepancy it described no longer exists once the patch
   lands). Rides the next ExcelEMFixes/Expansions build that
   touches the file; if none is in flight at Binder build time,
   the build lane flags it as a named follow-on rather than
   letting the stale note ride.
7. **Broadcaster tips** — checked at build time; no Binder level
   claim is known today; record the check either way.
8. **Patch records** — the wrv-plugins draft records PR (§5a) is
   itself a surface of record for the divergence: PATCH-MANIFEST
   + scripts + this design, deposited the same pass.

---

## 9. Hard-limit compliance + follow-on

- No pack files, configs, or live/staged game data were changed;
  the only writes by this lane are this design file and the D228
  drop below. The pack zip was extracted read-only under /tmp for
  the census.
- Nothing sent or drafted to MagmaGuy. The Dec 3 contentLevel
  upstream draft (~/workspace/binder-of-worlds-investigation-
  20261203/UPSTREAM-DRAFT.md) stays declined/unsent; B1 is a local
  patch question only.
- **Follow-on filed (D228):** because Part B is non-empty, ONE
  drop for the needs-Mike review of Part B (B1–B3), gated on Mike
  as the named outside decision-maker, with this design as
  evidence. The build lane (implement per §2/§5 + mirror proof
  per §6 + surfaces per §8) is the follow-on *after* that review
  clears — it is named inside the review drop so the chain is not
  lost, and it is not separately dropped now, per the drop
  instructions for a non-empty Part B.
