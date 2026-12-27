# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The veins are in `veins.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how they work.

**The sample:** 8 seeds, with 20,808 Nether chunks and 9,248 in the Overworld. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about 35% as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).

## How far you walk between veins

Counted along 1,478,577 blocks of simulated walks. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within 32 blocks. These are the ores the biome favours, except gold, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.

| Biome | Ore | Blocks between veins |
| --- | --- | --- |
| Basalt deltas | Diamond | 78 ±30% |
| Basalt deltas | Any of the six | 29 |
| Crimson forest | Iron | 77 ±22% |
| Crimson forest | Redstone | 73 ±20% |
| Crimson forest | Any of the six | 23 |
| Warped forest | Copper | 57 ±39% |
| Warped forest | Lapis | 79 ±26% |
| Warped forest | Any of the six | 20 |
| Soul sand valley | Coal | 29 ±11% |
| Soul sand valley | Any of the six | 18 |
| Nether wastes | Any of the six | 35 |

How far they can see changes it a lot. For Diamonds in the deltas it's 116 if they notice one from 24 blocks and 45 if they notice one from 48 blocks.

## How hard veins are to reach

The distance from someone's eyes to the nearest showing block of a vein, when they stand on ground they can walk around on. Ledges and islands under 200 blocks don't count, and lava isn't ground. They can mine up to 4.5 blocks away.

| Veins | Mined from the ground | Up to 12 blocks away | Further |
| --- | --- | --- | --- |
| Any of the six | 40% | 29% | 31% |
| Diamond | 29% | 27% | 44% |

## What you find in 1,000 blocks

Walking takes all of every vein you see. A tunnel is 1 wide and 2 high, and takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.

| Ore | Tunnel at home | Walk in the Nether | Tunnel in the Nether (y 45) |
| --- | --- | --- | --- |
| Diamond, basalt deltas | 33 ±10% (y -59) | 49 ±31% | 24 ±34% |
| Iron, crimson forest | 108 ±9% (y 16) | 60 ±32% | 28 ±89% |
| Redstone, crimson forest | 79 ±6% (y -59) | 54 ±23% | 21 ±31% |
| Copper, warped forest | 147 ±56% (y 45) | 95 ±50% | 40 ±156% |
| Lapis, warped forest | 23 ±14% (y 0) | 46 ±33% | 18 ±43% |
| Coal, soul sand valley | 198 ±38% (y 45) | 413 ±14% | 162 ±26% |

## Ore in a chunk

All of it, and in brackets the part open to the air.

| Ore | Overworld | Basalt deltas | Crimson forest | Warped forest | Soul sand valley | Nether wastes |
| --- | --- | --- | --- | --- | --- | --- |
| Diamond | 24 (0.26) | 26 (2.0) | 3.1 (0.23) | 3.7 (0.26) | 3.1 (0.21) | 3.1 (0.22) |
| Iron | 78 (2.5) | 7.9 (0.60) | 29 (2.1) | 8.1 (0.58) | 7.4 (0.50) | 7.3 (0.51) |
| Redstone | 36 (0.94) | 6.6 (0.50) | 25 (1.8) | 6.8 (0.43) | 6.2 (0.45) | 6.1 (0.43) |
| Copper | 82 (2.0) | 9.8 (0.74) | 9.3 (0.67) | 41 (2.5) | 8.9 (0.63) | 9.0 (0.64) |
| Lapis | 23 (0.31) | 5.6 (0.41) | 5.4 (0.40) | 24 (1.6) | 5.3 (0.36) | 5.3 (0.36) |
| Coal | 77 (0.86) | 26 (1.8) | 24 (1.8) | 26 (1.9) | 96 (6.7) | 23 (1.7) |
| Gold | 25 (0.46) | 16 (0.63) | 46 (2.6) | 50 (2.7) | 38 (1.1) | 81 (5.7) |
| Quartz |  | 46 (1.8) | 131 (7.7) | 144 (7.9) | 110 (3.0) | 130 (9.2) |
| Ancient Debris |  | 1.6 (0.00) | 1.6 (0.00) | 1.6 (0.00) | 1.4 (0.00) | 1.5 (0.00) |

**Veins.** How many a chunk has, and the average blocks in one:

| Ore | Overworld | Nether |
| --- | --- | --- |
| Diamond, basalt deltas | 5.75 of 4 | 4.89 of 5 |
| Iron, crimson forest | 15.30 of 5 | 4.68 of 6 |
| Redstone, crimson forest | 6.80 of 5 | 4.69 of 5 |
| Copper, warped forest | 9.67 of 8 | 5.25 of 8 |
| Lapis, warped forest | 5.02 of 5 | 5.07 of 5 |
| Coal, soul sand valley | 3.85 of 20 | 4.90 of 20 |

**Showing or hidden.** How many veins have a block open to the air, and how much of all their ore is:

|  | Veins that show | Ore that shows |
| --- | --- | --- |
| Our six in the Nether | 19% | 7% |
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
| 112 to 127 | 1.7 | 2.0 | 1.8 | 2.6 | 1.5 | 6.8 |
| 96 to 111 | 4.0 | 4.5 | 3.9 | 6.7 | 3.9 | 15 |
| 80 to 95 | 3.3 | 3.4 | 2.9 | 5.8 | 3.4 | 12 |
| 64 to 79 | 3.3 | 3.7 | 3.1 | 5.5 | 3.3 | 12 |
| 48 to 63 | 3.2 | 3.6 | 3.1 | 4.9 | 2.9 | 12 |
| 32 to 47 | 3.0 | 3.6 | 3.0 | 4.6 | 2.7 | 11 |
| 16 to 31 | 4.7 | 5.0 | 4.1 | 6.2 | 3.7 | 16 |
| 0 to 15 | 2.9 | 3.3 | 2.9 | 4.3 | 2.3 | 11 |

## Vanilla's ores stay the same

Blocks in a chunk over the whole Nether, with and without our veins. The nether wastes get more gold on purpose.

| Ore | Vanilla | With our veins |
| --- | --- | --- |
| Ancient Debris | 1.55 ±2% | 1.55 ±2% |
| Quartz | 116.37 ±12% | 116.35 ±12% |
| Gold outside the wastes | 36.67 ±17% | 36.86 ±17% |
| Gold in the wastes | 45.15 ±10% | 80.72 ±10% |

**Blocks of our ore inside structures:** 0, over all 20,808 chunks.

## Estimates

These are guesses about people, built on the counts above.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add 20% to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover 2 blocks a second with every bridge, climb and fight included, and each vein takes 30 seconds to get to. The range is for 1 to 3 blocks a second.
- **Tunnelling the Nether** is counted with netherrack [as hard as stone](../../docs/season-1/nether.md#netherrack). It has the same extra 20% as at home.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.

| Ore blocks an hour | At home | Exploring the Nether | Tunnelling the Nether |
| --- | --- | --- | --- |
| Diamond, with an iron pickaxe | 46 | 189 (123 to 230) | 54 |
| Diamond, with a diamond pickaxe with Efficiency V | 120 | 196 (126 to 240) | 101 |
| Iron, with an iron pickaxe | 230 | 227 (149 to 275) | 64 |
| Iron, with a diamond pickaxe with Efficiency V | 437 | 237 (153 to 289) | 119 |

The basalt deltas are 15% of the Nether in this sample, and finding them takes time that isn't counted here.
