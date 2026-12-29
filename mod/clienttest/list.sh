#!/usr/bin/env bash
# list.sh [wiki]
# Prints the client test classes, one on each line: the ones that take the wiki's pictures, or all the others.
set -euo pipefail
cd "$(dirname "$0")/.."

# These check nothing: they take the pictures for the wiki.
WIKI="$(printf '%s\n' WikiScreenshotsClientTest WikiOverworldClientTest WikiNetherClientTest WikiScreensClientTest)"

# The game only runs the classes that fabric.mod.json names, so one that's missing there would never run.
named="$(sed -n '/"fabric-client-gametest"/,/]/p' src/main/resources/fabric.mod.json | grep -o '\.[A-Za-z0-9_]*"' | tr -d '."' | sort)"
written="$(grep -rl --include='*.java' '^import .*\.FabricClientGameTest;' src/client | sed 's|.*/||; s|\.java$||' | sort)"
if [ "$named" != "$written" ]; then
	echo "Every client test must be named in fabric.mod.json. Only in the code (<) or only named there (>):" >&2
	{ diff <(echo "$written") <(echo "$named") || true; } | grep '^[<>]' >&2
	exit 2
fi
if [ "${1:-}" = wiki ]; then echo "$WIKI"; else grep -vxF "$WIKI" <<<"$named"; fi
