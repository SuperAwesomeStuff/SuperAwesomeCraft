# Research: Village quest ideas, camp maps and findable visit quests

Background for tuning the Village quest board ([Season 1 Villages](../season-1/villages/README.md#quests), [quest list](../season-1/villages/quests.md), `QuestTemplates.java` and `QuestBoard.java` in `com.superawesomestuff.craft.village.quest`). Read [Quest boards](quest-boards.md) first; this note builds on it.

What the solo playtest (about 11 hours, Village level 3) showed:

- Quests that matched what was already nearby got done: breeding horses, cows, sheep and pigs, a nearby mineshaft, mob drops (bones, gunpowder) and crafting (beds, torches, bookshelves).
- The same few came up again and again (Bring Bones, Bring Gunpowder, Make Beds and Breed Horses about 4 times each).
- Most "visit a biome" and "visit a structure" quests felt impossible: there was no way to know where the place was.
- Kill quests near the Village were abandoned (spiders 2 of 6) because mobs didn't come close enough.
- The player suggested using "camp maps" so a quest gives a chance to find something new.

Gathered December 2026 from the vanilla 26.4 jar in the Loom cache (data files and decompiled classes), minecraft.wiki, Mojang's snapshot posts, Mojira and the existing research notes. Anything marked *(unverified)* couldn't be confirmed from these sources.

## 1. What "camp maps" are

**Abandoned camps are real, added in 26.3.** They're small surface structures: a wool tent and a campsite with chests and barrels.

- **History.** 26.3 Snapshot 1 added Abandoned Camps with loot chests and barrels. Snapshot 6 added a variant for each biome. Snapshot 7 added explorer maps to camps "that point to other Abandoned Camps in several biomes" and gave map icons a facing direction. Snapshot 8 renamed the maps (Abandoned Campsite Map became Abandoned Camp Map; the biome maps became "*Biome* Camp Map"). *(Snapshot posts read through search summaries; minecraft.net timed out when fetched directly.)*
- **Where.** 18 biomes, one structure per biome (`abandoned_camp_<biome>`): Bamboo Jungle, Birch Forest, Cherry Grove, Dappled Forest, Flower Forest, Forest, Meadow, Old Growth Birch Forest, Old Growth Pine Taiga, Old Growth Spruce Taiga, Pale Garden, Savanna, Snowy Taiga, Sparse Jungle, Swamp, Taiga, Windswept Forest, Wooded Badlands. *(jar: `worldgen/structure/abandoned_camp_*.json`; minecraft.wiki)*
- **How common.** One structure set, `random_spread`, spacing 37 chunks, separation 8. So about one try per 592 × 592 block cell, and only in those biomes. Rarer than villages (spacing 34) but in very common biomes. *(jar: `worldgen/structure_set/abandoned_camp.json`)*
- **The camp maps.** The common chest's last pool always rolls one of 8 **Camp Maps** (`minecraft:abandoned_camp_map` with the `exploration_map` function), each pointing to a camp in another biome: Bamboo, Birch Forest, Cherry Grove, Dappled Forest, Flower Forest, Pale Garden, Swamp, Windswept Forest. The wiki says 12.5% each, and that a camp map isn't made if no camp exists outside the biome it came from. *(jar: `loot_table/chests/abandoned_camp_common_chest.json`; minecraft.wiki Explorer Map)*
- **The secret chest.** A rarer hidden oxidized copper chest, often under other blocks, always rolls one of 7 bigger maps: Buried Ancient City, Buried Trial Chambers, Buried Mineshaft, Desert Pyramid, Jungle Pyramid, Warm Ocean Ruins, Woodland Mansion (about 14.3% each), plus a Diamond or potions and ingots. *(jar: `abandoned_camp_secret_chest.json`; minecraft.wiki Abandoned Camp)*
- **Not from the Cartographer.** No vanilla trade sells camp maps. The Cartographer's maps are village maps and swamp hut and jungle temple maps (level 2), ocean monument and trial chamber maps (level 3) and the mansion map (level 5). *(jar: `villager_trade/cartographer/`)* Our own catalogue sells the jungle, swamp, ocean, trial and woodland maps ([trades](../season-1/villages/trades.md)).
- **So "camp maps" most likely means** the maps found in camp chests: you reach one camp and it hands you a map to the next camp, or (from the secret chest) to a bigger structure. It's a chain that turns one find into a lead. With per-player loot (0.8.0), every player rolls their own camp chest, so every visitor gets a map.

## 2. How vanilla explorer maps find their target

- **The loot function.** `exploration_map` has `destination` (a structure tag), `decoration`, `zoom` (default 2), `search_radius` (default **50**) and `skip_existing_chunks` (default **true**). With skipping on, it first claims the structure it's generated in (so a camp's map doesn't point at itself), then calls `ServerLevel.findNearestMapStructure`. *(decompiled `ExplorationMapFunction`, 26.4)*
- **Trade maps** set `search_radius: 100`. The wiki: trade maps that find nothing "within a reasonable distance" are discarded; loot maps with nothing found come out blank, and buried treasure maps are discarded. *(jar; minecraft.wiki Explorer Map)*
- **The radius isn't in chunks.** For `random_spread` structures, `getNearestGeneratedStructure` steps through placement cells (`index × spacing`), so radius 50 for camps (spacing 37) can reach about 50 × 37 × 16 ≈ 29,600 blocks. It searches ring by ring and stops at the first hit. *(decompiled `ChunkGenerator`, 26.4)*
- **`/locate`** uses structure radius 100 (cells, the same method), biome radius 6,400 blocks sampled every 32 horizontally and 64 vertically, and POI radius 256. It times itself and logs "Locating element {} took {} ms". *(decompiled `LocateCommand`)*
- **Cost and lag.** Searches that have to check whether a structure was already "found" need the candidate chunks' structure data, which can mean loading or generating chunks. Mojira has a cluster of freezes: MC-145782 (game frozen until a mansion is found), MC-242006 (up to 20 minutes after levelling a Cartographer), MC-149962 (freeze while a Cartographer levels up), MC-132807 (lag when a structure is located by command or map). Mods such as Maps of the Unknown defer the search until the player uses the map. *(Mojira; Modrinth)* How much cheaper a search with skipping off is wasn't measured *(unverified)*: the mod's outpost search already uses `skip_existing_chunks=false`.
- **Our code.** `QuestBoard.freeOutpost` calls `findNearestMapStructure(..., OUTPOST_SEARCH_CHUNKS = 32, false)`. The comment says "in chunks", but outposts have spacing 32, so that's up to about 32 × 32 × 16 ≈ 16,000 blocks, not 512. Worth knowing before reusing it for "near the Village".

Structure spacing in 26.4 (chunks), for judging how far a target usually is: shipwreck 24, ocean ruin 20, ancient city 24, nether fortress/bastion 27, outpost 32 (20% frequency), desert pyramid, jungle temple, igloo, swamp hut and monument 32, village and trail ruins 34, trial chambers 34, camp 37, ruined portal 40, mansion 80. Mineshafts and buried treasure are per-chunk chances. *(jar: `worldgen/structure_set/`)*

## 3. Making visit quests findable

Options, roughly from least to most work:

- **Only offer targets that exist nearby (pre-located).** When the board rolls a visit quest, search from the bell with a small radius, the way outposts work now, and drop the template if nothing is close. Store the position in the quest, like `Quest.location` for outposts.
  - Structures: radius in cells, so pick per structure: about 2 to 3 cells for 32-spacing structures is about 1,000 to 1,500 blocks. Skipping off, so it never generates chunks to check "found".
  - Biomes: sample the biome source around the bell (as `/locate biome` does, without loading chunks) out to about 1,000 blocks, and only offer biomes found. Cheap, since biome sampling is maths on the noise *(unverified: not timed)*.
  - Cost: one search per rolled visit quest, at most a few an hour per Village. Cache results per Village and structure so rerolls don't search again.
- **Say where on the board.** "Visit a shipwreck at X, Z" already exists in spirit for "Kill Pillagers at X, Z". Softer versions: "about 700 blocks north-east" (a direction and a rounded distance), or "past the river to the west". Either keeps the walk and the looking around.
- **Hand out a map.** The Steward's quest "trade" for a visit quest could give a vanilla explorer map to the stored target (made with `MapItem.create` plus `MapItemSavedData.addTargetDecoration`, as the loot function does) for a Paper or free. It's the most vanilla-feeling hint and reads without explanation. Since the target is already located, there's no search at hand-out.
- **Compass or lodestone-style pointer.** A compass bound to the target (a `lodestone_tracker` component without a lodestone). Feels like magic more than a map; less informative about terrain.
- **Use camp maps as the lead.** A level 1 "Visit an abandoned camp" quest (camps are in common forest, taiga, savanna and swamp biomes), then the camp's own map leads to the next camp, and the secret chest to trial chambers or an ancient city. The board could also offer "Visit a *biome* camp" for the 8 biomes with camp maps.

**Does it spoil exploration?** Partly, and less than it looks:

- The playtest says the alternative isn't exploration, it's an unfinishable quest. A known destination still needs the trip, the terrain and whatever's on the way.
- Vanilla already does this: explorer maps, `/locate` for admins, eyes of ender for strongholds.
- Keep some quests open: biome quests can stay "any forest" when a forest is within sight of the Village, and higher-level quests can give a direction but not a map.
- The [design-lens](game-design-101.md) view: a quest is a steering tap. An unfindable target steers nobody; a findable one steers players into new content, which is what the visit category is for.

## 4. Fixing kill quests near the Village

Why they stall: hostile mobs need darkness, and a Village is lit and full of iron golems, cats and Villagers' lamps. The current radius is 64 blocks from the bell (`QuestBoard.VILLAGE_RADIUS`). Spiders are neutral in daylight. Golems often get the kill first.

Options:

- **Widen the radius** to about 128 blocks. Simple, but still depends on darkness around the Village.
- **Count kills anywhere at night** (or anywhere at all) for zombies, skeletons and spiders, and keep "near the Village" only for raiders. The 0.7.0 "remote progress counts once, nearest recently visited Village" rule already stops one kill paying many Villages.
- **Count mobs that threaten the Village.** A kill counts if the mob was targeting a Villager, golem or player inside the Village's area, or was a siege zombie. Vanilla zombie sieges: at midnight, a 10% chance, with a player inside a logical village; up to 20 zombies spawned around a point 32 blocks from the player, ignoring normal spawn rules. *(minecraft.wiki Zombie siege)* Nice flavour, but rare: it can't carry a quest alone.
- **Defend the Village as an event.** A quest that, when the board shows it, spawns a small roaming band at night near the Village (the "drive off a roaming band" idea already in the README). Reliable, but new behaviour.
- **Recommended:** rename them "Kill zombies" (and so on) and count anywhere, at lower pay than outpost quests; add one "Defend the Village" kind that counts mobs targeting Villagers or golems within 128 blocks, plus siege zombies.

## 5. New quest ideas

Level is the Village level the quest first appears at. Checked against the [trade list](../season-1/villages/trades.md): none of these asks you to hand in something Villagers sell. Several are **action** quests (counted when you do them, like breeding), which also suits items Villagers buy (fish).

| # | Quest | Level | Category | What it asks | Why it's doable |
| --- | --- | ---: | --- | --- | --- |
| 1 | Visit an abandoned camp | 1 | Exploration | Stand inside any camp, pre-located near the Village | Camps are in 18 common biomes; the camp then hands you a map onward |
| 2 | Visit a nearby village | 1 | Exploration | Another vanilla village, pre-located | Villages are the commonest structure; a Cartographer map exists too |
| 3 | Catch fish | 1 | Fishing | Catch 5 fish of any kind (counted on the catch) | A rod and any water; fishing went unused, this is a light nudge |
| 4 | Bring Spider Eyes | 1 | Gathering | Hand in 4 | Every night's spiders; no trade sells them *(buy trade exists: check overlap)* |
| 5 | Bring Eggs or Feathers by the dozen | 1 | Animals | Collect from chickens | Villages often have chickens |
| 6 | Tame a wolf or cat | 1 | Animals | Tame 1 (counted on taming) | Cats spawn in villages; wolves in forests and taiga |
| 7 | Cure a zombie villager | 2 | Village | Cure 1 near the Village | Sieges and zombie villages bring them; it grows the Village too |
| 8 | Make Composters / Hay Bales / Chests | 1–2 | Crafting | Craft-and-hand-in kit for the Village | Wood, wheat; matches the bed and torch quests that worked |
| 9 | Ride a horse | 2 | Animals | Travel 500 blocks on a horse, camel or donkey | Follows the breeding quests players liked |
| 10 | Bring Honeycomb | 2 | Gathering | Shear 6 from nests | Bees are common in plains and flower forests; needs a campfire trick |
| 11 | Bring a Goat Horn | 2 | Gathering | Hand in 1 | Goats ram things in mountains; low amount, a memorable trip |
| 12 | Bring Pottery Sherds | 2 | Archaeology | Any 2 sherds | Brush is sold; desert wells, pyramids, ocean ruins and trail ruins have suspicious blocks |
| 13 | Bring Copper Chests | 2 | Crafting | Craft 2 (26.x block) | Copper is plentiful after any cave trip |
| 14 | Kill Squid or Glow Squid | 2 | Combat | Kill 5 (Ink and Glow Ink Sacs are sold, so count kills, not sacs) | Rivers, oceans and caves; rewards swimming players |
| 15 | Fish up treasure | 3 | Fishing | Catch 1 treasure item (saddle, name tag, bow, book, shell) | Any rod with patience; Luck of the Sea helps |
| 16 | Bring Trial Keys | 3 | Trial chambers | Hand in 3 | Each trial spawner drops one; trial chambers are common underground |
| 17 | Bring Breeze Rods | 3 | Trial chambers | Hand in 4 | The reason to fight Breezes; leads into the Mace |
| 18 | Bring Echo Shards | 3 | Exploration | Hand in 2 | Ancient city chests; secret camp chests can map one |
| 19 | Barter with Piglins | 3 | Nether | Trade 8 gold with Piglins (counted on barter) | Gold is overworld; bastions or any crimson forest |
| 20 | Ride a Strider | 3 | Nether | Travel 100 blocks on lava | Warped fungus on a stick; a fun, rare vanilla mechanic |
| 21 | Bring Gilded Blackstone | 3 | Nether | Hand in 2 | Bastions only; goes with Visit a bastion |
| 22 | Kill Hoglins or Magma Cubes | 3 | Nether | Kill 5 | Crimson forests and basalt deltas, where Nether trips go anyway |
| 23 | Visit a Nether fossil | 3 | Nether | Stand by one in a soul sand valley, pre-located | Common in soul sand valleys; a cheap search |
| 24 | Bring Dragon's Breath | 5 | End | Bottle 3 during the fight | Only on a dragon fight or respawn; group activity |
| 25 | Bring Shulker Shells | 5 | End | Hand in 4 | End cities; the step towards Shulker Boxes |
| 26 | Bring a Heart of the Sea | 3 | Exploration | Hand in 1 | Buried treasure maps come from shipwrecks and ocean ruins |
| 27 | Make Soul Lanterns | 3 | Crafting | Craft and hand in 4 | Iron nuggets and soul soil from the first Nether trip; like Make Lanterns, which worked (Campfires, Item Frames and Paintings are sold, so not those) |
| 28 | Map the Village's surroundings | 2 | Exploration | Hand in a filled, fully explored map that shows the Village | Paper and a compass; rewards walking the area |
| 29 | Win a Village bell defence | 2 | Combat | Kill 10 mobs that were attacking Villagers or golems | See section 4 |
| 30 | Bring Turtle Scutes | 3 | Animals | Hand in 2 | Breed turtles on a beach; Turtle egg is sold but not scutes |

Notes:

- **Building quests** (place 16 lanterns in the Village) are attributable, since the game knows who placed a block, but the README rules out a building category because "it's hard to say who built something". Left out.
- **Item-overlap checks.** Ink Sacs, Glow Ink Sacs, Chiseled Bookshelves, Item Frames and Paintings are sold, so they were left out. Spider eyes are a buy trade (Villagers take them), which may clash. The tests already check "no quest asks for anything a Villager sells"; buy trades need a separate decision.
- **Repetition.** With 26 level 1 templates and 4 to 6 shown, the repeats came from what players chose to finish, not only from the roll *(unverified: the board's history wasn't checked)*. Village Bounties 1.3 made refreshes "less likely to repeat recent jobs" ([quest boards](quest-boards.md#village-bounties)). A short memory of the last few completed templates per Village would do the same.

## Inspiration from other games and mods

- **Stardew Valley, Help Wanted** (https://stardewvalleywiki.com/Quests): only asks for what you can already reach ("Sandfish will never be requested until the player has unlocked the Desert"). That's the rule pre-located visit targets apply.
- **Terraria, the Angler** (https://terraria.wiki.gg/wiki/Angler, and [Terraria NPCs](terraria-npcs.md)): one fish a day, named by biome and height. Works because the request tells you where to go; the complaint is RNG on the fish. Our fishing quests should count any catch.
- **MineColonies requests** (https://minecolonies.com/wiki/systems/request/, [MineColonies](minecolonies.md)): citizens ask for exactly what their building uses. The crafting hand-ins that worked (beds, torches, bookshelves) follow the same logic: things a Village plausibly uses.
- **Bountiful** (https://modrinth.com/mod/bountiful): data-driven pools by theme (Decrees). Good for adding many small quests cheaply; its weakness is no income cap.
- **FTB Quests packs** (https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge): hand-written chapters that teach a pack's content by pointing at it, often with a reward that helps you do it. The camp map chain does the same in vanilla.
- **Village Quest** (https://modrinth.com/mod/village-quest): took combat out of its daily rotation and offers supply alternatives on Peaceful. Supports counting kills anywhere rather than demanding mobs come to you.
- **Monster Hunter investigations and Deep Rock Galactic warnings** ([quest boards](quest-boards.md)): harder variants pay more. Fits "Visit X" with a map (normal pay) versus a direction only (more pay).

## Top 5 recommendations

1. **Pre-locate every visit quest** when the board rolls it (structures within about 1,000 to 1,500 blocks, biomes sampled within about 1,000 blocks, skipping off so no chunks generate), and drop templates with nothing nearby. Fix the outpost search radius while there: it's in placement cells, not chunks.
2. **Give a lead with each visit quest.** Show direction and rough distance on the board, and let the Steward's trade for a visit quest hand out a vanilla explorer map to the stored target for a Paper.
3. **Add Abandoned Camps to level 1** ("Visit an abandoned camp", "Visit a *biome* camp"), so the camp's own maps carry players on to more camps, trial chambers and ancient cities. That's what "camp maps" means in 26.3+.
4. **Kill quests count anywhere** (zombies, skeletons, spiders), with "near the Village" kept for raiders and a new "Defend the Village" kind that counts mobs attacking Villagers or golems within 128 blocks, plus siege zombies.
5. **Widen and de-repeat the pool.** Add action quests (catch fish, tame, cure a zombie villager, barter with Piglins, ride a Strider) and trip-shaped hand-ins (Trial Keys, Breeze Rods, sherds, Goat Horn, Echo Shards), and keep a short memory of recently completed templates so the same four don't keep coming back.

## Sources

- Vanilla 26.4 jar (`~/.gradle/caches/fabric-loom/26.4/minecraft-common.jar`): `data/minecraft/worldgen/structure/abandoned_camp_*.json`, `worldgen/structure_set/*.json`, `loot_table/chests/abandoned_camp_common_chest.json`, `abandoned_camp_secret_chest.json`, `loot_table/barrels/abandoned_camp_barrel.json`, `tags/worldgen/structure/on_*_maps.json`, `villager_trade/cartographer/`, `assets/minecraft/lang/en_us.json`; decompiled with `javap`: `ExplorationMapFunction`, `ChunkGenerator`, `LocateCommand`
- https://minecraft.wiki/w/Abandoned_Camp
- https://minecraft.wiki/w/Explorer_Map
- https://minecraft.wiki/w/Zombie_siege
- https://www.minecraft.net/article/minecraft-26-3-snapshot-1, https://www.minecraft.net/da-dk/article/minecraft-26-3-snapshot-7 (via search summaries), https://feedback.minecraft.net/hc/en-us/articles/47701137203213-Minecraft-Java-Edition-26-3-Snapshot-6
- https://bugs.mojang.com/browse/MC-149962, https://bugs-legacy.mojang.com/browse/MC-145782, https://bugs-legacy.mojang.com/browse/MC-242006, https://bugs-legacy.mojang.com/browse/MC-132807, https://mojira.dev/MC-132940
- https://modrinth.com/mod/bettermaps (Maps of the Unknown)
- https://stardewvalleywiki.com/Quests, https://terraria.wiki.gg/wiki/Angler, https://minecolonies.com/wiki/systems/request/, https://modrinth.com/mod/bountiful, https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge, https://modrinth.com/mod/village-quest, https://modrinth.com/mod/village-bounties
