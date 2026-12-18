# INSTALL PACKET — ExcelBossTrial v13 (grantclaim emlootlevel form)

## PENDING — ExcelBossTrial v13 (Dec 7, 2026)

- **Candidate:** ExcelBossTrial v13 — ExcelBossTrial-v13.jar in this folder, 518,824 B / sha256 a37a2f2627a210a766f0fba815913de2bc0af7ca8e73db34af06b8fe0fb18fc9; build EXC-BOSSTRIAL-v13-WRV-20261207-01-rg13; tests 108/108; rig proof in RECEIPTS.md.
- **Lint:** 5,546 B / max line 248 / non-ASCII 13 (measured pre-header-fill; final file within a few bytes).
- **Version-scheme:** PASS (packet_version_check.py, Dec 7, 2026).
- **Item:** Level-aware retro grant route for Jester_Turtle v74
  back-pay (fleet task FO-DROP-1796657887440; route defect proven in
  ~/workspace/jester-retro-grant-20261207/EVIDENCE-FO-DROP-1796623180880.md:
  the live v12 `emloot` form's trailing argument is a COUNT, and its
  build path has no level parameter, so the 10 owed GK staves at
  levels 2,2,3,4,8,8,8,11,14,14 cannot be granted at level today).
- **Build folder:** ~/workspace/retro-grant-route-20261207/
  (src-v13, patch.py/patch2.py/patch3.py, rig/ mirror proof).
- **Candidate jar (in this folder):** ExcelBossTrial-v13.jar —
  518,824 bytes — sha256
  a37a2f2627a210a766f0fba815913de2bc0af7ca8e73db34af06b8fe0fb18fc9
  (deterministic: pkg1 and pkg2 builds byte-identical).
- **Build stamp:** EXC-BOSSTRIAL-v13-WRV-20261207-01-rg13 (in
  BuildInfo.java, excel-build.txt, plugin.yml).
- **Tests:** house suite 108 harnesses passed, 0 failed
  (run-tests.sh over src-v13, Dec 7, 2026), including the new
  GrantClaimEmLootLevelPlanTest.
- **Live-premise receipts:** RECEIPTS.md beside this file (same-day
  bridge pull, Dec 7, 2026): live ExcelBossTrial-v12.jar,
  513,124 B, sha256
  5fce11b99ed5e0712fc2768ea19ad30cfe727b6eaca323023ab9bad031caebc0.
- **Live-jar gate (STOP on mismatch):** live file
  plugins/ExcelBossTrial-v12.jar = 513,124 B /
  5fce11b99ed5e0712fc2768ea19ad30cfe727b6eaca323023ab9bad031caebc0.

## What v13 does

One change: grantclaim learns a fifth form —
`bosstrial grantclaim <player> emlootlevel <loot-file> <level> <key>`
— which builds ONE EliteMobs class-loot item at the named level via
EliteMobs' own ClassLootItemConstructor (NORMAL difficulty, BOSS
rank — the same construction the ExcelEMFixes quest-class-rewards
module uses in-bag) and stores it through TeamClaims under a
retro-grant plan, exactly once per (player, key) under the claims
ledger's once-scope for that pair. A repeat invocation stores
nothing new and logs ALREADY RECORDED. Validation refuses with
nothing stored: level out of range (LEVEL), key containing '/' or
malformed (KEY), unknown loot file (UNKNOWN_LOOT), non-class-loot
template (per gateway status). Source diff vs v12 is exactly 5
files: ExcelBossTrial.java, TeamClaims.java, core/BuildInfo.java,
core/GrantClaimPlan.java, emloot/EmLootGateway.java, plus
plugin.yml version/description. Every other behaviour is exactly
as v12 shipped it. No config or data change; the candidate reads
the live config as-is.

## Mirror proof (rig, Dec 7, 2026 — receipts in RECEIPTS.md)

Paper 26.1.2 rig with EliteMobs 10.9.14 + the live GK staves
template: v13 booted clean (build line rg13, SEVERE 0
attributable); two emlootlevel grants to a test player landed at
elitelevel 3 and elitelevel 14 in the claims ledger payloads
(verify_ledger.py read-back: custom_item_id GK_loot_BO_staves.yml,
state OWED, one unit each); a repeat of the level-3 grant logged
ALREADY RECORDED and stored nothing new (claims stayed 2);
refusals proven for level 0, a '/'-carrying key, and an unknown
loot file; the legacy emloot form still granted normally on v13.

## Install steps (failsafe lane)

1. Standard window backup first (BACKUP FIRST + cap-at-6).
2. Marker re-checks before Shut Down and before Start; emptiness
   `list` = 0/10 twice.
3. Remove or rename the live jar plugins/ExcelBossTrial-v12.jar
   (keep it as the rollback backup, e.g.
   ExcelBossTrial-v12.jar.bak-20261207-prev13). REQUIRED: leaving
   both jars logs an ambiguous-plugin ERROR.
4. Place the candidate ExcelBossTrial-v13.jar into plugins/.
5. No config placement.
6. Boot and verify from the log: "Loading server plugin
   ExcelBossTrial vv13", "Enabling ExcelBossTrial vv13",
   "Build: EXC-BOSSTRIAL-v13-WRV-20261207-01-rg13",
   "ExcelBossTrial v13 awake: ENABLED", no ambiguous-plugin ERROR,
   SEVERE 0 attributable, guild OPEN 5 of 5.
7. Beacon-sync section: NOT APPLICABLE — no pack state or beacon
   data involved.

## Rollback

Remove ExcelBossTrial-v13.jar, restore the backed-up v12 jar,
restart. Claims stored by v13 stay in team-rewards.dat and remain
claimable under v12 (the storage format is unchanged).

## Same-pass surfaces (owed by the install/surfaces lane)

No player-facing behaviour changes; the new form is operator-only.
Owed at install: What's New BOTH surfaces (website + in-game
ExcelWhatsNew changelog) and an ExcelGuide knowledge note for the
emlootlevel form, plus the wrv-plugins records deposit — each
named here as owed, per the same-pass rule. README.md (player/
operator Q&A) ships in this packet folder.

## Proof owed after install

The Jester retro grants themselves (fleet rows
FO-DROP-1796623180880 and FO-DROP-1796658407544, blocked on this
route): after install, verify v13 live (INSTALLED marker + awake
line), then issue the 10 grants — GK_loot_BO_staves.yml at levels
2,2,3,4,8,8,8,11,14,14 to Jester_Turtle, one key per owed quest —
with per-grant log read-back, then the confirmation message to
Jester. Do NOT run any grant before the install is verified live.

Marker on install: ~/workspace/wrv-install-queue/packets/2026-12-07-bosstrial-v13-emlootlevel/INSTALLED.txt
