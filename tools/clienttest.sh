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
# There is no default, and nothing on GitHub can start a run here. Pull requests run the same tests on GitHub's own
# machines instead (.github/workflows/tests.yml). Without a host, use those, or run ./gradlew runClientGametest in mod/.
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
HOST="$(git -C "$REPO" config sac.testHost || true)"
if [ -z "$HOST" ]; then
	sed -n '2,18p' "$0" | sed 's/^# \{0,1\}//' >&2
	exit 2
fi

RUN="$(date +%Y%m%d-%H%M%S)-$$"
CACHE=.cache/sac-clienttest   # relative to the remote home folder

TESTS="$(bash "$REPO/mod/clienttest/list.sh")"

# "balance" and "all" run every test, so the time limits count. "balance" shares them out between the games.
KIND=some
GAMES=("$@")
if [ "$#" -eq 0 ]; then
	KIND=balance
	GAMES=($TESTS)
elif [ "$*" = wiki ]; then
	GAMES=($(bash "$REPO/mod/clienttest/list.sh" wiki))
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

# Each class's time in the last full run that passed, as "<class> <seconds>".
times="$base/times"
touch "$times"
classes="$(tr ',' ' ' <<<"$*")"
if [ "$kind" = balance ]; then
	# Five games keep all six cores busy, and use 11.5 GB of the container's 14. Four are no faster.
	shared="$(bash "$base/work/mod/clienttest/share.sh" "$times" 5 "$@")"
	mapfile -t games <<<"$shared"
	set -- "${games[@]}"
fi
echo "To run the same games again: tools/clienttest.sh $*"

# Builds once, then starts the games, side by side in one container. They share cores 2-7, which leaves
# two for the game servers.
# There's no graphics card, so Mesa draws on the processor. The games already keep every core busy, so
# LP_NUM_THREADS=0 stops it from starting threads of its own.
code=0
docker run --rm -i --init --name "sac-clienttest-$id" \
	--user "$(id -u):$(id -g)" --cap-drop ALL --security-opt no-new-privileges \
	--cpuset-cpus 2-7 --cpu-shares 256 --memory 14g \
	-e HOME=/tmp -e GRADLE_USER_HOME=/gradle -e LP_NUM_THREADS=0 \
	-v "$base/gradle:/gradle" -v "$base/work/mod:/mod" -w /mod \
	sac-clienttest timeout -k 10 15m bash clienttest/games.sh "$@" </dev/null || code=$?

# Fewer games at once are faster, so only full runs save times and have limits.
if [ "$kind" != some ] && [ "$code" -eq 0 ]; then
	bash "$base/work/mod/clienttest/check.sh" client "$times" "$base/work/mod/build/clientgametest" $classes || code=1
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
