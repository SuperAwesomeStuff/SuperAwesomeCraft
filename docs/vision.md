# Vision

## Vision statement

**Decided: Every playstyle pushes the world forward.**

Every mechanic should serve this line. When judging a feature, ask what it lets someone contribute that others will feel. Three pillars sit under it:

- **Progress is shared by building and giving.** What one player achieves helps others through things that exist in the world: an opened portal, a beacon, items handed over. There are no hidden server-wide unlocks, and nobody has to follow the group: a player who goes off alone can, and pays their own way. (The one shared requirement so far is the materials for the reset ritual.)
- **Always a next horizon.** There is no single max-gear endpoint.
- **Convenience is cheap, Power is earned.** Building never waits on combat.

Features that serve the statement only weakly, such as PvP arenas, are side content, not central systems. Background: [Game Design 101](research/game-design-101.md#the-vision-statement).

## The problem

Super Awesome Datapacks reworked Enchanting and Villager trading. They were played on a 26.3 server with six regular players in September 2026. The reworks worked as designed, but the server lasted about ten days and roughly 54 player-hours.

- **Every route ended at the same activity.** Players sold raw ore and food to Villagers for Emeralds, bought Diamond gear, enchanted it (Fortune first), then strip-mined Netherrack with an unbreakable Efficiency V pick until they had full Netherite.
- **Players left when their goals ran out.** The fastest player reached full Netherite in about 6 hours of play and left soon after. Another left the day after killing the Dragon.
- **Slower players fell behind and drifted away.** The two players who barely traded never reached the Nether.
- **Builders were pulled into the grind.** The best convenience (Unbreakable, instant mining) sat at the top of the combat ladder, so building comfortably meant climbing it.
- **Large parts of the game went unused:** fishing, brewing, Trial Chambers and Bastions.

Root causes:

1. One universal currency turned playstyles into exchange rates.
2. Each player climbed a private ladder with a fixed end.
3. Nothing gave the server shared goals.
4. Convenience was tied to power.

## Who we are designing for

The design targets **motivations**, not fixed archetypes, because every real player combines several. The motivations seen in the group:

| Motivation | What serves it |
| --- | --- |
| Being near the group | Villages worth living in or near, run together; shared events |
| Having space of their own | Travel tools that keep distant homes connected to the group |
| Huge long-term projects | Bulk materials and builder tools that make large projects possible to finish, and systems that give those projects a function |
| Growth with no cap, as long as it's useful | Village expansion, deep resource layers, large-scale scaling systems |
| Gear and power | Strongholds, encounter loot, horizontal gear choices |
| Collecting | A Collection Log with rewards for breadth |
| Exploration and challenge | Dungeons and areas that unlock in sequence; structures found by learnable rules, not luck |
| Running a village | Villages that grow with what players build, quests and defence |
| Mischief and PvP | Opt-in arenas and minigame spaces |
| Pure building | Cheap convenience and plentiful blocks; building never requires combat |

## Structure

### Eras

The game advances through a small number of **Eras**. Each Era ends at a **Stronghold**, named for the dimension it leads to: the Nether Stronghold holds the first portal to the Nether, and so on. It's a dungeon with group encounters, ending in a climax fight in an arena built into it. Clearing it gives:

- the Stronghold's portal opens: the first way into the next dimension, for the whole world (see [ADR-0003](adr/0003-world-progression-through-portals.md)),
- new materials and trades,
- the next tier of power.

Progression belongs to the world. Once a portal to a new dimension exists, anyone can walk through it and do anything there. Nothing checks whether a player personally cleared a Stronghold.

The journey: travel to the next Stronghold, fight through it, win the climax fight, and step through its portal. Inside the new dimension, gather the materials to **build new portals** back home, so nobody has to trek back to the Stronghold every time.

- **Several Strongholds per Era** exist in each world, placed by learnable rules (see Readable world generation below), so they're consistently findable.
- **Fighting a Stronghold again:** find another uncleared one, or perform a ritual at a cleared one to reset its climax fight, like respawning the Ender Dragon. Loot is per player.
- **Catch-up easing:** players who've been to a dimension bring back blocks, materials and crafting stations for others. Nothing unlocks automatically for the whole server. **Decided:** a Village sells a dimension's building blocks once it reaches that dimension's Prosperity level, which needs that dimension's quests, so catch-up trades come from something players did at one Village.

**Decided: one Era per dimension.** Overworld → Nether → a new sky dimension (Aether-like) → End. Each dimension has its own ores, tool tier, Heart upgrades and Stronghold. The End is rebuilt as a real dungeon with a climax fight, not just the Dragon.

**Idea: Heart upgrades.** Like Terraria's Life Crystals, players raise their max health with items found while exploring each dimension, not only by clearing its Stronghold. Later encounters can hit harder while feeling about as hard. Healing probably needs to scale with max health, because vanilla regenerates at a fixed rate.

**Decided: Era-gated blocks.** Each Era's new ores, dungeon walls and structure blocks need that Era's tools to mine, like Terraria's pickaxe power. This never applies to vanilla building blocks or to anything players place, because mining speed is Convenience.

### Convenience and Power

| Convenience (cheap, early, no combat needed) | Power (earned through Eras) |
| --- | --- |
| Mining speed, Silk Touch, builder tools, storage, mobility, reach, bulk block access | Damage, protection, survivability, Heart upgrades, encounter-specific gear |

Gear tiers should offer horizontal choices with distinct abilities, not one best set.

### Gear

The Season 1 parts marked Decided are designed and in the test builds; the numbers get settled by the playtest. Everything else here is preliminary.

- **Decided: no XP.** Experience, the XP bar and XP orbs are removed. Nothing costs levels. Mobs still carry their hidden XP value so Sculk Catalysts spread exactly as in vanilla (technical parity). The anvil keeps renaming and combining enchanted books, both free, and moves enchantments from an item to a new one of the same kind so enchanting early is never wasted; combining enchantments moves to the new enchanting.
- **Decided: durability that's never a big deal.** Gear keeps vanilla durability but never breaks: at 0 it stops working until repaired. Repair is free in the crafting grid, the item plus its own material, 50% per item. Unbreaking stays as an enchantment; Mending is gone. Repairs are a gentle, steady use for materials, and no investment is ever lost. Background: [durability research](research/durability.md).
- **Decided: enchanting with slots.** Built on four problems from the September 2026 playtest: gear maxed out within hours, everyone ended up with the same gear, enchanting could be bought with Emeralds, and XP is gone as a cost. The Enchanting Table is a Book, 2 Lapis and 4 Amethyst Blocks, so it starts early, and all enchanting happens there. Each item has a few **slots** set by its material (iron 2, diamond 3, Netherite 4), and every enchantment uses one at any level. Three one-off upgrades (Diamond and Gold Blocks, a Wither Skeleton Skull, Shulker Shells) add a slot each. Each enchantment has one material, as Tinkers' Construct prices its modifiers, and each level costs more of it; levels IV and V also need Blaze Rods, except Efficiency. Villagers never sell Era ores or the materials that pay for Power, combat or loot books, or enchanted gear; a dimension's building blocks unlock at the matching Village level, and unenchanted diamond gear at level 4. Enchantments can be removed to free the slot, losing the materials, or moved for free at the anvil to an unenchanted item of the same kind in a better material. Damage enchantments can be mixed on one weapon and Protections on one armour piece, each in its own slot; exclusivity stays only where effects contradict (Silk Touch and Fortune, for example). About a dozen new enchantments, drawn from Tinkers' Construct and other mods, each doing something no vanilla enchantment does; where one does the same thing as a vanilla enchantment it keeps the vanilla name (Breach on swords, for example). Details: [Season 1 enchanting](season-1/enchanting/README.md). Background: [Tinkers' Construct](research/tinkers-construct.md).
- **Decided: getting home and to friends with a potion.** The Potion of Teleportation (Awkward Potion and an Ender Pearl) replaces /home, /spawn and /tp: look at a friend's floating head and drink to go to them (same dimension), or look straight down and drink to go to your respawn point. Details: [Season 1 teleportation](season-1/teleportation/README.md).
- **Decided: beacons that keep growing.** Still late game, with the Nether Star. Every block in the pyramid gives power by material (copper and iron 1 up to Netherite 32), pyramids count up to 6 layers, and players spend the power on any beneficial potion effect except Water Breathing, plus Haste, 100 per effect or level with no caps; what's left is range. Resistance multiplies instead of adding, so it never reaches immunity. Details: [Season 1 beacons](season-1/beacons/README.md).
- **Removed for now: tool levelling** (Familiarity, Techniques, Codex, Mastery). Background if it comes back: [tool levelling](research/tool-levelling.md), [skills systems](research/skills-systems.md).
- **Open: where raw stats come from** (speed, damage, protection). Slotted **Augments**, like Ascendant Arcana's Relics, were the plan, but a creative playtest of Ascendant Arcana made them look like a second system doing enchanting's job with different materials, and their recipes can't be found without a recipe viewer. Options:
  1. Stat enchantments stay, with fixed recipes like any other (the Season 1 draft assumes this).
  2. Stats come from each Era's tool tier, and enchanting covers only behaviour.
  3. A stat upgrade stays, but it is discoverable in-game: in the vanilla recipe book, with tooltips that explain it.

### Villages and Raids

Details: [Season 1 Villages](season-1/villages/README.md).

**Decided:**

- **Villages extend vanilla villages.** Players found as many as they like, alone or together, and anyone can use any Village.
- **The bell carries the Village.** The first Steward to claim a bell marks it as that Village's bell, and the Village's record (levels, standing, quests) belongs to it. Breaking and re-placing the bell moves the Village. A marked bell can't be destroyed as an item; the only way to delete a Village is to clear its bell in the crafting grid with a piece of Paper.
- **The Steward is the interface** (quests, level-ups, stats). The bell keeps its vanilla behaviour.
- **Prosperity has five levels,** matching vanilla's Villager levels. Each needs Villagers with a bed and a job and a number of completed quests, then a vanilla raid to win (shorter for the first two levels). Levels 1 to 3 are overworld only; level 4 is the Nether level and level 5 the End level, each needing that dimension's quests and unlocking its building blocks. About 1 in 5 generated villages can reach level 2 straight away. Quests for a dimension appear one level before it's needed.
- **No building rules:** a Villager counts once he has claimed a bed and a job site, as in vanilla. **Crowding** (more than 3 others sleeping close by) raises a Villager's prices instead. Bells are craftable. A Builder Villager builds any vanilla village building from the chest by his bench.
- **Emeralds come from shared Village quests,** paid per contribution plus a completion bonus. Buy trades take only farmed and hunted goods, up to a visible daily demand per Village. There's no salary: **standing** earns visible discount bands on that Village's trades, the only thing besides vanilla's Hero of the Village that lowers prices.
- **Villages need no upkeep.** Villagers never take items players haven't handed them, and everything is available from one Village.
- **Vanilla raids are unchanged.** A Raid never destroys player blocks.

### Adventuring

Exploration should be painless but not free. Vanilla's adventuring problems are real (no movement step between horse and Elytra, harsh death, early inventory clutter, unreadable structure placement), but fixes come from progression and items, not from changing base physics. Background: [The Bottom Dweller on adventuring](research/bottom-dweller-and-matcha-flavoured.md).

- **Player movement stays vanilla.** No higher jump; no automatic step-up.
- **Nights can't be slept through,** and daytime is 50% longer to make up for it ([Season 1 day and night](season-1/day-and-night.md)). Surface danger is part of exploring; the night has its own Village quests.
- **Mounts** change as little as possible: every horse, donkey and mule has a higher floor (faster than sprinting, a 3-block jump) under the vanilla ceiling, breeding is a little quicker and cheaper, your horse's top speed shows while you ride, and ridden mounts pass through leaves. Step-up height stays vanilla. Details: [Season 1 getting around](season-1/getting-around/README.md).
- **Minecarts:** normal carts use the experimental minecart physics, with a high speed limit. A copper **classic minecart** keeps the old physics for technical builds. Powered rails are made with copper. Background: [minecarts and rails](research/minecarts-and-rails.md).
- **Grapple** on fishing rods was built and dropped (December 2026): every version made climbing trivial. What we tried: [Season 1 getting around](season-1/getting-around/README.md#grapple-dropped).
- **A movement step between horse and Elytra,** such as a glider, is dropped for now (December 2026).
- **Nether highways stay** as legitimate creative problem-solving.
- **Death:** items go into a grave that never despawns. Mid-game tools that locate a grave from far away, reclaim it remotely, or teleport you back to it are on hold (December 2026) until the playtest shows they're needed.
- **Inventory:** backpacks expand your inventory as progression, and quick-dump and sort are standard. Shulker boxes stay in the End, but every Shulker drops two shells (earlier Shulker boxes were dropped in December 2026).
- **Readable world generation:** the world stays infinite and random. There's no fixed starting region. Important structures are placed by biome rules players can learn by playing, not by hidden grid algorithms (the way Ancient Cities appear under mountains). Structures carry environmental storytelling, such as a ruined castle marking the Stronghold beneath it.
- **Per-player loot:** generated loot containers (chests, End Ship Elytra, vaults) are rolled separately for each player, so arriving second never means arriving to nothing. Built into the mod from 0.8.0: [Season 1 per-player loot](season-1/loot/README.md).

### Economy

There is no single currency everything converts into. Each playstyle earns rewards that are useful in their own right instead of an exchange rate that can be optimized. Buyer-side income has limits. Farms are welcome but never required.

**Decided:** Emeralds stay as the Village currency, but they're earned mostly from Village quests rather than by selling resources, and Villagers never buy ores, so playstyles don't become exchange rates. Villager trades stay supplemental: a way to get what a player would rather not gather, never the only sensible route.

## Seasons

The game is built one Season at a time (see Constraints). Only the next Season is designed in detail.

- **Season 0 (no playtest):** a Fabric client-and-server mod skeleton, a one-click modpack (Modrinth pack), a dev server on the home server PC, and the playtest scripts pointed at it. Targets the latest Minecraft version Fabric supports when work starts.
- **Season 1, Gear:** no XP, durability that never breaks gear, and slot enchanting that starts early. It also brings in everything on the [playtest wishlist](season-1/playtest-wishlist.md): a beacon rework, getting around (minecarts, horses), graves, survival ways to get home, to spawn and to friends, and brewing. It also brings in Villages: Prosperity, the Steward, quests and standing discounts, Builders and level-up raids. Everything else stays vanilla. The question: when enchanting is a long climb with real choices that runs through every Era, do people keep playing past where they quit last time? The mod logs what players do with each system so the playtest can tell them apart.
- **Later, in some order:** the first Stronghold and the Nether Era, bigger Raids, the sky dimension, the rebuilt End.

## Constraints

- Players install the mod as a **modpack** on both client and server. See [ADR-0001](adr/0001-fabric-client-and-server-mod.md).
- Balance for 5 to 10 players of varying skill on one shared world.
- Avoid first-come finite resources that the first player can claim. Generated loot is per player.
- **Technical parity:** how vanilla mechanics behave (physics, redstone timing, mob AI, spawning, item movement) stays exactly vanilla. It doesn't protect whether a resource exists: XP farms stop mattering because XP is gone, and dispensers using shears never run out. When we want different behavior, we add a separate variant instead of changing the original.
- **Seasons:** the game is built one Season at a time. Each centres on one part of vanilla and gets a short playtest that answers one question; anything not built yet stays vanilla.

## Open questions

- What is the setting or theme that gives Eras a reason to exist?
- How many Eras, and what does each one unlock?
- What does each Stronghold look like as a dungeon, and how is the climax arena protected?
- How do quests and buy trades balance as Emerald sources, and where does the sky dimension fit in the Village level ladder?
- What are the target hours played for each Era?
- Where do raw stats come from: Augments, enchantments, or tool tiers?
- How much health do Heart upgrades give per dimension, and how does healing scale?
