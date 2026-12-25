---
name: structure-generation
description: How structures are generated in this mod's code - drawing in chunks, planning in memory, tests, pictures and the traps found so far. Use when writing or debugging structure or worldgen code, or when a structure is cut off, floating, different between runs, in the wrong place, or broken in a world made by an older build.
---

# Generating structures in code

The example to copy from is `mod/src/main/java/com/superawesomestuff/craft/stronghold/`. Its parts are separate on purpose: planner, blueprint, shell, props, rooms, aging, palette, canvas and piece.

## How to split it

- **Plan first, with no blocks.** The planner gives rooms, passages and stairs as data. It runs in milliseconds, so test it over hundreds of seeds and draw its plans.
- **Draw into memory** (`Blueprint`), then age it, then place it. Aging needs to know what each block is for and what's beside it.
- **Give each block a job** (wall, frame, floor) and look the block up in a palette. Then a new look is one table row.
- **Templates or code?** Use code when shape depends on the seed, size or distance from something. Use `.nbt` templates for small set pieces built by hand.

## Rules the game sets

- A structure is drawn **once for each chunk it touches**. Choose blocks from position and seed, never from the world's random numbers.
- **Nothing may be drawn outside a piece's box,** or it's cut off at a chunk border. `Blueprint.requireInside` fails loudly.
- It can reach **8 chunks** from its start and no further.
- The chunks beside it may already have plants, and ores, springs and trees generate **after** it.
- Saved worlds keep the **old plan** and draw it with the **new code**. Never judge a change in a world an older build made. The `prism` skill generates the whole structure at once for this reason.

## Tests to write

`StrongholdTests` has all of these:

1. **Plans over 300 seeds:** no overlaps, within reach, underground, counts in range.
2. **Start from solid stone.** Then anything a piece forgets to dig out shows up, whatever an earlier run left in the saved test world.
3. **Chunk by chunk gives the same blocks as all at once.**
4. **Every room can be walked to.** A path search counts the blocks a player must break.
5. **Banned blocks, chests and mobs** are counted.
6. **Looks:** `StructureLook` measures flat walls (one bay or less) and how often neighbours match (half or more).

For pictures, `StrongholdClientTest` opens a real world and photographs every room.

## Traps

- **Let caves in.** Underground, skip plain walls where the world is already air (`Blueprint.fallsIn`), as vanilla's strongholds do. Keep the frame. Place solid blocks first, then only the chains and bars that still have something to hold on to (`Blueprint.held`).
- **Hold up what hangs in a cave** with pillars down to its floor (`StrongholdSupports`), as mineshafts do with logs. Give each room one flat underside in stone, even if part of its floor is sunken, or the pillars leave gaps and planks show from below.
- **One world isn't a sample.** Forts differ a lot in how much cave they cut through: of seeds 1 to 48, seed 5's was the third worst. Show at least two, one with few caves and one with an ordinary amount.
- **Climb the stairs in a test, at every height they can have.** A flight that doesn't divide evenly leaves a gap at the top, and a landing can take the headroom of the flight below.
- **Check what every block drops.** A Soul Campfire drops Soul Soil.
- **Wood burns** within a few blocks of lava.
- **Natural stone gets replaced** by ore and granite after the structure is drawn.
- **Tags change between versions.** `dirt` no longer includes grass blocks: use `substrate_overworld`.
- **Growth and rubble bury things.** Move mobs to the first open spot, and place chests last.
- **Biome searches look at one spot.** Check the land all round it too.
- Place with `UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE`, or vines break while they're drawn.
