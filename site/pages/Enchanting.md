group: Gameplay
icon: minecraft:enchanting_table
redirects: Enchanting Table, Slot > Slots, Slots > Slots, Bookshelf > Bookshelves, Anvil > Moving enchantments, Enchantment, Curse > Removing enchantments

{{about This article is about enchanting in Super Awesome Craft. For the vanilla mechanic, see [[mc:Enchanting|Enchanting]] on the Minecraft Wiki.}}

{{picture enchanting-table-screen.webp|The enchanting table's screen. Hovering over an enchantment shows what it costs and how many bookshelves it needs.}}

**Enchanting** adds [[mc:Enchantment|enchantments]] to [[tool]]s, [[weapon]]s and [[armor]] at an [[mc:Enchanting Table|enchanting table]]. The player picks the enchantment, and each one has a fixed price in one material. Nothing is random, and nothing costs [[mc:Experience|experience]].

## Enchanting table

An enchanting table is made with lapis lazuli and blocks of amethyst instead of diamonds and obsidian.

{{crafting minecraft:enchanting_table}}

The item goes in the slot on the left, and the list shows every enchantment that fits it. Selecting an enchantment moves its materials from the player's inventory into the three material slots. Missing materials are shown faded. **Enchant** then pays the price and raises the enchantment by one level.

An enchantment is dimmed while the table has too few [[#Bookshelves|bookshelves]] for it. When **Enchant** can't be used, its tooltip gives the reason. Books can't be placed in the item slot.

## Slots

Each enchantment takes up one slot on an item, whatever its level. The number of slots depends on the material.

| Material | Slots |
| --- | ---: |
| Wood, stone, leather | 1 |
| Copper, iron, chainmail, bow, crossbow, shield, fishing rod, turtle shell | 2 |
| Diamond, trident, mace | 3 |
| Gold, netherite | 4 |

### Extra slots

Three upgrades add one slot each. An item can have each upgrade once, so a golden or netherite item can have up to 7 slots. Upgrades are bought at the enchanting table and don't need bookshelves.

| Upgrade | Cost |
| --- | --- |
| Overworld | {{icon diamond_block}}1 [[Block of Diamond]] and {{icon gold_block}}1 [[Block of Gold]] |
| Nether | 1 [[Wither Skeleton Skull]] |
| End | {{icon shulker_shell}}4 [[Shulker Shell]]s |

### Compatibility

Enchantments that are mutually exclusive in vanilla because they are similar can share an item here. A weapon can have [[Sharpness]], [[Smite]], [[Bane of Arthropods]], [[Bane of Illagers]] and [[Breach]], and a piece of armor can have every kind of [[Protection]].

These still exclude each other:

- [[Silk Touch]] with [[Fortune]] or [[Smelting]]
- [[Fire Aspect]] with [[Frost Aspect]]
- [[Riptide]] with [[Loyalty]] or [[Channeling]]
- [[Depth Strider]] with [[Frost Walker]]
- [[Multishot]] with [[Piercing]]

Breach can be put on swords, axes and spears as well as maces.

## Bookshelves

[[mc:Bookshelf|Bookshelves]] are placed around the table as in vanilla, and up to 15 count. Each level of an enchantment needs a minimum number of them. The same number is needed whether the level is paid for with materials or with an enchanted book.

The number comes from *m*, the lowest [[mc:Enchanting mechanics|modified enchantment level]] at which a vanilla table can offer that level:

{{formula
bookshelves = min(15, ⌈{m / 2}⌉), or 0 if m ≤ 8
}}

For this mod's enchantments, *m* is 10 times the level. Enchantments that a vanilla table never offers need 15.

| Enchantment | Bookshelves |
| --- | ---: |
| [[Efficiency]] I, [[Unbreaking]] I, [[Sharpness]] I, [[Protection]] I, [[Power]] I | 0 |
| [[Excavating]], [[Felling]], [[Harvesting]], [[Magnetism]], [[Smelting]], [[Step Assist]], [[Grapple]] I | 5 |
| Efficiency II | 6 |
| Silk Touch | 8 |
| [[Reach]] II, Grapple II | 10 |
| Efficiency III, Unbreaking III | 11 |
| Fortune II | 12 |
| Efficiency V, Protection IV, Fortune III, [[Beheading]] III, [[Rebounding]] III | 15 |
| Enchantments a vanilla enchanting table never offers, such as [[Frost Walker]] and [[Swift Sneak]] | 15 |

Levels IV and V of every enchantment except Efficiency also need [[Blazing Bookshelf|blazing bookshelves]], 5 for level IV and 10 for level V:

{{formula
blazing bookshelves = 5 × (level − 3)
}}
Blazing bookshelves count as ordinary bookshelves too.

## Costs

### Rising costs

Level I costs 16 of the material, and each level after it costs 16 more than the one before:

{{formula
cost of level n = 16 × n
cost of levels 1 to n = 8 × n × (n + 1)
}}

| | I | II | III | IV | V |
| --- | ---: | ---: | ---: | ---: | ---: |
| This level | 16 | 32 | 48 | 64 | 80 |
| In total | 16 | 48 | 96 | 160 | 240 |

| Material | Enchantments |
| --- | --- |
| {{icon redstone}}[[Redstone Dust]] | [[Efficiency]], [[Quick Charge]] |
| {{icon copper_ingot}}[[Copper Ingot]] | [[Unbreaking]] |
| {{icon iron_ingot}}[[Iron Ingot]] | [[Protection]], [[Magnetism]], [[Bulwark]] |
| {{icon lapis_lazuli}}[[Lapis Lazuli]] | [[Fortune]], [[Looting]], [[Luck of the Sea]] |
| {{icon emerald}}[[Emerald]] | [[Bane of Illagers]] |
| {{icon amethyst_shard}}[[Amethyst Shard]] | [[Sharpness]], [[Power]] |
| {{icon flint}}[[Flint]] | [[Piercing]], [[Felling]] |
| {{icon string}}[[String]] | [[Lure]], [[Multishot]] |
| {{icon gold_ingot}}[[Gold Ingot]] | [[Density]] |
| {{icon bone_meal}}[[Bone Meal]] | [[Harvesting]] |
| {{icon bone}}[[Bone]] | [[Beheading]] |
| {{icon rotten_flesh}}[[Rotten Flesh]] | [[Smite]] |
| {{icon spider_eye}}[[Spider Eye]] | [[Bane of Arthropods]] |
| {{icon slime_ball}}[[Slimeball]] | [[mc:Knockback (enchantment)|Knockback]], [[Punch]], [[Rebounding]], [[Step Assist]], [[Grapple]] |
| {{icon feather}}[[Feather]] | [[Feather Falling]] |
| {{icon leather}}[[Leather]] | [[Projectile Protection]] |
| {{icon magma_block}}[[Magma Block]] | [[Fire Protection]] |
| {{icon cactus}}[[Cactus]] | [[Thorns]] |
| {{icon wind_charge}}[[Wind Charge]] | [[Sweeping Edge]] |
| {{icon prismarine_crystals}}[[Prismarine Crystals]] | [[Aqua Affinity]] |
| {{icon prismarine_shard}}[[Prismarine Shard]] | [[Depth Strider]], [[Impaling]] |
| {{icon snow_block}}[[Snow Block]] | [[Frost Walker]], [[Frost Aspect]] |
| {{icon soul_soil}}[[Soul Soil]] | [[Soul Speed]] |

### Flat costs

Every level costs 4 of the material, so *n* levels cost 4 × *n*.

| Material | Enchantments |
| --- | --- |
| {{icon blaze_rod}}[[Blaze Rod]] | [[Fire Aspect]], [[Flame]], [[Smelting]] |
| {{icon cobweb}}[[Cobweb]] | [[Silk Touch]] |
| {{icon tnt}}[[TNT]] | [[Excavating]] |
| {{icon obsidian}}[[Obsidian]] | [[Blast Protection]] |
| {{icon pufferfish}}[[mc:Pufferfish (item)|Pufferfish]] | [[Respiration]] |
| {{icon diamond}}[[Diamond]] | [[Breach]], [[mc:Infinity|Infinity]] |
| {{icon ender_pearl}}[[Ender Pearl]] | [[Reach]], [[Loyalty]] |
| {{icon breeze_rod}}[[Breeze Rod]] | [[Lunge]], [[Wind Burst]] |
| {{icon echo_shard}}[[Echo Shard]] | [[Swift Sneak]] |
| {{icon nautilus_shell}}[[Nautilus Shell]] | [[Riptide]] |

[[Channeling]] costs 1 {{icon heart_of_the_sea}}[[Heart of the Sea]]. [[Mending]] and [[Curse|curses]] can't be made at the table.

## Enchanted books

An [[enchanted book]] placed in a material slot raises an enchantment straight to the book's level, without materials. The item still needs a free slot, and the table needs the bookshelves for that level. The enchantment is used up from the book.

Two enchanted books can be combined at an [[mc:Anvil|anvil]] for free. As in vanilla, two books of the same level make one of the next level, up to the enchantment's maximum. Books can't be applied to items at an anvil.

Enchantments on [[Loot|chest loot]], fished items and mobs' gear are level III at most. [[Librarian]]s sell level I books, mostly of enchantments for tools and movement.

## Moving enchantments

{{picture anvil-transfer.webp|Moving enchantments from a diamond sword to a netherite sword.}}

An anvil moves every enchantment, curse and slot upgrade from one item to another of the same kind, for free. The new, unenchanted item goes on the left and the enchanted item on the right. The two can be of different materials. The enchanted item is used up.

If the new item has too few slots, the anvil produces nothing and shows how many slots are needed. [[Smithing|Upgrading]] diamond gear to netherite also keeps its enchantments.

An anvil also renames items for free.

## Removing enchantments

The cross next to an enchantment in the table's list removes it when it is clicked twice. A [[grindstone]] also removes enchantments. Either way frees the slots, and the materials are lost.

Curses, such as [[Curse of Binding]], don't take up a slot. The table can remove a curse for 32 {{icon gold_ingot}}[[Gold Ingot]]s.

## See also

- [[New enchantments]]
- [[Durability]]
