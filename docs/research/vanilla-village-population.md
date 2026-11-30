# Research: Vanilla Village Population, Beds, Job Sites and Bed Density

Background for setting Village level requirements (how many housed and employed Villagers, how many distinct jobs) and for tuning a "crowding" penalty on beds that must never trigger in a village vanilla generates. The question is what a freshly generated vanilla village actually holds: how many Villagers, beds and job blocks, how many Villagers end up with both a bed and a job once they have had time to claim them, how many distinct professions that gives, and how tightly vanilla packs its beds. Gathered November 2026 by generating 160 villages in a Java 26.3 dedicated server and letting each one run for an in-game day, using a temporary measuring tool in a throwaway copy of the mod (not committed). Everything below is measured unless marked *Approximate* or *Unverified*. Companion to `vanilla-village-buildings.md`, which looked at the house templates on paper.

## Method

- **Server.** The repo's Fabric mod (26.3, Fabric API 0.166.2) run as a headless dedicated server through a temporary Loom run config, with a temporary class that did the survey and then shut the server down. The mod's own changes (no experience orbs, trade tweaks) don't touch worldgen or Villager AI. Default world type, normal structure generation, no players online. With no players nothing spawns naturally, so no raids, zombies or wandering traders interfered.
- **Seeds and sample.** Four seeds (1000010, 2000013, 3000016, 4000019). For each seed the tool walked the `minecraft:villages` structure set's placement grid in rings out from the origin (29 × 29 regions, so up to about ±7,500 blocks), generated each candidate chunk to the structure-starts step, and kept the first **8 villages of each type** (plains, desert, savanna, snowy, taiga). That gives **160 villages: 32 per biome**, 40 per seed. The sample is balanced by biome on purpose, not weighted by how common each biome's villages are, and it includes the rare zombie (abandoned) villages wherever they came up (5 of 160).
- **Loading and ticking.** Villages were done 20 at a time. Every chunk in each village's bounding box plus 2 chunks of margin was force-loaded (about 3,600 to 4,000 chunks a batch), so the village generated in full and all its Villagers stayed in entity-ticking chunks. Once every chunk had its entities loaded, the tool took a census (called **t = 0** below; really about 20 ticks after loading finished). Then it sprinted the game for **24,000 ticks (one in-game day)**, taking further censuses at 1,200, 6,000, 12,000 and 24,000 ticks. For one seed (40 villages) it ran 48,000 ticks (two days) as a check on whether the numbers were still climbing.
- **Villagers.** Every `Villager` entity within 8 blocks of the village's bounding box at t = 0, deduplicated between neighbouring villages and then followed by UUID, so ones that wandered off were still counted. For each: baby or adult, profession, and the brain memories `HOME` (claimed bed) and `JOB_SITE` (claimed workstation). **"Bed + job"** means a living Villager holding both memories. **Distinct professions** counts the professions held by Villagers that have a job site (none and nitwit excluded). Zombie villagers were counted separately.
- **Beds and job sites.** Read from the server's point-of-interest manager, kept only if inside one of the village's own structure pieces (not just its overall bounding box). A bed is one `minecraft:home` POI (the head half of the bed). Job sites are POIs in the `acquirable_job_site` tag: blast_furnace, smoker, cartography_table, brewing_stand, composter, barrel, fletching_table, cauldron (water, lava and powder snow cauldrons count), lectern, stonecutter, loom, smithing_table and grindstone. Bells were counted separately. Whether a bed or job block was claimed came from its POI's free tickets.
- **Bed density.** For each claimed bed (a bed some living Villager holds as `HOME` after one day): how many *other* beds of the same village lie within a box of ±4, ±6 and ±8 blocks horizontally (x and z) and ±3 blocks vertically. Also computed over all beds, claimed or not.

### Limits

- **One day, not "settled".** Bed + job counts rise fast in the first 1,200 ticks and are nearly flat from 6,000 to 24,000. But the two-day check showed they were still creeping up: on that seed the mean rose from 3.6 at one day to 4.0 at two days (+11%), and distinct professions from 2.6 to 2.85. Figures below are a one-day snapshot and slightly understate a village that has been running for a week. *Unverified:* where it levels off.
- **No players, no breeding.** No Villager was born in any village during the day (breeding needs food the Villagers hadn't gathered yet). With no player trading, no Villager locked in a profession, so some may still swap job sites.
- **"t = 0" isn't the instant of generation.** About half the Villagers already had a bed in the first census, because they had a few ticks while the chunks finished loading. No Villager had a profession at t = 0. Every generated Villager spawns jobless (or as a nitwit).
- **Deaths.** 34 of the 1,372 generated Villagers died during the day, 30 of them in snowy villages. The server log gives the causes: 26 suffocated in a wall, 5 froze in powder snow, and one each burned, drowned and fell. Terrain fitting sometimes buries a house, mostly in snowy villages. They're counted at t = 0 but not afterwards.
- **Zombie villages** (5 of 160: 2 savanna, 1 snowy, 2 taiga) have 0 Villagers and pull those biomes' low percentiles down. They're left in, because a player can find one.
- **Inside the pieces.** Beds and job blocks are counted inside the village's structure pieces only. Anything placed by a neighbouring village or another structure is ignored. *Approximate:* the "within 8 blocks of the bounding box" rule for Villagers could in principle pick up a Villager from an overlapping village. That's rare at vanilla's village spacing and it was deduplicated.
- Seeds were picked arbitrarily, not randomly sampled. 32 villages per biome gives a reasonable median and 20th/80th percentile, but the maxima are just the largest seen.

## Results

Columns are mean, median, 20th percentile (P20), 80th percentile (P80), minimum and maximum, per village. "After one day" means the census at 24,000 ticks.

### Villagers at generation

| Biome | n | Mean | Median | P20 | P80 | Min | Max |
|---|---|---|---|---|---|---|---|
| plains | 32 | 9.7 | 10 | 6 | 13 | 3 | 16 |
| desert | 32 | 10.6 | 10 | 6 | 15 | 4 | 18 |
| savanna | 32 | 5.4 | 5 | 4 | 7 | 0 | 9 |
| snowy | 32 | 9.1 | 9 | 6.2 | 11 | 0 | 20 |
| taiga | 32 | 8.0 | 7 | 5.2 | 11 | 0 | 17 |
| all | 160 | 8.6 | 8 | 5 | 12 | 0 | 20 |

Of which:

| Biome | Adults (mean / median / max) | Babies (mean / median / max) | Nitwits (mean / median / max) |
|---|---|---|---|
| plains | 9.0 / 9 / 15 | 0.7 / 0 / 3 | 0.8 / 1 / 2 |
| desert | 9.6 / 9 / 16 | 1.0 / 1 / 4 | 1.3 / 1 / 4 |
| savanna | 4.9 / 5 / 9 | 0.5 / 0 / 3 | 0.5 / 0 / 3 |
| snowy | 8.7 / 8.5 / 20 | 0.5 / 0 / 2 | 0.7 / 0.5 / 3 |
| taiga | 6.0 / 5 / 16 | 2.0 / 2.5 / 7 | 0.4 / 0 / 2 |
| all | 7.6 / 8 / 20 | 0.9 / 1 / 7 | 0.7 / 0 / 4 |

No generated Villager had a profession. Every job is taken after generation.

### Beds

| Biome | n | Mean | Median | P20 | P80 | Min | Max |
|---|---|---|---|---|---|---|---|
| plains | 32 | 9.4 | 9 | 7 | 13.6 | 1 | 17 |
| desert | 32 | 9.2 | 8 | 5 | 14 | 1 | 21 |
| savanna | 32 | 5.0 | 5 | 2.2 | 7.8 | 1 | 11 |
| snowy | 32 | 10.7 | 10 | 7 | 14 | 5 | 24 |
| taiga | 32 | 7.8 | 7 | 5 | 10.6 | 2 | 18 |
| all | 160 | 8.4 | 8 | 5 | 13 | 1 | 24 |

### Job-site blocks

| Biome | n | Mean | Median | P20 | P80 | Min | Max |
|---|---|---|---|---|---|---|---|
| plains | 32 | 6.9 | 6 | 4 | 8.8 | 2 | 22 |
| desert | 32 | 5.2 | 5 | 2 | 7.8 | 1 | 16 |
| savanna | 32 | 6.8 | 6 | 4 | 9 | 2 | 16 |
| snowy | 32 | 8.8 | 8 | 5 | 11.8 | 0 | 19 |
| taiga | 32 | 5.8 | 5.5 | 3 | 8 | 0 | 16 |
| all | 160 | 6.7 | 6 | 3.8 | 9 | 0 | 22 |

Distinct kinds of job block per village (cauldron variants count as one): median 4 overall (plains 4, desert 3, savanna 4, snowy 5, taiga 4), P20 2, P80 5, maximum 9. Across all 160 villages: composter 289, cauldron 158 (all water cauldrons), cartography table 112, grindstone 83, brewing stand 77, smoker 70, blast furnace 64, barrel 59, stonecutter 53, smithing table 38, lectern 27, fletching table 27, loom 16. Composters are the most common job block by far, because every farm has one. Bells: 1 per village, up to 3 in plains.

### Villagers with a bed, a job, and both, after one day

| Biome | Bed (mean / median) | Job site (mean / median) |
|---|---|---|
| plains | 8.1 / 8 | 5.0 / 4 |
| desert | 7.7 / 7 | 4.2 / 4 |
| savanna | 3.7 / 3 | 3.5 / 3 |
| snowy | 6.8 / 6 | 5.2 / 5 |
| taiga | 5.9 / 5.5 | 2.5 / 2 |
| all | 6.4 / 6 | 4.0 / 4 |

**Villagers with both a bed and a job site:**

| Biome | n | Mean | Median | P20 | P80 | Min | Max |
|---|---|---|---|---|---|---|---|
| plains | 32 | 4.2 | 4 | 2.2 | 5.8 | 0 | 11 |
| desert | 32 | 3.4 | 2.5 | 1 | 6 | 0 | 11 |
| savanna | 32 | 2.3 | 2 | 1 | 3 | 0 | 6 |
| snowy | 32 | 4.6 | 4 | 2.2 | 6 | 0 | 16 |
| taiga | 32 | 2.0 | 2 | 0 | 3 | 0 | 7 |
| all | 160 | 3.3 | 3 | 1 | 5 | 0 | 16 |

**Distinct professions held:**

| Biome | n | Mean | Median | P20 | P80 | Min | Max |
|---|---|---|---|---|---|---|---|
| plains | 32 | 2.7 | 3 | 2 | 3 | 1 | 5 |
| desert | 32 | 2.3 | 2 | 1 | 3 | 0 | 4 |
| savanna | 32 | 2.6 | 2.5 | 2 | 3 | 0 | 5 |
| snowy | 32 | 3.2 | 3 | 2 | 4 | 0 | 7 |
| taiga | 32 | 1.9 | 2 | 1 | 3 | 0 | 5 |
| all | 160 | 2.5 | 3 | 2 | 3 | 0 | 7 |

Professions present (number of villages out of 160 with at least one): farmer 102, cartographer 53, leatherworker 43, cleric 40, weaponsmith 35, butcher 30, toolsmith 21, armorer 21, mason 20, librarian 16, fletcher 14, fisherman 8, shepherd 5.

### Share of villages at or above a threshold (after one day)

**Villagers with bed + job site:**

| Biome | n | >= 1 | >= 2 | >= 3 | >= 4 | >= 5 | >= 6 | >= 7 | >= 8 |
|---|---|---|---|---|---|---|---|---|---|
| plains | 32 | 97% | 84% | 78% | 56% | 31% | 22% | 16% | 12% |
| desert | 32 | 91% | 69% | 50% | 41% | 34% | 25% | 12% | 6% |
| savanna | 32 | 94% | 75% | 34% | 19% | 6% | 6% | 0% | 0% |
| snowy | 32 | 91% | 84% | 78% | 66% | 44% | 31% | 16% | 12% |
| taiga | 32 | 75% | 53% | 41% | 16% | 6% | 3% | 3% | 0% |
| all | 160 | 89% | 73% | 56% | 39% | 24% | 18% | 9% | 6% |

**Distinct professions held:**

| Biome | n | >= 1 | >= 2 | >= 3 | >= 4 | >= 5 | >= 6 |
|---|---|---|---|---|---|---|---|
| plains | 32 | 100% | 91% | 59% | 19% | 3% | 0% |
| desert | 32 | 94% | 75% | 47% | 12% | 0% | 0% |
| savanna | 32 | 97% | 88% | 50% | 16% | 9% | 0% |
| snowy | 32 | 94% | 91% | 75% | 34% | 19% | 9% |
| taiga | 32 | 84% | 62% | 31% | 9% | 3% | 0% |
| all | 160 | 94% | 81% | 52% | 18% | 7% | 2% |

**After two days** (one seed, 40 villages, all biomes together): bed + job >= 3: 70%, >= 4: 52%, >= 5: 35%, >= 6: 25%, >= 7: 20%, >= 8: 12%. Distinct professions >= 2: 88%, >= 3: 58%, >= 4: 28%, >= 5: 12%. The same 40 villages after one day: 62%, 45%, 32%, 25%, 15%, 8% and 85%, 48%, 22%, 12%.

**Raw counts, for reference (all 160):**

| Threshold | >= 3 | >= 4 | >= 5 | >= 6 | >= 7 | >= 8 | >= 10 | >= 12 |
|---|---|---|---|---|---|---|---|---|
| Villagers at generation | 97% | 93% | 89% | 78% | 66% | 58% | 36% | 21% |
| Beds | 92% | 86% | 81% | 76% | 64% | 52% | 33% | 23% |
| Job-site blocks | 89% | 80% | 68% | 58% | 46% | 34% | 18% | 12% |

### Why so few Villagers end up with both

- **Job blocks go unclaimed.** Only 744 of 1,073 job blocks (69%) were claimed after one day, while 572 adult, non-nitwit Villagers were still jobless. 71 of the 160 villages had both an idle adult and a free job block. Claim rate by kind: composter 80%, blast furnace 77%, lectern 74%, smoker 70%, brewing stand 69%, cauldron 68%, cartography table 67%, smithing table 66%, grindstone 63%, stonecutter 62%, loom 62%, fletching table 59%, barrel 41%.
- **The cause is in the AI.** A Villager only looks at the 5 nearest free job sites within 48 blocks, and claims one only if it can find a complete path to it (`AcquirePoi`, `SCAN_RANGE = 48`). Villages are often 100 to 180 blocks across, and terrain fitting leaves some workstations behind blocks or up steps. Unreachable sites are retried on a backoff, which is why the numbers keep creeping up over a second day.
- **Duplicates.** Many job blocks are second copies of the same kind (2 to 4 cauldrons in a tannery, two looms, several farms' composters). They add to the job-block count but not to distinct professions.
- **Beds.** 1,028 of 1,349 beds (76%) were claimed. Bed + job is usually limited by job sites, not beds: in 86 of 160 villages the job-block count was the smallest of (beds, job blocks, employable adults). Employable adults were the limit in 42 and beds in 22.
- **Biome.** Savanna villages are small (median 5 Villagers, 5 beds). Taiga villages have many babies (median 2.5) and their job blocks are often unreachable (only 2.5 of 5.8 claimed). Snowy and plains do best.

### Bed density

For each claimed bed, the number of *other* beds in the same village within ±r blocks horizontally and ±3 vertically. 1,028 claimed beds in 160 villages.

| Radius | Biome | Claimed beds | Mean others | Median | P90 | P99 | Max | Villages whose max is >= 2 | >= 3 |
|---|---|---|---|---|---|---|---|---|---|
| 4 | plains | 259 | 0.02 | 0 | 0 | 1 | 1 | 0% | 0% |
| 4 | desert | 246 | 0.15 | 0 | 1 | 1.6 | 2 | 6% | 0% |
| 4 | savanna | 119 | 0.03 | 0 | 0 | 1 | 1 | 0% | 0% |
| 4 | snowy | 216 | 0.25 | 0 | 1 | 1 | 2 | 3% | 0% |
| 4 | taiga | 188 | 0.08 | 0 | 0 | 1 | 1 | 0% | 0% |
| 4 | **all** | 1028 | 0.11 | 0 | 1 | 1 | **2** | 2% | 0% |
| 6 | plains | 259 | 0.08 | 0 | 0 | 1 | 1 | 0% | 0% |
| 6 | desert | 246 | 0.50 | 0 | 1 | 2 | 2 | 31% | 0% |
| 6 | savanna | 119 | 0.03 | 0 | 0 | 1 | 1 | 0% | 0% |
| 6 | snowy | 216 | 0.36 | 0 | 1 | 1.8 | 2 | 9% | 0% |
| 6 | taiga | 188 | 0.10 | 0 | 0 | 1 | 1 | 0% | 0% |
| 6 | **all** | 1028 | 0.23 | 0 | 1 | 2 | **2** | 8% | 0% |
| 8 | plains | 259 | 0.19 | 0 | 1 | 1 | 2 | 3% | 0% |
| 8 | desert | 246 | 0.75 | 1 | 2 | 2 | 3 | 41% | 3% |
| 8 | savanna | 119 | 0.13 | 0 | 1 | 1 | 1 | 0% | 0% |
| 8 | snowy | 216 | 0.44 | 0 | 1 | 2 | 2 | 19% | 0% |
| 8 | taiga | 188 | 0.16 | 0 | 1 | 1 | 1 | 0% | 0% |
| 8 | **all** | 1028 | 0.37 | 0 | 1 | 2 | **3** | 12% | 1% |

Per claimed bed, all villages together (number of beds with 0 / 1 / 2 / 3 other beds nearby):

| Radius | 0 | 1 | 2 | 3 |
|---|---|---|---|---|
| ±4 | 918 | 106 | 4 | 0 |
| ±6 | 809 | 198 | 21 | 0 |
| ±8 | 696 | 290 | 40 | 2 |

Per village, the highest count for any claimed bed: at ±4, 115 villages have 0, 42 have 1 and 3 have 2. At ±6: 98, 49 and 13. At ±8: 75 with 0, 65 with 1, 19 with 2 and 1 with 3 (a desert village). Counting every bed, claimed or not, gives nearly the same figures: the maximum is still 2 others at ±4 and ±6 and 3 at ±8 (2 desert villages reach 3).

Vanilla houses almost all hold one bed, and houses are spread out. The densest spots are desert and snowy houses with two beds a few blocks apart, and desert houses packed tightly together.

## Summary

- **A typical vanilla village** (median) generates **8 Villagers** (7 to 8 adults, about 1 baby, 0 to 1 nitwit), **8 beds** and **6 job blocks** of **4 kinds**. P20 to P80: 5 to 12 Villagers, 5 to 13 beds, 4 to 9 job blocks.
- **After one in-game day the median village has 3 Villagers with both a bed and a job site** (P20 1, P80 5, max 16), holding **3 distinct professions** (P20 2, P80 3, max 7). A second day adds roughly 10%.
- **Thresholds against vanilla (one day, all biomes):** bed + job >= 3 is met by 56% of villages, >= 4 by 39%, >= 5 by 24%, >= 6 by 18%, >= 8 by 6%. Distinct jobs >= 2: 81%, >= 3: 52%, >= 4: 18%, >= 5: 7%.
- **Biome matters.** Plains and snowy villages do best (median 4 bed + job, 78% reach 3). Savanna and taiga do worst (median 2, a third to two-fifths reach 3).
- **Bed crowding is very low in vanilla.** No claimed bed has more than **2 other beds within ±4 or ±6 blocks** (±3 vertical), or more than **3 within ±8**. 90% of claimed beds have at most 1 neighbour even at ±8.

## Relevance

- **Village levels.** If a starting Village level should be reachable by most vanilla villages without player help, it needs about **2 housed and employed Villagers and 2 professions** (73% and 81% of villages). "3 employed Villagers and 3 professions" is a coin flip (56% and 52%). Above 4 employed or 4 professions, a vanilla village almost always needs the player to add job blocks and fix access. That could be the point where the player's work starts to show.
- **Raw counts overstate a village.** It has about twice as many job blocks as employed Villagers, so a requirement counting placed job blocks or beds is much easier to meet than one counting Villagers who have actually claimed both.
- **Crowding penalty.** A rule that triggers at **3 or more other beds within ±6 blocks** (±3 vertical) would never have fired in this sample. **4 or more within ±8** has the same margin. A ±4 box with a threshold of 3 is also clear. Desert villages are the ones to recheck if the rule is tightened.
- Run the thresholds through the `design-lens` skill before choosing them. This note only measures what vanilla generates.

## Sources

- Measured in game: Minecraft Java 26.3 dedicated server with Fabric Loader 0.20.1 and Fabric API 0.166.2+26.3, seeds 1000010, 2000013, 3000016 and 4000019, 160 villages. The measuring code was a temporary class in a throwaway copy of the mod. It isn't kept in the repository.
- Game source (Mojang mappings, from the Loom-cached `minecraft-common-…-26.3-sources.jar`):
  - `net/minecraft/world/entity/ai/behavior/AcquirePoi.java`: `SCAN_RANGE = 48`, the 5 nearest free POIs, claimed only if a complete path exists, with a retry backoff otherwise.
  - `net/minecraft/world/entity/ai/behavior/VillagerGoalPackages.java`: the core package that acquires the job site, bed (`HOME`) and meeting point.
  - `net/minecraft/world/entity/ai/village/poi/PoiTypes.java`, `net/minecraft/world/entity/npc/villager/VillagerProfession.java`: POI types, and `ALL_ACQUIRABLE_JOBS` as the `acquirable_job_site` tag.
  - `net/minecraft/data/worldgen/StructureSets.java`, `net/minecraft/world/level/levelgen/structure/placement/RandomSpreadStructurePlacement.java`: the `villages` structure set and its placement grid.
- Related note: `docs/research/vanilla-village-buildings.md` (the house templates on paper).
- Not consulted: the Minecraft Wiki.
