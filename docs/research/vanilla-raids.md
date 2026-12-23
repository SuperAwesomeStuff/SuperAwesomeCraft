# Research: How vanilla raids work (Java 26.3)

**Status:** level-up raids are built, see [Season 1 Villages](../season-1/villages/README.md). Open: bigger raids in a later Season. Checked November 2026 against decompiled Java 26.3 (Mojang mappings, not public). `Raid.java` and `Raids.java` are in `net/minecraft/world/entity/raid/`. Unless a link says otherwise, facts come from that code.

## Starting a raid

1. **Bad Omen.** The Ominous Bottle is the only thing in 26.3 that applies it. It gives level I to V for `EFFECT_DURATION = 120000` ticks (100 minutes). Killing a captain no longer does.
2. **Raid Omen.** Bad Omen converts when a non-spectator player is in a village, the difficulty isn't Peaceful, and any raid there is below omen level 5. It gives the same level for 600 ticks (30 s) and stores the player's position. Milk or death cancels it ([Raid Omen][omen]).
3. **The raid.** On Raid Omen's last tick, `Raids.createOrExtendRaid` runs at the stored position. A 300-tick (15 s) countdown fills the bar, then wave 1 spawns.

- **A village** here (`ServerLevel.isVillage`) means the position is within 1 chunk section of a section holding a claimed bed, job site or bell.
- **It refuses** for spectators, with the `raids` game rule off, or where the environment attribute `CAN_START_RAID` is false. The wiki says that rules out only the Nether ([Raid][raid]).
- **The centre** is the average position of claimed village points of interest within 64 blocks of the stored position, or that position if there are none.
- **An active raid within 96 blocks is reused.** `absorbRaidOmen` adds the new omen levels, up to 5, even while it's running. A second player can push a raid's level up, which can add the bonus wave.

**Bottle sources.** Pillager captains outside a raid always drop one, at a random level I to V. Raid captains and vindicator captains drop none. Trial chamber vaults hold levels I to II, ominous vaults III to V. The wiki gives 16.5% and 13.9% per vault ([Ominous Bottle][bottle]). *Unverified:* those two percentages.

## What the omen level changes

| Level | Bonus wave | Weapon enchant odds |
|---|---|---|
| I | no | 0% |
| II | yes | 10% |
| III | yes | 25% |
| IV | yes | 50% |
| V | yes | 75% |

The Hero of the Village level matches the raid's final omen level (the wiki says the starting level). The omen level doesn't change how many raiders a normal wave has.

- **Vindicators** get Sharpness I on a successful roll, or II in waves above 5.
- **Pillagers** get Quick Charge I in waves 4 to 5 and II above that. In waves 1 to 3 a successful roll does nothing.
- **Evokers, witches and ravagers** get nothing.

## Waves

`getNumGroups` gives **Easy 3, Normal 5, Hard 7**, fixed when the raid is created. At omen II or higher, one bonus wave repeats the last wave's counts. There are 15 seconds between waves.

Base count per wave (`spawnsPerWaveBeforeBonus`):

| Raider | W1 | W2 | W3 | W4 | W5 | W6 | W7 |
|---|---|---|---|---|---|---|---|
| Pillager | 4 | 3 | 3 | 4 | 4 | 4 | 2 |
| Vindicator | 0 | 2 | 0 | 1 | 4 | 2 | 5 |
| Evoker | 0 | 0 | 0 | 0 | 1 | 1 | 2 |
| Witch | 0 | 0 | 0 | 3 | 0 | 0 | 1 |
| Ravager | 0 | 0 | 1 | 0 | 1 | 0 | 2 |

**Random extras per wave** (`getPotentialBonusSpawns`):

- **Pillagers and vindicators:** +1 at 25% on Easy, +0 or +1 on Normal, +0 to +2 on Hard.
- **Witches:** +0 or +1 on Normal and Hard, but not in waves 1, 2 or 4.
- **Ravagers:** +0 or +1 on Normal and Hard, in the bonus wave only.
- **Evokers:** never.

**Riders** come on top of these counts. In wave 5 each ravager carries a pillager. From wave 7 the first carries an evoker and the rest carry vindicators. No other wave has riders.

**Raiders in a whole raid** (riders counted, worked out from the tables):

| Difficulty | Without bonus wave | With bonus wave | Largest wave |
|---|---|---|---|
| Easy | 13 to 19 | 17 to 25 | 5 to 7 |
| Normal | 32 to 44 | 42 to 58 | 11 to 14 |
| Hard | 53 to 85 | 67 to 106 | 14 to 21 |

**The captain** is the wave's first vindicator, otherwise its first evoker or pillager. The ominous banner always drops.

## Winning, losing and stopping

- **Victory:** every wave is spawned and no raiders are alive, plus 40 ticks (`POST_RAID_TICK_LIMIT`).
- **Loss:** the centre stops being a village after at least one wave, and no village section lies within 2 sections to move to. That means every nearby bed, job site and bell is unclaimed or destroyed.
- **Timeout:** at `RAID_TIMEOUT_TICKS` (48000, 40 minutes of the centre chunk being loaded) the raid stops with no result. Leftover raiders stay ([Raid][raid]).
- **Other stops:** Peaceful difficulty, the `raids` rule turned off, or more than 5 failed searches for a spawn spot.
- **Spawn spots** lie on a ring round the centre that shrinks during the countdown, and are allowed inside the village only in the last 7 seconds. The ground must suit a ravager and be within 96 blocks vertically.

## Range and tracking

- **96 blocks** (`VALID_RAID_RADIUS`, a sphere) decides who sees the bar and which raid a position belongs to.
- **Raiders leave the raid** at 112 blocks from the centre, on changing dimension, or after a long time idle outside the village.
- **The bar** shows the wave's remaining health. At 2 raiders or fewer its title gives the number left.
- **The horn** plays to everyone on the bar and sounds from the spawn's direction.
- **Patrols and outpost illagers don't join.** Only `Raid.joinRaid` sets the flag that allows it.

## Block damage

Raiders never mine or blow up blocks. Ravagers break leaves they bump into and trample crops. Vindicators break doors on Normal and Hard during a raid, taking at least 240 ticks (12 s) each. All need `mobGriefing`. *Unverified:* that the door goal checks that rule.

## Hero of the Village

- **Who gets it:** only players who killed a raider, for 48000 ticks (40 minutes). A hero who is offline or in another dimension at the moment of victory gets nothing (*approximate,* read from the code). In vanilla, a player who only built the defences gets nothing.
- **Discount:** `max(1, floor((0.3 + 0.0625 × amplifier) × baseCount))` off each trade's first cost, with every villager. That's 30% at level I, then 36.25%, 42.5%, 48.75% and 55% at V ([Hero of the Village][hero]).
- **Gifts:** a villager who sees a hero throws a profession-based item, then waits 600 + `nextInt(6001)` ticks (30 s to 5.5 minutes).

[raid]: https://minecraft.wiki/w/Raid
[omen]: https://minecraft.wiki/w/Raid_Omen#Effect
[bottle]: https://minecraft.wiki/w/Ominous_Bottle
[hero]: https://minecraft.wiki/w/Hero_of_the_Village
