# Design map

Everything we haven't built yet. Built systems are in [season-1/](season-1/README.md), the rules are in the [vision](vision.md), and rejected designs are in [dropped.md](dropped.md).

- **Decided:** agreed, waiting for its Season.
- **Leaning:** the current direction, open to pushback.
- **Idea:** not a commitment. New ideas start here. Only the user promotes one, usually when the Season that needs it is designed. Don't build on an Idea.
- **On hold:** waiting for the playtest to show it's needed.
- **Open:** a question nobody has answered.

## Seasons after Season 1

The rest of the Nether Era, bigger raids, the sky dimension and the rebuilt End come later.

- **Decided: the first Nether Stronghold is next.** Its design starts before Season 1's group playtest, because there is no group to test with yet. Season 1's numbers and predictions stay as they are until then.
- **Open:** their order, and the target hours of play for each Era.

## Eras and Strongholds

**Decided:**

- **One Era per dimension:** Overworld, Nether, a new sky dimension, End. Each has its own ores, tool tier and Stronghold.
- **A Stronghold ends each Era.** It's a dungeon named for where it leads, so the Nether Stronghold holds the first portal to the Nether. Winning its climax fight, in a place the game picked, opens that dimension. Fights follow [the Dragon's rules](vision.md#rules).
- **Progression belongs to the world.** Once a portal exists, anyone can use it and do anything on the other side. Nothing checks whether a player cleared a Stronghold, because a check would stop someone whose friends say "come with us". Fast players may open a dimension before others are ready, and we accept that.
- **Later portals need something** from the new dimension, so nobody treks back to the Stronghold.
- **Catch-up comes from players** carrying materials, blocks and crafting stations back. The portal is the only world-level unlock. A Village sells a dimension's building blocks once its players level it up with that dimension's quests.
- **Several Strongholds of each kind per world.** To fight again, find an uncleared one or perform a ritual at a cleared one. Loot is per player.
- **Era-gated blocks.** Each Era's new ores need that Era's tools, which anyone can craft once the dimension is open. Vanilla building blocks and anything players place never get harder.
- **The End becomes a real dungeon** with a climax fight.
- **The Nether Stronghold is a new structure.** Vanilla's Stronghold [isn't replaced](dropped.md#progression-and-platform). See [its own section](#the-nether-stronghold).

Research: [what vanilla offers](research/vanilla-dungeon-mechanics.md), [dungeon mods and servers](research/minecraft-dungeons-and-bosses.md) and [co-op fights in other games](research/coop-dungeon-fights.md).

**Ideas:**

- **Placement.** Each Stronghold sits in the dimension before the one it leads to.
- **First clears** give each player a guaranteed unique reward.
- **Heart upgrades.** Items found while exploring a dimension raise your max health, like Terraria's Life Crystals. Healing scales with them, because vanilla regenerates at a fixed rate.
- **Power dip and regrowth,** after Terraria's Hardmode. Each dimension starts much harder than the last, and players regain strength by exploring it. Cleared dimensions never get harder, so homes stay safe.
- **The dip comes from new mobs or a fading player-side effect,** not from buffed vanilla mobs, so farms keep working.
- **Reasons to go back.** Some resources in older dimensions need a later Era's tools.
- **Harder summoned versions** of climax fights that pay in trophies and cosmetics.

**Open:**

- What is the theme of the later Eras?
- What is the sky dimension like, and where does it fit in the Village level ladder?
- What do the later Strongholds look like, and what locates them?
- What does the re-fight ritual cost?
- How much health does a Heart upgrade give?

### The Nether Stronghold

**Started:** new worlds generate the Overworld side: the warnings on the surface, about 29 rooms on four floors, the passages between them and the portal room. The portal's frame is there but empty, so it leads nowhere. There's no Eye, arena, fight or lighter yet. The code is in `mod/src/main/java/com/superawesomestuff/craft/stronghold/`. In a new world, `/locate structure superawesomecraft:nether_stronghold` finds one.

What it's like:

- **Three bursts of black spikes stand round the way in.** Each fans out from one point, with spikes up to 30 blocks long.
- **Each floor has its own blocks and hallways,** so you can tell where you are. Every floor also has plain stone passages with arches and niches.

| Floor | Materials | Its own hallways |
| --- | --- | --- |
| 1, the defences | Stone and deepslate bricks | A firing step behind slits, and half walls to weave round |
| 2, the quarters | Stone bricks, spruce and dark oak | A pitched timber roof, and a vault |
| 3, the works | Tuff and deepslate bricks | A mine tunnel, and a water channel between two paths |
| 4, the breach | As the first, but overgrown | A split in the rock with a path laid through it |

- **Hallways are short,** 25 blocks at most before a corner, crossing or room, and many have a few steps in them.
- **Two rooms in each fort span two floors:** a stairwell, a hall with a gallery, or a hall whose upper floor fell in. Each only joins one floor to the next.
- **Caves break through the walls and ceilings,** as in vanilla's Stronghold. Piers and beams stay standing, floors lose only a patch here and there, and the way between doors always holds. Chains, bars and anything else that hangs or stands on what fell goes with it.
- **Stone pillars hold up what hangs in a cave,** three blocks thick, down to the cave floor. There are none under a drop of more than 48 blocks. The fort is stone underneath, also where its floors are wood.
- **The way in is a spiral stair under the slab.** It starts at a landing and ends on a raised platform in the first room.
- **It's dark.** Most of the floor is dark enough for monsters. The light left is at things worth seeing, such as the portal, the face in the first hall and lava. A lamp still burns here and there.
- **Rooms aren't flat.** They have platforms, sunken floors, banks and steps that fit what the room was for.
- **Chests hold what the room was for:** food in the kitchen, books in the library, worn weapons in the armoury, grave goods in the crypt. The tables are in `loot_table/chests/nether_stronghold/`, one for each kind of room.
- **The whole bottom floor is overgrown,** and the ground round the portal is burnt like a Ruined Portal's.
- **Grass grows over the slab** and right up to it.

`python -I tools/prism.py --gallery` makes a flat world with every hallway and room in rows, to give feedback on.

**Decided:**

- **The climax fight is on the Nether side,** in one arena at 0, 0, the way the Dragon's is in the End. Every Nether Stronghold's portal leads there.
- **The portal is already lit** when players reach it.
- **Crying obsidian portals are a kind of their own.** Every one leads to the crying obsidian portal in the arena. Each arrival rebuilds that portal and clears the space round it, as the End's platform is rebuilt. Ordinary portals keep all of vanilla's rules and never link to a crying obsidian one.
- **The Overworld side marks the portal.** It's there to be found and explored, and the challenge is on the other side.
- **Soul fire is the builders' weapon.** Vanilla piglins already keep 8 blocks away from it, and nothing that dies near it can be raised. So lighting the ruin decides how big the undead army is, and it's a job for anyone who'd rather not fight. The ruin has dead braziers of Soul Sand that an ordinary flint and steel relights, and the soul lanterns round the fort's portal can be taken along.
- **They're the piglin horde, led by the piglin necromancer.**
- **Nothing is unbreakable.** Digging straight to the portal, or cheesing the fight, is fine.
- **A soul flint and steel lights ordinary obsidian portals.** It burns blue, and making it takes something only the Nether has. An ordinary flint and steel no longer opens one.

**Leaning:**

- **The builders.** One lost civilisation built vanilla's Stronghold and this one, after the community's [ancient builders](research/builders-and-warnings.md) theory. This was a fort to stop what came through from the Nether. They lost, sealed it and left.
- **A warning, not an invitation.** The outside is hostile architecture, after real designs for [marking nuclear waste](research/builders-and-warnings.md#marking-nuclear-waste).
- **It gets worse towards the centre.** The outer barriers are planned and well built. Further in they're thrown together, because the builders were sealing it as they ran. Nether growth thickens the same way, and the portal room is completely overgrown.
- **A few zombified piglins still wander the fort,** left over from the first invasion.
- **They come in rings,** like vanilla's Strongholds. There is only one near spawn, 0 to 500 blocks from 0, 0, because players need it first and more would feel common. The next ring is 2,000 to 3,500 blocks out. It overlaps vanilla's first ring (about 1,300 to 2,800) a little, which is fine.
- **An Eye of Nether points to the nearest one,** the way an Eye of Ender does for vanilla's. It's made from an Ender Pearl and something that suits the Nether but doesn't need the Nether or a generated structure to get.
- **The arena is the ruin of the fort's Nether side,** where the builders made their stand and lost.
- **The fight has three waves.** In the first two, players fight off piglins sent by a piglin necromancer. In the third he arrives, raises the piglins killed so far as zombified piglins, and fights with attacks of his own.
- **The piglins are under his command.** They show angry particles and attack players whatever they wear, so gold armour doesn't help. Only his piglins do this. The rest of the Nether's stay vanilla.
- **He rules the Nether,** loosely after the piglin ruler in *A Minecraft Movie*, but he's our own character.
- **The first invasion failed because piglins turn into zombies in the Overworld.** They know it, so they don't try to go through the portal.
- **The third wave has no living piglins,** because vanilla ones run from zombified ones.
- **He raises them where they fell, a few at a time,** so where you fight the first two waves matters. Bigger groups face more piglins, and so a bigger army.
- **The rest copies the Dragon.** The fight pauses when nobody is there and never resets. You leave by winning, dying or drinking home. A rematch is something players start.
- **You arrive in the gatehouse, above the yard.** The fight starts when someone steps down into the yard, so a group can gather first.
- **He's a tall, half-rotten piglin in a robe,** with a soul lantern on a crook.
- **He has four moves, and each shows before it lands:**
  - *Raise:* wisps fly to where piglins fell, then those get up as zombified piglins. Soul fire within 8 blocks stops it.
  - *Feed:* he eats one of the raised to heal, as the Dragon does with End Crystals. Kill it first.
  - *Bones:* a line of bone spikes runs along the floor. Step aside.
  - *Skull:* a slow blue skull. Block it, or hit it back.
- **He steps away through smoke** when he can't reach whoever is hurting him, so towers and tunnels work for a moment and not for the whole fight.
- **Bigger groups face more piglins, and he has more health.** Piglins themselves never get tougher. A first guess is 4 piglins in the first wave plus 2 for each extra player, and 200 health plus 75 for each.
- **Nothing in the fight breaks blocks,** in a rematch either. Ordinary portals near 0, 0 in the Overworld come out near the arena, so players will build there.
- **Winning gives his head and a finished soul flint and steel** to everyone who fought. Players who skip the fight can still craft the lighter.

**Ideas:**

- **The warnings show on the surface,** so players can find one without an Eye.
- **The second ring has three,** in the directions between vanilla's first three, so the overlap never puts two together.
- **The first one points the way.** Vanilla picks its ring directions from the world seed, and ours would use the same one. Walk on past the first Nether Stronghold and you come near one of vanilla's.
- **The Eye's other ingredient is a Gold Ingot.** Piglins can't resist gold, so a gilded Eye looks for where they came through. You can mine it anywhere.
- **The fort faces inward.** Bars, arrow slits and bolts all point at the portal.
- **The fort's zombified piglins stay neutral, as in vanilla,** and there are more of them nearer the portal. Some are still behind bars.
- **That's why he raises the dead.** Zombified piglins have nothing left to lose in the Overworld, so an undead army is his second invasion.
- **The arena's portal is dark until the fight is won.** After that it takes you to your spawn point, as the End's does.
- **Soul Soil makes the lighter.** It's only in Soul Sand Valleys. Villages sell it from level 4, which already takes 6 Nether quests. Soul Sand won't do, because Ancient Cities have it.
- **Ruined Portals** are ones the builders broke on purpose.

**Open:**

- What is a second Nether Stronghold worth, once the fight is won?
- What do level 3 Villages offer while the Nether is closed? They always have 1 or 2 Nether or End quests.

## Gear

- **Leaning:** gear tiers offer sideways choices with distinct abilities, not one best set.
- **Open: where raw stats come from** (speed, damage, protection). Season 1 keeps stat enchantments with fixed recipes. The alternatives are each Era's tool tier, or an upgrade found in the vanilla recipe book. See [gear systems](research/gear-systems-in-games.md).

**Ideas:**

- **Parallel materials.** Each Era has two or three gear materials with a situational bonus instead of bigger numbers. They give variety within a playstyle, and none is locked behind an activity a player might dislike. This could also answer the raw-stats question.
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

- **Decided:** backpacks that grow as you progress, and quick-dump and sort buttons. Nether highways stay.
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
