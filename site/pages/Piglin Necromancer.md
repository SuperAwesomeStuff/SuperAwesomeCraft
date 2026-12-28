group: Mobs
icon: superawesomecraft:necromancer_head
redirects: Necromancer, Piglin Necromancer's Head > Drops, Hex > Hex, Beam > Beam, Worshipper > Shield

{{infobox
picture: piglin-necromancer.webp
[[mc:Health|Health points]]: 200, and 75 more for each extra player
[[mc:Armor|Armor points]]: 6
Behavior: [[mc:Boss|Boss]]
Spawn: [[Nether Arena]]
}}

The **piglin necromancer** is a [[mc:Boss|boss]] who leads a horde of [[piglin]]s in the [[Nether Arena]]. Defeating him lights the way home and gives players a [[Soul Flint and Steel]], which opens ordinary [[nether portal]]s.

## Spawning

The necromancer is in the arena when the first player arrives. The fight begins when a player goes down into the yard or hurts one of his worshippers.

If every player dies or leaves, the fight pauses. When a player returns, the current wave starts over, and he keeps the health he had. He stays dead once he has been defeated, until players [[#Summoning|summon]] him.

## Behavior

The fight has three waves. The necromancer floats under the dome over the portal while piglins attack in the yard. The boss bar is blue while he has a shield, red while he can be hurt, and white while he can't be reached.

His piglins attack players who wear gold armor. Up to four of the arena's towers have piglins with [[crossbow]]s on them.

### Shield

A shield protects the necromancer from all damage. Zombified piglins, called worshippers, stand in the red circles and keep it up. They don't fight back. When all of them are dead, the shield breaks and he falls into the yard, where he can be hurt. He lies stunned for 3.5 seconds.

In each of the first two waves he can lose a third of his health. He then can't be hurt until the next wave, which starts with new worshippers. It begins 8 seconds after the last piglin in the yard has died, or after about a minute if some are still alive. In the third wave he can be killed.

If a player hurts him from somewhere he can't reach, he moves away through smoke.

### Hex

A purple circle appears under a player and explodes after 2.6 seconds. It is 9 blocks wide in the first wave, 11 in the second and 13 in the third. Players who stand close together share one circle. It deals 14 [[damage]]. Another hex aims at the nearest block that players have placed.

Hexes break blocks that players place on the island during the fight, and the blocks drop as items. They don't break the arena, containers or [[grave]]s. Blocks that are left when the fight ends are safe.

### Beam

{{picture necromancer-beam.webp|The beam in the first wave.}}

A thin red line shows where the beam will go. A beam 3.5 blocks wide follows, then moves after the nearest player for 1.4 seconds. It deals 6 damage every half second and ignores armor. It moves at 3 blocks per second, and a walking player at 4.3. Solid blocks stop it, and it reaches 60 blocks. In the second wave another beam follows quickly, aimed ahead of the player. In the third wave two follow.

{{picture necromancer-three-beams.webp|Three beams at once, against a larger group.}}

### Raising the dead

The necromancer raises his arms, and [[zombified piglin]]s climb out of the ground near players or where piglins have died.

### Death

When he dies, the necromancer casts one last hex over 8 seconds. It grows to 72 blocks wide and covers most of the island. Its damage depends on the distance *d* from the middle, in blocks:

{{formula
damage = 28 − 0.5 × d
}}

This is 28 in the middle and 10 at the edge. Players can escape up to the portal, down into the rooms or to the far end of the yard.

## Group size

The fight is harder with more players. In these formulas, *n* is the largest number of players who have been alive in the arena at once, *w* is the wave from 1 to 3, and *a* is the number who are alive now.

{{formula
health = 200 + 75 × (n − 1)
piglins in a wave = 4 + w + 2 × (n − 1)
worshippers = min(16, 2 × w + n + 1), rounded up to an even number
piglins on the towers = min(4, w + 1 + ⌊{n − 1 / 2}⌋)
hexes at once = ⌊{a + 1 / 2}⌋
beams at once = min(3, ⌊{a + 2 / 3}⌋)
}}

Piglins arrive one at a time, every 2.25 seconds, while there are fewer than 6 + 2 × *n* in the yard.

| Players | Health | Piglins in each wave | Worshippers in each wave | On the towers in each wave |
| ---: | ---: | --- | --- | --- |
| 1 | 200 | 5, 6, 7 | 4, 6, 8 | 2, 3, 4 |
| 2 | 275 | 7, 8, 9 | 6, 8, 10 | 2, 3, 4 |
| 3 | 350 | 9, 10, 11 | 6, 8, 10 | 3, 4, 4 |
| 4 | 425 | 11, 12, 13 | 8, 10, 12 | 3, 4, 4 |
| 6 | 575 | 15, 16, 17 | 10, 12, 14 | 4, 4, 4 |
| 8 | 725 | 19, 20, 21 | 12, 14, 16 | 4, 4, 4 |
| 10 | 875 | 23, 24, 25 | 14, 16, 16 | 4, 4, 4 |

| Players alive | Hexes at once | Beams at once |
| --- | ---: | ---: |
| 1–2 | 1 | 1 |
| 3 | 2 | 1 |
| 4 | 2 | 2 |
| 5–6 | 3 | 2 |
| 7–8 | 4 | 3 |
| 9–10 | 5 | 3 |

## Drops

Every player who fought receives a Piglin Necromancer's Head and a Soul Flint and Steel each time he is defeated. Players who are dead or offline receive theirs when they return. The head can be placed or worn.

He also drops one [[soul lantern]].

## Summoning

{{picture necromancer-ritual.webp|The ritual that summons him.}}

After the necromancer has been defeated, players can summon him by placing a [[soul lantern]] in the middle of each of the four red circles. While a player holds a soul lantern in the arena, souls rise from the circles that still need one.

A teal circle then closes in on the platform for 8 seconds. It deals no damage. Breaking a lantern during this time cancels the ritual. It also stops if every player leaves the island. The lanterns are used up, and the first wave begins.

The fight and the rewards are the same as the first time. The portal home stays lit. He can't be summoned in [[Peaceful]] difficulty.
