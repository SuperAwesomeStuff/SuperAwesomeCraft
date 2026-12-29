# Research: Gliders and Grapples

**Status:** the glider is on hold. Our Grapple is in [Season 1 getting around](../season-1/getting-around/README.md#grapple). Checked December 2026 for Java 26.3 against minecraft.wiki, mod sources and the 26.3 game jar (Mojang names).

## The gap a glider would fill

| Method | Blocks/s |
|---|---|
| Sprinting | 5.6 |
| Horse, best possible | 14.6 |
| Minecart on powered rail, old physics | 8.0 |
| Boat on blue ice | 72.7 |
| Happy ghast, ridden | 3.6 |
| Elytra, level | 30, sinking about 3, a 10:1 glide ratio |
| Elytra with rockets | 33.5 |

Speeds are from the wiki's [Transportation](https://minecraft.wiki/w/Transportation) page.

- Nothing off-road falls between the best horse and the Elytra. Ice boats need a built route.
- The [happy ghast](https://minecraft.wiki/w/Happy_Ghast) is slower than walking (4.3), so it is a flying platform for building, not travel. Its ridden speed comes from its `flying_speed` attribute.
- A glider at about 12 to 16 blocks/s with a 6 or 7:1 ratio would sit just above the best horse and at half the Elytra's speed.
- A [wind charge](https://minecraft.wiki/w/Wind_Charge) already launches a player about 6 blocks up, which is enough to take off from flat ground.

## Ways to build a glider

**A `minecraft:glider` item with lower gravity.** This needs only data.

- `LivingEntity.canGlideUsing` accepts any item with the `glider` and `equippable` components, in any equipment slot. `glider` is a flag with no settings.
- `LivingEntity.updateFallFlyingMovement` reads the `minecraft:gravity` attribute (default 0.08). Lower gravity scales speed and sink together, and the ratio stays near 10:1. By simulation, untested in game, gravity 0.04 gives 15 blocks/s forward and 1.5 down.
- Rockets ignore gravity, so any gliding player reaches about 33.5 blocks/s. Stopping that needs a mixin on `FireworkRocketItem.use`, or the weak glider becomes an Elytra.
- The lower gravity also applies while walking, so jumps go higher.
- A chest-slot glider competes with armour, as the Elytra does.

**A custom entity the player rides.** [Glide Away](https://github.com/Patbox/GlideAway) does this. It avoids the rocket and gravity problems and allows updrafts over campfires.

**A capped fall with walking-speed control.** Paragliders and Reliable Gliders do this. It is a safety and scouting tool, not travel.

Glide Away and Reliable Gliders reset the server's "above ground" counter each tick. Without that, the vanilla server kicks the player for flying.

| Mod (all up to 26.3) | Licence | Flight | Base recipe |
|---|---|---|---|
| [Glide Away](https://modrinth.com/mod/glide-away) | LGPL-3.0 | About 15 forward, 2.2 down *(untested)*. Rockets off by default | Sticks, wool, phantom membrane |
| [Hang Glider](https://github.com/Fuzss/hangglider) | MIT | About 8 forward, 1.9 down *(untested)* | Sticks and leather, iron framework |
| [Paragliders](https://github.com/Tictim/Paraglider) | GPL-3.0 | Sink capped at 1 block/s, stamina limit, updrafts over fire | 4 sticks, 3 leather *(unverified for 26.x)* |
| [Reliable Gliders](https://github.com/evanbones/Reliable-Gliders) | Code MIT, assets All Rights Reserved | Sink capped at 1 block/s, updrafts over fire | 2 phantom membranes, 3 leather, 3 sticks |

The [Elytra](https://minecraft.wiki/w/Elytra) has 432 durability and loses 1 per second of gliding.

## Grapples

- **Pull:** one yank toward the hook. It works with server-side velocity and needs no client physics.
- **Swing:** a rope you hang from. It needs client-side physics and a rope renderer, and is harder to keep in sync.
- **[Grapple in Enchancement](https://github.com/MoriyaShiine/enchancement)** (All Rights Reserved, so no code reuse, up to 26.3) is a pull on a fishing rod. Each yank is 0.2 × the offset to the bobber, capped at 4 × level blocks per axis, which is about 16 blocks/s per axis at level I. The line breaks past 64 blocks.
- **[Grappling Hook Mod](https://github.com/yyon/grapplemod)** (GPL-3.0, Forge, up to 1.21.1) is a swing. The rope is 30 blocks by default and snaps if stretched 5 blocks past its maximum. Its Fabric fork is [Skybound](https://modrinth.com/mod/grapplemod-skybound) (1.21.1). No 26.x Fabric build was found.
- **Terraria** gives [hooks](https://terraria.wiki.gg/wiki/Hooks) early and keeps [wings](https://terraria.wiki.gg/wiki/Wings) mostly for Hardmode.

Vanilla's own cast, simulated from the 26.4 code: about 12 blocks across at best, and nearly 30 straight up, because the throw gets faster the steeper it is.
