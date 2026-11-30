# Research: Vanilla Village Buildings vs the "Valid Workplace" Rule

Background for the Settlements and Villages design, and a check on a proposed rule: a job block (a Villager workstation) only counts as a **valid workplace** if it is under a roof, lit, inside an enclosed space with a door, and has 12 floor tiles of its own (the room's interior floor area divided by the job blocks in it must be at least 12). Farmers (composter) and Fishermen (barrel) are exempt. A house is a bed under a roof. The question is whether the buildings vanilla villages generate would pass. Gathered November 2026 by parsing the vanilla structure templates for Java 26.3 straight from the game jar with a small script. The Minecraft Wiki was not consulted for this note. Anything marked *Unverified* or *Approximate* rests on the script's heuristics and hasn't been checked in game.

## Method

- **Source files.** The 152 house templates under `data/minecraft/structure/village/<biome>/houses/*.nbt` for plains (36), desert (28), savanna (31), snowy (30) and taiga (27), taken from the Loom-cached 26.3 jar. The templates are gzipped NBT. In 26.3 the palette entries use `id` and `properties` keys (older versions used `Name` and `Properties`).
- **Job blocks counted.** blast_furnace, smoker, cartography_table, brewing_stand, composter, barrel, fletching_table, cauldron (including water_cauldron), lectern, stonecutter, loom, smithing_table, grindstone. Bells only show up in meeting points, not in houses. Beds were counted by their head half.
- **Placeholders.** Each jigsaw block was swapped for its `final_state` (usually the wall or floor material, sometimes `structure_void`). Cells missing from the template and `structure_void` cells keep whatever terrain is there when the village generates. They were treated as passable, so a room only counts as "not enclosed" if the flood fill reaches the template's edge.
- **Room and floor area.** A 2D flood fill on the job block's own layer, starting at the job block. Walls are full blocks (planks, logs, stone, sandstone, terracotta, snow and so on), glass and glass panes, fences, walls and iron bars. Doors and fence gates stop the fill and are counted as the room's doors. Everything else (air, furniture, chests, beds, stairs and slabs used as seats, carpets, the job block itself) counts as a **floor tile**. Floor tiles ÷ job blocks on that layer in the same room = tiles per job block.
- **Roof.** Some solid block, slab or stair anywhere above the job block within the template.
- **Lit.** A light source (torch, wall torch, lantern, campfire and so on) in or next to the room's footprint, from one block below to four blocks above the job block. The note also gives a rough block light level at the job block: the source's light level minus the Manhattan distance, ignoring walls in between.
- **Per building.** A template passes if at least one of its non-exempt job blocks passes. The tables show that best job block.

### Limits

- *Approximate:* the wall list is a name heuristic. Odd blocks (for example a slab wall or an open trapdoor) may be misread.
- The flood fill is one layer only. A room on an upper floor reached by stairs or a ladder has no door on its own layer, so it fails "door" (plains_butcher_shop_2) even though the building has one downstairs.
- Furniture tiles count as floor. Counting only empty tiles a Villager can stand on would give smaller numbers than the ones below, by roughly 2 to 4 tiles per room (*Unverified* estimate).
- Sky light through windows and open sides is ignored. Only block light counts.
- *Unverified:* none of this was checked in a generated world. Terrain fitting, decay processors and zombie village variants were not modelled.

## Results by biome

"Floor tiles" is the job block's room. "open" means the fill leaked to the template edge (an open-sided forge, yard or temple), so it isn't a room.

### Plains

| Template | Job block | Roof | Enclosed | Door | Lit | Floor tiles (room / job blocks) | Passes |
|---|---|---|---|---|---|---|---|
| plains_armorer_house_1 | blast_furnace | yes | yes | yes | yes | 11 | no |
| plains_butcher_shop_1 | smoker | yes | yes | yes | yes | 26 | **yes** |
| plains_butcher_shop_2 | smoker | yes | yes | no | yes | 9 | no |
| plains_cartographer_1 | cartography_table | yes | yes | yes | yes | 14 | **yes** |
| plains_fletcher_house_1 | fletching_table | yes | yes | yes | yes | 20 | **yes** |
| plains_library_1 | lectern (2 in template) | yes | yes | yes | yes | 63 / 2 = 31.5 | **yes** |
| plains_library_2 | lectern | yes | yes | yes | yes | 12 | **yes** |
| plains_masons_house_1 | stonecutter | yes | yes | yes | yes | 11 | no |
| plains_shepherds_house_1 | loom (2 in template) | yes | yes | yes | yes | 18 / 2 = 9 | no |
| plains_tannery_1 | cauldron (4 in template) | yes | yes | yes | yes | 12 | **yes** |
| plains_temple_3 | brewing_stand | yes | yes | yes | yes | 21 | **yes** |
| plains_temple_4 | brewing_stand | yes | yes | yes | yes | 18 | **yes** |
| plains_tool_smith_1 | smithing_table | yes | yes | yes | yes | 19 | **yes** |
| plains_weaponsmith_1 | grindstone | yes | no | yes | yes | open (48) | no |

Exempt: plains_fisher_cottage_1 (barrel), plains_large_farm_1 (composter), plains_small_farm_1 (composter)

### Desert

| Template | Job block | Roof | Enclosed | Door | Lit | Floor tiles (room / job blocks) | Passes |
|---|---|---|---|---|---|---|---|
| desert_armorer_1 | blast_furnace | yes | yes | yes | yes | 19 | **yes** |
| desert_butcher_shop_1 | smoker | yes | yes | yes | yes | 6 | no |
| desert_cartographer_house_1 | cartography_table | yes | yes | yes | yes | 5 | no |
| desert_fletcher_house_1 | fletching_table | yes | yes | yes | yes | 22 | **yes** |
| desert_library_1 | lectern | yes | yes | yes | yes | 18 | **yes** |
| desert_mason_1 | stonecutter | yes | yes | yes | yes | 14 | **yes** |
| desert_shepherd_house_1 | loom (2 in template) | yes | yes | yes | yes | 16 / 2 = 8 | no |
| desert_tannery_1 | cauldron | yes | yes | yes | yes | 8 | no |
| desert_temple_1 | brewing_stand | yes | no | no | yes | open (60) | no |
| desert_temple_2 | brewing_stand | yes | no | no | yes | open (62) | no |
| desert_tool_smith_1 | smithing_table | yes | yes | yes | yes | 12 | **yes** |
| desert_weaponsmith_1 | grindstone | yes | no | no | yes | open (25) | no |

Exempt: desert_farm_1 (composter), desert_farm_2 (composter), desert_fisher_1 (barrel), desert_large_farm_1 (composter)

### Savanna

| Template | Job block | Roof | Enclosed | Door | Lit | Floor tiles (room / job blocks) | Passes |
|---|---|---|---|---|---|---|---|
| savanna_armorer_1 | blast_furnace | yes | yes | yes | yes | 7 | no |
| savanna_butchers_shop_1 | smoker | yes | yes | yes | yes | 18 | **yes** |
| savanna_butchers_shop_2 | smoker | yes | no | yes | yes | open (97) | no |
| savanna_cartographer_1 | cartography_table | yes | yes | yes | yes | 8 | no |
| savanna_fletcher_house_1 | fletching_table | yes | yes | yes | yes | 17 | **yes** |
| savanna_library_1 | lectern | yes | yes | yes | yes | 10 | no |
| savanna_mason_1 | stonecutter | yes | yes | yes | yes | 16 | **yes** |
| savanna_shepherd_1 | loom | yes | yes | yes | yes | 7 | no |
| savanna_tannery_1 | cauldron (2 in template) | yes | yes | yes | yes | 9 / 2 = 4.5 | no |
| savanna_temple_1 | brewing_stand | yes | yes | yes | yes | 15 | **yes** |
| savanna_temple_2 | brewing_stand | yes | yes | yes | yes | 15 | **yes** |
| savanna_tool_smith_1 | smithing_table | yes | yes | yes | yes | 9 | no |
| savanna_weaponsmith_1 | grindstone | yes | yes | yes | yes | 9 | no |
| savanna_weaponsmith_2 | grindstone (2 in template) | yes | yes | yes | yes | 24 | **yes** |

Exempt: savanna_fisher_cottage_1 (barrel), savanna_large_farm_1 (composter), savanna_large_farm_2 (composter), savanna_small_farm (composter)

### Snowy

| Template | Job block | Roof | Enclosed | Door | Lit | Floor tiles (room / job blocks) | Passes |
|---|---|---|---|---|---|---|---|
| snowy_armorer_house_1 | blast_furnace | yes | yes | yes | yes | 18 | **yes** |
| snowy_armorer_house_2 | blast_furnace | yes | yes | yes | yes | 9 | no |
| snowy_butchers_shop_1 | smoker | yes | yes | yes | yes | 8 | no |
| snowy_butchers_shop_2 | smoker | no | yes | yes | yes | 9 | no |
| snowy_cartographer_house_1 | cartography_table | yes | yes | yes | yes | 18 | **yes** |
| snowy_fletcher_house_1 | fletching_table | yes | yes | yes | yes | 14 | **yes** |
| snowy_library_1 | lectern | yes | yes | yes | yes | 16 | **yes** |
| snowy_masons_house_1 | stonecutter | yes | yes | yes | yes | 13 | **yes** |
| snowy_masons_house_2 | stonecutter | yes | yes | yes | yes | 14 | **yes** |
| snowy_shepherds_house_1 | loom (2 in template) | yes | yes | yes | yes | 16 / 2 = 8 | no |
| snowy_tannery_1 | cauldron (2 in template) | yes | yes | yes | yes | 19 / 2 = 9.5 | no |
| snowy_temple_1 | brewing_stand | yes | yes | yes | yes | 25 | **yes** |
| snowy_tool_smith_1 | smithing_table | yes | yes | yes | yes | 7 | no |
| snowy_weapon_smith_1 | grindstone (2 in template) | yes | yes | yes | yes | 12 | **yes** |

Exempt: snowy_farm_1 (composter), snowy_farm_2 (composter), snowy_fisher_cottage (barrel)

### Taiga

| Template | Job block | Roof | Enclosed | Door | Lit | Floor tiles (room / job blocks) | Passes |
|---|---|---|---|---|---|---|---|
| taiga_armorer_2 | blast_furnace | yes | no | no | yes | open (47) | no |
| taiga_armorer_house_1 | blast_furnace (2 in template) | yes | yes | yes | yes | 16 / 2 = 8 | no |
| taiga_butcher_shop_1 | smoker | yes | yes | yes | yes | 20 | **yes** |
| taiga_cartographer_house_1 | cartography_table | yes | yes | yes | yes | 9 | no |
| taiga_fletcher_house_1 | fletching_table | yes | yes | yes | yes | 16 | **yes** |
| taiga_library_1 | lectern | yes | yes | yes | yes | 19 | **yes** |
| taiga_masons_house_1 | stonecutter | yes | yes | yes | yes | 13 | **yes** |
| taiga_shepherds_house_1 | loom (2 in template) | yes | yes | yes | yes | 12 / 2 = 6 | no |
| taiga_tannery_1 | cauldron (2 in template) | yes | yes | yes | yes | 20 / 2 = 10 | no |
| taiga_temple_1 | brewing_stand | yes | yes | yes | yes | 23 | **yes** |
| taiga_tool_smith_1 | smithing_table | yes | yes | yes | yes | 13 | **yes** |
| taiga_weaponsmith_1 | grindstone (2 in template) | yes | no | yes | yes | open (29 / 2 = 14.5) | no |
| taiga_weaponsmith_2 | grindstone | yes | no | no | yes | open (28) | no |

Exempt: taiga_fisher_cottage_1 (barrel), taiga_large_farm_1 (composter), taiga_large_farm_2 (composter), taiga_small_farm_1 (composter)

## Summary

- **34 of 67 vanilla workplaces pass (51%).** These are the 67 buildings with a non-exempt job block. A further 18 farms and fisher cottages are exempt. By biome: plains 9/14, snowy 8/14, savanna 6/14, taiga 6/13, desert 5/12.
- **All 67 vanilla houses with beds pass the house rule.** Every bed is under a roof.
- **What fails (some buildings fail more than one part).**
  - **Floor area: 25 buildings.** By far the most common failure. 8 of them hold two copies of their job block in one room (shepherds' two looms, tanneries' two cauldrons, taiga armorer's two blast furnaces), which halves the per-block share. 7 of those would pass if the copies counted once.
  - **Enclosure: 8 buildings.** Open-sided workshops: the plains and desert weaponsmiths, both taiga weaponsmiths, taiga_armorer_2, the two desert temples (open arches), and savanna_butchers_shop_2 (its smoker sits on the outside wall).
  - **Door: 6.** Nearly all are the same open-sided buildings (no walls, so no door). The one exception is the upstairs smoker room in plains_butcher_shop_2.
  - **Roof: 1.** snowy_butchers_shop_2 has its smoker in a fenced, unroofed yard.
  - **Light: 0.** Every vanilla workplace that is enclosed has a torch or lantern in the room. The rough block light at the job block was 8 to 13.
- **Tiles per job block in enclosed vanilla workplace rooms** ranged from 4.5 to 31.5, with a median of about 12 to 13. A quarter are 8 or less. The raw room floor (before dividing) was 5 to 26 for most rooms, and 63 for the big plains library.

## Thresholds that would let most vanilla workplaces pass

Pass counts out of 67 for different minimum floor tiles. "Shared" divides the room by every job block in it, as proposed. "One per kind" counts identical job blocks in a room once (two looms count as one).

| Minimum tiles | Shared | One per kind |
|---|---|---|
| 12 (proposed) | 34 | 41 |
| 10 | 38 | 44 |
| 9 | 44 | 49 |
| 8 | 50 | 52 |
| 7 | 53 | 55 |
| 6 | 55 | 56 |
| 5 | 56 | 57 |
| no floor rule | 57 | 57 |

- **Floor.** A minimum of **8 tiles** (with furniture counted as floor) passes about three quarters of vanilla workplaces (50 to 52 of 67). **6** passes nearly every enclosed one. 12 is about the median vanilla room, so it rejects half of them. Counting identical job blocks once (or ignoring decorative duplicates) recovers 7 buildings at 12 tiles at no cost.
- **Enclosure and door.** The 10 buildings that still fail with no floor rule at all are open-sided forges, temples and yards. These aren't doorways that fence gates or "open doorways" would fix. They have no fourth wall, or no wall at all. Only dropping the enclosure requirement (keeping roof and light) gets to 60 of 67, and the last 7 are job blocks outside under the open sky. Accepting fence gates as doors changed nothing among house templates: no workplace room relies on one. Fence gates only appear in animal pens.
- **Light.** "Any light source in the room" and a "block light of 8 or more at the job block" both pass every enclosed vanilla workplace (*Approximate:* the light figure ignores walls in between). A stricter level would start failing vanilla buildings.
- **Roof.** Almost free: only one non-exempt vanilla workplace (the snowy butcher's yard) lacks one.

## Typical vanilla house sizes

- **Small houses** (8 per biome) mostly have templates of 5×5 to 7×7 blocks (outer walls included), a few up to 10×8, and rooms of 5 to 9 floor tiles with furniture. Most are 8 or 9 (one 3×3 room), a few are 11 to 13, and plains_small_house_5 is 22.
- **Medium houses** are 5×7 to 14×7 templates with bedrooms of 3 to 26 tiles (plains_medium_house_1 is 49). The plains big house has rooms of about 19 to 21.
- **Workplaces** are 6×7 to 15×7 templates (the plains library is 11×17), but the room with the job block is often a small side room or a nook off a larger room. That is why so many fall under 12 tiles.

## Relevance

- **As proposed, the rule rejects about half of vanilla's own workplaces.** Mostly that's because 12 tiles is larger than many vanilla shop rooms, not because they lack walls, doors or lights.
- **Lowering the floor minimum to about 8, and counting duplicate job blocks of one kind once,** makes roughly 52 of 67 (78%) pass. Every other part stays as proposed.
- **The rest are deliberately open-air** (forges, open temples, yards). If players should be able to copy vanilla shapes, the rule would need a roof-only "workshop" option for some professions (Armorer, Weaponsmith, Toolsmith, Butcher, Cleric), like the Farmer and Fisherman exemption. Otherwise, accept that vanilla's open forges don't count.
- **Light and roof cost nothing against vanilla.** Door and enclosure are the strict parts.
- The design-lens skill should be applied before choosing a threshold. This note only measures what vanilla builds.

## Sources

- Local game jar: `C:\Users\gabeo\.gradle\caches\fabric-loom\26.3\minecraft-common.jar` (the same templates are also in `minecraft-extracted_server.jar` and `minecraft-client.jar` in that folder)
- Templates read: `data/minecraft/structure/village/plains/houses/*.nbt`, `data/minecraft/structure/village/desert/houses/*.nbt`, `data/minecraft/structure/village/savanna/houses/*.nbt`, `data/minecraft/structure/village/snowy/houses/*.nbt`, `data/minecraft/structure/village/taiga/houses/*.nbt` (152 files)
- Analysis: a throwaway Python script with its own minimal NBT reader, run outside the repo. It is not kept in the repository.
- Not consulted: https://minecraft.wiki/w/Village/Structure
