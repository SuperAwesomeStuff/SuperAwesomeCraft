group: Gameplay
icon: minecraft:beacon
redirects: Resistance > Resistance

{{about This article is about beacons in Super Awesome Craft. For the vanilla block, see [[mc:Beacon|Beacon]] on the Minecraft Wiki.}}

{{picture beacon.webp|A full 4-layer pyramid, with a layer each of iron, gold, emerald and diamond.}}

A **beacon** is a [[mc:Block|block]] that gives nearby players [[mc:Effect|status effects]]. Every block in its pyramid gives it power, which is spent on effects and range. There is no limit on the number of effects or on their levels.

Its recipe, its beam and the way overlapping beacons work are the same as in vanilla.

## Power

| Block | Power | Full 4-layer pyramid |
| --- | ---: | ---: |
| {{icon copper_block}}[[Block of Copper]], at any stage of oxidation | 1 | 164 |
| {{icon iron_block}}[[Block of Iron]] | 1 | 164 |
| {{icon gold_block}}[[Block of Gold]] | 2 | 328 |
| {{icon emerald_block}}[[Block of Emerald]] | 4 | 656 |
| {{icon diamond_block}}[[Block of Diamond]] | 8 | 1,312 |
| {{icon netherite_block}}[[Block of Netherite]] | 32 | 5,248 |

Blocks can be mixed freely. [[Cut Copper]] doesn't count. A pyramid can have up to 6 layers. Layer *n*, counted from the top, takes:

{{formula
blocks = (2 × n + 1)^(2)
}}

The 6 layers take 9, 25, 49, 81, 121 and 169 blocks, which is 454 in total.

## Effects

The first effect is free at level I. Each further effect, and each extra level of any effect, costs 100 power:

{{formula
cost = 100 × (total levels of all effects − 1)
}}

- [[Speed]], [[Haste]], [[Jump Boost]], [[mc:Strength|Strength]], [[mc:Regeneration|Regeneration]] and [[mc:Resistance|Resistance]] can have any level.
- [[Fire Resistance]], [[Night Vision]], [[Invisibility]] and [[Slow Falling]] only have level I.

### Range

The range in blocks grows by 1 for each point of power that isn't spent:

{{formula
range = 20 + power − 100 × (working levels − 1)
}}

A full 4-layer gold pyramid can give Haste II with a range of 248 blocks, or Haste III and Speed I with a range of 48.

If a pyramid loses blocks, the range shrinks first. After that, the most recently added levels turn off. They return when the power does. Levels that are turned off don't cost any range.

{{formula
working levels = min(total levels, ⌊{power / 100}⌋ + 1)
}}

### Resistance

Each level of [[mc:Resistance|Resistance]] removes 20% of the damage that is left, so it never makes a player immune:

{{formula
damage taken = damage × 0.8^(level)
}}
This applies to Resistance from every source, including the [[mc:Potion of the Turtle Master|Potion of the Turtle Master]].

| Level | Damage blocked |
| --- | ---: |
| I | 20% |
| II | 36% |
| III | 49% |
| IV | 59% |
| V | 67% |
| VI | 74% |
| X | 89% |

## Screen

{{picture beacon-screen.webp|Haste III and Speed I on a pyramid with 313 power. They cost 300, so 13 is left and the range is 33 blocks.}}

The screen shows every effect. Left-clicking an effect adds a level, and right-clicking removes one. The number on the icon is its level, and it is red while the beacon has too little power for it. The bottom of the screen shows the power that is left and the range.

Changing effects is free and doesn't need an ingot or gem. Any player can change any beacon.
