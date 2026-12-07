#!/bin/bash
# Compile and run the seal-alerts module suites (the standalone
# ExcelSealAlerts 0.1.3 JUnit suite, ported whole with the module
# at the v60 fold: 5 test classes, 28 tests expected - the
# standalone count carried whole; the tests carry no plugin.yml
# gate, so no adaptation was needed beyond the package rename).
# Classpath mirrors the standalone build: the pack's house Paper
# set + the JUnit platform console standalone jar.
set -euo pipefail
cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
JUNIT=$LIBS/junit-platform-console-standalone-1.11.4.jar
CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"
CP="$CP:/home/hatch/workspace/m2-repo/org/jetbrains/annotations/26.0.2/annotations-26.0.2.jar"
CP="$CP:libs/EliteMobs-10.9.10.jar:libs/Jobs-5.2.6.3.jar:libs/ExcelItems-0.1.0.jar:libs/VaultAPI-1.7.jar:libs/mcMMO-2.3.003-WRV-XP-2-ExcelShare-1-a.jar"
rm -rf build/test-sealalerts && mkdir -p build/test-sealalerts/classes build/test-sealalerts/test-classes
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$CP" -d build/test-sealalerts/classes \
  src/src/excelemfixes/FixModule.java src/src/excelemfixes/ModuleContext.java \
  src/src/excelemfixes/shared/*.java \
  src/src/excelemfixes/dropguide/DropIndex.java src/src/excelemfixes/dropguide/DropRegeneration.java src/src/excelemfixes/tracker/TrackerRegeneration.java src/src/excelemfixes/tracker/TrackerCatalog.java \
  $(find src/src/excelemfixes/sealalerts -name '*.java')
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "build/test-sealalerts/classes:$CP:$JUNIT" -d build/test-sealalerts/test-classes \
  tests-sealalerts/*.java
"$JDK/bin/java" -Dfixtures="$PWD/tests-sealalerts/fixtures" -jar "$JUNIT" execute \
  -cp "build/test-sealalerts/classes:build/test-sealalerts/test-classes:$CP" \
  --select-package excelemfixes.sealalerts --details tree --fail-if-no-tests --disable-banner
