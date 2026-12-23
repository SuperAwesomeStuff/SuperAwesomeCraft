# Research: The Bottom Dweller and Matcha Flavoured

**Status:** background for design rules still in use, and for the Wandering Trader's Charters ([Season 1 Villages](../season-1/villages/README.md)). Gathered November 2026 from The Bottom Dweller's and Klei Wright's videos, and the Matcha Flavoured repository at datapack 1.12.10 for Java 26.3.

## The Bottom Dweller's criteria

From his [Matcha Flavoured review](https://www.youtube.com/watch?v=7j9SSz7V83k) and ["Why Adventuring Content doesn't work for Minecraft"](https://www.youtube.com/watch?v=inKz6wWv0dQ).

- **Slower is not harder.** Taking longer is a time sink. Real difficulty is a skill check.
- **No invisible progression walls.** Progress should never stop on something random world generation decides, with no tools to work around it.
- **Players will always optimize their time.** Don't ban the optimal route. Make it less required, so casual players can skip it and optimizers keep it.
- **Don't gate progress behind rare drops.** Diamonds and Netherite work because they can be mined reliably at a known depth.
- **Death should be punishing but fair.** His middle ground is keeping the hotbar, armour and tools and dropping the rest.
- **Hunger is fun only when it gives a benefit**, not as a chore.
- **Vanilla adventuring is weak.** There is no step between horse and Elytra. There is none between Bundle and Shulker box, so players rush to the End. Key structures can't be found by learnable rules.
- **Additions need meaning.** Content whose rewards match strip-mining gets ignored. "Minecraft's charm is that it has a little something for everybody."
- **Gear should have identity:** materials with abilities, instead of one best set.
- "Just because something is better with friends doesn't mean it's good."

## Matcha Flavoured

A datapack and resource pack by Klei Wright for Java 26.1.2 to 26.3 ([repository](https://github.com/kleiwright/matcha-flavoured)). **Licence:** [CC BY-NC-SA 4.0](https://github.com/kleiwright/matcha-flavoured/blob/26.3/LICENSE). Its goal is that slow-paced players gather as much as technical players in the same time ([video](https://www.youtube.com/watch?v=zyRH8W58fRI)).

- **Alloys are side by side, not ranked**, so "every player [has] a different idea on what the best set is."
- **Enchanting is crafted** from spawner and boss materials instead of mob grinders.
- **The currency is scarce.** Obols replace Emeralds, and few Villagers buy from players.
- **No hunger and no natural regeneration.** Players keep their inventory on death, but each death costs a max heart.
- **The surface becomes safe after the Dragon**, so the late game feels different.
- Klei's own lesson: players propose solutions that aren't always the real fix. Balance for your audience, not for optimizers ([video](https://www.youtube.com/watch?v=wavOi0ULYpQ)).

The Bottom Dweller gave it 8/10.

- **He praised** a slower early game without artificial scarcity, alloys with abilities, reliable sources for luck-based items, food that gives buffs, advancements as a guide, and early craftable Shulkers.
- **He criticized** fast zombies as artificial difficulty, enchantments lost when upgrading tools, a death system both too forgiving and too harsh, scarce silver, and finite spawners that the first player on a server claims.

## The Asylum Seeker, the source of the Charter idea

- It is a reskinned Villager spawn egg that summons a random unemployed Villager ([wiki](https://matchaflavou.red/w/Asylum_Seeker)). He is an adult 7 times in 9.
- The [Wandering Trader](https://github.com/kleiwright/matcha-flavoured/blob/26.3/MF_datapack/data/matcha/villager_trade/wandering_trader/asylum_seeker.json) is its only shop. He always has 4 offers a visit, at 1 Obol each and one use each. The wiki says "up to 4", but the code gives exactly 4.
- The first one is effectively free, because buying it earns an advancement that pays 1 Obol back.
- **Supply is limited by the trader, not the price.** Players summon him with Beacon Kindling (Obol, Campfire and Hay Bale). He arrives 10 minutes later and stays 5, and each player can light one every 15 minutes ([functions](https://github.com/kleiwright/matcha-flavoured/tree/26.3/MF_datapack/data/matcha/function/mechanics/beacon_kindling)).
- It is the main source of Villagers because the pack empties every [village](https://matchaflavou.red/w/Abandoned_village), so that the world feels "abandoned until YOU come along". Breeding and curing stay vanilla.
- The Amnestic makes a [Villager](https://matchaflavou.red/w/Villager) forget his profession and return to Novice, so players can reroll his job and trades.
