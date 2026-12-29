# Season 1 teleportation

The **Potion of Teleportation** does in survival what /home, /spawn and /tp did on the group's servers.

## The problem

- **Players with distant homes stop visiting each other** without homes, spawn and tpa packs.
- **Commands sit outside the game.** They're free and instant, so travel tools lose their point.

## What counts as fixed

- **People use it to meet up.** At least half the players teleport to another player at least once a week.
- **It doesn't replace travel.** Riding still reaches the [getting around](../getting-around/README.md#what-counts-as-fixed) target, and most trips home aren't potions.

## How it works

- **While you hold it,** a faint head shows the direction of every other player in your dimension. Look at one (within 8°) to pick them.
- **Straight down** (within 20°) is a home symbol.
- **You can drink only with something selected,** and you have to keep it selected. If you lose it, the potion isn't used.
- **A player:** you arrive exactly where they are. It never crosses dimensions, and they don't have to agree.
- **Home:** you arrive at your bed, anchor or world spawn, from any dimension, without using an anchor's charge.
- **A mount you're riding comes too.** If it has no room there, you both arrive [close by](../getting-around/README.md#horses-donkeys-and-mules).

## Getting it

- **Brew** an Awkward Potion with an Ender Pearl. There's no splash, lingering or arrow version.
- **Chest loot:** every structure chest has an extra 15% roll for 3 to 5 of them.

## Watch in the playtest

- **Never walking anywhere.** A pearl per potion should keep horses and rails better for regular trips.
- **Skipping the way in** to a friend's fight or dungeon. That's allowed, but if everyone does it, nobody sees the dungeon.
- **Escaping a fight** by drinking home. It takes a normal drink's time, so it's a gamble.

## Code

`teleport/Teleportation`, and `TeleportationClient` for the heads. There are no settings. A data pack can change the chest tables.
