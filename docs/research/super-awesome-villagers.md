# Research: Super Awesome Villagers

**Status:** built, see [Season 1 Villages](../season-1/villages/README.md). Checked November 2026 against the datapack's files for Java 26.3 (pack format 121).

Super Awesome Villagers is our own datapack from the September 2026 playtest. Facts come from its generated JSON and `tools/generate_villager_pack.py` in the `SuperAwesomeDatapacks` repository. *Unverified* marks anything those files couldn't confirm.

## What it did to the playtest economy

- **Three buyers against ten vendors.** Emeralds came only from Fishermen, Farmers and Butchers, and Emeralds bought almost everything else. Every playstyle converted to the same loop: mine or farm the accepted goods, sell them, buy the rest.
- **Buying ore made mining the best income.** The Fisherman paid 4 Emeralds per Diamond, 32 per Netherite Scrap, 64 per Nether Star, and 1 for 4 Raw Iron, 2 Raw Gold or 8 Lapis. Fortune multiplies most of these, and Fortune III averages about 2.2 Diamonds per ore, roughly 9 Emeralds. The Librarian sold Fortune I. That mining was the biggest source by volume is inferred, not measured.
- **Netherite was worth more sold than used.** The four Scrap in one ingot sold for 128 Emeralds. A full diamond armour set cost 120.
- **Boss income could be farmed.** The Mason sold Soul Sand, so a Wither Skeleton farm gave 64 Emeralds per Wither.
- **Cheap level I books made top enchantments cheap.** Level V takes 16 level I books at an anvil. Sharpness V cost 32 Emeralds after a price doubling on September 21, and 16 before. *Unverified:* which prices were live for most of the playtest.

## Rules that kept prices fixed

- **One catalogue per profession.** Vanilla picks 2 random trades per level. The pack put the whole catalogue in level 1.
- **`reputation_discount` 0.0 on every trade** stops demand, gossip and curing from moving prices.
- **`max_uses` 100,000** makes restocking irrelevant. A datapack can't turn restocking off.
- **No good is both bought and sold.** Where a bought good crafts into a sold one, the price gap absorbs it.
- **Prices use a ladder.** Stackable goods cost 1 Emerald for 16, 8, 4, 2 or 1, with 16 Birch Logs or bulk blocks as the reference. Gear cost its materials plus 25%, rounded up, walked down through the vanilla recipes by `material_cost()` and `equipment_price()`.

## Keeping automatic farms out of the income

- **Goods it refused to buy because farms make them:** Coal (Wither Skeletons), Redstone (Witches), Amethyst, Leather, Porkchops, Chicken, Feathers and Eggs.
- **Crops harvested by a Villager were marked.** The block loot tables gave them `minecraft:rarity: uncommon`, and the Farmer's trade asked for `rarity: common`. "A trade's component check ignores extra components, so the mark has to change one every item already has rather than add a new one."
- **Wheat and Baked Potatoes were left out** because a Hay Bale or a furnace turns marked crops back into unmarked goods.
- *Unverified:* whether farms where Villagers plant and water or pistons harvest get around the mark, whether the trade screen rejects marked crops in play, and whether AFK fishing works on 26.3.

## Implementation notes for a Fabric mod on 26.3

- **Two data registries drive trades.**
  - A `villager_trade` entry has `wants` (`id`, `count`, optional `components`), optional `additional_wants`, `gives`, `max_uses`, `xp` and `reputation_discount`. It can also have `given_item_modifier` (item functions such as `exploration_map`, `set_potion` or `enchant_randomly`), `merchant_predicate` (vanilla uses it for biome variants) and `double_trade_price_enchantments`.
  - A `trade_set` (`data/minecraft/trade_set/<profession>/level_N.json`) has `trades` (a `villager_trade` tag), `amount` and `random_sequence`.
- **The 68 trade set IDs are hardcoded.** They are 13 professions × 5 levels plus the Wandering Trader's `common`, `uncommon` and `buying`. New ones do nothing.
- **Overriding a `minecraft:` tag merges with vanilla's entries.** Publish your own tag and point the trade set at it.
- **Offers fill in random order, and only when a player first opens the screen.** The pack wrote `Offers.Recipes` directly to get a fixed order. A mod can set offers in code.
- **A trade slot holds one stack,** so a price above 64 needs Emerald Blocks.
- **Explorer maps depend on where the Villager stands.** The pack built each one in the Villager's hand and dropped the trade if no structure was in range.
- **A datapack can't** turn off restocking, turn off player XP from trades, lock professions, or remove the Hero of the Village discount directly. The pack cleared the effect instead, which also removed the gifts.
- **Villagers with 0 trading XP never lock their profession,** so breaking the workstation re-jobs them. *Unverified* against 26.3 code.
- *Unverified:* whether Fabric API's trade-offer helpers still apply to data-driven trades, and whether `rewardExp:0b` in an offer stops player XP.

## Sources

Paths are in the `SuperAwesomeDatapacks` repository.

- `SuperAwesomeVillagers/data/sav/villager_trade/<profession>/*.json` (every trade) and `SuperAwesomeVillagers/README.md`
- `tools/generate_villager_pack.py`, and commits `d62f4d7` (the economy above) and `b7849f1` (book prices doubled)
- Vanilla 26.3 data at `.cache/minecraft/26.3/vanilla/data/minecraft/`
