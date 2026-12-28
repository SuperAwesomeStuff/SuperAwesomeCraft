# Super Awesome Craft

A total conversion of Minecraft Java Edition for a small server of roughly 5 to 10 friends. It uses Minecraft as an engine and keeps vanilla's familiar moment-to-moment play, but replaces its progression with **Eras**: chains of dungeon encounters that unlock new areas, materials and systems. Growing **Villages** and their **Raids** give the server shared reasons to gather.

**Status:** every system planned for Season 1 (Gear) is in the test builds on the [Releases page](https://github.com/SuperAwesomeStuff/SuperAwesomeCraft/releases). The [wiki](https://superawesomestuff.github.io/SuperAwesomeCraft/) describes it all for players.

It succeeds [Super Awesome Datapacks](https://github.com/SuperAwesomeStuff/SuperAwesomeDatapacks). Those packs worked well as individual system reworks, but a playtest showed that the progression problems are structural. See [the vision](docs/vision.md) for why.

## Credits

This project builds on and borrows ideas from Vanilla Tweaks, Armored Elytra, Leaf Me Alone, Lootr, Tinkers' Construct, Simple Corpse, MineColonies, Litematica and others. The full list, with what came from where, is in **[CREDITS.md](CREDITS.md)**.

If any of it is your work and you'd prefer I don't use it, would rather your name isn't mentioned, or have any other concern about this project, please [open an issue](https://github.com/SuperAwesomeStuff/SuperAwesomeCraft/issues/new) and I'll quickly work to put it right.

## Documentation

- [Vision](docs/vision.md): the goal, the players and the design rules.
- [Season 1](docs/season-1/README.md): every system that's built.
- [Design map](docs/design-map.md): what isn't built yet, decided or not.
- [Dropped designs](docs/dropped.md): what we rejected and why.
- [Research](docs/research/): how other games and mods do things.
- [Glossary](GLOSSARY.md): words with a specific meaning here.
- [Wiki](site/README.md): how the player-facing wiki is written and built.

## Building

The mod lives in [`mod/`](mod/). It targets Minecraft 26.4.1 with Fabric and needs JDK 25 installed (Gradle finds it automatically).

```sh
cd mod
./gradlew build         # mod jar in mod/build/libs/
./gradlew runGametest   # automated in-game tests, headless
./gradlew runGametest "-Ptests=GraveTests,ArenaTests"  # only the test classes you name
./gradlew runClientGametest  # client tests: opens the game and drives it
./gradlew runClient     # play it in a dev client
./gradlew runServer     # dev server in mod/run/
./gradlew modpack       # mod/build/modpack/SuperAwesomeCraft-<version>.mrpack
```

### In-game tests

The tests run in batches of 50, in the order their classes have under `fabric-gametest` in `fabric.mod.json`. One batch waits for the last to finish, so the classes with long fights come first, to share a batch. If those classes ever have more than 50 tests together, the rest go to the second batch and the run gets longer. The code in `mod/src/fastgametest/`, which only `runGametest` loads, makes the test world generate faster and adds `-Ptests`. It relies on the test world being flat and having no structures. The world and its players aren't saved at the end.

### Client tests on another machine

`tools/clienttest.sh` runs the client tests on another machine over ssh, so no game window opens on yours. It includes uncommitted changes and copies the screenshots and logs back to `mod/build/clientgametest/`. A run takes just under a minute. The machine needs Docker, rsync, at least 8 cores, 16 GB of memory and your ssh key.

```sh
git config sac.testHost <user@host>   # once per clone; stays on your machine
tools/clienttest.sh                    # every test
tools/clienttest.sh GraveClientTest    # only the tests you name
```

The full run leaves out the tests that only take the wiki's pictures. `tools/clienttest.sh wiki` runs them.

The client tests run as fast as the machine allows instead of in real time, and the game window stays blank. The code for that is in `mod/src/fasttest/`, which only `runClientGametest` loads.

## Installing the modpack (Prism Launcher)

1. Get the `.mrpack` file.
2. In Prism, click **Add Instance**, choose **Import**, and pick the file.
3. Launch the new instance. Prism downloads Minecraft, Fabric and Fabric API itself.

For a new version, import the new file as a fresh instance and copy any worlds or settings across.

## Trying a change in the real game

`tools/prism.py` puts the mod as it is now, uncommitted changes included, into a Prism instance called **SuperAwesomeCraft Dev**. It can also make a creative world for it. Needs Python and Prism Launcher.

```sh
python -I tools/prism.py                       # update the mod in the instance
python -I tools/prism.py --world               # and add a new creative world
python -I tools/prism.py --structure superawesomecraft:nether_stronghold --seed 34   # a world that starts beside one
python -I tools/prism.py --arenas              # a world with the Nether arena, to try the fight
```

Add `--launch` to start the game too. Set `SAC_PRISM_DATA` or `SAC_PRISM` if Prism's data folder or program is somewhere unusual.

## The piglin necromancer's model

`tools/necromancer/looks.py` describes his boxes and paints his texture. `build.py` writes both into the mod, so don't edit `NecromancerMesh.java` or his textures by hand. `head.py` makes the trophy of his head from the same model, and `items.py` paints the soul flint and steel and the Eye of Nether. `preview.py` renders him in Blender, and the client test `NecromancerClientTest` takes a picture of every pose. Needs Python with numpy.

```sh
python tools/necromancer/build.py
blender -b --factory-startup -P tools/necromancer/preview.py -- shepherd out/   # or hollow
python tools/necromancer/magic.py               # the textures of his hex and beam
python tools/necromancer/listen.py out/         # mixes his sounds into files to listen to. Also needs soundfile
```

## The crate's textures

`tools/crate/textures.py` draws them. Name a file to get a big picture of both too.

```sh
python -I tools/crate/textures.py look.png
```

## The Nether furnace's textures

`tools/nether/furnace.py` draws them.

```sh
python -I tools/nether/furnace.py
```

## The Nether's ores

`tools/ores/build.py` makes the [Nether's ores](docs/season-1/nether.md#overworld-ores) from vanilla's textures and data. `veins.py` has the veins' sizes and which ores each biome favours, and `measure.py` counts the ore in generated chunks and writes the [measurements](tools/ores/measurements.md).

```sh
uv run --with pillow python tools/ores/build.py  # textures, models, loot tables, recipes and tags
python -I tools/ores/veins.py                    # write the veins into the mod
python -I tools/ores/measure.py                  # measure them again
```

## The stonecutter's wood recipes

`tools/wood/build.py` makes the [wood cutting and stripping](docs/season-1/tweaks.md) recipes from vanilla's planks recipes and log tags.

```sh
python -I tools/wood/build.py
```

## Dev server

`tools/devserver.sh` manages the dev server on ServerPC over ssh. It runs in a `screen` session named `sac` on port 25566.

```sh
tools/devserver.sh setup      # once: installs Fabric in ~/Servers/SuperAwesomeCraft-dev
tools/devserver.sh deploy     # build, upload the mod, restart
tools/devserver.sh status     # also: start, stop, restart, console, log
tools/devserver.sh pull <date>  # copy player data for the playtest tools
```

Override the defaults with `SAC_SERVER_HOST`, `SAC_SERVER_DIR`, `SAC_SERVER_PORT` and `SAC_SERVER_MEMORY`.
