# ExcelTestGear — CHANGELOG

## v3 — Dec 22, 2026

Build 3 of ExcelTestGear. Built for review; not installed (no install
packet in this package). Brief: source/BRIEF.md
(BRIEF-TESTGEAR-THORNSFREE-001).

### Changed
- Test armor ships thorns-free. `GearFactory.armorPiece` no longer
  applies Thorns 10, so the helm, chestplate, leggings and boots
  carry no thorns. Nothing else about the armor changed: Protection
  255, +100 armor, +100 toughness and +1.0 knockback resistance per
  piece, unbreakable, same PDC tags, same lore (the lore never named
  thorns, so no wording changed).
- Nothing else functional changed. `GearGuard.class` and
  `ExcelTestGear.class` compile byte-identical to v2, and the bundled
  config.yml is byte-identical to v2.

### Why
Thorns hit back at anything that hits the wearer. Against a scaled
boss, the thorns hit can be bigger than the boss's whole health, so the
boss dies without taking any real damage from the test weapon. That
breaks any test that checks who dealt the damage. In Binder of Worlds
test runs 12 and 13 (Dec 22, 2026), the phase dragon hit the armored
test body at its perch, thorns ended it, and the dungeon completed and
locked out with zero weapon damage credited. Run 14, with thorns
stripped by hand, landed an honest kill. From v3 on, the kit itself
has no thorns, so no staging step has to remember to strip them.

### Version conversion
Plain sequential build numbers, no semver (fleet rule, Dec 16, 2026).
v2 was build 2; this is build 3, so it ships as v3.
- plugin.yml `version: v3` (same unquoted form as v2), both copies.
- Jar `ExcelTestGear-v3.jar`.
- `GearFactory.gearRevision()` returns `v3/fdd24ee4`
  (nameUUIDFromBytes of "ExcelTestGear-v3", first 8 hex chars).
- build.sh names the v3 jar.
- README Q&A updated for v3: a "What's new in v3?" entry, the v3 jar
  name, and an upgrade note on re-issuing the armor.

### Upgrade note
Armor handed out by v2 keeps its thorns, because enchantments live on
the item. After installing v3, run `/testgear clear` then `/testgear
give` on each tester account.

### Unchanged
config.yml (byte-identical to v2; it carries no version stamp), the
lock list, the sword, the bow and the 64 plain arrows on give, the
`EntityShootBowEvent` bow lock, the armor damage cut, the sweep,
`/testgear give|status|clear`, and the plugin.yml description (it says
"near-immunity test armor" and never implied thorns).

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
- v2 (Dec 22, 2026, build 2): added the Test Bow, 64 plain arrows on
  give, and the bow shot lock.
- 0.1.0 (Dec 7, 2026, build 1): first build. Tester-locked test sword
  plus 4 near-immunity armor pieces; `/testgear give|clear|status`.
