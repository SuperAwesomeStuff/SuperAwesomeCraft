# Season 1 day and night

## The problem

From the first solo playtest (0.7.0, about 11 hours):

- **Surface mobs never mattered,** because sleeping skipped every night.
- **Armour went unenchanted,** partly because nothing on the surface pushed back.
- **Taking sleep away alone would be a tax,** mostly on explorers.

## How it works

- **Sleep doesn't skip the night.** The `players_sleeping_percentage` rule is set to 101 once per world, so a server can change it back. Beds still set your spawn.
- **Phantoms are off,** through the `spawn_phantoms` rule, also set once per world. Without sleep, players who never use a bed would get them.
- **Daytime is 50% longer:** 15 minutes, with the night still 10. Villager work follows the clock, and a Market day is one full day of 25 minutes.
- **Night has a reason to go out:** the Hunt monsters at night [quest](villages/README.md#quests).

Terraria's night (15 minutes of day, 9 of night) works because it has its own enemies and events. Minecraft's night needs content too, or it's only a tax.

## What counts as fixed

- Players **fight on the surface:** overworld mob kills go up from the solo run's 390 in 11 hours. At most 211 of those were Overworld monsters, caves included, so compare surface kills with 19 for each hour played, in any dimension.
- **Protection gets used:** at least some armour carries one by the time players reach the Nether.
- **Nobody turns sleeping back on.** If they do, the night needs more content or a shorter length.

## Settings

`day-and-night.json`: `day_length` (1.5, from 1 to 4, where 1 is vanilla).

## Code

`daynight/DayNight` for the clock, and `Tweaks.applyWorldDefaults` for the two rules.
