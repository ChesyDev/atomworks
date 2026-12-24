#!/usr/bin/env bash
# Compiles common code against both loaders and prints only errors. Optional argument: path fragment to filter for.
cd "$(dirname "$0")/../.."
out=$(tools/dev/gradle.sh :common:compileJava :fabric:compileJava :neoforge:compileJava --continue 2>&1)
errors=$(echo "$out" | grep -E -A3 '\.java:[0-9]+: error' | grep -vE '^--$')
if [ -z "$errors" ]; then
    if echo "$out" | grep -q 'FAILED\|went wrong'; then echo "$out" | grep -v 'duplicate input' | tail -40; exit 1; fi
    echo "Compiles on common, Fabric and NeoForge"
    exit 0
fi
if [ -n "${1:-}" ]; then
    mine=$(echo "$errors" | grep -A3 "$1.*error")
    if [ -z "$mine" ]; then echo "No errors in $1. Other files have errors:"; echo "$errors" | grep -oE '[A-Za-z]+\.java:[0-9]+: error.*' | sort -u | head; exit 0; fi
    echo "$mine" | head -80
else
    echo "$errors" | head -120
fi
exit 1
