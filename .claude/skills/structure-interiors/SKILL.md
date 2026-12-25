---
name: structure-interiors
description: What goes inside rooms - ideas, furniture, props, loot spots, storytelling and lighting. Use when a room is empty, repetitive or full of the same prop, when designing any new room, or when deciding how dark a place should be.
---

# Rooms and what's in them

## Each room

1. **Give it one idea** you can say in a sentence, such as "they kept a piece of the Nether behind glass, and it got out". A room with no idea gets cut or merged.
2. **Build that one thing big,** opposite the door or in the middle. It should be three blocks or more across.
3. **Add what supports it:** the smith's trough and bench round the hearth.
4. **Add one trace of people:** a chair knocked over, a meal left, a lid pushed aside. Show what's left, not the event.

## Furniture

- **Build small scenes, not single blocks.** `docs/research/building-craft.md#prop-recipes` has 39, with sizes.
- **Never one prop everywhere.** At most about three barrels and chests in a room, and none in most rooms. Give each kind of place its own list of 3 to 12 scenes, and leave a fifth to a half of the spots empty.
- **Small rooms:** fill about a quarter of the floor. **Big halls:** furnish the edges and leave the middle open.
- **Nothing on thin air.** A slab in the top half of its space has a gap under it. Give tables, bunks and shelves an upside-down stair at each end, and a whole block every few along a long one. In the fort, `StrongholdProps.support` does it for every room.
- Put things against walls, in niches and in corners, grouped, with one turned or missing.
- **Things need to have been carried in.** No row of ten identical crates, and nothing floating.
- **Keep the way through clear,** from every door to every other. In code, mark doorways first and let props skip them.

## Floors

- **No big room has one flat floor.** Raise the edges or a stage, sink the middle, or bank up the corners. One block is enough to see, and two makes a platform to look down from.
- **Say what the height is for:** a platform to shoot from, a step to keep goods dry, a pit to read in. If you can't, it looks like a mistake. So does a gap one block wide.
- **Keep doors at floor level,** and steps wherever you have to climb.

## Light

- **Match the place.** Homes and towns are warm and even. Dungeons can be as dark as vanilla's Stronghold: ask what the user wants before lighting one up.
- **A dungeon has to be dark enough for monsters:** they only spawn at block light 0, and one lantern lights a whole room. Measure the share of floor at 0. The fort's test wants at least 60%.
- **Spend light on** the main thing in the room, the way on, and danger.
- In dark places, make pools of light with true dark between them. Light drops 1 per block.
- **Warm against cool.** One warm glow in a cool room draws the eye at once.
- Every lamp hangs from, stands on or sits in something.

## Loot

Put chests where someone would keep them, fill them with what that room was for, and beside something worth looking at. Count them for the whole structure and compare with vanilla's, because more rooms means more loot.

## Check

Cover the name of each picture. If you can't say what the room was for, its main prop is too small, too dark or too ordinary.
