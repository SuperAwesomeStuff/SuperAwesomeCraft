# Research: Horses and Mounts

Background for the decided Mounts changes in `docs/vision.md`: breeding stays rewarding but improves faster, every horse and donkey starts from a higher baseline, horses can carry chests, donkeys can wear armour, and mounts aren't blocked by leaves. Gathered December 2026 from the decompiled 26.3 jar (Loom cache, Mojang names, decompiled with Vineflower), minecraft.wiki, Modrinth and mod source code. The target is Java 26.3.

## Vanilla stats in 26.3

The game stores speed as an attribute. The wiki converts it at about **43.17 blocks/s per unit**; the code itself divides zombie horse speed by 42.16. Jump heights are the wiki's figures for a fully charged jump.

| Mount | Speed (blocks/s) | Jump | Health | Random at spawn? |
|---|---|---|---|---|
| Horse | 4.86–14.57, average 9.71 (0.1125–0.3375) | 1.15–5.92 blocks, average 3.12 (strength 0.4–1.0) | 15–30, average 22.5 | All three |
| Donkey | 7.55 (0.175) | about 1.6 blocks (0.5) | 15–30 | Health only |
| Mule | 7.55 (0.175) | about 1.6 blocks (0.5) | 15–30 | Health only |
| Skeleton horse | 8.63 (0.2) | 1.15–5.92 (0.4–1.0) | 15 | Jump only |
| Zombie horse | 9.22–12.29 | 1.71–3.12 (0.5–0.7) | 25 | Speed and jump |
| Llama | 7.55 (0.175), only led, can't be steered | 0.5 | 15–30 | Health and strength |
| Camel | 3.89 walking, 8.2 sprinting (0.09, +0.1 when sprinting); dash about 12 blocks every 2.75 s | 0.42 | 32 | No |
| Happy ghast (1.21.6) | about 3.6 flying; Speed effect doesn't apply | flies | 20 | No; carries 4 players |
| Nautilus (1.21.11) | about 6.5 in water; dash about 12 blocks every 2 s | swims | 15 | No; takes saddle and nautilus armour |

- **Spawn formulas** (`AbstractHorse`): speed = `(0.45 + 0.3·(r1+r2+r3)) × 0.25`, jump = `0.4 + 0.2·(r1+r2+r3)`, health = `15 + nextInt(8) + nextInt(9)`, where each r is a random number from 0 to 1. Adding three random numbers makes the middle values common and the extremes rare: only 3.6% of wild horses reach 80% of the speed range, and 0.5% reach 90%.
- **Donkeys and mules all spawn at exactly 0.175 speed and 0.5 jump.** Only health varies. Breeding still uses the full horse range (0.1125–0.3375), so bred donkeys can drift up or down by about ±0.034 speed per generation.
- **Shared base:** step height 1.0 (camel 1.5), safe fall distance 6, fall damage ×0.5. Camel husks and zombie nautiluses are undead variants of the camel and nautilus.
- **Changes in 1.21.11 ("Mounts of Mayhem"):** zombie horses got random speed and jump, 25 health and horse armour, can be tamed without commands, and spawn as zombie horsemen carrying spears. Netherite horse armour was added. Horses no longer sink when ridden.
- **Changes in 26.1:** golden dandelions stop a baby from growing up (`isAgeLocked`; using one again undoes it), and baby horses got new models.
- **Jump discrepancy *(unverified)*:** the wiki's Donkey page gives 1 9/16 blocks for jump strength 0.5, but its Zombie Horse page gives 1.71. Test in game.

## Taming, breeding and growth

- **Taming.** Temper runs from 0 to 100 (llamas 30). While a player rides an untamed horse, roughly every 2.5 s on average (`RunAroundLikeCrazyGoal`) it tames if `nextInt(maxTemper) < temper`. Otherwise it bucks the rider off and temper rises by 5. Feeding raises temper: +3 for wheat, sugar, apple, carrot or red mushroom; +5 for a golden carrot; +10 for a golden apple. Hay heals but adds no temper.
- **Breeding.** Golden carrots or golden apples make tamed adults at full health ready to breed. Both parents then wait 6,000 ticks (5 minutes). Horse + horse gives a horse, horse + donkey a mule, donkey + donkey a donkey. Mules can't breed.
- **Growth.** A foal starts at age −24,000 ticks (20 minutes). Each food skips ahead (`ageUp`, in seconds): wheat 20, sugar 30, apple, carrot and golden carrot 60, hay bale 180, golden apple 240. About seven hay bales take a newborn foal to adult.
- **The inheritance formula** (`AbstractHorse.createOffspringAttribute`, the same for health, jump and speed). Introduced in 23w07a (1.19.4), not 1.20:

```java
margin  = 0.15 * (max - min);                 // 15% of the stat's whole range
range   = Math.abs(a - b) + margin * 2.0;
average = (a + b) / 2.0;
quality = (rand() + rand() + rand()) / 3.0 - 0.5;   // -0.5..0.5, bell-shaped around 0
value   = average + range * quality;
// a value past max or min is reflected back inside: max - (value - max)
```

  - Two identical parents give a foal within ±15% of the range around them, most often close to them. About half of all foals beat their parents.
  - Very different parents give a foal anywhere between them plus the margin.
  - Nothing pulls foals back toward the average any more. Before 1.19.4, a random imaginary horse was mixed in, which made top-tier horses very hard to breed.
  - Llama strength: `nextInt(max(parent strengths)) + 1`, with a 3% chance of +1, capped at 5.

## How long breeding takes

The figures below come from a simulation of the 26.3 formula (Python, 2,000–4,000 runs). The method: start from the best two of 10 wild horses, breed them, and keep a foal whenever it beats the weaker parent. "90%" means 90% of the way from minimum to maximum, which is about 13.6 blocks/s speed. Players breeding several pairs at once will finish faster in real time but need about the same number of foals.

| Goal | Typical foals | Unlucky (worst 10%) |
|---|---|---|
| Speed alone at 90% | 10 | 21 |
| Speed alone at 98% | 16 | 28 |
| All three stats at 80% | 31 | 53 |
| All three stats at 90% | 42 | 63 |

- One foal costs 2 golden carrots (16 gold nuggets) and a 5-minute wait for the parents. Growing it up takes 20 minutes, or a few hay bales.
- An all-round 90% horse therefore takes about 40 foals: several evenings of focused play for one player in vanilla.
- **The same simulation with tuning changes** (all three stats at 90%, typical / worst 10%):
  - Vanilla: 42 / 63.
  - Margin raised from 0.15 to 0.25: 31 / 49.
  - Wild stats rolled from 30% up instead of 0%: 28 / 47.
  - Both of those together: 21 / 37.
  - Foal never worse than the better parent in each stat (the Horse Breeding Fix rule): 20 / 30. Bad foals can never happen, so it removes the gamble.

## Chests

- **Mounts that carry chests in vanilla:** donkeys, mules and llamas (`AbstractChestedHorse`). Donkeys and mules get 5 columns (15 slots). A llama gets as many columns as its strength (1–5, so 3–15 slots). Wild llamas roll strength 1–3, with a 4% chance of rolling 1–5 instead.
- **How it works.** A synced `DATA_ID_CHEST` flag, `getInventoryColumns()` (columns × 3 = slots), `equipChest`, `"ChestedHorse"`/`"Items"` save data, a fake slot 499 for commands, and a chest that drops on death.
- **Since 1.21.5, saddle and armour are equipment slots**, not inventory slots. The horse inventory only holds chest contents.
- **The screen already supports any number of columns.**
  - `HorseInventoryMenu` builds chest slots from `inventoryColumns`, and `HorseInventoryScreen` draws the chest-slot sprite when there are any.
  - The server sends the column count in `ClientboundMountScreenOpenPacket`, so a horse reporting 5 columns opens a correct 15-slot screen even on an unmodded client.
- **What a chested horse needs.** A mixin or subclass on `Horse` that adds:
  - A synced "has chest" flag (a synced entity data accessor, or a Fabric data attachment).
  - An override of `getInventoryColumns`.
  - Chest equipping in `mobInteract`. This has to keep working alongside armour equipping.
  - Saving and loading of the items, since `AbstractHorse` doesn't save its inventory.
  - Dropping the chest on death.
- **Rendering.** `HorseModel` has no chest parts. `DonkeyModel` adds two 8×8×3 boxes (`left_chest`/`right_chest`) to the body and shows them from `DonkeyRenderState.hasChest`. A client render layer on `HorseRenderer` can reuse that geometry and the donkey's chest texture.
- **Precedents.**
  - *Horses With Chests* (Fabric, 26.3, CC0): 15 slots, chests visible on the model, shears remove the chest.
  - *Simple Horse QOL* (Fabric, 26.3): server-side 27-slot chest that works for vanilla clients, opened with sneak + empty hand.

## Armour

- **What takes armour in 26.3.**
  - Horse armour (leather, copper, iron, gold, diamond, netherite) fits `#minecraft:can_wear_horse_armor`, which is horse and zombie horse.
  - Nautilus armour (copper, iron, gold, diamond, netherite) fits `#can_wear_nautilus_armor`.
  - Wolf armour fits wolves. Llamas wear carpets in the same body slot.
- **Server-side equipping is data-driven.**
  - `Item.Properties.horseArmor` gives each item an `equippable` component with slot `BODY` and `allowed_entities` set to the tag.
  - `LivingEntity.isEquippableInSlot` checks `equippable.canBeEquippedBy(type)`, and `AbstractHorse.mobInteract` equips any body item that passes.
  - `AbstractChestedHorse.mobInteract` falls through to that, and donkeys allow the `BODY` slot.
  - So **adding `minecraft:donkey` (and `mule`) to the `can_wear_horse_armor` tag lets them wear armour and get its protection.** Dispensers work too.
- **The inventory slot follows the tag.** `HorseInventoryMenu` and `HorseInventoryScreen` show the armour slot when `is(CAN_WEAR_HORSE_ARMOR)`. Tags are sent to clients, so the slot appears without client code.
- **The model doesn't.** `DonkeyRenderer` only adds a saddle layer, so armour on a donkey would be invisible.
  - The fix is a client layer, copied from how `HorseRenderer` adds its armour (`SimpleEquipmentLayer`, `LayerType.HORSE_BODY`, a `HorseModel` built from `ModelLayers.HORSE_ARMOR`).
  - Build it on a new model layer from `AbstractEquineModel.createBodyMesh(CubeDeformation)`, using `DONKEY_TRANSFORMER` and scaling 0.87 for donkeys or 0.92 for mules, the same way `DonkeyModel.createSaddleLayer` does.
  - The equipment textures (`horse_body`) can probably be reused because the mesh UVs match *(unverified; check ears and chest overlap in game)*.
- **Precedent.** *Mule Armor* (NeoForge 1.21.1, MIT) gives mules horse armour and the matching slot.

## Leaves

- **Why mounts get stuck.**
  - Leaves have a full-block collision box.
  - A horse is 1.4 blocks wide and 1.6 tall, so it can't fit through the one-block gaps between trunks and low leaves that a player walks through.
  - Its step height of 1.0 lets it climb onto a single layer of leaves, and a charged jump lands it on top of the canopy.
  - In third person the camera also hits leaves.
  - The player controlling the horse moves it on their own client (`isLocalInstanceAuthoritative`), so any collision change must run on both client and server.
- **How Leaf Me Alone does it** (Fabric/NeoForge, 26.3, MIT, needed on both sides). One mixin on `LeavesBlock`:
  - `getCollisionShape` returns an empty shape when the `EntityCollisionContext`'s entity `hasControllingPassenger()`.
  - `getVisualShape`/camera collision returns empty when the entity has a controlling vehicle.
  - Leaves stay solid for everything else.
  - It conflicts with other mods that override leaf collision.
- **Other approaches.**
  - *Passable Foliage* (Snownee, MIT, up to 26.1.2): removes leaf collision for every entity, or only players, using a block tag. It lowers fall damage into leaves and adds a climbing enchantment.
  - *Bley's Mounts* (Fabric 1.21.11, CC0): lets players ride through leaves.
  - *Horse Break Leaves* (1.20.1): breaks natural leaves as the horse rides through.
  - *Horseman* is said to tweak leaf collision in its CurseForge text *(unverified; not in its current Modrinth feature list)*.
- **Side effects to test.** A horse jumping toward a canopy now passes through it, and one standing on leaves (for example after being led there) falls through. Pathfinding for unridden horses is unaffected.

## Mods relevant to the decisions

- **Horseman** (mortuusars, Fabric/NeoForge 26.3, MIT, both sides). Absorbed *Horse Buff*.
  - Lead hitching from the saddle, a horn that calls your horse, mining at full speed while mounted, and less speed lost when riding downhill and in the air.
  - Fixes MC-100830 (stair jitter), limits how far a saddled horse wanders, and adds an inventory switch button.
  - Shears remove chests from donkeys, mules and llamas.
  - Holding a horse's food shows a stats tooltip.
  - Applies to all `AbstractHorse` types. A good reference for quality-of-life features.
- **Stat display.**
  - *Horse Stats Vanilla* (client, 26.3, about 395k downloads): health, speed and jump shown in the horse screen.
  - *Horse Expert* (Fuzss, 26.3, both sides): look at a horse through a crafted monocle to see its stats, with extra information for llamas.
  - *HorseInfo* (26.3); *Jade* (26.3) shows mob information when you look at it.
  - *Family Tree* (26.3) tracks horse lineages and parents.
- **Breeding.** *Horse Breeding Fix* (server, 26.3): each foal stat is at least the better parent's. Older Fabric mods *Better Horses* and *Epic Horse Breed* stopped at 1.18.1.
- **Not on Fabric 26.x.** *SWEM* (a realistic horse overhaul) is Forge only *(unverified for current versions)*. *Horse Buff* is discontinued.

## Relevance

- **Higher baseline.** Raising the low end of the spawn roll is a small change to `generateSpeed`, `generateJumpStrength` and `generateMaxHealth`, or a mixin on `randomizeAttributes`.
  - Example: rolling from 30% of the range up lifts the worst wild horse from 4.9 to 7.8 blocks/s and the average from 9.7 to 11.2, while the vanilla maximum stays at 14.6.
  - Donkeys need their own change because they spawn fixed at 0.175 speed and 0.5 jump. A random roll like the horse's would give donkey breeding something to improve too.
- **Faster breeding.**
  - Raising the 0.15 margin, or skewing `quality` upward, cuts the foals needed by a quarter to a half and keeps the gamble.
  - A "never worse than the better parent" rule halves it and removes bad foals entirely. It is safer for a small group but less exciting.
  - Either way, players need to **see stats** (a stat line in the horse screen like Horse Stats Vanilla, or a crafted item like Horse Expert's monocle). Otherwise breeding is guesswork.
- **Horse chests** need code, but the screen and network already handle extra columns. Only the chest on the model needs client work.
- **Donkey armour** is mostly a tag change; the only client work needed is a render layer.
- **Leaves:** one `LeavesBlock` collision mixin, conditioned on "being ridden by a controlling player", copied from Leaf Me Alone. It must run on both sides, which fits this mod since it already has a client.
- Step height and player movement stay vanilla as decided; the leaf change doesn't touch either.

## Sources

- Decompiled 26.3 classes from the local Loom cache: `AbstractHorse`, `AbstractChestedHorse`, `Horse`, `Donkey`, `Llama`, `ZombieHorse`, `SkeletonHorse`, `Camel`, `HappyGhast`, `AbstractNautilus`, `AgeableMob`, `Animal`, `RunAroundLikeCrazyGoal`, `HorseInventoryMenu`, `HorseInventoryScreen`, `DonkeyRenderer`, `HorseRenderer`, `DonkeyModel`, `LayerDefinitions`, `Item$Properties`, `LivingEntity`, `ClientboundMountScreenOpenPacket`. Tags read from the jar: `can_wear_horse_armor`, `can_equip_saddle`, `can_wear_nautilus_armor`
- https://minecraft.wiki/w/Horse
- https://minecraft.wiki/w/Donkey
- https://minecraft.wiki/w/Zombie_Horse
- https://minecraft.wiki/w/Camel
- https://minecraft.wiki/w/Happy_Ghast
- https://minecraft.wiki/w/Nautilus
- https://minecraft.wiki/w/Attribute
- https://modrinth.com/mod/leaf-me-alone
- https://github.com/NordAct/Leaf-Me-Alone (`LeavesBlockMixin.java`)
- https://modrinth.com/mod/passable-foliage
- https://github.com/Snownee/PassableFoliage
- https://modrinth.com/mod/bleys-mounts
- https://modrinth.com/mod/horse-break-leaves
- https://modrinth.com/mod/horseman
- https://github.com/mortuusars/Horseman
- https://www.curseforge.com/minecraft/mc-mods/horseman
- https://modrinth.com/mod/horsestatsvanilla
- https://modrinth.com/mod/horse-expert
- https://modrinth.com/mod/horseinfo
- https://modrinth.com/mod/jade
- https://modrinth.com/mod/familytree
- https://modrinth.com/mod/horse-breeding-fix
- https://modrinth.com/mod/horses-with-chests
- https://modrinth.com/mod/simple-horse-qol
- https://modrinth.com/mod/mule-armor
