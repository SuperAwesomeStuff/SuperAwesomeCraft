# Research: Gear and enchanting on big servers and RPG plugins

**Status:** background, bears on the open raw-stats question. Slot enchanting is built, see [Season 1 enchanting](../season-1/enchanting/README.md). Gathered November 2026. Wiki pages were read through a summarising fetch, so check exact numbers before relying on them.

## Findings

- **Separate caps on many layers don't create choices.** Every Hypixel SkyBlock upgrade layer is capped, but all of them can be maxed on one item. A finished item is a longer checklist.
- **One build-defining effect per item does.** SkyBlock's Ultimate Enchantments, Wynncraft's Major IDs and powder specials, and EcoEnchants' `special` type all work this way.
- **Flat stat stacks add steps and no decisions.** SkyBlock's potato books and stars are the example.
- **Slots work when elements trade off.** A Wynncraft powder on armour raises one element's defence and lowers another's, and the item shows it.
- **Random rolls turn upgrading into rerolling.** They reward whoever grinds or pays most.
- **Skill gates on using gear stop players sharing it.** SkyBlock needs an Enchanting level to apply an enchantment and to use it.
- **Use-based and daily gates feel like chores,** and on a small server they would let the most active player run ahead *(inference)*.

## Hypixel SkyBlock

From the [community wiki](https://hypixelskyblock.minecraft.wiki/w/Enchantments).

**Layers on one item**

- **[Ultimate Enchantment](https://hypixelskyblock.minecraft.wiki/w/Ultimate_Enchantment):** one per item, and a new one overwrites the old. Each armour piece holds its own. Legion scales with nearby players (up to 20 within 30 blocks), and Ultimate Wise cuts ability mana cost.
- **[Reforge](https://hypixelskyblock.minecraft.wiki/w/Reforging):** one per item. The Blacksmith's roll is random and shown after paying. Reforge stones pick a specific one for 5,000 to 2,000,000 coins. Stats scale with item rarity.
- **[Hot Potato Books](https://hypixelskyblock.minecraft.wiki/w/Hot_Potato_Book):** up to 10, each +2 Strength and +2 Damage, then 5 [Fuming](https://hypixelskyblock.minecraft.wiki/w/Fuming_Potato_Book) ones.
- **[Recombobulator 3000](https://hypixelskyblock.minecraft.wiki/w/Recombobulator_3000):** raises rarity one tier, once per item.
- **[Essence](https://hypixelskyblock.minecraft.wiki/w/Essence) stars:** +2% stats each. Dungeon items take 5, others up to 15. The 12 essence types each belong to an area.
- **[Gemstone slots](https://hypixelskyblock.minecraft.wiki/w/Gemstone_Slot):** a fixed number of typed sockets per item. Removing a gem costs 1 to 500,000 coins.

**Gates**

- Level VI and above can't be made at the table. They come from dungeons, bosses, events and daily minigames at the [Experimentation Table](https://hypixelskyblock.minecraft.wiki/w/Experimentation_Table).
- Some enchantments level up through use, with long tails. Compact needs 1m blocks mined for X, and Cultivating 100m crops.
- Enchantments exclude each other in groups: Drain, Life Steal and Mana Steal, the four Protections, and Silk Touch with Smelting Touch and Fortune.
- Bookshelf power stopped gating enchantments in July 2026.

**What players criticise**

- A 2023 [thread on feature creep](https://hypixel.net/threads/skyblock-and-feature-creep.5332602/) says "we're just getting more and more mandatory upgrades instead of customization." A reply calls the game "basically impossible to get into without a wiki or some sort of guide". Others said "mandatory" is overstated.
- A 2021 [guide](https://hypixel.net/threads/stop-recombobulating-your-items-effort-post.4188662/) ranks upgrades by value per coin.
- A 2025 [thread](https://hypixel.net/threads/my-issue-with-skyblocks-progression-lines.5887815/) complains that each new weapon makes the last one pointless. Replies split between linear upgrades and variety.

## Wynncraft

- **[Identifications](https://wynncraft.wiki.gg/wiki/Identifications):** dropped gear rolls random bonuses that can be negative. Positive ones roll 30% to 130% of a base value, and each reroll costs ×5 more *(unverified: older forum guides)*. Major IDs are fixed effects on specific items.
- **[Powders](https://wynncraft.wiki.gg/wiki/Powders):** five elements and seven tiers, in slots fixed per item. Most items have 0 to 5 *(unverified: 2021 guide)*. On weapons they turn neutral damage into elemental damage. Two powders of tier 4 or higher in one element unlock one special per item. Removing powders gives a partial refund.
- **[Ingredients](https://wynncraft.wiki.gg/wiki/Ingredients):** a crafted item takes up to six, usually trading durability for bonuses. Some have positional effects: Bob's Tear boosts the ingredient below it by 25%.
- **Durability on crafted gear only is the most common crafting complaint** ([forums](https://forums.wynncraft.com/)). Dropped gear has none, so crafted gear starts behind. Players also dislike crafting items they never use just to level up.

## Plugins

- **[EcoEnchants](https://github.com/Auxilor/EcoEnchants)** (GPL-3.0): enchantments are YAML with `rarity`, `type`, `targets`, `conflicts`, `required` and `max-level`. In `types.yml`, `spell` and `special` have `limit: 1`, so an item holds one of each. The total cap is off by default (`anvil.enchant-limit: -1`).
- **[AdvancedEnchantments](https://advancedplugins.net/item/1):** 450+ enchantments from random books with [success and destroy rates](https://ae.advancedplugins.net/configuration/unsuccessful-enchants.md). A failure can destroy the item. [Slot Increasers](https://ae.advancedplugins.net/general-information/giving-plugin-items/slot-increasers) add slots up to a set cap.
- **[MCC Island](https://mccisland.wiki/Augments) fishing augments:** up to 5 of each kind, each a small perk boost that wears out after a set number of catches (100 fish for Strong Hook). They use up materials without adding permanent power.
- **[Create: Enchantment Industry](https://modrinth.com/mod/create-enchantment-industry):** a Printer copies enchanted books, so a book has to be found only once.

## Vanilla's Villager Trade Rebalance

Mojang's [experiment](https://minecraft.wiki/w/Villager_Trade_Rebalance) has Librarians sell different books by biome. Master Librarians sell one special book per biome: Mending in swamps, Silk Touch in snowy villages, Efficiency III in deserts. Mojang called Librarians "too overpowered compared to using an enchanting table". The Librarian part is still experimental as far as the wiki says. [Feedback](https://feedback.minecraft.net/hc/en-us/community/posts/17813182847245) was mixed: players agreed about the power, but called the biome lock grindy.

See also [enchanting mods](enchanting-mods.md) for Apothic Enchanting.
