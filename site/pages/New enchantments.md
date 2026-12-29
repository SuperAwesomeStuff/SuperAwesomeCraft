group: Gameplay
icon: minecraft:enchanted_book
redirects: Bane of Illagers > Bane of Illagers, Beheading > Beheading, Bulwark > Bulwark, Excavating > Excavating, Felling > Felling, Frost Aspect > Frost Aspect, Grapple > Grapple, Harvesting > Harvesting, Magnetism > Magnetism, Reach > Reach, Rebounding > Rebounding, Smelting > Smelting, Step Assist > Step Assist

**Super Awesome Craft** adds 13 [[Enchanting|enchantments]]. They are applied at an [[enchanting table]] like any other, and each takes up one slot.

| Enchantment | Items | Maximum level | Material |
| --- | --- | ---: | --- |
| [[#Bane of Illagers]] | Melee weapons | V | {{icon emerald}}[[mc:Emerald]] |
| [[#Beheading]] | Swords, spears, axes | III | {{icon bone}}[[mc:Bone]] |
| [[#Bulwark]] | Shield | II | {{icon iron_ingot}}[[mc:Iron Ingot]] |
| [[#Excavating]] | Pickaxes, shovels | I | {{icon tnt}}[[mc:TNT]] |
| [[#Felling]] | Axes | I | {{icon flint}}[[mc:Flint]] |
| [[#Frost Aspect]] | Melee weapons | II | {{icon snow_block}}[[mc:Snow Block]] |
| [[#Grapple]] | Fishing rods | II | {{icon slime_ball}}[[mc:Slimeball]] |
| [[#Harvesting]] | Hoes | I | {{icon bone_meal}}[[mc:Bone Meal]] |
| [[#Magnetism]] | Tools, weapons | I | {{icon iron_ingot}}[[mc:Iron Ingot]] |
| [[#Reach]] | Chestplates | II | {{icon ender_pearl}}[[mc:Ender Pearl]] |
| [[#Rebounding]] | Chestplates | III | {{icon slime_ball}}[[mc:Slimeball]] |
| [[#Smelting]] | Pickaxes, shovels, axes, hoes, shears | I | {{icon blaze_rod}}[[mc:Blaze Rod]] |
| [[#Step Assist]] | Boots | I | {{icon slime_ball}}[[mc:Slimeball]] |

## Tools

[[Sneaking]] while using Excavating, Felling or Harvesting affects a single block. Every block they break costs [[durability]].

### Excavating

{{picture excavating.webp|One use of a pickaxe with Excavating, and one without.}}

Excavating mines a 3×3 area around the block that is mined. It only includes blocks the tool is suited to, and it leaves blocks whose [[mc:Breaking#Blocks by hardness|hardness]] is more than 0.5 above that of the mined block.

Mining speed is multiplied by 0.3, unless the tool would mine the block instantly. That is the case if its speed is at least 30 times the block's hardness.

### Felling

Felling cuts down a [[tree]] from the mined log up, including its branches. It cuts up to 192 logs at a time. The logs have to touch leaves that grew naturally, or the wart blocks of a [[mc:Crimson Fungus|huge fungus]], so log buildings aren't affected.

### Grapple

The hook of a [[fishing rod]] with Grapple sticks to the first block it touches, and the line holds the player. It also casts farther: up to 32 blocks at level I and 40 at level II, instead of 24. In water it works like any other fishing rod.

| Control | On the line |
| --- | --- |
| Jump | Climbs, at 4 blocks per second at level I and 6 at level II |
| Sneak | Lowers the player at the same speed |
| Movement keys | Swing |
| Use | Lets go, which costs 1 [[durability]] |

The line bends around the corners of blocks, up to 8 times, and the player climbs and swings from the nearest bend. It straightens when they move back past the corner.

A player who presses jump again within 2.5 blocks of the hook, or of a top edge the line bends over, hops up over that edge, still on the line. Holding jump all the way up to a bend also carries the player over the edge or around the corner, even if there is a [[mc:Fence|fence]] along the edge. The player needs room to stand on top.

After letting go in the air, the player can't cast a rod with Grapple again until they are on the ground, in water, on a [[ladder]] or riding something.

The player climbs through a [[cobweb]] at 4 blocks per second at both levels. On the way down, they sink through it at about 0.08 blocks per second, as without the line. The line keeps getting longer at its normal speed while sneak is held, and releasing sneak doesn't stop the player until the line is tight again. While the player rides something, the line doesn't pull or hold them. It does again once they get off.

The line also lets go if the block it is stuck to is removed, or if the player teleports.

The player takes no [[fall damage]] while the line holds. [[Elytra]] don't open, and hooking a block while gliding ends the glide.

### Harvesting

Harvesting makes a hoe mine and till a 3×3 area. Mining follows the same rules for speed and hardness as Excavating. Using the hoe on a ripe [[mc:Farming|crop]] harvests and replants every ripe crop in the 3×3 area. It doesn't work on [[nether wart]].

### Magnetism

Drops from blocks the player mines and mobs the player kills in melee go straight into the player's inventory.

### Smelting

Mined blocks drop what they would [[mc:Smelting|smelt]] into. [[Sand]], for example, drops [[glass]]. It gives no extra drops, and it can't be combined with [[Silk Touch]].

## Weapons

### Bane of Illagers

Attacks deal extra [[damage]] to [[illager]]s:

{{formula
extra damage = 2.5 × level
}}

### Beheading

Each level gives a 10% chance for a killed mob to drop [[Mob heads|its head]]. This is on top of the chance *p* that any kill has:

{{formula
chance = 1 − (1 − p) × (1 − 0.1 × level)
}}

### Frost Aspect

Attacks [[mc:Powder Snow#Freezing|freeze]] the target for 4 seconds per level. A target that has been freezing for 7 seconds starts to take damage. [[Blaze]]s, [[magma cube]]s and [[strider]]s take five times as much. It can't be combined with [[Fire Aspect]].

## Armor and shields

### Bulwark

A held [[shield]] reduces [[mc:Knockback (mechanic)|knockback]] by 50% per level, whether or not it is raised. At level II, the player takes no knockback.

Blocking a melee attack has a 15% chance per level to disarm the attacker for 5 seconds, which is 30% at level II. A disarmed mob's attacks do nothing. A disarmed player's weapon goes on cooldown, along with every item of the same type, and attacks with it do nothing. A different weapon still works, and so do bare hands.

### Reach

The player can break and place blocks 1 block farther away per level. In Survival the distance is 5.5 blocks at level I and 6.5 at level II, instead of 4.5. Reach has no effect on attacks.

### Rebounding

Melee attackers are knocked away from the wearer, at a speed that depends on the level:

{{formula
speed in blocks per tick = 0.6 + 0.4 × (level − 1)
}}

This is 0.6 at level I, 1 at level II and 1.4 at level III. A quarter of that speed is added upward.

### Step Assist

The wearer walks up full blocks without jumping. Their step height is 1.1 blocks instead of 0.6.
