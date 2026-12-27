# Season 1 Nether

What the mod changes in the Nether itself. The fort and the fight that open it have [their own page](nether-stronghold.md).

## Netherrack

**Netherrack takes as long to mine as stone, and blows up as easily as in vanilla.** Strip-mining it was the way to get Netherite. Slower digging makes TNT worth carrying.

| Blocks a second with a diamond pickaxe | At vanilla's hardness | Now |
| --- | ---: | ---: |
| No enchantments | 2.5 | 1.7 |
| Efficiency V | 20 | 2.5 |
| Efficiency V and Excavating | 180 (3×3) | 16 (3×3) |
| Efficiency V and Haste II, with or without Excavating | As fast as above | As fast as above |

- **Haste II brings the old speed back,** at the same point as [for stone](enchanting/README.md#why-the-prices-look-like-this). It comes from a [beacon](beacons/README.md).
- **One buried TNT clears about 255 netherrack,** as in vanilla, against 25 stone. Ancient Debris survives the blast.
- **Everything else is vanilla,** such as what it drops and that it needs a pickaxe.
- **Netherrack that players place is as hard,** the one exception to [building blocks never getting harder](../design-map.md#eras-and-strongholds).
- **Crimson and Warped Nylium stay soft.** Excavating only takes blocks about as hard as the one you mine, so mining nylium leaves the netherrack next to it. Mining netherrack now takes the blackstone, basalt and nether bricks next to it as well.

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
