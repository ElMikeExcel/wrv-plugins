# GEAR SETS — STATE CHECK (desk, read-only)

Date: Dec 1, 2026, ~5:29 PM CT (23:29 UTC)
Lane: WRV desk worker for Board Supervisor — Overall Manager run 447 assignment (b):
"give the gear-set auto-register build a state check"
Scope: read-only. Nothing built, nothing installed, nothing sent, no GitHub push.
Design authority: ~/workspace/gear-sets-research-20261130/BRIEF.md §9 (Mike, Nov 30, 2026).

## Verdict in one line

v42 gear-sets module and v45 milestone-grant rework are DONE — installed and
live-proven, surfaces and records published. The NEXT build, v46 auto-register
(+ folded sweep-reply fix), is PARTIAL / UNFILED / NOT INSTALLED: pure pack-state
types exist, but no runtime code uses them, its named unit test does not exist,
its suite is red on its own changed behaviour, and there is no version bump,
packet, or MANIFEST entry. That carrier completion is the only gear-set build
work still owed.

## 1. Inventory — versions and artifacts (structured evidence)

### Installed line (live, per install records in this folder)

| Version | What | Jar (candidate, in build tree) | Install record |
|---|---|---|---|
| v42 | Gear-sets module (bonus engine + grant service, completion lump grant) on live v41 | `emfixes-v42-gearsets/ExcelEMFixes-v42.jar` — 877,421 B / SHA-256 `fa3503b3172b92b31781cbbb18dda6d79788503e8a568ec5dba3045dce4d13b2` | `INSTALLED-V42.txt` — failsafe run 20261201-0334, boot 03:43:30 CT Dec 1, "Gear Sets ready - 8 quest-line sets active", SEVERE 0 |
| v45 | Milestone-grant rework on live v44 | `emfixes-v45-gearsets-milestone/ExcelEMFixes-v45.jar` — 898,461 B / SHA-256 `77c5b8b402a25e9e70d2bcbe44bab1324de42810a47bd5d9e172e841b28369aa` (re-hashed by this lane, matches) | `INSTALLED-V45.txt` — failsafe run wrv-install-failsafe-20261201-1255, installed 13:02 CT Dec 1; placed jar hash matches candidate; config UNCHANGED 130,487 B / `64a969c4…83dd`; boot "Gear Sets ready - 8 quest-line sets active", SEVERE 0 |

Note: MANIFEST tombstones also show v43 (arena-checkpoints) and v44
(arena seam-leak fix) installed between v42 and v45 — gear-sets rode those
trees unchanged; v45 is the latest gear-sets-bearing install. No ExcelEMFixes
install newer than v45 appears in the MANIFEST.

### Current (uninstalled) build — v46 auto-register carrier

- Tree: `~/workspace/gear-sets-build-20261201/emfixes-v46-gearsets-autoregister/`
- Jar present but MISNAMED / UNBUMPED: `ExcelEMFixes-v45.jar` — 905,733 B /
  SHA-256 `aa37385bf7f3070e208fef2035383d9678d12f01b11e4556a58c10a53466c2fc`
  (re-hashed by this lane; matches V46-FOLDIN-RECORD-20261201.md).
  `src/plugin.yml` still reads `version: v45`; build.sh OUT still v45.
- This jar contains the folded sweep-reply fix (SweepOutcome.class) — it is
  NOT the installed v45 jar (different size/hash from 898,461 B / 77c5b8b4…).

### How sets register — config/data vs code

- Set definitions are CODE-side defaults, not live config data:
  `gearsets/GearSetDefaults.java` builds `GearSetDef` records (id, display
  name, enabled flag, 4 piece item names matched HEAD/CHEST/LEGS/FEET,
  bonus/proc parameters) for 9 designed sets (8 active in v42/v45 boots;
  Trickster's shipped disabled in v45, enabled in the v46 tree).
  The live config.yml gear-sets section carries module/grant toggles only
  (v45 install: config unchanged, hash above) — set content itself is not
  config-registered.
- Grant definitions are likewise code: `gearsets/grant/GearSetGrantDefaults.java`
  (ordered quest-file lists per line; Primis = 31 quests, Kingdom = 12).
- v46 "auto-register" design (Mike, Dec 1, 2026, 1:07 PM CT, per
  GearSetDefaults javadoc): every set ships ENABLED; whether a set is ACTIVE
  is decided at RUNTIME from pack live state — ExcelExpansions released state
  OR the pack's EliteMobs descriptor `isEnabled: true` — and milestone spacing
  is computed from the pack's LOADED quest-line quest count.

## 2. Milestone-grant rework — IN the current installed build (v45), NOT owed

Mike's correction (Dec 1, 2026, 12:23 PM CT): progressive milestone grants,
spacing = line quest count ÷ pieces, one piece per milestone via /bossrewards;
v1/v42 completion lump grant was the wrong shape; completion grant retained
only as end-state catch-up inside the backfill sweep.

Evidence (not backlog prose alone):
- `V45-MILESTONE-VERIFY-20261201.md` — read-only source verification:
  `grant/MilestonePolicy.java` thresholds = ceil((i+1)·total/pieces)
  (Primis 31/4 = 8/16/24/31; 100/4 = 25/50/75/100); `GearSetQuestListener`
  forwards every quest completion; `GearSetGrantService` routes via
  `bosstrial grantclaim {player} emloot {file} 1` into /bossrewards;
  exactly-once `GrantLedger` in gear-set-grants.yml. Tests: 3,156 checks,
  0 failures (`run-tests-v45.log`), incl. named milestone/backfill checks.
- `V45-BUILD-RECORD-20261201.md` + `packet-v45/INSTALL-PACKET.md` +
  `packet-v45/RECEIPTS.md` — filed as PENDING pointer, G1 receipts present.
- `INSTALLED-V45.txt` — installed (above).
- `SELFTEST-V45-20261201.md` — post-install self-test PASS, EM world
  (em_primis), test mode ON, staged state restored byte-identical:
  - Leg 1: count 7→8 (Q11 genuinely completed) granted exactly ONE piece —
    Pontis Mille helmet (`primis_pontis_mille_reward_helmet.yml`) via
    /bossrewards, ledger entry `pontis-mille '0'`, source
    `quest:primis_main_quest_11.yml`, 13:50:45 CT.
  - Leg 2: backfill sweep granted chestplate + leggings
    (`manual-sweep`, 13:53:53 CT), NO duplicate of the helmet; boots
    correctly skipped (already owned). Ledger 3 entries.
  - Known cosmetic defect found by the self-test: the /gearsets sweep RCON
    reply under-reports deferred-verified routes ("0 piece(s) routed") —
    this is the defect the v46-folded sweep-reply fix addresses (§3).

### Backlog claim reconciliation — P-GEAR-SETS-MILESTONE-GRANTS-REWORK-20261201

Backlog entry at parent-backlog.md line 1585 claims: "v45 milestone grants
installed and LIVE-PROVEN (mid-line milestone granted Pontis Mille helmet at
quest 8 of 31 via /bossrewards; backfill sweep granted chest+leggings, no
duplicates)".
**VERDICT: CONFIRMED in full** by INSTALLED-V45.txt + SELFTEST-V45-20261201.md
above. No contradiction.
One framing note: the backlog heading at line 1585 is titled "Marvin gear-sets
closure DM, dispatched but blocked on Discord login" — the milestone-rework
item id was reused for its closure-DM follow-on. The DM itself is a separate
gated item (WAITING ON MIKE — fleet Discord tab login, D210) and was NOT
touched by this lane, per brief.

## 3. Auto-register (v46) — what exists, what does not

Exists (verified by this lane, grep + read):
- `gearsets/PackBinding.java`, `gearsets/PackBindings.java` — bindings for
  all 9 designed sets (setId → pack slug → ExcelExpansions row M-02/M-06/
  M-08 ×5/M-11/M-12).
- `gearsets/PackState.java` — pure logic: release-state.txt overlay parse,
  descriptor isEnabled parse, live verdict (released OR descriptor enabled),
  `loadedLine(...)` for loaded-quest-count spacing. Header names a unit test
  `GearSetAutoRegisterTest`.
- `gearsets/GearSetDefaults.java` — Trickster's flipped false→true, with the
  AUTO-REGISTER javadoc.
- Folded sweep-reply fix (V46-FOLDIN-RECORD-20261201.md): NEW
  `grant/SweepOutcome.java`; GearSetGrantService/GearSetsModule return and
  render it; deferred landings now notify "You earned". GearSetGrantTest
  79 passed / 0 failed.

Does NOT exist / not done (verified by this lane):
- NO runtime wiring: grep of the v46 tree shows PackState/PackBindings
  referenced ONLY by their own files and the GearSetDefaults javadoc.
  GearSetsModule.java and the grant package never call them. Auto-register
  therefore does nothing at runtime in the current jar.
- NO `GearSetAutoRegisterTest` — test folder carries only GearSetsTest.java
  and GearSetGrantTest.java for gear sets.
- Suite RED on the carrier's own change (`run-tests-v46-foldin.log`):
  TestMain TOTAL 2,846 passed / 1 failed (one known-flaky check, passed 5/6
  repeats); GearSetsTest 17 passed / 2 failed — "Trickster's ships disabled"
  and "disabled set never activates", both pinning the OLD disabled behaviour
  the auto-register change deliberately replaced (test debt, not a code bug
  on present evidence).
- No version bump (plugin.yml v45, jar named v45), no carrier build record
  for the auto-register change itself (V46-FOLDIN-RECORD covers only the
  folded fix), no packet, no MANIFEST entry, no G1 receipts, no surfaces,
  no records staging for v46.

## 4. MANIFEST state (grep, Dec 1, 2026, this lane)

`~/workspace/wrv-install-queue/MANIFEST.md` — gear-set entries are ALL
INSTALLED tombstones, full records in MANIFEST-ARCHIVE.md:
- L57: INSTALLED (TEXT) — ExcelGuide knowledge+intents: v45 milestones
- L58: INSTALLED — ExcelEMFixes v45 (gear-sets milestone grants on live v44)
- L60: INSTALLED (TEXT) — ExcelWhatsNew changelog: v45 milestones entry
- L71: INSTALLED (TEXT) — ExcelWhatsNew changelog: gear sets module entry
- L86: INSTALLED — ExcelEMFixes v42 (gear-sets module on live v41)
NO PENDING and NO HELD gear-set entry. NO v46 / auto-register entry anywhere
in the MANIFEST — consistent with §3: the carrier was never filed.

## 5. Surfaces + records state

DONE:
- v42: website pair + What's New (PR winkreyesvalley #366 merged), Guide
  knowledge/intents placed live, rotation tip placed, README-gear-sets.md
  final — SURFACES-PUBLISH-RESULT.md. Records: wrv-plugins PR #339 OPEN
  DRAFT (v40→v42 final tree, head through 22b5d92 README push).
- v45: What's New website PR winkreyesvalley #368 MERGED; in-game changelog
  entry verified placed; Guide v45 knowledge/intents FILED as TEXT entry and
  converted INSTALLED (MANIFEST L57, archive record fs1421); README v45
  milestone addendum (4,596 B / bec28131…) — V45-SURFACES-PUBLISH-20261201.md.
  Records: wrv-plugins PR #341 OPEN DRAFT, packages/excelemfixes-v45-20261201/
  (353 files, v45 jar hash matches candidate) — same record.
OWED: all v46 surfaces (What's New both surfaces, Guide, website, README
update incl. the fold-in's drafted What's New line in
V46-FOLDIN-RECORD-20261201.md) and the v46 records package — both downstream
of the carrier build completing and installing; neither exists yet.

## 6. Contradictions flagged

1. NONE against the backlog's v45 milestone claim — it is confirmed (§2).
2. APPARENT (resolved): the v46 tree's jar is named ExcelEMFixes-v45.jar
   with plugin.yml v45, but it is NOT the installed v45 (905,733 B /
   aa37385b… vs installed 898,461 B / 77c5b8b4…). Anyone reading the folder
   name/hash alone could mistake the uninstalled carrier for live v45.
   The fold-in record states this plainly; the state check repeats it.
3. PackState.java's header claims it is "Unit-tested by
   GearSetAutoRegisterTest" — that test does not exist in the tree.
4. Backlog item-id reuse (§2 note): P-GEAR-SETS-MILESTONE-GRANTS-REWORK-
   20261201's heading now tracks the Marvin closure DM, not the rework;
   the rework's own completion evidence lives in the build folder, not
   under a DONE backlog heading of its own.

## 7. Still owed vs DONE — plain list

DONE:
- Gear-sets module v1 (bonus engine + grant service) — built, installed (v42), proven.
- Milestone-grant rework — built, installed (v45), live-proven (self-test PASS).
- v42 + v45 surfaces (both What's New surfaces, Guide, website, README) and
  records PRs (#339 v42 draft, #341 v45 draft, #366/#368 website merged).

STILL OWED:
1. BUILD: complete the v46 auto-register carrier — wire PackState/PackBindings
   into GearSetsModule/grant runtime, write GearSetAutoRegisterTest, update
   GearSetsTest's 2 stale Trickster's pins, bump plugin.yml + build.sh to v46,
   write the carrier build record, full suite green. (Includes Trickster's
   enable, which only goes live with this build — backlog
   P-GEAR-SETS-20261130.)
2. FILE: one packet + MANIFEST PENDING pointer for v46 covering BOTH
   auto-register and the folded sweep-reply fix (per V46-FOLDIN-RECORD:
   no separate version/packet/window for the fix), with same-day G1
   live-premise receipts.
3. INSTALL + PROOF (failsafe-owned, downstream of 1–2): install window,
   post-install self-test in an EM world.
4. SURFACES + RECORDS for v46 (downstream of 3): What's New both surfaces,
   Guide, website, README, wrv-plugins records draft PR.

NOT this item (separate, gated, untouched): Marvin gear-sets closure DM —
WAITING ON MIKE, fleet Discord tab login (backlog line 1585).

## Record files relied on

- ~/workspace/gear-sets-build-20261201/INSTALLED-V42.txt, INSTALLED-V45.txt
- ~/workspace/gear-sets-build-20261201/V45-BUILD-RECORD-20261201.md
- ~/workspace/gear-sets-build-20261201/V45-MILESTONE-VERIFY-20261201.md
- ~/workspace/gear-sets-build-20261201/SELFTEST-V45-20261201.md
- ~/workspace/gear-sets-build-20261201/V46-FOLDIN-RECORD-20261201.md
- ~/workspace/gear-sets-build-20261201/SWEEP-REPLY-FIX-SPEC-20261201.md
- ~/workspace/gear-sets-build-20261201/V45-SURFACES-PUBLISH-20261201.md
- ~/workspace/gear-sets-build-20261201/SURFACES-PUBLISH-RESULT.md (v42)
- ~/workspace/gear-sets-build-20261201/run-tests-v45.log, run-tests-v46-foldin.log
- ~/workspace/gear-sets-build-20261130/BUILD-RECORD.md (v42 origin)
- ~/workspace/wrv-install-queue/MANIFEST.md (grep, lines cited in §4)
- ~/workspace/goals/family-minecraft-server-build/hidden_files/parent-backlog.md (line 1585)
- Source trees: emfixes-v45-gearsets-milestone/, emfixes-v46-gearsets-autoregister/src/
