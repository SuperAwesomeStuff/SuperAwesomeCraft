---
name: structure-building
description: Start here for anything the mod generates or builds, such as forts, dungeons, houses, towers, ruins, villages, arenas or landmarks. Gives the order of work, says which structure-* skill covers each part, and has the final checks. Use when designing, generating, changing or reviewing a structure, or when the user says one looks bad.
---

# Building a structure

Work from big to small. A wrong plan can't be saved by nice trim, so settle each step before the next.

1. **Decide.** Write one line for each:
   - Who built it, what for, and what happened to it. Every later choice comes from this.
   - The one idea a player will describe it by: "the lighthouse in the desert", not "a detailed tower".
   - Its size in blocks, and what the player does there.
   - The style, and one real or in-game place to learn from. Look at it before drawing. The notes in `docs/research/` cover vanilla, popular mods and building technique.
2. **Shape** the outside: `structure-shape`.
3. **Lay out** the inside: `structure-layout`.
4. **Surfaces:** walls, ceilings, floors and materials: `structure-surfaces`.
5. **Rooms:** what each is about, furniture and light: `structure-interiors`.
6. **Age** it, and settle it into the land: `structure-aging`. Skip this for a new or lived-in place, except for the land.
7. **Write the code:** `structure-generation`. Read it before step 2 if the generator doesn't exist yet.

If the user wants options, or isn't happy with a design after two rounds of fixes, use `structure-variants` rather than polishing further.

A small job needs only its own skill. "Make the towers less thin" is `structure-shape`.

## Check it

Repeat until all three pass.

1. **Measure** in the game tests: every room can be reached, nothing is cut off at chunk borders, no banned blocks, no long flat walls, no noise. `structure-generation` lists the checks.
2. **Look** at a picture of the outside from two sides and of every room. For each picture ask:
   - Is the outline recognisable if you imagine it solid black?
   - Do wall, frame and floor still separate in grey?
   - Does the eye land on the right thing?
   - Is there a calm area next to every busy one?
   - Can you tell what the room was for from its contents?
   - Does everything heavy rest on something?
   - Has any prop been repeated within view?
   - Is the picture bad, or is the camera inside a wall?
3. **Let the user walk it,** with the `prism` skill. Pictures don't show pacing, getting lost or surprise.

Facts and sources: `docs/research/minecraft-building.md`, `docs/research/building-craft.md` and `docs/research/structure-mods.md`.
