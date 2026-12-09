#!/bin/bash
# Build ExcelTestMode-v6.jar (v6 adds Combat Mode; see CombatMode.java) (deterministic: two builds byte-identical).
# Manual javac route, same as the other Excel plugins: house build-libs
# Paper API jar + kyori 4.20 set. v2 added the three gain-suppression
# hooks, so the compile classpath also carries the three source
# plugins' jars — mcMMO (the fleet 2.3.003 build), Jobs 5.2.6.3 and
# EliteMobs 10.9.17 (the live version). They are COMPILE-TIME ONLY:
# nothing foreign is bundled into the jar, plugin.yml softdepends on
# all three, and each hook class is loaded only when its plugin is
# present and enabled on the server. v3 changes no hook; it fixes the
# activation model in the main class (see RECORD.md). v4 changes no
# hook either; it adds the ExcelDowned pre-emption (a HIGH-priority
# clamp with a combined floor/downed-safe cap) in the main class and
# TestModeMath — no ExcelDowned classes are compiled against or
# bundled (the block works purely through the damage event).
set -euo pipefail
cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"
CP="$CP:/home/hatch/workspace/m2-repo/org/jetbrains/annotations/26.0.2/annotations-26.0.2.jar"
CP="$CP:/home/hatch/workspace/mcmmo-edit/repo/target/mcMMO.jar"
CP="$CP:/home/hatch/workspace/economy-jars/Jobs.jar"
CP="$CP:/home/hatch/workspace/em10917-mirror-test-20261127/EliteMobs-10.9.17.jar"
rm -rf build/classes && mkdir -p build/classes
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$CP" -d build/classes $(find src/src -name '*.java')
cp src/plugin.yml src/config.yml build/classes/
OUT=ExcelTestMode-v6.jar
rm -f "$OUT"
"$JDK/bin/jar" --create --file "$OUT" --date=2026-11-28T00:00:00-06:00 -C build/classes .
sha256sum "$OUT"
ls -l "$OUT"
