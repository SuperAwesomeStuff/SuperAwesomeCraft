# Research: Building Good-Looking Minecraft Structures

**Status:** background for any structure the mod generates. Gathered December 2026.

- *(measured)*: parsed from the 26.4.1 `.nbt` structure templates, before the game joins or weathers them.
- *(code)*: read from the 26.4.1 classes or data files.
- *(weak)*: unsigned or commercial guides. Treat their numbers as rules of thumb.

## What vanilla does

| *(measured)* | Trial Chambers | Ancient City | Bastion | Woodland Mansion |
|---|---|---|---|---|
| Templates | 191 | 58 | 167 | 73 |
| Block types at 1% or more | 6 | 9 | 4 | 17 |
| Share of top 1 / top 3 | 68% / 84% | 26% / 68% | 56% / 96% | 38% / 60% |
| Stairs, slabs and walls | 0.5% | 6.7% | 0.6% | 10.7% |
| Typical flat run of wall | 2 | 3 | 2 | 3 |
| Same block beside it / if shuffled | 87% / 32% | 85% / 18% | 84% / 38% | 88% / 14% |

**Flat run:** half of all full-block wall faces sit in a level stretch this long or shorter before the wall steps, opens or ends. A bare 13-wide room scores 13.

**Trial Chambers** *(measured)*:

- **Five-block bays.** `chamber_1` repeats a 3-wide recess and a 2-wide pier, 1 block deep, round all four walls. 29 of 32 large room and corridor footprint sides are 5n+4 (19, 24, 29, 34).
- **Rooms:** 24×24 to 34×34 outside, 10 to 15 blocks clear. Plain hallways are 3×3 clear.
- **One job per block.** Most floors are oxidized copper with a cut-copper edge, ceilings polished tuff, walls tuff bricks. Copper and chiseled bands run right round the walls.
- **Lights sit in the bays.** `chamber_1` has one bulb centred in most recesses, in rows at Y 3 and Y 13. Six of seven chambers have one per 13 to 18 floor blocks.
- **Ceilings are flat.** Depth comes from walls, columns and floor levels.

**Ancient City** *(measured)*: the centre is 18×41 and 31 tall, with a 22×8 portal frame. City walls have a post every 6 blocks.

**Vanilla's Stronghold** *(code)*, outside width × height × length:

| Corridor | Crossing | Prison | Library | Portal room |
|---|---|---|---|---|
| 5×5×7 | 11×7×11 | 9×5×11 | 14×6 or 11×15 | 11×8×16 |

Its walls are one block thick. Each brick is rolled separately: 45% plain, 30% mossy, 20% cracked, 5% infested.

**What Mojang says:**

- **Trial Chambers** started from every hostile mob's range, speed and health. Columns and uneven ground make mobs split up, and the Atrium gives "a bit of a breather from tight corridors" ([Mojang][tc]).
- **Ancient Cities** were made to feel built for something bigger than a player, with oversized stairs and rooms, and full-block steps ([Mojang][ac]).

## Shape

- **Combine boxes.** Use 3 or 4, with secondary ones a third to half the main one's size and the focal one at least 25% taller or wider ([Craftdex][cd], *weak*).
- **Avoid square footprints.** Use L, T or offset plans where each part has a purpose ([WesterosCraft][wl]).
- **Odd widths give a centre** for a door, light or ridge. Craftdex suggests wall segments of 5, 7 or 9 (*weak*). Vanilla also uses 24 and 34.
- **Large and unbroken looks important; broken up looks human-sized** ([Level Design Book][ldm]).

## Walls

- **Put pillars 1 block forward.** Any wall over 5 wide needs a depth layer. Stairs and slabs add half-block trim ([Craftdex][cd], *weak*).
- **Buttresses** go every 8 to 12 blocks, 2 to 3 deep, tapering upwards ([minecraft.how][ch], *weak*).
- **Depth should look structural:** buttresses, sills, reveals, overhangs. Depth only there to break up a wall "tends to look arbitrary" ([WesterosCraft][we]).
- **Leave plain areas.** Too many stairs and slabs is the commonest beginner mistake ([Raeyzeus][rz]).
- **Real forts are thick.** Fort Point's walls are [5 feet][fp]; Fort Pulaski's are [7 to 11 feet][pu]. That's about 2 to 4 blocks. Their gun rooms (casemates) are repeated arched bays with one opening each.

## Palettes

- **How many:** 4 or 5 blocks for a tower, one each for pillars and back wall and one or two for detail. Huge builds use 15 to 30 ([Raeyzeus][rz]).
- **Split:** 60/30/10 for wall, frame and accent ([Craftdex][cd], *weak*), or 50/30/15/5 for a weathered wall ([Minecraft Gradient][mg], *weak*).
- **Order by brightness first,** then colour, then texture. Skipping a step ("splattering") and patchy spots from a shallow palette ("smallpox") are the classic faults ([WesterosCraft][wg]).
- **Work in patches** at least 2 or 3 blocks wide. Put dark blocks low, in recesses and under overhangs ([Minecraft Gradient][mt], *weak*).
- **Cut blocks mean construction.** Use polished blocks and bricks on edges, pillars and openings, not as weathering (same guide).

**When random mixing works.** Vanilla weathers block by block, but swaps a block for its own cracked version: 30% in Ancient Cities and most Bastion parts *(code)*. Raeyzeus also mixes blocks, all of one colour. Random mixing of different brightnesses is what reads as noise (*our inference*).

## Interiors

- **Ceilings:** beams made of stairs, spanning the room's shorter side ([WesterosCraft][wi]). Vaults use upside-down stairs, with dark ribs on a lighter ceiling ([minecraft.how][ch], *weak*). A barrel vault pushes outwards, so it needs thick walls, buttresses or a neighbouring vault ([Wikipedia][bv]).
- **Height:** 2 blocks feels cramped ([WesterosCraft][wi]). Trial chambers are a third to three quarters as high as they are wide *(measured)*.
- **Floors:** borders and lanes, not scattered blocks ([Minecraft Gradient][mt], *weak*).
- **Lighting:** light important exits most and secondary spaces less, from a believable fixture ([Level Design Book][ldl]).
- **Pacing:** corridors speed players up and open rooms slow them down. Alternate peaks and calm ([Davies][pace]).
- **Corridors:** at least twice the player's width, and that still feels narrow ([Level Design Book][ldk]).
- **Props:** each needs a purpose. Furniture scattered over a large floor rarely looks lived in. Crates only fill space; a barrel with a mug on it suggests a person ([WesterosCraft][wi]).

## Ruins and corruption

- **Vanilla removes chunks, not specks.** Four Ancient City wall pieces have intact and ruined versions. The ruins lose 23 to 73% of their blocks, mostly in 1 to 4 big connected bites; removing as many at random makes 15 to 72 pieces. The upper deck loses 44 to 80%, and what stands is almost unchanged *(measured)*.
- **Rubble:** crushed stone rests at about [45°][ar], or one block up per block out. We found no good source on placing it.
- **Weather where water runs:** openings, corners, bases, eaves ([WesterosCraft][wg]). Moss belongs near soil, water, cracks and shade ([Minecraft Gradient][mg], *weak*).
- **Corruption fades from its source.** Round a Ruined Portal, netherrack is certain for about 7 blocks, then drops through 90, 80, 70, 60 and 40% to 20%. Distance is counted along the grid and shifted once per portal. 7% becomes magma. Columns run down up to 8 blocks, with a 50% chance to continue at each *(code)*.

## Outside

- **Landmarks:** one prominent shape orients players in a large space ([pattern language][pl]).
- **Draw the eye up:** simple shapes and light colours low, stronger colours high ([Grian, via Mojang][gr]).
- **Fit the land.** Step foundations down slopes so no dirt shows under walls ([WesterosCraft][wl]).
- **Spikes and monoliths:** no source gave tested proportions. See also [the waste-site designs](builders-and-warnings.md#marking-nuclear-waste).

## Generating it

**Common faults** in Minecraft's settlement generation contest: the same building everywhere, empty or badly scaled interiors, unreachable floors, floating buildings and bulldozed terrain ([entrants and judges][gd1], [judging study][gd2]). The study says some features should vary per building, and others should be chosen once and kept.

**From Skyrim's dungeon kits** ([Burgess][sk]):

- Module sizes should be multiples of each other, or loops won't close.
- Players notice repeated clutter before repeated architecture.
- Kits at strict right angles "will always feel like a kit".

**Rules or modules?** This split is *our inference*:

| Works as a rule | Needs a hand-made module |
|---|---|
| Bays, piers, bands, trim, floor borders | Portal or boss room, main entrance |
| Barrel vaults, beams, buttresses | Statues, reliefs, unusual silhouettes |
| Lights on the bay grid | Props that tell a story |
| Same-family cracking, distance fade | Vanilla's ruins, which are hand-made variants |
| Collapse as one connected bite | Secrets that break the pattern |

A well-known building generator starts from the overall mass, then adds detail by rules ([CGA shape][cga], abstract only).

[tc]: https://www.minecraft.net/en-us/article/chamber-secrets
[ac]: https://www.minecraft.net/en-us/article/around-block--deep-dark
[rz]: https://www.minecraft.net/en-us/article/raeyzeus-top-5-building-tips
[gr]: https://www.minecraft.net/en-us/article/how-do-mega-builds
[cd]: https://craftdex.net/articles/the-architecture-of-builds
[wl]: https://westeroscraft.com/docs/building/fundamentals/layout-foundation
[we]: https://westeroscraft.com/docs/building/fundamentals/exteriors
[wi]: https://westeroscraft.com/docs/building/fundamentals/interiors
[wg]: https://westeroscraft.com/docs/building/fundamentals/gradients
[mg]: https://minecraftgradient.blog/minecraft-wall-gradient/
[mt]: https://minecraftgradient.blog/minecraft-tuff-gradient/
[ch]: https://minecraft.how/blog/post/build-cathedral-minecraft
[ldm]: https://book.leveldesignbook.com/process/blockout/massing
[ldl]: https://book.leveldesignbook.com/process/lighting
[ldk]: https://book.leveldesignbook.com/process/blockout/metrics
[pace]: https://www.gamedeveloper.com/design/examining-game-pace-how-single-player-levels-tick
[pl]: https://mycours.es/interactivity/a-pattern-language-for-expressive-environments/
[fp]: https://www.nps.gov/places/000/casemates-fort-point-tour.htm
[pu]: https://www.nps.gov/common/uploads/teachers/lessonplans/FOPU_Engineering_Fort_Pulaski_508_20260531_compressed.pdf
[bv]: https://en.wikipedia.org/wiki/Barrel_vault
[ar]: https://en.wikipedia.org/wiki/Angle_of_repose
[gd1]: https://ar5iv.labs.arxiv.org/html/2108.02955
[gd2]: https://uhra.herts.ac.uk/id/eprint/10728/1/Minecraft_Judge_Comments_1_.pdf
[sk]: https://www.gamedeveloper.com/design/skyrim-s-modular-approach-to-level-design
[cga]: https://history.siggraph.org/?p=113547
