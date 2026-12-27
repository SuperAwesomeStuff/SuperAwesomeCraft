# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The candidates are in `candidates.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how the veins work. Which heights to use is [still open](../../docs/design-map.md#the-nether).

**The sample:** 8 seeds. Each candidate has 20,808 Nether chunks, and the Overworld has 9,248. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about 35% as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).

## By height

**The candidates** all have one vein in 8 chunks and the same sizes: 40 to 70 Coal, 30 to 50 Iron, 40 to 70 Copper, 24 to 40 Redstone, 16 to 28 Lapis, 8 to 14 Diamond, 70 to 110 Gold. They differ in where the ores are.

- **Even:** any ore at any height above the lava sea.
- **Deep:** Diamonds and Redstone are low, by the lava. The rest are at any height.
- **Layered:** as at home. Diamonds and Redstone are low, by the lava. Lapis and Iron are in the middle, and Copper and Coal are high.
- **Reversed:** Diamonds and Redstone are high, on the ceiling. Copper and Coal are low.

**At home,** blocks of ore in a chunk for every 16 blocks of height. This sample has hardly any mountains, where vanilla puts more Iron and Coal higher up:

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

**In the Nether,** blocks of ore in a chunk of a biome that favours it. The first column is how much of the height is open air, over every biome.

| Height | Open | Diamond, basalt deltas | Iron, crimson forest | Redstone, crimson forest | Copper, warped forest | Lapis, warped forest | Coal, soul sand valley |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 112 to 127 | 4% | 0.04 / 0.00 / 0.00 / 0.08 | 0.14 / 0.14 / 0.04 / 0.04 | 0.06 / 0.00 / 0.00 / 0.13 | 0.04 / 0.04 / 0.14 / 0.00 | 0.06 / 0.06 / 0.02 / 0.02 | 0.27 / 0.27 / 0.28 / 0.00 |
| 96 to 111 | 40% | 0.28 / 0.00 / 0.00 / 0.46 | 0.62 / 0.62 / 0.56 / 0.56 | 0.38 / 0.00 / 0.00 / 0.67 | 0.63 / 0.63 / 0.93 / 0.00 | 0.18 / 0.18 / 0.19 / 0.19 | 0.38 / 0.38 / 0.57 / 0.00 |
| 80 to 95 | 52% | 0.17 / 0.00 / 0.00 / 0.20 | 0.48 / 0.48 / 0.54 / 0.54 | 0.26 / 0.00 / 0.00 / 0.23 | 0.23 / 0.23 / 0.44 / 0.00 | 0.15 / 0.15 / 0.15 / 0.15 | 0.30 / 0.30 / 0.24 / 0.00 |
| 64 to 79 | 51% | 0.14 / 0.06 / 0.06 / 0.00 | 0.22 / 0.22 / 0.31 / 0.31 | 0.26 / 0.16 / 0.16 / 0.00 | 0.39 / 0.39 / 0.01 / 0.23 | 0.10 / 0.10 / 0.15 / 0.14 | 0.54 / 0.54 / 0.01 / 0.14 |
| 48 to 63 | 52% | 0.15 / 0.31 / 0.31 / 0.00 | 0.19 / 0.19 / 0.30 / 0.30 | 0.17 / 0.35 / 0.35 / 0.00 | 0.51 / 0.51 / 0.00 / 0.68 | 0.08 / 0.08 / 0.14 / 0.14 | 0.20 / 0.20 / 0.00 / 0.34 |
| 32 to 47 | 52% | 0.16 / 0.34 / 0.34 / 0.00 | 0.19 / 0.19 / 0.04 / 0.04 | 0.17 / 0.35 / 0.35 / 0.00 | 0.35 / 0.35 / 0.00 / 0.63 | 0.11 / 0.11 / 0.01 / 0.01 | 0.30 / 0.30 / 0.00 / 0.42 |
| 16 to 31 | 0% | 0.00 / 0.01 / 0.01 / 0.00 | 0.00 / 0.00 / 0.00 / 0.00 | 0.00 / 0.00 / 0.00 / 0.00 | 0.00 / 0.00 / 0.00 / 0.00 | 0.00 / 0.00 / 0.00 / 0.00 | 0.03 / 0.03 / 0.00 / 0.03 |

Each cell is even / deep / layered / reversed.

## How far you walk between veins

Counted along 1,482,185 blocks of simulated walks for each candidate. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within 32 blocks. These are the ores the biome favours.

| Biome | Ore | Even | Deep | Layered | Reversed |
| --- | --- | --- | --- | --- | --- |
| Basalt deltas | Diamond | 471 blocks ±52% | 341 blocks ±44% | 293 blocks ±52% | 2,921 blocks ±57% |
| Basalt deltas | Any of the six | 369 blocks | 284 blocks | 258 blocks | 1,027 blocks |
| Crimson forest | Iron | 752 blocks ±43% | 763 blocks ±48% | 935 blocks ±64% | 851 blocks ±59% |
| Crimson forest | Redstone | 734 blocks ±53% | 565 blocks ±23% | 557 blocks ±26% | 2,995 blocks ±97% |
| Crimson forest | Any of the six | 282 blocks | 260 blocks | 320 blocks | 368 blocks |
| Warped forest | Copper | 633 blocks ±54% | 662 blocks ±57% | 4,803 blocks ±116% | 362 blocks ±73% |
| Warped forest | Lapis | 1,184 blocks ±73% | 1,213 blocks ±74% | 1,788 blocks ±77% | 1,689 blocks ±81% |
| Warped forest | Any of the six | 276 blocks | 238 blocks | 444 blocks | 247 blocks |
| Soul sand valley | Coal | 651 blocks ±85% | 670 blocks ±88% | 3,885 blocks ±309% | 684 blocks ±97% |
| Soul sand valley | Any of the six | 506 blocks | 509 blocks | 1,755 blocks | 494 blocks |
| Nether wastes | Any of the six | 1,017 blocks | 927 blocks | 1,378 blocks | 1,058 blocks |

Gold isn't in this table, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.

## What you find in 1,000 blocks

Walking in the Nether, against a tunnel 1 wide and 2 high at home that takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.

| Ore | Tunnel at home | Even | Deep | Layered | Reversed |
| --- | --- | --- | --- | --- | --- |
| Diamond, basalt deltas | 33 ±10% (y -59) | 24 ±56% | 33 ±43% | 38 ±50% | 3.9 ±57% |
| Iron, crimson forest | 108 ±9% (y 16) | 54 ±43% | 53 ±49% | 44 ±70% | 48 ±68% |
| Redstone, crimson forest | 79 ±6% (y -59) | 43 ±54% | 56 ±25% | 57 ±26% | 12 ±103% |
| Copper, warped forest | 147 ±56% (y 45) | 93 ±54% | 90 ±56% | 11 ±143% | 151 ±78% |
| Lapis, warped forest | 23 ±14% (y 0) | 16 ±66% | 16 ±67% | 12 ±75% | 12 ±80% |
| Coal, soul sand valley | 198 ±38% (y 45) | 81 ±86% | 79 ±87% | 16 ±317% | 75 ±83% |

**Tunnelling in the Nether finds far less.** Blocks of ore of all six kinds in 1,000 blocks of tunnel, over every biome:

| Height | Even | Deep | Layered | Reversed |
| --- | --- | --- | --- | --- |
| y 15 | 0.00 | 0.00 | 0.00 | 0.00 |
| y 45 | 7.8 | 8.7 | 3.3 | 6.7 |
| y 70 | 6.5 | 6.0 | 3.4 | 4.5 |

## Ore in a chunk

All of it, and in brackets the part open to the air. The Nether's columns are the even candidate.

| Ore | Overworld | Basalt deltas | Crimson forest | Warped forest | Soul sand valley | Nether wastes |
| --- | --- | --- | --- | --- | --- | --- |
| Diamond | 24 (0.26) | 0.95 (0.67) | 0.04 (0.03) | 0.06 (0.05) | 0.02 (0.01) | 0.04 (0.03) |
| Iron | 78 (2.5) | 0.20 (0.12) | 1.8 (0.98) | 0.32 (0.18) | 0.08 (0.03) | 0.20 (0.11) |
| Redstone | 36 (0.94) | 0.22 (0.14) | 1.3 (0.71) | 0.29 (0.17) | 0.15 (0.06) | 0.16 (0.09) |
| Copper | 82 (2.0) | 0.38 (0.20) | 0.57 (0.28) | 2.2 (1.1) | 0.16 (0.11) | 0.29 (0.16) |
| Lapis | 23 (0.31) | 0.17 (0.11) | 0.15 (0.09) | 0.67 (0.41) | 0.09 (0.05) | 0.08 (0.05) |
| Coal | 77 (0.86) | 0.40 (0.20) | 0.52 (0.26) | 0.41 (0.18) | 2.0 (0.92) | 0.30 (0.15) |
| Gold | 25 (0.46) | 16 (0.67) | 46 (2.6) | 50 (2.7) | 38 (1.1) | 53 (6.8) |
| Quartz |  | 46 (1.8) | 131 (7.7) | 144 (7.9) | 110 (3.0) | 130 (9.2) |
| Ancient Debris |  | 1.6 (0.00) | 1.6 (0.00) | 1.6 (0.00) | 1.4 (0.00) | 1.5 (0.00) |

**Veins.** How many a chunk has, and the average blocks in one:

| Ore | Overworld | Even | Deep | Layered | Reversed |
| --- | --- | --- | --- | --- | --- |
| Diamond, basalt deltas | 5.75 of 4 | 0.09 of 11 | 0.06 of 11 | 0.06 of 11 | 0.07 of 11 |
| Iron, crimson forest | 15.30 of 5 | 0.05 of 40 | 0.05 of 40 | 0.05 of 39 | 0.05 of 39 |
| Redstone, crimson forest | 6.80 of 5 | 0.04 of 31 | 0.03 of 31 | 0.03 of 31 | 0.03 of 32 |
| Copper, warped forest | 9.67 of 8 | 0.04 of 54 | 0.04 of 54 | 0.03 of 52 | 0.03 of 51 |
| Lapis, warped forest | 5.02 of 5 | 0.03 of 21 | 0.03 of 21 | 0.03 of 21 | 0.03 of 21 |
| Coal, soul sand valley | 3.85 of 20 | 0.04 of 54 | 0.04 of 54 | 0.02 of 55 | 0.02 of 55 |

## Vanilla's ores stay the same

Blocks in a chunk over the whole Nether, with and without our veins. Gold leaves out the nether wastes, which get more on purpose.

| Ore | Vanilla | Even | Deep | Layered | Reversed |
| --- | --- | --- | --- | --- | --- |
| Ancient Debris | 1.55 ±2% | 1.55 ±2% | 1.55 ±2% | 1.55 ±2% | 1.55 ±2% |
| Quartz | 116.42 ±12% | 116.37 ±12% | 116.38 ±12% | 116.39 ±12% | 116.40 ±12% |
| Gold | 36.66 ±17% | 36.74 ±18% | 36.76 ±18% | 36.74 ±18% | 36.74 ±18% |
| Gold in the wastes | 45.2 | 52.5 | 52.5 | 52.5 | 52.5 |

**Blocks of our ore inside structures:** 0, over all 83,232 chunks.

## Estimates

These are guesses about people built on the counts above, so trust the comparison between candidates more than the numbers.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add 20% to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover 2 blocks a second with every bridge, climb and fight included, and each vein takes 30 seconds to get to. The range is for 1 to 3 blocks a second.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.

| Ore blocks an hour | At home | Even | Deep | Layered | Reversed |
| --- | --- | --- | --- | --- | --- |
| Diamond, with an iron pickaxe | 46 | 148 (80 to 206) | 190 (106 to 260) | 214 (121 to 289) | 28 (14 to 41) |
| Diamond, with a diamond pickaxe with Efficiency V | 120 | 152 (81 to 214) | 197 (108 to 273) | 223 (123 to 305) | 28 (14 to 41) |
| Iron, with an iron pickaxe | 230 | 325 (177 to 451) | 322 (175 to 448) | 275 (147 to 386) | 298 (161 to 416) |
| Iron, with a diamond pickaxe with Efficiency V | 437 | 345 (183 to 491) | 342 (181 to 487) | 289 (152 to 415) | 314 (165 to 450) |

The basalt deltas are 15% of the Nether in this sample, and finding them takes time that isn't counted here.

**How the range of sight changes it.** Blocks between Diamond veins in the deltas, if you notice a vein from further away or only from close by:

| Sight | Even | Deep | Layered | Reversed |
| --- | --- | --- | --- | --- |
| 24 blocks | 627 | 460 | 400 | 5,517 |
| 32 blocks | 471 | 341 | 293 | 2,921 |
| 48 blocks | 269 | 221 | 193 | 1,150 |
