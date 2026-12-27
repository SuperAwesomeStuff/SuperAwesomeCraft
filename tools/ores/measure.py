#!/usr/bin/env python3
"""Generate real chunks with the Nether's ore veins and without, count the ore, and compare it with mining at home.

  python -I tools/ores/measure.py                          seeds 1 to 8. About 4 minutes
  python -I tools/ores/measure.py --seeds 2 --quick        only print the main counts, about a minute
  python -I tools/ores/measure.py --report                 only write the page again from the last run

It writes tools/ores/measurements.md. The raw counts are in mod/build/oresurvey, one file a run. Each run is a headless
server with a new world, so no game window opens. It runs 3 at once on 3 cores each, at low priority. It needs Python 3.10,
Java 25, and the Minecraft EULA accepted in mod/run/eula.txt, as ./gradlew runServer does.

The counting is done in the game, by mod/src/oresurvey.
"""
import argparse, json, os, re, shutil, statistics, subprocess, sys, time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from veins import FAVOURS as BIOMES, REPO, files, pack

MOD = REPO / "mod"
RUNS = MOD / "build/oresurvey"
PAGE = REPO / "tools/ores/measurements.md"
JOBS, CORES = 3, 3
# The side of each square of chunks, and its corner. The corner keeps it clear of the arena at 0, 0 and of world spawn.
NETHER_CHUNKS, HOME_CHUNKS, CORNER = 51, 34, 60
# The Nether with our veins, the Nether without them, and the Overworld.
WORLDS = ["veins", "vanilla", "home"]
ORES = ["diamond", "iron", "redstone", "copper", "lapis", "coal", "gold"]
# How deep people mine for each ore.
HOME_HEIGHT = {"diamond": "-59", "redstone": "-59", "gold": "-16", "lapis": "0", "iron": "16", "copper": "45", "coal": "45"}
SIGHT = "32"

# Assumptions behind the estimates per hour. Seconds to break a block come from vanilla's formula, plus its quarter of a second
# between blocks.
PICKS = {"an iron pickaxe": 6, "a diamond pickaxe with Efficiency V": 34}
TROUBLE_AT_HOME = 1.2   # torches, lava and gravel, on top of the digging
NETHER_SPEED = 2        # blocks a second in a straight line, with bridges, climbs and fights. Walking is 4.3
TO_A_VEIN = 30          # seconds to get to a vein once it's seen


def java():
    """Java 25: JAVA_HOME, or the newest one Windows has installed."""
    home = os.environ.get("SAC_JAVA") or next(iter(sorted(Path("C:/Program Files/Eclipse Adoptium").glob("jdk-25*"), reverse=True)), None) or os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin/java") if home else "java"


def survey(job):
    name, seed = job
    run = RUNS / f"{name}-{seed}"
    shutil.rmtree(run, ignore_errors=True)
    run.mkdir(parents=True)
    (run / "eula.txt").write_text("eula=true\n")
    port = 25600 + WORLDS.index(name) * 100 + seed
    (run / "server.properties").write_text(f"level-seed={seed}\nserver-ip=127.0.0.1\nserver-port={port}\nmax-tick-time=-1\n")
    if name != "home":
        pack(run / "world/datapacks/veins", vanilla=name == "vanilla")
    out = run / "out.json"
    command = [java(), "-Xmx3g", f"-XX:ActiveProcessorCount={CORES}", f"-Dsac.survey.out={out}", f"-Dsac.survey.at={CORNER}",
               f"-Dsac.survey.dimension={'overworld' if name == 'home' else 'nether'}",
               f"-Dsac.survey.chunks={HOME_CHUNKS if name == 'home' else NETHER_CHUNKS}", f"@{MOD / 'build/oresurvey.args'}"]
    low = {"creationflags": subprocess.BELOW_NORMAL_PRIORITY_CLASS} if os.name == "nt" else {"preexec_fn": lambda: os.nice(10)}
    with open(run / "output.log", "w") as log:
        subprocess.run(command, cwd=run, stdout=log, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, timeout=600, **low)
    if not out.exists():
        raise RuntimeError(f"{name} with seed {seed} failed. See {run / 'output.log'}")
    # What the counts were made with, so the page never mixes old and new veins.
    data = json.loads(out.read_text())
    data["made_with"] = files(name == "vanilla") if name != "home" else None
    out.write_text(json.dumps(data))
    shutil.rmtree(run / "world", ignore_errors=True)
    print(f"  {name}, seed {seed}", flush=True)


def load(names, seeds):
    results = {}
    for name in names:
        results[name] = []
        for seed in range(1, seeds + 1):
            out = RUNS / f"{name}-{seed}/out.json"
            if not out.exists():
                sys.exit(f"There's no run for {name} with seed {seed}. Run this without --report.")
            data = json.loads(out.read_text())
            if name != "home" and data["made_with"] != json.loads(json.dumps(files(name == "vanilla"))):
                sys.exit("The veins have changed since they were measured. Run this without --report.")
            results[name].append(data)
    return results


def across(runs, top, bottom):
    """The total over every seed, and how much one seed differs from another (standard deviation, as a share)."""
    pairs = [(top(run), bottom(run)) for run in runs]
    pairs = [(a, b) for a, b in pairs if b > 0]
    total = sum(a for a, _ in pairs) / sum(b for _, b in pairs) if pairs else 0
    each = [a / b for a, b in pairs]
    return total, statistics.stdev(each) / total if len(each) > 1 and total else 0


def veins(run, biome, ore):
    return run["ores"].get(biome, {}).get(ore, [])


def per_chunk(runs, biome, ore, part=0):
    return across(runs, lambda run: sum(vein[part] for vein in veins(run, biome, ore)), lambda run: run["area"].get(biome, 0))


def seen(runs, biome, ore, part=0, sight=SIGHT):
    """Veins (0) or the ore in them (1) that someone finds in 1,000 blocks on foot."""
    total, spread = across(runs, lambda run: run["walks"].get(biome, {}).get(sight, {}).get(ore, [0, 0])[part], lambda run: run["walks"].get(biome, {}).get("walked", 0))
    return total * 1000, spread


def tunnel(runs, ore, height, part=1):
    total, spread = across(runs, lambda run: run["tunnels"][height][ore][part], lambda run: run["tunnels"][height]["length"])
    return total * 1000, spread


def by_height(runs, biomes, ore, low, high):
    """Blocks of an ore in a chunk of these biomes between two heights."""
    return across(runs, lambda run: sum(sum(run["heights"].get(biome, {}).get(ore, [])[max(low - run["bottom"], 0):high - run["bottom"]]) for biome in biomes),
                  lambda run: sum(run["area"].get(biome, 0) for biome in biomes))[0]


def nether_tunnel(runs, biome, ore, height="45"):
    """Blocks of ore in 1,000 blocks of tunnel through one biome."""
    def dug(run):
        return run["biome_tunnels"].get(biome, {}).get(height, {"length": 0, ore: [0, 0]})
    total, spread = across(runs, lambda run: dug(run)[ore][1], lambda run: dug(run)["length"])
    return total * 1000, spread


def breaking(speed, hardness):
    """Seconds to mine one block and start on the next."""
    share = speed / hardness / 30
    return 0 if share >= 1 else -(-1 // share) / 20 + 0.25


def tunnel_hour(ore_per_1000, speed, rock):
    """rock is how hard the stone is. Ore is 1.5 harder, in stone and in deepslate."""
    seconds = (2000 * breaking(speed, rock) + ore_per_1000 * breaking(speed, rock + 1.5)) * TROUBLE_AT_HOME
    return ore_per_1000 * 3600 / seconds


def nether_hour(runs, biome, ore, speed, walk=NETHER_SPEED):
    count, blocks = seen(runs, biome, ore)[0], seen(runs, biome, ore, 1)[0]
    return blocks * 3600 / (1000 / walk + count * TO_A_VEIN + blocks * breaking(speed, 3))


def table(head, rows):
    return "\n".join(["| " + " | ".join(head) + " |", "| " + " | ".join("---" for _ in head) + " |", *("| " + " | ".join(map(str, row)) + " |" for row in rows)])


def number(value):
    return f"{value:,.0f}" if value >= 10 else f"{value:.1f}" if value >= 1 else f"{value:.2f}"


def title(biome):
    return biome.replace("_", " ").capitalize()


def showing(runs, ores):
    """The share of veins that have a block you could see, and the share of all their blocks you could see."""
    found = [vein for run in runs for biome in run["ores"].values() for ore in ores for vein in biome.get(ore, [])]
    return f"{sum(vein[1] > 0 for vein in found) / len(found):.0%}", f"{sum(vein[1] for vein in found) / sum(vein[0] for vein in found):.0%}"


def height_table(runs, columns, bands):
    rows = [[f"{low} to {low + 15}", *(number(by_height(runs, biomes, ore, low, low + 16)) for ore, biomes, _ in columns)] for low in bands]
    return table(["Height", *(name for _, _, name in columns)], rows)


def report(results, seeds):
    home, nether, vanilla = results["home"], results["veins"], results["vanilla"]
    area = {biome: sum(run["area"].get(biome, 0) for run in nether) for biome in BIOMES}
    chunks = sum(run["chunks"] for run in nether)
    six = [ore for ore in ORES if ore != "gold"]
    # Every favoured ore with its biome. Gold is left out, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.
    best = [(biome, ore) for biome in BIOMES for ore in BIOMES[biome] if ore != "gold"]
    out = [f"""# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The veins are in `veins.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how they work.

**The sample:** {seeds} seeds, with {chunks:,} Nether chunks and {sum(run['chunks'] for run in home):,} in the Overworld. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about {1 / seeds ** 0.5:.0%} as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).

## How far you walk between veins

Counted along {sum(walk['walked'] for run in nether for walk in run['walks'].values()):,} blocks of simulated walks. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within {SIGHT} blocks. These are the ores the biome favours, except gold, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.
"""]
    rows = []
    for biome in BIOMES:
        for ore in BIOMES[biome]:
            if ore != "gold":
                count, spread = seen(nether, biome, ore)
                rows.append([title(biome), ore.capitalize(), f"{1000 / count:,.0f} ±{spread:.0%}"])
        rows.append([title(biome), "Any of the six", f"{1000 / sum(seen(nether, biome, ore)[0] for ore in six):,.0f}"])
    out.append(table(["Biome", "Ore", "Blocks between veins"], rows))
    deltas = [f"{1000 / seen(nether, 'basalt_deltas', 'diamond', 0, sight)[0]:,.0f} if they notice one from {sight} blocks" for sight in ("24", "48")]
    out.append(f"\nHow far they can see changes it a lot. For Diamonds in the deltas it's {' and '.join(deltas)}.")

    out.append("\n## How hard veins are to reach\n")
    out.append("The distance from someone's eyes to the nearest showing block of a vein, when they stand on ground they can walk around on. Ledges and islands under 200 blocks don't count, and lava isn't ground. They can mine up to 4.5 blocks away.\n")
    rows = []
    for name, ores in (("Any of the six", six), ("Diamond", ["diamond"])):
        far = [distance for run in nether for ore in ores for distance in run["from_ground"].get(ore, [])]
        rows.append([name, *(f"{sum(low < distance <= high for distance in far) / len(far):.0%}" for low, high in ((-1, 4.5), (4.5, 12), (12, 99)))])
    out.append(table(["Veins", "Mined from the ground", "Up to 12 blocks away", "Further"], rows))

    out.append("\n## What you find in 1,000 blocks\n")
    out.append("Walking takes all of every vein you see. A tunnel is 1 wide and 2 high, and takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.\n")
    rows = []
    for biome, ore in best:
        there, there_spread = tunnel(home, ore, HOME_HEIGHT[ore])
        here, here_spread = seen(nether, biome, ore, 1)
        dug, dug_spread = nether_tunnel(nether, biome, ore)
        rows.append([f"{ore.capitalize()}, {title(biome).lower()}", f"{number(there)} ±{there_spread:.0%} (y {HOME_HEIGHT[ore]})", f"{number(here)} ±{here_spread:.0%}", f"{number(dug)} ±{dug_spread:.0%}"])
    out.append(table(["Ore", "Tunnel at home", "Walk in the Nether", "Tunnel in the Nether (y 45)"], rows))

    out.append("\n## Ore in a chunk\n")
    out.append("All of it, and in brackets the part open to the air.\n")
    rows = []
    for ore in [*ORES, "quartz", "debris"]:
        row = [ore.capitalize() if ore != "debris" else "Ancient Debris"]
        for runs, biome in [(home, "overworld"), *((nether, biome) for biome in BIOMES)]:
            total, visible = per_chunk(runs, biome, ore)[0], per_chunk(runs, biome, ore, 1)[0]
            row.append(f"{number(total)} ({number(visible)})" if total else "")
        rows.append(row)
    out.append(table(["Ore", "Overworld", *map(title, BIOMES)], rows))

    out.append("\n**Veins.** How many a chunk has, and the average blocks in one:\n")
    rows = []
    for biome, ore in best:
        row = [f"{ore.capitalize()}, {title(biome).lower()}"]
        for runs, where in ((home, "overworld"), (nether, biome)):
            count = across(runs, lambda run: len(veins(run, where, ore)), lambda run: run["area"].get(where, 0))[0]
            row.append(f"{count:.2f} of {statistics.mean(vein[0] for run in runs for vein in veins(run, where, ore)):.0f}")
        rows.append(row)
    out.append(table(["Ore", "Overworld", "Nether"], rows))

    out.append("\n**Showing or hidden.** How many veins have a block open to the air, and how much of all their ore is:\n")
    out.append(table(["", "Veins that show", "Ore that shows"], [
        ["Our six in the Nether", *showing(nether, six)], ["The same six at home", *showing(home, six)], ["Diamonds at home", *showing(home, ["diamond"])],
        ["Nether Quartz Ore", *showing(vanilla, ["quartz"])], ["Vanilla's Nether Gold Ore", *showing(vanilla, ["gold"])], ["Ancient Debris", *showing(vanilla, ["debris"])]]))

    out.append("\n## By height\n")
    out.append("Blocks of ore in a chunk for every 16 blocks of height. **At home** each ore has its own depth. This sample has hardly any mountains, where vanilla puts more Iron and Coal higher up:\n")
    out.append(height_table(home, [(ore, ["overworld"], ore.capitalize()) for ore in ORES], range(128, -65, -16)))
    bands = range(112, -1, -16)
    out.append("\n**In the biomes that favour them,** most ore is at the heights people walk at, because the extra veins are on surfaces near the ground:\n")
    out.append(height_table(nether, [(ore, [biome], f"{ore.capitalize()}, {title(biome).lower()}") for biome, ores in BIOMES.items() for ore in ores], bands))
    out.append("\n**In all the other biomes** the same ores are spread evenly from y 10 to 117, as vanilla's quartz and gold are. There's more where there's more rock:\n")
    out.append(height_table(nether, [(ore, [biome for biome in BIOMES if ore not in BIOMES[biome]], ore.capitalize()) for ore in ORES], bands))
    out.append("\n**Vanilla's own,** over the whole Nether:\n")
    out.append(height_table(nether, [("quartz", list(BIOMES), "Quartz"), ("debris", list(BIOMES), "Ancient Debris")], bands))

    out.append("\n## Vanilla's ores stay the same\n")
    out.append("Blocks in a chunk over the whole Nether, with and without our veins. The nether wastes get more gold on purpose.\n")
    rows = []
    for name, ore, where in (("Ancient Debris", "debris", list(BIOMES)), ("Quartz", "quartz", list(BIOMES)), ("Gold outside the wastes", "gold", [b for b in BIOMES if b != "nether_wastes"]), ("Gold in the wastes", "gold", ["nether_wastes"])):
        row = [name]
        for runs in (vanilla, nether):
            total, spread = across(runs, lambda run: sum(vein[0] for biome in where for vein in veins(run, biome, ore)), lambda run: sum(run["area"].get(biome, 0) for biome in where))
            row.append(f"{total:.2f} ±{spread:.0%}")
        rows.append(row)
    out.append(table(["Ore", "Vanilla", "With our veins"], rows))
    out.append(f"\n**Blocks of our ore inside structures:** {sum(run['in_structures'] for run in nether)}, over all {chunks:,} chunks.")

    out.append("\n## Estimates\n")
    out.append(f"""These are guesses about people, built on the counts above.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add {TROUBLE_AT_HOME - 1:.0%} to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover {NETHER_SPEED} blocks a second with every bridge, climb and fight included, and each vein takes {TO_A_VEIN} seconds to get to. The range is for 1 to 3 blocks a second.
- **Tunnelling the Nether** is counted with netherrack [as hard as stone](../../docs/season-1/nether.md#netherrack). It has the same extra 20% as at home.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.
""")
    rows = []
    for ore, biome, rock in (("diamond", "basalt_deltas", 3), ("iron", "crimson_forest", 1.5)):
        there = tunnel(home, ore, HOME_HEIGHT[ore])[0]
        for pick, speed in PICKS.items():
            rows.append([f"{ore.capitalize()}, with {pick}", number(tunnel_hour(there, speed, rock)), "{} ({} to {})".format(*(number(nether_hour(nether, biome, ore, speed, walk)) for walk in (NETHER_SPEED, 1, 3))), number(tunnel_hour(nether_tunnel(nether, biome, ore)[0], speed, 1.5))])
    out.append(table(["Ore blocks an hour", "At home", "Exploring the Nether", "Tunnelling the Nether"], rows))
    out.append(f"\nThe basalt deltas are {area['basalt_deltas'] / sum(area.values()):.0%} of the Nether in this sample, and finding them takes time that isn't counted here.")
    PAGE.write_text("\n".join(out) + "\n", encoding="utf-8", newline="\n")
    print(f"Wrote {PAGE.relative_to(REPO)}")


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--seeds", type=int, default=8)
    options.add_argument("--quick", action="store_true", help="measure only the veins and print the main counts, without writing the page")
    options.add_argument("--report", action="store_true")
    options = options.parse_args()
    names = ["veins"] if options.quick else WORLDS
    if not options.report:
        eula = MOD / "run/eula.txt"
        if not eula.exists() or "eula=true" not in eula.read_text():
            sys.exit("Read https://aka.ms/MinecraftEULA, then write eula=true in mod/run/eula.txt to let this start servers.")
        subprocess.run([str(MOD / ("gradlew.bat" if os.name == "nt" else "gradlew")), "-q", "writeOreSurveyCommand"], cwd=MOD, check=True, stderr=subprocess.DEVNULL)
        jobs = [(name, seed) for seed in range(1, options.seeds + 1) for name in names]
        start = time.time()
        print(f"{len(jobs)} runs, {JOBS} at a time")
        with ThreadPoolExecutor(JOBS) as pool:
            list(pool.map(survey, jobs))
        print(f"Done in {time.time() - start:.0f} s")
    results = load(names, options.seeds)
    if options.quick:
        for biome in BIOMES:
            print(title(biome), {ore: f"{per_chunk(results["veins"], biome, ore)[0]:.2f} a chunk, {seen(results["veins"], biome, ore)[0]:.1f} veins in 1,000 blocks" for ore in BIOMES[biome]})
    else:
        report(results, options.seeds)


if __name__ == "__main__":
    main()
