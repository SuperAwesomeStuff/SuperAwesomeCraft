# Season 1 getting around

Horses, minecarts, fishing rods with Grapple, and the Armored Elytra. Getting home and to friends is on [teleportation](../teleportation/README.md). Background: [horses](../../research/horses-and-mounts.md), [minecarts](../../research/minecarts-and-rails.md), [grapples](../../research/gliders-and-grapples.md), [Armored Elytra](../../research/armored-elytra.md).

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
- **Ender Pearls and the [Potion of Teleportation](../teleportation/README.md) bring the mount,** whatever animal it is, with everyone on it. If several players share one, only the front rider brings it. Boats and minecarts stay behind, and portals and Chorus Fruit are vanilla's.
- **The mount never stays behind. Rider and mount arrive together, where it has room.** A small bedroom won't do: indoors it needs space to walk around, about a 5 by 5 room. If it doesn't have that, they arrive at the nearest place outdoors that a player could walk to, through doors and up ladders, within 16 blocks. If there is none, it's the nearest place indoors, or if they're sealed in, the nearest place on the surface (in the Nether, the nearest cave, even through a wall). If none of those exist, it's the first place straight up from where they meant to go, on top of water too. From below the Nether's roof, the top of it comes last, after straight down, because it's hard to get off. Iron doors only count as a way outdoors, so a pearl thrown at a vault's door doesn't get anyone inside. That keeps them off roofs, and nobody's horse is left thousands of blocks away. If the mount fits in a small room and the other place is no closer than it already was, they arrive in the room, so a pearl doesn't take them backwards.
- **In water:** they arrive in it if it's shallow, and on the shore if the rider would be under water and come off, which they don't on a Skeleton Horse or a Camel Husk. A Nautilus dries out on land, and an undead one burns in the sun, so they only come along to water. With none within 16 blocks, the player goes alone. That's the only exception.
- **A saddled horse stays put** when nobody rides it. It can still be pushed, led and tempted.
- **Everything else is vanilla:** taming, armour, chests, step height and other mounts.

## Minecarts

- **Normal minecarts use the experimental physics,** including the chest, hopper, furnace, TNT and command block versions and carts already in the world. The speed limit starts at 1000, so the track decides how fast they go. A fully powered line reaches about 73 blocks a second.
- **Classic minecarts keep vanilla's old physics,** for technical builds. They're crafted from 5 Copper Ingots, combine with a chest, hopper, furnace or TNT, and have a copper tint. Breaking one drops a classic cart.
- **Powered rails** cost 6 Copper Ingots, a Stick and Redstone Dust for 6.

## Fishing rods

Every rod is charged like a bow, so how far the bobber goes is up to the player.

- **Hold use to wind up, release to cast.** A tap goes 12 blocks, about vanilla's best. The reach grows evenly from there and is full after a second. Charging slows the player, as drawing a bow does.
- **Full reach:** 24 blocks, 32 with Grapple I and 40 with Grapple II.
- **The same cast always flies the same arc.** There is no drag, no random spread and nothing from the player's own movement. At 45° the bobber comes back to the height it left from one full reach away. Straight up, it rises half the reach.
- **In water it's vanilla's bobber again.** Reeling in is vanilla's too, but that click has to end before the next charge starts.

### Grapple

An [enchantment](../enchanting/README.md#new-enchantments) for climbing a steep slope or hanging from a cave's ceiling to mine. It isn't meant for crossing the map.

- **The hook sticks to the first block it touches,** and holds the player at the rope's length. They swing, and the movement keys push the swing. Water and mobs work as with any rod.
- **Jump climbs, sneak lowers, use lets go,** as on scaffolding. The rope moves 4 blocks a second at level I and 6 at level II, and lets out as far as the rod casts.
- **The line bends at block corners,** up to 8 times, and the rope holds the player from the nearest bend. It straightens when they swing or climb back past the corner. Everyone sees the bends. Odd shapes like fences are approximate.
- **A new press of jump within 2.5 blocks of the hook,** or of a top edge the line bends over, hops up over the edge, still on the rope. A missed hop is caught.
- **Holding jump up to a bend** carries the player over a top edge or round a corner, so a hook far back on a cliff's top still gets them up. It also takes them up a step that the rope pulls them against, and over a fence along the edge. Once a leap to the top starts, letting go of jump doesn't stop it. It needs room for them to stand up there.
- **One hook until you land.** Letting go takes the hook back at once, but a Grapple rod can't charge again until the player is on the ground, in water, on something climbable or riding. Swapping rods doesn't get round it.
- **No fall damage on the rope,** and no gliding: an Elytra doesn't open there, and hooking a block while gliding ends the glide. After letting go, falls hurt as usual.
- **Cobwebs catch anyone on the way down,** as in vanilla. Lowering through one takes nearly half a minute, and letting go of sneak in it doesn't stop the sinking until the rope is tight again. That's intended. Climbing through one goes 4 blocks a second at both levels.
- **On a mount the rope does nothing.** It holds again from wherever the rider gets off.
- **The rope also lets go** if the hooked block is gone, or if the player teleports.
- **Letting go costs 1 durability.**

Landing between hooks is what keeps it from replacing every other way up, along with a cast that rises only half as far as it reaches. [Earlier versions](../../dropped.md#earlier-grapples) had neither limit.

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

`minecarts.json` has `max_speed` (1000). The horse changes and cart physics have no switch, because the client has to agree with the server on both or mounts and carts stutter. The rope runs on the player's own client for the same reason.

## Watch in the playtest

- **Fast carts loading chunks** faster than the server can generate them.
- **Rail lines nobody shares.**
- **Grapple making climbing trivial again,** or the Nether's ceiling a road. It should get players up cliffs without being the first thing they reach for everywhere. `grapple_hooks` counts how often it sticks.
- **Fishing feeling worse** with a charge on every cast.
- **Classic and normal carts getting mixed up.**

## Code

`mount/`, `cart/`, `fishing/RodCast` (reach and arc), `RodWindUp` (the animation), `enchanting/Grapple` and `elytra/ArmoredElytra`, with their mixins. `enchanting/GrappleLine` works out where the line bends, on the server for everyone to see and again on the rider's client, where `GrappleRopeClient` moves the player on the rope and `GrappleHop` takes them over edges. The Armored Elytra keeps its chestplate in the `superawesomecraft:armored_elytra` component.
