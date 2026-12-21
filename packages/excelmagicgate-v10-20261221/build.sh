#!/usr/bin/env bash
# Builds ExcelMagicGate-v10.jar from source (v10 = the wandgate
# carried-check fix, Dec 21, 2026: the bound-wand carried check
# matches by wand identity (template + owner id + wand id) read
# off the live inventory stacks, replacing the ItemStack.equals
# comparison against the record's rebuilt item that missed
# carried wands whose live data had drifted — the false
# "not carried" verdict behind the Dec 20, 2026 duplicate wand.
# Built on the 0.3.8 tree; version stamp is the plain sequential
# v10 per the fleet version rule (live jar v9 = the 0.3.8 build).
# 0.3.8 = the
# GuildGate fold companion, Dec 4, 2026 - readSeals() falls back
# to the ExcelEMFixes guild-gate module when no standalone
# ExcelGuildGate plugin exists; built on the 0.3.7 tree, whose
# pristine build is byte-identical to the live 0.3.7 jar.
# 0.3.7 = Magic hard-depend declaration. 0.3.6 = the
# sweep-summary log gate, Nov 30, 2026: the watch-sweep
# "Rank reconcile (...)" INFO line prints only on change -
# a step-up, a demotion, or demotions pending - unless the new
# floor-reconcile.log-sweep-summary key is set true; lastSummary
# still updates every sweep for /magicgate status. Built on the
# proven 0.3.5 tree from wand-hardening-20261124, whose pristine
# rebuild is byte-identical to the live 0.3.5 jar. 0.3.5 = the
# wand-loss safety net, Nov 24, 2026. 0.3.4 = the
# wand-owner repair, Nov 24, 2026: the 0.2.1 Downed x Magic fix
# re-based onto the 0.3.3 tree after the 0.2.1 packet stopped at
# its install gate — live was already running 0.3.3 under the
# 0.2.0 filename. 0.3.3 = grant
# verification, Nov 15, 2026: fail-closed template probe, held-key
# audit, verified = wand presence AND template resolves — the
# MagicGate half of P-DOWNED-REVIVE-1. 0.3.2 = the P0
# "Magic broken" defensive fix, Nov 12, 2026: the wand inventory
# sync resolves each missing spell key against Magic's registry
# before addSpell and skips + names dead keys — diagnosis §5 Fix 1.
# 0.3.0 = Magic Rank earning system:
# ranks earned by credited cast count, seal stages as ceiling, demotion seam,
# credit hook, wand lore; design: ~/workspace/magic-rank-packet-20261110/DESIGN.md).
# AMENDED build (Nov 10, 2026, build -02): adds the standing wand
# spell-inventory reconcile (WandInventorySync) per decide-and-log D2.
# 0.3.1 (Nov 10, 2026): lore-only — the wand lore additionally lists
# the milestone numbers (Student 100 · Apprentice 400 · Master 2,000).
# Stage packets are byte-identical to 0.2.1.
# Stage packets are byte-identical to 0.2.1.
# Manual javac route (same as the other Excel plugins): JDK 25 javac,
# --release 21, classpath mirrored from the renames top-level harness
# (ExcelShops build-libs Paper API + runtime-server libraries).
# ExcelMagicGate has no compile-time dependency on GuildGate, Magic or
# LuckPerms: GuildGate's seal count is read through its public API by
# reflection, Magic is driven via its /magic reload console command,
# and LuckPerms receives its own console grant commands.
# Packaging pins zip entry timestamps and uses a sorted entry list so
# two clean builds reproduce byte-identically.
#
# Usage: ./build.sh [output.jar]
set -euo pipefail
export LANG=C.UTF-8 LC_ALL=C.UTF-8
PROJ="$(cd "$(dirname "$0")" && pwd)"
LIBS=/home/hatch/workspace/excelshops/build-libs
RT=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries
export JAVA_HOME=/home/hatch/workspace/.jdk25
JAVAC=$JAVA_HOME/bin/javac; JAR=$JAVA_HOME/bin/jar
OUT=${1:-/home/hatch/workspace/wandgate-fix-20261221/build/ExcelMagicGate-v10.jar}

CP="$LIBS/paper-api.jar"
for j in adventure-api-4.20.0 adventure-key-4.20.0 adventure-text-minimessage-4.20.0 adventure-text-serializer-gson-4.20.0 adventure-text-serializer-json-4.20.0 adventure-text-serializer-legacy-4.20.0 adventure-text-serializer-plain-4.20.0 examination-api-1.3.0 examination-string-1.3.0 option-1.0.0 gson-2.11.0 guava-33.3.1-jre snakeyaml-2.2; do CP="$CP:$LIBS/$j.jar"; done
CP="$CP:$RT/org/joml/joml/1.10.8/joml-1.10.8.jar:$RT/com/googlecode/json-simple/json-simple/1.1.1/json-simple-1.1.1.jar:$RT/it/unimi/dsi/fastutil/8.5.19/fastutil-8.5.19.jar:$RT/com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar:$RT/net/md-5/bungeecord-chat/1.21-R0.2-deprecated+build.21/bungeecord-chat-1.21-R0.2-deprecated+build.21.jar:$RT/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar:$RT/org/slf4j/slf4j-api/2.0.18/slf4j-api-2.0.18.jar:$RT/com/google/guava/failureaccess/1.0.3/failureaccess-1.0.3.jar:$RT/org/apache/logging/log4j/log4j-api/2.26.0/log4j-api-2.26.0.jar"

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$WORK/classes"
find "$PROJ/src" -name '*.java' > "$WORK/sources.txt"
echo "== ExcelMagicGate: $(wc -l < "$WORK/sources.txt") sources"
$JAVAC --release 21 -proc:none -nowarn -cp "$CP" -d "$WORK/classes" @"$WORK/sources.txt"
cp "$PROJ/plugin.yml" "$PROJ/config.yml" "$PROJ/excel-build.txt" "$WORK/classes/"
mkdir -p "$WORK/classes/stages"
cp -r "$PROJ/stages/." "$WORK/classes/stages/"
mkdir -p "$(dirname "$OUT")"
(cd "$WORK/classes" && find . -type f | LC_ALL=C sort | sed 's|^\./||' | xargs $JAR --create --file "$OUT" --date=2026-12-21T00:00:00-06:00)
echo "built $OUT"
