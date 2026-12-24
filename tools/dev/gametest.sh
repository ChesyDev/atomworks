#!/usr/bin/env bash
# Runs game tests on a headless server from the staging copy, see stage.py. Broken packages of other people do not stop you.
# Usage: gametest.sh <name prefixes, comma separated> [neoforge|fabric] [your package, for example content/gas]
source_dir=$(cd "$(dirname "$0")/../.." && pwd)
loader=${2:-neoforge}
exec 8>/tmp/atomworks-gametest.lock
flock 8
export ATOMWORKS_STAGE=${ATOMWORKS_STAGE:-/tmp/atomworks-stage}
ATOMWORKS_LOADER=$loader python3 "$source_dir/tools/dev/stage.py" ${3:-} 8>&- || exit 1
cd "$ATOMWORKS_STAGE"
log=$(mktemp /tmp/atomworks-gametest.XXXX.log)
show() {
    grep -E 'GAME TESTS|passed|failed|error:|Exception|Caused by|ERROR' "$log" | grep -vE 'mixin|Picked up|OpenGL|conditions were not met|compat/|Parsing error|load tag|server.properties|NoSuchFile' | cut -c1-260 | tail -${LINES_MAX:-40}
}
if [ "$loader" = fabric ]; then
    # Create and Porting Lib bring own tests that need files we do not have, so ours are picked by name through MCTest.
    dir=fabric/runs/server
    mkdir -p $dir
    echo 'eula=true' > $dir/eula.txt
    [ -f $dir/server.properties ] || printf 'online-mode=false\nlevel-type=minecraft\\:flat\nmax-tick-time=-1\nspawn-protection=0\n' > $dir/server.properties
    timeout "${LIMIT:-280}" ./gradlew --console=plain -Datomworks.tests="${1:-}" :fabric:runServer -Pmctest >"$log" 2>&1 8>&- &
    server=$!
    node tools/dev/gametest_client.mjs $server
    status=$?
    wait $server
    echo "exit $status, full log: $log"
    [ $status = 0 ] || show
    exit $status
fi
dir=neoforge/runs/gametest
mkdir -p $dir
echo 'eula=true' > $dir/eula.txt
timeout "${LIMIT:-280}" ./gradlew --console=plain -Datomworks.tests="${1:-}" :neoforge:runGameTestServer >"$log" 2>&1 8>&-
echo "exit $?, full log: $log"
show
