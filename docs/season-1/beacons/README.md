# Season 1 beacons

Every block in a beacon's pyramid gives **power**. Players spend it on effects and levels, and what's left is range. Nothing is capped, so a beacon grows as long as people add blocks.

## The problem

- **Nobody built a beacon in September 2026,** and nobody summoned the Wither.
- **A vanilla beacon tops out fast,** and a diamond pyramid does exactly what an iron one does.
- **The payment item is busywork.**

A beacon stays late game, with the Nether Star in its recipe. Expect the first around Village level 4.

## What counts as fixed

- **Beacons get built.** At least two are active by the end.
- **Beacons grow.** At least one gains power after it's first built.
- **They're shared.** At least half the players spend time in range of a beacon someone else built.

## Power

| Block | Power | Full 4 layers (164 blocks) |
| --- | ---: | ---: |
| Copper (any full block, not cut) or iron | 1 | 164 |
| Gold | 2 | 328 |
| Emerald | 4 | 656 |
| Diamond | 8 | 1,312 |
| Netherite | 32 | 5,248 |

Blocks mix freely. A pyramid can have up to 6 complete layers (455 blocks). Iron and gold are the bulk materials, and diamond suits small, portable beacons: 2 layers give Haste III with 92 range.

## Spending power

- **The first effect at level I is free.** Every other effect or level costs a flat 100.
- **Range** is 20 blocks plus 1 for every unspent point.
- **If the pyramid loses power,** range shrinks first, then the newest steps switch off. They come back with the power.

Full gold (328) gives Haste III and Speed I with 48 range, or Haste II with 248.

## Effects

- **No limit:** Speed, Haste, Jump Boost, Strength, Regeneration and Resistance.
- **Level I only:** Fire Resistance, Night Vision, Invisibility and Slow Falling. Higher levels do nothing in the game.
- **Left out:** effects no survival potion gives, Instant Health (it would be a second Regeneration), and Water Breathing.

**Resistance multiplies, from every source.** Each level takes 20% off the damage still left, so it never reaches immunity: 20%, 36%, 49%, 59%, 67%, and 89% at level X. This also weakens Turtle Master (III is 60% in vanilla).

## The beacon screen

- **Every effect in two rows.** Left-click adds a level and right-click takes one off. The level shows on the icon, in red while it's switched off.
- **Along the bottom:** how much of the pyramid's power is left, and the range. If the levels need more power than the pyramid has, it says so in red.
- **Changes are free,** any time, for anyone who opens it. There's no payment slot.

The recipe, the beam and overlapping beacons work as in vanilla.

## Settings

`beacons.json`: power per block, base range, step cost and the most layers counted.

## Playtest log

`beacon_placed`, `beacon_changed` and `beacon_power` are events. `beacon_seconds_others` counts time in range of someone else's beacon, for "They're shared".

## Watch in the playtest

- **Strong beacons near a Village** make its level-up raids easy. Accepted for now, and later arenas can switch beacon effects off.

## Code

`beacon/`, `BeaconBlockEntityMixin` and `ResistanceMixin`.
