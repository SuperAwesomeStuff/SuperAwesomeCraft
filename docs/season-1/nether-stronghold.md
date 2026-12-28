# Season 1: the Nether Stronghold

The first way into the Nether. A buried fort in the Overworld holds a lit portal, and the portal leads to an arena in the Nether, where the piglin necromancer waits. Beating him wins the lighter that opens portals.

Background: [the ancient builders and warning design](../research/builders-and-warnings.md), [vanilla's dungeons](../research/vanilla-dungeon-mechanics.md), [dungeon mods and servers](../research/minecraft-dungeons-and-bosses.md) and [co-op fights](../research/coop-dungeon-fights.md).

## The story

- **One lost civilisation built vanilla's Stronghold and this one,** after the community's [ancient builders](../research/builders-and-warnings.md) theory. This was a fort to stop what came through from the Nether. They lost, sealed it and left. The arena is the ruin of its Nether side, where they made their stand.
- **It's a warning, not an invitation.** The outside is hostile architecture, after real designs for [marking nuclear waste](../research/builders-and-warnings.md#marking-nuclear-waste).
- **It gets worse towards the centre.** The outer barriers are planned and well built. Further in they're thrown together, because the builders were sealing it as they ran.
- **The first invasion failed because piglins turn into zombies in the Overworld.** They know it, so they don't go through the portal. The dead have nothing left to lose there, which is why the necromancer raises them.

## Finding one

- **They come in rings,** like vanilla's Strongholds. One is 0 to 500 blocks from 0, 0, because players need it first. Three more are 2,000 to 3,500 blocks out, in the directions between vanilla's first three. That ring overlaps vanilla's first (about 1,300 to 2,800) a little, which is fine.
- **The first one points the way.** It lies in the direction of one of vanilla's Strongholds, unless the land there doesn't suit it.
- **An Eye of Nether flies towards the nearest one,** and sometimes breaks, as an Eye of Ender does for vanilla's. It's an Ender Pearl, Obsidian and Redstone Dust, none of which needs the Nether.
- **The spikes show on the surface,** so players can find one without an Eye.
- **Only new chunks have them.**

## The fort

About 29 rooms on four floors, buried, with the portal room at the bottom.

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
- **A few zombified piglins still wander the fort,** left over from the first invasion. They're neutral, as in vanilla.

## Portals

- **The fort's portal is already lit,** and breaking its frame doesn't put it out. Crying obsidian portals are a kind of their own. Every one in the Overworld leads to the arena at 0, 0, and every one in the Nether to your spawn point. Monsters can't use them.
- **Each arrival repairs the arena's portal** and clears the space round it, as the End's platform is rebuilt. It works even in a Nether that was explored before it had an arena. There it's only a platform, and its portal is lit from the start.
- **The arena's portal is dark until the fight is won.** After that it takes you to your spawn point, as the End's does. Until then you leave by dying, by [drinking home](teleportation/README.md) or through a crying obsidian portal of your own.
- **Players can build crying obsidian portals too,** in the sizes of an ordinary one. Theirs go out when the frame breaks, but explosions do nothing to them. A frame can't mix the two kinds of obsidian, and the arena's own can't be lit before the fight is won.
- **Only a soul flint and steel lights a portal,** of either kind. It's an Iron Ingot, Flint and Soul Soil. Soul Soil is only in Soul Sand Valleys, and Villages sell it from level 4. It burns with soul fire on any floor, and works in a dispenser. Any other fire leaves a portal frame dark, and tells whoever lit it why.
- **Ordinary portals keep the rest of vanilla's rules,** and never link to a crying obsidian one. One built near 0, 0 can come out at the arena or over its lake. That's fine, because players can't light one before they've been through a fort.

## The arena

It's called the Island in the code, and was chosen from [four designs](../dropped.md#everything-else). There's one, at 0, 0 in the Nether. Fortresses and Bastions keep 16 chunks away from it, and fossils stay out of the lake.

- **It's a round bastion alone in a wide lava lake,** about 56 blocks from the island to the shore, with the builders' spikes standing all round it. Nothing leads to it. The lake's edges follow the Nether's own terrain, so it doesn't look cut out.
- **You arrive in the middle,** at the portal, on a platform 8 blocks above the yard with a stair on two sides. An open dome stands over it. Four summoning circles are in the yard: one on each side of the platform and one at the foot of each stair. An arena that was generated with only the first two keeps its floor.
- **The rooms are underneath, and round like the rest.** An arched gallery circles a crypt of open graves under the portal. Eight wedge-shaped rooms open off the gallery, and none of them is in the fort: a forge that burns lava from the lake, a garden of Nether Wart, the pens where they kept what they caught, a map room with a model of the island, a vault, two stair halls, and a room whose wall fell into the lava. There's also a room inside the platform. About 16 chests use the fort's loot tables.
- **The horde comes up from the rooms,** by one stair under the portal and one at each end of the yard.
- **Six towers stand on the edge,** two of them broken. You can climb them, and each has a chest at the foot.
- **None of the Nether's own monsters appear in or around it,** so they don't mix with the horde.

## The fight

They're the **piglin horde**, led by the **piglin necromancer**. It follows [the Dragon's rules](../vision.md#rules): nothing is unbreakable, cheesing it is fine, and it pauses when nobody is there and never resets.

- **You see him before you fight him.** You arrive above the yard. He's already there, floating over the stairs in front of you behind his shield, while his worshippers give him their souls below. He only watches. The fight starts when someone goes down into the yard or hurts a worshipper, so a group can gather first. Being out on the lake or its shore doesn't start it. Then he vanishes in smoke and takes his place over the portal.
- **The fight has three waves, and he's there for all of them.** He floats in the middle of the arena, inside the dome over the portal, behind a shield. From there he can see most of the yard, and he moves a little to get a clear shot. His piglins walk in below.
- **Nobody is told about the waves.** The boss bar shows his name and health, and nothing else. It's blue while his shield is up, red while he can be hurt and white while he's out of reach.
- **Worshippers keep up the shield.** Zombified piglins stand round the circles, shaking, look up at him and give him their souls. They don't fight back. Kill them all and the shield breaks, and he crashes down into a circle: the east one in the first wave, then the west, then the south. Alone you face 4 worshippers in the first wave, 6 in the second and 8 in the third. Fewer than 8 stand in the east and west circles. From 8 up they fill all four, a quarter each, and what doesn't divide goes east and west.
- **In the first two waves you take a third of his health.** Then nothing hurts him until the rest of the wave is dead, and the next wave starts with new worshippers. In the third wave he can be killed.
- **The piglins are under his command.** They show angry particles and attack players whatever they wear, so gold armour doesn't help. Only his piglins do this. The rest of the Nether's still care about gold.
- **Crossbow piglins on the towers cover the portal,** but can't see into the yard. Two towers are manned in the first wave, and one more in each after that. Nothing knocks them off, so you have to shoot them or climb up. The next wave doesn't wait for them.
- **He has three moves, and each shows before it lands.** Purple and red always hurt, and teal is only for souls.
  - *Hex:* a circle in the bright purple of crying obsidian appears under someone and goes off 2.6 seconds later. Run out of it. It's 9 blocks across in the first wave, 11 in the second and 13 in the last, in the same time. Bigger groups get [several at once](#how-it-grows-with-the-group). If players have placed anything on the island during the fight, one also goes for the nearest of that.
  - *Beam:* he points his crook, and a thin red line shows where it will go. Then a beam three and a half blocks thick bursts out, shoves whoever it hits, shakes the view of everyone near it, and drags slowly after the closest player for a second and a half. Walking is faster than the beam, but standing still isn't safe, and walls stop it. In the second wave a quick second beam follows, aimed ahead of whoever runs, and in the third wave two do. Each of those shows for 0.8 seconds. Bigger groups get [several beams together](#how-it-grows-with-the-group), each with a line of its own. The game's Damage Tilt setting turns the shaking down.
  - *Raise:* he lifts his arms, and a few zombified piglins climb out of the floor near players or where piglins fell.
- **You can hear each attack coming.** Every one has its own sound that builds up for as long as its warning, so you know to move without looking at him. All of his sounds are the game's own recordings, slowed down and layered. Made-up ones sounded like an old arcade game.
- **His hex breaks what players place while he's there,** so walling off the stairs and shooting from the portal doesn't last. This is the one exception to the [vision's rule](../vision.md#rules). It counts from when he appears until he's gone, tries that failed included. Whatever still stands then is safe for good, and so is anything built before he's [brought back](#bringing-him-back), such as a bridge. It never breaks the arena's own blocks, the land round it, or anything that stores something, such as a chest or a grave. Broken blocks drop as items.
- **He steps away through smoke** when he can't reach whoever is hurting him, so towers and tunnels work for a moment and not for the whole fight.
- **The dead he raises are new mobs,** not the piglins you killed. They get up where piglins fell, so it looks the same.
- **He goes out with one last hex.** Killing him wins the fight at once and his horde falls, but he isn't gone yet. Like the Dragon, he rises and cracks apart with light. Two seconds later he casts a giant hex under himself, which grows from 6 to 72 blocks across in eight seconds, over most of the island, while beams burst out of him and sweep the sky. Then it goes off and takes him with it. In the middle it hurts twice as much as any other hex, and less towards the edge. The nearest way out is never more than about 24 blocks: up to the portal, down to the rooms or round to the far end of the yard. It breaks what players placed during the fight, as his other hexes do. The beams only go up, but they hurt whoever is in the way.
- **He doesn't come back by himself.** Like the Dragon, he's there the first time anyone arrives, and once he's dead he stays dead, whichever fort you come through, until someone [brings him back](#bringing-him-back).
- **He ignores players in creative,** but stays while they're there, so switching to it in the middle of a fight doesn't end the try. They don't count towards the group. In peaceful he's gone.

### How it grows with the group

Piglins themselves never get tougher. These numbers are a first guess.

| | Alone | In a group |
| --- | --- | --- |
| His health | 200 | 75 more for each extra player |
| Piglins in the three waves | 5, 6 and 7 | 2 more for each extra player |
| Worshippers in the three waves | 4, 6 and 8 | 1 more for each extra player, rounded up to an even number, 16 at most |
| Piglins on the towers in the three waves | 2, 3 and 4 | 1 more for every two extra players, 4 at most |
| The dead he raises at once | 2, 2 and 3 | About 1 more for every two extra players |
| Hexes at once | 1 | One for every two players, rounded up |
| Beams at once | 1 | 2 for 4 to 6 players, 3 for 7 or more |

- **Hexes and beams go by who is alive in the arena at that moment,** so they ease off as people die. Everything else goes by the most players who were there at once, and doesn't drop during a try.
- **Players who stand close together share a hex.** Anyone nearer than its radius to someone who gets one doesn't get their own. After the first, he picks players at random out of those he can see, or out of everyone near him if he sees nobody.
- **Each beam goes for a different player he can see,** so there are never more beams than that. A beam drags after whoever is closest, but leaves anyone another beam is aimed at to that one.
- **If a beam's target dies or leaves, it finishes that shot.** The next shot goes for someone he can see who has no beam yet. If there's nobody, or too few players are left for that many beams, that beam is gone.
- **Being in two beams hurts no more than being in one,** and several at once are no louder and shake the view no harder.

He rules the Nether, loosely after the piglin ruler in *A Minecraft Movie*, but he's our own character: a tall, stooped, half-rotten piglin in a hooded robe, with a soul lantern on a crook.

## Bringing him back

People fight him again for the fight itself, as they do the Dragon. So it's cheap, and it's the same fight, for as many players as are there.

- **Stand a Soul Lantern in the middle of each of the four circles.** It's his own magic: he carries one on his crook. They take the place of the Dragon's four End Crystals.
- **His death plays in reverse.** For eight seconds souls stream from the lanterns to his place over the portal, while a circle as wide as his last hex closes in on the platform and climbs up it to him. It's teal, because it hurts nobody. Then the lanterns burn out and the first wave starts at once.
- **Breaking a lantern before that stops it,** and the others stay. So does everyone leaving the island.
- **He shows you how himself.** He drops a Soul Lantern as he dies. Whoever holds one in the arena after that sees souls rise from each circle that still needs one.
- **The way home stays lit,** unlike the Dragon's, so nobody can shut it for the others by bringing him back and leaving.
- **Everyone who fights wins the same again,** so whoever missed the first fight gets what they missed.
- **It only works once he's been beaten,** and not in peaceful. It works in creative too, but the fight ignores you.

## What you win

- **His head and a finished soul flint and steel,** every time, for everyone who fought: whoever was on the island during the fight, or hurt him from anywhere. Whoever is dead or offline when he falls gets theirs once they're back.
- **The way home,** which stays open for everyone.
- **Players who skip the fight can still craft the lighter,** once they have Soul Soil.

His head goes on a floor or a wall, and can be worn.

## Commands

For testing. Operators only.

| Command | What it does |
| --- | --- |
| `/arena go` | Takes you to the arena, as the fort's portal does |
| `/arena kit iron`, `/arena kit diamond` | Puts you in survival with that gear, food and arrows. **It replaces everything you carry** |
| `/arena spawn` | Starts the fight at once. Away from the arena, it starts one round you, with nothing to win |
| `/arena wave 1`, `2` or `3` | Skips to the start of that wave |
| `/arena players 7` | The fight acts as if there were that many players, up to 20. Hexes and beams for the missing ones go to random spots in the yard. His health doesn't drop until the next try, `/arena wave` or `reset` |
| `/arena players off` | Counts the real players again |
| `/arena finish` | Kills everyone but him, and leaves him stunned with one hit left, to see how he dies |
| `/arena reset` | A new fight that hasn't started, with the portal dark again and only real players counted. Away from the arena, it sends him away |
| `/arena next` | On to the next arena, in a test world with several |

The [playtest log](../../tools/playtest/README.md) marks a fight as a test from the first of these commands that starts or changes it, and it stays marked after `/arena reset`. `/arena go`, `kit` and `next` don't count. A fight that starts with only players in creative there is a test too.

`/locate structure superawesomecraft:nether_stronghold` finds a fort. `/locate` can't find the arena, because the game doesn't look for structures that are placed at 0, 0.

`python -I tools/prism.py --arenas` makes a world with the arena in three places, with signs for these commands, and `--gallery` makes a flat one with every hallway and room of the fort in rows.

## Watch in the playtest

- **How many tries the fight takes,** and whether players use the time before it starts to gather.
- **Whether anyone finds the fort without an Eye.**
- **Whether anyone brings him back** without being told how. If nobody does it twice, the fight needs more variety, not a better prize.
- **Whether several hexes and beams at once can still be read** by a real group, and whether players spread out or bunch up to share them.

`tools/playtest/events.py` reports the tries for each group size, where groups got stuck, how often he was brought back, and the forts found with and without an Eye.

## Code

`mod/src/main/java/com/superawesomestuff/craft/stronghold/`. `StrongholdRings`, `StrongholdLayout` and `Blueprint` make the fort. `Island`, `IslandRooms` and `ArenaModel` draw the arena, and `NetherArena` puts it in the world. `HordeFight` and `PiglinNecromancer` run the fight, `Ground` shares out the worshippers, `Arenas` saves it, `StrongholdVisits` logs who finds a fort, and `CryingPortalBlock` and `ArenaPortal` lead there and back. `CryingFrame` finds the frames players can light. `tools/necromancer/` draws him, his head and the items.
