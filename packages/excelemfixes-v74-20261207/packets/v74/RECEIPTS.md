# RECEIPTS - ExcelEMFixes v74 (P-JESTER-MAGE-QUEST-LOOT-INSTALL-20261206)

## G1 fresh-pull receipts (Dec 6, 2026, ~11:54 PM CT, bridge router copy)
- Live plugins/ExcelEMFixes-v71.jar pulled to
  ~/workspace/jester-mage-install-20261206/pull/ExcelEMFixes-v71-live.jar
  = 1,369,989 B / SHA-256
  586941d3342e2ba39707ed1eb6741b0c3a41569e2c3fd0ec6bab94a011c424a8
  - EXACT match to the installed v71 candidate record
  (MANIFEST-ARCHIVE, Dec 6, 2026, failsafe run 20261206-1341).
- Live plugins/ExcelEMFixes/config.yml pulled to pull/config-live.yml
  = 163,921 B / 354cc02c4b2f77f3ed25d8e1edc43075631ce78041a4999ebce8a1116230406c;
  contains NO quest-class-rewards section (grep count 0).
  The module defaults ON when the section is absent
  (ExcelEMFixes.syncModules: getBoolean("modules."+id+".enabled", true)),
  so the jar swap alone enables it; NO config change in scope.
- Live plugins/ExcelWhatsNew/changelog.yml = 182,132 B /
  afe0b25f7254da191fa900ea5ce1d48c8e1582fa7180dcaa00d10e03ca0fe238
  (270 entries, newest 2026-12-06-excelvaults-ominous-vaults;
  v74 id absent, grep count 0).
- Live plugins/ExcelGuide/knowledge.yml = 855,477 B /
  f6199c3492d50c24c498eb0601fdb3954505931377fd45445008f295ab801bf9
  (298 chunks; v74 / quest-class-rewards text absent, grep count 0).

## Candidate stamps
- ExcelEMFixes-v74.jar = 1,385,296 B / SHA-256
  5e423cba4fdb876468369bad5b395b778f07aa3d7e0ae8dd9343bad4a9507abb
  (packet copy byte-identical to the build lane's jar in
  ~/workspace/jester-mage-build-20261206/build/).
- plugin.yml in candidate: version v74 (verified by extraction).
- Jar diff vs live v71: ONLY additions are the 7
  questclassrewards class entries; bundled config.yml grows
  175,939 -> 177,254 B (adds the quest-class-rewards section);
  no v71 entry is removed.
- Tests (build lane, P-JESTER-MAGE-QUEST-LOOT-BUILD-20261206):
  full pack suite 2935 passed, 0 failed on v74; mirror proof
  bot-qcr13: swap + exactly-once both proven (evidence:
  ~/workspace/jester-mage-build-20261206/evidence/P-JESTER-MAGE-QUEST-LOOT-BUILD-20261206-evidence.md).

## Menus / tips check (Dec 6, 2026, live sweep via bridge)
- ExcelMenu: 136 files swept; hits for wand/staff are generic
  menu text only; NO quest-reward or class-reward text - no change.
- ExcelBedrockMenu: 1 file, 0 hits - no change.
- AutoBroadcaster config.yml pulled (13,910 B /
  2d8622e00a15169728a952ff60a77bd19a9106d0071992d3f6979efe08db3d8d):
  tips are Mike-approved fixed text; the swap is automatic and
  needs no player action - NO tip added.

## Retro-grant computation (Jester_Turtle, Spellcaster)
- Live EliteMobs player_data.db pulled Dec 6, 2026 ~11:57 PM CT
  (163,840 B, pull/player_data-live.db): Jester_Turtle
  uuid e739fb4d-7cec-48f4-8a2b-7c25e27d8b9e, class profile
  SelectedFormId=spellcaster, QuestsCompleted=126.
- Completed custom quests reconstructed from live
  plugins/ExcelEMFixes/quest-xp/grants.log (pulled same pass,
  pull/questxp-grants.log): 107 unique quest files for Jester.
- Crossed with the Nov 30, 2026 quest/item audit pull: 18
  guaranteed non-caster weapon rewards; minus the 7
  Adventurer's Guild starter-bundle weapons (that quest pays
  one of EVERY type, wand and staff included - not a skew
  case) and minus Magmaguy's Toothpick (no item level,
  unclassifiable - the module itself does not swap it):
  RETRO LIST = 10 entries in retro-candidates.json flagged
  below (the JSON holds all 18; grant only the 10 in the
  packet's retro table).
