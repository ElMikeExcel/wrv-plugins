#!/bin/bash
set -u
cd ~/workspace/retro-grant-route-20261207/src-v13
CP=$(cat ../cp.txt)
OUT=~/workspace/retro-grant-route-20261207/build-out
JAVA=~/workspace/.jdk25/bin/java
pass=0; fail=0; failed_names=""
while read -r source; do
  if grep -q 'public static void main' "$source"; then
    package=$(sed -n 's/.*package \([^;]*\);.*/\1/p' "$source" | head -1)
    class=$(basename "$source" .java)
    out=$("$JAVA" -cp "$OUT/tests:$OUT/classes:$CP" "${package:+$package.}$class" 2>&1)
    rc=$?
    if [ $rc -ne 0 ]; then fail=$((fail+1)); failed_names="$failed_names $class"; echo "HARNESS-FAIL $class rc=$rc"; echo "$out" | tail -5;
    else pass=$((pass+1)); fi
  fi
done < "$OUT/test-list"
echo "HARNESSES: $pass passed, $fail failed:$failed_names"
