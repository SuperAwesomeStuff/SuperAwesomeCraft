group: The Nether
icon: minecraft:netherite_chestplate

{{about This article is about the changes to netherite armor in Super Awesome Craft. For everything else, see [[mc:Armor|Armor]] on the Minecraft Wiki.}}

{{picture netherite-armor-bar.webp|The armor bar with a full set of netherite armor.}}

**Netherite armor** gives 1 more [[mc:Armor|armor]] point for each piece than in vanilla. A full set gives 24 points instead of 20.

| Piece | Armor | Vanilla |
| --- | ---: | ---: |
| {{icon netherite_helmet}}Helmet | 4 | 3 |
| {{icon netherite_chestplate}}Chestplate | 9 | 8 |
| {{icon netherite_leggings}}Leggings | 7 | 6 |
| {{icon netherite_boots}}Boots | 4 | 3 |
| Full set | 24 | 20 |

Points above 20 are shown in light blue over the armor bar. [[mc:Armor#Armor toughness|Armor toughness]] and knockback resistance are unchanged.

## Damage

The game's formula for armor is the same as in vanilla. A strong attack ignores part of the wearer's armor, and at most 20 of the points that are left count:

{{formula
points that count = min(20, max({armor / 5}, armor − {4 × damage / toughness + 8}))
damage taken = damage × (1 − {points that count / 25})
}}

With a full set of netherite armor, which has 12 toughness, the extra points make the most difference against strong attacks. This table shows what one hit from a piglin's golden sword takes off a player without enchantments.

| Difficulty | Damage before armor | With 20 armor | With 24 armor |
| --- | ---: | ---: | ---: |
| Normal | 12 | 3.6 | 2.4 |
| Hard | 18 | 6.2 | 3.6 |

An [[Armored Elytra]] with a netherite chestplate has the extra point too.
