#!/usr/bin/env bash
# share.sh <times file> <games> <class>...
# Shares the client tests out between this many games, and prints each game's classes, joined with commas, on a line.
# The times file has each class's time in the last full run, as "<class> <seconds>".
set -euo pipefail
times="$1" games="$2"
shift 2

# The slowest class first, each into the game with the least work so far. One with no time yet counts as the slowest.
printf '%s\n' "$@" | awk -v times="$times" '
	BEGIN { while ((getline < times) > 0) { time[$1] = $2; if ($2 > slowest) slowest = $2 } }
	{ print ($1 in time ? time[$1] : slowest + 1), $1 }' | sort -k1,1nr -k2 | awk -v games="$games" '
	{
		least = 1
		for (game = 2; game <= games; game++) if (work[game] < work[least]) least = game
		work[least] += $1
		tests[least] = tests[least] (tests[least] ? "," : "") $2
	}
	END { for (game = 1; game <= games; game++) if (tests[game]) print tests[game] }'
