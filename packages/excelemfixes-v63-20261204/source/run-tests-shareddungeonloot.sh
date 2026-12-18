#!/bin/bash
# Compile and run the shared-dungeon-loot module suites (the standalone
# ExcelSharedDungeonLoot 0.1.0 suite, ported whole with the module at
# the v58 fold: CoreTestMain plain JVM, PluginYmlTestMain adapted to
# the pack files - same 2 assertions, see its javadoc - and
# SeamBindTestMain against the pack's pinned EliteMobs jar).
#  Run A: CoreTestMain on the plain JDK (pure logic only).
#  Run A2: PluginYmlTestMain (SnakeYAML parse of src/plugin.yml +
#          src/config.yml module section).
#  Run B: SeamBindTestMain with libs/EliteMobs-10.9.10.jar present.
set -euo pipefail
cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
EM="$PWD/libs/EliteMobs-10.9.10.jar"
EM_SHA=$(sha256sum "$EM" | awk '{print $1}')
if [ "$EM_SHA" != "4a6bc4a74e382942e39961e9a25a231deb46cea34379d40bc63ae9a9328c44bd" ]; then
  echo "REFUSING TO TEST: EliteMobs jar SHA-256 $EM_SHA != pinned 4a6bc4a74e382942e39961e9a25a231deb46cea34379d40bc63ae9a9328c44bd" >&2
  exit 1
fi
CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"
rm -rf build/test-shareddungeonloot && mkdir -p build/test-shareddungeonloot
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$CP:$EM" -d build/test-shareddungeonloot \
  src/src/excelemfixes/shareddungeonloot/SharedLootCore.java \
  src/src/excelemfixes/shareddungeonloot/VoteTableSeam.java \
  tests-shareddungeonloot/*.java
echo "== Run A: pure core, no EliteMobs jar at runtime =="
"$JDK/bin/java" -cp "build/test-shareddungeonloot:$CP" excelemfixes.shareddungeonloot.CoreTestMain
echo "== Run A2: plugin.yml / config.yml module section parse (SnakeYAML, as Paper does) =="
"$JDK/bin/java" -cp "build/test-shareddungeonloot:$CP" excelemfixes.shareddungeonloot.PluginYmlTestMain
echo "== Run B: seam bind, pinned EliteMobs 10.9.10 jar present =="
"$JDK/bin/java" -cp "build/test-shareddungeonloot:$CP:$EM" excelemfixes.shareddungeonloot.SeamBindTestMain
