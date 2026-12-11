#!/bin/bash
# Compile and run the reward-guard module suites (the standalone
# ExcelRewardGuard 1.7 suite, ported whole with the module at the
# v59 fold: 12 suites, 539 assertions expected - the standalone
# count carried whole; RewardGuardStatusTests' plugin.yml gate is
# adapted to the pack's src/plugin.yml + src/config.yml at the
# same assertion count, see its javadoc).
# Classpath mirrors the standalone build: the pack's house Paper
# set + providers Jobs (pack libs, byte-identical to the
# standalone's Jobs.jar), the mcMMO WRV FORK jar (pack libs; the
# raw-XP accessors McMmoVeto compiles against exist only there),
# EliteMobs (pack libs), and the reflection-only providers
# ExcelGuildGate + ExcelBossTrial (TEST classpath only, for
# LiveApiSignatureTests / BandFeedTests, as in the standalone).
set -euo pipefail
cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
GUILD_JAR=/home/hatch/workspace/excelguildgate-0.3.3/build/ExcelGuildGate-0.3.3.jar
BT_JAR=/home/hatch/workspace/excelbosstrial/ExcelBossTrial-0.2.4.jar
for jar in libs/Jobs-5.2.6.3.jar libs/mcMMO-2.3.003-WRV-XP-2-ExcelShare-1-a.jar libs/EliteMobs-10.9.10.jar "$GUILD_JAR" "$BT_JAR"; do
  [[ -f "$jar" ]] || { echo "Provider jar missing: $jar" >&2; exit 1; }
done
CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"
CP="$CP:/home/hatch/workspace/m2-repo/org/jetbrains/annotations/26.0.2/annotations-26.0.2.jar"
PROVIDERS="$PWD/libs/Jobs-5.2.6.3.jar:$PWD/libs/mcMMO-2.3.003-WRV-XP-2-ExcelShare-1-a.jar:$PWD/libs/EliteMobs-10.9.10.jar:$GUILD_JAR:$BT_JAR"
rm -rf build/test-rewardguard && mkdir -p build/test-rewardguard
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$CP:$PROVIDERS" -d build/test-rewardguard \
  src/src/excelemfixes/FixModule.java src/src/excelemfixes/ModuleContext.java \
  src/src/excelemfixes/shared/*.java \
  src/src/excelemfixes/dropguide/DropIndex.java src/src/excelemfixes/dropguide/DropRegeneration.java src/src/excelemfixes/tracker/TrackerRegeneration.java src/src/excelemfixes/tracker/TrackerCatalog.java \
  $(find src/src/excelemfixes/rewardguard -name '*.java') \
  tests-rewardguard/*.java
run() { echo "== $1 =="; "$JDK/bin/java" -ea -cp "build/test-rewardguard:$CP:$2" "excelemfixes.rewardguard.$1"; }
run ProvenanceTests ""
run XpSuppressionTests ""
run RewardScaleTests ""
run FarmRateTests ""
run JobsSingleScalingTests ""
run AuditLogTests ""
run FallDamageTrackerTests ""
run SealStepTests ""
run LiveApiSignatureTests "$PROVIDERS"
run BandScaleTests ""
run BandFeedTests "$PROVIDERS"
run RewardGuardStatusTests ""
