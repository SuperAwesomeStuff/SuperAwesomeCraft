#!/usr/bin/env bash
# games.sh <tests>...
# Builds the mod, then runs each argument's client tests (joined with commas) in a game of its own, side by side on a
# virtual display. Screenshots and logs go to build/clientgametest/game<N>. tools/clienttest.sh and
# .github/workflows/tests.yml use it. It needs Xvfb, Mesa and Java.
set -euo pipefail
cd "$(dirname "$0")/.."
# There's no sound card. The game asks for an sRGB window, which Xvfb doesn't offer, and "skip" drops the request.
export DISPLAY=:99 ALSOFT_DRIVERS=null SDL_OPENGL_FORCE_SRGB_FRAMEBUFFER=skip
sh ./gradlew --no-daemon -q --console=plain writeClientGametestCommand </dev/null >/tmp/build.log 2>&1 || { cat /tmp/build.log; echo "The build FAILED."; exit 1; }
echo "Built in ${SECONDS}s."
Xvfb "$DISPLAY" -screen 0 1920x1080x24 -nolisten tcp >/dev/null 2>&1 &

# Compiling less and a simple garbage collector save about 15% of the processor time in games this short.
java_options=(-XX:TieredStopAtLevel=1 -XX:+UseParallelGC -Xms2g -Xmx2g -Xmn1400m -XX:-CreateCoredumpOnCrash)

# run_game <name> <tests>. If a game gets stuck, SIGQUIT makes Java log where, and then it's killed.
run_game() {
	local dir="build/clientgametest/$1" args="$PWD/build/clientgametest.args" start=$SECONDS code=0
	mkdir -p "$dir"
	echo "eula=true" > "$dir/eula.txt"
	# Its own temporary folder: games unpack native libraries there, and Java crashes on one that's still being written.
	mkdir "/tmp/$1"
	(cd "$dir" && exec timeout -s QUIT -k 10 8m java "${java_options[@]}" "-Djava.io.tmpdir=/tmp/$1" "-Dsac.fasttest.only=$2" "@$args") >"$dir/output.log" 2>&1 </dev/null || code=$?
	if [ "$code" -eq 0 ]; then
		echo "$1 passed in $((SECONDS - start))s: $2"
		return
	fi
	echo "$1 FAILED (exit $code) in $((SECONDS - start))s: $2. From $1's output.log:"
	{ grep -A 12 "Client gametests failed\|exception thrown!\|^\"\(Test\|Render\|Server\) thread\"" "$dir/output.log" || tail -n 30 "$dir/output.log"; } | cut -c1-300 | head -n 40 | sed 's/^/    /' || true
	# A failed test never crashes Java itself, but bad memory in the test machine can.
	if compgen -G "$dir/hs_err_pid*.log" >/dev/null; then
		echo "Java itself crashed in $1 (see its hs_err_pid*.log). This may be the machine's hardware:" \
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
