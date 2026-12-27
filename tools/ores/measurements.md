# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The veins are in `veins.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how they work.

**The sample:** 8 seeds, with 20,808 Nether chunks and 9,248 in the Overworld. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about 35% as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).

## How far you walk between veins

Counted along 1,478,640 blocks of simulated walks. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within 32 blocks. These are the ores the biome favours, except gold, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.

| Biome | Ore | Blocks between veins |
| --- | --- | --- |
| Basalt deltas | Diamond | 117 ±23% |
| Basalt deltas | Any of the six | 33 |
| Crimson forest | Iron | 43 ±18% |
| Crimson forest | Redstone | 43 ±25% |
| Crimson forest | Any of the six | 16 |
| Warped forest | Copper | 42 ±87% |
| Warped forest | Lapis | 48 ±89% |
| Warped forest | Any of the six | 15 |
| Soul sand valley | Coal | 25 ±17% |
| Soul sand valley | Any of the six | 17 |
| Nether wastes | Any of the six | 35 |

How far they can see changes it a lot. For Diamonds in the deltas it's 159 if they notice one from 24 blocks and 73 if they notice one from 48 blocks.

## How hard veins are to reach

The distance from someone's eyes to the nearest showing block of a vein, when they stand on ground they can walk around on. Ledges and islands under 200 blocks don't count, and lava isn't ground. They can mine up to 4.5 blocks away.

| Veins | Mined from the ground | Up to 12 blocks away | Further |
| --- | --- | --- | --- |
| Any of the six | 57% | 22% | 22% |
| Diamond | 40% | 28% | 33% |

## What you find in 1,000 blocks

Walking takes all of every vein you see. A tunnel is 1 wide and 2 high, and takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.

| Ore | Tunnel at home | Walk in the Nether | Tunnel in the Nether (y 45) |
| --- | --- | --- | --- |
| Diamond, basalt deltas | 33 ±10% (y -59) | 32 ±24% | 5.4 ±147% |
| Iron, crimson forest | 108 ±9% (y 16) | 115 ±18% | 16 ±51% |
| Redstone, crimson forest | 79 ±6% (y -59) | 96 ±22% | 15 ±36% |
| Copper, warped forest | 147 ±56% (y 45) | 151 ±71% | 18 ±68% |
| Lapis, warped forest | 23 ±14% (y 0) | 74 ±87% | 12 ±58% |
| Coal, soul sand valley | 198 ±38% (y 45) | 616 ±21% | 98 ±56% |

## Ore in a chunk

All of it, and in brackets the part open to the air.

| Ore | Overworld | Basalt deltas | Crimson forest | Warped forest | Soul sand valley | Nether wastes |
| --- | --- | --- | --- | --- | --- | --- |
| Diamond | 24 (0.26) | 5.3 (1.4) | 3.1 (0.22) | 3.4 (0.25) | 3.2 (0.22) | 3.0 (0.22) |
| Iron | 78 (2.5) | 7.8 (0.55) | 14 (4.0) | 8.3 (0.63) | 7.3 (0.55) | 7.2 (0.51) |
| Redstone | 36 (0.94) | 6.6 (0.46) | 12 (3.4) | 7.0 (0.45) | 6.3 (0.42) | 6.1 (0.45) |
| Copper | 82 (2.0) | 9.5 (0.70) | 8.9 (0.65) | 18 (4.2) | 8.9 (0.63) | 8.9 (0.64) |
| Lapis | 23 (0.31) | 5.7 (0.43) | 5.5 (0.39) | 11 (2.8) | 5.3 (0.39) | 5.3 (0.37) |
| Coal | 77 (0.86) | 26 (1.8) | 24 (1.8) | 27 (1.8) | 43 (10) | 24 (1.7) |
| Gold | 25 (0.46) | 16 (0.63) | 46 (2.6) | 50 (2.7) | 38 (1.1) | 53 (7.1) |
| Quartz |  | 46 (1.8) | 131 (7.7) | 144 (8.0) | 110 (3.0) | 130 (9.2) |
| Ancient Debris |  | 1.6 (0.00) | 1.6 (0.00) | 1.6 (0.00) | 1.4 (0.00) | 1.5 (0.00) |

**Veins.** How many a chunk has, and the average blocks in one:

| Ore | Overworld | Nether |
| --- | --- | --- |
| Diamond, basalt deltas | 5.75 of 4 | 1.13 of 5 |
| Iron, crimson forest | 15.30 of 5 | 2.48 of 6 |
| Redstone, crimson forest | 6.80 of 5 | 2.50 of 5 |
| Copper, warped forest | 9.67 of 8 | 2.47 of 7 |
| Lapis, warped forest | 5.02 of 5 | 2.44 of 4 |
| Coal, soul sand valley | 3.85 of 20 | 2.38 of 18 |

**Showing or hidden.** How many veins have a block open to the air, and how much of all their ore is:

|  | Veins that show | Ore that shows |
| --- | --- | --- |
| Our six in the Nether | 28% | 11% |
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

**In the biomes that favour them,** most ore is at the heights people walk at, because the extra veins are on surfaces near the ground:

| Height | Diamond, basalt deltas | Iron, crimson forest | Redstone, crimson forest | Copper, warped forest | Lapis, warped forest | Coal, soul sand valley | Gold, nether wastes |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 112 to 127 | 0.20 | 0.57 | 0.44 | 0.57 | 0.38 | 1.7 | 3.2 |
| 96 to 111 | 0.49 | 1.2 | 0.98 | 1.7 | 0.95 | 3.9 | 7.1 |
| 80 to 95 | 0.81 | 2.0 | 1.8 | 3.0 | 1.7 | 5.8 | 7.0 |
| 64 to 79 | 1.0 | 3.2 | 2.8 | 3.7 | 2.4 | 9.1 | 7.8 |
| 48 to 63 | 1.0 | 3.2 | 2.6 | 3.7 | 2.2 | 8.8 | 8.4 |
| 32 to 47 | 0.74 | 2.1 | 1.8 | 2.5 | 1.5 | 6.8 | 6.9 |
| 16 to 31 | 0.61 | 1.2 | 1.2 | 1.6 | 0.96 | 4.1 | 7.4 |
| 0 to 15 | 0.36 | 0.88 | 0.68 | 0.99 | 0.52 | 2.9 | 5.2 |

**In all the other biomes** the same ores are spread evenly from y 10 to 117, as vanilla's quartz and gold are. There's more where there's more rock:

| Height | Diamond | Iron | Redstone | Copper | Lapis | Coal | Gold |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 112 to 127 | 0.22 | 0.51 | 0.43 | 0.60 | 0.37 | 1.7 | 2.9 |
| 96 to 111 | 0.51 | 1.2 | 1.00 | 1.4 | 0.85 | 3.9 | 6.2 |
| 80 to 95 | 0.40 | 0.91 | 0.79 | 1.1 | 0.65 | 3.1 | 4.6 |
| 64 to 79 | 0.37 | 0.91 | 0.80 | 1.1 | 0.68 | 2.9 | 4.6 |
| 48 to 63 | 0.36 | 0.89 | 0.78 | 1.1 | 0.66 | 3.0 | 4.4 |
| 32 to 47 | 0.38 | 0.88 | 0.76 | 1.1 | 0.64 | 3.0 | 4.3 |
| 16 to 31 | 0.50 | 1.3 | 1.0 | 1.6 | 0.93 | 4.2 | 5.6 |
| 0 to 15 | 0.36 | 0.86 | 0.70 | 1.0 | 0.63 | 2.8 | 4.0 |

**Vanilla's own,** over the whole Nether:

| Height | Quartz | Ancient Debris |
| --- | --- | --- |
| 112 to 127 | 8.6 | 0.05 |
| 96 to 111 | 19 | 0.07 |
| 80 to 95 | 15 | 0.05 |
| 64 to 79 | 15 | 0.05 |
| 48 to 63 | 14 | 0.05 |
| 32 to 47 | 14 | 0.05 |
| 16 to 31 | 18 | 0.66 |
| 0 to 15 | 13 | 0.58 |

## Vanilla's ores stay the same

Blocks in a chunk over the whole Nether, with and without our veins. The nether wastes get more gold on purpose.

| Ore | Vanilla | With our veins |
| --- | --- | --- |
| Ancient Debris | 1.55 ±2% | 1.55 ±2% |
| Quartz | 116.38 ±12% | 116.34 ±12% |
| Gold outside the wastes | 36.67 ±18% | 36.70 ±17% |
| Gold in the wastes | 45.15 ±10% | 53.00 ±9% |

**Blocks of our ore inside structures:** 0, over all 20,808 chunks.

## Estimates

These are guesses about people, built on the counts above.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add 20% to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover 2 blocks a second with every bridge, climb and fight included, and each vein takes 30 seconds to get to. The range is for 1 to 3 blocks a second.
- **Tunnelling the Nether** is counted with netherrack [as hard as stone](../../docs/season-1/nether.md#netherrack). It has the same extra 20% as at home.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.

| Ore blocks an hour | At home | Exploring the Nether | Tunnelling the Nether |
| --- | --- | --- | --- |
| Diamond, with an iron pickaxe | 46 | 148 (90 to 187) | 12 |
| Diamond, with a diamond pickaxe with Efficiency V | 120 | 152 (92 to 194) | 23 |
| Iron, with an iron pickaxe | 230 | 315 (228 to 361) | 36 |
| Iron, with a diamond pickaxe with Efficiency V | 437 | 334 (238 to 386) | 66 |

The basalt deltas are 15% of the Nether in this sample, and finding them takes time that isn't counted here.
