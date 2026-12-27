# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The veins are in `veins.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how they work.

**The sample:** 8 seeds, with 20,808 Nether chunks and 9,248 in the Overworld. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about 35% as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).

## How far you walk between veins

Counted along 1,480,477 blocks of simulated walks. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within 32 blocks. These are the ores the biome favours, except gold, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.

| Biome | Ore | Blocks between veins |
| --- | --- | --- |
| Basalt deltas | Diamond | 573 ±39% |
| Basalt deltas | Any of the six | 391 |
| Crimson forest | Iron | 1,259 ±62% |
| Crimson forest | Redstone | 905 ±40% |
| Crimson forest | Any of the six | 374 |
| Warped forest | Copper | 885 ±54% |
| Warped forest | Lapis | 1,013 ±56% |
| Warped forest | Any of the six | 325 |
| Soul sand valley | Coal | 645 ±107% |
| Soul sand valley | Any of the six | 549 |
| Nether wastes | Any of the six | 1,037 |

How far they can see changes it a lot. For Diamonds in the deltas it's 801 if they notice one from 24 blocks and 342 if they notice one from 48 blocks.

## How hard veins are to reach

The distance from someone's eyes to the nearest showing block of a vein, when they stand on ground they can walk around on. Ledges and islands under 200 blocks don't count, and lava isn't ground. They can mine up to 4.5 blocks away.

| Veins | Mined from the ground | Up to 12 blocks away | Further |
| --- | --- | --- | --- |
| Any of the six | 60% | 28% | 12% |
| Diamond | 41% | 31% | 27% |

## What you find in 1,000 blocks

Walking in the Nether, against a tunnel 1 wide and 2 high at home that takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.

| Ore | Tunnel at home | Walk in the Nether |
| --- | --- | --- |
| Diamond, basalt deltas | 33 ±10% (y -59) | 19 ±36% |
| Iron, crimson forest | 108 ±9% (y 16) | 31 ±65% |
| Redstone, crimson forest | 79 ±6% (y -59) | 36 ±45% |
| Copper, warped forest | 147 ±56% (y 45) | 60 ±56% |
| Lapis, warped forest | 23 ±14% (y 0) | 23 ±56% |
| Coal, soul sand valley | 198 ±38% (y 45) | 87 ±108% |

**Tunnelling in the Nether finds far less.** Blocks of ore of all six kinds in 1,000 blocks of tunnel, over every biome: 0.00 at y 15, 10 at y 45, 13 at y 70.

## Ore in a chunk

All of it, and in brackets the part open to the air.

| Ore | Overworld | Basalt deltas | Crimson forest | Warped forest | Soul sand valley | Nether wastes |
| --- | --- | --- | --- | --- | --- | --- |
| Diamond | 24 (0.26) | 1.0 (0.74) | 0.04 (0.03) | 0.07 (0.04) | 0.01 (0.00) | 0.03 (0.02) |
| Iron | 78 (2.5) | 0.28 (0.18) | 1.6 (0.77) | 0.26 (0.13) | 0.06 (0.02) | 0.18 (0.10) |
| Redstone | 36 (0.94) | 0.18 (0.12) | 1.4 (0.67) | 0.26 (0.10) | 0.10 (0.04) | 0.17 (0.10) |
| Copper | 82 (2.0) | 0.27 (0.18) | 0.46 (0.21) | 2.6 (1.2) | 0.20 (0.07) | 0.29 (0.15) |
| Lapis | 23 (0.31) | 0.10 (0.07) | 0.15 (0.08) | 0.94 (0.49) | 0.10 (0.05) | 0.09 (0.06) |
| Coal | 77 (0.86) | 0.39 (0.22) | 0.45 (0.20) | 0.47 (0.21) | 2.6 (1.1) | 0.35 (0.18) |
| Gold | 25 (0.46) | 16 (0.68) | 46 (2.6) | 50 (2.7) | 38 (1.1) | 53 (7.0) |
| Quartz |  | 46 (1.8) | 131 (7.7) | 144 (7.9) | 110 (3.0) | 130 (9.2) |
| Ancient Debris |  | 1.6 (0.00) | 1.6 (0.00) | 1.6 (0.00) | 1.4 (0.00) | 1.5 (0.00) |

**Veins.** How many a chunk has, and the average blocks in one:

| Ore | Overworld | Nether |
| --- | --- | --- |
| Diamond, basalt deltas | 5.75 of 4 | 0.09 of 11 |
| Iron, crimson forest | 15.30 of 5 | 0.04 of 40 |
| Redstone, crimson forest | 6.80 of 5 | 0.04 of 32 |
| Copper, warped forest | 9.67 of 8 | 0.05 of 54 |
| Lapis, warped forest | 5.02 of 5 | 0.04 of 22 |
| Coal, soul sand valley | 3.85 of 20 | 0.05 of 55 |

**Showing or hidden.** How many veins have a block open to the air, and how much of all their ore is:

|  | Veins that show | Ore that shows |
| --- | --- | --- |
| Our six in the Nether | 100% | 51% |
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

**In the Nether** every ore is most common in the middle, away from the lava sea and the roof:

| Height | Diamond, basalt deltas | Iron, crimson forest | Redstone, crimson forest | Copper, warped forest | Lapis, warped forest | Coal, soul sand valley |
| --- | --- | --- | --- | --- | --- | --- |
| 112 to 127 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
| 96 to 111 | 0.01 | 0.02 | 0.02 | 0.05 | 0.01 | 0.03 |
| 80 to 95 | 0.25 | 0.44 | 0.29 | 0.59 | 0.26 | 0.45 |
| 64 to 79 | 0.32 | 0.51 | 0.47 | 0.95 | 0.31 | 0.81 |
| 48 to 63 | 0.30 | 0.50 | 0.44 | 0.66 | 0.24 | 0.90 |
| 32 to 47 | 0.13 | 0.17 | 0.15 | 0.35 | 0.11 | 0.37 |
| 16 to 31 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.02 |

## Vanilla's ores stay the same

Blocks in a chunk over the whole Nether, with and without our veins. The nether wastes get more gold on purpose.

| Ore | Vanilla | With our veins |
| --- | --- | --- |
| Ancient Debris | 1.55 ±2% | 1.55 ±2% |
| Quartz | 116.37 ±12% | 116.40 ±12% |
| Gold outside the wastes | 36.66 ±17% | 36.78 ±17% |
| Gold in the wastes | 45.15 ±10% | 53.17 ±10% |

**Blocks of our ore inside structures:** 0, over all 20,808 chunks.

## Estimates

These are guesses about people, built on the counts above.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add 20% to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover 2 blocks a second with every bridge, climb and fight included, and each vein takes 30 seconds to get to. The range is for 1 to 3 blocks a second.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.

| Ore blocks an hour | At home | In the Nether |
| --- | --- | --- |
| Diamond, with an iron pickaxe | 46 | 121 (64 to 170) |
| Diamond, with a diamond pickaxe with Efficiency V | 120 | 123 (65 to 175) |
| Iron, with an iron pickaxe | 230 | 204 (107 to 291) |
| Iron, with a diamond pickaxe with Efficiency V | 437 | 211 (109 to 307) |

The basalt deltas are 15% of the Nether in this sample, and finding them takes time that isn't counted here.
