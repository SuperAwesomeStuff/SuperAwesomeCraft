# Research: Graves and Corpses

**Status:** built, see [Season 1 graves](../season-1/graves/README.md). Remote recovery is on hold, and this note feeds that decision. Checked November 2026 against the Vanilla Tweaks Graves 4.1.2 files for 26.3, the Simple Corpse 1.8.0 jar and the sources of the other mods. How to build one is in [corpse implementation](corpse-implementation.md).

## Finding, fetching or teleporting to a grave

| Mod | Licence | On Fabric 26.3? | Locate | Bring items to you | Teleport to grave |
|---|---|---|---|---|---|
| Vanilla Tweaks Graves | Own terms | Data pack | Chat coordinates, `/trigger graves` list | No | Op `/tp` suggestion |
| Simple Corpse | All Rights Reserved | No | Optional chat coordinates | No | No |
| Universal Graves | LGPL-3.0 | Yes | Death compass, `/graves` list | No, remote break drops them at the grave | Yes, configurable cost |
| You're in Grave Danger | MIT | No, latest is 1.21.1 | Compass, Death Sight enchantment | Death Scroll | Death Scroll |
| Corpse (henkelmax) | All Rights Reserved | No, NeoForge | Death history screen | Creative only | `/tp` command only |
| Gravestones | MIT | No, latest is 1.20.1 | Optional chat coordinates | No | No |

- **You're in Grave Danger's Death Scroll** is the only player tool here that brings the items to you from anywhere. Its config picks one of three effects: view the contents, restore them, or teleport you to the grave. Use time, cooldown and whether it is consumed are configurable. It is off by default and has no recipe. Its Death Sight enchantment, also off by default, shows graves within 64 blocks ([source](https://github.com/B1n-ry/Youre-in-grave-danger)).
- **Universal Graves' death compass** is given on respawn, points at the latest grave and disappears once the grave is gone.
- **Universal Graves' teleport** has a cost of type `creative`, `free`, `item` or `level`, and defaults to `creative`. It takes a 5-second warm-up that moving cancels, puts you 1 block above the grave, and gives 2 seconds of invincibility.
- **Teleporting to a grave can skip a one-way arena entrance.** Bringing the grave to the player doesn't. Universal Graves and You're in Grave Danger can both block graves by world or area.
- Contents kept in world save data can be listed and opened from anywhere. Contents kept in a grave entity, as in Vanilla Tweaks, can only be reached in person.

## Vanilla Tweaks Graves

This is the pack the group already plays with, so it sets what players expect.

- **Terms:** no open-source licence. [Its terms](https://vanillatweaks.net/terms) let anyone "use, modify and share our packs" in their own projects, with credit and without a paywall. A pack may not be redistributed without "proper modification and/or additions".
- **Right-click** returns every item to its old slot, armour and offhand included. If the slot is taken, the item drops at your feet for you alone. Worn Curse of Binding armour isn't swapped out.
- **Left-click twice** breaks the grave and drops everything.
- **Only the owner** can open it by default. It never despawns by default. Hoppers can't touch it.
- **Placement:** it never breaks or replaces a block. It floats to the top of water and lava. A void death puts it at the lowest block of the world on a cobblestone slab.
- **XP:** it stores vanilla's drop, 7 points per level capped at 100.
- **Form:** an `item_display` entity showing a small stone post, with the items inside the entity. `/kill @e` would delete them.
- **Known failure:** another pack or mod that overrides the player loot table breaks it.

## Simple Corpse

- **Licence:** All Rights Reserved, with no public source. It can't be ported, forked or bundled. It has Forge 1.20.1 and NeoForge 1.21.1 builds only ([Modrinth](https://modrinth.com/mod/simple-corpse/versions)).
- **Form:** a block with a block entity. It has no despawn timer. Its blast resistance is 18,000,000, and an allowed player mines it like hardness 0.75.
- **Look:** your skin, posed by how you died, drooping over ledges, visible from 128 blocks. The body works as a landmark with no UI.
- **Looting:** anyone can mine any corpse by default. Owner Only Looting is an option.
- **Admin restore:** the server keeps a copy of your last death's items, and `/simplecorpse restore <player>` drops them at the player's feet.
- **Bugs it had to fix:**
  - Packets overloaded with very large inventories.
  - Hoppers inserted items into corpses, which lost them.
  - Two deaths in one spot at the same moment overwrote each other.
  - Items were lost when a corpse couldn't be placed.
  - Repeated skin lookups caused lag.

## Protection and PvP in other mods

- **Universal Graves:** others are locked out for 900 seconds, then anyone can loot. `attackers_bypass_protection` lets killers loot at once. Graves never self-destruct by default in the source, although the README's example says 1800 seconds.
- **You're in Grave Danger:** others can loot after 1 hour, with an option for killers to skip the wait. It keeps up to 100 backups per player for admin restores.
- **Corpse:** anyone can open it by default. A full corpse never despawns, and an empty one goes after 30 seconds.

## Sources

- Vanilla Tweaks picker: https://vanillatweaks.net/picker/datapacks/
- Universal Graves: https://github.com/Patbox/UniversalGraves (commit 7f7508e, 3.13.0+26.3)
- You're in Grave Danger: https://modrinth.com/mod/yigd
- Corpse: https://github.com/henkelmax/corpse (1.1.22+26.3)
- Gravestones: https://github.com/Geometrically/Gravestones
