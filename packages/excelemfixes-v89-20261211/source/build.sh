#!/bin/bash
# Build ExcelEMFixes-v89.jar (deterministic: two builds byte-identical).
# Manual javac route, same as the other Excel plugins: house build-libs
# Paper API jar + kyori 4.20 set. SnakeYAML + Gson are used directly
# (Paper provides both at runtime). EliteMobs is a compile-time-only
# dependency for the quest-destinations module's EmQuestData reader
# (softdepend at runtime). Jobs is a compile-time-only dependency for
# the jobs-dummy-gate module's JobsDummyGate (softdepend at runtime;
# the class is only loaded when Jobs is present). ExcelItems is a
# compile-time-only dependency for the field-medic module's item
# registration bridge and the summon-mount module's registrar
# (softdepend at runtime; both bridges are only loaded when
# ExcelItems is present, and both modules stand down without
# it). VaultAPI is compile-time-only for the summon-mount buy
# flow (softdepend at runtime; only purchases touch it).
# mcMMO is a compile-time-only dependency for the
# mcmmo-xp-connector module's McMMOBridge (softdepend at
# runtime; the class is only loaded when mcMMO is present).
# Since v59 the compile jar is the mcMMO WRV fork
# (mcMMO-2.3.003-WRV-XP-2-ExcelShare-1-a.jar, SHA-256
# 4276bd3e...) INSTEAD of the stock WRV jar: the reward-guard
# module's McMmoVeto (fold of ExcelRewardGuard 1.7) uses the
# fork's raw-XP accessors (getRawXpGained/setRawXpGained on
# McMMOPlayerPreXpGainEvent), which the stock jar lacks -
# compiling against the stock jar fails with exactly those two
# missing symbols (verified at the v59 fold). The fork is what
# the live server runs; the full pack build + all suites pass
# against it, so no other module's compile breaks. Jobs stays
# the pack's libs/Jobs-5.2.6.3.jar (byte-identical to the
# standalone RewardGuard build's Jobs.jar).
# The quest-giver-glow module reads EliteMobs quest/NPC data
# through the same compile-time-only EliteMobs dependency and
# sends its per-viewer glow packets by reflection only (the
# GlowPackets bridge), so it adds no new dependency at all.
# The skills-menu module drives EliteMobs' skill-bonus
# selection through the same compile-time-only EliteMobs
# dependency (its EmSkillsBridge; softdepend at runtime —
# the module degrades to EliteMobs' own claim screens when
# the bridge cannot answer).
# The quest-chain-clarity module reads EliteMobs quest/NPC
# data through the same compile-time-only EliteMobs
# dependency (its EmQuestChainData bridge; softdepend at
# runtime) and only ever sends chat messages — it adds no
# new dependency at all. Its completion signposting
# (0.18.0) listens to EliteMobs' own QuestCompleteEvent
# from that same compile-time-only dependency.
# The class-xp-sharing module (0.20.0 as caster-xp-sharing,
# generalized to all classes in 0.21.0) listens to
# EliteMobs' own EliteSkillXpGainEvent and grants offsetting
# skill XP through EliteMobs' public PlayerData statics,
# and reads the player's active form from EliteMobs'
# AdvancedCombatModule profile, all from that same
# compile-time-only EliteMobs dependency (its
# EmCasterBridge; softdepend at runtime — the module idles
# when EliteMobs or its skill data does not answer).
# The timed-event-guide module (v28) listens to EliteMobs'
# own CustomEventStartEvent / EliteMobSpawnEvent /
# EliteMobDeathEvent / EliteMobRemoveEvent from that same
# compile-time-only EliteMobs dependency (its
# EmTimedEventBridge; softdepend at runtime — the bridge
# class is only loaded when EliteMobs is present).
# Geyser access is reflection-only, per the established
# Bedrock pattern. The bedrock-abilities module (v25) rides
# that same pattern: its EmAcsGateway/AcsProbe compile against
# the same compile-time-only EliteMobs jar as the rest of the
# pack - the standalone bridge's MD5 compile pin is REPLACED
# by the pack's guarded-seam + boot-probe posture (programme
# Wave 4 decision, recorded in BedrockAbilitiesModule).
set -euo pipefail
cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"
CP="$CP:/home/hatch/workspace/m2-repo/org/jetbrains/annotations/26.0.2/annotations-26.0.2.jar"
CP="$CP:libs/EliteMobs-10.9.10.jar"
CP="$CP:libs/Jobs-5.2.6.3.jar"
CP="$CP:libs/ExcelItems-0.1.0.jar"
CP="$CP:libs/VaultAPI-1.7.jar"
CP="$CP:libs/mcMMO-2.3.003-WRV-XP-2-ExcelShare-1-a.jar"
CP="$CP:libs/placeholderapi-2.11.6.jar"
# Since v60 the seal-alerts module (fold of ExcelSealAlerts
# 0.1.3) adds no compile dependency at all (pure JDK + Bukkit
# API; its webhook posts use java.net.http).
# Since v63 the class-sigil module registers the Class Sigil
# (ExcelItems id 8) at enable through the bedrock-abilities
# module's existing SigilItems bridge - no new dependency.
# Since v62 the seal-log module (fold of ExcelEMSealLog
# 1.0.0) adds no compile dependency at all (pure JDK + Bukkit
# API, exactly as the standalone).
# Since v61 the guild-gate module (fold of ExcelGuildGate
# 0.4.1) compiles against PlaceholderAPI 2.11.6 (compile-time
# only, for its GuildGateExpansion; softdepend at runtime -
# the expansion class is only loaded when PlaceholderAPI is
# present, exactly as the standalone behaved). The jar in
# libs/ is the m2-repo copy (SHA-256 b20cb09d...), the same
# version the standalone's SOURCE.md records.
# v39 guide-text leg: Netty is compile-time only (the
# server provides it at runtime), same posture as
# ExcelCalmBars' gate build.
CP="$CP:$RT/io/netty/netty-transport/4.2.15.Final/netty-transport-4.2.15.Final.jar:$RT/io/netty/netty-buffer/4.2.15.Final/netty-buffer-4.2.15.Final.jar:$RT/io/netty/netty-common/4.2.15.Final/netty-common-4.2.15.Final.jar"
rm -rf build/classes && mkdir -p build/classes
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$CP" -d build/classes $(find src/src -name '*.java')
cp src/plugin.yml src/config.yml src/expansions-releases.yml src/quest-destinations.yml src/drops-index.yml src/tracker-catalog.yml src/seal-restore.yml src/clarity-menus.yml src/quest-xp.yml src/backpay.yml src/elite-ladder.yml src/farmable-grants.yml src/exceldrops.yml build/classes/
OUT=ExcelEMFixes-v89.jar
rm -f "$OUT"
"$JDK/bin/jar" --create --file "$OUT" --date=2026-11-25T00:00:00-06:00 -C build/classes .
sha256sum "$OUT"
ls -l "$OUT"
