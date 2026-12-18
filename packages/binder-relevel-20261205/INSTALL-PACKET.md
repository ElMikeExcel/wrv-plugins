## PENDING - Binder of Worlds re-level patch v1 (EliteMobs content, M-29) - Dec 5, 2026

# INSTALL PACKET - Binder of Worlds re-level (M-29, 100 -> 140-180)

- Item: P-BINDER-RELEVEL-20261205
- Filed: Dec 5, 2026 (Board Supervisor run 1586 build lane)
- Design: ~/workspace/board-r1584-wave/BINDER-RELEVEL-DESIGN.md
  (33,318 B / SHA-256 d4dc93044f8e08ad211a7f837f4bed89148f7876
  7810ba239c53b5bae7fc6a - full hash in the build record)
- Lint: final numbers in the build record (BINDER-RELEVEL-
  BUILD-RECORD.md); packet is within the ~12 KB target.
- Version-scheme: PASS (packet_version_check.py: Binder candidate
  version v1 is a plain v-number; EliteMobs content in any case
  exempt from D247)

## Candidate

- **Candidate:** Binder re-level patch v1 at
  ~/workspace/binder-relevel-patch-20261205/
  (maintained local patch; PATCH-MANIFEST.yml + 2 scripts)
- Patch folder: ~/workspace/binder-relevel-patch-20261205/
  - PATCH-MANIFEST.yml - 56 entries (18 bosses + 34 items +
    1 descriptor + ADDENDUM Dec 5, 2026 run 1589: 3 ray-tower
    power files, section addendum-zapper-fix); size + SHA-256
    in the build record + ZAPPER-ADDENDUM-RECORD.md.
  - apply_patch.py - idempotent, hash-keyed; neither-hash = HALT
    + DIVERGENCE.md, no writes.
  - verify_patch.py - read-only drift checker.
- No jar. The install applies the patch to the 53 live EliteMobs
  files under plugins/EliteMobs/ (paths in PATCH-MANIFEST.yml).

## Live-premise receipts (G1)

All receipts: RECEIPTS.md in this packet folder (15,545 B /
SHA-256 9b52e09188f800957e4230d2186990e73a2a05f106b4d4de2d
4b2797e2462ffc - full hash in the build record). Fresh pulls
2026-12-05 ~09:40-09:42 CT via the bridge router (copy/run;
no panel - a failsafe v70 window was live).

- Descriptor live: content_packages/binder_of_worlds_sanctum.yml
  = 1,201 B / 226dc99b... (name [lvl 100], contentLevel 50,
  dungeonLockoutMinutes 120, isEnabled false).
- Bosses live: custombosses/the_binder_of_worlds/ = 18 files,
  positive listing + per-file pulls in RECEIPTS.md; each carries
  exactly one 'level: 100' line.
- Items live: customitems/the_binder_of_worlds/ = 53 files
  (34 fixed drops at level 100 + 19 class-loot templates with
  no level field), positive listing + per-file pulls.
- Gate rule: at install, re-pull the 56 files (53 re-level +
  3 addendum power files under powers/the_binder_of_worlds/);
  every file must hash to its PATCH-MANIFEST upstream_sha256
  (or already to its patched_sha256). Any other hash = STOP
  (divergence). Addendum live originals were pulled Dec 5,
  2026 by the run-1589 gear-staging lane (hashes in
  ZAPPER-ADDENDUM-RECORD.md).

## Scope

- Boss levels by encounter tier: 140 x5, 150 x4, 160 x4,
  170 x4, 180 x1 (design SS2a).
- Item levels by difficulty: normal 160 x11, hard 170 x11,
  mythic 180 x12 (design SS2b).
- Descriptor: name [lvl 100] -> [lvl 140-180];
  contentLevel 50 -> 140 (Mike B1, Dec 5, 2026 03:38 CT).
- NOT changed: 19 class-loot templates (no level field; they
  inherit the phase-4 boss level 180), levelSync 205/200/195,
  multipliers (dragon 120 HP / 1.8 DMG unchanged - B2 is decided
  by the Supervisor from mirror leg-3 numbers AFTER proof),
  zappers as authored beyond their level (B3), enchantments,
  drop chances, lockout 120, isEnabled state. Powers are
  unchanged EXCEPT the run-1589 addendum: exactly the 4 broken
  SUMMON_REINFORCEMENT sValue lines in each of the 3 ray-tower
  power files (em_id_ prefix restored; nothing else in those
  files changes).

## Gates (failsafe window)

- Marker discipline + re-checks before Shut Down / Start.
- BACKUP FIRST + cap-at-6 (name prunees; never the Daily newest
  or the two newest manuals). Emptiness list = 0/10 twice.
- Apply: run apply_patch.py against a staging copy of the live
  EliteMobs folders first; verify_patch.py must print
  SUMMARY patched=56 ... total=56, exit 0, before live files
  are touched. Then apply to live, re-verify live tree.

## Boot verify

- Server boots; EliteMobs loads with SEVERE 0 attributable.
- verify_patch.py --expect-patched against a fresh post-install
  live pull: 56/56 PATCHED, exit 0.
- Descriptor reads: name [lvl 140-180], contentLevel 140,
  dungeonLockoutMinutes 120, isEnabled unchanged.

## Proof owed after install

- Mirror proof legs 1-6 per design SS6 run BEFORE install
  (separate lane; leg 3 TTK/damage numbers go to the Supervisor
  for the B2 multiplier call; leg 5 zapper timing flags B3 only
  if plainly broken). UPDATED Dec 5, 2026 (run 1589 addendum):
  the legs 3-5 session re-run now ALSO proves the zapper spawns
  - with the addendum applied on the mirror, the phase-3 fight
  must show the zapper reinforcements actually spawning (no
  "not a valid reinforcement" WARN) and leg 5 measures zapper
  kill timing against them; the pre-addendum session could not
  measure this because the zapper never spawned.
- Post-install leg (exception 1): live census re-run + one live
  sanctum entry screenshot.

## Same-pass surfaces (owed with the install pass, design SS8)

- Guide knowledge Binder lines, What's New BOTH surfaces,
  website verify (progression + roadmap already read 140-180),
  menus re-sweep (Java + Bedrock), broadcaster tips check,
  ExcelExpansions M-29 band_note update, wrv-plugins records
  draft PR for the patch folder. Checklist in the build record.

## Marker on install

- ~/workspace/binder-relevel-patch-20261205/INSTALLED.txt
