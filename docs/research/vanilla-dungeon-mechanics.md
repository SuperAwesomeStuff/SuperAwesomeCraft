# Research: What vanilla offers for dungeons, arenas and portals (Java 26.4)

**Status:** background for the first [Stronghold](../design-map.md#eras-and-strongholds). Checked December 2026 against decompiled Java 26.4 and the 26.4.1 data files. The classes used show no behaviour change in 26.4.1. Facts come from that code unless a link says otherwise. Nothing was tested in game.

## Structure generation

**Jigsaw** (`JigsawStructure`) joins templates from data.

- **Limits:** `size` is 0 to 20 steps from the start piece. `max_distance_from_center` is at most 128 blocks horizontally, or 116 with terrain adaptation. Structure blocks save up to 48 per axis.
- **Only the start piece is certain.** Every other piece must fit free space, or its pool's fallback is tried.
- **Height:** `start_height`, optionally relative to the surface.
- **Terrain adaptation:** `beard_thin` (villages) and `beard_box` (Ancient City) shape the ground round pieces. `bury` (vanilla Stronghold) and `encapsulate` (Trial Chambers) pack solid terrain round them ([Jigsaw structure][jigsaw]).
- **Pool aliases** swap pools once per structure, so one Trial Chamber uses the same ranged mob throughout.

**Code-built:** the vanilla Stronghold (`StrongholdStructure`) picks pieces in Java, up to 50 deep and 112 blocks out, and regenerates until it has a portal room. Jigsaw has no such retry.

**Placement** comes from a structure set:

| Type | How it works | Example |
|---|---|---|
| `random_spread` | One try per grid cell of `spacing` chunks, at least `separation` apart | Trial Chambers 34 / 12 |
| `concentric_rings` | A fixed `count` in rings round the origin, nudged towards preferred biomes | Vanilla Stronghold: 128, first ring about 1,400 to 2,700 blocks out |

- `frequency` randomly skips tries. `exclusion_zone` (deprecated) avoids one other set within 1 to 16 chunks, as outposts do with villages.
- The biome tag is checked at one point: the start piece's centre for jigsaw.
- Chunks that already exist don't gain a new structure (*inferred*).

**Commands:**

- `/place structure` ignores biomes and doesn't save a structure start, so bounds checks and spawn overrides **don't work on placed copies**.
- `/place jigsaw` ignores pool aliases. `/place template` places one piece. `/test` runs game tests.
- `/locate structure` searches 100 grid cells out. Eyes of Ender follow the `eye_of_ender_located` structure tag.

## Trial Chambers

**Trial spawners** (`TrialSpawnerState`):

- **Start:** a Survival or Adventure player within 14 blocks and in line of sight. Others then join by range alone.
- **Scaling** is by count only, rounded down. Mob health and damage don't change. Players who leave or die stay counted.

| Spawner | At once | Per extra player | Total | Per extra player |
|---|---|---|---|---|
| Default | 2 | +1 | 6 | +2 |
| Most melee, ranged | 3 | +0.5 | 6 | +2 |
| Breeze | 1 | +0.5 | 2 | +1 |

- **No loss state.** Once active, it keeps going with nobody there, and has no timeout.
- **A mob more than 47 blocks away, or unloaded, counts as defeated** ([Trial Spawner][spawner]).
- **Spawning needs** free space and line of sight from the spawner, so blocks can stall it (*inferred*).
- **Reward:** one ejection per counted player, all from one randomly chosen loot table. Anyone can pick the items up.
- **Cooldown:** 30 minutes.
- **Ominous:** a player with Bad Omen or Trial Omen restarts it, even on a normal cooldown, with a second config. Every 8 seconds it drops an item, such as a lingering potion, over a random mob or player.

**Vaults** (`VaultServerData`) save the UUIDs of up to 128 rewarded players. The 129th pushes out the oldest, who could then loot again.

**Data or code?** Mobs, their NBT, equipment, counts, timing, range, loot tables and vault keys are all data. Formulas and states are code. A mob given any NBT beyond its `id` skips its normal spawn setup, including default gear; the separate `equipment` field avoids that.

## Existing protection

| Block | Survival mining | Explosions |
|---|---|---|
| Bedrock, barrier, End Portal Frame | Impossible | Immune |
| Reinforced Deepslate | 82.5 s with any tool, no drop | Resistance 1,200; Wither and dragon can't break it |
| Obsidian | 250 s by hand, far less with a diamond pickaxe | Resistance 1,200; the Wither breaks it |
| Trial spawner, vault | 75 s with any tool | Resistance 50, survives TNT; the Wither breaks it |

**Elder Guardian:** every 60 seconds it gives Mining Fatigue III for 5 minutes to Survival and Adventure players within 50 blocks, through walls. Mining drops to 2.7% speed. Building isn't affected.

**Ender Dragon** (`EnderDragonFight`): breaks blocks it touches unless they're in `dragon_immune`. Nothing stops building. The fight runs while a player is within 192 blocks of its centre, and otherwise pauses without resetting.

**Wither:** breaks any nearby block outside `wither_immune` after taking damage. It heals 1 health per second, never despawns and has no leash. Both bosses need `mobGriefing` to break blocks.

**Area controls:**

- **Structure spawn overrides** replace natural spawns in the whole box or just the pieces. Trial Chambers use empty lists.
- **Environment attributes** apply per dimension, biome, time or weather, **not per structure**. They cover beds, raids and natural spawns, among others, but not mining, building or teleporting.
- **Block edits** are only refused by spawn protection, the world border and Adventure mode (per player).

**In Trial Chambers** no code stops mining, building, pearls or pillaring. The walls are ordinary tuff bricks and copper. Spawned mobs that can't reach anyone keep their usual AI and never despawn, and the spawner waits.

## Nether portals

- **Lighting:** any fire placed in a frame (`BaseFireBlock.onPlace`) calls `PortalShape`. The opening must be empty and 2×3 to 21×21. Corners aren't needed.
- **What allows it:** the dimension must be the Overworld or Nether (hard-coded), and the frame must be in the `nether_portal_frame` block tag (only obsidian). No player or progress check exists.
- **Game rule:** `allow_entering_nether_using_portals` stops travel to the Nether for the whole server, but not lighting.
- **Linking** (`PortalForcer`): coordinates are divided by 8 going in and multiplied by 8 coming out. It uses the nearest portal within 16 blocks in the Nether or 128 in the Overworld (a square). Otherwise it builds one within 16 blocks, or on a platform at Y 70 or higher.
- **A pre-placed lit portal** works at once for anyone, and Nether portals within range can link back to it. It has no lock. Portal blocks can't be mined, but an explosion or an incomplete frame removes them. *Unverified* in game.

**Ruined Portals** get one try per 40×40 chunks (640 blocks). They hold 11 to 17 obsidian (25 to 31 in giants, 5% of them), and 15% of it turns to crying obsidian, which doesn't count as frame. Chests roll 4 to 8 items. Obsidian, flint and steel, and fire charges are each in about 46% of chests ([Ruined Portal][ruined]).

## Structure bounds and state

- **Lookup:** `StructureManager.getStructureAt` tests the whole box, which grows 12 blocks each way with terrain adaptation. `getStructureWithPieceAt` tests exact piece boxes. Both take any position. Loot and advancement location checks use pieces.
- **Saved per structure:** its pieces and a `references` count used by map searches. There's no "cleared" flag.
- **Where vanilla keeps fight state:** block entities (trial spawners, vaults) or per-dimension `SavedData` (raids, the dragon).

## Mobs for close quarters

| Mob | Health | Attack (base or Normal) | Special |
|---|---|---|---|
| Breeze | 30 | 1 per wind charge | Leaps, knocks back, deflects projectiles |
| Warden | 500 | 30, sonic boom 10 | Boom reaches 15 blocks through walls; Darkness; digs away after 60 s undisturbed unless persistent, as trial spawner mobs are |
| Evoker | 24 | Fangs 6 | Summons 3 vexes (14 health) that fly through walls |
| Ravager | 100 | 12, roar 6 | Shield blocks stun it for 2 s half the time |
| Elder Guardian | 80 | 8 | Mining Fatigue; needs water to move well |
| Piglin Brute | 50 | 7, plus golden axe 6 | Zombifies after 15 s in the Overworld unless `IsImmuneToZombification` is set |
| Creaking | 1 | 3 | Freezes when watched; can't be hurt while its Creaking Heart stands |
| Frostbite (new in 26.4) | 24 | 3 | [Zombie variant][frostbite]; Freezing for 3 s; about 25% throw ice balls up to 16 blocks |

[jigsaw]: https://minecraft.wiki/w/Jigsaw_structure
[spawner]: https://minecraft.wiki/w/Trial_Spawner
[ruined]: https://minecraft.wiki/w/Ruined_Portal
[frostbite]: https://minecraft.wiki/w/Frostbite
