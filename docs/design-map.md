# Design map

A rough map of the whole design, so ideas have somewhere to live before they're decided. Each area lists what's **Decided**, what we're **Leaning** toward, loose **Ideas**, and **Open** questions. Ideas here aren't commitments; promote them when the Season that needs them gets designed.

Season 1 ships everything in the [playtest wishlist](season-1/playtest-wishlist.md) alongside Gear; those systems are designed and built, and each area below links to its design. Details for decided items live in [vision.md](vision.md), terms in [GLOSSARY.md](../GLOSSARY.md), and big decisions in [adr/](adr/).

```
SuperAwesomeCraft
├── How we build it ── Seasons, Fabric client+server mod, modpack
├── Progression ────── Eras = dimensions, Strongholds, portals
│   ├── Overworld → Nether → Sky dimension → End
│   ├── Strongholds (dungeons, climax fights, rituals)
│   └── Catch-up easing (trades, carrying stuff back)
├── Gear ───────────── Convenience vs Power
│   ├── No XP, durability that never breaks gear
│   ├── Enchanting (slots, starts early)
│   ├── Raw stats (Augments? enchantments? tool tiers?)
│   └── Heart upgrades
├── World ──────────── readable generation, per-player loot, Era-gated blocks
├── Getting around ─── mounts, minecarts, graves
├── Villages ───────── Steward, Prosperity, quests, Raids, economy
└── Social ─────────── Collection Log, PvP and minigames
```

## Vision statement

- **Decided:** "Every playstyle pushes the world forward." Pillars: progress is shared by building and giving (no hidden server-wide unlocks); always a next horizon; Convenience is cheap, Power is earned. See [vision.md](vision.md#vision-statement).

## How we build it

- **Decided:** build in Seasons with vanilla as the placeholder for anything not built yet. Fabric mod on client and server ([ADR-0001](adr/0001-fabric-client-and-server-mod.md)), shipped as a one-click modpack.
- **Leaning:** Season 0 is setup (mod skeleton, modpack, dev server, playtest scripts).
- **Decided:** Season 1 is Gear plus the [playtest wishlist](season-1/playtest-wishlist.md): beacons, Villages (trading, Prosperity, quests, Builders), getting around, graves, home/spawn/friends without commands and brewing. Earlier Shulkers were dropped (December 2026).
- **Decided:** the mod keeps a playtest log of what players do (enchanting, repairs, deaths, gear snapshots), and each new system adds its own events. See [tools/playtest](../tools/playtest/README.md).
- **Open:** order of the Seasons after Gear. Target hours of play per Era.

## Progression

- **Decided:**
  - One Era per dimension: Overworld → Nether → a new sky dimension → End.
  - Each Era ends at a Stronghold whose climax fight opens the first portal to the next dimension. Later portals are built from that dimension's materials.
  - Progression belongs to the world: once a portal exists, anyone can use it ([ADR-0003](adr/0003-world-progression-through-portals.md)).
  - Several Strongholds of each kind per world; re-fight by finding another or by a ritual.
  - Catch-up easing comes from players carrying things back, not automatic server-wide unlocks.
- **Ideas:**
  - Each Stronghold sits in the dimension before the one it leads to (Nether Stronghold in the Overworld, and so on).
  - The vanilla Overworld Stronghold becomes the Nether Stronghold. Its portal room becomes the climax arena, and something replaces Eyes of Ender for finding it.
  - Built portals need a frame material from their destination, so obsidian frames don't open the Nether. Vanilla Ruined Portals become decoration or hints. Portal linking stays vanilla.
  - Each player's first clear of a kind of Stronghold gives a guaranteed unique reward; re-fights give per-player loot.
  - The End is rebuilt as a real Stronghold-style finale rather than just the Dragon.
  - **Power dip and regrowth** (after Terraria's Hardmode). Each new dimension starts much harder than the last, so top gear from the previous Era feels weak again. Players regain strength through Heart upgrades found by exploring and the new Era's gear, rather than only by rushing the next tier. Unlike Hardmode, already-cleared dimensions don't get harder, so builders' homes stay safe.
  - **Coming back stronger.** Older dimensions stay as dangerous as they were, so going back shows how far you've grown. Revisits are worth making: some resources in older dimensions can only be mined or used with a later Era's tools, like Terraria's Chlorophyte.
  - **The dip comes from new mobs, not buffed vanilla ones.** Making the Nether harder with new mobs or variants, or with a player-side effect that fades as you adapt (for example, through that dimension's Heart upgrades), keeps vanilla mob stats and the farms that depend on them intact.
  - **Arena in the destination.** A Stronghold's portal works before the climax fight, one-way into a fixed arena in the next dimension. It's hard to leave without winning, like the End's platform. The win opens the arena into the dimension. Remote grave recovery (see Getting around) gives players a paid alternative to a corpse run into the arena, so it needs to arrive before the first arena does. Remote recovery is on hold, so this idea would bring it back. This would answer how the arena is protected from cheese. It conflicts with the current plan of an arena built into the Stronghold.
  - **Harder summoned versions** of climax fights for skilled groups, added in a later Season. Rewards are challenge, trophies and cosmetics rather than Power, so they don't widen the gap between players.
- **Open:**
  - What's the theme? Why do the Eras exist?
  - What is the sky dimension like?
  - What does the re-fight ritual cost?
  - What locates a Stronghold?
  - How is a climax arena protected from cheese?

## Gear

The Season 1 gear (no XP, durability, enchanting) is Decided and built; the numbers wait on the playtest. Everything else in Gear is preliminary.

- **Decided:**
  - Convenience is cheap and early; Power is earned through Eras.
  - No XP. Mobs keep their hidden XP value for Sculk Catalysts. The anvil renames, combines enchanted books and moves enchantments to a new item of the same kind, all free.
  - Durability stays but gear never breaks; repair in the crafting grid with its own material, 50% per item, or with a plain spare of the same tool (keeps the enchantments). Broken gear sounds and looks broken. Unbreaking stays, Mending is gone.
  - Shields block projectiles and explosions in full, melee only half unless parried. See [Season 1 shields](season-1/shields.md).
  - Enchanting with slots, starting early (Table: Book, 2 Lapis, 4 Amethyst Blocks). Slot count from material, one slot per enchantment at any level, three one-off slot upgrades. Each enchantment has one material that costs more each level (16, then 16 more per level); levels IV and V also need Blaze Rods, except Efficiency. Damage enchantments mix on one weapon and Protections on one armour piece, each in its own slot. About a dozen new enchantments (Excavating, Felling, Reach, Magnetism, Smelting, Harvesting, Step Assist, Beheading, Bane of Illagers, Frost Aspect, Rebounding, Bulwark), each doing something no vanilla one does; Breach also goes on swords, axes and spears. See [Season 1 enchanting](season-1/enchanting/README.md).
- **Ideas:**
  - Every system can be learned in-game without a wiki or recipe viewer (recipe book, tooltips). Ascendant Arcana's Relics fail this.
  - Stat enchantments (Efficiency, Sharpness, Protection, Power) become Augments. Behavior enchantments (Silk Touch, Fortune, Looting, Feather Falling and so on) stay and use the enchanting materials.
  - From the retired [library design](season-1/enchanting/retired/library.md), in case shared progress needs a boost later:
    - **Library tab:** a chest-like tab in the table showing every Chiseled Bookshelf nearby.
    - **Chipping in:** a table holds a half-paid recipe that anyone can add materials to.
    - **Spares:** duplicate books make something cheaper.
    - **Biome recipes:** some enchantments need a material from one biome (Packed Ice, Prismarine, Soul Soil), so recipes send people exploring. Minecraft 26.4's **Ice Caves** (a cave biome under cold biomes, with Ice Crystals, Icicles, Brittle Ice and Frostbites) could be one of those places.
  - **Endless Convenience scaling:** Convenience enchantments (Efficiency VI and up) keep going with steeply rising costs and shrinking gains, for players who love growth with no cap. Power stays capped.
  - More enchantments from the [candidate list](research/enchantment-candidates.md) once the playtest shows what gets used: Exchanging (swap blocks in place), Vein Mining (reuses Felling), Night Vision on helmets, Cleaving on axes, Bane of Enders for the End Era, Grounding Shot for the sky Era.
  - Vanilla enchantments on more items, under their own names: Looting and Quick Charge on bows, Multishot on bows, Infinity on crossbows, Thorns on shields.
  - Parked: tool levelling (Familiarity, Techniques, Codex, Mastery). Background: [tool levelling](research/tool-levelling.md).
  - Builder's wand and explorer tools.
  - Heart upgrades found while exploring each dimension, like Terraria's Life Crystals. Healing scales with max health.
  - **Parallel materials:** each Era has two or three gear materials, each with its own armor, tools or weapons and a distinct situational bonus rather than bigger numbers. No set is locked behind an activity a player might dislike, and sets aren't built around a playstyle. Instead they give variety within one: a fighter might swap between sets for different fights, a miner for different jobs. Since gear never breaks, owning several sets is itself a goal. This could also answer the raw-stats question: stats come from the material.
- **Open:**
  - Where do raw stats come from? Augments felt like a redundant second system in an Ascendant Arcana playtest. Alternatives: stat enchantments, or stats from each Era's tool tier. See [vision.md](vision.md#gear).
  - How much health does each Heart upgrade give?

## World

- **Decided:**
  - The world stays infinite and random, with no fixed start region.
  - Structures are placed by learnable biome rules and carry environmental storytelling.
  - Generated loot is per player: loot chests, barrels, shulker boxes, chest minecarts and End City Elytra. The modpack used [Lootr](https://modrinth.com/mod/lootr) (MIT) for this from 0.5.2; from 0.8.0 (Minecraft 26.4) it's built into the mod, and Lootr worlds convert. See [Season 1 per-player loot](season-1/loot/README.md).
  - Each Era's new ores, dungeon walls and structure blocks need that Era's tools. Vanilla building blocks and anything players place never get harder.
- **Open:** which vanilla structures stay, change or go.

## Getting around

- **Decided:**
  - Player movement stays vanilla.
  - Mounts change little: a higher stat floor for horses, donkeys and mules under the vanilla ceiling, quicker and cheaper breeding, a speed readout while riding, and ridden mounts pass through leaves. See [Season 1 getting around](season-1/getting-around/README.md).
  - The locator bar shows each player's face instead of a coloured dot (0.5.2).
  - The Potion of Teleportation does what /home, /spawn and /tp did: look at a friend's head to go to them, or straight down to go home. See [Season 1 teleportation](season-1/teleportation/README.md).
  - Small tweaks built in from the group's usual data packs: see [Season 1 tweaks](season-1/tweaks.md).
  - Sleep doesn't skip the night, and daytime is 50% longer (15 minutes; night stays 10). See [Season 1 day and night](season-1/day-and-night.md).
  - A saddled horse nobody rides stays put; foals centre on the better parent.
  - Armored Elytra: combine an Elytra and a chestplate at the anvil, split at the grindstone; each half keeps its own wear, repair material and enchantments (0.5.2). See [Season 1 getting around](season-1/getting-around/README.md#armored-elytra).
  - Normal minecarts use the experimental minecart physics; a copper classic minecart keeps the old physics. Powered rails are made from copper.
  - Graves never despawn. Remote recovery is on hold (December 2026). Season 1 graves work like the Vanilla Tweaks Graves datapack the group already uses (sneak-right-click restores your slots, owner only, never despawns, void and lava deaths leave it floating at the bottom of the world or on top of the lava), and look like Simple Corpse: your body in your skin, posed by how you died and visible from 128 blocks. Coordinates go in chat. Built in 0.3.0; see [Season 1 graves](season-1/graves/README.md).
  - Backpacks. (Earlier Shulker boxes were dropped in December 2026; Shulkers drop two shells instead.)
  - Nether highways stay.
- **Ideas:**
  - Golden food (glistering melon, golden carrot, golden apple) trains a horse's stats a little, up to a cap, not inherited by foals. Parked until the playtest shows whether horses get used.
  - Grapple on fishing rods. Built and dropped (0.4.0 to 0.4.3, removed in 0.4.4): every version, from a burst pull to a slow rope you swing on, made climbing trivial, worst under the Nether's roof. Could come back for arenas or minigames where free movement is the point, or as a placed rope ladder that costs blocks. What we tried is in [Season 1 getting around](season-1/getting-around/README.md#grapple-dropped).
  - A glider-like step between horse and Elytra. Dropped for now (December 2026); options in [gliders and grapples](research/gliders-and-grapples.md).
  - A death compass to find your grave, and a paid item that brings the grave's items to you (safe for arenas, unlike teleporting to it). **On hold** until the playtest shows plain graves aren't enough; options in [Season 1 graves](season-1/graves/README.md#on-hold). Background: [graves and corpses](research/graves-and-corpses.md).
- **Open:**
  - Recall or teleport items?

## Beacons and brewing

- **Decided:**
  - Identical potions stack to 16; brewing is otherwise vanilla. See [Season 1 brewing](season-1/brewing/README.md).
  - Beacons are late game and scale without limit: pyramid blocks give power, spent at 100 a step on effects and levels, with the rest as range. Resistance multiplies. No payment item. See [Season 1 beacons](season-1/beacons/README.md).

## Villages

Design: [Season 1 Villages](season-1/villages/README.md). Settled in a design grilling and a design-lens review, November 2026.

- **Decided:**
  - Villages ship in Season 1 and extend vanilla villages. Any number, run alone or together, and anyone can use any Village. No upkeep, and Villagers never take items players haven't handed them. Everything is available from one Village.
  - The bell carries the Village: the first Steward to claim a bell marks it, and the record belongs to the bell. Moving the bell moves the Village. A marked bell can't be destroyed as an item; clearing it in the crafting grid with Paper is the only way to delete a Village. A Village's members are the claimed beds and job sites linked to its bell within 32 blocks; the nearest marked bell wins, and Villages never merge.
  - The Steward (bell job, several allowed) is the interface for quests, level-ups and stats.
  - Five Prosperity levels matching vanilla's Villager levels. Requirements are Villagers with a bed and a job and completed quests (5, 15, 25, 35; never Emeralds or materials), then a vanilla raid at Raid Omen N−1, capped at 3 waves for level 2 and 5 for level 3. Losing keeps the quests counted. Levels 1 to 3 are overworld only, level 4 needs 6 Nether quests, level 5 6 End quests; first-pass numbers are in the design. Level 2 (5 Villagers) is met by at least 18% of generated villages.
  - No building rules: a Villager counts once he has claimed a bed and a job site. Crowding: a Villager whose bed has more than 3 other beds within 6 blocks, or who has no bed, has higher prices (+10% each, up to +50%); discounts and crowding change a stack's item count. Bells are craftable (5 Gold Ingots and a Stick).
  - Builder Villager with a Builder's Bench: any vanilla village building, from the chest by his bench, built block by block with a preview, no fee. No design is locked behind a level. Blueprints pick the building (at the bench) and the spot (a right-click), and copy players' own builds; he works at the site.
  - Quests belong to the Village: no setup, pay per contribution plus a completion bonus, six fresh offers each real hour and a new one whenever a quest finishes, at most 6 in progress, never expire, and any quest can be rerolled for a small Emerald fee (only the bonus is lost), no weighting. Kill quests name an outpost; gathering quests never ask for ores. Quests unlock with Prosperity, matched to where players are (passing through, settling in, the Nether, getting ready for the End, after the dragon), each dimension's one level before it's needed; lower quests grow with the Village; each refresh offers at least one quest from the newest set.
  - Standing from quests, raids, items handed over, and capped time and kills. Its sources are always visible. Buildings don't count. Quest and raid standing is permanent; the rest fades to that floor. No salary: standing earns discount bands (first pass 0, 10, 20, 30, 40, 50%; the last two take weeks) on that Village's trades.
  - Fixed prices: demand, gossip and curing don't move prices; standing bands and vanilla's Hero of the Village are the only discounts and crowding the only surcharge. Unenchanted diamond gear at level 4.
  - Buy trades: farmed and hunted goods only, up to a visible daily demand per item, shared per Village.
  - Catalogues grouped by profession and matched to each level's stage (passing through, first base, first Nether trips, End prep, late game), with no cap on menu length. More Emerald uses come from more trades, not new costs. No Market Villager.
  - The Wandering Trader gives 4 free Charters per visit (adult, unemployed Villager). Leads work on Villagers.
  - Vanilla raids and Ravagers unchanged. No guards in Season 1.
- **Ideas:**
  - More building designs for the Builder.
  - Guards (parked: mob-farm risk).
- **Open:**
  - Quest counts per level and hours per level, quest tasks and rewards, standing amounts, caps and band thresholds.
  - Trade catalogues per profession and level, new Villager types, the buy list and its daily demand.
  - Where the sky dimension fits in the level ladder.
  - The Builder's Bench recipe (first pass: 2 Paper over a Brick and a Crafting Table), the bell recipe (first pass: 5 Gold Ingots and a Stick), the crowding numbers, and level 4 diamond gear prices.

## Social

- **Ideas:**
  - A Collection Log with rewards for breadth.
  - Opt-in PvP arenas and minigame spaces.
- **Open:** how do PvP spaces work without bothering people who don't want them?
