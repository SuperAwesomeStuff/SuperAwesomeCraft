# Research: Building our own corpse on Fabric 26.3

**Status:** built, see [Season 1 graves](../season-1/graves/README.md). Checked December 2026 against the decompiled Minecraft 26.3 code (Mojang names), Fabric API 0.166.2+26.3, the [Universal Graves](https://github.com/Patbox/UniversalGraves) source (commit 7f7508e, 3.13.0+26.3) and the [Simple Corpse](https://modrinth.com/mod/simple-corpse) 1.8.0 jar.

These are the code facts behind a lying body that holds a player's items. What each grave mod does for players is in [graves and corpses](graves-and-corpses.md).

## Licence rule

- **Simple Corpse is All Rights Reserved**, and so is henkelmax's Corpse, which has no licence file. Never copy, closely paraphrase or decompile either one. For this note the Simple Corpse jar was only inspected with `javap`: class names, method names and string constants.
- **Universal Graves is LGPL-3.0.** It is fine to study and cite. Copied code would bring LGPL terms with it.

## Remote recovery

This is what someone needs to take locating or fetching a grave off hold.

- Universal Graves keeps grave contents in a `SavedData` called `graves`, and the block entity only points at a grave id. That is why its list, death compass and remote break work without loading the grave's chunk ([source][ug-manager]).
- If the items live in the block entity instead, a remote reclaim can load the chunk with a short ticket and then empty the block entity. Universal Graves adds a chunk ticket around new graves with `addTicketWithRadius`.
- Moving the items into `SavedData` only pays off if remote reclaim is very common, or if graves must work with no block.
- An index of graves must drop its entry in `preRemoveSideEffects`, and treat a missing block entity as a grave that is gone.

## Block or entity

- A block entity saves with its chunk, cannot be pushed by pistons (`PistonBaseBlock.isPushable`), and is safe from `/kill @e`. Hoppers ignore it unless it is a `Container` or `WorldlyContainerHolder`.
- An entity can have a hitbox as large as the body, but entity-clearing commands delete it with the items.
- The vanilla `Mannequin` entity gives a player-shaped body with a skin and equipment. It only has the poses standing, crouching, swimming, fall flying and sleeping.
- A lying player is about 2 blocks long. Simple Corpse mixes into the client's `GameRenderer` pick so players can aim at the part of the body outside the block.

## Capturing and returning items

- Fabric has no death-drops event. `AFTER_DEATH` runs too late.
- Universal Graves injects into `LivingEntity.dropAllDeathLoot` just before `dropEquipment` ([source][ug-mixin]). The loot table has already run by then, so loot such as a head stays on the ground. `dropExperience` runs last.
- That point is before vanilla destroys Curse of Vanishing items. Check each stack for `EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP` and leave it for vanilla ([source][ug-api]).
- Also take the cursor item from `player.inventoryMenu.getCarried()`. *Unverified:* items in the 2x2 crafting grid may never reach `dropAll`.
- Inventory slots are 0 to 8 hotbar, 9 to 35 main, 36 to 39 feet, legs, chest and head, and 40 offhand.
- `BlockEntity.preRemoveSideEffects` runs however the block is removed, so dropping items there covers mining, `/setblock` and other mods.

Ways to duplicate or leak items:

- Clear the stored list before removing the block, or the removal drops the items a second time.
- Return an empty stack from `getCloneItemStack`, or a creative pick-block might copy the contents. *Unverified* for a block with no item.
- Send clients only render data in `getUpdateTag`. Simple Corpse once sent whole inventories. That overloaded packets, and other players could read the contents.
- Refuse non-owners on the server too. Universal Graves hooks `ServerLevel.mayInteract` ([source][ug-mayinteract]).

## Placement

- Place the block inside the death hook, so a second death in the same spot sees the first grave. Simple Corpse 1.8.0 fixed two simultaneous deaths overwriting each other.
- An explosion carves its crater after the grave is placed. Simple Corpse settles the body with one block tick a moment later.
- When the End spawn platform regenerates it deletes graves on it. Universal Graves has a mixin to stop that ([source][ug-endplatform]).

## Drawing the body

- `BlockEntityRenderer` works in two steps: `extractRenderState` copies data, and `submit` hands models to a `SubmitNodeCollector`. `CopperGolemStatueBlockRenderer` is the closest vanilla example.
- `getViewDistance()` defaults to 64 blocks. Return true from `shouldRenderOffScreen()`, or limbs vanish when their block's chunk section is out of view.
- Store the skin as a `ResolvableProfile` and look it up through `PlayerSkinRenderCache`, as `SkullBlockRenderer` does. Simple Corpse did its own lookups and had to fix lag from repeating them.
- `LivingEntityRenderer.submit` calls `model.setupAnim(state)` every frame, which resets the limbs. Custom poses therefore need your own `PlayerModel`, or a mixin.
- `isFullyFrozen` makes vanilla shake the body.

## What Simple Corpse records

- Its death causes are Arrow, Explosion, Wither, Freeze, Fire, Cactus, Berry, Sting, Stalactite, Magma, Slime and None. It also stores the death direction, whether you were hit from behind, and three random numbers that splay the limbs.
- The server works out how far each limb droops. It tilts the limb down in small steps until the limb would touch a collision shape, then saves the angle for the renderer.
- Its renderer refers to no armour or item classes, so it probably shows neither. *Unverified* in game.

[ug-mixin]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/mixin/LivingEntityMixin.java
[ug-api]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/GravesApi.java
[ug-manager]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/grave/GraveManager.java
[ug-mayinteract]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/mixin/ServerLevelMixin.java
[ug-endplatform]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/mixin/EndPlatformFeatureMixin.java
