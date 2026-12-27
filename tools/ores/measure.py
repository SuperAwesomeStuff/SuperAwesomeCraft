#!/usr/bin/env python3
"""Generate real chunks with each candidate from candidates.py, count the ore, and compare it with mining at home.

  python -I tools/ores/measure.py                          every candidate, seeds 1 to 8. About 8 minutes
  python -I tools/ores/measure.py --seeds 2 --only even    a quick look, about a minute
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
from candidates import BIOMES, BLOCKS, CANDIDATES, CHUNKS_PER_VEIN, REPO, files, pack

MOD = REPO / "mod"
RUNS = MOD / "build/oresurvey"
PAGE = REPO / "tools/ores/measurements.md"
JOBS, CORES = 3, 3
# The side of each square of chunks, and its corner. The corner keeps it clear of the arena at 0, 0 and of world spawn.
NETHER_CHUNKS, HOME_CHUNKS, CORNER = 51, 34, 60
NAMES = [name for name in CANDIDATES if name != "vanilla"]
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
    port = 25610 + list(CANDIDATES).index(name) * 100 + seed if name != "home" else 25600 + seed
    (run / "server.properties").write_text(f"level-seed={seed}\nserver-ip=127.0.0.1\nserver-port={port}\nmax-tick-time=-1\n")
    if name != "home":
        pack(name, run / "world/datapacks/veins")
    out = run / "out.json"
    command = [java(), "-Xmx3g", f"-XX:ActiveProcessorCount={CORES}", f"-Dsac.survey.out={out}", f"-Dsac.survey.at={CORNER}",
               f"-Dsac.survey.dimension={'overworld' if name == 'home' else 'nether'}",
               f"-Dsac.survey.chunks={HOME_CHUNKS if name == 'home' else NETHER_CHUNKS}", f"@{MOD / 'build/oresurvey.args'}"]
    low = {"creationflags": subprocess.BELOW_NORMAL_PRIORITY_CLASS} if os.name == "nt" else {"preexec_fn": lambda: os.nice(10)}
    with open(run / "output.log", "w") as log:
        subprocess.run(command, cwd=run, stdout=log, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, timeout=600, **low)
    if not out.exists():
        raise RuntimeError(f"{name} with seed {seed} failed. See {run / 'output.log'}")
    # What the counts were made with, so the page never mixes old and new candidates.
    data = json.loads(out.read_text())
    data["made_with"] = files(name) if name != "home" else None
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
            if name != "home" and data["made_with"] != json.loads(json.dumps(files(name))):
                sys.exit(f"{name} has changed since it was measured. Run this without --report.")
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


def by_height(runs, biome, ore, low, high):
    """Blocks of an ore in a chunk between two heights."""
    return across(runs, lambda run: sum(run["heights"].get(biome, {}).get(ore, [])[max(low - run["bottom"], 0):high - run["bottom"]]), lambda run: run["area"].get(biome, 0))[0]


def breaking(speed, hardness):
    """Seconds to mine one block and start on the next."""
    share = speed / hardness / 30
    return 0 if share >= 1 else -(-1 // share) / 20 + 0.25


def home_hour(ore_per_1000, speed, rock):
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


def ours(biome):
    """What a biome favours: every ore that's picked at least a quarter of the time."""
    weights = BIOMES[biome]
    return [ore for ore, weight in weights.items() if weight / sum(weights.values()) >= 0.25]


def height_table(runs, columns, bands):
    rows = [[f"{low} to {low + 15}", *(number(by_height(runs, biome, ore, low, low + 16)) for ore, biome, _ in columns)] for low in bands]
    return table(["Height", *(name for _, _, name in columns)], rows)


def nether_heights(results):
    best = [(ore, next(biome for biome in BIOMES if ore in ours(biome))) for ore in ORES if ore != "gold"]
    rows = []
    for low in range(112, 15, -16):
        opened = sum(sum(run["heights"][biome]["open"][low:low + 16]) for run in results["even"] for biome in run["heights"])
        row = [f"{low} to {low + 15}", f"{opened / sum(run['chunks'] for run in results['even']) / 4096:.0%}"]
        for ore, biome in best:
            row.append(" / ".join(number(by_height(results[name], biome, ore, low, low + 16)) for name in NAMES))
        rows.append(row)
    return table(["Height", "Open", *(f"{ore.capitalize()}, {title(biome).lower()}" for ore, biome in best)], rows) + f"\n\nEach cell is {' / '.join(NAMES)}."


def report(results, seeds):
    home = results["home"]
    chunks = {name: sum(run["chunks"] for run in runs) for name, runs in results.items()}
    area = {biome: sum(run["area"].get(biome, 0) for run in results["even"]) for biome in BIOMES}
    everywhere = sum(area.values())
    deltas = "basalt_deltas"
    out = [f"""# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The candidates are in `candidates.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how the veins work. Which heights to use is [still open](../../docs/design-map.md#the-nether).

**The sample:** {seeds} seeds. Each candidate has {chunks['even']:,} Nether chunks, and the Overworld has {chunks['home']:,}. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about {1 / seeds ** 0.5:.0%} as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).
""",
           f"""## By height

**The candidates** all have one vein in {CHUNKS_PER_VEIN} chunks and the same sizes: {", ".join(f"{low} to {high} {ore.capitalize()}" for ore, (low, high) in BLOCKS.items())}. They differ in where the ores are.

- **Even:** any ore at any height above the lava sea.
- **Deep:** Diamonds and Redstone are low, by the lava. The rest are at any height.
- **Layered:** as at home. Diamonds and Redstone are low, by the lava. Lapis and Iron are in the middle, and Copper and Coal are high.
- **Reversed:** Diamonds and Redstone are high, on the ceiling. Copper and Coal are low.

**At home,** blocks of ore in a chunk for every 16 blocks of height. This sample has hardly any mountains, where vanilla puts more Iron and Coal higher up:
""",
           height_table(home, [(ore, "overworld", ore.capitalize()) for ore in ORES], range(128, -65, -16)),
           "\n**In the Nether,** blocks of ore in a chunk of a biome that favours it. The first column is how much of the height is open air, over every biome.\n",
           nether_heights(results),
           "\n## How far you walk between veins\n",
           f"Counted along {sum(run['walks'][b]['walked'] for run in results['even'] for b in run['walks']):,} blocks of simulated walks for each candidate. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within {SIGHT} blocks. These are the ores the biome favours.\n"]
    rows = []
    for biome in BIOMES:
        for ore in ours(biome):
            if ore == "gold":
                continue
            row = [title(biome), ore.capitalize()]
            for name in NAMES:
                count, spread = seen(results[name], biome, ore)
                row.append(f"{1000 / count:,.0f} blocks ±{spread:.0%}" if count else "none seen")
            rows.append(row)
        rows.append([title(biome), "Any of the six", *(f"{1000 / sum(seen(results[name], biome, ore)[0] for ore in ORES if ore != 'gold'):,.0f} blocks" for name in NAMES)])
    out.append(table(["Biome", "Ore", *(name.capitalize() for name in NAMES)], rows))
    out.append("\nGold isn't in this table, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.")

    out.append("\n## What you find in 1,000 blocks\n")
    out.append("Walking in the Nether, against a tunnel 1 wide and 2 high at home that takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.\n")
    rows = []
    for biome in BIOMES:
        for ore in ours(biome):
            if ore == "gold":
                continue
            there, spread = tunnel(home, ore, HOME_HEIGHT[ore])
            rows.append([f"{ore.capitalize()}, {title(biome).lower()}", f"{number(there)} ±{spread:.0%} (y {HOME_HEIGHT[ore]})",
                         *("{} ±{:.0%}".format(number(value), spread) for value, spread in (seen(results[name], biome, ore, 1) for name in NAMES))])
    out.append(table(["Ore", "Tunnel at home", *(name.capitalize() for name in NAMES)], rows))

    out.append("\n**Tunnelling in the Nether finds far less.** Blocks of ore of all six kinds in 1,000 blocks of tunnel, over every biome:\n")
    rows = []
    for height in ("15", "45", "70"):
        rows.append([f"y {height}", *(number(sum(tunnel(results[name], ore, height)[0] for ore in ORES if ore != "gold")) for name in NAMES)])
    out.append(table(["Height", *(name.capitalize() for name in NAMES)], rows))

    out.append("\n## Ore in a chunk\n")
    out.append("All of it, and in brackets the part open to the air. The Nether's columns are the even candidate.\n")
    biomes = list(BIOMES)
    rows = []
    for ore in [*ORES, "quartz", "debris"]:
        row = [ore.capitalize() if ore != "debris" else "Ancient Debris"]
        for runs, biome in [(home, "overworld"), *((results["even"], biome) for biome in biomes)]:
            total, visible = per_chunk(runs, biome, ore)[0], per_chunk(runs, biome, ore, 1)[0]
            row.append(f"{number(total)} ({number(visible)})" if total else "")
        rows.append(row)
    out.append(table(["Ore", "Overworld", *map(title, biomes)], rows))

    out.append("\n**Veins.** How many a chunk has, and the average blocks in one:\n")
    rows = []
    for ore in ORES:
        if ore == "gold":
            continue
        best = next(biome for biome in BIOMES if ore in ours(biome))
        row = [f"{ore.capitalize()}, {title(best).lower()}"]
        for runs, biome in [(home, "overworld"), *((results[name], best) for name in NAMES)]:
            count = across(runs, lambda run: len(veins(run, biome, ore)), lambda run: run["area"].get(biome, 0))[0]
            sizes = [vein[0] for run in runs for vein in veins(run, biome, ore)]
            row.append(f"{count:.2f} of {statistics.mean(sizes):.0f}" if sizes else "none")
        rows.append(row)
    out.append(table(["Ore", "Overworld", *(name.capitalize() for name in NAMES)], rows))

    if "vanilla" in results:
        out.append("\n## Vanilla's ores stay the same\n")
        out.append("Blocks in a chunk over the whole Nether, with and without our veins. Gold leaves out the nether wastes, which get more on purpose.\n")
        rows = []
        for ore in ("debris", "quartz", "gold"):
            row = ["Ancient Debris" if ore == "debris" else ore.capitalize()]
            for name in ["vanilla", *NAMES]:
                where = [biome for biome in BIOMES if ore != "gold" or biome != "nether_wastes"]
                total, spread = across(results[name], lambda run: sum(vein[0] for biome in where for vein in veins(run, biome, ore)), lambda run: sum(run["area"].get(biome, 0) for biome in where))
                row.append(f"{total:.2f} ±{spread:.0%}")
            rows.append(row)
        wastes = ["Gold in the wastes", *(f"{per_chunk(results[name], 'nether_wastes', 'gold')[0]:.1f}" for name in ["vanilla", *NAMES])]
        out.append(table(["Ore", "Vanilla", *(name.capitalize() for name in NAMES)], [*rows, wastes]))

    inside = sum(run["in_structures"] for name in NAMES for run in results[name])
    out.append(f"\n**Blocks of our ore inside structures:** {inside}, over all {sum(chunks[name] for name in NAMES):,} chunks.")

    out.append("\n## Estimates\n")
    out.append(f"""These are guesses about people built on the counts above, so trust the comparison between candidates more than the numbers.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add {TROUBLE_AT_HOME - 1:.0%} to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover {NETHER_SPEED} blocks a second with every bridge, climb and fight included, and each vein takes {TO_A_VEIN} seconds to get to. The range is for 1 to 3 blocks a second.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.
""")
    rows = []
    for ore, biome, rock in (("diamond", deltas, 3), ("iron", "crimson_forest", 1.5)):
        there = tunnel(home, ore, HOME_HEIGHT[ore])[0]
        for pick, speed in PICKS.items():
            rows.append([f"{ore.capitalize()}, with {pick}", number(home_hour(there, speed, rock)), *("{} ({} to {})".format(*(number(nether_hour(results[name], biome, ore, speed, walk)) for walk in (NETHER_SPEED, 1, 3))) for name in NAMES)])
    out.append(table(["Ore blocks an hour", "At home", *(name.capitalize() for name in NAMES)], rows))
    out.append(f"\nThe basalt deltas are {area[deltas] / everywhere:.0%} of the Nether in this sample, and finding them takes time that isn't counted here.")
    out.append("\n**How the range of sight changes it.** Blocks between Diamond veins in the deltas, if you notice a vein from further away or only from close by:\n")
    out.append(table(["Sight", *(name.capitalize() for name in NAMES)],
                     [[f"{sight} blocks", *(f"{1000 / count:,.0f}" if count else "none" for count in (seen(results[name], deltas, "diamond", 0, sight)[0] for name in NAMES))] for sight in ("24", "32", "48")]))
    PAGE.write_text("\n".join(out) + "\n", encoding="utf-8", newline="\n")
    print(f"Wrote {PAGE.relative_to(REPO)}")


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--seeds", type=int, default=8)
    options.add_argument("--only", choices=list(CANDIDATES), help="measure one candidate and print its counts, without writing the page")
    options.add_argument("--report", action="store_true")
    options = options.parse_args()
    names = [options.only, "home"] if options.only else [*CANDIDATES, "home"]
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
    if options.only:
        for biome in BIOMES:
            print(title(biome), {ore: f"{per_chunk(results[options.only], biome, ore)[0]:.2f} a chunk, {seen(results[options.only], biome, ore)[0]:.1f} veins in 1,000 blocks" for ore in ours(biome)})
    else:
        report(results, options.seeds)


if __name__ == "__main__":
    main()
