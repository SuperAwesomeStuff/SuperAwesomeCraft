#!/usr/bin/env bash
# Run the client game tests on another machine over ssh, so no game window opens on this one.
#
#   tools/clienttest.sh
#
# Copies mod/ as it is now, uncommitted changes included, runs `./gradlew runClientGametest` there in containers
# with a virtual display, and copies screenshots and logs back to mod/build/clientgametest. Fails if any test fails.
#
# Set the machine once per clone. It needs Docker, and your ssh key on it:
#   git config sac.testHost <user@host>
# There is no default, and nothing on GitHub can start a run. Without a host, run ./gradlew runClientGametest in mod/.
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
HOST="$(git -C "$REPO" config sac.testHost || true)"
if [ -z "$HOST" ]; then
	sed -n '2,11p' "$0" | sed 's/^# \{0,1\}//' >&2
	exit 2
fi

RUN="$(date +%Y%m%d-%H%M%S)-$$"
RUNS=.cache/sac-clienttest/runs   # relative to the remote home folder

REMOTE_SCRIPT="$(cat <<'REMOTE'
set -euo pipefail
base="$HOME/.cache/sac-clienttest"
id="$1"
run="$base/runs/$id"
mkdir -p "$run"
find "$base/runs" -mindepth 1 -maxdepth 1 -mmin +1440 -exec rm -rf {} +
tar -xf - -C "$run"

docker build -q -t sac-clienttest - >/dev/null <<'DOCKERFILE'
FROM eclipse-temurin:25-jdk
RUN apt-get update && apt-get install -y --no-install-recommends \
	xvfb xauth libgl1 libglx-mesa0 libgl1-mesa-dri libegl1 \
	libxcursor1 libxi6 libxrandr2 libxss1 libxfixes3 libxkbcommon0 \
	&& rm -rf /var/lib/apt/lists/*
DOCKERFILE

# run_group <name> <pattern> match|nomatch: runs the client tests whose names do or don't contain the pattern, in
# its own copy of the mod. Each group has its own Gradle home, because Gradle's locks don't work between containers.
# Both share cores 2-7, which leaves two for the game servers.
# The game asks for an sRGB window, which Xvfb doesn't offer; SDL_OPENGL_FORCE_SRGB_FRAMEBUFFER=skip drops the request.
run_group() {
	local name="$1" dir="$run/$1"
	shift
	mkdir -p "$dir" "$base/gradle-$name"
	cp -r "$run/mod" "$dir/mod"
	python3 - "$dir/mod/src/main/resources/fabric.mod.json" "$@" <<'PYTHON'
import json, sys
path, pattern, keep = sys.argv[1], sys.argv[2], sys.argv[3] == "match"
mod = json.load(open(path, encoding="utf-8"))
tests = [t for t in mod["entrypoints"]["fabric-client-gametest"] if (pattern in t) == keep]
if not tests:
	sys.exit(f"No client tests in this group ({sys.argv[3]} {pattern}); update the groups in tools/clienttest.sh.")
mod["entrypoints"]["fabric-client-gametest"] = tests
json.dump(mod, open(path, "w"))
print("Client tests:", ", ".join(t.rsplit(".", 1)[-1] for t in tests), flush=True)
PYTHON
	docker run --rm --init --name "sac-clienttest-$id-$name" \
		--user "$(id -u):$(id -g)" --cap-drop ALL --security-opt no-new-privileges \
		--cpuset-cpus 2-7 --cpu-shares 256 --memory 8g \
		-e HOME=/tmp -e GRADLE_USER_HOME=/gradle -e ALSOFT_DRIVERS=null \
		-e SDL_OPENGL_FORCE_SRGB_FRAMEBUFFER=skip \
		-v "$base/gradle-$name:/gradle" -v "$dir/mod:/mod" -w /mod \
		sac-clienttest \
		timeout -k 30 20m xvfb-run -a -s "-screen 0 1920x1080x24" sh ./gradlew --no-daemon runClientGametest </dev/null
}

collect() {
	local from="$run/$1/mod/build/clientgametest"
	mkdir -p "$run/out/screenshots" "$run/out/logs/$1"
	cp -p "$from"/screenshots/* "$run/out/screenshots/" 2>/dev/null || true
	cp -pr "$from"/logs/. "$from"/crash-reports "$run/out/logs/$1/" 2>/dev/null || true
	# A failed test never crashes Java itself, but bad memory in the test machine can.
	local crash
	while IFS= read -r crash; do
		cp -p "$crash" "$run/out/logs/$1/"
		echo "Java itself crashed in the $1 group (logs/$1/$(basename "$crash")). This may be the test machine's hardware:" \
			"run it again, and only look for a bug in the mod if it crashes in the same place."
	done < <(find "$run/$1/mod" -name 'hs_err_pid*.log')
}

# One run at a time: the machine also hosts game servers.
exec 9>"$base/lock"
flock -n 9 || { echo "Waiting for another client test run to finish..."; flock 9; }

# The graves test takes about as long as all the others together, so it runs beside them.
# Not `run_group | sed &`: wait could then return sed's exit code and hide a failure.
run_group graves GraveClientTest match > >(sed -u 's/^/[graves] /') 2>&1 &
graves=$!
run_group others GraveClientTest nomatch > >(sed -u 's/^/[others] /') 2>&1 &
others=$!
code=0
wait "$graves" || { code=$?; echo "The graves group FAILED (exit $code)."; }
wait "$others" || { code=$?; echo "The others group FAILED (exit $code)."; }
collect graves
collect others
exit "$code"
REMOTE
)"

echo "Running the client game tests on the test host (run $RUN)"
code=0
(
	cd "$REPO"
	git ls-files -z --cached --others --exclude-standard mod \
		| while IFS= read -r -d '' file; do [ ! -f "$file" ] || printf '%s\0' "$file"; done \
		| tar --null -T - -cf -
) | ssh -o BatchMode=yes "$HOST" "bash -c $(printf '%q' "$REMOTE_SCRIPT") clienttest $RUN" || code=$?
if [ "$code" -eq 255 ]; then echo "Couldn't reach the test host, or lost the connection." >&2; exit 255; fi

OUT="$REPO/mod/build/clientgametest"
rm -rf "$OUT/screenshots" "$OUT/logs"
mkdir -p "$OUT"
ssh -n -o BatchMode=yes "$HOST" "tar -cf - -C ~/$RUNS/$RUN/out ." | tar -xf - -C "$OUT" || echo "No results to copy back." >&2
ssh -n -o BatchMode=yes "$HOST" "rm -rf ~/$RUNS/$RUN"

if [ "$code" -eq 0 ]; then echo "Client game tests passed."; else echo "Client game tests FAILED (exit $code)." >&2; fi
echo "Screenshots and logs: mod/build/clientgametest"
exit "$code"
