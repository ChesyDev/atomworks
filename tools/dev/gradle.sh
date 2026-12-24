#!/usr/bin/env bash
# Runs Gradle behind a lock so parallel jobs in the same checkout do not fight over the build folders.
set -euo pipefail
cd "$(dirname "$0")/../.."
exec 9>/tmp/atomworks-gradle.lock
flock 9
exec ./gradlew --daemon --console=plain -q --configuration-cache "$@" 9>&- 2> >(grep -v 'Picked up' >&2)
