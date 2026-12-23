# Season 1 graves

When you die, your items go into a grave that looks like your body. It behaves like Vanilla Tweaks Graves, which the group already plays with, and looks like Simple Corpse. Background: [graves and corpses](../../research/graves-and-corpses.md), [corpse implementation](../../research/corpse-implementation.md).

**Licence.** Simple Corpse and henkelmax's Corpse are All Rights Reserved. They're references for look and feel only, so don't copy or closely paraphrase their code. Universal Graves (LGPL-3.0) is fine to study.

## The problem

- **Vanilla death is harsh.** Losing a full kit is a classic reason to quit, and the September 2026 players who fell behind drifted away.
- **The group expects graves,** so Season 1 can't feel like a step back.
- **A small stone grave is easy to miss.**

## What counts as fixed

- **Almost every grave gets collected.** Graves left with items in them at the end are rare, apart from deliberate ones.
- **Nobody quits within a day of losing their gear to a death.**
- **Going back doesn't take long.** Most graves are collected within about 20 minutes. If many take longer, finding them is too hard.

## When you die

- **Everything you carry goes in,** each item with its slot. Curse of Vanishing items still vanish.
- **No grave** with `keepInventory` on, in spectator mode, or when you carry nothing.
- **Loot from your death stays on the ground** for whoever killed you, such as your head.
- **The grave's coordinates go in chat,** to you only, with a note that graves hold no XP.

## What it looks like

- **Your body in your skin,** with your armour, and what you held beside it. Visible from 128 blocks.
- **Posed by how you died:** arrows and stingers in you, frozen, burnt, withered, drowned, fallen, thrown by an explosion, crushed, or covered in thorns or slime.
- **No two look the same.** Each one splays and turns a little differently.
- **Nothing hangs in the air.** Limbs rest on the floor, droop over ledges and fold up against walls. The body sinks onto slabs and carpets, and droops further if you dig under it.
- **It can be waterlogged** or partly covered in snow.

## Getting your items back

- **Only you can open it.** Creative players can clear any grave.
- **Sneak-right-click** puts every item back in its slot. What doesn't fit drops at your feet, for you alone.
- **Mining it** drops everything instead.
- **It never despawns,** and explosions, bosses, hoppers and pistons can't touch it.
- **Other players' games never learn what's inside.**

## Where the grave goes

- **It never breaks or replaces a block.** It goes where you died, or the nearest free space: up first, then outwards. Grass and flowers count as empty.
- **Lava:** it floats on top.
- **Water:** it lies on the bottom.
- **The void:** the lowest space of the world in that column. Build down to it.
- **Nowhere at all:** the items drop, and you're told.

## Settings

`graves.json`: `enabled`, `owner_only`, `restore_slots`, `location_in_chat`, `search_distance` (8), `protect_void_deaths` and `protect_lava_deaths`.

## Watch in the playtest

- **Duplicated items.** This is the one way graves could break the economy.
- **A grave in someone else's base** that only its owner can remove.
- **The End's void grave.** If building down to it is too much of a trek, that's the case for [fetching graves from afar](../../design-map.md#storage-and-travel).

## Code

`grave/`, and `client/grave/` for the body. A world-wide index of graves already exists, so a locate tool wouldn't change the save format.
