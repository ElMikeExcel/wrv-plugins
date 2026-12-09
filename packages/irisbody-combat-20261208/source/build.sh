#!/bin/bash
# Build IrisBody mod jar: javac --release 21 against the body client's own
# jars (26.3 client jar + all of its libraries/), no Gradle/Loom (26.3 is
# unobfuscated). Rebuilt Dec 8, 2026 for the combat tracker (aim.js port).
set -euo pipefail
BASE="$HOME/workspace/embodiment-design-20261208/body"
JDK="$HOME/workspace/.jdk25/bin"
OUT="$BASE/build/classes"
rm -rf "$OUT"; mkdir -p "$OUT"
CP=$(find "$BASE/client/libraries" -name '*.jar' | tr '\n' ':')"$BASE/client/versions/26.3/26.3.jar"
"$JDK/javac" --release 21 -cp "$CP" -d "$OUT" "$BASE"/mod/src/com/excelmc/irisbody/*.java
cp -r "$BASE/mod/resources/." "$OUT/"
(cd "$OUT" && "$JDK/jar" --create --file "$BASE/build/IrisBody-0.1.0.jar" .)
cp "$BASE/build/IrisBody-0.1.0.jar" "$BASE/client/mods/IrisBody-0.1.0.jar"
sha256sum "$BASE/build/IrisBody-0.1.0.jar"
