# Research: Horses and Mounts

**Status:** built, see [Season 1 getting around](../season-1/getting-around/README.md). Checked December 2026 against the decompiled Minecraft 26.3 code (Mojang names), [minecraft.wiki](https://minecraft.wiki/w/Horse) and mod sources.

## Vanilla stats

Speed is stored as an attribute. The [wiki](https://minecraft.wiki/w/Horse) converts it at about 43.17 blocks/s per unit.

| Mount | Speed (blocks/s) | Jump (blocks) | Health |
|---|---|---|---|
| Horse | 4.86 to 14.57, average 9.71 (0.1125 to 0.3375) | 1.15 to 5.92, average 3.12 (strength 0.4 to 1.0) | 15 to 30 |
| Donkey, mule | 7.55 (0.175) | about 1.6 (0.5) | 15 to 30 |
| Skeleton horse | 8.63 (0.2) | 1.15 to 5.92 | 15 |
| Zombie horse | 9.22 to 12.29 | 1.71 to 3.12 (0.5 to 0.7) | 25 |
| Camel | 3.89 walking, 8.2 sprinting | 0.42 | 32 |
| Happy ghast | about 3.6 flying, carries 4 players | flies | 20 |
| Nautilus | about 6.5 in water | swims | 15 |

- **Spawn rolls** (`AbstractHorse`), where each r is a random number from 0 to 1:
  - speed = `(0.45 + 0.3·(r1+r2+r3)) × 0.25`
  - jump = `0.4 + 0.2·(r1+r2+r3)`
  - health = `15 + nextInt(8) + nextInt(9)`
- Adding three random numbers makes extremes rare. Only 3.6% of wild horses reach 80% of the speed range, and 0.5% reach 90%.
- Donkeys and mules always spawn at the same speed and jump. Breeding uses the full horse range for them too.
- Step height is 1.0 (camel 1.5), and fall damage is halved.
- *Unverified:* the wiki gives 1 9/16 blocks for jump strength 0.5 on its Donkey page and 1.71 on its [Zombie Horse](https://minecraft.wiki/w/Zombie_Horse) page.

## Breeding

- Golden carrots or golden apples start breeding in tamed adults at full health. Parents then wait 5 minutes. A foal takes 20 minutes to grow, or about seven hay bales.
- **Inheritance** (`AbstractHorse.createOffspringAttribute`), the same for speed, jump and health:

```java
margin  = 0.15 * (max - min);
range   = Math.abs(a - b) + margin * 2.0;
average = (a + b) / 2.0;
quality = (rand() + rand() + rand()) / 3.0 - 0.5;
value   = average + range * quality;
// a value past max or min is reflected back inside
```

- Before 1.19.4 a random imaginary horse was mixed in, which made top horses very hard to breed.

These counts come from a Python simulation of that formula. It starts with the best two of 10 wild horses and keeps a foal whenever it beats the weaker parent. The goal is all three stats at 90% of the range.

| Rule | Typical foals | Unlucky (worst 10%) |
|---|---|---|
| Vanilla | 42 | 63 |
| Margin 0.25 instead of 0.15 | 31 | 49 |
| Wild stats rolled from 30% up | 28 | 47 |
| Both of those | 21 | 37 |
| Foal never worse than the better parent | 20 | 30 |

For speed alone at 90%, vanilla takes 10 foals, or 21 when unlucky. The last rule is [Horse Breeding Fix](https://modrinth.com/mod/horse-breeding-fix)'s. It removes bad foals, and the gamble with them.

## Leaves

- Leaves have a full-block collision box. A horse is 1.4 blocks wide and 1.6 tall, so it can't fit through gaps a player walks through.
- The rider's client moves the horse (`isLocalInstanceAuthoritative`), so a collision change must run on both client and server.
- [Leaf Me Alone](https://github.com/NordAct/Leaf-Me-Alone) (MIT) does it with one mixin on `LeavesBlock`. `getCollisionShape` returns an empty shape when the entity `hasControllingPassenger()`, and `getVisualShape` does the same for the rider's camera. It conflicts with other mods that override leaf collision.
- A ridden horse can no longer land on a canopy, and one standing on leaves falls through once someone rides it.

## Chests on horses and armour on donkeys

Neither is built.

- **Chests:** `HorseInventoryMenu` and `HorseInventoryScreen` already draw any number of columns, and the server sends the count in `ClientboundMountScreenOpenPacket`. A horse that reports 5 columns opens a correct 15-slot screen, even on an unmodded client. `Horse` would need a synced chest flag, equipping, saving and dropping. `HorseModel` has no chest parts, but `DonkeyModel`'s two boxes can be reused in a render layer. [Horses With Chests](https://modrinth.com/mod/horses-with-chests) (Fabric 26.3, CC0) is a working example.
- **Armour:** adding `minecraft:donkey` and `mule` to the `can_wear_horse_armor` tag lets them wear it, get its protection and show the slot. It would be invisible, because `DonkeyRenderer` only adds a saddle layer. The fix is a client layer on a mesh from `AbstractEquineModel.createBodyMesh`, scaled 0.87 for donkeys and 0.92 for mules. *Unverified:* whether the horse armour textures fit that mesh.

## Mods worth knowing

- [Horseman](https://github.com/mortuusars/Horseman) (MIT, 26.3): hitching from the saddle, a horn that calls your horse, full mining speed while mounted, a limit on how far a saddled horse wanders, and a fix for stair jitter (MC-100830).
- [Horse Stats Vanilla](https://modrinth.com/mod/horsestatsvanilla) shows health, speed and jump in the horse screen. [Horse Expert](https://modrinth.com/mod/horse-expert) shows them through a crafted monocle.
