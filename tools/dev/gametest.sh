#!/usr/bin/env bash
# Usage: gametest.sh <name prefixes, comma separated> [forge|fabric] [your package, for example content/gas]
exec python3 "$(dirname "$0")/gametest.py" "$@"
