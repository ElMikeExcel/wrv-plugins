# exceltestgear-v3-20261222 — BUILD RECORD

Build 3 of ExcelTestGear (v2 -> v3, plain sequential). The baseline is
the v2 package source (packages/exceltestgear-v2-20261222/source/).
Brief: source/BRIEF.md (BRIEF-TESTGEAR-THORNSFREE-001).

Drift check before building: the v2 package source, rebuilt through
the same route, gives a jar byte-identical to the shipped
ExcelTestGear-v2.jar (bfe244a38991fbed1bfa723758a0fbdb2b9cee01e10825b92f29c38231fcd7e8,
12,217 B). No drift.

Files changed vs v2:
- GearFactory.java: `armorPiece` no longer applies Thorns 10 (the two
  thorns lines are removed); `gearRevision()` stamp v3.
- plugin.yml + src/plugin.yml: `version: v3`. The description is
  unchanged (it never implied thorns).
- build.sh: jar name ExcelTestGear-v3.jar (header comment and OUT).
- README.md: Q&A updated for v3.
- BRIEF.md: this build's brief.
- Unchanged, byte-identical to v2: ExcelTestGear.java, GearGuard.java,
  src/config.yml (config.yml carries no version stamp).

Build: local Windows box, Temurin 25.0.5 (javac --release 21), the
tree's own build.sh with only machine paths swapped (same
substitutions as the house localize.sh runner). Two consecutive builds
byte-identical:
- ExcelTestGear-v3.jar 12,175 B /
  8f6e16f772d36b120df820eb5742243977e4ea0b1818ff0fbef57a8b70953094

Compiled classes vs v2: GearGuard.class and ExcelTestGear.class are
byte-identical to v2. GearFactory.class differs only by the removed
thorns block in armorPiece, the "ExcelTestGear-v3" seed, and the
shifted constant-pool indexes that follow from those (javap diff).

Tests: this plugin has no test harness. Verification was a headless
check of the built jar: YAML parse of plugin.yml + config.yml,
javap bytecode read (no thorns string anywhere in the classes), and a
reflective call of gearRevision() (v3/fdd24ee4). See CHANGELOG.md and
the BRIEF-TESTGEAR-THORNSFREE-001 report.
