group: Gameplay
icon: minecraft:iron_pickaxe
redirects: Repairing > Repairing, Repair, Item repair

{{about This article is about durability in Super Awesome Craft. For the vanilla mechanic, see [[mc:Durability|Durability]] on the Minecraft Wiki.}}

**Durability** is how much use an item has left before it needs repairs. The durability of tools, weapons and armor depends on how much material their recipe takes, and an item that runs out isn't destroyed.

## Durability by material

Each piece of material in a tool's, weapon's or armor piece's recipe is worth a fixed amount of durability.

{{formula
durability = pieces of material in the recipe × durability per piece
}}

For example, a diamond pickaxe is made from 3 diamonds worth 781 each, so it has 2,343 durability. Netherite gear counts the diamonds in the diamond item it is made from.

### Tools and weapons

In vanilla, all of a material's tools have the same durability.

| Material | Per piece | [[Pickaxe]], [[axe]] (3 pieces) | [[Sword]], [[hoe]] (2 pieces) | [[Shovel]], [[spear]] (1 piece) | Vanilla |
| --- | --- | --- | --- | --- | --- |
| Wood | 30 | 90 | 60 | 30 | 59 |
| Stone | 66 | 198 | 132 | 66 | 131 |
| Copper | 95 | 285 | 190 | 95 | 190 |
| Iron | 125 | 375 | 250 | 125 | 250 |
| Gold | 16 | 48 | 32 | 16 | 32 |
| Diamond | 781 | 2,343 | 1,562 | 781 | 1,561 |
| Netherite | 1,016 | 3,048 | 2,032 | 1,016 | 2,031 |

### Armor

Vanilla's durability is in parentheses.

| Material | Per piece | [[Helmet]] (5 pieces) | [[Chestplate]] (8 pieces) | [[Leggings]] (7 pieces) | [[Boots]] (4 pieces) |
| --- | --- | --- | --- | --- | --- |
| Leather | 11 | 55 (55) | 88 (80) | 77 (75) | 44 (65) |
| Copper | 25 | 125 (121) | 200 (176) | 175 (165) | 100 (143) |
| Chainmail | 34 | 170 (165) | 272 (240) | 238 (225) | 136 (195) |
| Iron | 34 | 170 (165) | 272 (240) | 238 (225) | 136 (195) |
| Gold | 16 | 80 (77) | 128 (112) | 112 (105) | 64 (91) |
| Diamond | 76 | 380 (363) | 608 (528) | 532 (495) | 304 (429) |
| Netherite | 85 | 425 (407) | 680 (592) | 595 (555) | 340 (481) |

All other items have the same durability as in vanilla.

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

For example, a diamond pickaxe takes 3 diamonds, and each one restores 781 durability.

Most items are repaired with the material they are made of. The tooltip of a damaged item shows what it needs.

| Item | Repaired with | Pieces for a full repair |
| --- | --- | --- |
| Tools, weapons and armor | Their own material | As many as in the tables above |
| Netherite gear | {{icon diamond}}[[Diamond]] | As many as in the tables above |
| Chainmail armor | {{icon iron_ingot}}[[Iron Ingot]] | As many as in the table above |
| [[Bow]] | {{icon string}}[[String]] | 3 |
| [[Crossbow]], [[fishing rod]] | {{icon string}}[[String]] | 2 |
| [[Shears]] | {{icon iron_ingot}}[[Iron Ingot]] | 2 |
| [[Shield]], [[flint and steel]], [[Soul Flint and Steel]] | {{icon iron_ingot}}[[Iron Ingot]] | 1 |
| [[Brush]] | {{icon copper_ingot}}[[Copper Ingot]] | 1 |
| [[Trident]] | {{icon prismarine_shard}}[[Prismarine Shard]] | 2 |
| [[Elytra]] | {{icon phantom_membrane}}[[Phantom Membrane]] | 2 |
| [[Mace]] | [[Breeze Rod]] | 1 |
| [[mc:Turtle Shell|Turtle shell]] | [[Turtle Scute]] | 5 |
| [[Wolf Armor]] | [[Armadillo Scute]] | 6 |
| [[Carrot on a Stick]] | {{icon carrot}}[[Carrot]] | 1 |
| [[Warped Fungus on a Stick]] | {{icon warped_fungus}}[[Warped Fungus]] | 1 |

[[Unbreaking]] works as in vanilla. [[Mending]] can't be obtained.
