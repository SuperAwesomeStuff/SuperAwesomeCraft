# Super Awesome Craft

A total conversion of Minecraft Java Edition for a small server of roughly 5 to 10 friends. It keeps vanilla's familiar moment-to-moment play, but replaces its progression with **Eras**: chains of dungeon encounters that unlock new areas, materials and systems. Growing **Villages** and their **Raids** give the server shared reasons to gather.

- **Play it:** [how to install the modpack or host a server](https://superawesomestuff.github.io/SuperAwesomeCraft/Installation.html)
- **Download:** [releases](https://github.com/SuperAwesomeStuff/SuperAwesomeCraft/releases)
- **Read about it:** [the wiki](https://superawesomestuff.github.io/SuperAwesomeCraft/)

## Building

The mod is in [`mod/`](mod/). It targets Minecraft 26.4.1 with Fabric and needs JDK 25.

```sh
cd mod
./gradlew build               # the mod's jar, in mod/build/libs/
./gradlew modpack             # the modpack, in mod/build/modpack/
./gradlew runClient           # play it in a dev client
./gradlew runServer           # a local server, in mod/run/
./gradlew runGametest         # in-game tests, headless
./gradlew runGametest "-Ptests=GraveTests,ArenaTests"  # only the test classes you name
./gradlew runClientGametest   # client tests: opens the game and drives it
```

## Tools

Each script in [`tools/`](tools/) explains itself in the comment at its top or a README beside it. These are the ones you are most likely to run:

| Script | What it does |
| --- | --- |
| [`prism.py`](tools/prism.py) | Puts the current build in a Prism Launcher instance, with a test world if you want one |
| [`clienttest.sh`](tools/clienttest.sh) | Runs the client tests on another machine, so no game window opens on yours |
| [`devserver.sh`](tools/devserver.sh) | Deploys to the shared dev server over ssh and manages it |
| [`release.sh`](tools/release.sh) | Builds the modpack and server zip for a release |
| [`playtest/`](tools/playtest/README.md) | Reads a server's data after a playtest |

## Documentation

- [Vision](docs/vision.md): the goal, the players and the design rules.
- [Season 1](docs/season-1/README.md): every system that's built.
- [Design map](docs/design-map.md): what isn't built yet.
- [Dropped designs](docs/dropped.md): what we rejected and why.
- [Research](docs/research/): how other games and mods do things.
- [Glossary](GLOSSARY.md): words with a specific meaning here.
- [Writing the wiki](site/README.md): how its pages are written and built.

## Credits

This project builds on other people's mods and ideas. [CREDITS.md](CREDITS.md) lists them all, and says what to do if one is yours and you have a concern.

