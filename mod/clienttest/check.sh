#!/usr/bin/env bash
# check.sh <limits> <times file> <results folder> <class>...
# Checks a full run of the client tests that passed: that every class ran, and that none of it took longer than
# "<limits>.run" and "<limits>.class" in test-limits.properties. Then it saves each class's time for the next run.
set -euo pipefail
limits="$1" times="$2" results="$3"
shift 3
properties="$(dirname "$0")/../test-limits.properties"
limit() { tr -d '\r' <"$properties" | sed -n "s/^${limits//./\\.}\.$1=//p"; }
run_limit="$(limit run)" class_limit="$(limit class)"
code=0
touch "$times"

# describe: reads "<class> <seconds last time> <seconds now>".
describe() { awk '{ print "    " $1 ": " ($2 ? $2 "s last time" : "no earlier time") ", " $3 "s now" }'; }

now="$({ find "$results" -name output.log -exec grep -ho '[A-Za-z0-9_]* passed in [0-9]* s$' {} + || true; } | awk '{ print $1, $4 }' | sort -k1,1)"
missing="$(comm -23 <(printf '%s\n' "$@" | sort) <(cut -d ' ' -f 1 <<<"$now" | sort))"
if [ -n "$missing" ]; then
	echo "These classes never logged that they passed: "$missing
	code=1
fi
# The classes that grew the most first.
changes="$(join -a 2 -e 0 -o 0,1.2,2.2 <(sort -k1,1 "$times") <(echo "$now") | awk '{ print $3 - $2, $0 }' | sort -rn | cut -d ' ' -f 2-)"
slow="$(awk -v limit="$class_limit" '$3 > limit' <<<"$changes")"
if [ -n "$slow" ]; then
	echo "The tests passed, but went over the time limit of ${class_limit}s for one class (mod/test-limits.properties):"
	describe <<<"$slow"
	code=1
fi
# On GitHub every game has a machine of its own, so the slowest one counts.
run="$(find "$results" -name seconds -exec cat {} + | sort -n | tail -n 1)"
if ! [ -s "$times" ]; then
	echo "There are no earlier times to share the classes out by, so the limit for the whole run doesn't count this time."
elif ! [ "$run" -le "$run_limit" ]; then
	echo "The tests passed, but took ${run}s, over the limit of ${run_limit}s (mod/test-limits.properties). These classes grew the most:"
	head -n 3 <<<"$changes" | describe
	code=1
fi
echo "$now" >"$times"
echo "The games took ${run}s, and the slowest class $(cut -d ' ' -f 2 <<<"$now" | sort -n | tail -n 1)s."
exit "$code"
