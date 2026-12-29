group: Gameplay
icon: minecraft:saddle
redirects: Donkey, Mule

{{about This article is about the changes to horses in Super Awesome Craft. For everything else, see [[mc:Horse|Horse]] on the Minecraft Wiki.}}

{{infobox
picture: horses.webp
[[mc:Health|Health points]]: 15–30
Speed: 7.55–14.57 blocks per second
Jump height: 3.1–5.92 blocks
Breeding items: [[Carrot]];;[[Apple]];;[[Golden Carrot]];;[[Golden Apple]]
}}

**Horses**, **donkeys** and **mules** are rideable [[mc:Mob|mobs]]. Each one is faster than a [[Sprinting|sprinting]] player, who moves at 5.6 blocks per second, and can jump at least 3 blocks high.

## Speed and jumping

The best possible horse is the same as in vanilla, but the slowest is much faster.

| | Lowest | Lowest in vanilla | Highest |
| --- | ---: | ---: | ---: |
| Speed attribute | 0.175 | 0.1125 | 0.3375 |
| Speed in blocks per second | 7.55 | 4.86 | 14.57 |
| Jump strength | 0.7 | 0.4 | 1 |
| Jump height in blocks | 3.1 | 1.15 | 5.92 |
| Health | 15 | 15 | 30 |

The speed attribute times 43.17 is the speed in blocks per second.

A wild horse's speed and jump strength are rolled as in vanilla and then moved into the smaller range:

{{formula
value = lowest + (highest − lowest) × {vanilla roll − lowest in vanilla / highest − lowest in vanilla}
}}

Wild horses average about 11 blocks per second. Wild donkeys always have the lowest speed and jump strength, and can be bred up to the highest.

{{picture horse-speed.webp|A horse that runs at 13 blocks per second.}}

While a player rides, the number above the jump bar shows the animal's top speed in blocks per second.

## Breeding

Ordinary carrots and apples work as well as the golden ones. A foal's speed, jump strength and health are each worked out from the parent that is better at it:

{{formula
foal = better parent + 0.3 × (highest − lowest) × ({r₁ + r₂ + r₃ / 3} − 0.5)
}}

r₁, r₂ and r₃ are random numbers between 0 and 1. A foal therefore differs from its better parent by at most 15% of the range:

| | Largest difference |
| --- | ---: |
| Speed | ±1.05 blocks per second |
| Jump strength | ±0.045 |
| Health | ±2.25 |

Small differences are more likely than large ones, and each value has an even chance of being better than in both parents, unless the better parent is already close to the highest value. If a result is past the end of the range, it is moved back inside by the same distance. In vanilla, a foal is centered on the average of its parents instead.

## Behavior

- A horse with a [[mc:Saddle|saddle]] stays where it is when nobody rides it. It can still be pushed, led and tempted with food.
- A ridden horse passes through [[leaves]].
- A ridden horse is teleported with its rider by an [[mc:Ender Pearl|ender pearl]] or a [[Potion of Teleportation#Mounts|Potion of Teleportation]]. If the horse doesn't have enough room at the destination, both arrive nearby. This also works with other animals that can be ridden. The pearl's damage is only dealt to the player who threw it.
