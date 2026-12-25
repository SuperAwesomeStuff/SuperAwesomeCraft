# Research: What Popular Structure Mods Do

**Status:** background for any structure the mod generates, alongside [Building Good-Looking Structures](minecraft-building.md). Gathered December 2026. We looked at 104 gallery pictures and parsed the downloads. We played none of the mods.

- *(measured)*: from the `.nbt` templates and JSON files in the download.
- *(simulated)*: from our own rebuild of the jigsaw generator, run 40 to 100 times without terrain. Estimates.
- *(seen)*: from gallery pictures, most of them taken with shaders.
- Why players love a mod is *our inference*.

## The mods

| | Downloads | Licence | Room side, median (range) | Block types per room | Stairs, slabs, walls | Flat run |
|---|---|---|---|---|---|---|
| [YUNG's Strongholds][ybs] | 20.1M | LGPL-3.0 | 13 (7–43) | 13 | 21% | 4 |
| [YUNG's Fortresses][ybnf], halls | 25.0M | LGPL-3.0 | 7 (7–21) | 14 | 27% | 1 |
| [YUNG's Monuments][ybom] | 23.9M | LGPL-3.0 | 35 (15–126) | 16 | 18% | 1 |
| [Dungeons and Taverns Stronghold][dts] | 3.2M | All rights reserved | 15 (7–43) | 11 | 3% | 3 |
| [Towns and Towers][tt], outposts | 19.6M | CC BY-NC-SA | 23 (13–36) | 61 | 23% | 2 |
| [Structory: Towers][st] | 10.5M | Stardust Labs | 11 (11–17) | 23 | 19% | 1 |
| [Moog's Voyager][mvs] | 9.6M | MIT | 17 (7–48) | 33 | 18% | 2 |
| [Explorify][ex] | 10.5M | All rights reserved | 11 (7–33) | 15 | 17% | 2 |
| [Integrated Stronghold][is] | 0.8M | All rights reserved | 28 (11–95) | 42 | 5% | 3 |

*(measured)*, templates at least 7 wide, longer side. The other note defines flat run.

Also used: [Dungeons and Taverns][dt] (22.9M), [YUNG's Dungeons][ybd] (24.2M), [When Dungeons Arise][wda] (11.8M), [Katters][ka] (0.8M) and [Medieval Buildings, Nether][mb] (0.9M). Katters has its own licence, YUNG's is LGPL-3.0 and the rest are All Rights Reserved.

**What the numbers rule out:** neither lots of stairs nor lots of block types is required. Dungeons and Taverns' stronghold is 3% shaped blocks. What they share is short flat runs and many small variations.

## How YUNG's Strongholds sprawls

- **One grid.** Rooms are 6n+1 wide (7, 13, 19, 25, 31) and floors are 8 apart, so nearly everything joins *(measured)*.
- **Corridors are tall and ribbed.** Each segment is 5 wide, about 6 clear, with a post in every corner, and joins the next through a 1-block doorway frame. It uses 6 frames: plain, torches, banner, small, wood door, iron door *(measured)*.
- **It starts at a landmark:** a 31×24×31 hall with a fountain, a hanging light and 22 exits on two levels *(measured)*.
- **A typical one** *(simulated)*: 24 rooms (15 to 36) of 10 kinds, about 220 corridor segments, 145×127 blocks, 47 tall, corridors on 4 floor heights. About one segment in four has a statue.
- **Rooms:** armoury (2 sizes), bunks, crypt, library (2), mess hall, cell block, storeroom, junction, treasure room, trapped corridor, two sealed rooms, portal room, two joke rooms. Connections are straight stairs, spiral stairs over 2 or 3 floors and a double grand stair.
- **Walls repeat every 6 blocks:** a stone-brick pier, then a cobblestone panel or bookshelf between posts. The 35×24×43 library adds galleries round an open middle.
- **Almost no light.** Rooms are built with torches and lanterns, then 90% of torches and 80% of lanterns are removed *(measured)*. The few left make pools of light *(seen)*.
- **Caves break it open.** Blocks aren't placed where a cave already was ([source][ruin]), so damage follows the terrain.

**Two other answers.** Dungeons and Taverns uses a 5-block grid, 253 templates and five themed families (fortress, jail, living quarters, workshop, library) of 23 shapes each. One has about 126 rooms of 56 kinds *(simulated)*. Integrated Stronghold is one hand-planned route of 50 pieces, 242×205 and 112 tall, where only the small side rooms and the maze vary.

## Pacing special rooms

| How | Example |
|---|---|
| Certain, but not near the start | YUNG's portal room: exactly one, at least 8 joins in, about 52 blocks from the centre *(simulated)* |
| Capped | Most big YUNG rooms: 1 or 2 per stronghold |
| Not in every one | Treasure room in about half, grand library in a third *(simulated)* |
| Joke or secret | Weight 1 to 3 against 100, in about 5% *(simulated)* |
| Locked behind depth | YUNG's Fortresses: no side rooms before join 20, none after 28 |
| Dead ends pay off | The same fortresses try a room first when a hall can't continue |
| Fixed climax | Integrated: gate room (26×23×31), then the portal room (61×41×39) |

Except where marked, these are *(measured)* settings. The sealed cell has no opening. The collapse is a sealed 23-tall shaft with skulls, a chest and trapped pressure plates at the bottom.

## Towers and spires

*(measured)*, top to bottom:

- **Pointed roofs start as a mast.** In a dozen roofs, a 1-wide mast of 2 to 6 blocks widens to 3, 5 and 7, staying at each width for 1 to 4 layers, usually 2. That's about one block out per side for every two down.

| Roof | Width × layers |
|---|---|
| Structory temple | 1×4, 3×2, 5×1, then 9 |
| Towns and Towers, swamp | 1×5, 3×2, 5×2, 7×2 |
| Arise, hanging tower | 1×3, 3×2, 5×2, then 11 |

- **The head is wider than the shaft.** Most Structory shafts are 5 to 7 wide with heads of 7 to 11, at 26 to 54 tall. YUNG's keep towers go from 8 to 9 with battlements.
- **Shafts aren't smooth.** Many step 5, 7, 5, 7 every 2 to 4 layers, as balconies, bands or small roofs.
- **The base often flares** by 2 to 4 blocks.
- **Tips are thin blocks:** lightning rod, fence, wall, then full blocks.
- **Dark Nether spires** work as ragged clusters of different heights, lit from behind by lava *(seen, Medieval Buildings)*. Dungeons and Taverns' big dark fort works less well: its ribs vanish at a distance *(seen)*.

## Props

- **Props are small scenes, not single blocks.** They're usually 2 to 5 wide and against a wall. YUNG's Fortresses has 28: fireplaces (one collapsed), a hearth, shelves, broken statues, armour displays, glowstone alcoves, wart beds and obsidian growths.
- **Many options per slot.** Arise's nest has 88 (garden, library and machine sets). Lone Citadel in Dungeons and Taverns has 36 to 48 per room type. Most pools have 3 to 12.
- **Some slots stay empty:** 21 to 44% in YUNG's Dungeons, 53% for Dungeons and Taverns' stronghold loot, 40 to 70% for Towns and Towers' village decor.
- **What appears most:** lanterns, fences, trapdoors as shelves or shutters, chains, banners, candles, flower pots, cauldrons. In YUNG's rooms banners are as common as chests (75% each).
- **Barrels are normal** in small numbers: about 3 barrels and chests per YUNG room.
- **Item frames, armour stands and seats** fill rooms. Integrated's prison has 61 entities.

## Variety and wear

- **Shell plus contents.** YUNG's small dungeon is 6 shells and 10 loot piles. Katters' armoury is about 20 pieces and 46 props.
- **Broken versions are separate pieces.** YUNG's bridges have 18 ruined ends, picked when a bridge can't continue.
- **Block swaps:** 30% mossy, 20% cracked, 5% infested in both strongholds. Across the mods 10 to 40% is normal, almost always within one family.
- **Clutter is thinned too:** 50 to 90% of cobwebs, 30 to 60% of decorated pots.
- **Biome versions** keep the job and change materials and outline. Dungeons and Taverns has 11 fire-watch towers and 13 taverns.

## What works in the pictures *(seen)*

- **One readable idea:** a striped lighthouse, a giant mushroom, a flying tortoise.
- **One bright accent** on a dark mass: the lava arch over YUNG's keep gate, lit seams on Arise's flying nest.
- **Galleries and chandeliers.** Looking down through a room with candles at eye level makes a small footprint feel large.
- **A coloured floor:** Dungeons and Taverns' library has a patterned carpet, Integrated's a long inlaid table.
- **Weaker:** flat, empty ceilings and floors in Dungeons and Taverns' plain rooms.

## Not verified

- Real in-world size, since terrain and caves cut pieces. We didn't simulate YUNG's Fortresses, whose rules depend on height.
- Philip's Ruins: its main download isn't on Modrinth.

[ybs]: https://modrinth.com/mod/yungs-better-strongholds
[ybnf]: https://modrinth.com/mod/yungs-better-nether-fortresses
[ybom]: https://modrinth.com/mod/yungs-better-ocean-monuments
[ybd]: https://modrinth.com/mod/yungs-better-dungeons
[dt]: https://modrinth.com/mod/dungeons-and-taverns
[dts]: https://modrinth.com/mod/dungeons-and-taverns-stronghold-overhaul
[tt]: https://modrinth.com/mod/towns-and-towers
[st]: https://modrinth.com/mod/structory-towers
[mvs]: https://modrinth.com/mod/moogs-voyager-structures
[ex]: https://modrinth.com/mod/explorify
[is]: https://modrinth.com/mod/integrated-stronghold
[wda]: https://modrinth.com/mod/when-dungeons-arise
[ka]: https://modrinth.com/mod/katters-structures
[mb]: https://modrinth.com/mod/medieval-buildings-nether-edition
[ruin]: https://github.com/YUNG-GANG/YUNGs-Better-Strongholds/blob/HEAD/Common/src/main/java/com/yungnickyoung/minecraft/betterstrongholds/world/processor/RuinProcessor.java
