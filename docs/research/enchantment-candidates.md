# Research: New Enchantment Candidates for Season 1

**Status:** open, feeds the choice of further enchantments. The ones already taken are built, see [Season 1 enchanting](../season-1/enchanting/README.md). Facts gathered November 2026.

A new enchantment has to do something no vanilla one does. One that does the same thing as a vanilla enchantment uses the vanilla name and goes on more items.

**Mods named below:**

- **TiC:** Tinkers' Construct, `1.20.1` [lang file](https://raw.githubusercontent.com/SlimeKnights/TinkersConstruct/1.20.1/src/main/resources/assets/tconstruct/lang/en_us.json), part of it read only in summary. Prices and tool stats are in [Tinkers' Construct](tinkers-construct.md).
- **Apothic:** Apothic Enchanting, `1.21` [lang file](https://github.com/Shadows-of-Fire/Apothic-Enchanting/blob/1.21/src/main/resources/assets/apothic_enchanting/lang/en_us.json). Its max levels and items are unverified.
- **Ensorcellation:** `1.20.x` [lang file](https://github.com/CoFH/Ensorcellation/blob/master/src/main/resources/assets/ensorcellation/lang/en_us.json). Its levels are unverified.
- **Enchancement:** [README](https://github.com/MoriyaShiine/enchancement). Its lang file was not read.

**Build cost:** *Data* means vanilla [enchantment JSON](https://minecraft.wiki/w/Enchantment_definition) is enough. *Data+* adds a small Fabric hook, such as a loot table modifier through `LootTableEvents`. *Code* means mixins or event handlers. Attribute names such as `jump_strength` and `max_health` are from memory of 1.20.5+ *(unverified)*.

## Tools

- **T5 Exchanging** (TiC). Pick, shovel, axe. Breaking a block replaces it with the block in your off-hand. Code. Serves builders. It must respect block entities and protection, and it is simplest when exclusive with Excavating and Felling.
- **T6 Glowing** (TiC). Pick, shovel. Use the tool to place a light. Code. Placing a real torch from the inventory is the easiest version to understand.
- **T7 Momentum** (TiC). Pick, shovel. Each block mined in a row adds mining speed for a few seconds. Code. TiC's text gives no numbers *(unverified)*.
- **T8 Steady Hand** (Apothic Miner's Fervor, reworked). Pick, shovel, axe. Mining is much faster but never instant, so a slip doesn't delete a wall. Code. It may work better as a toggle on Efficiency.
- **T10 Vein Mining** (TiC Vein Hammer, Enchancement Extracting). Pick. Breaking one ore breaks the connected vein, up to a cap. Code, the same search as Felling. Extracting takes only the ore and leaves the stone.
- **T14 Shearing** (Apothic Growth Serum, Worker Exploitation, Chromatic Aberration). Shears. Wool regrows, doubles, or comes out a random colour. Data+ or code. Low priority.

## Melee weapons

Under the 1.9+ cooldown, raw damage is felt on every full swing. Effects that trigger on hit also fire on weak spam hits unless they need a critical hit, as TiC's Necrotic does.

- **W3 Lifesteal** (TiC Necrotic, Ensorcellation and Enchancement Leech). Sword, axe, spear. Heals a share of critical-hit damage, or a flat amount per kill. The kill version is Data, the proportional one Code. Overpowered if uncapped, and it would undercut Heart upgrades.
- **W5 Momentum Strike** (TiC Charge Attack). Sword, axe. Bonus damage while sprinting. Data, with an `entity_properties` condition. Keep it off the spear, whose charge attack is similar.
- **W6 Insatiable** (TiC). Sword, axe. Repeated hits on one target add damage. Code. Strong on bosses, so cap the stacks. TiC's numbers were not read *(unverified)*.
- **W7 Opening Blow** (Ensorcellation Instigating). Sword, axe, spear. Extra damage against targets at full health. Code. Ensorcellation's 2× is overpowered; 25 to 50% on charged hits is safer.
- **W8 Cleaving** (vanilla Combat Tests, [never released](https://minecraft.wiki/w/Enchantment)). Axe. Extra damage and longer shield disabling. Data for the damage, Code for the shield time.
- **W9 Sweeping Reach** (TiC Cleaver). Sword. Larger sweep radius. Code, because the sweep box is hard-coded. Close to Sweeping Edge.
- **W10 Padded** (TiC). Sword, axe, spear. Less knockback, so targets stay in reach. Data, a negative `knockback` value.
- **W12 Bane of Enders** (Ensorcellation Ender Disruption). Melee weapons. Extra damage to Endermen, endermites, shulkers and the Dragon, and a short block on teleporting. Data for the damage, Code for the teleport. Check the damage against the Dragon.
- **W13 Cavalier** (Ensorcellation, Apothic Mounted Strike). Sword, axe. Extra damage while riding. Data. Overlaps the spear.
- **W14 Berserk** (Enchancement, Apothic Berserker's Fury). Sword, axe. More damage as your health drops. Code. Can make hard fights easy for skilled players.
- **W15 Thunderstruck** (Enchancement). Mace. A smash chains to nearby mobs. Code. The [mace](https://minecraft.wiki/w/Mace) is already the strongest burst weapon.

## Ranged weapons

- **R1 Quick Draw** (Ensorcellation). Bow. Reaches full draw faster. Code, because draw time isn't a value effect. The bow's version of Quick Charge.
- **R2 Volley** (Ensorcellation). Bow. Fires 3 arrows and uses one. Data (`projectile_count`, `projectile_spread`). This is Multishot on bows.
- **R3 Trueshot** (Ensorcellation). Bow, crossbow. Straighter, faster arrows. Data for spread, Code for speed.
- **R4 Hunter's Bounty** (Ensorcellation). Bow, crossbow. This is Looting on ranged weapons. Data (`equipment_drops`).
- **R5 Endless Quiver** (Apothic). Bow, crossbow. All arrows are free, tipped ones included. Data (`ammo_use`). Overpowered with tipped arrows. Infinity on crossbows is the safer form.
- **R6 Crescendo** (Apothic). Crossbow. Extra shots per reload. Code. Check the burst with fireworks.
- **R8 Warp** (Enchancement). Trident. Teleports you to a trident that missed. Code. Overlaps Ender Pearls.
- **R10 Grounding Shot** (original idea, no source mod). Bow, crossbow. Hitting a flying mob briefly stops its flight. Code, or a weaker Data version with Slow Falling.

## Armour and shields

- **A2 Night Vision** (Enchancement Perception). Helmet. Night Vision while worn. Data (`tick` with `apply_mob_effect`). Leave out Perception's view of mobs through walls.
- **A5 Magic Protection** (Ensorcellation, Apothic Occult Aversion). Any armour. Less magic damage. Data (`damage_protection`). Vanilla Protection already covers magic, so this is a specialist choice *(check)*.
- **A6 Vitality** (Ensorcellation, TiC Revitalizing). Chestplate. +2 max health per level. Data (`max_health`). It does the same job as Heart upgrades.
- **A7 Leaping** (TiC). Leggings, boots. Higher jumps. Data. Half a block more lets players clear fences.
- **A8 Double Jump** (TiC, Enchancement Gale). Leggings, boots. Extra jumps in mid-air. Code. Possibly overpowered for dodging.
- **A9 Gourmand** (Ensorcellation). Helmet. Food fills more. Code. [Lunge](https://minecraft.wiki/w/Lunge) costs hunger, so this also strengthens the spear.
- **A10 Soulbound** (TiC, Ensorcellation). Any item. It stays with you on death. Code. Changes the stakes of dying.
- **A12 Phalanx** (Ensorcellation). Shield. Move faster while blocking. Code.
- **A13 Reflective Defenses** (Apothic). Shield. Blocked attacks may hurt the attacker. Code. This is close to Thorns on shields.

## Rejected

- **More drops, worse with 3×3 mining or AFK farms:** T9 Prospector's Boon (Apothic, random ore from stone), T12 Angler's Bounty (Ensorcellation, extra catches), Scavenger (Apothic, loot tables roll twice).
- **T13 Grapple** (Enchancement). Built and dropped because it made climbing trivial. See [getting around](../season-1/getting-around/README.md).
- **T4 Air Affinity** (Ensorcellation). No useful way to fly and mine in a vanilla client.
- **A4 Icy Thorns** (Apothic). Too close to Thorns.
- **R7 Phasing** (Enchancement). Arrows pass through blocks and shields, which breaks cover and mob AI.
- **R9 Spearfishing** (Apothic). Flavour only.
- **Movement skills** (Enchancement Strafe, Dash, Slide). They compete with the Elytra.
- **Off-hand attacks and parrying swords** (TiC). They work against the attack cooldown and the shield.
