# Season 1 per-player loot

Arriving second never means arriving to nothing. The behaviour follows [Lootr](https://modrinth.com/mod/lootr) (MIT), which the modpack carried until Minecraft 26.4.

## What's per player

- **Structure chests, trapped chests, barrels, shulker boxes and copper chests** that still have their loot table. Each player gets their own copy, rolled the first time they open it. A double chest opens as one.
- **Chest minecarts** in mineshafts.
- **The Elytra in an End Ship's item frame.** Hitting the frame gives you one and leaves one for the next player. This matters most, because Elytra are never sold.
- **Already per player in vanilla:** Trial Chamber vaults.
- **Still first come:** decorated pots and suspicious sand and gravel, which hold little.

## Keeping it fair

- **Sneak to break.** A loot container breaks only for a sneaking player, because that ends the loot for everyone.
- **Explosions leave it alone,** and hoppers and comparators see it as empty.
- **Each player's roll is different,** and always the same for that player.

## Worlds that had Lootr

- **Chunks convert as they load.** Lootr's blocks, carts and frames become vanilla ones that are still per player.
- **Opened copies carry over once,** on the first start, so nobody gets a second roll. Lootr's files stay in place.
- **Lootr's "custom inventory" chests** become plain chests.

Lootr also has refreshing and decaying chests, a different look for opened ones, and commands. If players miss knowing which chests they've opened, the look is the first thing to add.

## Code

`loot/PersonalLoot`.
