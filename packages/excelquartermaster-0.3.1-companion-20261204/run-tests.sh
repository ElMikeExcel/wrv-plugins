#!/usr/bin/env bash
# Compiles ExcelQuartermaster sources + the test harnesses and runs them.
# TaleRotation, TaleStore, NpcMatcher, TaleText, DialogueFlow,
# SoundNames, TaleFormText, JavaPack, PackPrompt/PackStateStore,
# PackReset, PackStatus, SneakRoute, WandIssueGate, WandIssueFlow and
# IssuedWands/IssuedWandStore have no Bukkit
# dependencies, so the tests run on a plain JVM; the main sources are
# compiled too, proving the whole tree compiles.
set -euo pipefail
export LANG=C.UTF-8 LC_ALL=C.UTF-8
PROJ=/home/hatch/workspace/fold-programme-20261204/guildgate-companion/build-quartermaster/ExcelQuartermaster
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
export JAVA_HOME=/home/hatch/workspace/.jdk25
JAVAC=$JAVA_HOME/bin/javac; JAVA=$JAVA_HOME/bin/java

CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$WORK/classes"
find "$PROJ/src" "$PROJ/tests" -name '*.java' > "$WORK/sources.txt"
echo "== compile: $(wc -l < "$WORK/sources.txt") sources (src + tests)"
$JAVAC --release 21 -proc:none -nowarn -cp "$CP" -d "$WORK/classes" @"$WORK/sources.txt"
echo "== run: TaleRotationTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.TaleRotationTest
echo "== run: TaleStoreTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.TaleStoreTest
echo "== run: NpcMatcherTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.NpcMatcherTest
echo "== run: TaleTextTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.TaleTextTest
echo "== run: DialogueFlowTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.DialogueFlowTest
echo "== run: SoundNamesTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.SoundNamesTest
echo "== run: TaleFormTextTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.TaleFormTextTest
echo "== run: JavaPackTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.JavaPackTest
echo "== run: PackPromptTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.PackPromptTest
echo "== run: PackResetTest"
$JAVA -cp "$WORK/classes:/home/hatch/workspace/fold-programme-20261204/guildgate-companion/build-quartermaster/ExcelQuartermaster" com.winkreyes.excelquartermaster.PackResetTest
echo "== run: PackStatusTest"
$JAVA -cp "$WORK/classes:/home/hatch/workspace/fold-programme-20261204/guildgate-companion/build-quartermaster/ExcelQuartermaster" com.winkreyes.excelquartermaster.PackStatusTest
echo "== run: SneakRouteTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.SneakRouteTest
echo "== run: WandIssueGateTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.WandIssueGateTest
echo "== run: WandIssueFlowTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.WandIssueFlowTest
echo "== run: IssuedWandStoreTest"
$JAVA -cp "$WORK/classes" com.winkreyes.excelquartermaster.IssuedWandStoreTest
