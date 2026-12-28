# Season 1 Villages

Players grow vanilla villages through quests and raids, and grown Villages sell more. The generated tables are [quests](quests.md) and [trades](trades.md).

## The problem

The September 2026 server ran the [Super Awesome Villagers](../../research/super-awesome-villagers.md) datapack.

1. **Selling resources turned every playstyle into an exchange rate.** Every route ended at "mine, sell, buy". Selling blocks to builders hurt nothing. Buying ore from players did the damage.
2. **Villages were trading halls, not places.** Nothing rewarded growing one.
3. **Builders and players who barely traded fell behind,** with no way to contribute that others would feel.
4. **Some menus were too long to use.** The Cleric had 53 offers.

**Rules the design keeps:**

- **Engaging rewards you, ignoring costs nothing.** No upkeep, no hunger, no needs to tend.
- **Trades supplement gathering.** They're never the only sensible route.
- **Villagers never take items** players haven't handed them. The Builder is the one exception, and only uses the chest by his bench.
- **One Village is enough.** Biomes add slight variety, and anyone can use any Village.
- **Other systems don't depend on Villagers.** Graves, travel and homes work without them.
- **Vanilla behaviour stays.** Gossip, breeding, iron golems, raids and Ravagers are untouched.

## What counts as fixed

- Emerald income is **spread across players and sources**, not one player selling one resource.
- **At least half the players** take part in a Village: building, quests, raids or trading.
- Completed quests **cover most categories,** and different players favour different ones.
- **Builders and players who don't like building both reach Prosperity levels.**

## The Village and its bell

**The bell carries the Village.** Its level, standing and quests belong to the bell.

- **Starting one:** the first time a Steward claims an unmarked bell outside every other Village, a Village is created and the bell is marked.
- **Before that,** Villagers sell level 1 trades, with no quests or standing. Vanilla villages generate with a bell, so a Steward usually appears on his own.
- **Moving it:** break the bell and place it elsewhere. When a Steward claims it there, the same Village carries on with the Villagers who live there. The ones left behind have no Village.
- **It can't be lost by accident.** The bell always drops. As an item it survives fire, lava, cactus and explosions, never despawns, and comes back from the void to where it last stood.
- **Ending one:** craft the marked bell with a piece of Paper. Nothing else deletes a Village. If every Villager dies, it comes back when a Steward claims the bell again.
- **Bells are craftable:** a Stick over three Gold Ingots, with two more at the sides.

**Who belongs:** Villagers whose claimed bed or job site links to a marked bell, each within 32 blocks of another. The nearest marked bell wins, and Villages never merge. Other bells in the group are only for more Stewards.

## The Steward

- **The bell is his job block.** An unemployed adult within 16 blocks can claim one. While a Village has no Steward, a Villager who has picked out a workstation but doesn't have the job yet takes the bell first.
- **He's only the way in.** If he dies or loses his job, the Village carries on.
- **He's easy to spot:** a blue robe and hat trimmed with gold.

**His screen is a vanilla trade screen:**

- **The level-up is the first trade.** It has a red X until the Village is ready.
- **Quests are the other trades:** the items still needed, for the Emeralds this hand-in pays. Kills, breeding and visits show their progress instead.
- **The bar under the title** is the Village's progress. Its tooltip is the checklist, and the title's tooltip is your standing by source.
- **Over and under the slots:** the picked quest's name, and what to do next. For the level-up that's the first thing still missing.
- **The button by the output rerolls** the picked quest, on a second click.

## Getting Villagers

- **Charters.** The Wandering Trader's first trade gives 4 free Charters per visit. Each spawns an adult, unemployed Villager. They're free because a player with no Village can't earn Emeralds yet.
- **Leads work on Villagers.**

## Prosperity

Every Villager trades at the Village's level, so there's no trading XP. A new Village starts at level 1.

| Level | Villagers with a bed and a job | Quests completed | Of which | Raid |
| --- | ---: | ---: | --- | --- |
| 2 | 5 | 5 | | Omen I, at most 3 waves |
| 3 | 10 | 15 | | Omen II, at most 5 waves |
| 4 | 16 | 25 | 6 Nether quests | Omen III |
| 5 | 24 | 35 | 6 End quests | Omen IV |

- **Only vanilla's own claims count:** a Villager with a claimed bed and job site. Buildings are never checked.
- **Quests count** while the Village is at its current level. Rerolled ones don't.
- **Quests are the cost,** not Emeralds or materials, so the whole server feeds a level-up by playing however it likes.
- **Generated villages** mostly start short: 24% have 5 Villagers with a bed and a job after a day ([survey](../../research/vanilla-village-population.md)).

**The level-up raid.** Any player starts it at a Steward once the requirements are met. It's a vanilla raid, Ravagers included, with the wave caps above. Win and the Village gains the level. Lose and nothing is lost, so trying again costs only time.

## Crowding

The one nudge against trading halls. It changes prices, never whether a Villager counts.

- **Crowded** means more than 3 other beds within 6 blocks sideways and 3 up or down of a Villager's claimed bed. Each extra bed adds 10% to his prices, up to 50%.
- **No bed** counts as fully crowded. Shutting a Villager away from his bed doesn't help, because vanilla makes him give it up.
- **Vanilla villages never trigger it.** In a survey of 160, no bed had more than 2 others in that box.
- **It's visible.** He shakes his head, and chat says how much and why.
- It only applies to what he sells, so it can't create a trade loop.

## The Builder

For players who don't like building.

- **His job block is the Builder's Bench:** 2 Paper over a Brick and a Crafting Table. He takes materials only from the chest or barrel next to it.
- **The bench draws blueprints.** It lists all 152 vanilla village houses by biome. A Blank Blueprint (Paper and Blue Dye) goes in and a drawn one comes out. No design is locked behind a level.
- **Placing one:** right-click a block, and the building's ghost appears with its door facing you. Right-click again to move it, or shift-right-click to take it back.
- **Starting:** put the placed blueprint in the Builder's slot and press **Start**. His screen shows what the chest still needs and anything in the way. Closing it before Start gives the blueprint back.
- **Custom blueprints copy your own builds.** Right-click two corners with a blank one, sneak-scroll to resize the side you face, then shift-right-click from where the door should be. Up to 32 blocks along each side. Chest contents, item frames, armour stands and paintings aren't copied.
- **He works at the site** when he isn't resting, bottom up, a block every half second.
- **He's never stuck on one block.** He skips anything he lacks items for and comes back to it. A block that changes after he places it still counts as built, such as a door someone opened or Dirt that grew Grass. If the job is started again, Grass where he wants Dirt is in the way.
- **He keeps what's on the item,** as if you'd placed it: a banner's pattern, a decorated pot's sherds, a player head's owner, a hive's bees and honey, a name. The blueprint doesn't copy any of that.
- **He never uses a crate or Shulker box with something in it.** It stays in the chest, and his screen still lists one as needed until there's an empty one.
- **He never removes anything.** He builds only into air or replaceable blocks.
- **He charges only the materials.** A block that holds several of an item costs them all, such as 4 Pink Petals or one Glow Lichen per side covered. Blocks you can't hold in survival cost what makes them, such as Dirt for a path. Bedrock, spawners and portals aren't built, and water is free.
- **What's inside a block isn't copied.** He builds it empty, without a chest's items, a Respawn Anchor's charges, a Composter's compost, a Lectern's book, a Cauldron's lava. A Cauldron does keep its water, because water is free.
- **Anyone can start or stop a job.** Closing his screen gives the blueprint back. If he dies, the job ends, and another Builder can carry on once the blueprint is placed in the same spot again.
- `builder.enabled` turns him off.

## Quests

**Quests belong to the Village.** Anyone can work on any of them, with no setup, so two players on the same quest are cooperating.

**The board:**

- **Six fresh offers,** refreshed every real hour, from at least 4 categories and at most 2 from any one. A finished quest is replaced straight away.
- **Untouched quests rotate out** at the refresh. Quests someone has worked on stay until they're done, and at most 6 can be in progress.
- **Rerolling** any quest costs 2 Emeralds. Pay already given is kept.
- **The last 8 finished kinds wait their turn.**
- **No category is weighted.** Players skipped fishing, brewing, Trial Chambers and Bastions in September because they found them boring, and quests don't push people into them.
- **From level 3 there are always 1 or 2 Nether or End quests,** and one matches what the next level needs.
- **Lower quests grow:** each level above a quest's own adds half its base amount again, and the pay grows with it.

**Pay** is Emeralds and equal standing. Half comes as you contribute, and half is a bonus at the end, split by contribution. Rewards are never Era ores, Power or anything on the [never-sold list](#trades).

**What counts:**

- **Gathering:** items handed to a Steward. Never ores, and never anything a Villager sells, so standing can't be bought.
- **Kills** count anywhere. Outpost quests name an outpost within about 1,500 blocks, and one outpost never carries two quests. The night hunt counts monsters on the Overworld's surface at [night](../day-and-night.md).
- **Breeding, taming, curing, riding and fishing** count as you do them.
- **Visits** are offered only for a place within 1,500 blocks of the bell, or 400 in the Nether. The tooltip gives a direction, and the Steward hands over a free map for Overworld places. Any place of that kind counts. Strongholds and End places are offered without a search, so they come with no direction or map.

**Quests unlock by level,** and match where players are by then:

| Level | Stage | New quests |
| --- | --- | --- |
| 1 | Passing through | First hours: basic gathering, cooking, animals, nearby places |
| 2 | Settling in | Iron-tier crafting, overworld structures, outposts, night hunts |
| 3 | The Nether | Brewing, Nether places and materials, Trial Chambers |
| 4 | Getting ready for the End | Ender Pearls, Eyes of Ender, a stronghold |
| 5 | After the dragon | End cities and the outer islands |

Each dimension's quests start one level before the level that needs them.

**Remote progress counts once.** A kill, bred animal or visit counts for one quest, at the nearest Village that wants it and that you've visited in the last 7 days. This stops one kill from paying at many Villages. Entering a place counts for one Village per trip.

## Standing and discounts

- **Permanent:** quest standing, and raid standing (10 times the new level for each Hero of the Village).
- **Fades by 1 a day:** time within 64 blocks of the bell (1 point per 10 minutes) and hostile mobs killed there, capped together at 5 a day. AFKing or a mob farm is a poor way to earn it.
- **Buildings don't count,** because credit can't be shared out fairly.

| Band | From | Discount |
| --- | ---: | ---: |
| Newcomer | 0 | 0% |
| Friend | 20 | 10% |
| Trusted | 60 | 20% |
| Hero | 150 | 30% |
| Champion | 400 | 40% |
| Legend | 1,000 | 50% |

Hero takes a few days of play, so late joiners catch up on most of the discount quickly. Champion and Legend take weeks.

**Discounts give more items, not a lower price,** where the trade is a stack: 16 Cobblestone for 1 Emerald becomes 23 for a Hero. Single items and stacks too small to grow cost fewer Emeralds, never below 1. Crowding works the same way in reverse, and the two multiply: a Hero at a Villager with the full 50% surcharge pays 5% more.

## Trades

**Prices are fixed.** Every Villager of a profession at a level offers the same trades at the same prices. Demand, gossip and curing don't move them. Only three things do: standing bands, [crowding](#crowding), and vanilla's Hero of the Village, which multiplies with the band.

**Each level's trades match where players are by then.** Selling building blocks cheaply helps builders and harms no one. Gear is catch-up for whoever is behind, never ahead of the stage.

| Level | Stage | Sells |
| --- | --- | --- |
| 1 | Passing through | Bulk stone, dirt, sand, logs and glass, copper gear, a Shield and Bucket, cooked food |
| 2 | A first base | Iron gear, base blocks, saplings, first redstone, dyes and coloured blocks |
| 3 | First Nether trips | Obsidian, gold armour, potion ingredients, an Anvil, cave and farm blocks |
| 4 | Ready for the End | Nether and sea blocks, unenchanted diamond gear, Ender Chests, Golden Apples |
| 5 | Late game | End blocks, rare builder blocks, Firework Rockets, overworld armour trims |

- **Never sold:** ores, ingots, Diamonds, Netherite, Ancient Debris, Blaze Rods, Wither Skeleton Skulls, Shulker Shells, Elytra, Dragon's Breath, the Dragon Egg, Chorus Fruit and Flowers, combat or loot books, and enchanted gear. They stay earned. Slots and these materials protect the climb, so ordinary ingredients such as Amethyst Shards may be sold.
- **Books** combine for free and aren't capped, so eight Feather Falling I books make a level IV for 32 Emeralds. That saves the materials, not the climb: the table still needs the [bookshelves](../enchanting/README.md#bookshelves) for the book's level.
- **No loops.** Nothing is both bought and sold, directly or through a recipe, at any discount.
- **If Emeralds pile up,** add trades, not costs.
- **The Engineer** sells redstone. His job block is vanilla's Crafter.
- **Biomes** give half again as many of a few blocks per Emerald.

**Buy trades** take only farmed and hunted goods. Each item has a daily demand shared by the Village, shown in the bar under the Villager's title. Past it, he takes a full stack for the same pay until the next Market day, 25 minutes of play. A farm earns a known, limited amount.

## Watch in the playtest

- **Several Villages multiplying income.** Not planned around yet.
- **Trading halls** still count toward Prosperity. The log shows how often they happen.
- **Snowball.** Prosperity brings better trades, which speed up Prosperity. The requirements are quests and raids, so Emeralds can't buy it, and joining a friend's Village is the catch-up route.
- **Raids and players who don't fight.** Friends can help, and losing costs only time.

## Playtest log

Events are in [tools/playtest](../../../tools/playtest/README.md). `villager_job` shows trading halls. `village_bought` is a Villager buying from a player, and `village_sold` a player buying from a Villager.

## Open questions

- How many hours should each level take, and are the quest counts right for that?
- Are the quest pay, the standing bands, the 2 Emerald reroll and the crowding numbers right?
- Are trade prices right, level 4 diamond gear included?
- Do quests and buy trades balance as sources of Emeralds?
- A Market day passes more than twice an hour. Does that let farms earn too much?

## Code

`village/`, with `quest/`, `trade/` and `build/` under it. Every number here is in `villages.json`, read by `VillageConfig`.
