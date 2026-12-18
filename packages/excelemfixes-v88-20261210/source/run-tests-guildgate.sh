#!/bin/bash
# Compile and run the guild-gate module suites (the standalone
# ExcelGuildGate 0.4.1 main()-style check suites, ported with
# the module at the v61 fold: 12 suites, 572 checks expected -
# the standalone count carried whole; package rename for the
# guildgate-package suites, byte-exact for the api-package
# suites whose classes kept their packages; RecoveryAdapterTest's
# reflective main-class reference -> GuildGateModule).
# Classpath mirrors the pack build + PlaceholderAPI (the
# expansion's compile dependency).
set -uo pipefail
cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"
CP="$CP:/home/hatch/workspace/m2-repo/org/jetbrains/annotations/26.0.2/annotations-26.0.2.jar"
CP="$CP:libs/EliteMobs-10.9.10.jar:libs/Jobs-5.2.6.3.jar:libs/ExcelItems-0.1.0.jar:libs/VaultAPI-1.7.jar:libs/mcMMO-2.3.003-WRV-XP-2-ExcelShare-1-a.jar:libs/placeholderapi-2.11.6.jar"
rm -rf build/test-guildgate && mkdir -p build/test-guildgate/classes build/test-guildgate/test-classes
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$CP" -d build/test-guildgate/classes \
  src/src/excelemfixes/FixModule.java src/src/excelemfixes/ModuleContext.java \
  src/src/excelemfixes/shared/*.java \
  src/src/excelemfixes/dropguide/DropIndex.java src/src/excelemfixes/dropguide/DropRegeneration.java src/src/excelemfixes/tracker/TrackerRegeneration.java src/src/excelemfixes/tracker/TrackerCatalog.java \
  $(find src/src/excelemfixes/guildgate src/src/com -name '*.java') || exit 1
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "build/test-guildgate/classes:$CP" -d build/test-guildgate/test-classes \
  $(find tests-guildgate -name '*.java') || exit 1
fail=0
while IFS= read -r file; do
  class=${file#tests-guildgate/}; class=${class%.java}; class=${class//\//.}
  echo "=== $class ==="
  "$JDK/bin/java" -cp "build/test-guildgate/classes:build/test-guildgate/test-classes:$CP" "$class" || fail=1
done < <(grep -rlE 'public static void main' tests-guildgate --include='*.java' | sort)
exit $fail
