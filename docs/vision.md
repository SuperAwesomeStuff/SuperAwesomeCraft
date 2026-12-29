# Vision

What the game is for and the rules every design has to keep. What isn't built yet is in the [design map](design-map.md), what is built in [season-1/](season-1/README.md), and what we rejected in [dropped.md](dropped.md).

## Vision statement

**Every playstyle pushes the world forward.**

When judging a feature, ask what it lets someone contribute that others will feel. Three pillars sit under it:

- **Progress is shared by building and giving.** What one player achieves helps others through things that exist in the world: an opened portal, a beacon, items handed over. There are no hidden server-wide unlocks, and nobody has to follow the group.
- **Always a next horizon.** There is no single max-gear endpoint.
- **Convenience is cheap, Power is earned.** Building never waits on combat.

Features that serve the statement only weakly, such as PvP arenas, are side content. Background: [Game Design 101](research/game-design-101.md#the-vision-statement).

## The problem

Super Awesome Datapacks reworked enchanting and Villager trading. Six regular players tried them on a 26.3 server in September 2026. The reworks worked as designed, but the server lasted about ten days and 54 player-hours.

- **Every route ended at the same activity.** Players sold raw ore and food for Emeralds, bought Diamond gear, enchanted it, then strip-mined with an unbreakable pick until they had full Netherite.
- **Players left when their goals ran out.** The fastest reached full Netherite in about 6 hours and left soon after.
- **Slower players fell behind and drifted away.** The two who barely traded never reached the Nether.
- **Builders were pulled into the grind.** The best convenience sat at the top of the combat ladder.
- **Fishing, brewing, Trial Chambers and Bastions went unused.**

Root causes:

1. One universal currency turned playstyles into exchange rates.
2. Each player climbed a private ladder with a fixed end.
3. Nothing gave the server shared goals.
4. Convenience was tied to power.

## Who we are designing for

The design targets **motivations**, because every real player combines several:

| Motivation | What serves it |
| --- | --- |
| Being near the group | Villages worth living near, shared builds and events |
| Having space of their own | Travel that keeps distant homes connected |
| Huge long-term projects | Bulk materials, builder tools, and systems that give big builds a function |
| Growth with no cap, as long as it's useful | Village levels, beacons, large-scale systems |
| Gear and power | Strongholds, encounter loot, sideways gear choices |
| Collecting | Many things to find, with rewards for breadth |
| Exploration and challenge | Dungeons and areas that open in sequence, found by learnable rules |
| Running a village | Villages that grow through quests and defence |
| Mischief and PvP | Opt-in arenas and minigame spaces |
| Pure building | Cheap convenience and plentiful blocks |

## Rules

- **Familiar actions, new structure.** Mining, crafting, building, moving and fighting work the way a vanilla player expects. Progression, economy and goals are ours.
- **Technical parity.** Physics, redstone timing, mob AI, spawning and item movement stay exactly vanilla, so contraptions keep working. New behaviour ships as a separate variant beside the vanilla one, as the classic minecart does. The rule protects how things behave, not whether a resource exists: XP is gone, so XP farms stop mattering. The one exception is the [fishing rod](season-1/getting-around/README.md#fishing-rods), whose cast is charged for every rod.
- **Nothing destroys what players build.** Encounters and raids never break player blocks. The one exception is the [Nether arena](season-1/nether-stronghold.md), where the necromancer breaks what players place while they fight him.
- **Fights follow the Ender Dragon's rules.** The game picks the place, and everything else is ordinary Minecraft. Nothing is unbreakable, no rule stops building, digging or teleporting, and cheesing is allowed. If it's OK in the Dragon fight, it's OK here.
- **No currency everything converts into.** Each playstyle earns something useful in its own right. Emeralds come mostly from Village quests, and Villagers never buy ores. Trades supplement gathering and are never the only sensible route.
- **No finite resource the first player can claim.** Generated loot is per player.
- **Exploring is painless but not free.** Fixes come from items and progression, not from changing how players move.
- **Farms are welcome but never required.**
- **Balance for 5 to 10 players** of mixed skill on one shared world.

## How we build it

- **One Season at a time.** Each Season replaces part of vanilla and gets a short playtest that answers one question. Anything not built yet stays vanilla, and only the next Season is designed in detail.
- **A Fabric mod on both client and server.** Custom screens, blocks, renderers and encounter AI need a client mod. A datapack alone would keep them as hacks, and a server-only Polymer mod would have to fake every screen, cart and tooltip from vanilla assets. The cost is that players install a modpack and each Minecraft version needs a port.
- **Data where data is enough.** Recipes, loot tables, tags and trades are JSON inside the mod. Java is for behaviour data can't express, and client code for real rendering and screens.
- **A one-click modpack** in Modrinth format (`.mrpack`) is how players install and update.
