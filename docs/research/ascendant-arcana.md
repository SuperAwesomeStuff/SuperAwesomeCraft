# Research: Ascendant Arcana

**Status:** built, see [Season 1 enchanting](../season-1/enchanting/README.md) for the recipe table it inspired. Its Relics feed the open raw-stats question. Checked November 2026 against version 0.13.6 (16 November 2026, Minecraft 1.20.1).

Facts come from the [GitHub source and data files](https://github.com/anticode-403/ascendant_arcana_architectury) unless marked. "Guide" means the [minecraft-guides.com page](https://www.minecraft-guides.com/mod/ascendant-arcana/).

## Relics: stats as a separate system

The mod removes stat enchantments and moves their numbers to Relics, so enchantments only change behaviour. Disabled by default (`ServerConfig.disabled_enchantments`): all four Protections, Sharpness, Smite, Bane of Arthropods, Impaling, Power, Efficiency, Quick Charge, Unbreaking and Mending.

Relics go on at a Smithing Table with an Infusion Smithing Template (Calcite and Restorine). Each item holds 2, and crossbows hold 1.

| Relic | T1 | T2 | T3 | T4 | T5 |
|---|---|---|---|---|---|
| Damage (tools) | +10% | +16% | +22% | +26% | +30% |
| Haste (attack and mining speed) | +10% | +20% | +30% | +40% | +50% |
| Durability | +600 | +1200 | +1800 | +2400 | +3000 |
| Protection (armour) | +3% | +6% | +9% | +12% | +15% |
| Enchantment capacity | +5 | +10 | +15 | +20 | +25 |

- The guide gives the capacity relic as +10/+20/+30. The table uses the data files *(unverified which is current in-game)*.
- **Sources:** witches, Wither Skeletons and bosses drop them, archaeology finds them (README), and they join any chest loot table that already has an enchanted book.
- **Recipes exist for every tier.** Damage T1 is Smooth Sandstone and Leather, and T5 is End Stone, Blaze Powder and Leather. The README says later relics "must be found or obtained by slaying bosses" *(unverified how crafting and finding combine)*.
- **Tools mine 2.75× faster at base,** so that a T5 Haste relic is "slightly better than Efficiency 5 on a Netherite Pickaxe". Removing Efficiency meant changing every tool's base speed.

**Playtest, November 2026** (a short creative session with this mod alone):

- Relics felt redundant. They were a second upgrade system doing enchanting's job with different materials.
- Relics can't be discovered in play. Without a recipe viewer, nothing shows how to make one or what it does.
- Fixed enchanting recipes felt familiar, close to Super Awesome Enchanting.

## Enchanting

- **Every level has a fixed recipe** (`recipes/enchantments/*.json`): a primary ingredient, an optional secondary one, and Lapis or Enchanted Scrap. Enchanting costs no XP (`disable_xp = true`).
- **Ingredients follow the game's stages.** Fortune I costs 3 Copper, 2 Iron and 3 Lapis. Fortune II costs 4 Quartz, 2 Gold and 3 Scrap. Fortune III costs 3 Diamonds, 1 Echo Shard and 3 Scrap, so it waits for an Ancient City.
- **Bookshelf power gates rarity:** Uncommon 22, Rare 55, Very Rare 100. A Bookshelf gives 1. A Chiseled Bookshelf gives the sum of level × rarity (1/2/3/5) for the books in it.
- **Stored books unlock enchantments.** The table can't make a treasure enchantment until a copy sits in a nearby Chiseled Bookshelf.
- **An early table exists.** The Copper Enchanting Table stops at Uncommon enchantments.
- **Grinding an enchanted item destroys it** and returns 1/2/3/4 scrap per level by rarity.

## Capacity

- Each item has a budget from its material's enchantability: Diamond 10, Netherite 15. Bows and crossbows have 20, shields and tridents 15.
- Each level costs capacity by rarity: Common 1, Uncommon 2, Rare 3, Very Rare 5.
- Fortune is Very Rare here, so Fortune III costs 15. That is more than a diamond pickaxe holds and fills a Netherite one. Silk Touch costs 5.

## Repair

Restorine is a crystal that grows in caves and regrows like Amethyst. On an anvil it repairs any item by 12.5%. Vanilla repair materials restore 50% instead of 25%.

## Enchantment ideas not covered elsewhere

The mod has about 50 recipes, roughly 35 to 40 of them for new enchantments. A few that differ from the [candidate list](enchantment-candidates.md):

- **Chestplate "Hearts", one at a time:** Bladeheart, Heart of the Nether, Heart of the Storm, Coldheart, Witch's Heart, Alchemist's Heart, Heart of the Turtle. Bladeheart costs a boss drop (the Warden Heart), 12 Scrap and 8 Diamonds.
- **Shield:** Bashing, Cleanse, Cross Counter, Deflect, Sonic Blast.
- **Bows and crossbows:** Ricochet, Guiding, Hobbling Shot, Rejuvenating Shot.
- **Trident:** Singularity, Storm Anchor, Lifetide.
- **Curses:** Depths, Enfeeblement, Inaccuracy.

Two enchantments take away something vanilla allows: crossbows can't load rockets without Rocketry, and rockets don't boost an Elytra without Rocket Riding.

## Licence and versions

- **Labels conflict.** The repository's `LICENSE.txt` is LGPL-3.0-or-later, [Modrinth](https://modrinth.com/mod/ascendant-arcana) says GPL-3.0-or-later, and [CurseForge](https://www.curseforge.com/minecraft/mc-mods/ascendant-arcana) says GPLv3. All are copyleft, so copied code would need a compatible licence. The textures are by a credited artist, so don't copy them.
- **Minecraft 1.20.1 only,** Forge and Fabric. It uses the old `Enchantment` class and NBT, so its code would need a rewrite for 1.21 and later.
- **Similar names, different mods:** "Ascendant Enchanting" is a NeoForge port of Apothic Enchanting. "Arcana Ascendente" adds enchantments past max level.
