# Nether ore vein measurements

Written by `measure.py`, so edit that and not this page. The candidates are in `candidates.py`, and [the Nether's page](../../docs/season-1/nether.md#overworld-ores) says how the veins work. Which size to use is [still open](../../docs/design-map.md#the-nether).

**The sample:** 8 seeds. Each candidate has 20,808 Nether chunks, and the Overworld has 9,248. "±" is how much one seed differs from another (standard deviation). It's large because the Nether's biomes are, so a square of one seed can have hardly any of one. The figures here are for all the seeds together, which is about 35% as uncertain. Every number is counted in generated chunks, except those under [Estimates](#estimates).

## The candidates

| Candidate | One vein in | Diamonds in one | Iron | Copper or Coal | Gold ore |
| --- | --- | --- | --- | --- | --- |
| Small | 4 chunks | 4 to 7 | 15 to 25 | 20 to 35 | 35 to 55 |
| Medium | 8 chunks | 8 to 14 | 30 to 50 | 40 to 70 | 70 to 110 |
| Large | 8 chunks | 16 to 28 | 60 to 100 | 80 to 140 | 140 to 220 |
| Rare | 32 chunks | 32 to 56 | 120 to 200 | 160 to 280 | 280 to 440 |

## How far you walk between veins

Counted along 1,479,425 blocks of simulated walks for each candidate. The walker goes straight over whatever is there, bridges lava, turns at walls, looks in every direction and finds a vein once there's a clear view of it within 32 blocks. These are the ores the biome favours.

| Biome | Ore | Small | Medium | Large | Rare |
| --- | --- | --- | --- | --- | --- |
| Basalt deltas | Diamond | 256 blocks ±57% | 490 blocks ±62% | 456 blocks ±64% | 2,080 blocks ±97% |
| Basalt deltas | Any of the six | 199 blocks | 383 blocks | 356 blocks | 1,370 blocks |
| Crimson forest | Iron | 471 blocks ±46% | 765 blocks ±52% | 712 blocks ±51% | 3,141 blocks ±87% |
| Crimson forest | Redstone | 421 blocks ±31% | 729 blocks ±60% | 688 blocks ±53% | 2,288 blocks ±93% |
| Crimson forest | Any of the six | 168 blocks | 286 blocks | 268 blocks | 1,033 blocks |
| Warped forest | Copper | 421 blocks ±48% | 694 blocks ±56% | 590 blocks ±62% | 2,052 blocks ±102% |
| Warped forest | Lapis | 623 blocks ±57% | 1,273 blocks ±80% | 1,212 blocks ±71% | 4,138 blocks ±114% |
| Warped forest | Any of the six | 170 blocks | 289 blocks | 264 blocks | 756 blocks |
| Soul sand valley | Coal | 414 blocks ±63% | 667 blocks ±88% | 551 blocks ±75% | 7,470 blocks ±105% |
| Soul sand valley | Any of the six | 307 blocks | 511 blocks | 374 blocks | 1,558 blocks |
| Nether wastes | Any of the six | 501 blocks | 1,136 blocks | 1,067 blocks | 3,627 blocks |

Gold isn't in this table, because a vein that touches vanilla's Nether Gold Ore can't be told apart from it.

## What you find in 1,000 blocks

Walking in the Nether, against a tunnel 1 wide and 2 high at home that takes all of every vein it touches. These are blocks of ore. Redstone, Lapis Lazuli, Copper and Coal drop the same number of items from a block in both places.

| Ore | Tunnel at home | Small | Medium | Large | Rare |
| --- | --- | --- | --- | --- | --- |
| Diamond, basalt deltas | 33 ±10% (y -59) | 21 ±58% | 23 ±66% | 45 ±68% | 21 ±102% |
| Iron, crimson forest | 108 ±9% (y 16) | 43 ±47% | 53 ±52% | 112 ±46% | 41 ±86% |
| Redstone, crimson forest | 79 ±6% (y -59) | 36 ±31% | 43 ±61% | 91 ±53% | 57 ±95% |
| Copper, warped forest | 147 ±56% (y 45) | 60 ±47% | 85 ±55% | 185 ±63% | 116 ±104% |
| Lapis, warped forest | 23 ±14% (y 0) | 18 ±58% | 15 ±72% | 37 ±70% | 22 ±114% |
| Coal, soul sand valley | 198 ±37% (y 45) | 66 ±63% | 78 ±89% | 216 ±83% | 32 ±110% |

**Tunnelling in the Nether finds far less.** Blocks of ore of all six kinds in 1,000 blocks of tunnel, over every biome:

| Height | Small | Medium | Large | Rare |
| --- | --- | --- | --- | --- |
| y 15 | 0.00 | 0.00 | 0.00 | 0.00 |
| y 45 | 6.0 | 7.8 | 20 | 9.0 |
| y 70 | 4.6 | 6.5 | 21 | 13 |

## Ore in a chunk

All of it, and in brackets the part open to the air. The Nether's columns are the medium candidate.

| Ore | Overworld | Basalt deltas | Crimson forest | Warped forest | Soul sand valley | Nether wastes |
| --- | --- | --- | --- | --- | --- | --- |
| Diamond | 24 (0.26) | 0.95 (0.67) | 0.04 (0.03) | 0.06 (0.05) | 0.02 (0.01) | 0.04 (0.03) |
| Iron | 78 (2.5) | 0.20 (0.12) | 1.8 (0.98) | 0.31 (0.18) | 0.08 (0.03) | 0.20 (0.11) |
| Redstone | 36 (0.94) | 0.22 (0.13) | 1.3 (0.71) | 0.29 (0.17) | 0.15 (0.06) | 0.16 (0.09) |
| Copper | 82 (2.0) | 0.37 (0.20) | 0.57 (0.28) | 2.2 (1.1) | 0.16 (0.11) | 0.29 (0.16) |
| Lapis | 23 (0.31) | 0.17 (0.11) | 0.15 (0.09) | 0.67 (0.41) | 0.09 (0.05) | 0.08 (0.05) |
| Coal | 77 (0.86) | 0.40 (0.20) | 0.52 (0.26) | 0.41 (0.18) | 2.0 (0.92) | 0.30 (0.15) |
| Gold | 25 (0.46) | 16 (0.68) | 46 (2.6) | 50 (2.7) | 38 (1.1) | 53 (6.8) |
| Quartz |  | 46 (1.8) | 131 (7.7) | 144 (7.9) | 110 (3.0) | 130 (9.2) |
| Ancient Debris |  | 1.6 (0.00) | 1.6 (0.00) | 1.6 (0.00) | 1.4 (0.00) | 1.5 (0.00) |

**Veins.** How many a chunk has, and the average blocks in one:

| Ore | Overworld | Small | Medium | Large | Rare |
| --- | --- | --- | --- | --- | --- |
| Diamond, basalt deltas | 5.75 of 4 | 0.17 of 5 | 0.09 of 11 | 0.09 of 22 | 0.02 of 43 |
| Iron, crimson forest | 15.30 of 5 | 0.10 of 20 | 0.05 of 40 | 0.05 of 79 | 0.01 of 151 |
| Redstone, crimson forest | 6.80 of 5 | 0.09 of 16 | 0.04 of 31 | 0.04 of 63 | 0.01 of 123 |
| Copper, warped forest | 9.67 of 8 | 0.08 of 27 | 0.04 of 54 | 0.04 of 106 | 0.01 of 214 |
| Lapis, warped forest | 5.02 of 5 | 0.08 of 11 | 0.03 of 21 | 0.03 of 45 | 0.01 of 89 |
| Coal, soul sand valley | 3.85 of 20 | 0.08 of 27 | 0.04 of 54 | 0.04 of 105 | 0.01 of 195 |

## Vanilla's ores stay the same

Blocks in a chunk over the whole Nether, with and without our veins. Gold leaves out the nether wastes, which get more on purpose.

| Ore | Vanilla | Small | Medium | Large | Rare |
| --- | --- | --- | --- | --- | --- |
| Ancient Debris | 1.55 ±2% | 1.55 ±2% | 1.55 ±2% | 1.55 ±2% | 1.55 ±2% |
| Quartz | 116.39 ±12% | 116.38 ±12% | 116.37 ±12% | 116.36 ±12% | 116.37 ±12% |
| Gold | 36.66 ±18% | 36.82 ±17% | 36.74 ±18% | 36.82 ±18% | 36.79 ±18% |
| Gold in the wastes | 45.1 | 52.8 | 52.5 | 60.0 | 52.6 |

**Blocks of our ore inside structures:** 0, over all 83,232 chunks.

## Estimates

These are guesses about people built on the counts above, so trust the comparison between candidates more than the numbers.

- **At home** you strip mine at y -59 for Diamonds and y 16 for Iron, and torches, lava and gravel add 20% to the digging.
- **In the Nether** you're already in the basalt deltas for Diamonds, or a crimson forest for Iron. You cover 2 blocks a second with every bridge, climb and fight included, and each vein takes 30 seconds to get to. The range is for 1 to 3 blocks a second.
- **Nobody dies,** and nobody uses Fortune, which multiplies both sides the same.

| Ore blocks an hour | At home | Small | Medium | Large | Rare |
| --- | --- | --- | --- | --- | --- |
| Diamond, with an iron pickaxe | 46 | 119 (67 to 161) | 142 (77 to 199) | 263 (145 to 362) | 141 (73 to 205) |
| Diamond, with a diamond pickaxe with Efficiency V | 120 | 122 (68 to 166) | 146 (78 to 206) | 276 (149 to 387) | 145 (74 to 213) |
| Iron, with an iron pickaxe | 230 | 252 (138 to 347) | 319 (173 to 444) | 612 (348 to 819) | 264 (139 to 379) |
| Iron, with a diamond pickaxe with Efficiency V | 437 | 264 (142 to 370) | 339 (179 to 482) | 688 (372 to 961) | 278 (142 to 407) |

The basalt deltas are 15% of the Nether in this sample, and finding them takes time that isn't counted here.

**How the range of sight changes it.** Blocks between Diamond veins in the deltas, if you notice a vein from further away or only from close by:

| Sight | Small | Medium | Large | Rare |
| --- | --- | --- | --- | --- |
| 24 blocks | 375 | 673 | 647 | 2,887 |
| 32 blocks | 256 | 490 | 456 | 2,080 |
| 48 blocks | 149 | 280 | 262 | 1,058 |
