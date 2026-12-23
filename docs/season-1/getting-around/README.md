# Season 1 getting around

Horses, minecarts and the Armored Elytra. Getting home and to friends is on [teleportation](../teleportation/README.md). Background: [horses](../../research/horses-and-mounts.md), [minecarts](../../research/minecarts-and-rails.md), [Armored Elytra](../../research/armored-elytra.md).

## The problem

- **Almost nobody used a travel tool in September 2026.** Seven players walked 130 km and sprinted 82 km. They rode 13 km by boat and 3.5 km by horse, nearly all of that one player, and nothing by minecart or Elytra.
- **Horses aren't worth the trouble.** A wild one can be slower than sprinting, only 3.6% reach 80% of the speed range, and the speed can't be seen. Ridden horses get stuck in leaves.
- **Minecarts are slow** (8 blocks a second), and powered rails cost gold.

## What counts as fixed

- **Players ride.** Horse and minecart distance together reach at least a quarter of walking and sprinting distance.
- **Most players own a horse.** At least half ride one for more than 2 km.
- **Someone builds a rail line** of at least 200 rails between two places people go.

## Horses, donkeys and mules

- **Higher floor, same ceiling.** Every one has at least **7.55 blocks a second** (sprinting is 5.6) and a **3.1-block jump**. The ceiling stays 14.6 and 5.9, and health is vanilla.
- **Wild horses** roll the vanilla way, squeezed into that range. The average is about 11 blocks a second. Donkeys and mules start at the floor and can be bred to the top.
- **Breeding** works with plain carrots and apples too. A foal's stats centre on its better parent, give or take 15% of the range, so about half beat both parents.
- **The number above the bar** while you ride is the horse's top speed in blocks a second.
- **Ridden mounts pass through leaves,** after Leaf Me Alone.
- **A saddled horse stays put** when nobody rides it. It can still be pushed, led and tempted.
- **Everything else is vanilla:** taming, armour, chests, step height and other mounts.

## Minecarts

- **Normal minecarts use the experimental physics,** including the chest, hopper, furnace, TNT and command block versions and carts already in the world. The speed limit starts at 1000, so the track decides how fast they go. A fully powered line reaches about 73 blocks a second.
- **Classic minecarts keep vanilla's old physics,** for technical builds. They're crafted from 5 Copper Ingots, combine with a chest, hopper, furnace or TNT, and have a copper tint. Breaking one drops a classic cart.
- **Powered rails** cost 6 Copper Ingots, a Stick and Redstone Dust for 6.

## Armored Elytra

Without it nobody wears a chestplate late in the game. It looks and feels like the Armored Elytra mod.

- **Combine** an Elytra and any chestplate at the anvil, free. It glides, and has the chestplate's armour and enchantments.
- **Split** it at the grindstone. Both halves come back as they are now.
- **Each half keeps its own wear, enchantments and repair material.** Hits wear the chestplate and flying wears the wings. A broken half stops on its own, and the bar shows the more worn one.
- **It can't be enchanted while combined.** Split it, change a half, and combine again.
- A Netherite chestplate makes it fireproof, and a gold one calms Piglins.

## Locator bar

Each player's waypoint is drawn as their face instead of a coloured dot.

## Settings

`minecarts.json` has `max_speed` (1000). The horse changes and cart physics have no switch, because the client has to agree with the server on both or mounts and carts stutter.

## Watch in the playtest

- **Fast carts loading chunks** faster than the server can generate them.
- **Rail lines nobody shares.**
- **Classic and normal carts getting mixed up.**

## Code

`mount/`, `cart/` and `elytra/ArmoredElytra`, with their mixins. The Armored Elytra keeps its chestplate in the `superawesomecraft:armored_elytra` component.
