# Research: Terraria Town NPCs and Building-Block Vendors

**Status:** Villager trades are built, see [Season 1 Villages](../season-1/villages/README.md). Still feeds the Collection Log, services and how later dimensions' blocks go on sale. Gathered November 2026 from the official Terraria wiki (1.4.5 and later), mod wikis and mod source.

100 Copper = 1 Silver, 100 Silver = 1 Gold, 100 Gold = 1 Platinum.

## Selling building blocks

- **Near-free blocks replace gathering without skipping progress.** Vanilla [vendors](https://terraria.wiki.gg/wiki/Merchant) sell paint, walls, seeds and tools that change blocks. No stone, dirt or wood was found on the shop pages read. *Unverified:* a full check of every shop.
- **[AlchemistNPC Lite](https://github.com/VVV101/AlchemistNPCLite)'s Architect fills that gap.** Dirt costs 1 Copper, Stone 5, Wood 10. A full stack of 999 Stone costs about 50 Silver, the amount that makes the first merchant move in.
- **It gates a block by where the block is found.** Dungeon bricks need the Dungeon's boss, Hive needs Queen Bee, Lihzahrd Brick needs the Temple's boss (`NPCs/Architect.cs`).

## Making reached content cheap to repeat

[Fargo's Mutant Mod](https://fargosmods.wiki.gg/wiki/NPCs) never sells what a player hasn't reached. It only makes repeating it cheap. Read in a [public copy of the source](https://github.com/Midnight295/Fargowiltas) (version 3.3.6, March 2025). *Unverified:* that the copy matches the current release.

- **Mutant and Deviantt** sell a boss's or rare enemy's summon item once it has been killed in that world.
- **Squirrel** sells items players have owned, at twice their value. Potions appear only once a player has owned a stack of 30, which proves they could gather them. The shop is the union of what online players have owned, so it changes with who is logged in.
- **[Bosses As NPCs](https://terrariamods.wiki.gg/wiki/Bosses_As_NPCs)** prices a boss's drops at sell value × 5 if guaranteed, otherwise sell value ÷ drop chance.

**Hand over a quantity once, unlock it forever.** In [Journey Mode](https://terraria.wiki.gg/wiki/Journey_Mode), sacrificing a set number of an item unlocks endless copies: 100 for blocks, 25 for bars and most materials, 20 for potions, 1 for gear.

## Collection as a shop

The [Zoologist](https://terraria.wiki.gg/wiki/Zoologist) moves in at 10% of the Bestiary, which fills as players meet or kill creatures. Her stock grows by percentage: the Digging Molecart at 25%, saddles at 30%, globes that change the world's look at 50%, and at 100% a Universal Pylon that allows fast travel anywhere. It rewards breadth, not grinding, and the top reward is Convenience.

## NPCs as signs of progress

- **Move-in conditions** ([NPCs](https://terraria.wiki.gg/wiki/NPCs)) come in three kinds: own something (the Merchant wants 50 Silver between all players), beat something (the Clothier wants Skeletron defeated), or find the NPC in the world and talk to them (the Goblin Tinkerer, Mechanic and Angler, in places such as a cavern, the Dungeon or the ocean). The last kind turns exploration into a town upgrade.
- **Hidden conditions were a recurring problem.** The popular mod [Census](https://steamcommunity.com/sharedfiles/filedetails/?id=2687866031) shows each missing NPC and what it needs, and [1.4.5](https://terraria.wiki.gg/wiki/1.4.5) added housing instructions in-game.
- **Housing checks test function, not style** ([House](https://terraria.wiki.gg/wiki/House)): an enclosed room with a light, a surface, a seat and a door, each met by many items. A query tool names what's missing.
- **Per-NPC income relies on one of each NPC.** With villagers that breed, it would become a breeding exploit.

## Happiness, and why it was loosened

[Happiness](https://terraria.wiki.gg/wiki/NPC_happiness) (1.4.0.1, May 2020) moves buy prices between 75% and 150% by biome, neighbours and crowding.

- **Players found it tedious.** A [Steam thread](https://steamcommunity.com/app/105600/discussions/0/3168820451531560091) of 80 replies complains about "a load of 3 house outposts in arbitrary biomes" and about old builds being penalised. Others defended it. This is opinion, not a survey.
- **The real reward was fast travel, then the link was cut.** Selling [Pylons](https://terraria.wiki.gg/wiki/Pylons) first needed happy vendors. 1.4.3.3 loosened that and 1.4.5.0 removed it. *Unverified:* why.
- **Readable since 1.4.5.** Shops now show the exact price modifier.

## Services, not items

- **[Nurse](https://terraria.wiki.gg/wiki/Nurse):** heals for a price that follows progress (×3 after the Eye of Cthulhu, up to ×200 after Golem), so it stays a real sink.
- **[Goblin Tinkerer](https://terraria.wiki.gg/wiki/Reforge):** rerolls an item's random modifier for a third of its value, a repeatable sink.
- **[Tax Collector](https://terraria.wiki.gg/wiki/Tax_Collector):** 50 Copper a minute for each housed NPC, capped at 25 Gold stored and collected in person. Each player has separate funds. The cap stops it paying for AFK time.
- **[Angler](https://terraria.wiki.gg/wiki/Angler):** one fish quest per in-game day, tracked per character, naming the biome and height. Milestone rewards at 10, 15, 20 and 30 quests. *Unverified:* the common complaint about luck on the requested fish.
- **[Dye Trader](https://terraria.wiki.gg/wiki/Dye_Trader):** swaps one rare Strange Plant found in the world for six dyes that can't be crafted or bought. A trade with no currency.
- **[Traveling Merchant](https://terraria.wiki.gg/wiki/Traveling_Merchant):** about a 22% chance a day, 4 to 10 random items, always one painting, gone at 6 PM. Scarcity makes the visit worth checking.
- **[Thorium](https://thoriummod.wiki.gg/wiki/NPCs):** the Tracker's contracts to kill rare enemies unlock shop items, and the Weapon Master is a fighter for hire.

No developer rationale was found for gating shops or for the happiness design.
