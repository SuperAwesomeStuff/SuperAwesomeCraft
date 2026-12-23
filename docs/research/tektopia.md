# Research: TekTopia

**Status:** background for [Season 1 Villages](../season-1/villages/README.md), which are built. Checked November 2026 against TekTopia 1.1.0 for Minecraft 1.12.2.

TekTopia is Tango Tek's villager overhaul for Forge ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/tektopia)). It's All Rights Reserved with no published source, so its code can't be reused and nothing here was checked against code. It was abandoned in August 2019. Mechanics come from the [official wiki](https://sites.google.com/view/tektopia) unless noted. *Unverified* marks anything the sources couldn't confirm.

## What worked

- **Any building in any style can be a structure.** The player puts a marker in an item frame by the door. The mod scans the building, and the marker glows once it's valid. A structure needs:
  - a roof and at least one door,
  - 4 to 500 floor tiles and 2 to 30 blocks of height,
  - an interior on one y-level.
- **Feedback is in the world.** Beds turn yellow (valid), red (not valid) or green (claimed). Blocked Villagers show an icon for what's missing, such as no pickaxe, no bed, no food, or overcrowded.
- **Crowding costs happiness and never blocks anything.** Most rooms want 12 floor tiles per Villager, with furniture counted as floor. Below that a Villager loses up to 5 happiness per visit, with the full penalty at 6 tiles or fewer.
- **Farms are found by sampling.** Each tick the village checks a few random blocks. When it hits farmland it floods outward to learn the whole farm. Tango said this takes seconds to minutes.
- **Happy Villagers drop Hearts.** The player places a Heart on an unclaimed bed to spawn a Child, so good homes grow the village and the player picks when.
- **The appeal was watching.** Tango's pitch was "a living breathing town that it's just fun to sit back and watch", with the player as "mayor and chief architect". The mod has about 3.9 million downloads.

## What failed

- **Guards who level by fighting stop improving in a safe village.** A well-lit village gives them nothing to fight. Tango added a Barracks with armour stands to train on, "not as good as fighting real zombies" ([video](https://www.youtube.com/watch?v=lsEYyylriWA)).
- **Vanilla pathfinding gives up on long routes.** Tango replaced it with "hierarchical path finding" and called this "a huge setback". Villagers still couldn't swim or climb ladders, and handled spiral, one-wide or low stairs badly. Stuck Villagers teleport to the nearest walkable node.
- **A fixed square punishes layout.** The village reaches 120 blocks from the Town Hall in every direction and can't change. Tango's own later buildings ended up at the edge.
- **Scanning storage was expensive.** Version 1.0.23 rewrote item pickup to be "MUCH more friendly on the server (no more constant storage room inventory scans)". *Unverified:* any measured server cost.
- **Needs are heavy to manage.** Hunger, sleep, happiness, food variety (each Villager remembers 5 meals), skill and intelligence all interact. Much of the video series is Tango fixing starving, sleepless or stuck Villagers.
- **Commenters asked for a town overview** with population, free beds and professions.
- **There was no village level or unlock tree.** Emeralds could buy anything from day one. A research tree was planned for an expansion that never came.

## Economy

- **Only goods made entirely by Villagers can be sold.** Everything in the chain (inputs, tools, fuel) must be Villager-made, and such items have a green name. This stops players selling their own goods through a village.
- **One buyer visits each day.** The Merchant's offers are rolled daily and depend on which professions the village has. He tracks the last 30 items sold. Selling an item lowers its price and raises the others.
- **Prices rise with every purchase.** Every 5 purchases permanently raise all marker and token prices. *Unverified:* whether marker purchases count towards the 5.
- **Villagers produce raw progression resources.** Miners dig Diamonds, Druids refill mines and Blacksmiths make diamond gear. *Unverified:* whether beta players routinely took gear or ore for themselves.

## Guards and the Necromancer

- **Guards** patrol, or stay around Guard Posts if there are any. They fight in melee and equip the best gear in Storage. Health grows with skill (20 to 35).
- **Clerics** heal hurt Villagers and put fighting Guards first. One Guard can become a Captain, whose aura gives nearby Guards Resistance.
- **The Necromancer is the only raid.** Every 3 minutes the chance of one spawning is villagers ÷ 10 percent, plus 2 points at night. His level (1 to 5) depends on population.
- **Villages can opt out** by rotating the Town Hall marker in its frame.
- **He is immune to damage while he controls minions.** He summons up to twice his level in undead. *Unverified:* whether raids break blocks.

## New Villagers

- **Nomads walk in from a corner each morning.** The chance is 100% in a very small village, then 1/√(villagers), which is 50% at 4 and 33% at 9. They need a walkable path to the Town Hall. Packs have no cap.
- **A profession token gives a Nomad or Villager that job.**

## Other sources

- The [playlist](https://www.youtube.com/playlist?list=PL0bJ23gjvWtaCUIi6dU1P0mDP-ORyMMW8) of 17 videos (July 2018 to August 2019). Subtitles were read for 7 of them.
- The [release video](https://www.youtube.com/watch?v=jYsSNB8OY0I), where Tango says he needs a break and that an expansion depends on popularity.
- [Tektopia Addons](https://github.com/Sushiy/TektopiaAddons) (MIT, updated 2026) patches the closed mod with configuration and modded-item support.
