# Season 1 Villages

**Status: Decided.** The rules below were settled in a design grilling and design-lens reviews in November 2026. Anything marked **Idea** or **Open** isn't decided yet. The numbers are a first pass to tune in the playtest. This grew out of the Villager trading rework on the [playtest wishlist](../playtest-wishlist.md) and brings the vision's Settlements (now Villages) forward from a later Season.

**Built (mod 0.2.0):** craftable bells; the Steward (one per bell, taken by an unemployed adult within 16 blocks); marking a bell and starting a Village; moving a Village with its bell; membership and the Prosperity counts; the marked bell item (immune to fire, lava, cactus and explosions, never despawns, comes back from the void); clearing a Village with Paper; and the Steward's screen showing the next level's checklist. **0.2.1:** Villagers trade at their Village's level (level 1 with no Village), with every level's trades up to it; their own vanilla level stays as it was, so vanilla's job rules still apply, and the trade screen shows the Village's level with no XP bar. No trading XP levels. Fixed prices: demand, gossip, curing and Hero of the Village (its discount; the effect and gifts stay) don't move them. The catalogues are still vanilla's, picked at random per level, until the trades page is drafted. **0.2.2:** quests: the board (6 fresh offers each real hour covering at least 4 categories, unlocking with Prosperity, a guaranteed Nether or End quest when the next level needs them), hand-ins at the Steward, kill quests near the Village, an outpost or anywhere, breeding quests, visit quests (structures and biomes, each player once), at most 6 in progress, dropping a quest, pay as you contribute plus a completion bonus split by contribution (owed to offline players until their next Steward visit), quest standing recorded, and quests counting toward the next level. Exploration quests are visits (standing inside the structure or biome) and animal quests count breeding. The first-pass quest list is in `QuestTemplates.java`. **0.2.3:** level-ups: the Steward's Start the level-up button once every requirement is met, a vanilla raid centred on the Village at Raid Omen N−1, the level rising when it's won (quest counts reset, the board refreshes with the new level's quests, and each Hero of the Village gets raid standing of 10 × the new level), and nothing lost when it's lost or stopped. **0.2.4:** standing and discount bands: quest standing (the Emeralds earned from quests) and raid standing are permanent; being within 64 blocks of the bell (a point per 10 minutes) and killing hostile mobs near it give up to 5 a day, fading by 1 a day since the last gain; bands Newcomer 0%, Friend 10% (20), Trusted 20% (60) and Hero 30% (150), applied only to what Villagers sell for Emeralds; the Steward's You tab shows the total, band, next band and every source. Items handed over count through quest hand-ins; there's no separate donation yet. **0.2.5:** crowding (checked at midnight, see [Crowding](#crowding)), with angry-villager particles over crowded Villagers and a message when you trade; Villager Charters (the Wandering Trader hands one over when right-clicked, 4 per visit; using one on the ground spawns an adult, unemployed Villager); leads on Villagers. **0.2.6:** the fixed catalogues for every profession ([trades page](trades.md)), unlocked level by level, with slight biome variety; buy trades for farmed and hunted goods with a daily demand shared by the Village (a real day), shown on the Steward's Market tab; the Engineer, a new Villager type for redstone whose job block is the Crafter. Quests that asked for something a Villager now sells were swapped (logs, Cobblestone, Barrels, Sand, Glowstone Dust, Soul Sand, Crimson and Warped Stems, Purpur), so quests and their standing can't be bought. **0.2.7:** retired quests already on a board are dropped (contributors keep what they were paid). Bells now always drop when broken, explosions included, so a marked bell is never lost to a creeper. **0.2.8:** the Builder (see [The Builder](#the-builder)), with the Builder's Bench, all 152 vanilla village buildings and a particle preview. **0.2.9:** the plan's ghost, plans turned so the door faces you, a new look for the Steward, and the Steward's tabs moved left so notices in the corner can't cover them. **0.2.10:** fix: the Steward's and Builder's screens ignored every click, because Minecraft 26.3 numbers the left mouse button 1, not 0; the real-input test now uses the game's own constant. **0.2.11:** the Litematica-style ghost, the 3D preview on the Builder's screen, and both screens restyled to match vanilla containers and the enchanting screen. Code: `com.superawesomestuff.craft.village`. Every part of this page is now built.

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

- **The bell is his job block.** Any unemployed Villager can claim a bell and become a Steward. A Village can have several, and each stays near his bell.
- **The bell keeps its vanilla behaviour:** ringing, gathering Villagers and showing raiders.
- **He's easy to spot:** a blue robe and brimmed hat trimmed with gold, and a gold chain of office.
- **The Steward is only an interface.** If he dies or loses his job, the Village and its record carry on through the bell.

**Talk to a Steward to:**

- see and contribute to quests, abandon one, and open your quest log,
- see what the next level needs and how close the Village is, and start the level-up,
- see Village stats: Villagers, jobs, and your standing by source and discount band.

The name leaves "chief" free for players who want to roleplay as the Village's leader.

## Getting Villagers

- **Villager Charters.** The Wandering Trader gives **4 free Charters per visit**, handing one over each time a player right-clicks him (a trade can't cost nothing). Each spawns an adult, unemployed Villager. Free, because a player with no Village has no way to earn Emeralds yet. This follows Matcha Flavoured's Asylum Seeker, which is 4 per visit for 1 Obol, with spawn odds of 7 adults in 9 ([research](../../research/bottom-dweller-and-matcha-flavoured.md)). Ours are always adult, so nobody waits for a child to grow up. Wandering Trader spawning stays vanilla.
- **Leads work on Villagers,** so moving the ones you have is easy.

## Prosperity

**Five levels, matching vanilla's five Villager levels** (Novice to Master). Every Villager in the Village has the Village's level, so there's no per-Villager trading XP, and trades use vanilla's level slots, which are hardcoded ([Super Awesome Villagers](../../research/super-awesome-villagers.md#implementation-notes-for-a-fabric-mod-on-263)).

- **A new Village starts at level 1** with its trades working. The Bottom Dweller's complaint about MineColonies was Villagers standing idle until something was unlocked ([research](../../research/minecolonies.md)).
- **Levels 1 to 3 are overworld only.** Level 4 is the Nether level and level 5 the End level: each needs that dimension's quests and unlocks its building blocks (see [Trades](#trades)). *Open:* where the sky dimension fits, for a later Season.

**First-pass requirements:**

| Level | Villagers with a bed and a job | Different jobs | Quests completed | Of which from the newest set | Raid |
| --- | ---: | ---: | ---: | --- | --- |
| 1 | starting level | | | | |
| 2 | 5 | 3 | 5 | | Omen I |
| 3 | 10 | 5 | 15 | | Omen II |
| 4 | 16 | 8 | 30 | 6 Nether quests | Omen III |
| 5 | 24 | 11 | 50 | 8 End quests | Omen IV |

- **"Villagers with a bed and a job"** means vanilla's own claims: a Villager who has claimed a bed and a job site. Nothing else is checked.
- **Where generated villages land:** a survey of 160 vanilla villages after one in-game day found that **18% already have 5 or more Villagers with a bed and a job and 3 or more different jobs**, and the rest don't ([research](../../research/vanilla-village-population.md)). So roughly 4 in 5 generated villages start at level 1 and need growing, and about 1 in 5 can go straight to level 2 once a few quests are done. The numbers rose about 10% on a second day, so a long-running village is slightly more likely to qualify. Most fall short on job blocks: only about two thirds get claimed.
- **Quests are the cost, not materials.** Handing a pile of blocks to Villagers who never use them felt arbitrary. Quests already take items the Village plausibly uses (meals cooked, things crafted, goods gathered), they cover every playstyle, and the whole server feeds a level-up by playing however it likes.
- **Counting:** quests completed while the Village is at its current level count toward the next one. Abandoned quests don't count.
- **Dimensions stay gated** because quests unlock with Prosperity (see [Quests](#quests)): Nether quests appear from level 3, so level 4 needs a trip into the Nether, and End quests from level 4, so level 5 needs the End. Levels 2 and 3 need nothing beyond the overworld.
- **Rough pacing:** 5 quests is a first session, 50 is several weeks of a group playing. The counts are a first pass to tune once the vision sets target hours per Era.
- **Different jobs** count the new Villager types too (see [Trades](#trades)), so 11 different jobs at level 5 is reachable.
- **Level-ups never cost Emeralds** or anything else beyond the quests.
- **A failed raid keeps the quests counted,** so trying again costs only time.

**The level-up raid.**

- **Starting it:** once a level's requirements are met, any player can start the level-up at a Steward. Nearby raiders notice the Village prospering, and a vanilla raid begins.
- **Win:** the Village reaches the next level. **Lose:** nothing breaks and nothing is lost; try again whenever you're ready.
- **Strength:** the raid for level N uses vanilla Raid Omen N−1, so level 2 uses Omen I and level 5 uses Omen IV.
- **The raid is entirely vanilla,** Ravagers included: the same waves, win and loss rules, and Hero of the Village. Raiders never break player blocks; Ravagers still trample crops and break leaves, as in vanilla. Friends can help. A little combat is fine: vanilla already asks some of everyone through mobs, and raids are a fun mechanic few players otherwise see.

## No building rules

**Buildings aren't checked.** A Villager counts once he has claimed a bed and a job site, as in vanilla. There are no room, roof, light or floor-space rules, no icons and no building list.

- **Why:** the rules existed to stop a box of Villagers counting toward Prosperity, but checking rooms pushes how people build, and a check of the vanilla structure files found that about half of vanilla's own workplaces would fail a 12-tile rule ([research](../../research/vanilla-village-buildings.md)). It also removes the performance cost of room searches in large villages.
- **What it gives up:** a trading hall of cells still counts toward Prosperity. What pushes against cramming is [crowding](#crowding), which costs a little on prices rather than blocking anything.

## Crowding

**Villagers dislike sleeping packed together.** It's the one nudge against trading halls, and it changes prices, never whether a Villager counts.

- **The check:** once a night, at midnight, each Villager counts the other Villagers asleep within 6 blocks horizontally and 3 vertically. Midnight rather than waking up, because Villagers wake one by one: the last to wake would find nobody still asleep. One check per Villager per night keeps it cheap.
- **Crowded:** more than 3 others nearby makes him crowded until the next night. Each extra sleeper raises his prices by 10%, up to +50%.
- **No sleep, no rest:** a Villager who isn't asleep at midnight counts as fully crowded (+50%), whether he has no bed or can't reach it. Otherwise a Villager shut in a 1×1 cell with his job site, his bed out of reach, would dodge the check. Nights with a raid on the Village don't count.
- **Vanilla villages never trigger it.** In the survey of 160 villages, no bed had more than 2 other beds within that box, and 98% had at most 1 ([research](../../research/vanilla-village-population.md)). A house of four with a shared bedroom is fine; a wall of beds is not.
- **Visible:** a crowded Villager grumbles (angry-villager particles over his head), and trading with him shows a message with the surcharge; the trade screen shows the raised price.
- **Raises prices only.** It applies to what the Villager sells, not what he pays, so it can't create a trade loop.

## The Builder

For players who don't like building.

- **His job block is a new Builder's Bench** (first-pass recipe: 2 Paper over a Brick and a Crafting Table). He pulls materials **only** from the chest (or barrel) next to it.
- **The catalogue** is every vanilla village building from every biome: all 152 house templates from plains, desert, savanna, snowy and taiga villages, read from the game's own structure files (zombie variants left out). A plains Village can have a desert house. No design is locked behind a Village level.
- **How he builds:** right-click him, pick a building, and press *Plan it in front of me*. The plan sits 2 blocks ahead of you, floor level with your feet, turned so its door faces you; turn it or move it up and down from his screen. His screen shows each building in 3D first (drag to turn it). While a plan waits to start, players within 96 blocks see its **ghost**, drawn like a Litematica schematic ([research](../../research/litematica-rendering.md)): every block at half opacity with a sky-blue film and edges where nothing's built yet, a red film where something else is in the way, orange where the right block faces the wrong way, nothing where it's already right, and a yellow box around the building. Each client checks the world every frame, so it updates as blocks are placed. The ghost goes when he starts. Put the materials in his chest and press *Build*; he places a block every half second, bottom up, solid blocks first and then the things that hang on them (torches, doors, ladders). He works while he's within 48 blocks of the building and isn't asleep.
- **Never removes anything.** He only builds into air or replaceable blocks (grass, flowers). He won't start while something's in the way, and if something appears partway he waits and his screen says what and where. A block already in place, exactly as the design has it, is skipped for free. Stopping a job keeps what's built.
- **Cost:** the same materials as building it yourself, with no fee, shown on his screen and then as what the chest still lacks. Pairs (doors, beds, tall flowers) cost one item, double slabs two, a potted plant a pot and the plant. Blocks you can't pick up in survival cost what you'd use instead (Farmland, paths and Grass Blocks cost Dirt). Crops are planted as seeds. Water is free. Chests and barrels are built empty: the templates' loot is never copied.
- **Anyone can plan, start or stop a Builder's job,** like the Village's quests. He builds one thing at a time, and tells whoever started it when he's done.
- **Later:** more designs, and copying a player's own building so he can build copies.

## Quests

**Quests belong to the Village, not to players.**

- **No setup:** anyone can work on any quest on the board. There's no taking quests and no inviting friends.
- **Competing becomes cooperating:** two players handing in logs for the same quest are finishing the same job together.

**Rewards** have two parts, both Emeralds plus standing:

- **Pay for each contribution,** credited to whoever handed it in or made the kill. Nobody's share is limited: doing more earns more.
- **A completion bonus** when the quest finishes, split by contribution.

Rewards are never Era ores, Power, or anything on the never-sold list.

**The board.**

- **Six fresh offers,** refreshed every real hour, always covering at least 4 categories. The countdown is shown on the board. No category is weighted up or down. Fishing, brewing, Trial Chambers and Bastions went unused in September because players found them boring, and quests won't push people into them.
- **Quests never expire.** Quests anyone has contributed to stay until done, as extra entries. Untouched quests rotate out at the refresh.
- **At most 6 in progress,** shown on the board ("In progress 6/6"). When it's full, nobody can start another until one finishes or is abandoned.
- **Abandoning:** any player can abandon an in-progress quest at a Steward. Its contribution pay has already been paid, so nobody's work is wasted; only the completion bonus is lost. This frees a slot when a quest is stuck, for example one that needs a biome nobody has found, and the worst a griefer can do with it is end a quest early.
- **No invisible numbers.** The only pacing is the visible refresh and the in-progress limit.

**Contributing.**

- **Gathering quests:** hand items in at a Steward. They're used up straight away and counted, and stockpiles and donations count. There are no refunds. Gathering quests never ask for ores.
- **Kill quests** name a specific place: "Kill 15 pillagers near the outpost at X, Z." Any kill near it counts toward the quest. One outpost can't carry two quests at once, so a single clear never pays out twice. Vanilla outposts keep spawning pillagers, so these can repeat.

**Tracking.** The quest log at the Steward lists the quests you've contributed to. Away from a Steward, progress shows on the action bar ("Pillagers 7/15").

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
| 1 | Overworld basics: logs, stone, crops, simple cooking, animals, mobs near the Village, visiting nearby biomes |
| 2 | Iron-tier crafting, overworld structures (shipwrecks, ruined portals, mineshafts), pillagers near an outpost |
| 3 | The Nether: brewing, Nether exploration and Nether materials, since level 4 needs them |
| 4 | Getting to the End: Ender Pearls, Eyes of Ender, finding a stronghold |
| 5 | The End: End cities and the outer islands |

Lower-level quests keep appearing at higher levels, and the board still covers at least 4 categories. **Each refresh offers at least one quest from the Village's newest set,** so a Village working toward level 4 or 5 is never stuck waiting for Nether or End quests to come up.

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

**Discount bands.** Standing moves you up visible bands, and each band makes that Village's trades cheaper for you. First pass: Newcomer 0%, Friend 10%, Trusted 20%, Hero 30%. The band and its discount show at the Steward and on the trade screen.

- **There's no salary.** Nobody is paid for having been around, so veterans can't pull ahead on income, and there's no stored pay or daily timer.
- **The top band is reachable in a few days of play,** so a late joiner catches up quickly. Quests still pay without limit; only the discount tops out.
- **The discount is the only thing that lowers prices** (see [Trades](#trades)).

## Trades

**Fixed prices.** Every Villager of a profession at a given level offers the same trades at the same prices, with no exploit loops (the [Super Awesome Villagers](../../research/super-awesome-villagers.md) rules). Carried over from the datapack, where every trade's `reputation_discount` was 0:

- **No vanilla price changes:** demand, gossip, curing a zombie Villager and Hero of the Village don't change prices. Curing and gossip still work otherwise.
- **Hero of the Village** keeps its effect and its gifts; only its discount is removed. The datapack had to clear the effect to remove the discount, and a mod doesn't.
- **Standing bands are the only discount,** so a player's price depends only on what they've done for that Village. The only other thing that moves a price is [crowding](#crowding), which only raises it.
- **No loops with the discount:** at the top band's 30%, no item may be bought and sold back for a profit, directly or through a crafting recipe. The buy list being only farmed and hunted goods keeps this easy to check.

**Catalogues.**

- **Level 1:** basic bulk blocks (stone types, dirt, logs, sand, glass) and basic tools.
- **Each level after** adds fancier and rarer blocks, the remaining gear and the Cartographer's maps. Building blocks carry no progression value, so selling them cheaply helps builders and harms no one, which is the Terraria-mod lesson ([research](../../research/terraria-npcs.md)).
- **Level 4 (Nether):** Nether building blocks and renewable materials, such as Netherrack, Nether Bricks, Basalt, Blackstone, Quartz, Glowstone and Soul Sand. **Unenchanted diamond tools, weapons and armour** also appear, from the Armorer, Weaponsmith and Toolsmith. By then the Village has been to the Nether, so it's catch-up for whoever is behind, not a shortcut. Vanilla also sells diamond gear only at its top levels.
- **Level 5 (End):** End Stone, End Stone Bricks and Purpur.
- **Enchanted books:** Librarians sell Convenience books only ([enchanting](../enchanting/README.md#found-books-villagers-and-curses)). Books combine for free at the anvil and aren't capped, so book prices must keep a high-level book (Efficiency V from 16 level I books) a reasonable cost, not a shortcut.
- **Never sold:** Blaze Rods, Wither Skeleton Skulls, Shulker Shells, Ancient Debris, Netherite, Elytra, Dragon's Breath, the Dragon Egg, Chorus Fruit and Flowers, combat or loot books, enchanted gear ([enchanting](../enchanting/README.md)). These pay for Power, so they stay earned.
- **Emerald uses:** if Emeralds pile up, the answer is more trades, not new costs.
- **Shorter menus:** professions with long catalogues are split into new Villager types, at most 25 trades per menu. The Cleric keeps brewing and mob drops; redstone goes to the new **Engineer**, whose job block is the vanilla Crafter.
- **The full table** is on the [trades page](trades.md), generated from the code.
- **No loops through quests:** no quest asks for an item a Villager sells, so quests (and their standing) can't be bought.

**No Market Villager.** A single menu of every trade would save walking, but the short menus already fix "too long to use", leads make moving Villagers easy, and walking between workplaces keeps the Village a place.

**Buy trades.**

- **Only farmed and hunted goods:** crops, meat, fish, wool, mob drops. No ores, Diamonds, Netherite or boss drops, since ore-buying collapsed September's economy.
- **Daily demand, shared per Village.** Each item has a visible daily amount the Village buys at full price (for example 64 wheat), shown on the Steward's Market tab. Past it, the price falls to a full stack for the same pay until the next real day. Prices aren't per player, so nobody nags friends to sell while their own prices are high, and an automatic farm earns a known, limited amount.

## Biome variety

**Slight variance only.** A Village's biome can flavour its catalogue a little: a desert Village sells sand and terracotta a little cheaper, a taiga Village spruce. Every resource stays available from any single Village.

## Not in Season 1

- **Guards.** Assigning Villagers as archers, like [Colony Survival](../../research/colony-survival.md), is parked because guards are easy to turn into mob farms.
- **Ties to other systems.** Graves, travel and homes don't hang off Villagers.

## Risks

From the [design-lens](../../../.claude/skills/design-lens/SKILL.md) reviews and the grilling:

- **Several Villages multiplying income.** Not planned around for now. The playtest log will show whether anyone does it.
- **One player finishing most quests.** Accepted: everyone is paid per contribution, and the board refreshes hourly.
- **Farmed standing** from AFK time or mob farms. Covered by the low daily cap on time and kills, the fading of those sources, and discount bands topping out.
- **Trading halls.** With no building rules, a hall of cells counts toward Prosperity. Crowding makes a packed hall cost more to trade with; the playtest log shows how often halls happen anyway.
- **Discount loops.** Covered by fixed prices, the 30% top band, and checking the buy list against every sell trade and recipe.
- **Farms selling all day.** Covered by daily demand per item, shared per Village.
- **Carrying a high-level bell to a fresh site** moves the Village; it doesn't copy it. The old site loses its levels.
- **Snowball.** Prosperity leads to better trades, which leads to faster Prosperity. Offset by steep requirements, which are quests and raids, not Emeralds. Joining a friend's Village is the catch-up route.
- **Raids and non-fighters.** Level-ups need a vanilla raid. Accepted: friends can help, and losing costs only time.
- **Scope.** This is the largest Season 1 system. Village events in the playtest log tell its effect apart from Gear's.

## Playtest log

Events to add to `PlaytestLog` ([tools/playtest](../../../tools/playtest/README.md)):

- Village created, moved (bell placed elsewhere), cleared
- Steward assigned
- Charter given or used
- Villager claimed a bed or job site in a Village (to spot trading halls by density), crowding check result
- Builder commissioned and finished
- level-up started, raid won or lost, level reached (with quests completed and time since the last level)
- quest contribution (category, amount, pay), quest completed (bonus split) or abandoned
- standing gained (with source), discount band reached
- trade made (profession, level, buy or sell, price, discount)

## Open questions

- Are the quest counts per level right, and how many hours should each level take?
- What quest tasks ship, how big are the contribution pay and completion bonuses, and how much standing does each source give?
- What are the discount band thresholds, the daily cap on time and kills, and how fast do they fade?
- Are the catalogue prices right ([trades page](trades.md))?
- Are the buy list and each item's daily demand right? (Demand resets each real day, which limits farms more than an in-game day.)
- Where does the sky dimension fit in the level ladder (later Season)?
- Is the Builder's Bench recipe right (2 Paper over a Brick and a Crafting Table), and is 5 Gold Ingots and a Stick right for the bell? Is a block every half second the right pace?
- Are the crowding numbers right (6-block box, more than 3 others, +10% each, +50% cap)?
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
