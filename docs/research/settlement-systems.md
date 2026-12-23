# Research: Settlement Systems

**Status:** built, see [Season 1 Villages](../season-1/villages/README.md). Checked November 2026 (Modrinth data on November 26) against Java 26.3. *Unverified* marks anything not confirmed from a primary source.

Covered in other notes: [TekTopia](tektopia.md), [MineColonies](minecolonies.md), [Quest boards](quest-boards.md) (Village Quest, Bountiful), [Vanilla raids](vanilla-raids.md).

## How other games turn building into progress

- **Required block lists become the design.** MCA Reborn's library is 32 bookshelves and a lectern. Its house is 1 bed, which leaves the style free.
- **Room rules reject ordinary builds.** Dragon Quest Builders 2 needs a walled enclosure of 4 to 150 squares, walls two blocks high and a door ([recipes](https://dragon-quest.org/wiki/List_of_room_recipes_in_Dragon_Quest_Builders_2)). Recipes accept substitutes and name a purpose, so players keep control of the look.
- **Residents using a room is visible progress.** In Dragon Quest Builders 2 residents drop hearts, the player collects them, and enough hearts let the player ring a bell to level up the base ([Kotaku](https://kotaku.com/helping-people-in-dragon-quest-builders-2-gives-me-so-m-1836663948)). *Unverified:* whether everyday use of baths and meals drops hearts.
- **Roof and cover checks misread large halls.** Valheim casts 17 rays of up to 30 metres and needs 80% blocked for shelter. The same building can score differently when turned, and very large halls can count as uncovered ([Cover](https://valheim.fandom.com/wiki/Cover)).
- **Counting only the best item per category stops spam.** Valheim's comfort works this way within 10 metres of the player ([Comfort](https://valheim.fandom.com/wiki/Comfort)).
- **Duplicate penalties do the same job.** Animal Crossing takes 0.5 development points per duplicate for six or more of one item in an 8×8 area. Its totals are hidden, and players get only stars and a hint ([Nookipedia](https://nookipedia.com/wiki/Island_evaluation)).

## Minecraft mods worth reading

- **MCA Reborn** ([source](https://github.com/Luke100000/minecraft-comes-alive), GPL-3.0, Fabric up to 26.2, no 26.3 build).
  - Building types are data files (`data/mca/building_types/*.json`). The highest-priority type whose blocks are all present wins.
  - `Building.java` flood-fills air from inside. Air counts as interior if a non-leaves block sits above it within 16 blocks. Doors end the fill, and at least one is needed. A scan of 32 or fewer blocks is too small. 8,192 blocks or a radius of 320 is too big.
  - Automatic scanning is off by default because of "High CPU usage".
  - Rank belongs to the player, not the village.
- **Millénaire** ([downloads](https://millenaire.org/downloads), NeoForge and Forge, no Fabric build).
  - Villages grow from their culture's fixed plans. The town hall lists the materials the next building needs, and selling those speeds it up.
  - Villages knock down player builds inside their territory.
  - Reputation is per village and per culture.
  - *Unverified:* the licence of the [public repository](https://github.com/Kinniken/Millenaire), and whether it holds the 9.x code.
- **Village Quest** ([source](https://github.com/topasmusic/village-quest), Fabric 26.3, LGPL-3.0-or-later).
  - An "inhabited village" needs three adults, three distinct assigned reachable beds and one assigned workplace. "Only actual loaded Vanilla assignments count."
  - Recognition is earned once and survives residents dying. Unloading a village never counts as a loss.
  - Placing an anchor block opens a checklist of found, required and missing items, scanned in a 17×17×9 box.
- **Totem Villagers** ([source](https://github.com/Yunitrish006006/TotemVillagers), Fabric 26.3, Apache-2.0). Offers exist only while the goods do. Villagers make goods at real workstations from real inputs.
- **Live Villages** ([Modrinth](https://modrinth.com/mod/live-villages), Fabric 26.1.2, CC-BY-4.0). A Trade Board shows shortages, surpluses and projects. Unloaded villages keep running as an abstract simulation.
- **Guard Villagers** ([source](https://github.com/seymourimadeit/guardvillagers), NeoForge 26.3, custom licence). Unemployed villagers become guards when given a sword or crossbow. Guards trust players with high reputation or Hero of the Village. The MIT [Fabric port](https://modrinth.com/mod/guard-villagers-fabricquilt) stops at 26.2-pre-4.
- **Villager Workers** ([Modrinth](https://modrinth.com/mod/villager-workers), Forge and NeoForge 1.21.1, All Rights Reserved). A placed work area defines the job, and the building's shape doesn't matter.

## Vanilla Minecraft facts

From [Village mechanics](https://minecraft.wiki/w/Village_mechanics) and [Villager](https://minecraft.wiki/w/Villager) on the Minecraft Wiki. All are for Java.

- **A village has no centre or radius.** Any chunk section with a claimed bed, bell or job site is a village centre, and the 3×3×3 sections around it count as the village. The village object was removed in 1.14.
- **Claiming a job site.** An unemployed villager searches a 48-block sphere for the nearest unclaimed site. He must reach it within 60 seconds and claims it within 2 blocks.
- **Breeding.** It needs an unclaimed reachable bed within 48 blocks, with two empty blocks above it for the baby. Each villager needs 12 food points (bread 4; carrots, potatoes and beetroot 1). Picking up food needs `mobGriefing`.
- **Iron golems.** At least 5 villagers (3 if panicking) within 10 blocks must have slept in the past day and not seen a golem recently.
- **Reputation is per villager and per player.** Gossip decays every 20 minutes and loses value as it spreads. At −100 or below, naturally spawned golems turn hostile.

| Gossip | Added | Max | Weight |
| --- | ---: | ---: | ---: |
| major_positive (curing), never decays or spreads | 20 | 20 | ×5 |
| minor_positive (curing) | 25 | 25 | |
| trading | per trade | 25 | |
| minor_negative (attacking) | 25 | 200 | ×−1 |
| major_negative (killing a nearby villager) | 25 | 100 | ×−5 |

- **Villager Trade Rebalance is still an experiment** for Librarians, Armorers and structure loot. The Cartographer and Wandering Trader parts became normal in 1.21.5 ([wiki](https://minecraft.wiki/w/Villager_Trade_Rebalance)). *Unverified:* any changes in 26.2 or 26.3.
- **Trades are data-driven on 26.3.** See [Super Awesome Villagers](super-awesome-villagers.md#implementation-notes-for-a-fabric-mod-on-263).
