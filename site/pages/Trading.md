group: Villages
icon: minecraft:emerald_block
redirects: Trades, Village trades, Librarian > Librarian, Villager trading

{{about This article is about trading in Super Awesome Craft. For the vanilla mechanic, see [[mc:Trading|Trading]] on the Minecraft Wiki.}}

**Trading** exchanges items for [[mc:Emerald|emeralds]] with [[villager]]s. Every villager of a profession offers the same trades at the same prices, and the [[Village#Levels|level]] of their village decides how many of them. A villager without a village only offers level 1.

Trading gives villagers no experience, so they don't level up on their own.

## Prices

Prices are fixed. Demand, [[gossip]] and curing a [[zombie villager]] don't change them. Only three things change the price of what a villager sells:

- [[Standing]] with the village lowers them by up to 50%.
- [[mc:Hero of the Village|Hero of the Village]] lowers them as in vanilla, on top of standing. It also makes villagers ask for [[#Selling to villagers|fewer items]] when they buy.
- [[Crowding]] raises them by up to 50%.

The three are multiplied, and the result is rounded to a whole percent:

{{formula
price factor = (1 + crowding) × (1 − standing discount) × (1 − hero discount)
hero discount = 0.3 + 0.0625 × (level of Hero of the Village − 1)
}}

The hero discount is 0 without the effect. For example, a Hero (30% off) with Hero of the Village I (30% off) pays 0.7 × 0.7 = 49% of the price. A Hero who buys from a fully crowded villager pays 0.7 × 1.5 = 105%.

Items that stack change in amount instead of price, up to a full stack:

{{formula
items = {normal amount / price factor}, rounded
}}

If that doesn't change the amount, or if the item doesn't stack, the price changes:

{{formula
emeralds = normal price × price factor, rounded, at least 1
}}

Villagers from some [[biome]]s also sell 50% more of certain blocks, rounded down. A villager who is moved to another village keeps this bonus.

## Selling to villagers

{{picture trade-demand.webp|The trades of a farmer without a bed, who charges 50% more. The bar shows that the village wants 24 more wheat today.}}

Villagers buy farmed and hunted goods, but never ores, ingots or gems. Each item has a daily demand, which the whole village shares. The bar under the villager's title shows how much is left. After that, the villager takes a full stack for the same pay until the demand resets. This happens every 25 minutes of game time, the length of a [[Daylight cycle|day]].

While there is demand left, a player with Hero of the Village hands over fewer items for the same pay:

{{formula
items = normal amount − max(1, ⌊hero discount × normal amount⌋)
}}

## Items that aren't sold

Villagers never sell ores, ingots, diamonds, netherite, [[ancient debris]], [[blaze rod]]s, [[wither skeleton skull]]s, [[shulker shell]]s, [[elytra]], [[dragon's breath]], [[dragon egg]]s, [[chorus fruit]], enchanted gear, or books with [[Sharpness]], [[Protection]], [[Looting]], [[Fortune]] and most other enchantments for fighting and loot.

## Trades

The amount is for each item in a row. Prices are for a player without a discount.

{{trades}}
