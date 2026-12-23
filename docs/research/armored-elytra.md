# Research: Armored Elytra (Dorkix)

**Status:** built, see [Season 1 getting around](../season-1/getting-around/README.md). Checked December 2026 against the source of [Armored Elytra](https://github.com/DorkixAzIgazi/armored-elytra) 1.16.0 for Minecraft 26.3 (branch `26.3-v.1.16.0`) and the 26.3 game code. This note describes that mod, not ours.

**Licence:** MIT ("Copyright (c) 2024 Dorkix"). Its code can be copied or adapted with the notice kept.

## How players use it

- Put an Elytra and any item tagged `#minecraft:chest_armor` in the anvil, in either order, for 1 XP level.
- Put the result in the grindstone to split it. The result slot gives the chestplate, and the Elytra goes back to the input slot.
- With the mod on the client, the body shows the chestplate and the wings. Without it, the item looks like a plain Elytra with an extra tooltip line. The client mod is optional.
- A dropped one with a Netherite chestplate that touches lava turns into just the chestplate. The Elytra is destroyed.

## How it is built

There is no new item. The result is a `minecraft:elytra` stack with extra components:

- `minecraft:custom_data` stores both original items in full.
- `minecraft:attribute_modifiers` merges both items' modifiers in the chest slot, so vanilla applies the armour with no mixin.
- `minecraft:enchantments` merges both sets.
- The Elytra's own `equippable` and `glider` components stay, so gliding is plain vanilla.
- The armour trim is written into the lore as text. A real `trim` component on the Elytra would break its rendering.

| Mixin | Target | What it does |
|---|---|---|
| `GrindStoneMixin` | `GrindstoneMenu.createResult` | Shows the stored chestplate as the result |
| `GrindStoneMixin$ResultSlotMixin` | `GrindstoneMenu$4`, `onTake` | Puts the Elytra back in the input slot |
| `PiglinAiMixin` | `PiglinAi.isWearingSafeArmor` | Checks the stored chestplate, so gold keeps Piglins calm |
| `ArmoredElytraModelMixin` | `HumanoidArmorLayer.renderArmorPiece` | Draws the stored chestplate on the body |
| `ElytraRendererMixin` | `WingsLayer.submit` | Draws the stored Elytra's wings |
| `ArmoredElytraIconMixin` | `ItemModelResolver.appendItemLayers` | Draws both items in one icon, offset ±2 px vertically and ±0.5 px in depth |

## Its weak points

- **Splitting is a free repair.** Both items come back with the durability they had when combined, so all later wear disappears.
- **One durability bar.** The combined item takes its maximum and its current damage from whichever item has the higher maximum, and ignores the other item's wear. A fresh Netherite chestplate (592) hides a worn Elytra (432).
- **Combat never wears the armour.** The Elytra's `equippable` has `damage_on_hurt: false`.
- **It repairs as an Elytra**, so a Netherite chestplate is repaired with Phantom Membrane. *Not tested in game.*
- **Enchantments merge with no compatibility check.** The higher level wins. Any enchantment added after combining is lost when the item is split, unless it raises a level the Elytra already had.
- **The anvil result can clash.** It injects at the return of `AnvilMenu.createResult`. Two mods that both do this at default priority run in an unspecified order.

## Sources

- Release: https://github.com/DorkixAzIgazi/armored-elytra/releases/tag/26.3-v1.16.0
- Modrinth: https://modrinth.com/mod/elytra-armor
