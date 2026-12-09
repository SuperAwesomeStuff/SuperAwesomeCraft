# Season 1 Villages

**Status: Decided.** The rules below were settled in a design grilling and design-lens reviews in November 2026. Anything marked **Idea** or **Open** isn't decided yet. The numbers are a first pass to tune in the playtest. This grew out of the Villager trading rework on the [playtest wishlist](../playtest-wishlist.md) and brings the vision's Settlements (now Villages) forward from a later Season.

**Built (mod 0.2.0):** craftable bells; the Steward (one per bell, taken by an unemployed adult within 16 blocks); marking a bell and starting a Village; moving a Village with its bell; membership and the Prosperity counts; the marked bell item (immune to fire, lava, cactus and explosions, never despawns, comes back from the void); clearing a Village with Paper; and the Steward's screen showing the next level's checklist. **0.2.1:** Villagers trade at their Village's level (level 1 with no Village), with every level's trades up to it; their own vanilla level stays as it was, so vanilla's job rules still apply, and the trade screen shows the Village's level with no XP bar. No trading XP levels. Fixed prices: demand, gossip, curing and Hero of the Village (its discount; the effect and gifts stay) don't move them. The catalogues are still vanilla's, picked at random per level, until the trades page is drafted. **0.2.2:** quests: the board (6 fresh offers each real hour covering at least 4 categories, unlocking with Prosperity, a guaranteed Nether or End quest when the next level needs them), hand-ins at the Steward, kill quests near the Village, an outpost or anywhere, breeding quests, visit quests (structures and biomes, each player once), at most 6 in progress, dropping a quest, pay as you contribute plus a completion bonus split by contribution (owed to offline players until their next Steward visit), quest standing recorded, and quests counting toward the next level. Exploration quests are visits (standing inside the structure or biome) and animal quests count breeding. The first-pass quest list is in `QuestTemplates.java`. **0.2.3:** level-ups: the Steward's Start the level-up button once every requirement is met, a vanilla raid centred on the Village at Raid Omen N−1, the level rising when it's won (quest counts reset, the board refreshes with the new level's quests, and each Hero of the Village gets raid standing of 10 × the new level), and nothing lost when it's lost or stopped. **0.2.4:** standing and discount bands: quest standing (the Emeralds earned from quests) and raid standing are permanent; being within 64 blocks of the bell (a point per 10 minutes) and killing hostile mobs near it give up to 5 a day, fading by 1 a day since the last gain; bands Newcomer 0%, Friend 10% (20), Trusted 20% (60) and Hero 30% (150), applied only to what Villagers sell for Emeralds; the Steward's You tab shows the total, band, next band and every source. Items handed over count through quest hand-ins; there's no separate donation yet. **0.2.5:** crowding (checked at midnight, see [Crowding](#crowding)), with angry-villager particles over crowded Villagers and a message when you trade; Villager Charters (the Wandering Trader hands one over when right-clicked, 4 per visit; using one on the ground spawns an adult, unemployed Villager); leads on Villagers. **0.2.6:** the fixed catalogues for every profession ([trades page](trades.md)), unlocked level by level, with slight biome variety; buy trades for farmed and hunted goods with a daily demand shared by the Village (a real day at first; a Minecraft day from 0.2.15), shown on the Steward's Market tab; the Engineer, a new Villager type for redstone whose job block is the Crafter. Quests that asked for something a Villager now sells were swapped (logs, Cobblestone, Barrels, Sand, Glowstone Dust, Soul Sand, Crimson and Warped Stems, Purpur), so quests and their standing can't be bought. **0.2.7:** retired quests already on a board are dropped (contributors keep what they were paid). Bells now always drop when broken, explosions included, so a marked bell is never lost to a creeper. **0.2.8:** the Builder (see [The Builder](#the-builder)), with the Builder's Bench, all 152 vanilla village buildings and a particle preview. **0.2.9:** the plan's ghost, plans turned so the door faces you, a new look for the Steward, and the Steward's tabs moved left so notices in the corner can't cover them. **0.2.10:** fix: the Steward's and Builder's screens ignored every click, because Minecraft 26.3 numbers the left mouse button 1, not 0; the real-input test now uses the game's own constant. **0.2.11:** the Litematica-style ghost, the 3D preview on the Builder's screen, and both screens restyled to match vanilla containers and the enchanting screen. **0.2.12:** a finished quest is replaced straight away; rerolling any quest for 2 Emeralds replaces dropping; quests retiered to where players are at each level, with amounts and pay growing for lower quests in bigger Villages ([quest page](quests.md)); discounts and crowding change a stack's item count; crowding worked out from beds instead of a midnight check; the first two level-up raids capped at 3 and 5 waves; the different-jobs requirement dropped. **0.2.13:** Hero of the Village's discount is back, as in vanilla. **0.2.14:** the village settings file, `config/superawesomecraft/villages.json` (like `enchanting.json`): the Builder on or off, the level table and raid wave caps, the quest board, every quest's amount, pay and first level (or off), the standing bands, crowding, the Hero of the Village discount and Charters per visit; read on start and `/reload` by `VillageConfig.java`. **The Builder is off by default for now:** while he's off his bench has no recipe and isn't a job site, and existing Builders lose the job; the code stays to expand on later. **0.2.15:** quest titles shortened to fit the board (the amount is on the progress line, and outpost quests read "Kill Pillagers at X, Z"); the board shows at most 2 quests of one category and, once Nether or End quests are unlocked, at least 1 and at most 2 of them; the Market's daily demand resets every Minecraft day (20 minutes of play) instead of every real day, with a countdown on the Market tab; level 4 needs 25 quests (was 30) and level 5 35 (was 50) with 6 End quests (was 8), and older settings files pick up the change; 33 new trades from level 3 to 5, and the level-up message says how many trades it unlocked. **0.2.16:** the catalogue reworked through the five stages, with about 140 more trades (387 in all) (every sapling, colours, cave, Nether, sea and late-game blocks, food at level 1, End-trip kit at level 4) and no cap on menu length; gold tools and weapons dropped. **0.2.17:** two more standing bands, Champion (400, 40%) and Legend (1,000, 50%); the Steward's You tab now takes every band's numbers from the server, so a server's own bands show correctly. **0.2.18:** every Village message goes to chat instead of the middle of the screen (quest progress each hand-in or quarter of the way); a crowded Villager shakes his head with vanilla's "no" sound and angry particles when someone goes to trade; the Steward and Builder stay with the player whose screen is open, as a trading Villager does (walking up, stopping within 2 blocks and looking at them), and the screen closes if he gets more than 8 blocks away. **0.2.19:** the Steward's screen is a vanilla trade screen (quests as trades, the level-up as the first trade, the level bar as the Village's progress, tooltips for the rest); the Market tab is gone, and a buy trade shows the Village's daily demand in the bar under the villager's title. **0.2.20:** blueprints (pick a building at the bench, place it with a right-click, give it to the Builder; or copy your own build between two corners), the Builder back on by default, his screen a job status, and he works at the site while he isn't resting. **0.2.21:** the Builder's Bench and the Builder are container screens with a blueprint slot (the bench writes the chosen building onto it; in his slot a placed blueprint is his plan until Start, and it can stay with him); blueprints look like blue paper, and a blue map once drawn on; custom blueprints size their box by sneak-scrolling the side you face; and a Villager who has only picked out a workstation takes a free bell first while its Village has no Steward. **0.2.22:** shorter in-game text throughout, and the bench and Builder screens laid out like vanilla containers (inventory on the left, the blueprint slot beside it with its button). **0.2.23:** both Builder screens laid out like a villager's trade screen, matching the Steward: the bench lists buildings down the left under biome tabs, with blueprint in and drawn blueprint out like a stonecutter; the Builder lists what his chest needs down the left, with the preview, his blueprint slot and Start on the right. **0.2.24:** blocks you can't have as items in survival cost what makes them (a Fern for a Large Fern, Short Grass for Tall Grass, the plain block for an infested one) or aren't built (Bedrock, spawners, portals); closing the Builder's screen gets the blueprint back; the bench is plain brick all round; a drawn blueprint has white markings. **0.2.25:** the Builder skips any block whose items aren't in the chest (or whose spot is blocked) and comes back to it once they are, instead of stopping; he builds bottom up, a layer at a time, each layer's solid blocks before what hangs on them; the free half of a pair (a door's top, a bed's head) waits for the half that carries the cost. **0.9.0** (from the first solo playtest): visit quests only for places within range, with a direction and a free map; zombie, skeleton and spider quests count anywhere; a night quest; the abandoned camp quest's map is a vanilla camp map; stat, taming and curing quests and about 25 new quests; recently finished quests wait their turn; the Charter is a free trade; the Market day is 25 minutes, one Minecraft day with the longer daytime. Code: `com.superawesomestuff.craft.village`. Every part of this page is now built.

## The problem

From the September 2026 playtest, which ran the Super Awesome Villagers datapack ([research](../../research/super-awesome-villagers.md), [vision.md](../../vision.md#the-problem)):

1. **Selling resources turned every playstyle into an exchange rate.** The Fisherman bought raw ore, Diamonds and Netherite Scrap, so every route ended at "mine, sell, buy". The top trader made over 2,400 trades. The selling side (bulk blocks for builders) hurt nothing; the buying side did the damage.
2. **Villages were trading halls, not places.** Players built boxes of Villagers or moved into an existing house. Nothing rewarded growing a village.
3. **Builders and players who barely traded fell behind,** with no way to contribute that others would feel.
4. **Some catalogues were too long to use.** The Cleric had 53 offers and the Wandering Trader 62.

**Philosophy carried over from the datapack:** Villager trades are a supplemental way to get resources a player would rather not gather themselves, never the only sensible route. Tolerance for gathering differs by player and by resource, so the trade list is broad but never required.

**Design rules:**

- **Engaging rewards you, ignoring costs nothing.** No upkeep, no hunger, no needs to tend, no siege rules. The rework never pushes how people build.
- **Villagers never take items from players** unless a player hands them over. They don't store things in chests or take things out of them. The one exception is the Builder, who only pulls from the chest next to his job block.
- **One Village is enough.** Biomes add only slight variety, and nobody needs several Villages or a particular playstyle.
- **Vanilla behaviour stays** ([technical parity](../../vision.md#constraints)). Gossip, breeding, iron golems, raids and Ravagers work as in vanilla. Trade prices are trade data, so fixing them (see [Trades](#trades)) doesn't break parity.
- **Anyone can use any Village.**
- **People engage for the fun of growing a Village and for trades that supplement gathering.** Graves, travel and homes don't hang off Villagers.

## What counts as fixed

Written before the playtest so it can fail:

- Emerald income is **spread across players and sources** (quests and buy trades), not concentrated in one player selling one resource.
- **At least half the players** take part in a Village in some way: building, quests, raids or trading.
- Completed quests **cover most quest categories,** and different players favour different ones.
- **Builders and players who don't like building both reach Prosperity levels.** Nothing about how they build is checked, and the Builder covers players who'd rather not.

## The Village and its bell

**The bell carries the Village.**

- **Starting a Village:** the first time a Steward claims an unmarked bell, a new Village is created and that bell is marked as the Village's bell.
- **The record:** levels, standing and quests belong to the bell, stored in world data.
- **Moving the bell:** breaking it keeps the mark (the tooltip names the Village). A Steward who claims it somewhere else continues the same Village with the Villagers living there. That's how a whole Village moves.
- **Levels follow the bell.** Villagers left behind fall back to having no Village.
- **Crafting bells:** bells become craftable, so anyone can start a Village without finding one. First-pass recipe: a Stick on top, then three Gold Ingots, then two Gold Ingots at the sides (bell-shaped, 5 Gold Ingots and a Stick). Gold is overworld, so a new player can make one early. A crafted bell is unmarked; the mark lives in world data, so a marked bell still can't be duplicated.
- **It can't be lost by accident.** As an item, a marked bell is immune to fire, lava, cactus and explosions, like Netherite and the Nether Star, and never despawns. If it falls into the void it returns to where it was last placed.

**Membership.**

- **Who belongs:** Villagers whose claimed bed or job site links to a marked bell, each within 32 blocks of another. Children and unemployed Villagers have no job site, so their bed links them.
- **The nearest marked bell wins.** If two Villages grow into each other, each bed and job site belongs to whichever marked bell is closest. Villages never merge.
- **Other bells** in a Village's group are just more Steward bells for it.
- **A new Village** starts only when an unmarked bell is claimed outside any Village's group.

**Ending a Village.** The only way to delete a Village is to **clear** its bell: craft the marked bell with a piece of Paper, the way a map is cleared. The paper makes it deliberate. After that it's an ordinary bell. If every Villager dies but the bell survives, the Village keeps everything and comes back when a Steward claims the bell again.

**Before a bell is marked.** Generated villages and new clusters have no record until a Steward claims a bell. Until then their Villagers sell level 1 trades, with no quests or standing. Vanilla villages generate with a bell, so a Steward usually appears on his own.

In vanilla Java a village has no centre: any chunk section with a claimed bed, bell or job site counts ([vanilla facts](../../research/settlement-systems.md#vanilla-minecraft-facts)). The marked bell gives our Villages an identity without changing that.

## The Steward

- **The bell is his job block.** Any unemployed Villager can claim a bell and become a Steward. A Village can have several, and each stays near his bell. **The bell comes first:** while a Village has no Steward, a Villager who has only picked out a workstation (vanilla's potential job site, not yet his job) takes the bell instead (0.2.21). Villagers look for a bell every second.
- **The bell keeps its vanilla behaviour:** ringing, gathering Villagers and showing raiders.
- **He's easy to spot:** a blue robe and brimmed hat trimmed with gold, and a gold chain of office.
- **The Steward is only an interface.** If he dies or loses his job, the Village and its record carry on through the bell.

**Talk to a Steward to:**

- see and contribute to quests, reroll one, and open your quest log,
- see what the next level needs and how close the Village is, and start the level-up,
- see Village stats: Villagers, jobs, and your standing by source and discount band.

**His screen is a vanilla trade screen** (0.2.19), as close to vanilla as the systems allow, so it reads like any villager's:

- **Quests are his trades.** A hand-in quest is a trade: the items it still needs, for its Emeralds. Pick it and the items you have go in the input slot, the Emeralds that hand-in pays now in the output; take them to hand in. Kills, breeding and visits show their progress (7/15) where the arrow would be.
- **The level-up is the first trade:** the ominous banner for a bell, a red X until the Village is ready. Take the bell to start the raid.
- **The bar under the title,** where a vanilla villager shows his level progress, shows the Village's progress to its next level; its tooltip is the checklist.
- **Shift-click a quest twice to reroll it.** Tooltips carry the rest: each quest's progress, pay and your share; your standing on the title; the board's timer on the Quests label.
- It replaced an earlier four-tab screen (Village, Quests, Market, You). The Market moved onto the trades themselves (see [Trades](#trades)).

The name leaves "chief" free for players who want to roleplay as the Village's leader.

## Getting Villagers

- **Villager Charters.** The Wandering Trader gives **4 free Charters per visit**: the first trade on his list costs nothing (shown as a green tick, "Free") and gives a Charter, until this visit's 4 are gone (0.9.0; before, he handed one over each time a player right-clicked him, which felt odd). Each spawns an adult, unemployed Villager. Free, because a player with no Village has no way to earn Emeralds yet. This follows Matcha Flavoured's Asylum Seeker, which is 4 per visit for 1 Obol, with spawn odds of 7 adults in 9 ([research](../../research/bottom-dweller-and-matcha-flavoured.md)). Ours are always adult, so nobody waits for a child to grow up. Wandering Trader spawning stays vanilla.
- **Leads work on Villagers,** so moving the ones you have is easy.

## Prosperity

**Five levels, matching vanilla's five Villager levels** (Novice to Master). Every Villager in the Village has the Village's level, so there's no per-Villager trading XP, and trades use vanilla's level slots, which are hardcoded ([Super Awesome Villagers](../../research/super-awesome-villagers.md#implementation-notes-for-a-fabric-mod-on-263)).

- **A new Village starts at level 1** with its trades working. The Bottom Dweller's complaint about MineColonies was Villagers standing idle until something was unlocked ([research](../../research/minecolonies.md)).
- **Levels 1 to 3 are overworld only.** Level 4 is the Nether level and level 5 the End level: each needs that dimension's quests and unlocks its building blocks (see [Trades](#trades)). *Open:* where the sky dimension fits, for a later Season.

**First-pass requirements:**

| Level | Villagers with a bed and a job | Quests completed | Of which from the newest set | Raid |
| --- | ---: | ---: | --- | --- |
| 1 | starting level | | | |
| 2 | 5 | 5 | | Omen I, at most 3 waves |
| 3 | 10 | 15 | | Omen II, at most 5 waves |
| 4 | 16 | 25 | 6 Nether quests | Omen III |
| 5 | 24 | 35 | 6 End quests | Omen IV |

- **"Villagers with a bed and a job"** means vanilla's own claims: a Villager who has claimed a bed and a job site. Nothing else is checked.
- **No different-jobs requirement.** An earlier draft also asked for 3 to 11 different jobs. It was dropped: a Village growing toward 24 working Villagers ends up with a spread of jobs anyway, and the count was one more box to tick without changing how anyone plays.
- **Where generated villages land:** a survey of 160 vanilla villages after one in-game day found that **18% already have 5 or more Villagers with a bed and a job and 3 or more different jobs**, and the rest don't (the survey predates dropping the jobs count, so slightly more now qualify) ([research](../../research/vanilla-village-population.md)). So roughly 4 in 5 generated villages start at level 1 and need growing, and about 1 in 5 can go straight to level 2 once a few quests are done. The numbers rose about 10% on a second day, so a long-running village is slightly more likely to qualify. Most fall short on job blocks: only about two thirds get claimed.
- **Quests are the cost, not materials.** Handing a pile of blocks to Villagers who never use them felt arbitrary. Quests already take items the Village plausibly uses (meals cooked, things crafted, goods gathered), they cover every playstyle, and the whole server feeds a level-up by playing however it likes.
- **Counting:** quests completed while the Village is at its current level count toward the next one. Rerolled quests don't count.
- **Dimensions stay gated** because quests unlock with Prosperity (see [Quests](#quests)): Nether quests appear from level 3, so level 4 needs a trip into the Nether, and End quests from level 4, so level 5 needs the End. Levels 2 and 3 need nothing beyond the overworld.
- **Rough pacing:** 5 quests is a first session, the 35 for level 5 is a few weeks of a group playing. Levels 4 and 5 were first 30 and 50 (with 8 End quests), which felt too steep. The counts are a first pass to tune once the vision sets target hours per Era.
- **Level-ups never cost Emeralds** or anything else beyond the quests.
- **A failed raid keeps the quests counted,** so trying again costs only time.

**The level-up raid.**

- **Starting it:** once a level's requirements are met, any player can start the level-up at a Steward. Nearby raiders notice the Village prospering, and a vanilla raid begins.
- **Win:** the Village reaches the next level. **Lose:** nothing breaks and nothing is lost; try again whenever you're ready.
- **Strength:** the raid for level N uses vanilla Raid Omen N−1, so level 2 uses Omen I and level 5 uses Omen IV.
- **Shorter first raids:** the raid to level 2 has at most 3 waves and the raid to level 3 at most 5, counting the bonus wave Omen II adds. Vanilla gives 3, 5 or 7 waves on Easy, Normal and Hard, plus a bonus wave above Omen I ([research](../../research/vanilla-raids.md)), so on Normal the first two would be 5 and 6. If the difficulty already gives fewer (Easy's 4 at level 3), vanilla's count stands. The cap removes waves from the end, and the bonus wave copies the new last wave, as vanilla's copies its last; every wave is otherwise vanilla's own.
- **Otherwise the raid is vanilla,** Ravagers included: the same raiders per wave, win and loss rules, and Hero of the Village. Raiders never break player blocks; Ravagers still trample crops and break leaves, as in vanilla. Friends can help. A little combat is fine: vanilla already asks some of everyone through mobs, and raids are a fun mechanic few players otherwise see.

## No building rules

**Buildings aren't checked.** A Villager counts once he has claimed a bed and a job site, as in vanilla. There are no room, roof, light or floor-space rules, no icons and no building list.

- **Why:** the rules existed to stop a box of Villagers counting toward Prosperity, but checking rooms pushes how people build, and a check of the vanilla structure files found that about half of vanilla's own workplaces would fail a 12-tile rule ([research](../../research/vanilla-village-buildings.md)). It also removes the performance cost of room searches in large villages.
- **What it gives up:** a trading hall of cells still counts toward Prosperity. What pushes against cramming is [crowding](#crowding), which costs a little on prices rather than blocking anything.

## Crowding

**Villagers dislike sleeping packed together.** It's the one nudge against trading halls, and it changes prices, never whether a Villager counts.

- **From beds, not from sleepers:** a Villager's crowding comes from the bed he has claimed: the other beds within 6 blocks horizontally and 3 vertically of it. It's worked out whenever it's needed, not at a set time of night.
- **Why not count sleepers:** the first version counted who was asleep at midnight. When players slept through the night, time skipped past midnight before some Villagers had reached their beds, and they were charged as if they had none.
- **Crowded:** more than 3 other beds nearby makes him crowded. Each extra bed raises his prices by 10%, up to +50%. Moving beds apart lowers prices straight away.
- **No bed, no rest:** a Villager with no bed counts as fully crowded (+50%). Shutting a Villager in a cell away from his bed doesn't dodge this: vanilla already makes a Villager give up a bed he hasn't been able to reach for a minute (`SetWalkTargetFromBlockMemory`), so he soon has no bed.
- **Vanilla villages never trigger it.** In the survey of 160 villages, no bed had more than 2 other beds within that box, and 98% had at most 1 ([research](../../research/vanilla-village-population.md)). A house of four with a shared bedroom is fine; a wall of beds is not.
- **Visible:** a crowded Villager grumbles now and then (angry-villager particles over his head). When someone goes to trade with him he shakes his head with vanilla's "no" sound and a burst of angry particles, and the player gets a line in chat with the surcharge and why; the trade screen shows the raised price.
- **Raises prices only.** It applies to what the Villager sells, not what he pays, so it can't create a trade loop.

## The Builder

For players who don't like building.

**On by default again from 0.2.20** (`builder.enabled` in `villages.json`). He was off from 0.2.14 because getting a building where you wanted it was hard; blueprints fixed that.

- **His job block is a new Builder's Bench** (first-pass recipe: 2 Paper over a Brick and a Crafting Table). He pulls materials **only** from the chest (or barrel) next to it.
- **The catalogue** is every vanilla village building from every biome: all 152 house templates from plains, desert, savanna, snowy and taiga villages, read from the game's own structure files (zombie variants left out). A plains Village can have a desert house. No design is locked behind a Village level.
- **Blueprints** are how you tell him what to build and where (0.2.20; reworked in 0.2.21):
  - **Craft a Blank Blueprint** from Paper and Blue Dye. It looks like blue paper; once it has a building on it, blue paper with white markings.
  - **The Builder's Bench** is laid out like a villager's trade screen and works like a stonecutter: biome tabs on top, that biome's buildings down the left, the picked one in 3D (drag to turn, materials on hover). A blueprint goes in, the drawn blueprint comes out, and taking it uses up the one that went in. The bench keeps nothing.
  - **Right-click a block with it to place the building:** its ghost appears with the door facing you, centred on the block next to the face you clicked and running away from you, its floor level with it. Right-click again to move it; shift-right-click to take the placement back. Only the holder sees a blueprint's ghost.
  - **The Builder's screen**, also like a trade screen, lists what his chest still needs down the left and has a slot in his inventory for the blueprint. A placed blueprint there is his plan: its ghost shows to everyone nearby, and the screen shows the building in 3D, where it goes, what the chest still needs and anything in the way. **Start** sets him to work and takes the placement off the blueprint, which can then come back out (he carries on). Close his screen with the blueprint still in his slot and he throws it back to you (from 0.2.24; before, it stayed with him), and a plan he hadn't started goes with it, so press Start first. If he dies or loses the job he drops it where he stands, placement and all, so another Builder can pick up where he left off (blocks already in place are skipped for free). One player at a time can have his screen open.
  - **Custom blueprints copy your own builds.** With a blank blueprint, right-click two opposite corners: any blocks, natural ones included (an earlier try selected everything connected to one click, which left out builds that use natural blocks). The box shows as an outline. **Sneak and scroll** to grow or shrink the side of the box you're facing, a block per notch, so it can reach into the air without marker blocks. Then stand facing where the door should be and shift-right-click to lock it in: it becomes "Custom Blueprint (12×8×10)". Up to 32 blocks along each side (`builder.max_blueprint_size`). Everything in the box is copied, saved with the world rather than on the item: not chest contents, item frames, armour stands or paintings. A copy costs the same materials as building it by hand.
  - **A blueprint alone in the crafting grid goes back to blank.**
- **He works at the site.** While a building is under way he walks over and stays near it when he's not resting, and builds only within 6 blocks of its edge (`builder.work_range`). At night he goes to bed as usual, and the building waits until he's back.
- **Never stuck on one block.** Anything whose items the chest lacks, or whose spot is blocked, is skipped and comes round again once he's placed the rest, so a missing material only holds up the blocks that need it. He builds bottom up, a layer at a time (0.2.25).
- **Never removes anything.** He only builds into air or replaceable blocks (grass, flowers). He won't start while something's in the way, and if something appears partway he waits and his screen says what and where. A block already in place, exactly as the design has it, is skipped for free. Stopping a job keeps what's built.
- **Cost:** the same materials as building it yourself, with no fee, shown on his screen and then as what the chest still lacks. Pairs (doors, beds, tall flowers) cost one item, double slabs two, a potted plant a pot and the plant. Blocks you can't have as items in survival cost what makes them (Dirt for Farmland and paths, a Fern for a Large Fern, Short Grass for Tall Grass, the plain block for an infested one), and ones no survival player can place (Bedrock, spawners, portals) aren't built. Crops are planted as seeds. Water is free. Chests and barrels are built empty: the templates' loot is never copied.
- **Anyone can plan, start or stop a Builder's job,** like the Village's quests. He builds one thing at a time, and tells whoever started it when he's done.
- **Later:** more designs.

## Quests

**Quests belong to the Village, not to players.**

- **No setup:** anyone can work on any quest on the board. There's no taking quests and no inviting friends.
- **Competing becomes cooperating:** two players handing in logs for the same quest are finishing the same job together.

**Rewards** have two parts, both Emeralds plus standing:

- **Pay for each contribution,** credited to whoever handed it in or made the kill. Nobody's share is limited: doing more earns more.
- **A completion bonus** when the quest finishes, split by contribution.

Rewards are never Era ores, Power, or anything on the never-sold list.

**The board.**

- **Six fresh offers,** refreshed every real hour, always covering at least 4 categories and **never more than 2 of one category.** **When a quest is finished, a new one takes its place straight away,** so a busy server never runs out. Six an hour would last a group of friends minutes. The countdown is shown on the board. No category is weighted up or down. Fishing, brewing, Trial Chambers and Bastions went unused in September because players found them boring, and quests won't push people into them.
- **Quests never expire.** Quests anyone has contributed to stay until done, as extra entries. Untouched quests rotate out at the refresh.
- **At most 6 in progress,** shown on the board ("In progress 6/6"). When it's full, nobody can start another until one finishes or is rerolled.
- **Rerolling:** any player can swap any quest on the board, offered or in progress, for a new one at a Steward, for **2 Emeralds** (first pass). The new quest takes its place. Contribution pay already given is kept; only the completion bonus is lost, and a rerolled quest doesn't count toward the level. It replaces dropping in-progress quests, which never helped with quests done in one go (most visits finish the moment someone arrives, so they were never in progress to drop). The fee keeps it a choice, not a free shuffle until the best quest shows up, and it's a small Emerald sink.
- **No invisible numbers.** The only pacing is the visible refresh, the in-progress limit and the reroll fee.
- **Recently finished quests wait their turn** (0.9.0): a Village remembers its last 8 finished kinds and offers others first, unless that would leave too little to choose from. In the playtest the same four (bones, gunpowder, beds, horses) came back again and again.

**Contributing.**

- **Gathering quests:** hand items in at a Steward. They're used up straight away and counted, and stockpiles and donations count. There are no refunds. Gathering quests never ask for ores.
- **Kill quests** count anywhere ("Kill Zombies"), or name a specific place: "Kill 15 pillagers near the outpost at X, Z." Any kill near it counts toward the quest. One outpost can't carry two quests at once, so a single clear never pays out twice. Vanilla outposts keep spawning pillagers, so these can repeat. Outposts are looked for within about 1,500 blocks of the bell (before 0.9.0 the search reached about 16,000, because vanilla counts it in placement cells, not chunks).
- **Zombie, skeleton and spider quests count anywhere** (0.9.0). They used to need kills within 64 blocks of the bell, but a lit, guarded Village hardly ever sees mobs that close, and the playtest gave up on them.
- **A night quest** (0.9.0, with [day and night](../day-and-night.md)): **Hunt monsters at night** counts any monster on the Overworld's surface at night. There's no night quest near the Village, for the same reason kills near it stopped being asked for.
- **Stat, taming and curing quests** (0.9.0) count as you do them: fish caught, blocks ridden on a horse or a Strider, any animal tamed, a Zombie Villager cured.
- **Visit quests only point at places that exist** (0.9.0). When the board rolls a visit, it looks for the nearest such structure or biome within 1,500 blocks of the bell (400 Nether blocks from the bell's spot, for Nether places), without generating chunks, and skips the quest if there's none. The quest's tooltip says roughly where ("About 700 blocks north-east of the bell"), and for Overworld places the Steward hands over a free map to it, like a Cartographer's explorer map (an Abandoned Camp Map for the camp quest). Any place of that kind still counts, not just the one found. Strongholds and the End aren't searched for. In the playtest, most visits were impossible: there was no way to know where a desert or a pyramid was. Stardew Valley's help-wanted board follows the same rule: only ask for what the player can reach.
- **Abandoned camps** (Minecraft 26.3) are a level 1 visit, and its map is a vanilla Abandoned Camp Map. Each camp's chest then holds a map to a camp in another biome, and its hidden copper chest a map to a bigger place, so one visit leads to the next.

**Remote progress counts once** (changed in 0.7.0). Breeding, visits and kills that count "anywhere" used to count for every Village with a matching quest at once, so one kill could pay out at many Villages (and players could set up Villages next to their base to multiply their pay). Now:

- **Only Villages you've visited lately:** a Village's board takes your remote progress only if you've been there in the last 7 days (within 64 blocks of its bell, or at its Steward). Any number of Villages.
- **One event, one quest:** each kill, bred animal or visit counts for the nearest of those Villages (to where it happened; other dimensions last) that has a matching quest it can take. No Village is off limits: work for any of them by being nearer, or once the nearer ones' quests are done.
- **Visits count once per trip:** entering a place counts for one Village's quest for it; another Village's quest for the same place needs another trip (leave and come back).
- Hand-ins, and kills near a Village or an outpost, are unchanged: they're already tied to one place.

**Tracking.** The quest log at the Steward lists the quests you've contributed to. Progress goes to chat ("Hazelmere: Kill Pillagers at X, Z (7 / 15)"): every hand-in, and kills, breeding and visits each quarter of the way, so chat isn't flooded. **No mid-screen text:** every Village message is a chat line.

**First-pass categories:**

- **Gathering:** blocks, logs, crops, food, mob drops.
- **Crafting and cooking:** cook a meal, craft items the Village needs, brew a potion.
- **Combat:** kill raiders near an outpost, drive off a roaming band of pillagers or mobs.
- **Exploration:** visit a structure or biome and bring something back.
- **Animals:** breed or bring animals.

There's no "finish a building" category, because it's hard to say who built something.

**Quests unlock with Prosperity.** A quest only appears once the Village could reasonably do it. Each dimension's quests start one level before the level that needs that dimension, so they help a Village get ready.

| From level | New quests |
| --- | --- |
| 1 | Overworld basics: logs, stone, crops, simple cooking, animals, mobs, keeping watch at night, fishing, taming, visiting nearby biomes and abandoned camps |
| 2 | Iron-tier crafting, overworld structures (shipwrecks, ruined portals, mineshafts), pillagers near an outpost, hunting at night, riding, curing, sherds and honeycomb |
| 3 | The Nether: brewing, Nether exploration and Nether materials, since level 4 needs them; trial chambers (keys, Breeze Rods) and ocean treasure |
| 4 | Getting to the End: Ender Pearls, Eyes of Ender, finding a stronghold |
| 5 | The End: End cities and the outer islands |

**Each level's quests match where players are by then:**

1. **Passing through:** things you could do in your first hours, or while exploring, with what's around a village: a few apples or bones, torches, bread, zombies near the Village, a nearby biome, breeding a couple of animals.
2. **Settling in:** players have done some mining and maybe started a small base and farm: crops by the stack, baking, lanterns, bookshelves, an outpost, nearby structures, farther biomes.
3. **The Nether:** getting ready for it and starting to explore it.
4. **Getting ready for the End:** Blaze Rods, Ender Pearls, Eyes of Ender, a stronghold.
5. **After the dragon:** the End's outer islands, End cities, chorus.

Lower-level quests keep appearing at higher levels, and the board still covers at least 4 categories. **They grow with the Village:** each level a Village is above a quest's own adds half the base amount again, with pay growing in proportion, so Emeralds per item stay the same and an early quest isn't trivial for a grown Village (Bring 6 Apples is 18 at level 5). Visits stay one visit. **Once Nether or End quests are unlocked (level 3), the board always has at least 1 and never more than 2 of them,** so they're always on offer without crowding out the rest. When the next level needs a dimension's quests, at least one is from that dimension, and a replacement brings one back if the board loses it, so a Village working toward level 4 or 5 is never stuck waiting for them. Every quest, with its amount and pay at each level, is on the [quest page](quests.md).

## Standing and discounts

**Standing** is each player's score with a Village.

- **Sources:**
  - quest contributions and completion bonuses,
  - winning a raid, for players who get vanilla's Hero of the Village,
  - items handed directly to the Village,
  - time spent in the Village and hostile mobs killed in and around it, under a low daily cap shown at the Steward ("Today from being here: 3/5"). Someone who hangs around for a few days and fights off a few mobs a night gains standing, while AFKing or a mob farm next to the Village is a poor way to earn it.
- **Always visible:** the Steward shows your standing broken down by source, with recent gains.
- **Buildings don't give standing.** Credit can't be fairly attributed: who hired the Builder, who supplied the materials, who built a house, or who broke and rebuilt it.
- **Fading:** standing from quests and raids is permanent. Standing from time, kills and donations fades slowly down to that floor, so lasting standing comes from deeds.

**Discount bands.** Standing moves you up visible bands, and each band makes that Village's trades cheaper for you. First pass: Newcomer 0%, Friend 10% (20 standing), Trusted 20% (60), Hero 30% (150), Champion 40% (400) and Legend 50% (1,000). The band and its discount show at the Steward and on the trade screen. Champion and Legend were added in 0.2.17 so a bigger Village sells more to the people who keep investing in it: quests pay more in bigger Villages, so they're mostly reached in level 4 and 5 Villages. A Legend with Hero of the Village V gets 16 Cobblestone for 1 Emerald as a full stack.

- **More items, not fewer Emeralds:** most trades are a stack for 1 Emerald, where 10% or even 30% of the Emeralds rounds to nothing. So on stackable trades the discount gives more items for the same Emerald, at the same price per item: 16 Cobblestone for 1 Emerald is 18 for a Friend, 20 when Trusted and 23 for a Hero. Single items (tools, armour, books) and stacks too small to grow cost fewer Emeralds instead, never below 1. Crowding works the same way in reverse (16 becomes 11 at +50%), and the two add up: a Hero at a +50% Villager pays 20% more.

- **There's no salary.** Nobody is paid for having been around, so veterans can't pull ahead on income, and there's no stored pay or daily timer.
- **Hero is reachable in a few days of play,** so a late joiner catches up on most of the discount quickly; Champion and Legend take weeks and only add the last 20%. Quests still pay without limit; only the discount tops out.
- **The only other discount is vanilla's Hero of the Village** (see [Trades](#trades)).

## Trades

**Fixed prices.** Every Villager of a profession at a given level offers the same trades at the same prices, with no exploit loops (the [Super Awesome Villagers](../../research/super-awesome-villagers.md) rules). Carried over from the datapack, where every trade's `reputation_discount` was 0:

- **No vanilla price changes from demand, gossip or curing:** demand, gossip and curing a zombie Villager don't change prices. Curing and gossip still work otherwise.
- **Hero of the Village works as in vanilla:** 30% off at level I, 6.25% more per level, on every trade, and the gifts. It was removed at first to keep prices fixed, then brought back because players know it and keeping vanilla mechanics recognisable matters more. It's earned by winning a raid and lasts 40 minutes ([research](../../research/vanilla-raids.md)). It's applied like the standing discount (more items on stack trades, fewer Emeralds on single items) and multiplies with it, so a Hero band with Hero of the Village I pays 49% of the price. On buy trades it asks for fewer goods per Emerald, exactly as vanilla does, while the Village still wants the goods that day; past the daily demand it stays a full stack.
- **Standing bands and Hero of the Village are the only discounts,** so a player's price depends on what they've done for that Village. The only other thing that moves a price is [crowding](#crowding), which only raises it.
- **No loops with the discount:** no item may be bought and sold back for a profit, directly or through a crafting recipe, at any discount. Nothing is both bought and sold, and the buy list is only farmed and hunted goods that no sold item crafts into, so this holds even for a Legend with Hero of the Village V.

**Catalogues.**

**Each level's trades match where players are by then,** the same stages as the quests. Building blocks carry no progression value, so selling them cheaply helps builders and harms no one, which is the Terraria-mod lesson ([research](../../research/terraria-npcs.md)). Gear is catch-up for whoever is behind, never ahead of the stage.

- **Level 1, passing through** (first hours, maybe an iron pick or a bucket): bulk stone, dirt, sand, logs and glass; copper tools and armour, a Shield and a Bucket; a bow, map and compass; and cooked meat and fish, since bread and steak are quests and someone passing through needs food.
- **Level 2, a first base** (full iron, a small base and farm): iron gear and chainmail; base blocks (bricks, stone bricks, mossy and polished stone, sandstones, grass and mud); every sapling, seeds and mushrooms; the first redstone; and colours. Each dye colour's concrete, stained glass and terracotta come with its dye, from level 2.
- **Level 3, the first Nether trips** (a few diamonds, starting to enchant, farms and pens): Obsidian for the portal; gold armour, which keeps piglins calm; potion ingredients; an Anvil, Grindstone and Smithing Table, because enchanting and combining books start here; Name Tags and armadillo scutes for pets; cave and farm blocks (Calcite, Dripstone, Amethyst, deepslate and tuff bricks, Moss, Azalea, Podzol, Mycelium); Packed Ice and Scaffolding. From 0.8.0 also Minecraft 26.4's new building blocks: the Mason's Calcite Pillars, Polished Calcite and Polished Calcite Bricks, and the Cartographer's Packed Ice Bricks, Chiseled Packed Ice and Snow Bricks (more in snowy Villages). Like every building block, only the full block is sold; slabs, stairs and walls are crafted.
- **Level 4, the Nether done and the End ahead** (full diamond, maybe some netherite, a beacon or two): Nether building blocks and renewable materials (Netherrack, Nether and red Nether Bricks, Basalt, Blackstone, Soul Sand and Soil, Quartz blocks, Glowstone, Crying Obsidian, Magma Blocks); **unenchanted diamond tools, weapons and armour**, and horse armour, as catch-up for whoever is behind (vanilla also sells diamond gear only at its top levels); and the End trip's kit: Ender Chests, Golden Apples, Spectral Arrows, a Respawn Anchor and Blue Ice for Nether ice roads. From 0.8.0 the Cartographer also sells 26.4's Ice Cave decorations: glowing Ice Crystals, Icicles and Brittle Ice. Also sea blocks (Sea Lanterns, Prismarine Bricks, Dark Prismarine, coral blocks, Nautilus Shells) and Dried Ghasts and harnesses for happy ghasts.
- **Level 5, late game** (netherite, Elytra, automated farms, mega projects): End Stone, End Stone Bricks, Purpur and End Rods; rare builder blocks (froglights, Sculk, Sponges, Spore Blossoms); Firework Rockets for Elytra; armour trim templates from overworld structures (coast, dune, wild, sentry, tide, vex), which are cosmetic and already copyable with Diamonds; Sniffer and Turtle Eggs, Torchflower Seeds and Pitcher Pods; End Crystals; and Sculk Sensors.
- **Gold tools and weapons aren't sold.** Nobody used them; gold armour stays for the piglins.
- **Changed in 0.2.15 and 0.2.16:** level 5 had only 6 trades at first and levels 3 to 5 felt flat, so the catalogue was reworked through these stages: about 140 trades added (252 to 387 in all), and a few moved to the stage that needs them (the Anvil from 5 to 3, Ender Chests from 5 to 4, Blue Ice from 5 to 4, cooked meat from 3 to 1, the Bucket and Shield from 2 to 1). None gives Power: no ores, combat books, End loot that pays for Power, or XP. The level-up message says how many trades it unlocked.
- **Enchanted books:** Librarians sell Convenience books only ([enchanting](../enchanting/README.md#found-books-villagers-and-curses)). Books combine for free at the anvil and aren't capped, so book prices must keep a high-level book (Efficiency V from 16 level I books) a reasonable cost, not a shortcut.
- **Never sold:** Blaze Rods, Wither Skeleton Skulls, Shulker Shells, Ancient Debris, Netherite, Elytra, Dragon's Breath, the Dragon Egg, Chorus Fruit and Flowers, combat or loot books, enchanted gear ([enchanting](../enchanting/README.md)). These pay for Power, so they stay earned.
- **Emerald uses:** if Emeralds pile up, the answer is more trades, not new costs.
- **No cap on menu length** (from 0.2.16). Menus were first capped at 25 trades after the September Cleric's 53 offers, and redstone moved to the new **Engineer** (job block: the vanilla Crafter). The cap was dropped so every stage can have what it needs; trades are still grouped by profession, and the Engineer stays.
- **The full table** is on the [trades page](trades.md), generated from the code.
- **No loops through quests:** no quest asks for an item a Villager sells, so quests (and their standing) can't be bought.

**No Market Villager.** A single menu of every trade would save walking, but splitting trades by profession keeps each menu about one thing, leads make moving Villagers easy, and walking between workplaces keeps the Village a place.

**Buy trades.**

- **Only farmed and hunted goods:** crops, meat, fish, wool, mob drops. From 0.8.0 the Cleric buys Ice Balls from 26.4's Frostbites at level 3 (8 for an Emerald, 32 a day), a use for spares beyond brewing Freezing potions. No ores, Diamonds, Netherite or boss drops, since ore-buying collapsed September's economy.
- **Daily demand, shared per Village.** Each item has a visible daily amount the Village buys at full price (for example 64 wheat), shown **on the trade itself**: pick a buy trade and the bar under the villager's title (vanilla's level bar, unused since Villagers don't level up from trading) shows what the Village has bought today, with "Wanted today: 24 more" under it and the countdown to the next day in its tooltip (0.2.19; it was a Market tab on the Steward). Past it, the price falls to a full stack for the same pay until the next day, shown with vanilla's red strikethrough on the price. **A day is one Minecraft day of play (20 minutes),** counted on the game clock so sleeping doesn't skip it. It was a real day at first, which made a day's selling feel like a long wait. Prices aren't per player, so nobody nags friends to sell while their own prices are high, and an automatic farm earns a known, limited amount.

## Biome variety

**Slight variance only.** A Village's biome can flavour its catalogue a little: a desert Village sells sand and terracotta a little cheaper, a taiga Village spruce. Every resource stays available from any single Village.

## Not in Season 1

- **Guards.** Assigning Villagers as archers, like [Colony Survival](../../research/colony-survival.md), is parked because guards are easy to turn into mob farms.
- **Ties to other systems.** Graves, travel and homes don't hang off Villagers.

## Risks

From the [design-lens](../../../.claude/skills/design-lens/SKILL.md) reviews and the grilling:

- **Several Villages multiplying income.** Not planned around for now. The playtest log will show whether anyone does it.
- **One player finishing most quests.** Accepted: everyone is paid per contribution, and finished quests are replaced straight away.
- **Farmed standing** from AFK time or mob farms. Covered by the low daily cap on time and kills, the fading of those sources, and discount bands topping out.
- **Trading halls.** With no building rules, a hall of cells counts toward Prosperity. Crowding makes a packed hall cost more to trade with; the playtest log shows how often halls happen anyway.
- **Discount loops.** Covered by fixed prices, the 50% top band, and checking the buy list against every sell trade and recipe.
- **Farms selling all day.** Covered by daily demand per item, shared per Village.
- **Carrying a high-level bell to a fresh site** moves the Village; it doesn't copy it. The old site loses its levels.
- **Snowball.** Prosperity leads to better trades, which leads to faster Prosperity. Offset by steep requirements, which are quests and raids, not Emeralds. Joining a friend's Village is the catch-up route.
- **Raids and non-fighters.** Level-ups need a vanilla raid. Accepted: friends can help, and losing costs only time.
- **Scope.** This is the largest Season 1 system. Village events in the playtest log tell its effect apart from Gear's.

## Playtest log

Events in `PlaytestLog` ([tools/playtest](../../../tools/playtest/README.md)), summarised by `tools/playtest/events.py`. A Villager taking a job is `villager_job`; trades are `village_bought` (a Villager buys from a player) and `village_sold` (a player buys from a Villager, added in 0.5.1):

- Village created, moved (bell placed elsewhere), cleared
- Steward assigned
- Charter given or used
- Villager claimed a bed or job site in a Village (to spot trading halls by density)
- Builder commissioned and finished
- level-up started, raid won or lost, level reached (with quests completed and time since the last level)
- quest contribution (category, amount, pay), quest completed (bonus split) or rerolled (fee, old and new quest)
- standing gained (with source), discount band reached
- trade made (profession, level, buy or sell, price, discount)

## Open questions

- Are the quest counts per level right, and how many hours should each level take?
- What quest tasks ship, how big are the contribution pay and completion bonuses, and how much standing does each source give?
- What are the discount band thresholds, the daily cap on time and kills, and how fast do they fade?
- Are the catalogue prices right ([trades page](trades.md))?
- Are the buy list and each item's daily demand right now demand resets every Minecraft day? Three times an hour may let farms earn more than intended.
- Where does the sky dimension fit in the level ladder (later Season)?
- Is the Builder's Bench recipe right (2 Paper over a Brick and a Crafting Table), and is 5 Gold Ingots and a Stick right for the bell? Is a block every half second the right pace?
- Are the crowding numbers right (6-block box around his bed, more than 3 other beds, +10% each, +50% cap)?
- Is 2 Emeralds the right reroll fee, and is half again per level the right growth for lower quests?
- What do the level 4 diamond gear trades cost?

## Background

- [Super Awesome Villagers](../../research/super-awesome-villagers.md): the September 2026 datapack.
- [Vanilla village buildings](../../research/vanilla-village-buildings.md): how vanilla's workplaces fared against the dropped room rule.
- [Vanilla village population](../../research/vanilla-village-population.md): Villagers, beds, jobs and bed density in 160 generated villages.
- [Currency sinks and passive income](../../research/currency-sinks-and-passive-income.md): salaries, sinks, shared prices and defence events in other games.
- [TekTopia](../../research/tektopia.md): free-style buildings, building checks, thought icons.
- [MineColonies](../../research/minecolonies.md): ready-made buildings, the request loop, and The Bottom Dweller's review.
- [Terraria NPCs](../../research/terraria-npcs.md): housing checks, shops gated by progress, block vendors.
- [Settlement systems](../../research/settlement-systems.md): Dragon Quest Builders, Valheim, Animal Crossing, Millénaire, MCA, Village Quest, vanilla villages.
- [Colony Survival](../../research/colony-survival.md): guards and threat (parked).
- [Quest boards](../../research/quest-boards.md): Bountiful, Village Quest, Stardew, Deep Rock Galactic, daily fatigue.
- [The Bottom Dweller and Matcha Flavoured](../../research/bottom-dweller-and-matcha-flavoured.md): the Asylum Seeker.
