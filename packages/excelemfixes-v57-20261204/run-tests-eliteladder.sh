#!/bin/bash
# Compile and run the elite-ladder module's plain-JVM suites (the
# standalone ExcelEliteLadder 0.2.2 suite, ported with the module:
# core only; Bukkit glue is proven on the mirror). LadderConfigSuite
# parses the bundled elite-ladder.yml with SnakeYAML (the YAML
# engine family Bukkit itself uses).
set -euo pipefail; cd "$(dirname "$0")"
JDK=~/workspace/.jdk25
SNAKE=/home/hatch/workspace/excelbuildmode-pilot/runtime-server/libraries/org/yaml/snakeyaml/2.6/snakeyaml-2.6.jar
rm -rf build/test-eliteladder && mkdir -p build/test-eliteladder
"$JDK/bin/javac" --release 21 -proc:none -nowarn -cp "$SNAKE" -d build/test-eliteladder \
  $(find src/src/excelemfixes/eliteladder/core -name '*.java') tests-eliteladder/*.java
cp -r tests-eliteladder/fixtures build/test-eliteladder/
"$JDK/bin/java" -cp "build/test-eliteladder:$SNAKE" TestMain src/elite-ladder.yml
