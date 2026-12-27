# Research: Making the Nether Worth Staying In

**Status:** open, feeds the Nether Era in [Eras and Strongholds](../design-map.md#eras-and-strongholds). Gathered December 2026. We played none of the mods. *(source)* means read in the project's code, *(inferred)* is our reading, *(opinion)* is one person's view and *(unverified)* means we couldn't confirm it. Downloads are Modrinth's.

## Vanilla today

We checked the changelogs for 26.1 to [26.4.1](https://minecraft.wiki/w/Java_Edition_26.4.1) and found no new Nether biome, structure or resource. The last we found was the [Dried Ghast](https://minecraft.wiki/w/Dried_Ghast) in 1.21.6.

### Reasons to go

| Reason | How much you need | Repeats? |
| --- | --- | --- |
| [Blaze Rods](https://minecraft.wiki/w/Blaze_Powder) | 1 per Brewing Stand. A rod makes 2 powder, so 6 rods cover the [12 Eyes](https://minecraft.wiki/w/Stronghold) in an End portal, plus any thrown. 1 powder fuels 20 brews | Mostly once |
| [Nether Wart](https://minecraft.wiki/w/Nether_Wart) | One. It grows in any dimension on Soul Sand | Once |
| [Netherite Upgrade](https://minecraft.wiki/w/Netherite_Upgrade) | One per item, first from a Bastion, then copied for 7 Diamonds and Netherrack | First find only |
| [Ancient Debris](https://minecraft.wiki/w/Ancient_Debris) | 4 per ingot, so 40 for armour and six tools *(calculated)* | Per player |
| [Wither skulls](https://minecraft.wiki/w/Wither_Skeleton_Skull) | 3 per Wither, at 2.5% a kill (5.5% with Looting III) | Yes, usually farmed |
| [Bartering](https://minecraft.wiki/w/Bartering) | The only renewable Quartz, Soul Sand, Crying Obsidian and Blackstone | Yes |
| [Travel](https://minecraft.wiki/w/The_Nether) | 1 block is 8 in the Overworld | Yes |

Debris comes in up to two clusters per chunk: 0 to 3 blocks around Y 16 (between 8 and 24), and 0 to 2 anywhere from Y 8 to 119. That averages about 1.6 per chunk, and it avoids air.

### What makes living there hard

- Beds explode. The single-use [Straw Bed](https://minecraft.wiki/w/Java_Edition_26.3) from 26.3 just breaks.
- Water only exists in cauldrons, so farmland stays dry. Crops [still grow](https://minecraft.wiki/w/Tutorial:Nether_survival), but slowly, and Sugar Cane can't.
- No day, weather or working clock. Compasses and maps don't work normally, and lava flows twice as far.
- The calmest biome, the [Warped Forest](https://minecraft.wiki/w/The_Nether), covers only 8.5% of the Nether.

### What already helps

- **[Respawn Anchors](https://minecraft.wiki/w/Respawn_Anchor)** hold 4 respawns, shared by everyone who uses them. Then you respawn at world spawn.
- **Repellents.** [Hoglins](https://minecraft.wiki/w/Hoglin) keep 7 blocks from Warped Fungus, portals and anchors. Idle [Piglins](https://minecraft.wiki/w/Piglin) avoid soul fire, but ignore it while chasing you.
- **Food:** Hoglins can be bred, and mushrooms grow on Nylium.
- **[Lodestones](https://minecraft.wiki/w/Lodestone)** now cost an Iron Ingot, not Netherite, and make compasses work.
- **[Striders](https://minecraft.wiki/w/Strider)** cross lava at 4.2 blocks a second, 9.1 when boosted.
- **Villagers** can sleep in beds there.

## Mods and data packs

| | Downloads | Licence | Fabric build |
| --- | --- | --- | --- |
| [Incendium: Reignited](https://modrinth.com/datapack/incendium) | 1.3K (released 25 December) | Stardust Labs | 26.4 |
| [Incendium Legacy](https://modrinth.com/datapack/incendium-legacy) | 11.0M | Stardust Labs | Up to 26.3 |
| [BetterNether](https://modrinth.com/mod/betternether) | 14.1M | MIT code | 26.x |
| [YUNG's Better Nether Fortresses](https://modrinth.com/mod/yungs-better-nether-fortresses) | 25.0M | LGPL-3.0 | 26.1.2 |
| [Amplified Nether](https://modrinth.com/mod/amplified-nether) | 2.5M | Stardust Labs | 26.4.1 |
| [Cinderscapes](https://modrinth.com/mod/cinderscapes) | 1.4M | LGPL-3.0 | 26.2, 26.3 alpha |
| [Biomes O' Plenty](https://modrinth.com/mod/biomes-o-plenty) | 40.3M | All rights reserved | 26.x |
| [Bygone Nether](https://modrinth.com/mod/bygone-nether) | 7.4M | MIT | 1.21.11 |
| [Nether Depths Upgrade](https://modrinth.com/mod/nether-depths-upgrade) | 3.4M | MIT | 1.21.1 |
| [Piglin Proliferation](https://modrinth.com/mod/piglin-proliferation) | 0.5M | MIT code, CC BY-NC-SA assets | None |
| [My Nether's Delight](https://modrinth.com/mod/my-nethers-delight) | 5.7M | All rights reserved | [Port](https://modrinth.com/mod/my-nethers-delight-refabricated), 26.4 |
| [Infernal Expansion](https://modrinth.com/mod/infernal-expansion) | 59K | Apache-2.0 | None, stopped at 1.19 |

Stardust Labs' licence bans using its work in AI projects, so for its two packs we read only public pages and issues.

**Incendium.** Seven new biomes, 64 blocks more height and 9 or more structures. Players clear structures for unique weapons, rescue a ghastling mount that fights Ghasts, and summon a boss.

- Complaints about the old version: its castle [swarms you at the door](https://github.com/Stardust-Labs-MC/Incendium/issues/150), some unique weapons [lose to a Power V bow](https://github.com/Stardust-Labs-MC/Incendium/issues/152), and it [lagged servers](https://github.com/Stardust-Labs-MC/Incendium/issues/144). The team said the rewrite would address all three. It's too new for reviews.

**BetterNether.** Over twenty biomes stacked from lava floor to ceiling, farmable plants and black apples, and its own farmland that needs no water *(source)*. Redstone and Lapis ores generate too *(source)*. Gear is Cincinnasite, then Ruby. Abandoned Nether Cities are the big find.

- Cincinnasite-Diamond tools [beat Netherite](https://github.com/paulevsGitch/BetterNether/issues/253) for far less work.
- City chests gave [10 Netherite Blocks in minutes](https://github.com/quiqueck/BetterNether/issues/318), and players built over the guards to reach them. The developers cut that to about 1 in 10,000 of the city's "surprise" chests, and about 2% of the bonus chests in the Wither Skeleton towers.
- City spawners made [Wither Skeleton farms pointless](https://github.com/quiqueck/BetterNether/issues/185).
- One player loved the look but [couldn't walk the streets](https://github.com/quiqueck/BetterNether/issues/268) for Wither Skeletons.

**Amplified Nether.** Terrain 256 tall and biomes in three dimensions, with nothing else added. One server owner [praised](https://github.com/Stardust-Labs-MC/Amplified-Nether/issues/12) it for feeling new "without overwhelming players".

**YUNG's Better Nether Fortresses.** Bridges, a Keep, and Lava Halls below ([layout details](structure-mods.md)). It changes the trip players already make. One says fortresses [appear too often](https://github.com/YUNG-GANG/YUNGs-Mods/issues/118).

**Cinderscapes.** Four polished biomes, mainly for builders. Its quartz biome was [too generous](https://github.com/terraformersmc/cinderscapes/issues/88), so the team darkened it to let more mobs spawn. Players also want its [scorched trees](https://github.com/terraformersmc/cinderscapes/issues/143) to be growable.

**Biomes O' Plenty.** Players asked for its Nether blocks to be [renewable](https://github.com/Glitchfiend/BiomesOPlenty/issues/2159).

**Bygone Nether.** New structures by biome, plus an escort: give a Piglin prisoner gold and he follows you. Ring a Netherite Bell near him and he's freed, and throws you a special shield *(source)*.

**Nether Depths Upgrade.** Nine lava fish, and a potion and enchantment for going into lava. Lava fishing was added after [a player asked](https://github.com/Scouter456/Nether_Depths_Upgrade/issues/1).

**Piglin Proliferation.** Alchemists heal other Piglins and barter brewing goods. Travellers camp, ignore missing gold armour, and barter compasses to random biomes or structures.

**My Nether's Delight.** Meals from Hoglin, Strider and Ghast, new crops, and farmland that [uses nearby heat](https://modrinth.com/mod/my-nethers-delight) instead of water.

**Also:** [Jaden's Nether Expansion](https://modrinth.com/mod/jadens-nether-expansion) (4.3M, CC BY-NC-ND, now NeoForge 1.21.1) reworks vanilla's biomes one at a time. [Hearths](https://modrinth.com/datapack/hearths) (6.9M) adds towers nearly 100 blocks tall that double as lifts between levels.

## Living there

- **Mojang wanted it.** For 1.16 a designer said they ["want players to be able to live in the Nether"](https://gamerant.com/minecraft-interview-players-live-in-nether-update/), and suggested starting in the Warped Forest.
- **It's possible.** A [PC Gamer writer](https://www.pcgamer.com/i-took-a-one-way-portal-to-minecrafts-updated-nether-and-tried-to-live-there/) settled there on mushroom soup, gold boots and an anchor. Hoglins were too dangerous to farm early, and iron from bartering was too rare to rely on.
- **Small gaps hurt.** Players discussing Nether-only worlds listed [paper, sugar, feathers, iron and diamonds](https://github.com/terraformersmc/cinderscapes/issues/65) as missing or very hard to get.
- **Exclusive isn't the same as home.** In a [2018 thread](https://feedback.minecraft.net/hc/en-us/community/posts/360022215572), before the Nether Update, one player said that when something only works in an inconvenient place, people "make AFK farms" there, not bases. Another wanted it harder, not more inviting *(opinions)*.
- **The roof is where many farms go.** Several [gold farm designs](https://minecraft.wiki/w/Tutorial:Zombified_piglin_farming) sit above the bedrock, where little needs spawn-proofing.
- **Servers build roads.** 2b2t's [highways](https://2b2t.miraheze.org/wiki/Nether_highways) have ring roads, a grid and groups who maintain them. People mostly pass through *(inferred)*.
- **Piglin settlements are rare.** Incendium Legacy has a [village of passive Piglins](https://stardustlabs.miraheze.org/wiki/Piglin_village), described as a place to rest and gather. BetterNether's city is a ruin. We found no mod where a Piglin settlement grows or remembers you.
- **Bartering gets automated.** [Bartering Station](https://modrinth.com/mod/bartering-station) (7.8M, MPL-2.0, Fabric 26.4.1) feeds gold to 6 Piglins and collects the results.

## Technical notes

- **Biomes.** Fabric API's [`NetherBiomes`](https://github.com/FabricMC/fabric-api/blob/HEAD/fabric-biome-api-v1/src/main/java/net/fabricmc/fabric/api/biome/v1/NetherBiomes.java) adds a biome at a climate point. Cinderscapes uses it, or [Biolith](https://github.com/terraformersmc/biolith), which warns that updates may move biomes in existing worlds.
- **Own world types are risky.** After [removing](https://github.com/quiqueck/BetterNether/issues/196) or [updating](https://github.com/quiqueck/BetterNether/issues/239) BetterNether, some players couldn't enter the Nether.
- **Height.** Raising it over existing chunks makes the new part [Plains](https://github.com/Stardust-Labs-MC/Amplified-Nether/issues/15), with [Overworld mobs and rain](https://github.com/Stardust-Labs-MC/Amplified-Nether/issues/14). Terrain up to 256 also [leaves no room for roof farms](https://github.com/Stardust-Labs-MC/Amplified-Nether/issues/3) without another pack. Incendium and Amplified Nether both ask for a fresh Nether.
- **Debris** [stays at vanilla heights](https://github.com/Stardust-Labs-MC/Amplified-Nether/issues/16) in Amplified Nether.
- **Structures.** BetterNether works out where vanilla will put Bastions and [skips a city that would overlap](https://github.com/quiqueck/BetterNether/blob/999ffd7/src/main/java/org/betterx/betternether/world/structures/city/CityStructure.java), losing about 10% of sites. It lets Fortresses cut through.
- **Fortress mobs** [didn't spawn in modded biomes](https://github.com/YUNG-GANG/YUNGs-Mods/issues/108) inside YUNG's fortresses (NeoForge, one report).

## What repeats across them

- Most vanilla reasons to go end after one find, or become a farm.
- Most of these mods add places to see and fight in. Few add food, farming or neighbours.
- Food mods replace water with heat or special soil.
- Rich loot in an unprotected structure gets reached by building round the guards.
- Generous ore or gear undercuts Netherite and existing farms, and authors later cut it.
- Players ask for new plants and blocks to be renewable.
- Changing height or world type is what breaks existing Nethers.

## Not verified

- How many players live in the Nether, with or without mods. We found single accounts, not numbers.
- Reddit and CurseForge comments, which we couldn't read. Opinions here lean towards people who file bug reports.
