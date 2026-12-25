---
name: structure-shape
description: The outside form of a build - silhouette, massing, towers, spires, spikes, domes, roofs, giant trees, statues and landmarks, and where to put them. Use when designing or fixing how a structure looks from a distance, or when something looks thin, wispy, boxy, blobby or cluttered.
---

# Shape and landmarks

Get the outline right in one plain block before choosing materials.

## Massing

- **Three sizes.** One large form gives the outline, two to four medium ones give it character, and small ones tell the story. If two forms are nearly the same size, change one.
- **Pick the style's signature** from the table in `docs/research/building-craft.md#shape-and-massing`, and avoid what it lists. A brutalist tower with ornaments or a tidy, level Nether fort is a different style by accident.
- **Break the box.** Offset a wing, change the height, or cut a notch. Stop before the main form gets hard to read.
- **Curves** come from the row-width table in the same note, not from guesses. Diagonal walls keep one step pattern all the way.

## Things that taper

**Decide first: sharp or organic?** They need opposite rules, and mixing them up is the commonest fault. The user called spikes made with the organic rules "black bones".

- **Sharp** (spikes, blades, crystals, warnings): bursts of straight cones, as in "Bursts of spikes" below.
- **Organic** (horns, claws, ribs, stalagmites): the rules below.

- Use `r = R × (distance from the tip ÷ height)^p` for the radius: `p` = 0.6 for stalagmites, 0.5 for claws and horns, 1 for Gothic spires.
- **Never go below r = 1.1,** a plus three blocks wide. End blunt. Don't stack single blocks to make a point.
- **Height is 3 to 4.5 times the width of the shaft.** At 6 it looks thin and at 10 it's a pole.
- **Flare the foot** over the bottom fifth, and add a few ridges once it's wide enough.
- **Lean by the square of the height,** so the foot stands upright and the tip curves. An even lean looks like a post falling over.
- **Towers** need a head wider than the shaft, a base that flares, and a band or balcony every few blocks. Roofs: `docs/research/structure-mods.md#towers-and-spires`.

### Bursts of spikes

After [this building video](https://www.youtube.com/watch?v=2H-sI6X0tyQ), which the user picked. Three earlier tries failed: too thin, curved, and stacked in flat layers standing almost upright.

- **Draw each spike along its own axis.** For every block, find the nearest point on the line from root to tip, and place it if it's closer than the radius there. Never stack flat layers: a leaning stack looks like plates.
- **Taper evenly** from a radius of about 1 plus a thirteenth of the length to 0.75 at the tip. Fatter, and a burst merges into a lump. Below 0.75, the end breaks up into loose blocks that only touch at their corners.
- **Keep them near the size of what's around.** With 54-block spikes over 10-block trees, the user said they were too big. The longest is 30 now.
- **Fan them out from one buried point:** one long and nearly upright, about five at 55 to 90% of its length and 30 to 55° over, and about five at 40 to 55% and 50 to 70° over. The big angles and the mixed lengths make it look sharp.
- **Shade from root to tip,** pale to dark, with ragged edges between the blocks.

`StrongholdWarnings` places them and `StrongholdSurface` draws them.

## Groups

- One giant, then smaller ones at about 0.6, 0.4 and 0.25 of its height, crowded at its foot and leaning away. Equal things on a grid look like fence posts, unless that's the idea.
- An odd number reads as natural, and an even row as built.

## Placing it

- **It should show above what grows there.** Trees are 5 to 12 blocks tall, and dark forest and jungle taller.
- **Clear the ground** round it, using blocks that nothing grows on. Trees generate after structures do.
- **Choose the land.** Check that good ground reaches past the edges of the build, not only its middle. Otherwise some will stand in the sea.
- Sink the base 1 to 3 blocks. See `structure-aging` for joining it to the ground.

## Check

Take pictures from 40 to 60 blocks away on two sides, and one from a player's height. If you can't tell doors, windows and roofline apart from there, remove detail instead of adding it.
