#!/usr/bin/env bash
# Runs game tests on a headless NeoForge server. Argument: comma separated name prefixes, for example centrifuge,electrolyzer
cd "$(dirname "$0")/../.."
mkdir -p neoforge/runs/gametest
exec 8>/tmp/atomworks-gametest.lock
flock 8
echo 'eula=true' > neoforge/runs/gametest/eula.txt
log=$(mktemp /tmp/atomworks-gametest.XXXX.log)
timeout "${LIMIT:-280}" ./gradlew --console=plain -Datomworks.tests="${1:-}" :neoforge:runGameTestServer >"$log" 2>&1 8>&-
echo "exit $?, full log: $log"
grep -E 'GAME TESTS|passed|failed|error:|Exception|Caused by|ERROR' "$log" | grep -vE 'mixin|Picked up|OpenGL' | cut -c1-260 | tail -${LINES_MAX:-40}
