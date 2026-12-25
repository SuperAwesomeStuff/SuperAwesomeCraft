---
name: structure-layout
description: Floor plans for anything with more than a few rooms - which rooms, how they connect, floors, wings, loops, dead ends, pacing and size. Use when planning a dungeon, fort, castle, temple or village interior, or when a place feels small, linear, confusing, empty or like one long corridor.
---

# Layout

## Choose a plan type first

The plan decides what a place feels like more than anything else. Pick one on purpose:

| Plan | Feels like | Watch out for |
|---|---|---|
| Stacked floors with loops | A warren to get lost in | Sameness. Give each floor its own theme |
| One great shaft or hall that everything hangs off | You always know where you are | You can drop to the bottom with a water bucket |
| Rings, one inside another | Working inwards | Long bare passages. Keep the rings small |
| One line of halls | A procession | No choice. Add side rooms and a second way round |
| Round a cavern or courtyard | Seeing the goal before you reach it | Show it early, from a window or balcony |

## Numbers for a vanilla-sized dungeon

From `docs/research/sprawling-layouts.md`:

- 15 to 24 rooms, 110 to 160 blocks across, on 2 to 5 floors joined in at least two places.
- The shortest route to the goal passes a quarter to a third of the rooms.
- 2 to 4 loops, each at least 20 blocks round. Dig a shortcut only where the way round is much longer than the way across.
- Wings of 4 to 6 rooms, each with one theme, its own materials and a landmark.
- Corridors take 2 to 4 stretches per room. More than that is a walk, not a place.

## Order of work

1. **Fix the grid.** Room sizes, doors, corridors and stairs all sit on it, so everything joins without special cases. 5 or 6 blocks works.
2. **Place the fixed rooms:** the way in, the goal and whatever must come right before each.
3. **Grow the rest:** put each new room a few cells from a door of one that's there. Hallways then stay short however far it sprawls. Scattering rooms and joining them afterwards makes long corridors.
4. **Join each floor,** then the floors, then add loops. Let corridors find their own way with a path search that likes straight lines and existing corridors.
5. **Seal** the few stretches nobody should bypass.
6. **Check it, and start again if it fails.** A plan takes milliseconds, so retrying beats repairing.

## Pacing

- Alternate low and high, narrow and wide, calm and busy. The same size, ceiling or arrangement twice in a row makes both forgettable.
- The most important room is the biggest by at least a quarter.
- **No room should appear in every possible place.** Some always appear, most appear in some, and one or two are rare.
- **Dead ends hold something:** loot, a story or a view.
- Keep straight corridors under about 25 blocks. The user found longer ones dull.
- **Move rooms up or down a block or two** and let a few steps in the hallways make up the difference. Let a couple of rooms span two floors.
- **Never open a straight drop to the bottom.** One water bucket skips the whole place.
- **Vary the shape of hallways,** not just their blocks: width, ceiling, floor and what stands in the way.
- Put rooms with related jobs side by side, such as a kitchen by the mess hall.

## Check

Test the planner on its own over hundreds of seeds: no overlaps, every room reachable, sizes and counts in range. Draw the plans from above, one square per room, and look at several together. Trouble that's invisible inside, such as a long empty corridor, is obvious there.
