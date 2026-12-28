group: Gameplay
icon: minecraft:iron_pickaxe
redirects: Repairing > Repairing, Repair, Item repair

{{about This article is about durability in Super Awesome Craft. For the vanilla mechanic, see [[mc:Durability|Durability]] on the Minecraft Wiki.}}

**Durability** is how much use an item has left before it needs repairs. Each item has the same durability as in vanilla, but an item that runs out isn't destroyed.

## Broken items

At 0 durability an item stops working and makes the usual breaking sound. It is drawn with a red tint and a full red durability bar until it is repaired. It keeps its [[Enchanting|enchantments]].

## Repairing

{{picture broken-pickaxe.webp|A broken pickaxe being repaired with a diamond.}}

Repairing is free and is done in a crafting grid.

- **With material:** each piece of the item's own material restores 50% of its maximum durability, rounded up. 2 pieces repair any item completely.
- **With a spare:** a second, unenchanted item of the same kind adds its durability, plus the usual 5% bonus. Enchantments and slot upgrades stay on the repaired item. Two enchanted items can't be combined.

{{formula
with material = min(maximum, durability + ⌈{maximum / 2}⌉ × pieces)
with a spare = min(maximum, first item + second item + ⌊{maximum / 20}⌋)
}}

For example, a diamond pickaxe has 1,561 durability, so each diamond restores 781.

Most items are repaired with the material they are made of. The tooltip of a damaged item shows what it needs.

| Item | Repaired with |
| --- | --- |
| Netherite gear | {{icon diamond}}[[Diamond]] |
| [[Bow]], [[crossbow]], [[fishing rod]] | {{icon string}}[[String]] |
| [[Trident]] | {{icon prismarine_shard}}[[Prismarine Shard]] |
| [[Shield]], [[shears]], [[flint and steel]] | {{icon iron_ingot}}[[Iron Ingot]] |
| [[Brush]] | {{icon copper_ingot}}[[Copper Ingot]] |
| [[Elytra]] | {{icon phantom_membrane}}[[Phantom Membrane]] |
| [[Carrot on a Stick]] | {{icon carrot}}[[Carrot]] |
| [[Warped Fungus on a Stick]] | {{icon warped_fungus}}[[Warped Fungus]] |

[[Unbreaking]] works as in vanilla. [[Mending]] can't be obtained.
