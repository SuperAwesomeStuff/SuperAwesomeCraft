# Research: Vanilla Tweaks "More Mob Heads"

**Status:** built, see [Season 1 tweaks](../season-1/tweaks.md). The mod ships the pack's head tables, and `Beheading` rolls them. Read November 2026 from the files of More Mob Heads 2.20.1 for Minecraft 26.3. The Frostbite section was checked on 2026-12-08.

**Licence:** the pack has no open-source licence. [Graves and corpses](graves-and-corpses.md) quotes Vanilla Tweaks' terms, which ask for credit.

## How the pack works

- Each mob has its own head-only table at `more_mob_heads:entities/<mob>`, the same path as its vanilla loot table. A mod can look one up by path and roll it alone, with the kill's `LootContext`.
- The pack replaces 83 vanilla entity tables with stubs. A cow kill rolls `minecraft:entities/cow`, then the tag `#vanillatweaks:entities/cow`, which lists `vanilla:entities/cow` (normal drops) and `#more_mob_heads:entities/cow` (the head).
- Because tables nest, one kill may fire Fabric's `MODIFY_DROPS` more than once. *Unverified.* The guard is to act only on the victim's own `getDefaultLootTable()`.
- It leaves out zombie, skeleton, wither skeleton, piglin and ender dragon, which have vanilla heads. Creeper is covered only for the Charged Creeper Head.
- The pack loads only on data format 121 (26.3), so each Minecraft update needs a new copy.

## A head's data

A head is always a `minecraft:player_head` with exactly three components:

- `minecraft:profile`, holding only a `textures` property that points to a `textures.minecraft.net` skin.
- `minecraft:item_name`, a plain string such as "Temperate Cow Head". It isn't `custom_name`, so the head isn't italic and can still be renamed.
- `minecraft:note_block_sound`, the mob's ambient sound.

Nothing marks a dropped head as coming from this pack.

The pack also overrides `data/minecraft/loot_table/blocks/player_head.json`, so a placed head keeps its name and sound when broken. *Unverified:* whether vanilla 26.3 already does this.

## Chance

- Every table needs `killed_by_player`, plus `random_chance_with_enchanted_bonus` on `minecraft:looting`.
- Rolling a table once gives the pack's own chance, not a certain head. A certain head needs the chance condition forced to pass (`LootItemRandomChanceWithEnchantedBonusCondition` and `LootItemRandomChanceCondition`). Name and variant conditions must still apply. Rolling again until a head drops can still miss for rare mobs.

| Base chance | Examples |
|---|---|
| 100% | Elder Guardian, Warden, Wither, Sniffer, Camel, Wandering Trader, Charged Creeper |
| 20 to 50% | Zombie Villager 50%, Dolphin and Cat 33%, Evoker and Ravager 25%, wolves 20% |
| 5 to 15% | most fish, Phantom and Turtle 10%, Husk and Stray 6%, Drowned and Iron Golem 5% |
| 0.5 to 3% | Hoglin 3%, Cow, Pig and Chicken 1%, Enderman, Spider and Blaze 0.5% |

Looting adds little. A Cow goes from 1% to 1.3% at Looting III.

## Variants

The tables pick variants from the killed mob, so rolling the table gives the right head:

- Conditional `set_components` on one entry, where the last match wins (cow, pig, chicken, copper golem).
- An `alternatives` entry with one child per variant, checked by component such as `minecraft:cat/variant` or by nbt (cat, fox, wolf, villager by profession).
- Nested tables by `minecraft:sheep/color` at `more_mob_heads:entities/sheep/<colour>`, plus a separate `sheep/jeb_` pool at 10%.
- The Toast rabbit uses a `set_name` selector, `@s[name=Toast]`, then sets the count to 0 when the name comes out empty.
- Wither also rolls a 50% pool for a "Wither Projectile Head" and a blue version of it.

## Minecraft 26.4: the Frostbite

Minecraft 26.4 (released 2026-12-08) adds the Frostbite, a cold-biome zombie. On release day Vanilla Tweaks had no 26.4 pack: [its 26.4 pack list](https://vanillatweaks.net/assets/resources/json/26.4/dpcategories.json) returned 404. So `more_mob_heads:entities/frostbite` is ours.

- **Texture:** the "Frostbite" head on minecraft-heads.com, Humanoid category, uuid `85a61e39-eb49-4638-aa8c-96ce560ceded`. All 384 head pixels match `frostbite.png` from the 26.4 client jar, and the vanilla head has no overlay.
- Texture URL: http://textures.minecraft.net/texture/1adafe4302217749a85c29755804daa62c081f2ec73b2923ffe9cd16a8781240
- *Unverified:* the site's terms for reusing texture values. The skin is a copy of Mojang's own texture.
- The site's search pages block scripts, but `https://minecraft-heads.com/scripts/api.php?cat=humanoid&tags=true` returns a whole category as JSON.
- **Name and sound (our choice):** "Frostbite Head" with `minecraft:entity.frostbite.ambient`.
- **Chance (our choice):** Husk's, 6%, then 7%, 8% and 9% with Looting I to III.

When Vanilla Tweaks adds 26.4, compare its texture, name and chance with these and switch to theirs if they differ.

## Sources

- Picker: https://vanillatweaks.net/picker/datapacks/ (version 26.3, "Decorative/Cosmetic")
- Pack metadata: https://vanillatweaks.net/assets/resources/json/26.3/dpcategories.json
