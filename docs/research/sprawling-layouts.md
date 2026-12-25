# Research: Layouts for Sprawling Complexes

**Status:** background for large generated structures. Gathered December 2026.

- *(measured)*: 1,000 seeds of a Python port of vanilla's piece placement. Its piece boxes matched Mojang's own 26.4 classes on all 200 seeds compared.
- *(modelled)*: openings and walls rebuilt from the code for the same seeds, in solid ground, treating every door as passable. Not checked in game.
- *(code)*: read from the 26.4 classes.
- *(inference)*: our conclusion, not a source's.

Piece sizes and block mix are in [minecraft-building.md](minecraft-building.md#what-vanilla-does). Jigsaw limits are in [vanilla-dungeon-mechanics.md](vanilla-dungeon-mechanics.md#structure-generation).

## Vanilla's Stronghold

| *(measured)* | 10th percentile | Median | 90th percentile |
|---|---|---|---|
| Pieces | 103 | 149 | 212 |
| Rooms (crossings, prisons, libraries, portal) | 19 | 19 | 19 |
| Long side × short side, blocks | 109 × 85 | 134 × 107 | 164 × 130 |
| Furthest reach from the start | 68 | 88 | 114 |
| Height, top to bottom | 25 | 31 | 41 |
| Different floor heights | 8 | 10 | 13 |
| Share of its rectangle that's built on | 29% | 37% | 46% |
| Portal room floor, blocks below sea level | 34 | 65 | 101 |

The furthest reach in any seed was 122 blocks. Depth is against sea level, because the code never looks at the surface.

**Corridors against rooms** *(measured)*: rooms are 13% of pieces but 54% of floor area. That's about seven corridor, turn or stair pieces per room.

**Weights and limits** *(code)*:

| Piece | Weight | Limit |
|---|---|---|
| Straight corridor | 40 | None |
| Left turn, right turn | 20 each | None |
| Portal room | 20 | 1, only deeper than 5 pieces |
| Room crossing | 10 | 6 |
| Library | 10 | 2, only deeper than 4 pieces |
| Prison, straight stairs, spiral stairs | 5 each | 5 each |
| Five-way crossing, chest corridor | 5 each | 4 each, plus a free crossing after the start |

**How it grows** *(code)*:

- A random unfinished piece grows next, so branches spread evenly.
- Each opening gets five weighted draws. The same type is never placed twice in a row.
- **Overlaps:** a new piece's box is tested against every placed box and refused if they overlap. A library retries with a lower ceiling.
- **When nothing fits,** a filler corridor of up to 3 blocks bridges to the piece in the way, if their floors match. It cuts through that piece's wall, which makes nearly all the loops.
- **Limits:** no opening more than 112 blocks from the start on either axis, or past 50 pieces deep.
- **Portal room:** if none was placed, everything is thrown away and rerolled. 2% of seeds needed that *(measured)*.
- **Height** is one random shift of the whole structure at the end.

**Where it goes wrong:**

- **Growth stops when the limited pieces run out**, in 95% of seeds *(measured)*. Every opening left becomes a blank wall.
- **Dead ends:** 26% of exits open on a wall, and 24% of pieces have one connection. Of those, 87% are corridors. A typical Stronghold has only 4 dead ends with a library, portal, prison or chest *(modelled)*.
- **Loops:** the median is 7, but half go round only 5 pieces or fewer. About 3 per Stronghold go round 6 or more *(modelled)*.
- **The portal is close.** The shortest route is 8 pieces and about 75 blocks, so roughly 6% of the place is on it *(modelled)*. The rest is searching.
- **The portal is cut off in 20% of seeds** unless you dig *(modelled)*. The cause is the five-way crossing: when it faces north or west, the code swaps its upper and lower side openings, so a branch can sit behind a solid wall *(code)*. The wiki also reports [hidden rooms behind smooth walls][wiki].

**Nether Fortress** *(measured; port also matched on 200 seeds)*: median 129 pieces over 201 × 162 blocks and 31 tall, with 13 broken bridge ends.

**Jigsaw** *(code)*: keeps a shape of the free space left and subtracts each piece. It tries every template in the pool, in all four rotations, so it gives up far less easily than the Stronghold's five draws. It never joins branches on purpose.

## How other games do it

| Game | Method | Useful numbers |
|---|---|---|
| [Unexplored][ux] | Draws a loop first, then adds locks, detours and themes | 24 main loop types, on about a 5×5 grid of areas. Only [a couple of loops][uxs] per map |
| [Enter the Gungeon][gun] | A hand-made graph per level. Loops are laid out before branches | No room twice. Loop corridors of 4 to 30 tiles |
| [Brogue][brogue] | Attaches rooms one at a time, then cuts doors | A door is added only if the walk between its two sides is over 20 tiles |
| [Diablo][diablo] | A different method per theme: rooms on a spine, split rectangles, caves, mirrored halls | Rejects levels with too little floor, such as under 700 tiles |
| [Spelunky][spel] | Draws the route first, then fills round it | 4×4 rooms. The route goes sideways 80% of the time, down 20% |

**What they share** *(inference)*: the required route comes first, loops are deliberate, and a failed level is thrown away.

**Locks and keys:** a key can be an item, a switch or knowledge. A hard lock needs its key; a soft one is only easier with it ([Unexplored][ux]). Loops allow one-way doors that cut backtracking.

## Making a big place worth exploring

- **Loops give choice.** Branches alone are still linear. Other tools: several entrances, several links between levels, links that skip a level, sub-levels and small height changes ([Alexandrian][alex2]).
- **Too many links ruin it.** If everything connects, "navigation becomes meaningless". Keep some areas far and hard to reach ([Alexandrian][alex3]).
- **People get lost sooner than designers expect.** In one dark game, players got lost within 3 rooms and some quit while backtracking. Levels of 9, 12 and 18 rooms were cut to 6, 9 and 12, and oversized props became landmarks ([CANARI][dark]).
- **Different isn't memorable.** 10,000 bowls of oatmeal can each be unique and still look like "a lot of oatmeal" ([Compton][oat]).
- **Repeated clutter is noticed before repeated walls** ([Burgess][sk]).
- **Pacing:** alternate peaks and calm. Staying at either dulls players ([Davies][pace]).
- **Dead ends** raised frustration in a maze-game thesis ([Utrecht][ut], *unverified*: abstract only).

## Numbers to start from

All *(inference)*, from the evidence above. Tune them by walking the result.

| Aim | Starting value | Why |
|---|---|---|
| Size | 15 to 20 rooms, 110 to 160 blocks across | Vanilla's range. Stays inside 8 chunks |
| Corridor pieces per room | 2 to 4 | Vanilla's 7 is mostly searching |
| Required route | A quarter to a third of rooms | Vanilla's portal is about 75 blocks away |
| Loops | 2 to 4, each at least 6 pieces or 20 blocks round | Shorter ones offer no real choice |
| Dead ends | Each holds something | Most of vanilla's hold nothing |
| Wings | 3 to 5, of 4 to 6 rooms, each with one theme and one landmark | People got lost among 11 to 16 similar rooms |
| Levels | 2 to 4 clear ones, linked in at least two places | Vanilla's 10 floor heights don't read as levels |

**Checks worth automating** *(inference)*: walk from the entrance to every room, count empty dead ends, measure each loop, and reject seeds that fail. Vanilla only checks that the portal room exists, not that anyone can reach it.

## Not verified

- No study was found that tests loops, or room-to-corridor ratio, on players' enjoyment.
- Openings into caves weren't modelled. They would make some cut-off areas reachable.

[wiki]: https://minecraft.wiki/w/Stronghold
[ux]: https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/
[uxs]: https://gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation-
[gun]: https://www.boristhebrave.com/2019/07/28/dungeon-generation-in-enter-the-gungeon
[brogue]: https://anderoonies.github.io/2020/04/07/brogue-generation-2.html
[diablo]: https://www.boristhebrave.com/2019/07/14/dungeon-generation-in-diablo-1/
[spel]: https://tinysubversions.com/spelunkyGen/
[alex2]: https://thealexandrian.net/wordpress/13103/roleplaying-games/xandering-the-dungeon-part-2-xandering-techniques
[alex3]: https://thealexandrian.net/wordpress/13113/roleplaying-games/jaquaying-the-dungeon-part-3-the-philosophy-of-jaquaying
[dark]: https://www.gamedeveloper.com/design/navigation-and-wayfinding-in-a-quot-dark-game-quot-part-1
[oat]: https://galaxykate0.tumblr.com/post/139774965871/so-you-want-to-build-a-generator
[sk]: https://www.gamedeveloper.com/design/skyrim-s-modular-approach-to-level-design
[pace]: https://www.gamedeveloper.com/design/examining-game-pace-how-single-player-levels-tick
[ut]: https://studenttheses.uu.nl/handle/20.500.12932/44561
