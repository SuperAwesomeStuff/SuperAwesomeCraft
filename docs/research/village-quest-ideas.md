# Research: Village quest ideas, camp maps and findable visit quests

**Status:** built, see [Season 1 Villages](../season-1/villages/README.md) and the [quest list](../season-1/villages/quests.md). Facts checked December 2026 against the vanilla 26.4 jar (data files and decompiled classes) and minecraft.wiki. General board lessons are in [quest boards](quest-boards.md).

## What the solo playtest showed

About 11 hours, reaching Village level 3.

- Quests that matched what was already nearby got done: breeding, a nearby mineshaft, mob drops, and crafting beds, torches and bookshelves.
- Visits to a biome or structure with no hint of where it was felt impossible.
- Kill quests that needed mobs near a lit, guarded Village were abandoned. Hostile mobs need darkness, and golems often got the kill first.

## How vanilla finds structures

- **The search radius counts placement cells, not chunks or blocks.** For `random_spread` structures, `getNearestGeneratedStructure` steps through cells of `index × spacing`. Radius 50 with spacing 37 reaches about 50 × 37 × 16 ≈ 29,600 blocks. It searches ring by ring and stops at the first hit. (`ChunkGenerator`)
- **The loot function.** `exploration_map` has `destination` (a structure tag), `decoration`, `zoom` (default 2), `search_radius` (default 50) and `skip_existing_chunks` (default true). With skipping on, it first claims the structure it generates in, so a map doesn't point at itself. It then calls `ServerLevel.findNearestMapStructure`. (`ExplorationMapFunction`)
- **Failed searches.** Trade maps use radius 100 and are discarded if nothing is found. Loot maps come out blank, except buried treasure maps, which are discarded ([Explorer Map](https://minecraft.wiki/w/Explorer_Map)).
- **`/locate`** uses structure radius 100 (cells), biome radius 6,400 blocks sampled every 32 horizontally and 64 vertically, and POI radius 256. It logs how long each search took. (`LocateCommand`)
- **Freezes.** Checking whether a structure was already found can load or generate chunks. Mojira reports: [MC-145782](https://bugs-legacy.mojang.com/browse/MC-145782) (frozen until a mansion is found), [MC-242006](https://bugs-legacy.mojang.com/browse/MC-242006) (up to 20 minutes after levelling a Cartographer), [MC-149962](https://bugs.mojang.com/browse/MC-149962) and [MC-132807](https://bugs-legacy.mojang.com/browse/MC-132807). [Maps of the Unknown](https://modrinth.com/mod/bettermaps) defers the search until the map is used. *Unverified:* how much cheaper a search is with skipping off.
- **Making a map in code:** `MapItem.create` plus `MapItemSavedData.addTargetDecoration`. A compass can point at a spot through a `lodestone_tracker` component without a lodestone.

**Structure spacing in 26.4, in chunks** (`worldgen/structure_set/`):

| Spacing | Structures |
| ---: | --- |
| 20 | ocean ruin |
| 24 | shipwreck, ancient city |
| 27 | Nether fortress and bastion |
| 32 | outpost (20% frequency), desert pyramid, jungle temple, igloo, swamp hut, monument |
| 34 | village, trail ruins, trial chambers |
| 37 | abandoned camp |
| 40 | ruined portal |
| 80 | mansion |

Mineshafts and buried treasure are per-chunk chances.

## Abandoned camps

Added in 26.3. A camp is a wool tent and a campsite with chests and barrels ([wiki](https://minecraft.wiki/w/Abandoned_Camp)).

- **Where.** One structure per biome (`abandoned_camp_<biome>`) in 18 biomes, mostly forests, taigas, savanna and swamp. Spacing 37 chunks, separation 8, so about one try per 592 × 592 blocks.
- **The common chest** always holds one of 8 camp maps (`minecraft:abandoned_camp_map`) to a camp in another biome: Bamboo, Birch Forest, Cherry Grove, Dappled Forest, Flower Forest, Pale Garden, Swamp or Windswept Forest. The wiki gives 12.5% each, and no map if no such camp exists.
- **The secret chest** is a rarer hidden oxidized copper chest. It always holds one of 7 maps (about 14.3% each): ancient city, trial chambers, mineshaft, desert pyramid, jungle pyramid, warm ocean ruins or woodland mansion.
- **No vanilla trade sells camp maps.** The Cartographer sells village, swamp hut and jungle temple maps at level 2, monument and trial chamber maps at 3 and the mansion map at 5 (`villager_trade/cartographer/`).

One find leads to the next, so exploring starts from a lead instead of luck.

## Quest ideas not built

- **Barter with Piglins:** trade 8 gold, counted on the barter.
- **Fish up treasure:** catch 1 treasure item, such as a saddle, name tag or bow.
- **Visit another village,** the commonest structure.
- **Map the surroundings:** hand in a fully explored map that shows the Village.
- **Defend the Village:** count mobs that were targeting a Villager, golem or player inside it. Vanilla zombie sieges can't carry this alone. They have a 10% chance at midnight with a player in the village, and spawn up to 20 zombies around a point 32 blocks from the player, ignoring normal spawn rules ([Zombie siege](https://minecraft.wiki/w/Zombie_siege)). The alternative is to spawn a small band for the quest.
- **Harder variants that pay more,** such as a visit with only a direction instead of a map.
