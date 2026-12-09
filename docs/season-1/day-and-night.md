# Season 1 day and night

**Status: Decided** (December 2026) and built in 0.9.0. From the first singleplayer playtest of 0.7.0 (about 11 hours). The numbers are a first pass.

## The problem

- **Surface mobs never mattered.** Sleeping skipped every night (one sleeper was enough, the group's usual multiplayer sleep pack), so the surface was safe all the time. The only fights were in caves, the Nether and raids.
- That's part of why **armour went unenchanted**: nothing on the surface pushed back, so Protection never seemed worth a slot ([enchanting measures](enchanting/README.md#playtest-measures), variety).
- Simply taking sleep away would make Minecraft's night (about 7 to 8 minutes in every 20) a tax, mostly on explorers, since builders work in lit, developed areas where few mobs spawn.

## What changes

- **Sleep doesn't skip the night.** The vanilla `players_sleeping_percentage` game rule is set to 101 once per world (a new world, or the first time 0.9.0 runs on an old one still at the mod's old value of 0), so a server can change it back. Beds still set your spawn. **Phantoms are off** (0.9.1, the `spawn_phantoms` game rule, set once per world): without sleep skipping the night, players who never use a bed would get them. The "went to bed" chat line only shows when sleeping can skip the night.
- **The day is 50% longer.** Daytime (sunrise to sunset) runs at two thirds of vanilla's speed, so it lasts 15 minutes instead of 10; the night is unchanged at 10. That's close to Terraria's 15 and 9. It's done with vanilla's own clock rate, which clients get too, so the sun moves smoothly. Setting: `day_length` in `config/superawesomecraft/day-and-night.json` (1 to 4, 1 is vanilla).
- **Things on the day's clock follow it.** Villager work and restocking follow the clock already. The Village Market's daily demand, which counts game time so sleeping can't skip it, now resets every 25 minutes (one whole day), not 20 (`trades.market_day_minutes`, moved for files still at 20).
- **Night has a reason to go out:** the **Hunt monsters at night** quest on the Village board (level 2, any monster on the Overworld's surface at night; [quests](villages/quests.md)). There's no "near the Village" night quest: lit, guarded Villages hardly ever see mobs close up, which is why the old kill-near-the-Village quests failed.

## Design lens

- **MDA:** a full working day, then a night you either light up and defend or go out into on purpose. Feelings: **tension** at dusk, **safety** you built yourself.
- **Lodestar:** night is shared. Lighting up and defending the Village is a group job (the Village pillar), and explorers get a reason to own good armour.
- **Borrowed:** Terraria's night works because it has its own enemies and events. Minecraft's night is mostly more of the same mobs, so it needs content (the night quest) or it's only a tax.
- **Skill floor:** builders near torches lose little. A new or weaker player can stay in until morning without missing more than a third of the clock.
- **Optimise the fun out:** the boring answer is to wait the night out indoors. The longer day keeps that from costing much, and the night quest pays for going out instead.

## What counts as fixed

Written before the playtest so it can fail:

- Players **fight on the surface**: overworld mob kills go up compared with the 0.7.0 solo run (390 kills in 11 hours, mostly in caves, the Nether and raids).
- **Protection gets used**: at least some armour carries a Protection-type enchantment by the time players reach the Nether.
- **Nobody turns sleeping back on** because nights feel like a chore. If they do, the night needs more content or a shorter length.

## Credits

Terraria's 15-minute day and 9-minute night ([CREDITS](../../CREDITS.md)).

## Code

`DayNight` (the clock rate and its settings), `Tweaks.applyWorldDefaults` (the sleep rule), `QuestTemplate.Place.SURFACE_AT_NIGHT`. Tests: `TweaksTests.theDayIsHalfAgainAsLong` and `everyRecipeIsUnlockedSleepDoesntSkipTheNightAndPhantomsAreOff`, and the night hunt part of `QuestTests.killsBreedingAndVisitsCount`.
