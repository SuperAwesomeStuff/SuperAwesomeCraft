# Research: Tinkers' Construct 3 Modifiers

**Status:** partly built, see [Season 1 enchanting](../season-1/enchanting/README.md). Material stats and weapon mechanics feed the open raw-stats and parallel-materials questions. Checked November 2026 against the [1.20.1 branch](https://github.com/SlimeKnights/TinkersConstruct/tree/1.20.1) at commit `1b1d701`. Values come from its data files unless noted. See also [tool levelling](tool-levelling.md).

## Findings

- **Two kinds of price.** Stat modifiers cost dozens of a farmable item. Behaviour modifiers cost 3 to 5 specific items that mark a milestone, such as a blast furnace, an elytra or an echo shard. ([modifier recipes](https://github.com/SlimeKnights/TinkersConstruct/tree/1.20.1/src/generated/resources/data/tconstruct/recipes/tools/modifiers))
- **Material cost per level is flat, and slots do the balancing.** Haste V costs 225 redstone, but its real price is five of ten possible upgrade slots. ([IncrementalModifierRecipe](https://github.com/SlimeKnights/TinkersConstruct/blob/1.20.1/src/main/java/slimeknights/tconstruct/library/recipe/modifiers/adding/IncrementalModifierRecipe.java))
- **Partial payment works.** `incremental_modifier` recipes take any amount at a time, and a partial level gives a scaled effect where the effect supports it. An overshoot is refunded. ([recipe docs](https://slimeknights.github.io/docs/json/recipes/modifiers))
- **Luck is gated by rarer materials instead of more slots.** Levels 2 and 3 cost no extra slot.
- **Stats and tier are separate.** The head material sets the stats. One Diamond, Emerald or Netherite modifier sets the mining tier to Diamond, Iron or Netherite. A fast rose gold head at gold tier is fixed by a single diamond.
- **Slot scarcity prevents a best tool.** The [FAQ](https://slimeknights.github.io/faq/tinkers-construct-3) gives "no best tool" as a goal. There are no diminishing returns. Tools stop at 10 upgrade slots and 2 ability slots, or 15 upgrade slots with Gilded, which trades 1 ability slot for 2 upgrade slots.
- **One-off items add slots.** A book and quill, a music disc and a mob head each give 1 upgrade slot.
- **An armour set with only defence choices is disliked.** Add-on authors call Plate "severely underpowered" and say its two parts limit customising. *(community: [armor extension](https://modrinth.com/mod/tconstruct-armor-extension), [Tinkers' Things](https://github.com/SlimeKnights/TinkersThings/releases))*
- **Parts and the smeltery are where new players struggle.** Forum threads complain about [smeltery setup](https://forum.feed-the-beast.com/threads/tinkers-construct-how-to-start-out.31427/) and [adding modifiers one at a time](https://forum.feed-the-beast.com/goto/post?id=1157235). These are mostly about TiC 1 and 2, so treat them as weak evidence. The FAQ assumes JEI, so the knowledge sits in a recipe viewer.

## Material stats

From the [stats files](https://github.com/SlimeKnights/TinkersConstruct/tree/1.20.1/src/generated/resources/data/tconstruct/tinkering/materials/stats). At the diamond and netherite tiers, materials trade durability, speed and attack against each other.

| Head | Durability | Mining speed | Attack | Mining tier |
|---|---|---|---|---|
| Flint | 85 | 3.5 | 1.25 | stone |
| Copper | 210 | 5.0 | 0.5 | iron |
| Iron | 250 | 6.0 | 2.0 | iron |
| Rose gold | 175 | 9.0 | 1.0 | gold |
| Slimesteel | 1,040 | 6.0 | 2.5 | diamond |
| Cobalt | 800 | 6.5 | 2.25 | diamond |
| Hepatizon | 975 | 8.0 | 2.5 | netherite |
| Manyullyn | 1,250 | 6.5 | 3.5 | netherite |
| Queen's slime | 1,650 | 6.0 | 2.0 | netherite |

## Modifier numbers

From the recipes above and the [modifier definitions](https://github.com/SlimeKnights/TinkersConstruct/tree/1.20.1/src/generated/resources/data/tconstruct/tinkering/modifiers). Costs are per level.

- **Haste** (max 5): 45 redstone. +4 mining speed, or +10% on armour.
- **Sharpness** (max 5): 36 quartz. +0.75 attack damage.
- **Swiftstrike** (max 5): 72 amethyst shards. +5% attack speed.
- **Killager** (max 5): 45 lapis. Damage against illagers and villagers.
- **Reinforced** (max 5): 4 emerald reinforcements. Ignores 25 / 45 / 60 / 70 / 75% of durability damage.
- **Luck:** level 1 takes 2 lapis blocks, 2 copper ingots and a flower. Level 2 takes 2 gold ingots, a golden carrot and 2 ender pearls. Level 3 takes 2 rose gold ingots, a rabbit foot, a diamond and a name tag.
- **Diamond:** +500 durability, +0.5 damage, +2 mining speed.
- **Emerald:** +50% base durability.
- **Netherite:** +20% durability, +20% damage, +25% mining speed, fire immunity.
- **Unbreakable:** 2 shulker shells, dragon's breath, 2 netherite ingots. Needs Netherite and Reinforced V first.
- **Wings:** an elytra and 2 ability slots, on a chestplate.
- **Soulbound:** 1 echo shard.
- **Protection types:** 5 reinforcements per level (iron for Projectile, obsidian for Blast, seared for Fire, gold for Magic, cobalt for Melee). Total protection stops at 80% ([best-tool page](https://slimeknights.github.io/faq/best-tool)).

Haste is linear, so Haste V adds 20 speed. Vanilla Efficiency V adds 26 (level² + 1). A block is mined instantly when break speed reaches 30 × its hardness, which is 45 for stone.

## Area tools

The tool type sets the shape and the Expanded modifier grows it. Broad tools pay with speed and one fewer upgrade slot, and get extra durability because they break more blocks. ([tool definitions](https://github.com/SlimeKnights/TinkersConstruct/tree/1.20.1/src/generated/resources/data/tconstruct/tinkering/tool_definitions), [area code](https://github.com/SlimeKnights/TinkersConstruct/tree/1.20.1/src/main/java/slimeknights/tconstruct/library/tools/definition/module/aoe))

| Tool | Shape | Expanded | Durability / speed / damage |
|---|---|---|---|
| Sledge Hammer | 3×3 | 5×3, then 5×5 | ×4 / ×0.4 / ×1.35 |
| Excavator | 3×3 | 5×3, then 5×5 | ×3.75 / ×0.3 / ×1.2 |
| Vein Hammer | connected blocks within 2 | +1 distance | ×5 / ×0.3 / ×1.25 |
| Broad Axe | whole tree | wider, deeper search | ×4.25 / ×0.3 / ×1.65 |
| Scythe | 3×3×3 | larger box | ×2.5 / ×0.45 |

## Weapon and armour mechanics

- **Fit vanilla combat as data:** attack speed, damage by mob type, bonus damage while sprinting, head drops, knockback and launching (`apply_impulse`, 1.21.11).
- **Need code or clash with vanilla:** off-hand attacks, parrying with a sword, thrown melee weapons, a larger sweep radius.
- **Removed by TiC 3** ([removed features](https://slimeknights.github.io/docs/removed)): the longsword "was not distinct enough from broadswords", and the rapier was "completely OP in PvP".
- **Three armour sets split by role** ([What's New](https://slimeknights.github.io/docs/whats-new)). Chestplate slots: Plate has 3 defence and 2 upgrade. Travelers has 2 defence, 2 upgrade and 1 ability. The slime suit has 3 upgrade and 2 ability, with no defence slots.
- **Plate stops at 16 armour points.** Diamond is needed for the full 20 (FAQ).

## Versions

- The latest official release is 3.12.1.231 for 1.20.1 (Forge and NeoForge), 22 September 2026. There is no official 1.21 build. ([Modrinth API](https://api.modrinth.com/v2/project/tinkers-construct/version))
- 1.21.1 exists only as unofficial forks such as [Modern Foundry](https://www.modpackindex.com/mod/210442/modern-foundry-migration-edition-unofficial) *(unverified: index listing only)*.
