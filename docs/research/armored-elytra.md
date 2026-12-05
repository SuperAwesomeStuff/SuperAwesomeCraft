# Research: Armored Elytra (Dorkix)

Background for deciding whether to ship the Armored Elytra mod in the pack or rebuild its idea (one chest-slot item that is both an Elytra and a chestplate) inside our own mod. Gathered December 2026 from the GitHub repo (README, LICENSE, every source file on the `26.3-v.1.16.0` branch), its GitHub releases, the Modrinth API, and the 26.3 game sources (Mojang mappings) for the vanilla behaviour it relies on. The CurseForge page is linked from the README but wasn't read. The target is Java 26.3.

## What players see

- **Combining is done at the anvil.** Put an Elytra and any chestplate in the two input slots, in either order. The result is an "Armored Elytra" (pink name, or the name typed into the anvil) for **1 XP level**. An Elytra that is already armored can't take a second chestplate.
- **Splitting is done at the grindstone.** Put the Armored Elytra in either slot. The result slot shows the chestplate; taking it puts the Elytra back in the input slot, plays the grindstone sound and drops 1 XP.
- **Which chestplates:** anything in the `#minecraft:chest_armor` item tag. That's leather, chainmail, copper, iron, gold, diamond and Netherite, plus modded chestplates that use the tag. Trimmed chestplates and dyed leather work. The README says Elytra already trimmed with the Elytra Trims mod work too.
- **What it does:** it glides like a normal Elytra and gives the chestplate's armour, toughness and knockback resistance. The chestplate's enchantments work while it's worn.
- **Looks:** with the mod on the client, the player model shows both the chestplate and the wings (armour stands too). The inventory icon draws the Elytra behind the chestplate, slightly offset. Without the mod on the client, it looks like a plain Elytra with an "Armored Elytra" name and a "With chestplate: ..." line in the tooltip. An old resource pack still gives the right icons to players without the mod.
- **Extras:**
  - Piglins treat it as gold armour if the chestplate is gold.
  - Advanced Netherite's "pacify Endermen/Phantoms" chestplates keep working when they're inside one.
  - A dropped Armored Elytra holding a **Netherite** chestplate that touches lava turns into just the chestplate. **The Elytra is destroyed.**
  - An admin `/ae_debug` command hands out test items.

## How it's built

- **No new item.** The result is a copy of the `minecraft:elytra` stack with extra data components:
  - `minecraft:custom_data` stores the original Elytra and the original chestplate as full item-stack NBT, under the keys `armored_elytra:elytra` and `armored_elytra:chestplate`. It also stores the trim material id under `armored_elytra:trim_material`. An item counts as an Armored Elytra if both stored stacks are present. A Vanilla Tweaks datapack format that keeps both items in `minecraft:bundle_contents` is also recognised.
  - `minecraft:attribute_modifiers` merges the Elytra's modifiers with the chestplate's (armour, toughness, knockback resistance, all in the chest slot). That's the whole armour system: vanilla applies these modifiers, with no mixin.
  - `minecraft:enchantments` merges both items' enchantments (see below).
  - `minecraft:max_damage` and `minecraft:damage` are overridden (see durability).
  - `minecraft:custom_name` and `minecraft:lore` hold the name and the "With chestplate:" tooltip. The trim is written into the lore as text, because putting a real `trim` component on the Elytra would break its rendering.
  - `minecraft:dyed_color` is copied from a leather chestplate.
  - `minecraft:custom_model_data` holds the chestplate's item id as a string, for the old resource pack.
  - The Elytra's own `equippable` and `glider` components are kept unchanged, so gliding is plain vanilla.
- **Public API:** `ArmoredElytra.isArmoredElytra(stack)`, `getEmbeddedChestplate(stack, registryAccess)` and `getEmbeddedElytra(stack, registryAccess)`.
- **Server mixins** (`armored-elytra.mixins.json`):

| Mixin | Target | What it does |
|---|---|---|
| `AnvilMenuMixin` | `AnvilMenu.createResult` (inject at RETURN) | Overwrites the result slot with the combined item when one input is an Elytra and the other a chestplate. Sets cost to 1. The comment says it "might override other mod code" |
| `GrindStoneMixin` | `GrindstoneMenu.createResult` (RETURN) | Shows the stored chestplate as the result |
| `GrindStoneMixin$GrindstoneScreenHandlerAccessor` | `GrindstoneMenu` | Accessors for `resultSlots`, `repairSlots`, `access` |
| `GrindStoneMixin$ResultSlotMixin` | `GrindstoneMenu$4` (result slot), `onTake` (HEAD, cancellable) | Puts the stored Elytra back in the input slot and cancels vanilla's take |
| `EnderManMixin` | `Enderman.isBeingStaredBy` (RETURN) | Advanced Netherite tag check on the stored chestplate |
| `PhantomMixin` | `Phantom.tick` (HEAD) | Same for Phantoms |
| `PiglinAiMixin` | `PiglinAi.isWearingSafeArmor` (HEAD) | Checks `#piglin_safe_armor` on the stored chestplate |
| `EntityLavaHurtMixin` | `Entity.lavaHurt` (TAIL) | Lava swaps a dropped Netherite Armored Elytra for its chestplate |

- **Client mixins** (`armored-elytra.client.mixins.json`):

| Mixin | Target | What it does |
|---|---|---|
| `ArmoredElytraModelMixin` | `HumanoidArmorLayer.renderArmorPiece` (`@ModifyVariable` HEAD) | Swaps the worn stack for the stored chestplate, so the chest armour model renders |
| `ElytraRendererMixin` | `WingsLayer.submit` (`@ModifyVariable` STORE) | Swaps in the stored Elytra, so wings (and Elytra trims) render from it |
| `ArmoredElytraIconMixin` | `ItemModelResolver.appendItemLayers` (HEAD, cancellable) | Draws the stored Elytra and chestplate as two layers, offset ±2 px vertically and ±0.5 px in depth |
| `ItemStackRenderStateAccessor` | `ItemStackRenderState` | Accessor for `layers`, `activeLayerCount` |
| `LayerRenderStateAccessor` | `ItemStackRenderState.LayerRenderState` | Accessor for `itemTransform`, `localTransform` |

- **Other classes:** `ArmoredElytra` (main entrypoint and all the combine logic), `DebugCommand`, `ArmoredElytraClient`, `RenderHelper`, and `compat/DetailArmorBarCompat` (a reflection hook for Detail Armor Bar Reconstructed).
- **Sides:** the Modrinth project lists server **required**, client **optional**. The README says all logic is on the server and the client mod only adds icons and the combined player model. Depends on Fabric API (used only for the command) and Fabric Loader ≥ 0.19.5.

## Durability

- **The combined item has one durability bar**, not two. When combining:
  - If the Elytra is already on its last point (unusable), the combined item keeps the Elytra's max and damage.
  - Otherwise, whichever item has the **higher max durability** gives both its max and its *current* damage. The other item's wear is ignored. Elytra 432 beats leather, gold, chainmail, copper and iron. Diamond (528) and Netherite (592) chestplates win, so a fresh Netherite chestplate plus a worn Elytra gives a fully repaired 592-durability glider.
- **Wear:** gliding costs 1 point per second as usual. Gliding stops at 1 point left (vanilla `canGlideUsing`). **It doesn't wear when you're hit**: the Elytra's `equippable` has `damage_on_hurt: false` in 26.3, and the mod keeps it. So the armour part never wears from combat. Direct `hurtAndBreak` calls such as Thorns still apply.
- **When "one breaks":** nothing separate can break. At 1 point left, gliding stops but the armour attributes still apply, since the item isn't broken in vanilla's sense.
- **Repair:** the item is still `minecraft:elytra`, so it keeps the Elytra's `repairable` component (Phantom Membrane in vanilla). The mod adds nothing to anvil repair; each membrane restores 25% of the *new* max. *(Not tested in game.)*
- **Splitting gives back the snapshots taken when the items were combined.** The Elytra and chestplate return with the durability (and enchantments) they had back then. **All wear on the combined item disappears.** Combining, flying it nearly to zero and splitting is a free full repair of both items.
- **Mending:** if either item had Mending, the combined item has it, and vanilla Mending works on it.

## Enchantments

- **When combining:** the result starts as a copy of the Elytra, so it keeps the Elytra's enchantments. Each chestplate enchantment is added with `ItemStack.enchant`, which keeps the higher level when both items have it. There's **no compatibility check**, so the combined item can hold enchantments vanilla would call exclusive. Protection, Thorns and so on work because enchantment effects are tied to the slot, not the item type.
- **Enchanting afterwards:** the item is still an Elytra, so only enchantments that support Elytra (Unbreaking, Mending, curses) can be added in vanilla. The mod adds no rules.
- **When splitting:** the stored Elytra and chestplate come back unchanged. The only exception: if the combined item has a *higher* level of an enchantment the Elytra **already had**, and that level was at least the chestplate's level, the Elytra gets the higher level. Anything new added after combining is lost, and the chestplate gets nothing back.

## Versions and loaders

- **There is a Fabric build for 26.3: Armored Elytra 1.16.0**, released 19 September 2026.
  - GitHub release `26.3-v1.16.0`: `armored-elytra-1.16.0.jar` (41,452 bytes) and `armored-elytra-1.16.0-sources.jar`.
  - Modrinth project `elytra-armor` (id `AuFCCYMx`), version id `Oe6DS1BQ`, game version `26.3`, loader `fabric`. File `armored-elytra-1.16.0.jar`, SHA-1 `c61ce228a4e332a41805488ee7c8db54cd807e4a`.
  - Built against Minecraft 26.3, Fabric Loader 0.19.5, Fabric API 0.160.5+26.3, Java 25. `fabric.mod.json` asks for `minecraft ~26.3`.
  - Changelog: "Minecraft 26.3" and Italian translations.
- **Source:** the 26.3 code is on branch `26.3-v.1.16.0`. The default branch `main` is still the 26.2 line (1.15.1) and differs by one commit. The README on the 26.3 branch still says "Minecraft 26.3 coming soon when other mods are updated", which refers to the compatibility table, not the mod itself.
- **History:** a Fabric build for every version from 1.21 to 26.3. No Forge or NeoForge build. About 571,000 Modrinth downloads.

## License and size

- **MIT**, confirmed from `LICENSE` ("Copyright (c) 2024 Dorkix") and from `fabric.mod.json` and Modrinth. We can copy or adapt the code with the notice kept.
- **Small:** 15 Java files, 1,187 lines in total. About 270 of those are the core logic in `ArmoredElytra.java`, 160 the grindstone mixin, 140 the debug command and 140 the Detail Armor Bar compat. 8 server mixins and 5 client mixins or accessors.

## Where it clashes with our systems

- **Our anvil.** Our `AnvilMenuMixin` also injects at `createResult` RETURN and always overwrites the result slot (enchantment transfer or book merging, otherwise empty). Two RETURN injectors at default priority: which runs last is unspecified, so either armored elytra can't be made, or our result gets replaced. *(Order not tested.)* Our `mayPickup` override would remove their 1-level XP cost, which we couldn't charge anyway.
- **"The anvil no longer combines items."** Armored Elytra is combining, with enchantments merged.
- **Slots are bypassed.**
  - The combined item is `minecraft:elytra`, which isn't in any `enchant_slots` tag, so our rules give it **1 base slot** plus the Elytra's own slot upgrades.
  - Merging a Netherite chestplate's 4 to 7 enchantments onto it gives an item far over its slot count. The chestplate's slot upgrades stay hidden in the stored stack.
  - Vanilla exclusivity is also ignored, though our rules mostly allow mixing anyway.
  - At our table it would read as an Elytra: chestplate enchantments couldn't be added, removed or upgraded *(not tested)*.
- **Moving enchantments.** Our transfer only matches items of the same kind, and the combined item is an Elytra, not `#chest_armor`. Moving to a new chestplate doesn't work. What happens to the stored items when moving to a new Elytra wasn't checked.
- **Durability.**
  - Splitting gives back the old snapshots, which **undoes all wear**: a free repair that gets around our "repair costs materials" rule.
  - Combat never wears the armour, since the Elytra doesn't take damage from hits.
  - The repair material is the Elytra's: our `RepairMaterials` sets Popped Chorus Fruit for `minecraft:elytra`, and our grid repair restores half of the new max, for example 296 for a Netherite one. You'd repair a Netherite chestplate with chorus fruit.
- **Mending.** It's copied over if present. We remove Mending, so this is only a problem if old items carry it.
- **Grindstone.** Our design lets the grindstone remove enchantments. With this mod, an Armored Elytra in the grindstone always splits, so it can't be disenchanted there.
- **The lava rule** deletes an Elytra. That's harsh next to our "nothing is lost" stance.

## What this means for us

- **Shipping it as is** would break three Decided rules: no anvil combining, slot limits and paid repair. It would also fight our anvil mixin. Patching around it means more mixins into another mod's mixins.
- **Rebuilding it is cheap, and the parts worth copying are clear:**
  - Store the chestplate as a stack inside the Elytra (a proper component of ours rather than `custom_data`).
  - Merge `attribute_modifiers` so vanilla applies the armour.
  - Copy the two render swaps (`HumanoidArmorLayer.renderArmorPiece` and `WingsLayer.submit`) and the two-layer icon in `ItemModelResolver.appendItemLayers`.
  - Add the Piglin check. MIT allows copying the code.
- **What our version would need to decide:**
  - **Where it's made.** A smithing-table or crafting recipe would avoid the anvil.
  - **Enchantments.** Keep both items' enchantments separate in their stored stacks, with each counting against its own slots, rather than merging. Show the chestplate's enchantments in the tooltip, and enchant each half separately (the table would need to see the stored chestplate).
  - **Durability.** Track wear on both halves: gliding wears the Elytra, hits wear the chestplate. Each repairs with its own material, and splitting returns the worn items.
  - **Our "stops working at 0" rule.** At 0 on the chestplate the armour stops; at 1 on the Elytra gliding stops.
- **Design question first:** is a combined chestplate-Elytra wanted at all? Picking between armour and flight is a real trade-off. Run it through the design-lens skill before building it.

## Sources

- https://github.com/DorkixAzIgazi/armored-elytra (README, LICENSE)
- Branch `26.3-v.1.16.0`: `ArmoredElytra.java`, `DebugCommand.java`, `mixin/AnvilMenuMixin.java`, `mixin/GrindStoneMixin.java`, `mixin/EnderManMixin.java`, `mixin/PhantomMixin.java`, `mixin/PiglinAiMixin.java`, `mixin/EntityLavaHurtMixin.java`, `mixin/client/*.java`, `RenderHelper.java`, `compat/DetailArmorBarCompat.java`, `armored-elytra.mixins.json`, `armored-elytra.client.mixins.json`, `fabric.mod.json`, `gradle.properties`
- https://github.com/DorkixAzIgazi/armored-elytra/releases/tag/26.3-v1.16.0
- https://modrinth.com/mod/elytra-armor, https://api.modrinth.com/v2/project/elytra-armor and https://api.modrinth.com/v2/project/elytra-armor/version
- https://www.curseforge.com/minecraft/mc-mods/armored-elytra-fabric (linked from the README, not read)
- Minecraft 26.3 sources, Mojang mappings: `Items.ELYTRA` (`setDamageOnHurt(false)`), `LivingEntity.canGlideUsing`, `doHurtEquipment`, `updateFallFlying`, `ItemStack.enchant`, `ItemEnchantments.Mutable.upgrade`
- Our code: `mod/src/main/java/com/superawesomestuff/craft/mixin/AnvilMenuMixin.java`, `enchanting/EnchantRules.java`, `durability/RepairMaterials.java`
