# Season 1: the Nether

The Nether as a place to explore, work and live in, once [the Nether Stronghold](nether-stronghold.md) has opened the way. Anything that no Season 1 page covers is vanilla, terrain generation included. [The design map](../design-map.md#the-nether) has what's agreed but not built.

Background: [vanilla's reasons to go and Nether mods](../research/nether-overhauls.md).

## Overworld ores

Coal, Iron, Copper, Redstone, Lapis Lazuli and Diamond Ore also generate in the Nether, in veins of vanilla's sizes. The choice is safe mining at home or a bigger payout in danger, and exploring beats strip mining.

- **Every biome has all six,** placed as vanilla's ores are: anywhere in the rock from y 10 to 117, whether or not they show. Each chunk gets 2 tries at each ore and 1 at Diamonds. About 4 in 10 place nothing, because they start in the air.
- **Each biome has extra of its favourites, on surfaces players can get to.** Each chunk gets 2 more tries at each of them, or 1 at Diamonds in the deltas. These veins start on a wall, floor or ceiling with ground at most 8 blocks below, most often around y 64. They're never over lava, and hardly ever near the roof.
- **Exploring beats strip mining.** Nearly all the extra veins show, so walking finds them and a tunnel finds much less than at home. This counts on netherrack being [as hard as stone](#netherrack). The [measurements](../../tools/ores/measurements.md) compare both with mining at home.
- **No ore has a depth of its own.** The whole Nether is deep, so the biome says what to look for and depth doesn't.
- **The ore is the same as at home.** It drops the same with every enchantment, needs the same pickaxe and smelts the same. How often you find it is the bonus: double drops would reward tunnelling just as much, and Fortune would multiply them.

The favourites:

| Biome | Favours |
| --- | --- |
| Basalt deltas | Diamonds, so players in iron have a reason to risk it. Vanilla's quartz and gold are scarcest here, because they only replace netherrack |
| Crimson forest | Iron and Redstone |
| Warped forest | Copper and Lapis Lazuli |
| Soul sand valley | Coal |
| Nether wastes | Extra gold, in veins of vanilla's Nether Gold Ore |

- **No Emeralds.** They come mostly from Village quests.
- **Only the nether wastes get more gold.** Vanilla's Ancient Debris, quartz and gold are otherwise as they were, and so is the terrain.
- **Veins replace netherrack, basalt, blackstone, soul sand, soul soil and nylium,** so they show on the ground of every biome. They keep at least 5 blocks away from structures, such as a Bastion, a Fortress or the arena.
- **Only new chunks have them.**
- **Villagers don't buy ore,** as everywhere, so none of it turns into Emeralds.

**Watch in the playtest:** whether players in iron go to the deltas for Diamonds, whether they still strip mine at home afterwards, and where they die doing it.

**Code:** `ore/`. The placement is data, in `worldgen/feature/ore_vein/`, `worldgen/placed_feature/ore_veins/` and the `nether_ore_replaceables` block tag. `OnReachableSurface` finds the places for the extra veins, and `OutsideStructures` keeps all of them out of structures. `tools/ores/veins.py` writes the data, `measure.py` counts the ore in generated chunks, and `build.py` makes the textures, loot tables, recipes and tags.

## Blue Ice waters farmland

Water can't be placed in the Nether, so vanilla farmland there stays dry and crops grow slowly.

- **Blue Ice within 2 blocks waters farmland,** sideways or diagonally, level with it or one block above. Water still reaches 4 blocks, at the same heights.
- **One block waters a 5x5,** itself in the middle, so 24 crops. Water does 80.
- **Only Blue Ice.** Ice and Packed Ice don't count.
- **It works in every dimension,** because a rule that only held in the Nether would be harder to learn.
- **Everything else is vanilla:** how fast farmland gets wet and dries out, how fast crops grow, and trampling. Sugar Cane still needs real water beside it.

**Code:** `FarmlandMixin`. It looks for Blue Ice only when vanilla found no water.

## Netherrack

**Netherrack, Crimson Nylium and Warped Nylium take as long to mine as stone, and blow up as easily as in vanilla.** Strip-mining netherrack was the way to get Netherite. Slower digging makes TNT worth carrying.

| Blocks a second with a diamond pickaxe | At vanilla's hardness | Now |
| --- | ---: | ---: |
| No enchantments | 2.5 | 1.7 |
| Efficiency V | 20 | 2.5 |
| Efficiency V and Excavating | 180 (3×3) | 16 (3×3) |
| Efficiency V and Haste II | 20 | 20 |
| Efficiency V, Excavating and Haste II | 180 (3×3) | 180 (3×3) |

- **Haste II brings the old speed back,** at the same point as [for stone](enchanting/README.md#why-the-prices-look-like-this). It comes from a [beacon](beacons/README.md).
- **One buried TNT clears about 255 netherrack,** as in vanilla, against 25 stone. Ancient Debris survives the blast.
- **Everything else is vanilla,** such as what they drop and that they need a pickaxe.
- **The ones players place are as hard,** the one exception to [building blocks never getting harder](../design-map.md#eras-and-strongholds).
- **Excavating takes different neighbours,** because it leaves blocks clearly harder than the one you mine. Mining netherrack or nylium now takes the blackstone, basalt and nether bricks next to it. Mining something soft, such as a magma block, now leaves the netherrack.

**An estimate of what each way uncovers,** which is what finds Ancient Debris. It counts blocks mined, blasted or left showing, from the speeds above, walking pace (4.3 blocks a second) and rows of TNT measured in the game. The 1.5 seconds to place and light each TNT, and 0.25 a block to walk back through, are guesses.

| With Efficiency V | Blocks seen a second |
| --- | ---: |
| 1×2 tunnel, at vanilla's hardness or with Haste II | 34 |
| 1×2 tunnel now | 10 |
| 3×3 tunnel with Excavating, at vanilla's hardness or with Haste II | 90 |
| 3×3 tunnel with Excavating now | 38 |
| 1×2 tunnel now, with TNT every 6 blocks | 90 |
| The same with Haste II | 160 |

So blasting is well ahead for most players. Someone with Excavating and a Haste II beacon in range can tunnel at the old speed, and it costs no TNT.

**Watch in the playtest:** whether players blast for Netherite, or carry a beacon to go on tunnelling.

**Code:** `HardNetherrackMixin`, on both the client and the server.

## Mobs that hit harder

The Nether's mobs hit players 1.5 times as hard, so that Netherite is worth getting, and Diamond is for whoever arrives in Iron. Gear isn't weaker in the Nether. The change is on the mobs' side.

- **Who:** Blazes, Ghasts, Hoglins, Zoglins, Magma Cubes, Piglins, Piglin Brutes, Wither Skeletons and Zombified Piglins. Mobs that also live elsewhere, such as Skeletons and Endermen, and the Wither hit as in vanilla.
- **The necromancer's piglins and zombified piglins** count too. His own beam and hexes don't.
- **It goes by mob, not by place.** The zombified piglins in the [Nether Stronghold](nether-stronghold.md) hit harder in the Overworld too.
- **Which hits:** melee and projectiles, with the explosion of a Ghast's fireball. Burning, the Wither effect, Thorns and TNT they set off stay as they are. A fireball a player hits back is the player's, so it isn't increased.
- **Only players feel it.** The mobs' health, their behaviour and what they do to other mobs are vanilla, so farms work the same.
- **It adds to the difficulty.** Hard already multiplies damage to players by 1.5, so a hit there does 2.25 times what it does on Normal in vanilla.
- **Shields and armour see the bigger hit.** A shield still blocks all of it, but wears out faster: 13 durability for a Piglin's golden sword on Normal instead of 9.

Hits a Piglin's golden sword needs to kill, against armour without enchantments:

| | Vanilla, Iron | Now, Iron | Vanilla, Diamond | Now, Diamond |
| --- | --- | --- | --- | --- |
| Normal | 5 | 3 | 9 | 6 |
| Hard | 3 | 2 | 6 | 3 |

**Code:** the `hits_players_harder` entity type tag lists the mobs, and `NetherMobDamageMixin` has the multiplier.

## Netherite armour

**Each piece gives 1 more armour point than vanilla,** so a full set has 24 instead of 20. The target is that Netherite against [the harder hits](#mobs-that-hit-harder) feels like diamond does in vanilla.

What one hit from a Piglin's golden sword takes off a player with 20 health, and how many it needs to kill, without enchantments:

| | Normal | Hard |
| --- | --- | --- |
| Vanilla, Diamond | 2.2, 9 hits | 3.8, 6 hits |
| Now, Netherite | 2.4, 9 hits | 3.6, 6 hits |
| Now, if Netherite had vanilla's 20 points | 3.6, 6 hits | 6.2, 4 hits |

- **Points over 20 count against big hits.** Each hit takes some points out of the sum before what's left is capped at 20, and the extra ones absorb that. Against small hits a full set already blocks vanilla's maximum of 80%, so a second extra point a piece would mostly be wasted.
- **It counts everywhere,** not only in the Nether, and one piece gives its own point.
- **Toughness, knockback resistance and animal armour are vanilla.**
- **Points over 20 show in diamond blue on top of the armour bar,** from the left, with half icons for odd numbers. The bar itself stays vanilla's, with no second row.
- **Netherite made before this has it too,** and so does an [Armored Elytra](getting-around/README.md#armored-elytra) with a Netherite chestplate inside. A piece whose attributes were set by a command keeps them. An Armored Elytra always takes its armour from the chestplate inside.

**Gold armour is the trade-off:** one piece keeps Piglins calm, for more damage from everything else. That's vanilla's own gold armour, unchanged.

**Code:** `armour/NetheriteArmour` changes the items' default attributes, and `ArmourBarMixin` draws the bar. An Armored Elytra saves its armour, so `ArmoredElytraStackMixin` works it out again whenever one is loaded.

## Crates

A small Shulker box you can make once you've found a warped forest. It fills the gap between a Bundle, which holds one stack, and a Shulker box, which holds 27.

- **Recipe:** a chest with 8 Warped Planks round it.
- **It has 9 slots and keeps its contents when broken,** by hand, by an explosion or by a piston. In Creative it drops only if there's something in it. If the item itself burns or is destroyed, the contents spill out.
- **No nesting.** Crates and Shulker boxes can't go inside a crate, and a crate can't go inside a Shulker box or a Bundle, by hand or by hopper, dropper or crafter. Bundles can go inside a crate.
- **It carries its name,** from an anvil, between the item, the block and its screen. The item's tooltip lists what's inside.

It works like a Shulker box in these ways too:

- **Crates don't stack,** even when empty.
- **Pistons break it** instead of moving it.
- **Dispensers place it,** hoppers fill and empty it, and comparators read how full it is.
- **Opening or breaking one near piglins makes them angry,** as with every container.

It differs from one in these:

- **It opens with a block on top,** because it has no lid that moves.
- **An axe is the fastest tool,** since it's wood. Like other Nether wood, it doesn't burn.
- **It only comes in one colour.**

**Per-player loot doesn't apply:** crates don't generate anywhere and can't hold a loot table.

**Watch in the playtest:** whether players carry several, and whether that makes Shulker boxes less of a reason to go to the End. The *Crates Opened* statistic counts how often each player opens one.

**Code:** `crate/`, and `ShulkerBoxNestingMixin` for what goes into a Shulker box by machine. `tools/crate/textures.py` draws its textures.

## The Nether furnace

An ordinary furnace, levelled up with crimson wood and nether bricks. It's one of the things that make the Nether worth living in, and it works in every dimension.

- **Recipe:** a furnace in the middle, crimson planks in the 4 corners and nether bricks (the block) on the 4 sides. The block has crimson corners too.
- **It smelts everything a furnace does, 1.5 times as fast:** 133 ticks (about 6.7 seconds) an item instead of 200.
- **Fuel burns as long as in a furnace, so it does 1.5 times as many items.** Coal does 12 instead of 8.
- **A smoker or blast furnace is still faster at its own job,** at 2 times. Coal does 8 items there, so the Nether furnace is the one that saves fuel.
- **It uses vanilla's furnace recipes,** including any a data pack adds, and behaves like a furnace in every other way: hoppers, comparators, light, the recipe book, statistics, and cats, which sit on it while it's lit.
- **It doesn't replace a furnace in recipes.** Smokers, blast furnaces and minecarts with furnaces still need an ordinary one, so nobody uses it up by mistake.
- **Vanilla's furnace is unchanged.**

**Code:** `nether/NetherFurnace`, and `CatOnNetherFurnaceMixin` for the cats. `tools/nether/furnace.py` draws its textures.
