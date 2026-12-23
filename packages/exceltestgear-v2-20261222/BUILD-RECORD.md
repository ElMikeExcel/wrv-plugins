# exceltestgear-v2-20261222 — BUILD RECORD

Build 2 of ExcelTestGear (0.1.0 -> v2, plain sequential). No earlier
ExcelTestGear package exists in this repo. The baseline is the 0.1.0
source of record (Dec 7, 2026 build) handed over with the brief as
refs: GearFactory.java, GearGuard.java, ExcelTestGear.java,
plugin.yml, config.yml, README.md. Brief: source/BRIEF.md
(BRIEF-TESTBOW-001).

Files changed vs the 0.1.0 refs:
- GearFactory.java: new `bow()`, `fullSet()` includes it,
  `gearRevision()` stamp v2.
- ExcelTestGear.java: `/testgear give` adds 64 plain arrows; give
  message names the full set; `import org.bukkit.Material`.
- GearGuard.java: new `onShoot` (EntityShootBowEvent) handler for the
  bow, mirroring the sword branch in `onAttack`.
- plugin.yml + src/plugin.yml: `version: v2`; the description now
  mentions the bow.
- README.md: Q&A rewritten for v2.
- NEW build.sh: there was no 0.1.0 build script among the refs, so
  this one uses the house manual-javac route of the other Excel
  plugins (same classpath block as ExcelEMFixes v90's build.sh, minus
  that pack's plugin dependencies and json-simple/netty, which this
  plugin does not use).
- config.yml: unchanged (byte-identical to the ref).

Build: local Windows box, Temurin 25.0.5 (javac --release 21), the
tree's own build.sh with only machine paths swapped (same
substitutions as the house localize.sh runner). Two consecutive builds
byte-identical:
- ExcelTestGear-v2.jar 12,217 B /
  bfe244a38991fbed1bfa723758a0fbdb2b9cee01e10825b92f29c38231fcd7e8

The unmodified 0.1.0 refs also compile clean through the same route
(baseline jar 11,812 B, scratch only, not shipped).

Tests: this plugin has no test harness. Verification was a headless
check of the built jar: YAML parse of plugin.yml + config.yml,
javap bytecode read, and a reflective call of gearRevision(). See
CHANGELOG.md and the BRIEF-TESTBOW-001 report.
