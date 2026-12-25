---
name: prism
description: Put the current build of the mod into a Prism Launcher instance on this PC, with a ready-made creative world, so the user can try a change in the real game. Use when the user wants to test, see or walk around something themselves, or after building something they'll want to look at.
---

# Try it in Prism

`tools/prism.py` builds the mod as it is now, uncommitted changes included, and puts it in an instance called **SuperAwesomeCraft Dev**. The first run makes the instance. Later runs reuse it.

1. **Pick the world.**
   - A structure: `python -I tools/prism.py --structure superawesomecraft:nether_stronghold --seed 34` makes a world that starts beside the nearest one, facing it. Any structure ID works, vanilla's too. The whole structure is generated before the world is saved, so all of it comes from this build.
   - Feedback on the fort's parts one by one: `--gallery` makes a flat world with every hallway and room in rows, each behind a sign.
   - The arena in the Nether: `--arenas` makes a world that starts in it, with two more copies in other land. Signs beside you run the `/arena` commands: iron or diamond gear in survival, start the fight now, start over, skip to the third wave, skip to the last hit, and go to the next copy. `/arena` works in any world with cheats ([all of them](../../../docs/season-1/nether-stronghold.md#commands)). The fight ignores players in creative.
   - Anything else: `--world` makes a plain creative world.
   - Only the mod changed and they have a world already: no options. New structures and other world generation only show up in chunks nobody has visited, so those need a new world.
2. **Run it.** With a world it takes under a minute. It opens no game window. Done when it prints the world's name.
3. **Say what to do:** open "SuperAwesomeCraft Dev", the world's name, what to look for, and useful commands. Cheats are on, the time is stuck at noon, and `/effect give @s night_vision infinite` helps underground.

Add `--launch` only when the user asks you to start the game: it takes over their screen.

If it says the game is still running, ask the user to close it. Never delete a world, even one this made: the user may have built in it.
