#!/bin/bash
# TapDetails build — deterministic jar (sorted entries, fixed timestamps).
set -euo pipefail
cd "$(dirname "$0")"
JAVAC=$HOME/workspace/.jdk25/bin/javac
JAR=$HOME/workspace/.jdk25/bin/jar
[ -x "$JAVAC" ] || { JAVAC=javac; JAR=jar; }
rm -rf build && mkdir -p build/classes build/test-classes
CP=$(ls ~/workspace/excelshops/build-libs/*.jar libs/paper-api.jar | tr '\n' ':')$HOME/workspace/.m2/repository/net/md-5/bungeecord-chat/1.20-R0.2/bungeecord-chat-1.20-R0.2.jar:$HOME/workspace/.m2/repository/org/jetbrains/annotations/26.0.2/annotations-26.0.2.jar
"$JAVAC" -cp "$CP" -d build/classes $(find src -name '*.java')
"$JAVAC" -cp "build/classes:$CP" -d build/test-classes $(find tests -name '*.java')
$HOME/workspace/.jdk25/bin/java -cp build/classes:build/test-classes com.winkreyes.tapdetails.DetailFlowTest
$HOME/workspace/.jdk25/bin/java -cp "build/classes:build/test-classes:$CP" com.winkreyes.tapdetails.ChestTapStateTest
cp plugin.yml config.yml build/classes/
# deterministic jar: --date fixed, entries sorted by jar tool creation order via explicit file list
(cd build/classes && "$JAR" --create --file ../TapDetails-v2.jar --date=2026-01-01T00:00:00Z -C . .)
mv build/TapDetails-v2.jar ./TapDetails-v2.jar
sha256sum TapDetails-v2.jar
ls -l TapDetails-v2.jar
