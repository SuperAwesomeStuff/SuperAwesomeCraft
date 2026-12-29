#!/usr/bin/env bash
# Run the client game tests on another machine over ssh, so no game window opens on this one.
#
#   tools/clienttest.sh                    every test, except the ones that only take the wiki's pictures. Five games
#                                          share them out by how long each took last time, and mod/test-limits.properties
#                                          says how long they may take
#   tools/clienttest.sh wiki               the ones that take the wiki's pictures
#   tools/clienttest.sh GraveClientTest    only the tests you name. Each argument gets a game of its own, side by side;
#                                          join tests with commas to share one
#
# Copies mod/ as it is now, uncommitted changes included, runs the client game tests there in a container with a virtual
# display, and copies screenshots and logs back to mod/build/clientgametest. Fails if any test fails.
# The tests run as fast as the machine can, not in real time: see mod/src/fasttest.
#
# Set the machine once per clone. It needs Docker, rsync, at least 8 cores, 16 GB of memory and your ssh key:
#   git config sac.testHost <user@host>
# There is no default, and nothing on GitHub can start a run. Without a host, run ./gradlew runClientGametest in mod/.
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
HOST="$(git -C "$REPO" config sac.testHost || true)"
if [ -z "$HOST" ]; then
	sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//' >&2
	exit 2
fi

RUN="$(date +%Y%m%d-%H%M%S)-$$"
CACHE=.cache/sac-clienttest   # relative to the remote home folder

# These check nothing: they take the pictures for the wiki.
WIKI=(WikiScreenshotsClientTest WikiOverworldClientTest WikiNetherClientTest WikiScreensClientTest)

# The game only runs the classes that fabric.mod.json names, so one that's missing there would never run.
NAMED="$(sed -n '/"fabric-client-gametest"/,/]/p' "$REPO/mod/src/main/resources/fabric.mod.json" | grep -o '\.[A-Za-z0-9_]*"' | tr -d '."' | sort)"
WRITTEN="$(grep -rl --include='*.java' '^import .*\.FabricClientGameTest;' "$REPO/mod/src/client" | sed 's|.*/||; s|\.java$||' | sort)"
if [ "$NAMED" != "$WRITTEN" ]; then
	echo "Every client test must be named in fabric.mod.json. Only in the code (<) or only named there (>):" >&2
	{ diff <(echo "$WRITTEN") <(echo "$NAMED") || true; } | grep '^[<>]' >&2
	exit 2
fi
TESTS="$(grep -vxF "$(printf '%s\n' "${WIKI[@]}")" <<<"$NAMED")"

# "balance" and "all" run every test, so the time limits count. "balance" shares them out between the games.
KIND=some
GAMES=("$@")
if [ "$#" -eq 0 ]; then
	KIND=balance
	GAMES=($TESTS)
elif [ "$*" = wiki ]; then
	GAMES=("${WIKI[@]}")
elif [ "$(tr ' ,' '\n\n' <<<"$*" | sort)" = "$TESTS" ]; then
	KIND=all
fi

REMOTE_SCRIPT="$(cat <<'REMOTE'
set -euo pipefail
base="$HOME/$1"
id="$2"
kind="$3"
shift 3
out="$base/runs/$id"
mkdir -p "$out" "$base/gradle" "$base/work/mod"
find "$base/runs" -mindepth 1 -maxdepth 1 -mmin +1440 -exec rm -rf {} +
mkdir "$out/new"
tar -xf - -C "$out/new"

docker build -q -t sac-clienttest - >/dev/null <<'DOCKERFILE'
FROM eclipse-temurin:25-jdk
RUN apt-get update && apt-get install -y --no-install-recommends \
	xvfb xauth libgl1 libglx-mesa0 libgl1-mesa-dri libegl1 \
	libxcursor1 libxi6 libxrandr2 libxss1 libxfixes3 libxkbcommon0 \
	&& rm -rf /var/lib/apt/lists/*
DOCKERFILE

# One run at a time: runs share the work folder and the Gradle home, and Gradle's locks don't work between containers.
# The machine also hosts game servers.
exec 9>"$base/lock"
flock -n 9 || { echo "Waiting for another client test run to finish..."; flock 9; }
# With the lock held, any container still running was left behind by a run that lost its connection.
docker ps -aq --filter name=^sac-clienttest- | xargs -r docker rm -f >/dev/null

# The work folder keeps the compiled classes, so Gradle only builds what changed.
rsync -a --checksum --delete --exclude /build --exclude /.gradle "$out/new/mod/" "$base/work/mod/"
rm -rf "$out/new" "$base/work/mod/build/clientgametest"

# Each class's time in the last full run where it passed, as "<class> <seconds>".
times="$base/times"
touch "$times"
if [ "$kind" = balance ]; then
	# The slowest class first, each into the game with the least work so far. One with no time yet counts as the slowest.
	# Five games keep all six cores busy, and use 11.5 GB of the container's 14. Four are no faster.
	mapfile -t games < <(printf '%s\n' "$@" | awk -v times="$times" '
		BEGIN { while ((getline < times) > 0) { time[$1] = $2; if ($2 > slowest) slowest = $2 } }
		{ print ($1 in time ? time[$1] : slowest + 1), $1 }' | sort -k1,1nr -k2 | awk -v games=5 '
		{
			least = 1
			for (game = 2; game <= games; game++) if (work[game] < work[least]) least = game
			work[least] += $1
			tests[least] = tests[least] (tests[least] ? "," : "") $2
		}
		END { for (game = 1; game <= games; game++) if (tests[game]) print tests[game] }')
	set -- "${games[@]}"
fi
echo "To run the same games again: tools/clienttest.sh $*"

# Builds once, then starts the games, side by side in one container. They share cores 2-7, which leaves
# two for the game servers.
# The game asks for an sRGB window, which Xvfb doesn't offer; SDL_OPENGL_FORCE_SRGB_FRAMEBUFFER=skip drops the request.
# There's no graphics card, so Mesa draws on the processor. The games already keep every core busy, so
# LP_NUM_THREADS=0 stops it from starting threads of its own.
code=0
docker run --rm -i --init --name "sac-clienttest-$id" \
	--user "$(id -u):$(id -g)" --cap-drop ALL --security-opt no-new-privileges \
	--cpuset-cpus 2-7 --cpu-shares 256 --memory 14g \
	-e HOME=/tmp -e GRADLE_USER_HOME=/gradle -e ALSOFT_DRIVERS=null -e DISPLAY=:99 \
	-e SDL_OPENGL_FORCE_SRGB_FRAMEBUFFER=skip -e LP_NUM_THREADS=0 \
	-v "$base/gradle:/gradle" -v "$base/work/mod:/mod" -w /mod \
	sac-clienttest timeout -k 10 15m bash -s "$@" <<'CONTAINER' || code=$?
set -euo pipefail
sh ./gradlew --no-daemon -q --console=plain writeClientGametestCommand </dev/null >/tmp/build.log 2>&1 || { cat /tmp/build.log; echo "The build FAILED."; exit 1; }
echo "Built in ${SECONDS}s."
Xvfb "$DISPLAY" -screen 0 1920x1080x24 -nolisten tcp >/dev/null 2>&1 &

# Compiling less and a simple garbage collector save about 15% of the processor time in games this short.
java_options=(-XX:TieredStopAtLevel=1 -XX:+UseParallelGC -Xms2g -Xmx2g -Xmn1400m -XX:-CreateCoredumpOnCrash)

# run_game <name> <tests>. If a game gets stuck, SIGQUIT makes Java log where, and then it's killed.
run_game() {
	local dir="build/clientgametest/$1" start=$SECONDS code=0
	mkdir -p "$dir"
	echo "eula=true" > "$dir/eula.txt"
	# Its own temporary folder: games unpack native libraries there, and Java crashes on one that's still being written.
	mkdir "/tmp/$1"
	(cd "$dir" && exec timeout -s QUIT -k 10 8m java "${java_options[@]}" "-Djava.io.tmpdir=/tmp/$1" "-Dsac.fasttest.only=$2" @/mod/build/clientgametest.args) >"$dir/output.log" 2>&1 </dev/null || code=$?
	if [ "$code" -eq 0 ]; then
		echo "$1 passed in $((SECONDS - start))s: $2"
		return
	fi
	echo "$1 FAILED (exit $code) in $((SECONDS - start))s: $2. From logs/$1/output.log:"
	{ grep -A 12 "Client gametests failed\|exception thrown!\|^\"\(Test\|Render\|Server\) thread\"" "$dir/output.log" || tail -n 30 "$dir/output.log"; } | cut -c1-300 | head -n 40 | sed 's/^/    /' || true
	# A failed test never crashes Java itself, but bad memory in the test machine can.
	if compgen -G "$dir/hs_err_pid*.log" >/dev/null; then
		echo "Java itself crashed in $1 (logs/$1/hs_err_pid*.log). This may be the test machine's hardware:" \
			"run it again, and only look for a bug in the mod if it crashes in the same place."
	fi
	return "$code"
}

started=$SECONDS
games=()
number=0
for tests in "$@"; do
	number=$((number + 1))
	run_game "game$number" "$tests" &
	games+=($!)
done
code=0
for game in "${games[@]}"; do wait "$game" || code=1; done
echo "The games took $((SECONDS - started))s."
echo "$((SECONDS - started))" >build/clientgametest/seconds
# Not the game's own code: a crashed game's is 255, which ssh uses for a lost connection.
exit "$code"
CONTAINER

# describe: reads "<class> <seconds last time> <seconds now>".
describe() { awk '{ print "    " $1 ": " ($2 ? $2 "s last time" : "no earlier time") ", " $3 "s now" }'; }

# Fewer games at once are faster, so only full runs save times and have limits.
if [ "$kind" != some ]; then
	results="$base/work/mod/build/clientgametest"
	{ grep -ho '[A-Za-z0-9_]* passed in [0-9]* s$' "$results"/*/output.log || true; } | awk '{ print $1, $4 }' | sort -k1,1 >"$out/times"
	# The classes that grew the most first.
	changes="$(join -a 2 -e 0 -o 0,1.2,2.2 "$times" "$out/times" | awk '{ print $3 - $2, $0 }' | sort -rn | cut -d ' ' -f 2-)"
	sort -u -k1,1 "$out/times" "$times" >"$times.new"
	mv "$times.new" "$times"
	if [ "$code" -eq 0 ]; then
		if [ "$(wc -l <"$out/times")" -ne "$(tr ' ,' '\n\n' <<<"$*" | wc -l)" ]; then
			echo "Some tests passed without logging their time, so the limits can't be checked."
			code=1
		fi
		run="$(cat "$results/seconds")"
		. <(tr -d '\r' <"$base/work/mod/test-limits.properties" | sed -n 's/^client\.\([a-z]*\)=/\1_limit=/p')
		slow="$(awk -v limit="$class_limit" '$3 > limit' <<<"$changes")"
		if [ -n "$slow" ]; then
			echo "The tests passed, but went over the time limit of ${class_limit}s for one class (mod/test-limits.properties):"
			describe <<<"$slow"
			code=1
		fi
		if ! [ "$run" -le "$run_limit" ]; then
			echo "The tests passed, but took ${run}s, over the limit of ${run_limit}s (mod/test-limits.properties). These classes grew the most:"
			head -n 3 <<<"$changes" | describe
			code=1
		fi
	fi
fi

mkdir -p "$out/screenshots" "$out/logs"
for dir in "$base"/work/mod/build/clientgametest/*/; do
	[ -d "$dir" ] || continue   # the build failed
	name="$(basename "$dir")"
	mkdir -p "$out/logs/$name"
	cp -p "$dir"screenshots/* "$out/screenshots/" 2>/dev/null || true
	cp -pr "$dir"output.log "$dir"crash-reports "$dir"hs_err_pid*.log "$out/logs/$name/" 2>/dev/null || true
done
[ "$code" -ne 0 ] || touch "$out/passed"
exit "$code"
REMOTE
)"

OUT="$REPO/mod/build/clientgametest"

echo "Running the client game tests on the test host (run $RUN)"
code=0
(
	cd "$REPO"
	git ls-files -z --cached --others --exclude-standard mod \
		| while IFS= read -r -d '' file; do [ ! -f "$file" ] || printf '%s\0' "$file"; done \
		| tar --null -T - -cf -
) | ssh -o BatchMode=yes "$HOST" "bash -c $(printf '%q' "$REMOTE_SCRIPT") clienttest $CACHE $RUN $KIND ${GAMES[*]}" || code=$?
if [ "$code" -eq 255 ]; then echo "Couldn't reach the test host, or lost the connection." >&2; exit 255; fi

# Only now, because another run from this checkout may have been copying its results back.
rm -rf "$OUT/screenshots" "$OUT/logs" "$OUT/passed"
mkdir -p "$OUT"
ssh -n -o BatchMode=yes "$HOST" "tar -cf - -C ~/$CACHE/runs/$RUN ." | tar -xf - -C "$OUT" || echo "No results to copy back." >&2
ssh -n -o BatchMode=yes "$HOST" "rm -rf ~/$CACHE/runs/$RUN"

# An ssh that gets killed can exit with 0, so only the test host's own word counts.
if [ "$code" -eq 0 ] && [ ! -f "$OUT/passed" ]; then code=1; fi
if [ "$code" -eq 0 ]; then echo "Client game tests passed."; else echo "Client game tests FAILED (exit $code)." >&2; fi
echo "Screenshots and logs: mod/build/clientgametest"
exit "$code"
