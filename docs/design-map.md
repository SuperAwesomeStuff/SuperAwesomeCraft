# Design map

Everything we haven't built yet. Built systems are in [season-1/](season-1/README.md), the rules are in the [vision](vision.md), and rejected designs are in [dropped.md](dropped.md).

- **Decided:** agreed, waiting for its Season.
- **Leaning:** the current direction, open to pushback.
- **Idea:** not a commitment. New ideas start here. Only the user promotes one, usually when the Season that needs it is designed. Don't build on an Idea.
- **On hold:** waiting for the playtest to show it's needed.
- **Open:** a question nobody has answered.

## Seasons after Season 1

The rest of the Nether Era, bigger raids, the sky dimension and the rebuilt End come later.

- **Open:** their order, and the target hours of play for each Era.

## Eras and Strongholds

**Decided:**

- **One Era per dimension:** Overworld, Nether, a new sky dimension, End. Each has its own ores, tool tier and Stronghold.
- **A Stronghold ends each Era.** It's a dungeon named for where it leads, so the Nether Stronghold holds the first portal to the Nether. Winning its climax fight, in a place the game picked, opens that dimension. Fights follow [the Dragon's rules](vision.md#rules).
- **Progression belongs to the world.** Once a portal exists, anyone can use it and do anything on the other side. Nothing checks whether a player cleared a Stronghold, because a check would stop someone whose friends say "come with us". Fast players may open a dimension before others are ready, and we accept that.
- **Later portals need something** from the new dimension, so nobody treks back to the Stronghold.
- **Catch-up comes from players** carrying materials, blocks and crafting stations back. The portal is the only world-level unlock. A Village sells a dimension's building blocks once its players level it up with that dimension's quests.
- **Several Strongholds of each kind per world.** To fight again, perform a ritual. Finding another isn't enough where they share one arena, as the Nether's do. Loot is per player.
- **Era-gated blocks.** Each Era's new ores need that Era's tools, which anyone can craft once the dimension is open. Vanilla building blocks and anything players place never get harder. Netherrack is [the one exception](#the-nether).
- **The End becomes a real dungeon** with a climax fight.
- **The Nether Stronghold is a new structure.** Vanilla's Stronghold [isn't replaced](dropped.md#progression-and-platform). It has [its own page](season-1/nether-stronghold.md).

Research: [what vanilla offers](research/vanilla-dungeon-mechanics.md), [dungeon mods and servers](research/minecraft-dungeons-and-bosses.md), [co-op fights in other games](research/coop-dungeon-fights.md) and [much harder regions in other games](research/harder-regions-in-games.md).

**Ideas:**

- **Placement.** Each Stronghold sits in the dimension before the one it leads to.
- **First clears** give each player a guaranteed unique reward.
- **Power dip and regrowth,** after Terraria's Hardmode. Each dimension starts much harder than the last, and players regain strength by exploring it. Cleared dimensions never get harder, so homes stay safe.
- **The dip comes from how hard a dimension's mobs hit players,** not from their health or behaviour, so farms keep working. [The Nether](#the-nether) has the numbers.
- **Reasons to go back.** Some resources in older dimensions need a later Era's tools.
- **Harder summoned versions** of climax fights that pay in trophies and cosmetics.
- **An item from the sky dimension in the Eye of Ender's recipe,** once that dimension exists. Until then Blaze Rods lead to the End, as in vanilla.

**On hold:**

- **Heart upgrades.** Items found while exploring a dimension would raise your max health, like Terraria's Life Crystals, and healing would scale with them. We want to see how far the game gets without them.

**Open:**

- What is the theme of the later Eras?
- What is the sky dimension like, and where does it fit in the Village level ladder?
- What do the later Strongholds look like, and what locates them?

### The Nether Stronghold

[It's built](season-1/nether-stronghold.md), on both sides of the portal. This is what's left.

**Ideas:**

- **The fort faces inward.** Bars, arrow slits and bolts all point at the portal.
- **More zombified piglins nearer the portal,** some still behind bars.
- **Ruined Portals** are ones the builders broke on purpose.
- **The harder, summoned fight is against the Hollow One:** the same necromancer with almost nothing left but bones, and souls burning in his ribs. `hollow()` in `tools/necromancer/looks.py` has his model and texture, but he isn't in the game.

**Open:**

- What is a second Nether Stronghold worth, once the fight is won?

### The Nether

What the dimension itself offers. Research: [vanilla's reasons to go and Nether mods](research/nether-overhauls.md).

**Decided** (December 2026; numbers are a first pass, calculated from the 26.4.1 code for Normal difficulty):

- **Terrain generation stays vanilla.** Only the [arena](season-1/nether-stronghold.md#the-arena) at 0, 0 changes it.
- **Overworld ores in large veins.** The choice is safe mining at home or a bigger payout in danger. Each ore drops what it does at home, and the vein is the bonus. Double drops would reward tunnelling just as much, and Fortune would multiply them. Veins show on walls and ceilings, so exploring finds them.
- **Each biome favours different ores.** No Emeralds, which come mostly from Village quests.

  | Biome | Favours |
  | --- | --- |
  | Basalt deltas | Diamonds, so players in iron have a reason to risk it. Vanilla already gives the deltas twice the quartz and gold of the other biomes |
  | Crimson forest | Iron and Redstone |
  | Warped forest | Copper and Lapis |
  | Soul sand valley | Coal |
  | Nether wastes | Extra gold |

- **The Nether's mobs hit players harder,** about 1.5 times. Their health and what they do to other mobs stay vanilla, so farms work the same. A Piglin's sword then kills in 3 hits instead of 5 in iron, and in 6 instead of 9 in diamond. Hard already multiplies damage by 1.5, so there it's 2 hits instead of 3 in iron, and 3 instead of 6 in diamond.
- **The necromancer's piglins and zombified piglins hit harder too,** like all the others. His own attacks stay as they are.
- **Netherite armour gets 1 more armour point a piece,** 24 in all. The target is that Netherite against the harder hits feels like diamond does in vanilla. In vanilla it takes only about 6% less from that sword than diamond. With the bonus it takes 2.4 damage against diamond's 3.8, close to what diamond takes in vanilla. The points over 20 show on top of the armour bar in another colour. The bonus counts everywhere, not only in the Nether.
- **Gold armour is a trade-off:** calm Piglins, for more damage from everything else.
- **Netherrack is as hard as stone,** so tunnelling stops being the best way to find Netherite. An Efficiency V diamond pick goes from 20 blocks a second to about 3, and Haste II brings it back to 20. Its blast resistance stays vanilla, so blasting pays: one buried TNT clears about 255 blocks, against 25 of stone.
- **A Nether furnace** from crimson wood. It smelts anything 1.5 times as fast as a furnace, and coal does 12 items instead of 8. A smoker or blast furnace is still faster at its own job.
- **Blue Ice waters farmland within 2 blocks,** so farms work where water can't be placed. Vanilla water reaches 4.

**On hold:**

- **A frozen biome,** like 26.4's Ice Caves but grander. It waits until we decide to change terrain generation.

**Open:**

- Is the necromancer's fight still fair once his horde hits harder?
- Should Ancient Debris generate in visible veins on walls and lava shores instead? Tunnelling would then find almost none, so netherrack could stay soft, but TNT would stop being a way to find it.
- How big and how common are the ore veins? This waits for measurements from generated chunks.

## Gear

- **Leaning:** gear tiers offer sideways choices with distinct abilities, not one best set.
- **Open: where raw stats come from** (speed, damage, protection). Season 1 keeps stat enchantments with fixed recipes. The alternatives are each Era's tool tier, or an upgrade found in the vanilla recipe book. See [gear systems](research/gear-systems-in-games.md).

**Ideas:**

- **Parallel materials.** Each Era has two or three gear materials with a situational bonus instead of bigger numbers. They give variety within a playstyle, and none is locked behind an activity a player might dislike. This could also answer the raw-stats question.
- **Durability from the recipe.** Each material is worth a fixed amount of durability, and an item gets that amount for every piece in its recipe. Repairing with one piece gives the same amount back, so a full repair costs what the item did: 3 Diamonds for a pickaxe, 2 for a sword. It would replace [Season 1's durability rules](season-1/enchanting/README.md#durability), which keep vanilla's values and repair 50% per item.
  - Tools and armour need separate values. Vanilla's average is about 780 per Diamond for tools and 76 for armour.
  - At 780 a tool costs the same Diamonds per block as today. Pickaxes and axes last 50% longer, and shovels and spears half as long.
  - At 76 armour costs three times as much to repair as today, and boots last 29% less than vanilla. At 110 no piece lasts less than vanilla, and repairs cost about twice today's.
  - **Open:** which armour value, and whether halving the shovel hurts builders.
- **Endless Convenience levels.** Efficiency VI and up, with steep costs and shrinking gains. Power stays capped.
- **More enchantments** from the [candidate list](research/enchantment-candidates.md) once the playtest shows what gets used.
- **Vanilla enchantments on more items:** Looting, Quick Charge and Multishot on bows, Infinity on crossbows, Thorns on shields.
- **Biome recipes.** Some enchantments need a material from one biome, such as 26.4's Ice Caves, so recipes send people exploring.
- **Shared enchanting,** in case shared progress needs a boost: a half-paid recipe on the table that anyone can add to, a view of every bookshelf near the table, or duplicate books making something cheaper.
- **Every system can be learned in the game,** through the recipe book and tooltips, without a wiki or recipe viewer.
- **On hold: shields that block too much.** In the first solo playtest a shield blocked more damage than the player took. Two reworks were [dropped](dropped.md#everything-else), so shields are vanilla for now. Before trying again, measure blocked melee damage separately: the two statistics compared then [don't measure the same thing](research/shields.md#what-the-statistics-measure).
- **Builder's wand and explorer tools.**
- **Tool levelling** is parked. See [tool levelling](research/tool-levelling.md) and [skills systems](research/skills-systems.md).

## World

- **Decided:** the world stays infinite and random, with no fixed start region. Important structures follow biome rules players can learn, the way Ancient Cities sit under mountains, and tell a story, such as a ruined castle above a Stronghold.
- **Open:** which vanilla structures stay, change or go.

## Storage and travel

- **Decided:** quick-dump and sort buttons. Nether highways stay.
- **Idea: backpacks** that grow as you progress. There are no plans to build them.
- **Decided: a crate,** made from warped wood and a chest. It keeps its contents when broken, like a Shulker box, but has 9 slots and can't go inside another crate or a Shulker box. It fills the gap between a Bundle, which holds one stack, and a Shulker box, which holds 27.
- **On hold: finding or fetching a grave from afar.** Options are a compass on respawn, an item or home-built block that brings your things to you, friends carrying the body home, a Village service that fetches it for Emeralds, or teleporting to it. It costs items. See [graves and corpses](research/graves-and-corpses.md).
- **Idea: training a horse.** Golden food raises its stats a little, up to a cap that foals don't inherit. It waits to see whether horses get used.
- **On hold: a glider-like step** between horse and Elytra (December 2026), to see first whether horses and fast minecarts cover the gap. See [gliders and grapples](research/gliders-and-grapples.md).
- **Idea: Grapple for arenas or minigames,** or a placed rope ladder that costs blocks. See [why it was dropped](dropped.md#grapple).

## Villages

- **Decided:** bigger raids in a later Season.
- **Ideas:** more designs for the Builder. Guards are parked because they turn into mob farms easily ([Colony Survival](research/colony-survival.md)).

## Social

- **Idea: a Collection Log.** A per-player record of items, creatures and places found, with rewards for breadth.
- **Idea: opt-in PvP arenas and minigame spaces.**
- **Open:** how PvP spaces work without bothering people who don't want them.
