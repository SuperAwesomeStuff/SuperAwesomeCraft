# Research: Vanilla Village Buildings vs the "Valid Workplace" Rule

**Status:** background. The rule it tested was dropped, see [Season 1 Villages](../season-1/villages/README.md). Checked November 2026 against the Java 26.3 structure templates.

A script read the 152 house templates and tested each job block for a roof, light, an enclosed room with a door, and 12 floor tiles per job block. Nothing was checked in a generated world. Generated counts are in [Vanilla village population](vanilla-village-population.md).

## Findings

- **Half of vanilla's own workplaces fail.** 34 of 67 pass (51%): plains 9 of 14, snowy 8 of 14, savanna 6 of 14, taiga 6 of 13, desert 5 of 12. Farms and fisher cottages were exempt.
- **Floor area fails most often** (25 buildings). The median enclosed vanilla workplace has about 12 to 13 tiles per job block, and a quarter have 8 or fewer. Eight of the 25 hold two copies of their job block, which halves the share.
- **Some workplaces have no walls to check.** 8 fail on enclosure because they are open-sided, such as `desert_temple_1`, `taiga_armorer_2` and `plains_weaponsmith_1`. No floor or door change fixes these.
- **Roof and light cost almost nothing.** Only `snowy_butchers_shop_2` has an unroofed job block, and every enclosed workplace is lit. All 67 houses with beds have a roof over every bed.

| Minimum floor tiles | Pass (of 67) | Pass, counting identical job blocks once |
| ---: | ---: | ---: |
| 12 | 34 | 41 |
| 10 | 38 | 44 |
| 8 | 50 | 52 |
| 6 | 55 | 56 |
| none | 57 | 57 |

Dropping enclosure as well, and keeping only roof and light, passes 60.

## Sizes

- **Small houses** are mostly 5×5 to 7×7 templates, outer walls included, with rooms of 5 to 9 floor tiles.
- **Medium houses** are 5×7 to 14×7, with bedrooms of 3 to 26 tiles.
- **Workplaces** are 6×7 to 15×7, and the plains library is 11×17. The job block is often in a small side room.

## Reading the templates

- They are gzipped NBT at `data/minecraft/structure/village/<biome>/houses/*.nbt`: plains 36, desert 28, savanna 31, snowy 30, taiga 27.
- In 26.3 palette entries use the keys `id` and `properties`. Older versions used `Name` and `Properties`.
- Each jigsaw block turns into its `final_state`, usually the wall or floor material and sometimes `structure_void`.
- `structure_void` cells and cells missing from the template keep whatever terrain is there.

## Limits

- *Approximate:* walls were recognised by block name, so odd blocks such as slab walls or open trapdoors may be misread.
- The room search covered one layer, so an upstairs room reached by a ladder fails the door test (`plains_butcher_shop_2`).
- Furniture counts as floor. *Unverified:* counting only tiles a Villager can stand on would give roughly 2 to 4 fewer per room.
- Terrain fitting and zombie village variants weren't modelled.

## Sources

- The templates in the Loom-cached 26.3 `minecraft-common.jar`, read with a throwaway script that isn't in the repository.
- Not consulted: https://minecraft.wiki/w/Village/Structure
