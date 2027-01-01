group: Gameplay
icon: minecraft:iron_pickaxe
redirects: Repairing > Repairing, Repair, Item repair

{{about This article is about durability in Super Awesome Craft. For the vanilla mechanic, see [[mc:Durability|Durability]] on the Minecraft Wiki.}}

**Durability** is how much use an item has left before it needs repairs. Each item has the same durability as in vanilla, but an item that runs out isn't destroyed.

## Broken items

At 0 durability an item stops working and makes the usual breaking sound. It is drawn with a red tint and a full red durability bar until it is repaired. It keeps its [[Enchanting|enchantments]].

## Repairing

{{picture broken-pickaxe.webp|A broken pickaxe being repaired with 3 diamonds.}}

Repairing is free and is done in a crafting grid.

- **With material:** a full repair takes as many pieces of the item's own material as its recipe does. Each piece restores an equal share of the maximum durability, rounded up. The grid doesn't accept more pieces than the repair needs.
- **With a spare:** a second, unenchanted item of the same kind adds its durability, plus the usual 5% bonus. Enchantments and slot upgrades stay on the repaired item. Two enchanted items can't be combined.

{{formula
with material = min(maximum, durability + ⌈{maximum / pieces for a full repair}⌉ × pieces used)
with a spare = min(maximum, first item + second item + ⌊{maximum / 20}⌋)
}}

For example, a diamond pickaxe has 1,561 durability and is made from 3 diamonds, so each diamond restores 521.

Most items are repaired with the material they are made of. The tooltip of a damaged item shows what it needs.

| Item | Repaired with | Pieces for a full repair |
| --- | --- | --- |
| [[Pickaxe]], [[axe]] | Its material | 3 |
| [[Sword]], [[hoe]] | Its material | 2 |
| [[Shovel]], [[spear]] | Its material | 1 |
| [[Helmet]] | Its material | 5 |
| [[Chestplate]] | Its material | 8 |
| [[Leggings]] | Its material | 7 |
| [[Boots]] | Its material | 4 |
| [[Bow]] | {{icon string}}[[String]] | 3 |
| [[Crossbow]], [[fishing rod]] | {{icon string}}[[String]] | 2 |
| [[Shears]] | {{icon iron_ingot}}[[Iron Ingot]] | 2 |
| [[Shield]], [[flint and steel]], [[Soul Flint and Steel]] | {{icon iron_ingot}}[[Iron Ingot]] | 1 |
| [[Brush]] | {{icon copper_ingot}}[[Copper Ingot]] | 1 |
| [[Trident]] | {{icon prismarine_shard}}[[Prismarine Shard]] | 2 |
| [[Elytra]] | {{icon phantom_membrane}}[[Phantom Membrane]] | 2 |
| [[Mace]] | [[Breeze Rod]] | 1 |
| [[Turtle Shell]] | [[Turtle Scute]] | 5 |
| [[Wolf Armor]] | [[Armadillo Scute]] | 6 |
| [[Carrot on a Stick]] | {{icon carrot}}[[Carrot]] | 1 |
| [[Warped Fungus on a Stick]] | {{icon warped_fungus}}[[Warped Fungus]] | 1 |

Netherite gear is repaired with {{icon diamond}}[[diamond]]s, and chainmail armor with {{icon iron_ingot}}[[iron ingot]]s.

[[Unbreaking]] works as in vanilla. [[Mending]] can't be obtained.
