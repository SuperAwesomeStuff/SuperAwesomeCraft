# Research: Building Craft for Any Structure

**Status:** background for the building skills. Gathered December 2026. Extends [minecraft-building.md](minecraft-building.md).

- *(code)*: read from the 26.4.1 classes, data or textures.
- *(measured)*: computed from 26.4.1 files.
- *(test)*: voxel shapes we generated and compared as pictures, outside the game.
- *(weak)*: unsigned, commercial or AI-summarised guide.
- *(ours)*: our inference, not a sourced fact.

## Shape and massing

Settle the silhouette before colour or detail ([80.lv][style]). Large shapes give the outline, medium ones the identity, small ones the story ([Yang][yang]). The style recipes are *ours*, drawn from the linked buildings.

| Style | Mass | Signature | Avoid |
|---|---|---|---|
| Medieval | One tall block with lower wings, 3 roof heights | Jettied upper floor 1 block out, 45° or steeper roof ([thatch needs it][wext]) | A roof that stops flush with the wall |
| Gothic | Long nave, side aisles about half its height ([Bourges: 37, 21, 9.5 m][goth]) | Buttress in every bay, each ending in a pinnacle | One bare spire on a flat roof |
| Brutalist | Few huge volumes, the heavy one on top, open below ([Boston City Hall][bch]) | One deep window module repeated; top floors stepping outwards | Trim, gradients, small ornaments |
| Desert, stone | Low stacked boxes, parapets, one dome or tower | Plain walls, small deep openings | Large windows |
| Desert, mud | Battered walls, closely spaced rounded piers | [Cone-topped piers, rows of beam ends][djenne] | Sharp corners |
| Nether | A tall slab split by one chasm, or a bridge on piers | Vertical basalt ribs, broken top, lava at the foot | An even skyline |
| Ancient or alien | One simple solid at the wrong scale | Oversized doors and steps, one repeated motif, no furniture | Human-sized detail everywhere |
| Organic | Spheres and swept curves | [Ovals first, balls at joints, no perfect symmetry][mana] | Straight runs: over [7 blocks][land] looks artificial |

**Curves.** Row widths from the outer edge to the middle, then mirrored *(measured)*:

| Across | Rows |
|---|---|
| 7 | 3, 5, 7, 7 |
| 9 | 5, 7, 9, 9, 9 |
| 13 | 5, 9, 11, 11, 13, 13, 13 |
| 17 | 5, 9, 13, 13, 15, 15, 17, 17, 17 |
| 21 | 7, 11, 13, 15, 17, 19, 19, 21, 21, 21, 21 |

- Compute an eighth of a circle and [mirror it][mid].
- **Domes** use the same rows as layer widths. Put one on a drum 2 to 4 tall, and fill a square room's corners with [squinches][sq]: stepped upside-down stairs *(ours)*.
- **Diagonal walls:** keep one step pattern (1:1, 2:1 or 3:1) for the whole wall. Make a 1:1 wall 2 thick so blocks share faces. *(ours)*

### Tapering

**Why spikes look wispy.** A cone 30 tall and 11 wide spends its top third 1 to 3 blocks wide. Vanilla's large dripstone is thinner still: at radius 6, nearly the top half is 3 wide or less *(code)*.

**What nature does.** Teeth, claws, horns and thorns aren't cones. Their radius grows as a power of the distance from the tip. An exponent of 1 is a cone, 0.5 a rounded bullet. Mammal canines measure 0.35 to 0.60 and horn cores 0.4 to 0.8 ([Evans et al.][evans]).

**Recipe** *(test)*:

1. `r = R × (distance from tip ÷ height)^0.6`, never below 1.1. That makes the tip a 3-wide plus.
2. Flare: add `0.35R × (1 − y ÷ 0.22H)²` over the bottom 22%.
3. Ridges: once r passes 1.8, multiply it by `1 + 0.12 × cos(5 × angle)`.

| Height, R | Width at 0% | 10% | 25% | 50% | 75% | 90% |
|---|---|---|---|---|---|---|
| 16, 2.5 | 7 | 5 | 5 | 3 | 3 | 3 |
| 24, 3.5 | 9 | 7 | 7 | 5 | 3 | 3 |
| 32, 4.5 | 13 | 9 | 7 | 7 | 5 | 3 |
| 48, 6.5 | 17 | 13 | 11 | 9 | 5 | 3 |

- **Slenderness:** height 3 to 4.5 times the shaft's width reads solid, 6 is thin and 10 is a pole *(test)*.
- **Lean:** move each layer's centre by `lean × (y ÷ H)²`, with lean up to a quarter of the height. The base stays upright and the tip curves; a linear lean looks like a tilted post *(test)*. A player read spikes made with this recipe as bones, not spikes: something sharp needs the opposite, a burst of straight cones.
- **Sharp spikes:** [Horace's tutorial][horace] draws them with Arceon's `//arcbrush spike <block> <length> <base size> <top size>`, for example 55, 10 and 1. Many grow from one point, each a straight cone round its own axis. They range from upright to well over 60° and from long to very short.
- **Horns and claws:** sweep balls along a curve, using the radius rule. Turn from upright to 70° for a horn, or from 25° backwards to 85° forwards for a claw *(test)*.
- **Clusters:** one giant, then heights of about 0.6, 0.4 and 0.25, bases overlapping, leaning away from the giant. Nine equal spikes on a grid read as fence posts *(test)*.
- **Tip:** end blunt, or add one `pointed_dripstone`, `icicle` or `sulfur_spike`. Don't stack single blocks *(ours)*.

| Shape | Exponent | Rule |
|---|---|---|
| Stalagmite | 0.6 | As above. Hanging ones are thinner, with less flare *(ours)* |
| Thorn, claw | 0.5 | Curved, no flare |
| Gothic spire | 1 | Octagonal, 4 to 6 times its width *(ours)*. Small pinnacles hide the [square-to-octagon join][spire]. Salisbury's is [180 of 404 feet][sal]. End in a wall block, then a rod |
| Obelisk | none | [6 to 12 times its width, about 9 on average][obe2]; [taper about 1 in 27, pyramid tip a tenth of the height][obe]. So a 5-wide shaft goes 45 tall and loses 1 block a side partway up |
| Giant tree | about 1 | Below |

**Giant trees.** Trunk 7 wide for 26 tall, bending once, narrowing about a third by the fork. Five root ridges flare to twice the trunk's width over the bottom third *(test)*. At each fork the branches' areas add up to the trunk's ([Leonardo's rule][leo], not exact), so two equal branches are 0.7 of its width and three are 0.6. [No two branches start at the same height; most follow the lean][dl]. Logs become fences only at the last 2 or 3 blocks *(ours)*. Put leaf clumps on branch ends, with gaps, and [cover their undersides][mctree] *(weak)*.

## Walls and surface

| Style | Depth | Surface |
|---|---|---|
| Medieval | 1 block, 2 at buttresses | Exposed frame, rough base |
| Gothic | 2 to 3 | Every bay full; detail thickens upwards |
| Brutalist | 2 to 4, whole blocks only | One smooth block; the shadows do the work |
| Desert | 1, plus beam ends | Flat plaster, one carved band |
| Nether | 1 to 3 | Vertical ribs, holes backed by magma |
| Alien | 0, or over 3 | Seamless, with one deep groove |

These depths are *ours*. To choose one, ask how big the wall is and how close players get: 1 block per 8 to 10 of height is a fair start *(ours)*. One hobby builder keeps to [about one block in or out][lamp].

**When to stop.** Put 70% of the detail in [30% of the space][lead] (from a search extract). [Without clean space, nothing looks important][kim]. From 20 to 30 blocks away, if doors, windows and roofline aren't clear, [remove detail][how] *(weak)*.

## Palettes

Numbers are measured lightness, 0 black to 100 white *(measured)*.

- **Set brightness first:** one large mid-tone, a frame at least 10 away, and an accent under 5% of the surface. If wall and frame are closer, as in the desert temple below, use depth to separate them *(ours)*.
- **Mixing within about 5 looks like one material:** Stone Bricks 52, Cracked 50, Mossy 51, Cobblestone 55. Diorite, at 78, speckles *(ours)*.
- **Use quiet textures on large walls** *(ours)*. Terracotta and concrete are nearly flat; Cobblestone, Diorite and Magma are busy *(measured)*.
- **Shift hue as you darken.** Shadows go cooler and highlights warmer, by [15 to 25 degrees][hue] *(weak)*.

| Ramp *(measured)* | Light to dark |
|---|---|
| Grey | Calcite 90, Diorite 78, Smooth Stone 66, Andesite 57, Stone 53, Tuff 47, Deepslate 36, Deepslate Bricks 32, Deepslate Tiles 24, Blackstone 16 |
| Warm | Cut Sandstone 83, Stripped Oak 62, Granite 49, Packed Mud 48, Spruce Planks 39, Brown Terracotta 24 |
| Red | Cinnabar 44, Red Terracotta 37, Netherrack 25, Nether Wart Block 23, Red Nether Bricks 13, Nether Bricks 11 |
| Teal | Prismarine 63, Oxidized Copper 62, Warped Wart Block 46, Warped Planks 42, Dark Prismarine 37 |

**Blending two palettes** *(ours)*: join them at blocks of near-equal brightness, such as Tuff 47 to Packed Mud 48. Spread the change over a third of the structure, in patches 3 or more wide with a wandering edge. Change the walls first and keep one frame block throughout.

| Theme | Wall | Frame, base | Floor or roof | Accent, light |
|---|---|---|---|---|
| Keep | `stone_bricks` 52 | `dark_oak_log` 21, `cobblestone` 55 | `deepslate_tiles` 24 | `red_wool`, `lantern` |
| Village | `white_terracotta` 75 | `stripped_spruce_log` 40, `cobblestone` | `bricks` 48 | `flower_pot`, `lantern` |
| Gothic crypt | `deepslate_bricks` 32 | `tuff_bricks` 44, `polished_deepslate` 32 | `deepslate_tiles` 24 | `bone_block` 90, `candle` |
| Brutalist | `light_gray_concrete` 52 | `smooth_stone` 66 | `polished_andesite` 57 | `gray_concrete` 24 recesses, `redstone_lamp` |
| Desert temple | `smooth_sandstone` 86 | `cut_sandstone` 83 | `terracotta` 46 | `cyan_terracotta` 38, `copper_lantern` |
| Mud city | `packed_mud` 48 | `mud_bricks` 47, `stripped_dark_oak_log` 25 | `brown_terracotta` 24 | `white_terracotta` 75 caps |
| Nether fort | `polished_blackstone_bricks` 20 | `basalt` 32 | `blackstone` 16 | `red_nether_bricks` 13, `shroomlight` |
| Crimson shrine | `nether_bricks` 11 | `crimson_stem` 22 | `nether_wart_block` 23 | `gold_block` 85, `soul_lantern` |
| End, alien | `end_stone_bricks` 88 | `purpur_pillar` 60 | `obsidian` 5 | `amethyst_block` 51, `end_rod` |
| Jungle ruin | `mossy_stone_bricks` 51 | `mud_bricks` 47 | `moss_block` 44 | `chiseled_copper`, `glow_lichen` |
| Frost | `snow_bricks` 97 | `packed_ice` 73 | `polished_deepslate` 32 | `blue_ice` 69, `soul_lantern` |
| Sunken | `prismarine_bricks` 66 | `dark_prismarine` 37 | `tuff_bricks` 44 | `oxidized_cut_copper` 59, `sea_lantern` |
| Pale, haunted | `tuff` 47 | `pale_oak_log` 35 | `pale_moss_block` 47 | `resin_bricks` 54, `candle` |

The palettes are *ours* and untested in game.

## Interiors and props

Castles give believable layouts: high table at the hall's far end, kitchen and pantry past the entrance passage, stores in the vaults below ([castle rooms][rooms]).

- **How much:** in 80 vanilla village building interiors, furniture covers a median 27% of the floor (middle half 19 to 36%), using 3 kinds of block *(measured, approximate)*. In big halls, furnish the edges *(ours)*.
- **Order:** the one thing the room is for, then what supports it, then traces of people *(ours)*.
- **Group:** [place one, then a smaller, turned, offset copy][lden]. Position things by [how people use them, not on a grid][kis].
- **In dungeons,** finish with [props that say what the room was for][dark].

**Storytelling.** [Show the aftermath, not the event][es]. Each scene needs a who, a what happened and one odd detail *(ours)*.

### Prop recipes

Sizes are width × depth × height. The furniture basics follow the [wiki][wikif], the statue [Diamond Lobby][statue]. The rest are *ours*, not yet built in game. Item frames and armor stands are entities.

| Prop | Size | Recipe |
|---|---|---|
| Weapon rack | 3×1×2 | `spruce_shelf` ×3 holding swords, `spruce_trapdoor` below |
| Armour display | 1×1×3 | Armor stand on `polished_andesite`, banner behind |
| Forge | 4×2×3 | `blast_furnace`, `anvil`, `water_cauldron`, `grindstone`, `iron_chain` above |
| Sarcophagus | 2×4×2 | `polished_deepslate` body, slab lid, `chiseled_deepslate` head end |
| Robbed sarcophagus | 4×4×2 | The same, hollow; lid slabs beside it, `skeleton_skull` inside |
| Wall tomb | 3×2×2 | Niche, `stone_brick_slab` shelf, `bone_block`, `candle` |
| Grave | 1×2×2 | `coarse_dirt`, `stone_brick_wall` headstone, `dead_bush` |
| Bone pile | 3×3×2 | 4 to 6 `bone_block` on mixed axes, 1 skull, `calcite_slab` edge |
| Giant ribcage | 7×9×5 | `bone_block` spine, curved ribs every 2 blocks, some snapped |
| Shrine | 3×2×3 | `chiseled_stone_bricks`, `decorated_pot`, 3 `candle`, `gold_block` |
| Ritual circle | 7×7×1 | Ring of `polished_blackstone`, 6 `candle`, `crying_obsidian` centre |
| Statue | 3×3×7 | 3×3×2 plinth, stair feet, 2-wide body, wall-block arms, slab head |
| Broken statue | 5×6×4 | Feet left on the plinth, torso and head lying in front |
| Fallen column | 2×8×3 | 2×2 stump, 3 drums in line with 1-block gaps, `cobblestone_slab` |
| Throne | 3×3×5 | `polished_blackstone_stairs` seat, 3 steps, 5-tall back, banners |
| Banquet table | 3×7×1 | Top `spruce_slab`, stair chairs, `candle`, `cake`; one chair missing |
| Map table | 3×2×2 | `cartography_table`, 2 top slabs, map in a frame on top, `candle` |
| Desk | 2×2×2 | `lectern`, stair chair, `chiseled_bookshelf` |
| Bookcase | 3×1×4 | `bookshelf` with 1 in 4 `chiseled_bookshelf`, upside-down stair cornice, `ladder` |
| Looted bookcase | 4×2×3 | Gaps of air, `cobweb`, 2 bookshelves on the floor |
| Brewing bench | 3×1×3 | `brewing_stand` on `polished_blackstone`, `water_cauldron`, shelf of bottles |
| Loom corner | 3×2×2 | `loom`, 2 colours of wool, `barrel`, banner on the wall |
| Kitchen hearth | 5×2×4 | `campfire` in a 3-wide `bricks` recess, `brick_stairs` mantel, `smoker` |
| Larder | 3×1×3 | `barrel` on its side, `hay_block`, `melon`, `iron_chain` hooks |
| Bunks | 2×2×3 | `straw_bed`, `spruce_fence` posts, `spruce_slab`, second bed |
| Crate stack | 3×2×2 | 3 to 5 `barrel` on mixed axes, one open, `spruce_trapdoor` lid |
| Chandelier | 5×5×4 | `iron_chain` ×2, `dark_oak_fence` cross, `candle` or hung `lantern` |
| Fallen chandelier | 5×5×2 | The same on the floor, unlit, chain left on the ceiling |
| Hanging cage | 3×3×5 | `iron_bars` sides, `smooth_stone_slab` floor, `iron_chain`, skull |
| Brazier | 3×3×2 | `chiseled_deepslate`, `soul_campfire`, 4 upright `iron_trapdoor` |
| Well | 5×5×5 | 3×3 `cobblestone` rim, water, 2 posts, `spruce_stairs` roof, chain |
| Broken cart | 3×5×2 | `spruce_slab` bed, trapdoor sides, 3 of 4 `grindstone` wheels, spilled `hay_block` |
| Market stall | 3×3×4 | `spruce_fence` posts, striped `red_wool_slab` and `white_wool_slab` awning, `composter` |
| Notice board | 3×1×3 | `spruce_fence` posts, `spruce_planks`, wall signs |
| Collapsed scaffold | 4×3×5 | 2 standing `stripped_spruce_log`, 1 fallen, slab deck, `gravel` |
| Barricade | 4×2×2 | Upended table of trapdoors, `barrel`, `spruce_fence`, facing the threat |
| Camp | 5×5×2 | `campfire`, 2 log seats, `white_wool_slab` tent, `straw_bed` |
| Boat wreck | 3×7×3 | `spruce_stairs` hull, half buried, `spruce_fence` ribs |
| Spider larder | 4×4×3 | `cobweb` in corners, `white_wool` cocoon hung on chain, `bone_block` |
| Alien console | 3×2×2 | `chiseled_tuff`, `copper_grate`, `waxed_oxidized_copper_bulb`, `lever` |

## Light, colour and mood

| Level | Sources *(code)* |
|---|---|
| 15 | Lantern, Copper Lantern, Campfire, Glowstone, Shroomlight, Sea Lantern, lava |
| 14 | Torch, Copper Torch, End Rod |
| 10 | Soul Lantern, Soul Torch, Soul Campfire, Crying Obsidian |
| 5 to 7 | Glow Lichen 7, Sculk Catalyst 6, Amethyst Cluster 5 |
| 1 to 4 | Oxidized Copper Bulb 4, Magma 3, Candles 3 each, Firefly Bush 2 |

- **Dark places need a few lights, not none.** One developer lights scenes with [one or two sources][abyss]; another uses [oversized landmarks][dark]. Light the way on, the focal object and the danger *(ours)*.
- **Keep true dark between pools:** light drops 1 per block, so space sources more than their two levels added together *(ours)*.
- **Cool surroundings, warm focal point** is a [common fantasy recipe][forest].
- **Dark blocks swallow light.** Blackstone rooms need pale edges or glowing blocks behind the shapes *(ours)*. Overworld monsters need block light 0 *(code)*.

## Ruin, growth and terrain

- **Decide the cause,** and let damage follow it: [exposed edges wear first, liquid collects low, dust settles on flat surfaces][kis].
- **How masonry fails:** once the roof goes, water enters the wall tops and washes out the core. [Roots open joints, ivy re-emerges elsewhere, and tapering cracks drop their small stones][ruin]. So break the top edge into steps, show a rubble core of a rougher block, and start growth on wall tops and ledges *(ours)*.
- **Overgrowth order** *(ours)*: `moss_block` and `moss_carpet` on flat tops, then `vine` below, leaves at corners, and one tree through the biggest gap. Cover about a third.
- **Ground:** pile rubble at the base, then blend outwards from [large rocks to small, pebbles, plants][forest]. Swap nearby grass for [`coarse_dirt`][land] or `gravel`.
- **Embed it:** sink the base 1 to 3 blocks, bring local stone up the lowest courses, and let one edge meet a slope or cliff *(ours)*.

## Polish

**Common criticism:** [one block, flat walls, square plan, no surroundings][pix]. At the other end: noise, too many colours, and detail that hides the form ([minecraft.how][how], *weak*). Judges of generated settlements reward places that are [usable, consistent and grounded in reality][gdmc].

**Good or great?** Good builds have depth and a palette. Great ones add one clear idea, a readable outline, a reason for each detail and calm areas *(our summary)*.

**Checklist** *(ours)*:

1. In solid black, is the outline recognisable from two sides?
2. In greyscale, do wall, frame and floor separate?
3. At thumbnail size, does the eye land on the right thing?
4. Is there a plain area beside every busy one?
5. Does anything end in a run of single blocks?
6. Does every pillar, beam and arch rest on something?
7. Do doors, stairs and ceilings fit a 2-block player?
8. Can you say what each room was for from its props?
9. Do damage, moss and light each have a source?
10. Does any prop repeat unchanged within view?
11. Are the roof, underside, back and ground edge finished?

## Couldn't verify

- minecraft.net wouldn't load and Planet Minecraft refused access, so few experienced builders are quoted first-hand. The 7-block rule, the obelisk range, the 70/30 split and Leonardo's rule come from search extracts, not the full pages.
- We found no source with tested block proportions for spikes, wall depth by style, or prop density.
- The spike shapes were judged from small pictures. Check them in game.

[style]: https://80.lv/articles/environment-design-style-over-function/
[yang]: https://steveyang.readthedocs.io/Modeling/123/
[wext]: https://westeroscraft.com/docs/building/fundamentals/exteriors
[goth]: https://en.wikipedia.org/wiki/Gothic_architecture
[bch]: https://en.wikipedia.org/wiki/Boston_City_Hall
[horace]: https://www.youtube.com/watch?v=2H-sI6X0tyQ
[djenne]: https://en.wikipedia.org/wiki/Great_Mosque_of_Djenn%C3%A9
[mana]: https://manacube.com/threads/basics-seeing-the-simple-shapes-a-beginners-guide-to-organics.79653
[land]: https://www.minecraft.net/en-us/article/tutorial--tips-for-landscaping-and-terraforming
[mid]: https://en.wikipedia.org/wiki/Midpoint_circle_algorithm
[sq]: https://en.wikipedia.org/wiki/Squinch
[evans]: https://bmcbiol.biomedcentral.com/articles/10.1186/s12915-021-00990-w
[spire]: https://en.wikipedia.org/wiki/Spire
[sal]: https://en.wikipedia.org/wiki/Salisbury_Cathedral
[obe]: https://mysite.du.edu/~etuttle/classics/obelisk.htm
[obe2]: https://www.americanscientist.org/article/moving-obelisks
[leo]: https://www.ncbi.nlm.nih.gov/pmc/articles/PMC3979699/
[dl]: https://diamondlobby.com/minecraft/how-to-build-custom-tree-in-minecraft/
[mctree]: https://www.mc-mod.net/?p=513918
[lamp]: https://lamppost.bearblog.dev/building-in-minecraft-a-simple-guide/
[lead]: https://80.lv/articles/environment-design-modularity-color-composition/
[kim]: https://80.lv/articles/environment-done-right-geometry-space-light/
[how]: https://minecraft.how/blog/post/minecraft-building-techniques-stunning-builds-2026
[hue]: https://ziva.sh/tools/pixel-art-palette-generator
[rooms]: https://castlesandmanorhouses.com/life_01_rooms.htm
[lden]: https://book.leveldesignbook.com/process/env-art
[kis]: https://80.lv/articles/3d-environment-artist-on-what-makes-environments-believable/
[dark]: https://www.gamedeveloper.com/design/navigation-and-wayfinding-in-a-quot-dark-game-quot-part-1
[es]: https://www.gamedeveloper.com/design/environmental-storytelling
[wikif]: https://minecraft.wiki/w/Tutorial:Furniture
[statue]: https://diamondlobby.com/minecraft/how-to-build-a-statue-in-minecraft/
[abyss]: https://80.lv/articles/end-of-abyss-devs-explain-how-they-made-top-down-horror-feel-unsettling
[forest]: https://80.lv/articles/breakdown-how-to-create-a-dark-fantasy-environment-of-ruins-in-a-forest/
[ruin]: https://www.buildingsofireland.ie/app/uploads/2019/10/Ruins-The-Conservation-and-Repair-of-Masonary-Ruins-2010.pdf
[pix]: https://pigeon-coral-bw5p.squarespace.com/blog/how-to-not-build-in-minecraft
[gdmc]: https://uhra.herts.ac.uk/id/eprint/10728/
