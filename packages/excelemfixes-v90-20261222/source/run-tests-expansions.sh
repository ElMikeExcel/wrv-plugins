#!/bin/bash
set -euo pipefail; cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
LIBS=/home/hatch/workspace/excelshops/build-libs
CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:libs/EliteMobs-10.9.10.jar"
SQLITE="$HOME/workspace/spell-audit/rig/server/libraries/org/xerial/sqlite-jdbc/3.49.1.0/sqlite-jdbc-3.49.1.0.jar"
EMDB="$HOME/workspace/g4-pull-bm326/em_player_data.db"
rm -rf build/test-expansions && mkdir -p build/test-expansions
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$CP" -d build/test-expansions $(find src/src/excelemfixes/expansions/core -name '*.java') tests-expansions/*.java
cp src/expansions-releases.yml build/test-expansions/releases.yml
for t in WatcherTest ReleaseTest MirrorProof LadderTest AutoReleaseTest FixedBandAutoReleaseTest ReconcileTest; do
  "$JDK/bin/java" -cp "build/test-expansions:$SQLITE" -Dem.db="$EMDB" excelemfixes.expansions.$t > build/test-expansions/$t.log 2>&1 || { echo "$t FAILED"; cat build/test-expansions/$t.log; exit 1; }
  echo "$t: $(tail -1 build/test-expansions/$t.log)"
done
"$JDK/bin/java" -cp "build/test-expansions:$SQLITE" excelemfixes.expansions.MigrationTest "$HOME/workspace/excelexpansions-fixedband-20261203/live-pull" > build/test-expansions/MigrationTest.log 2>&1 || { echo "MigrationTest FAILED"; cat build/test-expansions/MigrationTest.log; exit 1; }
echo "MigrationTest: $(tail -1 build/test-expansions/MigrationTest.log)"
