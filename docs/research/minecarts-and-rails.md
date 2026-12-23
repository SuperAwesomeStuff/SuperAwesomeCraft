# Research: Minecarts and Rails

**Status:** built, see [Season 1 getting around](../season-1/getting-around/README.md). Checked November 2026 for Java 26.3 against minecraft.wiki, Mojang's changelogs, Mojira and the Express Carts source.

## The Minecart Improvements experiment

An experimental data pack, `minecraft:minecart_improvements`, added in 24w33a (1.21.2) and off by default ([wiki](https://minecraft.wiki/w/Minecart_Improvements)).

- **Status:** still experimental in late 2026. The 26.1, 26.2 and 26.3 changelogs mention no change. If Mojang ships it, every vanilla cart changes physics, and technical builds break with it.
- **Speed limit:** the `max_minecart_speed` game rule defaults to 8 blocks/s and goes up to 1000. It exists only in worlds with the experiment on.
- **Track following:** carts stay on the rail at speed and corner smoothly. `NewMinecartBehavior.stepAlongTrack` splits movement into sub-steps, so server work per tick grows with speed.
- **Slopes:** carts keep vertical momentum, no longer snap to the block centre when landing, and collide with blocks on slopes instead of passing through them.
- **Riders:** the "Rotate with Minecarts" option only works in worlds with the experiment. Dismounting puts the player in front of or on top of the cart. Activator rails eject players at a different block than in vanilla (Express Carts issue #11).
- **Choosing the physics:** `AbstractMinecart.useExperimentalMovement(Level)` reads the level's feature flags and picks the old or new `MinecartBehavior`. Server and client each decide on their own.
- **Interpolation:** the server sends `ClientboundMoveMinecartPacket` with lerp steps. A client that built the cart with `OldMinecartBehavior` can't use that packet.

Known bugs in the new physics:

- [MC-275756](https://mojira.dev/MC-275756): rotation stutters when a cart lands on diagonal rails.
- [MC-275628](https://bugs.mojang.com/browse/MC-275628): carts derail on downward rails above a certain speed.
- [MC-276602](https://bugs.mojang.com/browse/MC-276602): fast carts fail to re-rail.
- [MC-275819](https://bugs.mojang.com/browse/MC-275819): carts lose momentum when derailing downhill.

Above roughly 20 to 30 blocks/s, sending chunks becomes the limit.

## Mixing both physics in one world

[Express Carts](https://github.com/Seercat3160/express-carts) (MIT, Fabric, server-side) shows it can be done per cart.

- A mixin on `AbstractMinecart` makes `useExperimentalMovement` true for its own cart only. A matching mixin on `CollisionContext` does the same check.
- A mixin on `NewMinecartBehavior.getMaxSpeed` sets the speed per cart, without the game rule. It can scale the speed by the block under the rail.
- It runs on the server only, so it skips the lerp packet and its carts use ordinary entity movement on the client. Interpolating them properly needs the client to choose the same physics.

## Vanilla powered rails

From the [Powered Rail](https://minecraft.wiki/w/Powered_Rail) and [Minecart](https://minecraft.wiki/w/Minecart) pages.

- **Recipe:** 6 gold ingots, 1 stick and 1 redstone dust make 6 rails. Mineshaft chest minecarts hold 1 to 4 (27.1% chance).
- **Power:** a rail passes power along up to 8 connected powered rails, so one source lights 17. The check only matches the same block type, so a second kind of powered rail won't chain with the first.
- **Speed cap:** old-physics carts are capped at 8 blocks/s per axis (0.4 blocks/tick), about 11.3 on diagonals.
- **Boost:** about 0.06 blocks/tick each tick. An unpowered rail brakes a cart, usually within one block.
- **Spacing on flat track:** an occupied cart needs one powered rail every 34 blocks to hold 8 blocks/s. Empty carts need about 1 in 8, and full chest carts 1 in 6. Uphill, occupied carts need 1 in 3, and chest carts need every rail powered.
- **Cost:** a flat passenger line needs roughly 27 gold per kilometre. Copper is roughly ten times easier to get than gold ([Copper Ore](https://minecraft.wiki/w/Copper_Ore), [Gold Ore](https://minecraft.wiki/w/Gold_Ore)).
- Mojang has added no copper rail in any version through 26.3.

## What depends on the old physics

- Hopper and chest minecart item lines and unloaders.
- Minecart logic and timing builds that assume exactly 0.4 blocks/tick and the old snapping and bouncing.
- Stacking carts in one block, for entity cramming and for moving mobs and Villagers.
- TNT minecart cannons.
- Builds where carts pass through blocks on slopes and corners.
- Rail dupers. Pistons and slime can duplicate any rail, a new one included. `PushReaction.BLOCK` on a new rail would stop that.

Changing only the powered rail recipe breaks none of these.
