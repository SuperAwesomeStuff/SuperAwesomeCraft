# Season 1 beacons

**Status: Decided.** Agreed in December 2026 for the [playtest wishlist](../playtest-wishlist.md#beacon-rework) (issue #12). A beacon's pyramid gives it **power**, and players spend the power on effects and levels; whatever is left becomes range. Nothing is capped, so a beacon can keep growing as long as people keep adding blocks. The numbers are a first pass.

**Built (mod 0.5.0):** power from the pyramid (up to 6 layers, copper counted), steps at a flat 100 with the first free, leftover power as range, the ten effects, multiplying Resistance, no payment slot, the new screen, and `beacons.json`. A beacon from before the rework keeps its effects as steps (its primary, then its secondary). **Code:** `com.superawesomestuff.craft.beacon`, `BeaconBlockEntityMixin` and `ResistanceMixin`. **Tests:** `BeaconTests` (game tests: costs, range, effect list, block power, a real beacon giving a player Haste III, Resistance on a pig, old beacons, settings) and `BeaconClientTest` (a real player sets Haste III and Speed I with the mouse, gets both, and right-clicks Speed off), in singleplayer and on a dedicated server.

## The problem

- **Nobody built a beacon in the September 2026 playtest.** All six players unlocked the recipe, nobody earned the beacon advancement, and nobody summoned the Wither.
- **A vanilla beacon tops out fast.** Four layers, two effects, level II at best, 50 blocks of range. Once it's built there's nothing left to work toward, which clashes with "Always a next horizon".
- **What the pyramid is made of doesn't matter.** A diamond pyramid does exactly what an iron one does, so there's no reason to spend more.
- **The payment item is busywork.** One ingot to switch effects costs nothing by the time anyone has a beacon.

## Where it fits

A beacon stays **late game**. Expect the first one or two around Village level 4 (the Nether done, the End ahead) and players farming several after level 5. The Nether Star stays in the recipe.

## What counts as fixed

Written before the playtest so it can fail:

- **Beacons get built.** At least two beacons are active by the end of the playtest.
- **Beacons grow.** At least one beacon's power goes up after it's first built (more layers or better blocks).
- **They're shared.** At least half the players spend time in range of a beacon someone else built.

## How it works

### Power

Every block in the pyramid adds power:

| Block | Power | Full 4 layers (164 blocks) |
| --- | --- | --- |
| Copper (any full copper block, oxidised or waxed; not cut copper) | 1 | 164 |
| Iron | 1 | 164 |
| Gold | 2 | 328 |
| Emerald | 4 | 656 |
| Diamond | 8 | 1,312 |
| Netherite | 32 | 5,248 |

- Blocks can be mixed freely; each counts for itself.
- The pyramid can be **up to 6 layers** (9, 25, 49, 81, 121 and 169 blocks: 455 in all). Each layer must be complete, as in vanilla.
- **Iron and gold are the bulk materials.** Diamonds and Netherite are realistic for small, portable high-power beacons for a short project: a 2-layer diamond pyramid (34 blocks, 272 power) gives Haste III with 92 blocks of range. Nobody is expected to build a full Netherite pyramid.

### Spending power

- **The first effect at level I is free.**
- **Every other step costs a flat 100 power:** adding another effect at level I, or raising any effect one level.
- **What's left over is range:** 20 blocks, plus 1 block for every unspent point of power. Range works as in vanilla: a square around the beacon, the full height of the world.
- **If the pyramid loses power** (a block mined, or a creeper), the range shrinks first, then the most recent steps switch off until the power can pay for the rest. They aren't forgotten: they come back when the power does. The screen shows a switched-off level's numeral in red, and no new step can go on until the pyramid pays for the ones already set.

Examples:

- **Full iron (164):** one effect at I and 184 range, or two effects at I and 84 range. About what a full vanilla beacon gives.
- **Full gold (328):** Haste III and Speed I with 48 range, or Haste II with 248 range.
- **Full diamond (1,312):** Haste V, Speed III, Strength III and Resistance III with 32 range, or anything in between.

### Effects

Every beneficial effect a potion can give except Water Breathing, plus Haste, the beacon's own:

| Effect | Levels |
| --- | --- |
| Speed, Haste, Jump Boost, Strength, Regeneration | No limit |
| Resistance | No limit. **Changed for everyone:** each level takes 20% off the damage still left, instead of vanilla's flat 20% per level, so it never reaches immunity. See below |
| Fire Resistance, Night Vision, Invisibility, Slow Falling | I only. Higher levels do nothing in the game |

Left out: Water Breathing (removed December 2026), Instant Health (a beacon gives lasting effects, and pulsing heals would just be a second Regeneration), Luck (no potion of it in survival), and everything no potion gives (Health Boost, Absorption, Saturation, Conduit Power, Dolphin's Grace, Hero of the Village).

**Resistance multiplies.** Damage taken is multiplied by 0.8 for each level:

| Level | I | II | III | IV | V | X | XX |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Damage taken off | 20% | 36% | 49% | 59% | 67% | 89% | 99% |

Level I is vanilla's. The change applies to every source of Resistance, so Turtle Master's Resistance III (60% in vanilla) becomes 49% and the strong potion's IV (80%) becomes 59%. The [brewing rework](../playtest-wishlist.md#potions-and-brewing) should look at Turtle Master with this in mind.

### No payment

The payment slot is gone. Changing a beacon's effects is free, any time, by anyone who opens it (as in vanilla, anyone can).

### The beacon screen

A new screen replaces vanilla's:

- **Every effect above, in two rows of five.** **Left-click** an effect to add a level, **right-click** to take one off. The level shows as a Roman numeral in the bottom-left corner of the icon.
- An effect greys out when there isn't enough power for its next step, or (for the I-only effects) once it's at I.
- **Along the bottom:** the pyramid's power, the power spent, and the range in blocks.
- Hovering an effect shows its name, its level and what the next level costs.

### Unchanged

The recipe (Glass, Obsidian, a Nether Star), the beam and its colours through stained glass, the 4-second refresh of effects, effects only reaching players, and overlapping beacons: the highest level of each effect wins, they don't add up.

## Who it serves

- **Huge long-term projects.** The pyramid is never finished: more layers, better blocks, more power.
- **Being near the group.** A big beacon at the shared base is something one player builds and everyone stands in.
- **Miners and builders.** A small diamond beacon carried to a dig site is a strong, short-lived Haste boost.

## Design lens

- **MDA:** build up a pyramid, then decide what it does: lots of range, or strong effects close in. The feelings are **pride** (a landmark you built) and **ownership** (you chose its setup).
- **Lodestar:** "Progress is shared by building and giving" is the beacon's whole point. Making it scale gives the late game a project with "Always a next horizon".
- **Economy:** turns bulk metal from late-game farms into a shared good. Copper, iron and gold get a use that has no end; diamonds and Netherite a small, deliberate one. Nothing makes or drains Emeralds.
- **Snowball:** helps everyone in range. Players who are behind gain the most, if they stay near the group.
- **Optimise the fun out:** the efficient play is one big shared beacon at the hub, plus small portable ones for projects. That's the behaviour we want.
- **Presence:** high, a landmark with a beam. Its depth (a whole screen of choices) fits a late-game centrepiece.
- **Skill floor and ceiling:** one click gives a working beacon. Fitting several overlapping beacons together is the optional depth.
- **Hypothesis:** see [What counts as fixed](#what-counts-as-fixed).
- **Degenerate strategies to watch:**
  - **Uncapped Strength and Resistance near a Village** make its level-up raids, and any later fight near a big beacon, easy. Accepted: beacons are late game and cost a lot of blocks. Later arenas can switch beacon effects off inside them.
  - **Very high Speed or Jump Boost** is unpleasant, but it's the beacon owner's choice, and anyone can open the beacon and turn it down.

## Settings

`config/superawesomecraft/beacons.json`: the power of each block, the base range, the cost of each step and the most layers counted. Read on start and `/reload`, like the other settings files.

## Playtest log

- `beacon_placed`: who placed a beacon, and where. The beacon remembers its placer, and the other beacon events carry it as `placer`.
- `beacon_changed`: when someone adds or takes off a level, with the beacon's position, dimension, layers, power, range and running effects, the effect clicked and `added`.
- `beacon_power`: a world event whenever a beacon's pyramid power changes (built, upgraded or damaged), with the same fields.
- `beacon_seconds`: a counter per player, 4 for each pulse of beacon effects they get, in the usual snapshots. `beacon_seconds_others` counts the same for beacons someone else placed, which is what "They're shared" needs.

`tools/playtest/events.py` turns these into the three goals above.

Fields are listed in [tools/playtest](../../../tools/playtest/README.md).
