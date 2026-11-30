# Research: The Bottom Dweller and Matcha Flavoured

Summary of design ideas from The Bottom Dweller's modpack reviews and Klei Wright's Matcha Flavoured, gathered November 2026 from video transcripts, the Matcha Flavoured repository and its wiki.

## The Bottom Dweller's criteria

- **Slower is not harder.** Taking longer is a time sink; real difficulty is a skill check.
- **No invisible progression walls.** Progress should never stop abruptly on something random world generation decides, with no tools to work around it.
- **Players will always optimize their time.** Don't ban the optimal route; make it less required so casual players can skip it while optimizers keep it.
- **Don't gate progress behind rare drops.** Diamonds and Netherite work because they can be mined reliably at a known depth.
- **Death should be punishing but fair.** A middle ground such as keeping the hotbar, armor and tools while dropping the rest.
- **Hunger is fun only when it gives a benefit, not as a chore.**
- **Vanilla adventuring is weak:** no step between horse and Elytra, none between Bundle and Shulker box (so players rush to the End), and key structures can't be found by learnable rules.
- **Additions need meaning.** Content whose rewards match strip-mining gets ignored; "Minecraft's charm is that it has a little something for everybody."
- **Gear should have identity:** materials with abilities instead of one best set.
- "Just because something is better with friends doesn't mean it's good."

## His Matcha Flavoured review (8/10)

**Praised:** a slower early game without artificial scarcity, alloys with abilities, reliable sources for luck-based items, no hunger with food giving buffs, advancements as a guide, and early craftable Shulkers.

**Criticized:** fast zombies as artificial difficulty, enchantments lost when upgrading tools, a death system that was both too forgiving and too harsh, the scarcity of silver, and finite spawners claimed first in multiplayer.

## Matcha Flavoured (Klei Wright)

A datapack plus resource pack (optional mod) for Java 26.1.2–26.3. Its goal: slow-paced players should gather as much as technical players in the same time.

- Horizontal alloys so "every player [has] a different idea on what the best set is."
- Crafted enchanting with inputs from spawners and bosses instead of mob grinders.
- A scarce currency (obols) with few buyer Villagers: "substitute one form of grinding for another."
- No hunger and no natural regeneration; Keep Inventory, but each death costs a max heart.
- The surface becomes safe after the Dragon, so the late game feels different.
- Klei's appendix: players propose solutions that aren't always the real fix; balance for your audience, not for optimizers.

## Matcha Flavoured: Villagers and the Wandering Trader

Checked against the repository at datapack 1.12.10 for 26.3 (the wiki describes 1.12.9). The pack is licensed CC BY-NC-SA 4.0. There is no item called a "Charter"; the matching item is the **Asylum Seeker**.

- **The item is the Asylum Seeker.** It's a reskinned vanilla villager spawn egg (lore "Click the ground to summon"), and it began in 1.0 as "refugee applications". The villager spawns invisible for one tick so that it appears inside the smoke.
- **Its only shop is the Wandering Trader, at 1 Obol each.** The trader's `buying` trade set always rolls 4 Asylum Seeker offers (duplicates allowed), each with `max_uses: 1`, so you get 4 villagers per trader visit. The wiki's history says "up to 4", but the code gives exactly 4. Buying one earns the advancement **A Good Samaritan**, which pays 1 Obol back, so your first villager is effectively free.
- **It spawns a random unemployed villager.** It has no profession; the villager takes a job from a nearby job site block. It's an adult 7 times in 9 and a child 2 times in 9. Children have `Age -216000`, so they take 3 hours to grow up instead of vanilla's 20 minutes. Its culture (villager type) is a 1-in-6 pick between none (the egg default), Desert, Swamp, Plains, Taiga and Jungle; there's no Snow or Savanna. Flavour lore gives a "Cause of Emigration", which changes nothing. Each of the 4 offers is rolled separately. It never spawns a nitwit on purpose. *Unverified:* whether the default egg spawn can come out as a nitwit.
- **Limits:** Stacks to 64 and is renewable. The wiki contradicts itself on using it on spawners: one section says it breaks nearby spawners, another says that was blocked in 1.12.1. *Unverified.*
- **Villages are empty.** Every village structure is replaced with an "abandoned village" (the `village_beta` pool): overgrown houses with no villagers, no job site blocks and no loot chests, only suspicious gravel and one rare haunted house. The design goal is that the world feels "abandoned until YOU come along", with villagers living at your base.
- **Breeding and curing are vanilla.** The wiki says both work as in vanilla. Zombie villagers still spawn naturally at the vanilla weight (5 in the overworld biome spawners) and drop Obols when a player kills them, so curing is a second, luck-based source of villagers.
- **The Amnestic resets a villager.** Used on a villager, it makes them forget their profession and return to Novice, so you can reroll their job and trades. It was added in 1.10.
- **You summon the Wandering Trader with Beacon Kindling.** It's crafted from Obol + Campfire + Hay Bale. Light it and the trader arrives 10 minutes later and stays 5. The summoned trader is invulnerable and drops nothing when it leaves. Each player can light one every 15 minutes, and putting the fire out cancels the summon. Natural trader spawning is left at vanilla.
- **What the trader trades:** It sells 4 Asylum Seekers (1 Obol each) and 3 of the 6 map trades (1 Obol each: abandoned village maps, plus a Swamp Hut map that the wiki says always fails). It buys 6 of 21 music discs for Obols (1 to 8; Pigstep pays 8), usable 999 times. It has no levels and gives no XP.
- **The Obol economy:** Obols replace emeralds (emerald ore is renamed Native Silver) and are rare. Only the Fisherman, Jeweler and Weaponsmith buy from players, plus a one-time favourite-food trade per villager. Most Obols come from advancements, chest loot, archaeology, fishing and some mob drops. A villager costs 1 Obol plus the trader trip, which is cheap next to most Obol spending, so the real gate is the summoning cooldown and the 4 offers per visit.

## Relevance

- Several viable income routes, with farms optional, not banned.
- Pacing through skill checks and encounters rather than time sinks.
- Early Convenience (Shulkers, durability) so adventuring and building don't wait for the endgame.
- Avoid first-come finite resources on shared servers.
- Villager Charter: Matcha's version (the Asylum Seeker) is cheap: 1 currency each, 4 per trader visit. It spawns an unemployed villager of random age and culture. It's the main villager source because the pack empties every village. Breeding and curing stay vanilla. The things that keep it from being spammed are the trader's arrival timer and cooldown, not the price. If we keep natural villages, a Charter only adds to the supply. We need to decide whether ours is random or picks a profession.

## Sources

- The Bottom Dweller, Matcha Flavoured review: https://www.youtube.com/watch?v=7j9SSz7V83k
- The Bottom Dweller, "Why Adventuring Content doesn't work for Minecraft": https://www.youtube.com/watch?v=inKz6wWv0dQ
- Klei Wright, "Minecraft punishes casual players. I made a datapack to fix it.": https://www.youtube.com/watch?v=zyRH8W58fRI
- Klei Wright, "How Criticism changed Matcha Flavoured": https://www.youtube.com/watch?v=wavOi0ULYpQ
- https://github.com/kleiwright/matcha-flavoured
- https://matchaflavou.red/w/Matcha_Flavoured
- Asylum Seeker trade: https://github.com/kleiwright/matcha-flavoured/blob/26.3/MF_datapack/data/matcha/villager_trade/wandering_trader/asylum_seeker.json
- Wandering Trader trade sets: https://github.com/kleiwright/matcha-flavoured/tree/26.3/MF_datapack/data/minecraft/trade_set/wandering_trader
- Beacon Kindling recipe and functions: https://github.com/kleiwright/matcha-flavoured/tree/26.3/MF_datapack/data/matcha/function/mechanics/beacon_kindling
- Licence (CC BY-NC-SA 4.0): https://github.com/kleiwright/matcha-flavoured/blob/26.3/LICENSE
- https://matchaflavou.red/w/Asylum_Seeker
- https://matchaflavou.red/w/Wandering_Trader
- https://matchaflavou.red/w/Villager
- https://matchaflavou.red/w/Abandoned_village
- https://matchaflavou.red/w/Obol
