# excelemfixes-v90-debug-20261222 — BUILD RECORD (DEBUG VARIANT)

DEBUG VARIANT of v90, mirror-only. It must never be committed and
never be filed for a live install. It is removed when the mirror is
restored. The jar name and plugin.yml version stay v90 on purpose.
Provenance is carried by BRIEF-DRAGONDEBUG-001
(source/BRIEF-DRAGONDEBUG-001.md), its report, and the module's
DEBUG boot line.

Source tree: the v90 package (packages/excelemfixes-v90-20261222)
copied, plus the dragon-vanish-debug module. Files changed vs v90:
- NEW src/src/excelemfixes/dragondebug/ (8 classes:
  DragonDebugSettings, DragonDebugLines, ErrorThrottle, DragonReads,
  DragonWatchTask, BukkitDragonListener, EmDragonListener,
  DragonVanishDebugModule)
- NEW src/tests/com/winkreyes/excelemfixes/DragonVanishDebugTest.java
- ModuleRegistry.java (import + one line), src/config.yml (new
  section appended, enabled: false), run-tests.sh (3 pure classes
  added to the test compile), TestMain.java (one line)
- NEW source/BRIEF-DRAGONDEBUG-001.md (copy of the brief)

Build: same route as v90. Local Windows box, Temurin 25.0.5 (javac
--release 21), the tree's own build.sh with only machine paths
swapped, compile jar EliteMobs-10.9.10.jar. Two consecutive builds
were byte-identical:
- ExcelEMFixes-v90.jar (DEBUG) 1,581,153 B /
  c87e8220acafb438b53136f88e20ed57505c7fbdd1ad2536b570545e59fbc731

Tests:
- TestMain: 2881 passed / 9 failed. The 9 failures are the same set
  as v90, checked line for line.
- DragonVanishDebugTest: 83/83.
- EM linkage probe: 18/18 on EliteMobs-10.9.29.jar (SHA-256
  5bad7574...a7c1) and 18/18 on 10.9.10.

Install status: NOT installed. It is staged by hand on the mirror
only, by Iris.

---- v90 build record (unchanged below) ----

# excelemfixes-v90-20261222 — BUILD RECORD

Single-version increment v89->v90 on the cumulative lineage. The
source tree is the v89 tree (record/excelemfixes-v89-20261211,
packages/excelemfixes-v89-20261211/source) plus the
class-loot-credit-watch module. Brief: source/BRIEF.md
(BRIEF-CREDITWATCH-001); design source: the "Fix design" section of
the issue #257 code trace (REF-CODE-TRACE-257).

Files changed vs v89 source:
- NEW src/src/excelemfixes/classlootwatch/ (6 classes:
  ShareMath, CreditWatchSettings, DeathSnapshot, CreditWatchCore,
  CreditWatchListener, ClassLootCreditWatchModule)
- NEW src/tests/com/winkreyes/excelemfixes/ClassLootCreditWatchTest.java
- FixModule.java (enabledByDefault hook), ExcelEMFixes.java (uses it;
  VERSION v90), ModuleRegistry.java (one line)
- src/config.yml (new section, appended), plugin.yml + src/plugin.yml
  (version v90, description sentence), build.sh (jar name v90),
  run-tests.sh (4 pure classes added to the test compile),
  TestMain.java (one line), README.md (module Q&A appended)

Build: local Windows box, Temurin 25.0.5 (javac --release 21), the
tree's own build.sh with only machine paths swapped (same
substitutions as the house localize.sh runner), compile jar
EliteMobs-10.9.10.jar (unchanged baseline). Two consecutive builds
byte-identical:
- ExcelEMFixes-v90.jar 1,564,068 B /
  f0b65606fa79bcc5e75034d4996f61c4f6fdcef46c4825a63a74158530887370

Tests: see CHANGELOG.md. TestMain 2798 passed / 9 failed (the 9 are
the v89 pre-existing set, verified identical against an untouched
v89 baseline run); ClassLootCreditWatchTest 95/95; API linkage probe
12/12 on EliteMobs-10.9.29.jar (SHA-256 5bad7574...a7c1).

Install status: NOT installed, no packet. Built for review only.
