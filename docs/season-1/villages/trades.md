# Season 1 Village trades

**Status: Decided** as the first pass to tune in the playtest. Generated from `Catalogue.java` by `tools/villages/trades_page.py`; don't edit by hand. Rules: [Season 1 Villages](README.md#trades).

- Every Villager of a profession at a level offers the same trades at the same prices; a Village offers every level up to its own, a Villager with no Village level 1.
- Prices follow the Super Awesome Villagers ladder: stackables cost 1 Emerald and the quantity carries the value ([research](../../research/super-awesome-villagers.md)).
- Standing bands discount, and crowding raises, only what Villagers sell for Emeralds; vanilla's Hero of the Village discounts every trade. A stackable offer changes its item count (16 for 1 Emerald at 30% off is 23, at +50% is 11); a single item, or a stack too small to move, changes its Emerald price instead, never below 1. Buy trades pay the listed price up to their daily demand, shared by the Village, then a full stack for the same pay until the next Market day: one Minecraft day of play (20 minutes, `trades.market_day_minutes`).
- The tests check: nothing on the never-sold list, no ores, ingots, Diamonds or Netherite; buy trades only take farmed and hunted goods; nothing is both bought and sold; no quest asks for anything a Villager sells; at most 25 trades per profession.
- **Biome variety:** trades marked with Villager types give half again as many per Emerald in Villages of that type.

## Mason

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Cobblestone | 16 for 1 Emerald |  |
| 1 | Stone | 16 for 1 Emerald |  |
| 1 | Dirt | 16 for 1 Emerald |  |
| 1 | Gravel | 16 for 1 Emerald |  |
| 1 | Andesite | 16 for 1 Emerald |  |
| 1 | Diorite | 16 for 1 Emerald |  |
| 1 | Granite | 16 for 1 Emerald |  |
| 1 | Cobbled deepslate | 16 for 1 Emerald |  |
| 2 | Stone bricks | 8 for 1 Emerald |  |
| 2 | Deepslate | 16 for 1 Emerald |  |
| 2 | Tuff | 16 for 1 Emerald |  |
| 2 | Bricks | 8 for 1 Emerald |  |
| 2 | Terracotta | 8 for 1 Emerald | half again as many in desert, savanna Villages |
| 3 | Mud bricks | 8 for 1 Emerald | half again as many in swamp Villages |
| 3 | Prismarine | 4 for 1 Emerald |  |
| 3 | Obsidian | 2 for 1 Emerald |  |
| 3 | Smooth stone | 8 for 1 Emerald |  |
| 4 | Netherrack | 16 for 1 Emerald |  |
| 4 | Nether bricks | 8 for 1 Emerald |  |
| 4 | Basalt | 16 for 1 Emerald |  |
| 4 | Blackstone | 16 for 1 Emerald |  |
| 4 | Soul sand | 8 for 1 Emerald |  |
| 5 | End stone | 16 for 1 Emerald |  |
| 5 | End stone bricks | 8 for 1 Emerald |  |
| 5 | Purpur block | 8 for 1 Emerald |  |

## Cartographer

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Sand | 8 for 1 Emerald | half again as many in desert Villages |
| 1 | Red sand | 8 for 1 Emerald | half again as many in savanna Villages |
| 1 | Glass | 8 for 1 Emerald |  |
| 1 | Map | 1 Emerald |  |
| 1 | Compass | 2 Emeralds |  |
| 2 | Glass pane | 16 for 1 Emerald |  |
| 2 | Tinted glass | 2 for 1 Emerald |  |
| 2 | Jungle explorer map | vanilla price (Emeralds and a Compass) | only some biomes |
| 2 | Swamp explorer map | vanilla price (Emeralds and a Compass) | only some biomes |
| 3 | Spyglass | 2 Emeralds |  |
| 3 | Ice | 8 for 1 Emerald | half again as many in snowy Villages |
| 3 | Item frame | 4 for 1 Emerald |  |
| 3 | Ocean explorer map | vanilla price (Emeralds and a Compass) |  |
| 3 | Trial explorer map | vanilla price (Emeralds and a Compass) |  |
| 4 | Packed ice | 4 for 1 Emerald | half again as many in snowy Villages |
| 4 | Sea lantern | 2 for 1 Emerald |  |
| 4 | Glow item frame | 2 for 1 Emerald |  |
| 5 | Blue ice | 2 Emeralds | half again as many in snowy Villages |
| 5 | End rod | 4 for 1 Emerald |  |
| 5 | Ochre froglight | 4 for 1 Emerald |  |
| 5 | Verdant froglight | 4 for 1 Emerald |  |
| 5 | Pearlescent froglight | 4 for 1 Emerald |  |
| 5 | Woodland explorer map | vanilla price (Emeralds and a Compass) |  |

## Fletcher

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Oak log | 16 for 1 Emerald | half again as many in plains Villages |
| 1 | Birch log | 16 for 1 Emerald |  |
| 1 | Spruce log | 16 for 1 Emerald | half again as many in taiga, snowy Villages |
| 1 | Arrow | 16 for 1 Emerald |  |
| 1 | Bow | 1 Emerald |  |
| 2 | Jungle log | 16 for 1 Emerald | half again as many in jungle Villages |
| 2 | Acacia log | 16 for 1 Emerald | half again as many in savanna Villages |
| 2 | Dark oak log | 16 for 1 Emerald |  |
| 2 | Cherry log | 16 for 1 Emerald |  |
| 2 | Mangrove log | 16 for 1 Emerald | half again as many in swamp Villages |
| 2 | Pale oak log | 16 for 1 Emerald |  |
| 2 | Crossbow | 2 Emeralds |  |
| 2 | Bamboo block | 8 for 1 Emerald | half again as many in jungle Villages |
| 3 | Scaffolding | 16 for 1 Emerald |  |
| 4 | Crimson stem | 16 for 1 Emerald |  |
| 4 | Warped stem | 16 for 1 Emerald |  |
| 4 | Spectral arrow | 8 for 1 Emerald |  |
| 5 | Firework rocket | 16 for 1 Emerald |  |

## Shepherd

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | White wool | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | White dye | 8 for 1 Emerald |  |
| 1 | Black dye | 8 for 1 Emerald |  |
| 1 | Brown dye | 8 for 1 Emerald |  |
| 1 | Gray dye | 8 for 1 Emerald |  |
| 1 | Light gray dye | 8 for 1 Emerald |  |
| 2 | Red dye | 8 for 1 Emerald |  |
| 2 | Yellow dye | 8 for 1 Emerald |  |
| 2 | Blue dye | 8 for 1 Emerald |  |
| 2 | Green dye | 8 for 1 Emerald |  |
| 3 | Orange dye | 8 for 1 Emerald |  |
| 3 | Lime dye | 8 for 1 Emerald |  |
| 3 | Light blue dye | 8 for 1 Emerald |  |
| 3 | Cyan dye | 8 for 1 Emerald |  |
| 3 | Candle | 4 for 1 Emerald |  |
| 4 | Purple dye | 8 for 1 Emerald |  |
| 4 | Magenta dye | 8 for 1 Emerald |  |
| 4 | Pink dye | 8 for 1 Emerald |  |

## Leatherworker

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Leather helmet | 1 Emerald |  |
| 1 | Leather boots | 1 Emerald |  |
| 1 | Leather chestplate | 2 Emeralds |  |
| 1 | Leather leggings | 2 Emeralds |  |
| 2 | Saddle | 6 Emeralds |  |
| 2 | Bundle | 2 Emeralds |  |
| 3 | Leather horse armor | 4 Emeralds |  |
| 4 | Iron horse armor | 4 Emeralds |  |
| 4 | Golden horse armor | 6 Emeralds |  |
| 4 | Diamond horse armor | 10 Emeralds |  |

## Armorer

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Copper helmet | 1 Emerald |  |
| 1 | Copper chestplate | 2 Emeralds |  |
| 1 | Copper leggings | 2 Emeralds |  |
| 1 | Copper boots | 1 Emerald |  |
| 2 | Iron helmet | 2 Emeralds |  |
| 2 | Iron chestplate | 3 Emeralds |  |
| 2 | Iron leggings | 3 Emeralds |  |
| 2 | Iron boots | 2 Emeralds |  |
| 2 | Shield | 1 Emerald |  |
| 3 | Golden helmet | 4 Emeralds |  |
| 3 | Golden chestplate | 5 Emeralds |  |
| 3 | Golden leggings | 5 Emeralds |  |
| 3 | Golden boots | 3 Emeralds |  |
| 4 | Diamond helmet | 25 Emeralds |  |
| 4 | Diamond chestplate | 40 Emeralds |  |
| 4 | Diamond leggings | 35 Emeralds |  |
| 4 | Diamond boots | 20 Emeralds |  |
| 5 | Trim + " armor trim smithing template | 8 Emeralds |  |

## Toolsmith

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Copper pickaxe | 1 Emerald |  |
| 1 | Copper axe | 1 Emerald |  |
| 1 | Copper shovel | 1 Emerald |  |
| 1 | Copper hoe | 1 Emerald |  |
| 1 | Shears | 1 Emerald |  |
| 1 | Flint and steel | 1 Emerald |  |
| 2 | Iron pickaxe | 1 Emerald |  |
| 2 | Iron axe | 1 Emerald |  |
| 2 | Iron shovel | 1 Emerald |  |
| 2 | Iron hoe | 1 Emerald |  |
| 2 | Bucket | 1 Emerald |  |
| 3 | Golden pickaxe | 2 Emeralds |  |
| 3 | Golden axe | 2 Emeralds |  |
| 3 | Golden shovel | 1 Emerald |  |
| 3 | Golden hoe | 2 Emeralds |  |
| 4 | Diamond pickaxe | 16 Emeralds |  |
| 4 | Diamond axe | 16 Emeralds |  |
| 4 | Diamond shovel | 6 Emeralds |  |
| 4 | Diamond hoe | 11 Emeralds |  |
| 5 | Anvil | 12 Emeralds |  |

## Weaponsmith

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Copper sword | 1 Emerald |  |
| 1 | Copper spear | 1 Emerald |  |
| 2 | Iron sword | 1 Emerald |  |
| 2 | Iron spear | 1 Emerald |  |
| 3 | Golden sword | 2 Emeralds |  |
| 3 | Golden spear | 2 Emeralds |  |
| 4 | Diamond sword | 11 Emeralds |  |
| 4 | Diamond spear | 12 Emeralds |  |

## Cleric

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Rotten flesh | **buys** 32 for 1 Emerald | daily demand 64 |
| 1 | Bone | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | String | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | Redstone | 16 for 1 Emerald |  |
| 1 | Lapis lazuli | 8 for 1 Emerald |  |
| 1 | Glass bottle | 8 for 1 Emerald |  |
| 2 | Spider eye | **buys** 8 for 1 Emerald | daily demand 32 |
| 2 | Gunpowder | **buys** 8 for 1 Emerald | daily demand 32 |
| 2 | Amethyst shard | 8 for 1 Emerald |  |
| 2 | Fermented spider eye | 2 for 1 Emerald |  |
| 2 | Slime ball | 4 for 1 Emerald |  |
| 2 | Ink sac | 8 for 1 Emerald |  |
| 3 | Glistering melon slice | 2 for 1 Emerald |  |
| 3 | Rabbit foot | 2 Emeralds |  |
| 3 | Phantom membrane | 2 Emeralds |  |
| 3 | Golden carrot | 4 for 1 Emerald |  |
| 4 | Quartz | 8 for 1 Emerald |  |
| 4 | Glowstone | 4 for 1 Emerald |  |
| 4 | Crying obsidian | 2 for 1 Emerald |  |
| 4 | Magma block | 4 for 1 Emerald |  |
| 5 | Ender chest | 6 Emeralds |  |

## Engineer (job block: Crafter)

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Lever | 8 for 1 Emerald |  |
| 1 | Stone button | 8 for 1 Emerald |  |
| 1 | Redstone torch | 8 for 1 Emerald |  |
| 1 | Rail | 8 for 1 Emerald |  |
| 1 | Stone pressure plate | 4 for 1 Emerald |  |
| 2 | Repeater | 2 for 1 Emerald |  |
| 2 | Comparator | 1 Emerald |  |
| 2 | Piston | 1 Emerald |  |
| 2 | Observer | 1 Emerald |  |
| 2 | Hopper | 2 Emeralds |  |
| 2 | Dispenser | 1 Emerald |  |
| 2 | Dropper | 2 for 1 Emerald |  |
| 2 | Minecart | 2 Emeralds |  |
| 2 | Powered rail | 2 for 1 Emerald |  |
| 2 | Detector rail | 2 for 1 Emerald |  |
| 2 | Activator rail | 2 for 1 Emerald |  |
| 3 | Sticky piston | 2 Emeralds |  |
| 3 | Redstone lamp | 1 Emerald |  |
| 3 | Daylight detector | 1 Emerald |  |
| 3 | Target | 1 Emerald |  |
| 3 | Note block | 4 for 1 Emerald |  |
| 3 | Tripwire hook | 4 for 1 Emerald |  |
| 4 | Slime block | 3 Emeralds |  |
| 4 | Crafter | 3 Emeralds |  |
| 4 | Tnt | 2 Emeralds |  |

## Farmer

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Wheat | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | Carrot | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | Potato | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | Beetroot | **buys** 8 for 1 Emerald | daily demand 32 |
| 1 | Wheat seeds | 16 for 1 Emerald |  |
| 1 | Beetroot seeds | 16 for 1 Emerald |  |
| 1 | Bone meal | 16 for 1 Emerald |  |
| 2 | Pumpkin | **buys** 4 for 1 Emerald | daily demand 16 |
| 2 | Melon slice | **buys** 32 for 1 Emerald | daily demand 64 |
| 2 | Pumpkin seeds | 8 for 1 Emerald |  |
| 2 | Melon seeds | 8 for 1 Emerald |  |
| 2 | Oak sapling | 4 for 1 Emerald |  |
| 2 | Sweet berries | 8 for 1 Emerald | half again as many in taiga Villages |
| 3 | Moss block | 8 for 1 Emerald |  |
| 3 | Glow berries | 8 for 1 Emerald |  |
| 3 | Cocoa beans | 8 for 1 Emerald | half again as many in jungle Villages |
| 4 | Nether wart | **buys** 16 for 1 Emerald | daily demand 64 |
| 4 | Crimson fungus | 4 for 1 Emerald |  |
| 4 | Warped fungus | 4 for 1 Emerald |  |
| 5 | Chorus fruit | **buys** 16 for 1 Emerald | daily demand 64 |
| 5 | Torchflower seeds | 4 for 1 Emerald |  |
| 5 | Pitcher pod | 2 for 1 Emerald |  |

## Butcher

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Beef | **buys** 4 for 1 Emerald | daily demand 32 |
| 1 | Porkchop | **buys** 4 for 1 Emerald | daily demand 32 |
| 1 | Mutton | **buys** 4 for 1 Emerald | daily demand 32 |
| 1 | Chicken | **buys** 6 for 1 Emerald | daily demand 32 |
| 1 | Lead | 1 Emerald |  |
| 2 | Rabbit | **buys** 2 for 1 Emerald | daily demand 16 |
| 2 | Dried kelp block | 8 for 1 Emerald |  |
| 3 | Cooked porkchop | 6 for 1 Emerald |  |
| 3 | Cooked mutton | 6 for 1 Emerald |  |

## Fisherman

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Cod | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | Salmon | **buys** 16 for 1 Emerald | daily demand 64 |
| 1 | Fishing rod | 1 Emerald |  |
| 1 | Oak boat | 1 Emerald |  |
| 1 | Campfire | 1 Emerald |  |
| 2 | Pufferfish | **buys** 8 for 1 Emerald | daily demand 16 |
| 2 | Tropical fish | **buys** 8 for 1 Emerald | daily demand 16 |
| 3 | Prismarine shard | 8 for 1 Emerald |  |
| 3 | Lily pad | 8 for 1 Emerald | half again as many in swamp Villages |
| 4 | Sea pickle | 4 for 1 Emerald |  |
| 5 | Sponge | 4 Emeralds |  |

## Librarian

| Level | Item | Price | Note |
| ---: | --- | --- | --- |
| 1 | Paper | 16 for 1 Emerald |  |
| 1 | Book | 1 Emerald |  |
| 1 | Efficiency I book | 2 Emeralds |  |
| 1 | Unbreaking I book | 4 Emeralds |  |
| 1 | Lure I book | 2 Emeralds |  |
| 1 | Feather falling I book | 4 Emeralds |  |
| 2 | Silk touch I book | 6 Emeralds |  |
| 2 | Respiration I book | 4 Emeralds |  |
| 2 | Aqua affinity I book | 4 Emeralds |  |
| 2 | Depth strider I book | 4 Emeralds |  |
| 2 | Step assist I book | 4 Emeralds |  |
| 2 | Magnetism I book | 4 Emeralds |  |
| 3 | Name tag | 4 Emeralds |  |
| 3 | Frost walker I book | 6 Emeralds |  |
| 3 | Soul speed I book | 4 Emeralds |  |
| 3 | Harvesting I book | 4 Emeralds |  |
| 3 | Felling I book | 6 Emeralds |  |
| 3 | Excavating I book | 6 Emeralds |  |
| 3 | Smelting I book | 6 Emeralds |  |
| 3 | Reach I book | 6 Emeralds |  |
| 4 | Swift sneak I book | 6 Emeralds |  |
| 4 | Loyalty I book | 8 Emeralds |  |
| 4 | Riptide I book | 6 Emeralds |  |
| 4 | Beheading I book | 6 Emeralds |  |
