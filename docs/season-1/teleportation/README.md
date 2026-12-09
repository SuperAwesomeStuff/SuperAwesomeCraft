# Season 1 teleportation

**Status: Decided.** Agreed in December 2026 for the [playtest wishlist](../playtest-wishlist.md#home-spawn-and-tp-without-commands) (issue #16): what /home, /spawn and /tp did on the group's servers, as one survival item, the **Potion of Teleportation**. The numbers are a first pass.

**Built (mod 0.6.0):** the potion and its effect, the brewing recipe (no splash, lingering or arrow recipes exist for it), the on-screen heads and home symbol, drinking only with a selection (and stopping if it's lost), teleporting to the player or the respawn point, the extra chest roll, and the playtest event. **Code:** `com.superawesomestuff.craft.teleport.Teleportation`, `TeleportationMixin`, `TeleportationUseMixin`, and on the client `TeleportationClient`. **Tests:** `TeleportationTests` (the brew and no splash or lingering, the chest roll, teleporting to a player, not across dimensions, home) and `TeleportationClientTest` (a real player can't drink with nothing selected, looks at a friend's head and drinks to arrive next to them, looks down and drinks to go home).

## The problem

- **The group always ran homes, spawn and tpa data packs.** Without them, players with homes far apart stop visiting each other, and nobody walks back to spawn.
- **Commands sit outside the game.** They're free, instant and unlimited, so nothing in the world is involved and travel tools lose their point.

## What counts as fixed

Written before the playtest so it can fail:

- **People use it to meet up.** At least half the players teleport to another player at least once a week.
- **It doesn't replace travel.** Horse and minecart distance still reach the getting-around target ([getting around](../getting-around/README.md#what-counts-as-fixed)), and most trips home aren't potions.

## How it works

One potion does both jobs.

- **Brewing:** an Awkward Potion and an **Ender Pearl** make a Potion of Teleportation. Like every potion, it stacks to 16.
- **While you hold it,** a faint head appears for each other player in your dimension, in the direction they are from you, at any distance (the same tracking the locator bar uses). **Looking at a head** makes it more solid and shows the player's name.
- **Straight down,** at your feet, there's a **home symbol**. Looking at it (within 20° of straight down) highlights it and says "Home". Looking at a player means within 8° of them. With nothing selected, a hint under the crosshair says what to do.
- **You can only drink it with something selected,** and you have to keep it selected while you drink. When you finish:
  - **A player:** you arrive exactly where they are, as `/tp` would. Only players in your own dimension show up, so this never crosses dimensions.
  - **Home:** you arrive at your respawn point (bed or respawn anchor, otherwise world spawn), from any dimension. Using an anchor this way doesn't use up a charge.
- If the selection is lost before you finish (the player logs off or changes dimension, or you look away), drinking stops and the potion isn't used.
- **No splash, lingering or arrow versions.** Gunpowder and dragon's breath don't work on it.
- **No permission needed** from the player you teleport to; it's a friends server. A later arena can block teleporting in, as already noted for Strongholds.

## Getting it

- **Brewing**, as above: Ender Pearls come from Endermen (Villagers don't sell them), so it's an early, cheap brew once someone hunts a few.
- **Chest loot:** every structure chest (any `minecraft:chests/...` table) gets an **extra** roll, never replacing anything: a 15% chance of a stack of 3–5. Loot is [per player](../loot/README.md), so each player rolls their own.

## Who it serves

- **Having space of their own.** A home far from everyone else is no longer cut off.
- **Being near the group.** Joining a friend is one drink.
- **Explorers.** A stack in the bag means a long trip always has a way home.

## Design lens

- **MDA:** pick a friend's head out of the air and drink. The feelings are **togetherness** (you can always join in) and **freedom** (no trip is one-way).
- **Lodestar:** "Every playstyle pushes the world forward" needs players to reach each other; this keeps scattered homes part of one group.
- **Borrowed:** the homes, spawn and tpa packs worked because they were instant and free. A brewed potion keeps the "instant" and adds a small, steady cost, so it lives in the world instead of a command line.
- **Economy:** turns Ender Pearls and Nether Wart into convenience. No Emeralds in or out.
- **Snowball:** helps players who are behind or far away most: they can join the group anywhere.
- **Optimise the fun out:** the efficient play is carrying a stack and never walking. Brewing costs a pearl per potion, so horses and rails stay better for regular trips; the playtest checks this.
- **Presence:** small and readable, one item with a clear on-screen choice.
- **Skill floor and ceiling:** look and drink. Nothing to master.
- **Hypothesis:** see [What counts as fixed](#what-counts-as-fixed).
- **Degenerate strategies to watch:** teleporting into a friend's fight or dungeon to skip the way in; escaping danger mid-fight by drinking home (it takes a normal drink's time, so it's a gamble).

## Playtest log

- `teleport_used`: where from, where to, `home` or `player` (with the player), and the distance (or `dimension_change`).

## Settings

None. The brewing recipe and the loot roll are fixed; a server that doesn't want the loot can use a data pack to change the chest tables.
