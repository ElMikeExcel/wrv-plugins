# ExcelTestGear — CHANGELOG

## v2 — Dec 22, 2026

Build 2 of ExcelTestGear. Built for review; not installed (no install
packet in this package). Brief: source/BRIEF.md (BRIEF-TESTBOW-001).

### Added
- New tagged item `[TEST] Test Bow` (`Material.BOW`, PDC kind `bow`,
  through the same `baseMeta` as every other piece, so the tag, the
  guard, `/testgear clear` and the tester lock all cover it). Power
  255, Flame 10, Infinity 1. Unbreakable, red non-italic name, two
  lore lines in the kit's voice. No attribute modifiers.
- `fullSet()` now includes the bow (sword, bow, 4 armor pieces = 6
  tagged items).
- `/testgear give` also gives one stack of 64 plain `minecraft:arrow`.
  The arrows are untagged on purpose: they are ordinary ammo, and the
  lock protects the bow, not the arrows. The give message now names
  the full set: sword + bow + 4 armor pieces + 64 arrows.
- Guard: new `onShoot` (EntityShootBowEvent) handler. If a non-tester
  fires a tagged bow, the shot is cancelled and the bow is swept. It
  is the bow's twin of the existing sword branch in `onAttack`: an
  arrow hit reaches `onAttack` with the arrow as damager, so that
  branch alone never sees a bow shot.

### Why
The Binder of Worlds class-loot test (EliteMobs issue #257 lane) needs
a ranged test weapon. In run 9 the phase-1 dragon removed itself at
its first perch before a melee-only test body could land a hit. Run 10
tags the dragon with the bow on its opening circuit, then melees.
Mike's pick, Dec 22, 2026: "Just run it with a bow."

### Version conversion
Plain sequential build numbers, no semver (fleet rule, Dec 16, 2026).
0.1.0 was build 1; this is build 2, so it ships as v2.
- plugin.yml `version: v2` (same unquoted form as ExcelEMFixes v90).
- Jar `ExcelTestGear-v2.jar`.
- `GearFactory.gearRevision()` returns `v2/dcf4cc6b`
  (nameUUIDFromBytes of "ExcelTestGear-v2", first 8 hex chars).
- README Q&A rewritten for v2, with the same shape as before.

### Unchanged
config.yml (byte-identical to 0.1.0), the lock list, the sword, the
armor, the damage cut, the sweep, `/testgear status` and `/testgear
clear` (which still removes tagged items only; the plain arrows stay).

## History
- 0.1.0 (Dec 7, 2026, build 1): first build. Tester-locked test sword
  plus 4 near-immunity armor pieces; `/testgear give|clear|status`.
