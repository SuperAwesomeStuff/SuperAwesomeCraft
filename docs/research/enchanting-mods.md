# Research: Enchanting and Gear Overhaul Mods

**Status:** built, see [Season 1 enchanting](../season-1/enchanting/README.md). The material and weapon-type mods feed the open raw-stats question. Checked November 2026 against vanilla 26.3 and the 26.4 snapshots, Apothic Enchanting 2.1.0 (`4d167fd`) and Quark (`b868e5c`).

## Stats and abilities from gear

- **Silent Gear: the material sets stats and a trait.** Tools are built from parts, and each material's traits depend on the part it is used in. Jagged and Sharp get stronger as the tool wears, and Bastion gives +1 to +5 armour. Most traits stop at level 5. Players can't read the combinations without a guide *(inference)*. ([traits](https://github.com/SilentChaos512/Silent-Gear/wiki/Traits-(1.21.x)), [Modrinth](https://modrinth.com/mod/silent-gear))
- **[Spartan Weaponry](https://modrinth.com/mod/spartan-weaponry): the weapon type sets behaviour and the material sets damage.** Spears, lances and pikes get reach, longswords sweep, warhammers pierce armour. Daggers do 3× from behind, rapiers 3× against unarmoured targets, lances 2× while mounted. This gives sideways choice inside one tier.
- **[Artifacts](https://modrinth.com/mod/artifacts): each accessory does one clear thing and [comes from one kind of place](https://github.com/ochotonida/artifacts/wiki/Items).** Digging Claws come from Mineshafts, Night Vision Goggles from shipwrecks. They can't be crafted, so the only source is chest luck.
- **[Relics](https://modrinth.com/mod/relics-mod): accessories level up by using their ability.** Random stats with paid rerolls make it a gamble. Research is saved to the player, so later copies arrive known *(unverified: [guide](https://www.minecraft-guides.com/mod/relics/wiki/how-relics-work/))*.
- **[Enigmatic Legacy](https://www.curseforge.com/minecraft/mc-mods/enigmatic-legacy): a permanent opt-in trade-off.** The [Ring of the Seven Curses](https://github.com/Aizistral-Studios/Enigmatic-Legacy/wiki/Ring-of-the-Seven-Curses) can't be removed. The wearer takes double damage, deals 50% less to monsters and can't sleep, and gets +1 Looting, +1 Fortune and access to special items.

## Lessons from enchanting mods

- **A full list with no limit leads to one best set.** The [Enchanting Infuser](https://modrinth.com/mod/enchanting-infuser) lets you pick any enchantment and level. Cost and bookshelves are its only brakes.
- **Players want to move enchantments without loss.** [Grind Enchantments](https://modrinth.com/mod/grind-enchantments) does only this and has about 4.2M downloads.
- **Vanilla never explains an enchantment.** [Enchantment Descriptions](https://modrinth.com/mod/enchantment-descriptions) (LGPL-2.1) adds one line per enchantment to tooltips.
- **Hidden rules confuse players.** Quark's candle colours can't be seen in-game *(inference)*. Apothic's infusion doesn't say which stat is missing ([guide](https://www.minecraft-guides.com/mod-guides/apothic-enchanting-guide/)).
- **Built tables are shared and personal costs aren't.** One Apothic table serves everyone, but XP and offers are per player. Quark keeps a half-built board in the table's block entity, so a second player has to wait or find another table.

## Mechanics worth knowing

**[Apothic Enchanting](https://github.com/Shadows-of-Fire/Apothic-Enchanting)** (NeoForge, MIT)

- Blocks around the table give three stats: Eterna (power, 0 to 100), Quanta (variance) and Arcana (rarity and number of enchantments).
- Each shelf type has its own Eterna cap, so more of the same shelf stops helping. Hellshelves stop at 45, infused ones at 60, Deepshelves at 70, Endshelves at 90 and Draconic Endshelves at 100.
- Some infusion recipes need a stat between two values, such as Quanta 25 to 75. The biggest table isn't always the right one.
- Max levels rise to the highest level whose minimum power is under 200 (`computeDefaultMaxLevel`).
- The library adds 2^(level−1) points per book. You can take out any level up to the highest one deposited, so duplicates are useful. It holds up to level 16, and the Ender Library up to 31.
- Removal improves in steps. The Scrapping Tome saves half the enchantments and destroys the item, the Superior one saves all, and the Extraction Tome also keeps the item.

**[Quark Matrix Enchanting](https://github.com/VazkiiMods/Quark)**

- Enchantments are shapes of 5 or 6 cells on a 5×5 board. You pay XP for a random piece and only placed pieces count, so space is the limit.
- Duplicates merge to raise the level. Up to 4 candles of a colour each multiply the matching enchantments' odds by 1.125.

**[Ars Nouveau](https://ars.guide/book/enchanting/how_to_enchant/)**

- Every level is a fixed recipe on an altar with pedestals, and an item needs the previous level first.
- Fortune I takes 1 Diamond and 6,000 Source, II takes 4 Diamonds and 8,000, III takes a Diamond Block, 2 Lapis Blocks and 9,000, plus essences and Source Blocks. ([recipes](https://github.com/baileyholl/Ars-Nouveau/tree/main/src/generated/resources/data/ars_nouveau/recipe))
- Source is generated by farms and mobs, so the cost is a shared flow instead of personal XP *(inference)*.

**[Botania Mana Enchanter](https://github.com/VazkiiMods/Botania/blob/1.21.1/Xplat/src/main/resources/assets/botania/lang/en_us.json)**

- A multiblock applies dropped enchanted books without using them up. One Fortune III book can serve a whole server.

## Vanilla enchantment data

- Since 1.21 (24w18a), enchantments are JSON in `data/<namespace>/enchantment`. ([definition](https://minecraft.wiki/w/Enchantment_definition))
- **Fields:** `description`, `exclusive_set`, `supported_items`, `primary_items`, `weight`, `max_level` (1 to 255), `min_cost`, `max_cost`, `anvil_cost`, `slots`, `effects`. `description` holds the name, not an explanation.
- **Value effects** cover damage, protection, armour effectiveness, knockback, equipment drops, ammo use, projectile count and spread, piercing, fishing and `item_damage`.
- **Entity effects** run on `hit_block`, `tick`, `projectile_spawned`, `post_attack`, `post_piercing_attack` and `location_changed`. Actions include `apply_mob_effect`, `apply_impulse` (1.21.11), `damage_entity`, `explode`, `ignite`, `replace_block`, `summon_entity` and `run_function`.
- Components such as `attributes`, `damage_immunity` and `prevent_equipment_drop` also work. Anything else needs code.
- [26.1](https://minecraft.wiki/w/Java_Edition_26.1) made Villager trades data-driven, enchanted books included. [26.3](https://minecraft.wiki/w/Java_Edition_26.3) added the `enchantment_level` context provider. The table, anvil and grindstone work the same from 26.1 to the [26.4](https://minecraft.wiki/w/Java_Edition_26.4) snapshots.

See also [Ascendant Arcana](ascendant-arcana.md), [Tinkers' Construct](tinkers-construct.md) and [server gear systems](server-gear-systems.md).
