# Research: Vanilla Village Population, Beds, Job Sites and Bed Density

**Status:** built, see [Season 1 Villages](../season-1/villages/README.md). Measured November 2026 on a Java 26.3 server.

160 generated villages, 32 per biome, each ran for one in-game day with no players online. See also [Vanilla village buildings](vanilla-village-buildings.md).

## Findings

- **The median village generates 8 Villagers, 8 beds and 6 job blocks** of 4 kinds.
- **After one day only 3 Villagers have both a bed and a job,** in 3 different professions. Counts of placed beds and job blocks overstate that.
- **Biome matters.** Plains and snowy villages do best (median 4 with a bed and a job). Savanna and taiga do worst (median 2).
- **Beds are far apart.** No claimed bed has more than 2 others within ±6 blocks.
- **No generated Villager has a profession.** They take every job afterwards.

## Villagers, beds and job blocks

| Median per village (20th to 80th percentile) | Plains | Desert | Savanna | Snowy | Taiga | All | Max |
| --- | --- | --- | --- | --- | --- | --- | ---: |
| Villagers at generation | 10 (6-13) | 10 (6-15) | 5 (4-7) | 9 (6.2-11) | 7 (5.2-11) | 8 (5-12) | 20 |
| Beds | 9 (7-13.6) | 8 (5-14) | 5 (2.2-7.8) | 10 (7-14) | 7 (5-10.6) | 8 (5-13) | 24 |
| Job blocks | 6 (4-8.8) | 5 (2-7.8) | 6 (4-9) | 8 (5-11.8) | 5.5 (3-8) | 6 (3.8-9) | 22 |
| Bed and job after one day | 4 (2.2-5.8) | 2.5 (1-6) | 2 (1-3) | 4 (2.2-6) | 2 (0-3) | 3 (1-5) | 16 |
| Professions after one day | 3 (2-3) | 2 (1-3) | 2.5 (2-3) | 3 (2-4) | 2 (1-3) | 3 (2-3) | 7 |

On average 0.9 of the generated Villagers are babies (2.0 in taiga) and 0.7 are nitwits.

**Job blocks across all 160 villages:** composter 289, cauldron 158 and cartography table 112 are the most common, lectern 27, fletching table 27 and loom 16 the rarest.

**Villages with a profession after one day:** most often farmer 102, cartographer 53 and leatherworker 43, least often fletcher 14, fisherman 8 and shepherd 5.

## Share of villages that reach a count

Villagers with both a bed and a job, after one day:

| Biome | 2 or more | 3+ | 4+ | 5+ | 8+ |
| --- | ---: | ---: | ---: | ---: | ---: |
| Plains | 84% | 78% | 56% | 31% | 12% |
| Desert | 69% | 50% | 41% | 34% | 6% |
| Savanna | 75% | 34% | 19% | 6% | 0% |
| Snowy | 84% | 78% | 66% | 44% | 12% |
| Taiga | 53% | 41% | 16% | 6% | 0% |
| **All** | 73% | 56% | 39% | **24%** | 6% |

Distinct professions, all biomes: 2+ is 81%, 3+ is 52%, 4+ is 18%, 5+ is 7%.

**One day slightly understates an older village.** In the 40 villages that ran for two days, the mean with a bed and a job rose from 3.6 to 4.0, and the share with 5 or more from 32% to 35%. *Unverified:* where it levels off.

## Why jobs go unclaimed

- **Only 744 of 1,073 job blocks (69%) were claimed,** while 572 employable adults had no job.
- **Villagers look only at the 5 nearest free sites** within 48 blocks (`SCAN_RANGE` in `AcquirePoi`), and claim one only if a complete path exists. Failed sites are retried later, so counts keep rising slowly.
- **Villages are often 100 to 180 blocks across,** and terrain blocks some workstations.
- **Job blocks are usually the limit.** They were the smallest of beds, job blocks and employable adults in 86 villages, adults in 42 and beds in 22. 1,028 of 1,349 beds (76%) were claimed.

## Bed density

Other beds of the same village near each of the 1,028 claimed beds, within ±3 blocks vertically:

| Horizontal box | 0 others | 1 | 2 | 3 |
| --- | ---: | ---: | ---: | ---: |
| ±6 | 809 | 198 | 21 | 0 |
| ±8 | 696 | 290 | 40 | 2 |

Desert villages are the densest: 31% of them have a bed with 2 others within ±6.

## Limits of the survey

- **No Villagers were born.** They hadn't gathered the food breeding needs.
- **34 of 1,372 Villagers died,** 30 of them in snowy villages. Most suffocated, because terrain fitting sometimes buries a house.
- **5 zombie villages** with 0 Villagers are included.
- **Biomes are weighted equally,** not by how common they are.

## Sources

- Measured with a temporary class in a copy of the mod (Fabric API 0.166.2), not kept in the repository. Seeds 1000010, 2000013, 3000016 and 4000019, the first 8 villages of each type per seed.
- "Bed and job" means a living Villager with both the `HOME` and `JOB_SITE` memories. Beds are `minecraft:home` points of interest, and job blocks are those in the `acquirable_job_site` tag, inside the village's own structure pieces.
- 26.3 game source: `AcquirePoi.java`, `VillagerGoalPackages.java`, `PoiTypes.java` and `StructureSets.java`.
