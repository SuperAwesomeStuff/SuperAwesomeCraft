# Season 1 per-player loot

**Status: Decided.** Generated loot is per player ([vision](../../vision.md#adventuring)): arriving second never means arriving to nothing. From 0.5.2 to 0.7.0 the modpack carried the [Lootr](https://modrinth.com/mod/lootr) mod for this. Lootr had no Minecraft 26.4 release when 26.4 came out, so from **0.8.0** the mod does it itself, and Lootr leaves the modpack. Code: `com.superawesomestuff.craft.loot`.

## What's per player

- **Structure chests, trapped chests, barrels, shulker boxes and copper chests** that still hold their loot table. Each player who opens one gets their own copy, rolled the first time they open it and kept from then on. Taking everything out of yours leaves everyone else's untouched. A double chest opens as one, with each looted half as your own copy.
- **Chest minecarts** in mineshafts, the same way.
- **The Elytra in an End City ship's item frame.** Hitting the frame gives you an Elytra and leaves it in the frame for the next player. Each player gets one. This matters most of all: the Elytra is never sold ([trades](../villages/README.md#trades)), so first-come would decide who flies.
- **Not changed:** vaults in Trial Chambers were already per player in vanilla. Decorated pots and suspicious sand and gravel stay vanilla (the first player to break or brush them gets the loot); they hold little, and archaeology went unused in September.

## Keeping it fair

So one player can't lose a container's loot for everyone else:

- **Sneak to break.** A loot container only breaks for a player who's sneaking (anyone can in creative). Otherwise the message says everyone has their own loot in it. It drops only itself: the loot is gone for everyone, which is why it takes a deliberate sneak.
- **Explosions leave it alone,** and a loot chest minecart only takes damage from a sneaking player. Nothing can knock down a loot item frame.
- **Hoppers can't reach in**, and comparators read it as empty. The container itself stays empty until it's broken.
- **Each player's roll is their own.** A seeded chest (vanilla gives every structure chest a seed) gives each player a different roll, but always the same one for the same player.
- Lids, sounds and sculk sensors react to opening your copy as they would to the real chest.
- Extra chest loot added by the mod (the [Potion of Teleportation](../teleportation/README.md#getting-it)'s extra roll) is rolled per player too.

## Worlds that had Lootr

A world played with Lootr carries on without it:

- **As each chunk loads,** Lootr's chests, barrels, shulker boxes, copper chests, pots and suspicious blocks turn back into the vanilla blocks, still holding their loot tables, so they're per player again. Its chest minecarts become vanilla ones and its item frames become vanilla frames that stay per player. Lootr's advancement trophy has no vanilla version and is removed.
- **Once, when the server first starts on 0.8.0,** every player's copy that Lootr kept (`data/lootr` in the world folder) is copied over. Nobody gets a second roll of a chest they already opened, and whatever they left in it is still there. Lootr's files are left in place.
- Lootr's "custom inventory" chests (made with its commands, not by world generation) become plain chests.

## Not copied from Lootr

Lootr has much more: chests that refresh or decay after a while, a different look for chests you haven't opened, per-player brushing and pots, and commands. None of it was needed for the playtest. If players miss being able to see which chests they've opened, a look like Lootr's is the first thing to add.

## Background

- Lootr (MIT, by noobanidus) is credited in [CREDITS.md](../../../CREDITS.md). The behaviour follows it; the code is written for this mod, apart from the names of Lootr's blocks and saved data, which the conversion reads.
- **Tests:** `PersonalLootTests` (own copies, hoppers and breaking, explosions, double chests, minecarts, End City frames, converting Lootr chunks and Lootr's saved copies).
