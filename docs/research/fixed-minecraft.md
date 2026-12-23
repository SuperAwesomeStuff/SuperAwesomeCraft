# Research: Jab's Fixed Minecraft

A survey of **Jab's Fixed Minecraft** (GitHub `GreenJAB/fixed-minecraft`, Modrinth "Jabs Fixed MC") as a source of design ideas, compared with what SuperAwesomeCraft has decided. Gathered December 2026 from:

- the source at commit `a824814` ("v4", 23 November 2026, version `26.3-v4`)
- the author's Google Doc wiki, headed "'WIKI' as of 26.3 v4"
- the GitHub README and the Modrinth page and API

Statements marked *(source)* were read in code or data files. Statements marked *(wiki)* come only from the author's wiki and weren't checked in code. Paths written as `mixin/...`, `registry/...` or `FixedMinecraft*.java` are under `src/main/java/net/greenjab/fixedminecraft/`; data paths are under `src/main/resources/`. Nothing here is a decision: the candidates at the end are **Ideas**.

## What it is

- **Goal:** "bring new balance to these broken or forgotten mechanics", touching "transport, villagers, combat, inventory, maps, night time, terrain, the dragon, advancements". It says it isn't trying to add major new mechanics or remove existing ones, and aims at the "2-week phase" where players run out of reasons to play. *(README)* That's the same symptom as our September 2026 playtest ([vision](../vision.md#the-problem)), approached by tuning vanilla everywhere rather than restructuring progression.
- **Author:** Green_Jab (Joshua Baikie), based on his YouTube video series. Major contributors: Laazuli (enchanting setup), Nettakrim (Mapbook), Quidivo (terrain). *(Credits.txt, LICENSE)*
- **Licence:** MIT. *(LICENSE, fabric.mod.json)*
- **Versions:** the current build targets **26.3** only (`"minecraft": "26.3"` in fabric.mod.json). Modrinth lists 1.20.4, 1.21.1, 1.21.4 to 1.21.11, 26.1.2, 26.2 and 26.3. **No 26.4 build yet.** Client and server both required. *(Modrinth API)*
- **Activity:** repo created March 2024; versions v2 to v4 shipped between 29 October and 23 November 2026. About 12,900 downloads and 162 followers on Modrinth, 26 stars, 15 forks and 7 open issues on GitHub (December 2026). *(GitHub and Modrinth APIs)*
- **Links:** Modrinth https://modrinth.com/mod/jabs-fixed-minecraft (the `fixed-minecraft` slug is an unrelated modpack); wiki is a public Google Doc (link in Sources).
- **Toggles:** the README says it has deliberately "no external large set of mod options", but the code now registers about **50 game rules** in five categories (enchanting, transport, combat, mobs and blocks, world and UI), most defaulting on. *(source: `registry/registries/GameRuleRegistry.java`)*
- **Bundled packs:** built-in resource and data packs, including Vanilla Tweaks resource packs, Almost Vanilla Potions, Re-covered Enchanted Books, Recolourful Containers, a "tiered crafting" progression pack (each gear tier needs the previous one) and a harder Eye of Ender pack. *(source: `resources/resourcepacks/`)*
- **Adapted code:** AppleSkin (stamina rendering), Better Bookshelves, Enchant The Rainbow, Villager Armor Layer; crafting tweaks from LuigiTime34's Better Recipes. *(Credits.txt)*

## Enchanting

The mod's biggest system. Most of it rests on XP, which we removed, but the shape is useful.

### What it does

- **Enchant capacity.** Every item has a capacity: the sum of the "power" of every enchantment it could hold at max level, times 54% (game rule `enchant_capacity_percentage`), capped at 50. Books are always 50. *(source: `FixedMinecraftEnchantmentHelper.getNewEnchantmentCapacity`)*
- **Power per enchantment** = `(7 + max level) × (level / max level)²`, rounded up, at least 1. Efficiency I–V costs 1, 2, 5, 8, 12. A one-level enchantment such as Infinity costs 8. **Curses have negative power**, so a curse frees capacity. *(source: `getEnchantmentPower`, `POWER_WHEN_MAX_LEVEL = 12`)*
- **The table** rolls one low-level enchantment, and bookshelves raise its level (up to 15 shelves). Each bookshelf also checks a random spot in range; if it lands on a **Chiseled Bookshelf** holding an enchanted book, one valid enchantment from that book is **copied** onto the item. The XP needed is the total power on the item; lapis is that ÷ 10, rounded up. The buttons preview the whole result and show whether it fills under or over half the capacity. *(wiki; menu in `registry/other/NewEnchantmentMenu.java`)*
- **Gold** costs half power, has uncapped capacity, and gets +1 level on every table enchantment where possible, even past the normal max (a gold pick can have Efficiency VI). *(wiki; half power in source)*
- **Enchanted books from the table** come out at half level, don't work in Chiseled Bookshelves and can't be raised at the anvil. *(wiki)*
- **Anvil:** can't merge enchantments from two different tools (only books, or a plain tool to repair). The cost is the total power of the result. Repairing with **one material restores 100%** and costs half the result's power in levels. A bar shows used capacity; the anvil refuses anything over capacity. *(source: `registry/other/NewAnvilMenu.java`, lines 198–205 and 274)*
- **Netherite anvil** (smithing upgrade): can go over capacity, but an over-capacity item can't have Mending. *(wiki)*
- **Villager books by biome**, built on Mojang's experimental trade rebalance: each biome has its own set of books, sold only at levels 2, 4 and 5, three books per restock, so lectern rerolling is gone. Master Librarians avoid duplicating nearby masters' books. *(wiki; `data/minecraft/villager_trade/`)*
- **Structure books:** every enchanted book found as loot is half random, half from a structure's own list (Mineshaft: Fortune, Efficiency; Ancient City: Mending, Swift Sneak; Trial Chambers: Breach, Wind Burst, Density; and so on for about 20 structures). End Cities, Igloos and Swamp Huts gain books. *(wiki; pools in `registry/registries/LootTableAdditions.java`)*
- **Super enchants:** loot (chests, mobs, fishing) has a 5% chance per enchantment to roll max level + 1 (Fortune IV) with a green glint; +10% in a Pale Garden. *(source: `applySuperEnchants`, game rule `super_enchant_chance` = 5)*
- **Other:** most exclusivity removed (Silk Touch and Fortune stay exclusive); special Protections no longer count toward the 80% cap; Aqua Affinity moves to chestplates; chainmail gives +1 Protection level per piece; the grindstone costs ¼ durability; Bane of Arthropods becomes **Bane of Invertebrates** (adds creepers, slimes, blazes, breezes and others); Impaling works on any mob touching water or rain. *(wiki)*
- **Teaching in the world:** the Stronghold library shows how to build an enchanting setup with example books. *(wiki)*

### Compared with ours

- **Capacity vs slots: same goal, different currency.** Both force choices on an item. Theirs weighs enchantments by level (Efficiency V costs 12 of a pickaxe's 26); ours charges one slot at any level and puts the level cost in materials ([enchanting](../season-1/enchanting/README.md#slots)). Ours is easier to read; theirs makes low levels nearly free to stack. **Overlap; no change suggested.**
- **Chiseled Bookshelf copying** is close to our retired [library design](../season-1/enchanting/retired/library.md) (books on shelves near the table count). Theirs is random. **Overlap with a retired design.**
- **Mixed Protections and damage enchantments:** we did the same, but kept the 80% cap. **Overlap.**
- **Biome Librarian books:** we cap Librarians at Convenience books and add only slight biome flavour to Village catalogues ([Villages](../season-1/villages/README.md#biome-variety)). **Partly conflicts** with "everything available from one Village".
- **Structure-specific books** fit our found-book rules (capped at III) and readable world generation. **New idea.**
- **Super enchants above max** conflict with our cap of III on random sources. **Conflict.**
- **Gold +1 level, uncapped:** our gold has 1 slot and no niche. **New idea** (see the end).
- **Curses with negative cost:** ours already take no slot. **Overlap.**
- **Anvil 100% repair:** ours is free in the grid at 50% per item. **Overlap; different number.**
- **Netherite anvil, XP costs, lapis by level, Bottle o' Enchanting from sculk, XP on death:** all rest on XP. **Not applicable** (no XP).
- **Bane of Invertebrates** widens a weak enchantment's targets instead of adding a new one, which fits our rule that same effect keeps the vanilla name. **New idea, small.**

## Durability and repair

### What it does

- **Netherite never breaks:** at 0 it stays at 1 durability, like an Elytra; Netherite items are blast-proof. *(source: `mixin/netherite/ItemStackMixin.java`, tag `UNBREAKABLE`)*
- **Gold repairs itself:** gold gear in a player's inventory or on an armour stand repairs fully over one in-game day (one point every `24000 / max durability` ticks). Worn armour doesn't repair. *(source: `mixin/food/ItemMixin.java` `repairGold`, game rule `gold_gear_auto_repairs`)*
- **Copper gear** has stone-like stats but **500 durability** (iron is 250), looks more oxidised as it wears, and **lightning repairs every copper item** in a struck player's inventory. *(source for 500: `mixin/enchanting/ToolMaterialMixin.java`; lightning from wiki)*
- Netherite repairs with scrap; tridents with prismarine shards; bows, crossbows and rods with string. Right-click an anvil with an iron block (or dispense one) to repair the anvil. *(wiki)*

### Compared with ours

- **Never breaking:** ours applies to all gear, not only Netherite ([durability](../season-1/enchanting/README.md#durability)). **Overlap.**
- **Repair materials** for bows, rods and tridents match ours exactly; ours repairs Netherite with Diamonds. **Overlap.**
- **Gold self-repair** and **copper lightning repair** give materials a personality without adding power. **New ideas.**

## Combat

### What it does

- **Reach by weapon:** axe, shovel and pickaxe 2.5 blocks; fist and sword 3; trident and hoe 3.5. You can hit mobs through grass. *(wiki)*
- **Swords block again:** a `blocks_attacks` component on every sword, 50% less damage in a 90° arc, no raise delay. *(source: `ToolMaterialMixin.swordBlock`)*
- **Misses** halve the swing cooldown; holding attack auto-attacks, slower than timed hits. *(wiki)*
- **Spears:** normal spears can be held forward forever at ⅔ damage; vanilla's charge attack moves to a "heavy spear" made from a Heavy Core. Spears count only horizontal speed. *(wiki; game rules `nerf_vanilla_spears`, `spears_only_horizontal`)*
- **Totems** break into a "broken totem" that a Nether Star fixes; an **Echo Totem** sends you to your spawn when it triggers; an optional game rule makes you hold a totem up like a shield. **Echo Fruit** teleports you to your last death. *(wiki)*
- **Thorns** does less damage and wear but stacks across pieces. Chainmail is craftable; leather becomes 4 Hide (also smelted from rotten flesh). *(wiki)*
- **Raids:** two thirds of Evokers become Illusioners (15-second Nausea and Blindness arrows). *(wiki; game rule `raid_replace_evokers_with_illusioners`)*
- **Respawn** with half health and hunger on Normal, 3 of each on Hard. *(wiki; `respawn_with_less_health`)*

### Compared with ours

- **Sword blocking** overlaps the problem our [shields](../season-1/shields.md) fixed: in our playtest the shield out-blocked the damage taken. A sword that blocks half of every hit with no delay would bring that problem back. **Conflict in spirit.**
- **Reach by weapon:** we treat block reach as Convenience (the Reach enchantment never affects hitting mobs). Changing attack reach is a combat-feel change with no problem behind it for us. **New, low priority.**
- **Broken totems, Echo Totem, Echo Fruit:** our graves and Potion of Teleportation already cover getting home and getting back. **Mostly overlaps.**
- **Illusioners in raids:** we decided vanilla raids stay unchanged. **Conflict.**
- **Respawn with less health:** death is already handled by graves; this adds harshness with no clear gain. **Not suggested.**

## Stamina and food

### What it does

- **Saturation becomes stamina,** shown over the hunger bar. Sprinting and jumping drain it; standing, walking and plain jumps refill it from hunger. Healing happens while stamina is at or above hunger (sneak to keep healing until stamina runs out). At 0 stamina you can't sprint, raise a shield, attack or mine. Shields have no raise delay but drain stamina. *(wiki; `mixin/food/FoodDataMixin.java`)*
- **Eating time grows with food value** (10 + 6 ticks per hunger point; bread 2 seconds). Being hit while eating restarts it. Bowl foods stack to 16. Raw meat can give Hunger. Goats drop mutton. Glistering Melon is edible. *(wiki; game rules `eat_duration_proportional_to_food`, `eat_hit_cancelling`)*

### Compared with ours

- **Stamina** changes moment-to-moment movement and combat for everyone. We decided player movement stays vanilla ([vision](../vision.md#adventuring)). **Conflict.**
- **Bowl foods stacking** is the same kind of fix as our potions stacking to 16 ([brewing](../season-1/brewing/README.md)). **New idea, tiny.**

## Night, sleep and Phantoms

### What it does

- **Phantoms** come from an **Insomnia** effect given after 7 nights without sleep (not 3), circle lower, deal no knockback, avoid cats and dive into the ground at dawn. Killing them raises an Insomnia level (up to 5) that spawns more; **sleeping with Insomnia turns it into a health boost** (2 hearts per level for 12 minutes per level) and heals 5 hearts. Beds in unsafe places can refuse you. *(wiki; `mixin/phantom/`, game rules `nights_until_insomnia` = 7, `safe_sleep_requirement`)*
- **Moon phase** is flipped (new moon hardest) and its effect on local difficulty tripled. *(source: `mixin/night/DifficultyInstanceMixin.java`)*
- **Moon buffs:** full moon gives fishing luck, the third quarter doubles crop drops, the new moon gives Looting +1 and the first quarter Fortune +1. Holding a clock shows the time, the moon phase and its buff. *(wiki; hooks in `mixin/night/ApplyBonusCountMixin.java`, `EnchantedCountIncreaseFunctionMixin.java`)*
- **Hostile mobs under the night sky drop more XP.** *(wiki)*
- **Villagers refuse to trade at night** ("shops closed"). *(source: game rule `villagers_trade_at_night` = false, `mixin/villager/VillagerMixin.java`)*

### Compared with ours

- **Phantoms:** we turned them off by default ([day and night](../season-1/day-and-night.md)). Their reworked Phantom is a decent design if a server turns them back on, but **not needed**.
- **Moon buffs** give each night and day a reason to do one thing, which our night quest also tries. Fortune +1 would break our Fortune III ceiling, so any version would need different buffs. **New idea** (see the end).
- **Night trading off:** with no sleep skip, this would lock players out of Villages for a third of every day. **Conflict.**

## Mobs

### What it does

- **Stealth:** a mob's detection range drops 2% per light level below 15 (30% in full dark), on top of vanilla's sneaking. **Wearing a mob's head cuts detection by its own kind by 75%** (zombie head vs zombies, husks and drowned; skeleton skull vs skeletons, strays, bogged and parched; also creeper, piglin and wither skeleton). *(source: `mixin/mobs/LivingEntityMixin.java`, around line 205)*
- **Stronger mobs** (game rule `stronger_mobs`): more random gear, pre-trimmed armour, and difficulty-based chances of extra health and speed. Mobs drop gear at 15% (vanilla 8.5%). Mobs spawned underground (sky light under 7) can carry a potion effect; affected skeletons may fire tipped arrows. Pale Garden mobs are elite. *(source: `mixin/mobs/MobMixin.java` line 150; rest from wiki)*
- **Biome spawns:** zombie villagers only on the surface, more endermen in deserts, cave spiders under mountains, biome variants in dungeon spawners (husks in deserts). *(wiki)*
- **Wither:** slower, circles, explodes and calls 3 wither skeletons at half health, can't heal back to phase one. **Dragon:** four crystals start the fight when approached, real boss music, charges and fireballs, faces you when perched, a world border until the first kill, more health. **Bad Omen dragon:** harder, but double breath, triple XP, plus an extra Elytra and egg. *(wiki; game rules `modified_wither_fight`, `modified_dragon_fight`)*
- **Pets and others:** tamed animals slowly regenerate; a goat horn sends your wolves to attack; Allays go in buckets and search for anything in a bundle; parrots can be picked up and put down; sniffers dig ~70 nature items; music discs become renewable; the mob-griefing rule is split into hostile and passive. *(wiki)*

### Compared with ours

- **Head disguises** give a use to the heads our [More Mob Heads](more-mob-heads.md) tables and Beheading already drop. **New idea** (see the end).
- **Light-based stealth** rewards lighting and sneaking, and touches mob AI (technical parity) only slightly. **New idea, but check parity.**
- **Stronger and buffed vanilla mobs** conflict with our Idea that a dimension's difficulty comes from new mobs, not buffed vanilla ones, and with technical parity for farms. **Conflict.**
- **Bad Omen dragon** is the same shape as our Idea "harder summoned versions of climax fights". Theirs pays out Power (an extra Elytra); ours wants challenge and cosmetics. **Overlap with an Idea.**
- **Dragon world border until the first kill:** a cheap way to keep the fight in an arena, related to our open question on protecting climax arenas. **New idea, small.**
- **Pet regeneration, goat-horn commands:** small Convenience. **Neutral.**

## Villagers and trading

### What it does

- **Five needs.** Each Villager tracks time since it last slept (won't sleep if it can see more than 1 other adult), gossiped, ate (1 food a day, from farmer-grown crops), walked 8+ blocks in one go, and saw sky light. **After 2 days without a need, every price rises by 5 Emeralds per extra day; after 7 days it refuses to trade.** A particle and a chat hint say what it wants. *(source: `mixin/villager/VillagerMixin.java` lines 180–316; 48,000 and 168,000 ticks)*
- **Villager armour** by level (none at Novice, full leather at Master), changeable in the trade screen. Villagers heal if they have food. They wait for the next restock to level up. Diamond tool trades cost at least a Diamond. Bulk trading raises prices more strongly than vanilla. *(wiki; game rule `villagers_stronger_demand`)*
- **Villages are rarer, and a third generate abandoned** (zombie villages; vanilla 2%). Villagers always zombify, then become nitwits by difficulty (0/50/100%). *(wiki; template pools in `data/minecraft/worldgen/template_pool/village/`)*
- **Iron golems:** 20-second cooldown, but each golem needs a new hostile mob and a meal; sleep no longer matters. *(wiki; `one_iron_golem_per_mob`)*
- **Wandering Trader** spawns only on natural ground and sells rarer things: a mob head, disc, trim, sherd, a **map to a rare biome** (mushroom fields, cherry grove, ice spikes, badlands, warm ocean, Pale Garden) or a treasure book. *(wiki; `registry/other/WanderingTraderSpecialLootFunction.java`)*

### Compared with ours

- **Needs and price penalties** conflict with three Village decisions: no upkeep, no building rules and fixed prices ([Villages](../season-1/villages/README.md)). Our crowding surcharge is the mild cousin (more than 3 beds nearby). Terraria's similar happiness rules were seen as tedious ([Terraria NPCs](terraria-npcs.md)). **Conflict.**
- **Rarer, abandoned villages** work against our Villages being the social hub (we want about 1 in 5 villages ready for level 2). **Conflict.**
- **Golem changes** break iron farms, which technical parity protects. **Conflict.**
- **Villager armour by level** is a readable, cosmetic sign of a Villager's level. **New idea, small.**
- **Rare biome maps from the Wandering Trader** fit readable exploration and the Collecting motivation. **New idea, small.**

## Mounts and getting around

### What it does

- **Horses** trot by default and gallop when you sprint; push through leaves (slowly, only when trying to sprint); can ride in a boat; **come with you when you throw an Ender Pearl**; set a "home" where you dismount so they don't wander. *(wiki; `mixin/horse/LeavesBlockMixin.java`, `ThrownEnderPearlMixin.java`, `AbstractBoatMixin.java`)*
- **Horse armour** is craftable, wears out, repairs and takes boot enchantments; Protection counts double. New chainmail horse armour; values 3, 4, 5, 7, 9, 11, 15 for leather, copper, chain, gold, iron, diamond, Netherite. Better armour means less bucking. *(wiki; `ArmorMaterialMixin.java`)*
- **Breeding:** each parent passes on its longest Regeneration, Swiftness or Leaping effect as a small boost to the foal's health, speed or jump. Mules hold 9 items (donkeys 15) but can wear armour. *(wiki; `AbstractHorseMixin.setOffspringAttribute`)*
- **Minecarts:** the experimental minecart physics are forced on. **Copper rails** set the speed limit by oxidation (40, 20, 10, 5 blocks a second) and push carts themselves. **Furnace minecart trains** link up to 100 carts, take any fuel, refuel from a chest cart, switch on and off over powered rails and **load chunks while moving**. Carts slide on ice. A **dispenser minecart** fires on activator rails. *(wiki; game rules `train_max_length`, `train_chunk_loading`; `registry/other/FixedFurnaceMinecartEntity.java`, `DispencerMinecartEntity.java`)*
- **Elytra nerfs:** 0.75 seconds of air before it opens (15 ticks), any hit or touching the ground shuts it for 2 seconds, no flight in water, plain rockets only give a small upward boost every 5 seconds (Dragon's Breath or a star restores vanilla rockets), and flying in open sky is slower than near blocks. The author pairs these nerfs with the horse and cart buffs. *(wiki; game rules `elytra_deployment_ticks` = 15, `elytra_hit_cancel_ticks` = 40, `elytra_drag`, `elytra_firework_nerf`)*
- **Other:** Swiftness and Jump Boost keep working with sprint-jumps; Jump Boost is twice as strong; sweet berries give brief Swiftness; Ghast harnesses replace horse gear in Fortress loot. *(wiki)*

### Compared with ours

- **Leaves:** both pass ridden horses through leaves; ours at full speed ([getting around](../season-1/getting-around/README.md)). **Overlap.**
- **Horse home on dismount** is close to our "a saddled horse stays put". **Overlap.**
- **Breeding boosts from potions** is the same shape as our parked Idea of golden food training a horse. **Overlap with an Idea.**
- **Ender Pearl brings the horse:** our Potion of Teleportation leaves your horse behind. Taking a ridden mount along would make horses better on long trips. **New idea** (see the end).
- **Horse armour that wears and repairs** fits our durability rules; we left armour unchanged on purpose. **New idea, small.**
- **Experimental minecarts:** we did the same; our copper goes into powered rails, theirs into speed-limited rails. **Overlap.**
- **Furnace trains:** a rail line that carries a group, but chunk loading on the move is a server-load risk, and changing the vanilla furnace cart breaks technical parity unless it's a separate cart. **New idea, risky.**
- **Elytra nerfs:** nobody flew in our September playtest, and our Armored Elytra makes the wings a chestplate choice. Nerfing them now has no problem to fix. **Not suggested.**
- **Jump Boost buffs:** we decided player movement stays vanilla. **Conflict.**

## Maps, compasses and exploration

### What it does

- **Mapbook:** combine maps into one book that stitches them into one map screen, adds new maps as you explore (an empty map in the offhand, hotbar or inventory picks the scale), shows banners and treasure-map marks, shows Overworld marks in the Nether at 1:8, shows mouse coordinates, and can be cloned. **Players holding mapbooks with the same id see each other on it**, and the locator bar then shows only those players. Banners named like `[mansion] Home` get an icon, and every banner, treasure mark and marker shows on the locator bar out to 10,000 blocks while you hold a map or mapbook. *(wiki; `registry/item/map_book/`, game rule `global_player_locator_bar` = false)*
- **Map chains:** structures lead to other structures. Patrol captains can drop an outpost map; outposts hold mansion or village maps; buried treasure leads to monuments; dungeons to Trial Chambers or mineshafts; shipwrecks to ocean ruins; desert wells to pyramids; Trail Ruins hold a compass to an Ancient City. Cartographers sell ruined portal maps. *(source: `ExplorationMapFunction` pools in `registry/registries/LootTableAdditions.java` lines 97–154; `registry/other/ExplorationCompassLootFunction.java`)*
- **Small things:** compasses are dyeable (to tell lodestones apart); redstone lamps, flowers, ocean temperature and more show on maps; holding a clock shows time and moon phase, a compass shows coordinates and facing. *(wiki)*

### Compared with ours

- **Map chains** fit our readable world generation ("structures found by learnable rules, not luck") and the free maps on our Village visit quests. **New idea** (see the end).
- **Shared mapbook and banner waypoints** add to our locator-bar faces: a group map that shows homes and each other. It's a big build. **New idea.**
- **Clock and compass readouts** are Convenience with no balance cost. **New idea, small.**

## World generation

### What it does

- **Biome ores with surface tells:** extra ore in certain biomes, each with something visible on the surface. Iron in old-growth forests (mossy cobblestone), coal in jungles and swamps (vines), gold in badlands (ore placed in terracotta), lapis in deserts (in sandstone), emerald in mountains (silverfish, cave spiders), redstone in mushroom fields, copper under oceans (bubble columns in flooded caves), extra Ancient Debris in Basalt Deltas, packed ice in frozen biomes; small emerald veins everywhere. *(source: `registry/registries/BiomeAdditions.java`; tags in `resourcepacks/terrain_changes/data/fixedminecraft/tags/worldgen/biome/has_bonus_*.json`; placed features in `data/fixedminecraft/worldgen/placed_feature/ore_*_extra.json`; the indicator for each ore is from the wiki)*
- **Terrain:** oceans twice as deep (monuments sit lower and hold 8 diamond blocks instead of gold), amplified terrain sometimes appears, 1.19.2-style sinkholes return, more "weirdness" (deeper lakes, taller mountains), floating-islands world type. *(wiki)*
- **Structures:** fewer ruined portals and ocean structures; endless Strongholds; Eyes of Ender also find End Cities. Structures **teach**: how to build a conduit in underwater ruins, an iron golem at outposts, a beacon in a mansion room, an enchanting setup in the Stronghold library, redstone in the jungle temple. Igloo basements always generate. *(wiki; `mixin/structure/`)*

### Compared with ours

- **Biome ores with tells** are the clearest match in the whole mod for our readable world generation: a rule players learn by playing. **New idea** (see the end).
- **Teaching builds** match our Idea that every system can be learned without a wiki. **New idea** (see the end).
- **Endless Strongholds** echo our "several Strongholds per Era". **Overlap.**
- **Deeper oceans and amplified terrain** change worldgen broadly, with no problem of ours behind it. **Not suggested.**

## Beacons, brewing, fishing and archaeology

### What it does

- **Beacons:** the block directly under the beacon picks the effect (iron Strength, gold Haste, emerald Jump Boost, copper Speed, diamond Regeneration, Netherite Resistance +2 levels, redstone Reach, lapis Saturation, coal Night Vision, quartz Invisibility, glowstone Glowing, obsidian Fire Resistance). Level II from 3 layers; range `levels × 20 + 10`; effects reach pets and mounts; tinted glass hides the beam. *(source: `mixin/effects/BeaconBlockEntityMixin.java` lines 77–145)*
- **Brewing:** the brewing stand screen shows how to make each potion; potions stack to 16; splash and lingering potions have a 3-second cooldown; standing in a lingering cloud keeps extending the effect. Levitation is brewable. *(wiki)*
- **Fletching table** makes 16 arrows and tipped arrows without Dragon's Breath. *(wiki; `registry/other/FletchingMenu.java`)*
- **Fishing:** a **bait power** from 0 to 6 (no bait, spider eye, fermented spider eye, golden fermented spider eye; Luck and full moon add) sets loot quality; rain and Conduit Power add Luck of the Sea; Conduit Power turns junk into fish; each Luck of the Sea level gives 5% to hook a live fish, rarer with more bait (up to an elder guardian). *(wiki; `registry/other/BaitComponent.java`)*
- **Archaeology:** common drops become a bundle of items, old rare drops become common, new rares (ingots, goat horn, wolf armour, turtle helmet). Suspicious sand and gravel are craftable. *(wiki)*

### Compared with ours

- **Beacons:** both make the pyramid's material matter. Ours adds power from every block and lets players spend it; theirs fixes one effect per base block. **Overlap; ours goes further.** Beacons reaching **pets and mounts** is a small **new idea**.
- **Potions stack to 16:** identical to ours. **Overlap.**
- **Brewing guide in the stand's screen:** brewing went unused in September, and this teaches it in-game. **New idea** (see the end).
- **Bait power:** fishing went unused too. **New idea** (see the end).

## Inventory and UI

### What it does

- Bundles hold 64 items (32 throwables, 4 unstackables), auto-collect items they already hold, and feed arrows to bows. The 2×2 crafting grid keeps items. Shulker boxes show their contents on hover. Hold Tab to preview your inventory. Worn armour shows above the hotbar instead of the armour bar. Hotbar scroll on a key. *(wiki; `mixin/inventory/`)*
- Items dropped on death last 30 minutes; optional partial keep-inventory (keep Netherite and Elytra, drop resources). *(source: game rules `item_death_despawn_time` = 30, `partial_keep_inventory`)*
- Advancements on one larger page with bigger XP rewards; durability shown on full items; void fog returns; lava fog shorter with Fire Protection; % colour codes in text. *(wiki)*

### Compared with ours

- **Death:** our graves never despawn. **Overlap; ours already does more.**
- **Bundles and inventory tweaks** sit next to our backpacks and quick sort. **Overlap.** Auto-collecting bundles and container previews are small **new ideas**.

## Redstone and blocks

### What it does

- **Changes to vanilla timing:** copper bulbs get a 0–3 tick delay by oxidation; daylight detectors output the hour; calibrated sculk sensors output where the vibration came from; note blocks can be tuned down. *(wiki; `mixin/redstone/`)*
- **New parts:** a redstone lantern (soft-powers, hangs, works underwater), a dispenser minecart, double doors that open together, powered amethyst making vibrations, dispensers using cauldrons, copper golems remembering their last chest. *(wiki)*
- **Blocks:** patina scraped from copper oxidises other copper; honeycomb shows unwaxed copper; glass breaks fast with a pickaxe; wind charges turn falling gravel into sand; ores broken by explosions can drop double; water revives dead coral; wood in the stonecutter; Better Recipes crafting tweaks. *(wiki)*

### Compared with ours

- **Timing changes to existing blocks** (copper bulbs) break technical parity. **Conflict.**
- **New parts** such as the redstone lantern are variants, which parity allows, but no problem of ours asks for them. **Neutral.**
- **Glass with a pickaxe** and **wood in the stonecutter** we already have from Vanilla Tweaks ([tweaks](../season-1/tweaks.md)). **Overlap.**

## Ideas worth considering

Judged with the [design lenses](../../.claude/skills/design-lens/SKILL.md). All are **Ideas** only.

1. **Biome ores with surface tells.** *Problem:* "structures found by learnable rules, not luck" has no rule yet for resources, and Season 1 has few rules of that kind at all. *Fit:* extra ore of one kind in one biome, with a visible sign (mossy cobble, vines, terracotta). *Lenses:* Lodestar (explorers find ore-rich places and tell everyone, or settle there); Borrowed (it works because the tell is on the surface; keep the tells obvious); Economy (adds no new currency, but watch that one biome doesn't become the only place to mine); it also gives our parked "biome recipes" Idea a home.
2. **Map chains in structure loot.** *Problem:* structures are found by luck; our visit quests already hand out maps. *Fit:* each structure's loot sometimes holds a map to a related structure, using vanilla's exploration-map function, so one find leads to the next. *Lenses:* MDA (*curiosity* and *pursuit*); Skill floor (a new player follows a map instead of learning seeds); cheap to build as loot-table data; with per-player loot, nobody takes the only map.
3. **Mob heads disguise you from their own kind.** *Problem:* the heads from More Mob Heads and Beheading are trophies only. *Fit:* wearing a head cuts detection by that mob's kind (theirs: 75%). *Lenses:* Collecting gets a use; Convenience, not Power (it avoids fights, it doesn't win them); helps builders working at night under our longer-night rules; Degenerate strategy to watch: a creeper head making creepers nearly harmless; maybe weaker than 75%.
4. **Gold that repairs itself, or takes a higher level.** *Problem:* gold has 1 slot and no reason to exist. *Fit:* gold gear carried (not worn) repairs fully over a day, or gold's single enchantment gets +1 level (a gold pick with Efficiency VI). *Lenses:* the design map's "parallel materials" (a distinct bonus, not bigger numbers); Optimise the fun out: the +1 level is a Convenience breakpoint (instant mining) that must not skip Power caps, so limit it to Convenience enchantments.
5. **Structure-specific enchanted books.** *Problem:* found books are a random early boost; nothing tells you where to look for one. *Fit:* half of each structure's books come from its own short list (Mineshaft: Efficiency, Fortune; Trial Chambers: Breach, Density), still capped at III. *Lenses:* readable world (a learnable rule), Always a next horizon (a reason to visit each structure type), no Emerald route around it.
6. **Moon phase days.** *Problem:* nights are "more of the same mobs" ([day and night](../season-1/day-and-night.md#design-lens)). *Fit:* each phase favours one activity (crops, fishing, mob drops), shown when you hold a clock. Use buffs that don't break our caps (not Fortune IV). *Lenses:* a shared calendar the group plans around (Being near the group); Presence (visible and light); Optimise the fun out: players wait for the right phase, so buffs should be nice, not necessary.
7. **Fishing bait.** *Problem:* fishing went unused in September. *Fit:* spider eyes and their brewed forms as bait raise loot quality; rain and full moon help. *Lenses:* a converter (mob drops into fishing value) with no new currency; Economy: keep treasure free of capped enchantments (our III cap) and of Power items.
8. **A brewing guide in the stand's screen, and teaching builds in structures.** *Problem:* the design map's Idea that every system can be learned without a wiki; brewing went unused. *Fit:* the stand shows each recipe; structures show a working build (a bookshelf ring around a table in the Stronghold library, a beacon in a mansion). *Lenses:* Skill floor (lowest-cost way to teach), Presence.
9. **Mounts travel with you.** *Problem:* horses are used little and get left behind. *Fit:* drinking a Potion of Teleportation while riding brings the mount (theirs does this for Ender Pearls). *Lenses:* Lodestar (a horse becomes worth keeping on long trips to friends); check arenas, where the potion's rules already apply.
10. **Shared maps and banner waypoints.** *Problem:* "travel tools that keep distant homes connected to the group". *Fit:* a cloned map book shows everyone who holds a copy, and named banners show on the locator bar. *Lenses:* Being near the group and Space of their own both served; large to build, so a later Season.

Already shared with an Idea of ours, so it's evidence rather than a new idea: **a harder summoned boss** (their Bad Omen dragon). Its extra Elytra reward is the Power payout our version avoids.

## Sources

- GitHub repository (commit `a824814`, "v4", 23 November 2026): https://github.com/GreenJAB/fixed-minecraft
- README: https://github.com/GreenJAB/fixed-minecraft/blob/main/README.md
- Credits.txt: https://github.com/GreenJAB/fixed-minecraft/blob/main/Credits.txt
- Game rules: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/registry/registries/GameRuleRegistry.java
- Enchanting helper (capacity, power, super enchants): https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/FixedMinecraftEnchantmentHelper.java
- Anvil menu: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/registry/other/NewAnvilMenu.java
- Villager needs: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/villager/VillagerMixin.java
- Mob detection and head disguises: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/mobs/LivingEntityMixin.java
- Beacon effects: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/effects/BeaconBlockEntityMixin.java
- Sword blocking and copper durability: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/enchanting/ToolMaterialMixin.java
- Gold self-repair: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/food/ItemMixin.java
- Moon difficulty: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/night/DifficultyInstanceMixin.java
- Biome ores: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/registry/registries/BiomeAdditions.java
- Map chains and structure books: https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/registry/registries/LootTableAdditions.java
- Author's wiki ("'WIKI' as of 26.3 v4"): https://docs.google.com/document/d/1ZRnDKKBkXF_j4qb78ygJiCQ3KVDb5wHPrc-pg37U49I/edit
- Modrinth, Jabs Fixed MC: https://modrinth.com/mod/jabs-fixed-minecraft
- Video series it's based on: https://youtu.be/VifCRUAzg5U
