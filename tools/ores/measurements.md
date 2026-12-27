# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The veins are in `veins.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how they work.

**The sample:** 8 seeds, with 20,808 Nether chunks and 9,248 in the Overworld. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about 35% as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).

## How far you walk between veins

Counted along 1,480,545 blocks of simulated walks. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within 32 blocks. These are the ores the biome favours, except gold, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.

| Biome | Ore | Blocks between veins |
| --- | --- | --- |
| Basalt deltas | Diamond | 462 ±95% |
| Basalt deltas | Any of the six | 292 |
| Crimson forest | Iron | 807 ±61% |
| Crimson forest | Redstone | 676 ±41% |
| Crimson forest | Any of the six | 251 |
| Warped forest | Copper | 538 ±61% |
| Warped forest | Lapis | 907 ±47% |
| Warped forest | Any of the six | 199 |
| Soul sand valley | Coal | 767 ±64% |
| Soul sand valley | Any of the six | 619 |
| Nether wastes | Any of the six | 759 |

How far they can see changes it a lot. For Diamonds in the deltas it's 678 if they notice one from 24 blocks and 250 if they notice one from 48 blocks.

## How hard veins are to reach

The distance from someone's eyes to the nearest showing block of a vein, when they stand on ground they can walk around on. Ledges and islands under 200 blocks don't count, and lava isn't ground. They can mine up to 4.5 blocks away.

| Veins | Mined from the ground | Up to 12 blocks away | Further |
| --- | --- | --- | --- |
| Any of the six | 33% | 31% | 36% |
| Diamond | 24% | 25% | 50% |

## What you find in 1,000 blocks

Walking takes all of every vein you see. A tunnel is 1 wide and 2 high, and takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.

| Ore | Tunnel at home | Walk in the Nether | Tunnel in the Nether (y 45) |
| --- | --- | --- | --- |
| Diamond, basalt deltas | 33 ±10% (y -59) | 23 ±90% | 10 ±46% |
| Iron, crimson forest | 108 ±9% (y 16) | 48 ±59% | 45 ±49% |
| Redstone, crimson forest | 79 ±6% (y -59) | 48 ±40% | 31 ±44% |
| Copper, warped forest | 147 ±56% (y 45) | 107 ±64% | 93 ±60% |
| Lapis, warped forest | 23 ±14% (y 0) | 25 ±47% | 14 ±98% |
| Coal, soul sand valley | 198 ±38% (y 45) | 72 ±68% | 105 ±153% |

## Ore in a chunk

All of it, and in brackets the part open to the air.

| Ore | Overworld | Basalt deltas | Crimson forest | Warped forest | Soul sand valley | Nether wastes |
| --- | --- | --- | --- | --- | --- | --- |
| Diamond | 24 (0.26) | 9.4 (0.57) | 0.39 (0.02) | 0.45 (0.03) | 0.26 (0.01) | 0.30 (0.02) |
| Iron | 78 (2.5) | 2.2 (0.12) | 17 (0.83) | 3.5 (0.20) | 1.6 (0.05) | 1.8 (0.12) |
| Redstone | 36 (0.94) | 1.9 (0.12) | 13 (0.64) | 2.5 (0.11) | 1.6 (0.01) | 1.4 (0.07) |
| Copper | 82 (2.0) | 3.3 (0.19) | 4.3 (0.12) | 25 (1.2) | 2.5 (0.06) | 2.6 (0.12) |
| Lapis | 23 (0.31) | 1.3 (0.08) | 1.6 (0.07) | 9.9 (0.36) | 1.1 (0.03) | 1.1 (0.06) |
| Coal | 77 (0.86) | 3.5 (0.20) | 4.1 (0.22) | 4.0 (0.19) | 39 (0.89) | 2.9 (0.14) |
| Gold | 25 (0.46) | 16 (0.66) | 46 (2.6) | 51 (2.8) | 38 (1.1) | 117 (7.2) |
| Quartz |  | 46 (1.8) | 131 (7.7) | 144 (7.9) | 110 (3.0) | 130 (9.2) |
| Ancient Debris |  | 1.6 (0.00) | 1.6 (0.00) | 1.6 (0.00) | 1.4 (0.00) | 1.5 (0.00) |

**Veins.** How many a chunk has, and the average blocks in one:

| Ore | Overworld | Nether |
| --- | --- | --- |
| Diamond, basalt deltas | 5.75 of 4 | 0.86 of 11 |
| Iron, crimson forest | 15.30 of 5 | 0.42 of 40 |
| Redstone, crimson forest | 6.80 of 5 | 0.40 of 32 |
| Copper, warped forest | 9.67 of 8 | 0.45 of 54 |
| Lapis, warped forest | 5.02 of 5 | 0.45 of 22 |
| Coal, soul sand valley | 3.85 of 20 | 0.70 of 55 |

**Showing or hidden.** How many veins have a block open to the air, and how much of all their ore is:

|  | Veins that show | Ore that shows |
| --- | --- | --- |
| Our six in the Nether | 18% | 4% |
| The same six at home | 6% | 2% |
| Diamonds at home | 3% | 1% |
| Nether Quartz Ore | 20% | 6% |
| Vanilla's Nether Gold Ore | 16% | 6% |
| Ancient Debris | 0% | 0% |

## By height

Blocks of ore in a chunk for every 16 blocks of height. **At home** each ore has its own depth. This sample has hardly any mountains, where vanilla puts more Iron and Coal higher up:

| Height | Diamond | Iron | Redstone | Copper | Lapis | Coal | Gold |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 128 to 143 | 0.00 | 0.01 | 0.00 | 0.00 | 0.00 | 0.03 | 0.00 |
| 112 to 127 | 0.00 | 0.17 | 0.00 | 0.00 | 0.00 | 0.56 | 0.00 |
| 96 to 111 | 0.00 | 0.28 | 0.00 | 0.13 | 0.00 | 1.9 | 0.00 |
| 80 to 95 | 0.00 | 0.17 | 0.00 | 0.61 | 0.00 | 3.1 | 0.00 |
| 64 to 79 | 0.00 | 0.14 | 0.00 | 2.4 | 0.00 | 5.4 | 0.00 |
| 48 to 63 | 0.00 | 1.8 | 0.00 | 14 | 1.0 | 19 | 0.00 |
| 32 to 47 | 0.00 | 10 | 0.00 | 25 | 1.9 | 25 | 0.00 |
| 16 to 31 | 0.00 | 20 | 0.00 | 21 | 3.1 | 16 | 1.2 |
| 0 to 15 | 0.59 | 21 | 3.5 | 13 | 4.9 | 6.4 | 3.6 |
| -16 to -1 | 3.7 | 12 | 4.0 | 4.8 | 5.2 | 0.11 | 5.9 |
| -32 to -17 | 5.5 | 5.4 | 3.9 | 0.07 | 3.3 | 0.00 | 6.4 |
| -48 to -33 | 7.1 | 4.1 | 9.0 | 0.00 | 2.1 | 0.00 | 4.2 |
| -64 to -49 | 7.3 | 2.8 | 15 | 0.00 | 1.9 | 0.00 | 3.9 |

**In the Nether** ore is spread evenly from y 10 to 117, as vanilla's quartz and gold are. There's more where there's more rock:

| Height | Diamond, basalt deltas | Iron, crimson forest | Redstone, crimson forest | Copper, warped forest | Lapis, warped forest | Coal, soul sand valley |
| --- | --- | --- | --- | --- | --- | --- |
| 112 to 127 | 0.90 | 1.6 | 1.1 | 1.8 | 0.89 | 4.1 |
| 96 to 111 | 1.4 | 2.9 | 1.9 | 4.5 | 1.7 | 5.9 |
| 80 to 95 | 1.2 | 1.9 | 1.5 | 3.2 | 1.4 | 4.9 |
| 64 to 79 | 1.2 | 2.1 | 1.6 | 3.2 | 1.5 | 4.7 |
| 48 to 63 | 1.1 | 2.2 | 1.6 | 2.9 | 1.1 | 4.6 |
| 32 to 47 | 1.0 | 1.9 | 1.8 | 3.0 | 0.94 | 4.6 |
| 16 to 31 | 1.8 | 2.7 | 2.2 | 3.6 | 1.5 | 6.0 |
| 0 to 15 | 0.81 | 1.4 | 1.2 | 2.3 | 0.90 | 4.0 |

## Vanilla's ores stay the same

Blocks in a chunk over the whole Nether, with and without our veins. The nether wastes get more gold on purpose.

| Ore | Vanilla | With our veins |
| --- | --- | --- |
| Ancient Debris | 1.55 ±2% | 1.55 ±2% |
| Quartz | 116.39 ±12% | 116.38 ±12% |
| Gold outside the wastes | 36.65 ±18% | 37.19 ±17% |
| Gold in the wastes | 45.15 ±10% | 117.39 ±12% |

**Blocks of our ore inside structures:** 0, over all 20,808 chunks.

## Estimates

These are guesses about people, built on the counts above.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add 20% to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover 2 blocks a second with every bridge, climb and fight included, and each vein takes 30 seconds to get to. The range is for 1 to 3 blocks a second.
- **Tunnelling the Nether** is counted as if netherrack were as hard as stone, as [planned](../../docs/design-map.md#the-nether). It has the same extra 20% as at home.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.

| Ore blocks an hour | At home | Exploring the Nether | Tunnelling the Nether |
| --- | --- | --- | --- |
| Diamond, with an iron pickaxe | 46 | 140 (76 to 196) | 24 |
| Diamond, with a diamond pickaxe with Efficiency V | 120 | 144 (77 to 203) | 45 |
| Iron, with an iron pickaxe | 230 | 293 (158 to 409) | 101 |
| Iron, with a diamond pickaxe with Efficiency V | 437 | 309 (163 to 442) | 189 |

The basalt deltas are 15% of the Nether in this sample, and finding them takes time that isn't counted here.
