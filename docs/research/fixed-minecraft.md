# Research: Jab's Fixed Minecraft

**Status:** open, feeds ideas for later Seasons. None of the ideas below is decided. Checked December 2026 against [the source](https://github.com/GreenJAB/fixed-minecraft) at commit `a824814` ("v4", 23 November 2026, version `26.3-v4`) and the author's [Google Doc wiki](https://docs.google.com/document/d/1ZRnDKKBkXF_j4qb78ygJiCQ3KVDb5wHPrc-pg37U49I/edit). *(source)* means read in code or data. *(wiki)* means the author's word only, not checked in code.

**The mod:** a broad vanilla rebalance by Green_Jab, aimed at the "2-week phase" when players run out of reasons to play. MIT licence. Needs client and server. The current build targets 26.3, with no 26.4 build yet ([Modrinth](https://modrinth.com/mod/jabs-fixed-minecraft)). About 50 [game rules](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/registry/registries/GameRuleRegistry.java) switch its features on and off. Class paths below are under `src/main/java/net/greenjab/fixedminecraft/`.

## Ideas worth considering

### Biome ores with surface tells

One biome holds extra ore of one kind, with something visible above it. Players learn the rule by playing.

- Iron in old-growth forests (mossy cobblestone), coal in jungles and swamps (vines), gold in badlands (ore placed in terracotta), lapis in deserts (in sandstone), emerald in mountains, copper under oceans (bubble columns), and extra Ancient Debris in Basalt Deltas.
- The ores are in [`registry/registries/BiomeAdditions.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/registry/registries/BiomeAdditions.java) *(source)*. The tell for each ore is *(wiki)*.
- It works because the tell is on the surface. Risk: one biome becomes the only place worth mining.

### Map chains in structure loot

Each structure's loot sometimes holds a map to a related structure, so one find leads to the next.

- Patrol captains can drop an outpost map, outposts hold mansion or village maps, buried treasure leads to monuments, dungeons to Trial Chambers or mineshafts, shipwrecks to ocean ruins and desert wells to pyramids. Trail Ruins hold a compass to an Ancient City.
- It uses vanilla's `ExplorationMapFunction` in loot pools, so it's cheap to build ([`LootTableAdditions.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/registry/registries/LootTableAdditions.java) lines 97–154, *source*).
- Vanilla's abandoned camps already work this way. For search radius and lag, see [village quest ideas](village-quest-ideas.md#how-vanilla-finds-structures).
- The Wandering Trader also sells maps to rare biomes such as mushroom fields and cherry groves. *(wiki)*

### Structure-specific enchanted books

Half of the books found in a structure come from its own short list, such as Efficiency and Fortune in Mineshafts, or Breach, Wind Burst and Density in Trial Chambers. About 20 structures have a list. *(wiki; pools in `LootTableAdditions.java`)* It gives a reason to visit each kind of structure.

### Mob heads as disguises

Wearing a mob's head cuts detection by its own kind by 75%. A zombie head also covers husks and drowned, and a skeleton skull covers strays, bogged and parched. Creeper, piglin and wither skeleton heads work too ([`LivingEntityMixin.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/mobs/LivingEntityMixin.java), *source*).

- It avoids fights without winning them, and gives collected heads a use.
- Risk: a creeper head makes creepers nearly harmless, so 75% may be too strong.
- The same code cuts detection range 2% per light level below 15 (30% in full dark). That touches mob AI, so check it against technical parity.

### A personality for weak materials

- **Gold repairs itself.** Carried gold gear, not worn armour, repairs fully over one in-game day, one point every `24000 / max durability` ticks ([`ItemMixin.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/food/ItemMixin.java), *source*).
- **Gold gets +1 level** on every table enchantment, even past the normal maximum, such as Efficiency VI. *(wiki)* Limit this to Convenience enchantments, or it breaks Power caps.
- **Lightning repairs copper.** Every copper item a struck player carries is repaired. *(wiki)*

### Moon phases that favour an activity

Full moon gives fishing luck, the third quarter doubles crop drops, the new moon gives Looting +1 and the first quarter Fortune +1. Holding a clock shows the phase and its buff. *(wiki)* It gives a group a shared calendar to plan around. Risks: players wait for the right phase if buffs are strong, and Fortune +1 goes past Fortune's maximum.

### Fishing bait

Bait sets loot quality from 0 to 6: spider eye, fermented spider eye, golden fermented spider eye. Luck and full moon add to it, and rain adds Luck of the Sea. *(wiki; `registry/other/BaitComponent.java`)* It turns mob drops into fishing value with no new currency. Keep Power items and high-level enchantments out of the treasure pool.

### Teaching inside the world

- The brewing stand's screen shows how to make each potion. *(wiki)*
- Structures hold working examples: a conduit in underwater ruins, an iron golem at outposts, a beacon in a mansion room, an enchanting setup in the Stronghold library, redstone in the jungle temple. *(wiki; `mixin/structure/`)*

Both teach without a wiki.

### Mounts that travel with you

Throwing an Ender Pearl brings your horse along. *(wiki; `ThrownEnderPearlMixin.java`)* The Potion of Teleportation could do the same for a ridden mount. Horses would be worth keeping on long trips, but check how it behaves around arenas.

### Shared maps and banner waypoints

The Mapbook stitches maps onto one screen and adds new ones as you explore. Players holding copies with the same id see each other on it. Banners named like `[mansion] Home` get an icon and show on the locator bar out to 10,000 blocks while you hold a map or mapbook. *(wiki; `registry/item/map_book/`)* It keeps distant homes connected to the group. It's a large build.

## Smaller ideas

- **Bane of Invertebrates:** Bane of Arthropods also hits creepers, slimes, blazes and breezes. *(wiki)*
- **Beacon effects reach pets and mounts** ([`BeaconBlockEntityMixin.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/effects/BeaconBlockEntityMixin.java), *source*).
- **Villager armour by level** shows a Villager's level at a glance, from none at Novice to full leather at Master. *(wiki)*
- **A clock** shows the time, **a compass** shows coordinates and facing, and compasses can be dyed to tell lodestones apart. *(wiki)*
- **Bowl foods stack to 16,** and **bundles** collect items they already hold. *(wiki)*
- **Horse armour** wears, repairs and takes boot enchantments. *(wiki)*

## Evidence for open questions

- **Protecting an arena.** A world border surrounds the Dragon fight until the first kill. *(wiki)*
- **Harder summoned bosses.** A Bad Omen Dragon is harder and pays double breath, triple XP, an extra Elytra and an extra egg. *(wiki)* That pays in Power, which widens the gap between players.
- **Rail lines for groups.** Furnace minecart trains link up to 100 carts and load chunks while moving. *(wiki)* Chunk loading on the move is a server-load risk.

## What clashes with decided rules

These parts were checked and set aside in December 2026:

- **Villager needs.** Prices rise by 5 Emeralds a day once a need is unmet for 2 days, and trading stops after 7 ([`VillagerMixin.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/villager/VillagerMixin.java), *source*). Villages have no upkeep.
- **Shops closed at night** *(source)*. Night can't be slept through, so this locks players out for part of every day.
- **Stamina** that limits sprinting, attacking and mining. Player movement stays vanilla. How it works ([`FoodDataMixin.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/food/FoodDataMixin.java) and [`ServerPlayerMixin.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/food/ServerPlayerMixin.java), *source*, at commit `fc14683`):
  - Saturation is the stamina, from 0 to 20, and the hunger level is its maximum.
  - Holding up a shield or drawing a bow drains 0.6 a second. Nothing in these files charges for a blocked hit.
  - It refills after 1 second without use or damage, faster the fuller it is. Every 8 points refilled cost 1 hunger.
  - At zero, shields and bows lock, sprinting stops, and the player has Weakness and Mining Fatigue.
- **A doubled Jump Boost** *(wiki)*, for the same reason.
- **Swords that block** 50% of damage with no raise delay ([`ToolMaterialMixin.java`](https://github.com/GreenJAB/fixed-minecraft/blob/main/src/main/java/net/greenjab/fixedminecraft/mixin/enchanting/ToolMaterialMixin.java), *source*). Shields were already blocking more than the damage players took.
- **Loot enchantments above their maximum level.** They have a 5% chance *(source)*.
- **Stronger vanilla mobs, changed golem spawning, copper bulb delays and Illusioners in raids** *(mostly wiki)*. Farms, redstone and raids stay vanilla.
