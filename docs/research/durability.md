# Research: Removing Item Durability

**Status:** built, see [Season 1 enchanting](../season-1/enchanting/README.md). Gathered November 2026.

## Findings

- **Players mind losing the item more than the wear.** Modrinth's [durability search](https://modrinth.com/mods?q=durability) is dominated by warning mods: Durability Notifier (~114K downloads), Durability Guard (~67K), Low Durability Switcher (~49K) and Durability Tooltip (15M+).
- **"Broken but kept" is the common fix.** Tinkers' Construct, Valheim, Core Keeper and vanilla's own Elytra stop working at the end of their durability and stay repairable.
- **In vanilla, Mending turns wear into an XP cost.** The anvil's rising repair price pushes players to Mending, and any librarian can sell it. Players on [Mojang's feedback site](https://feedback.minecraft.net/hc/en-us/community/posts/6689178477581-A-problem-with-Mending) disagree on the fix but agree the loop is a chore.
- **Games without durability spend materials on new things.** In Terraria, spare ore goes into building materials and coins go into reforging *(unverified as a stated design goal)*.
- **Without wear, ore demand falls to one set of gear per player.** Vanilla's early iron demand comes from replacing tools and armour.
- **Destroying gear works when gear is disposable loot.** It punishes players who invest in one item.
- **Repair costs fail in two ways:** they become trivial late ([Diablo 4](https://www.timesofgames.com/?p=13345)), or upkeep feels like punishment ([MMO gear](https://www.tentonhammer.com/articles/why-mmo-gear-durability-still-matters-a-lot-today)).

## Vanilla numbers

From the wiki's [Durability](https://minecraft.wiki/w/Durability) page.

- **Tools (uses):** Gold 32, Wood 59, Stone 131, Copper 191, Iron 250, Diamond 1561, Netherite 2031.
- **Armour (helmet/chest/legs/boots):** Iron 165/240/225/195, Diamond 363/528/495/429, Netherite 407/592/555/481.
- **Other:** Flint and Steel, Fishing Rod and Brush 64, Shears 238, Trident 250, Shield 336, Bow 384, Elytra 432, Crossbow 465, Mace 500.
- **Wear:**
  - Tools lose 1 per block and 2 per mob hit. Blocks that break instantly are free. Swords are the reverse.
  - Each armour piece loses 1 per 4 HP of reducible damage, at least 1. Falls, burning, drowning and magic don't wear it.
  - Shields lose the blocked damage + 1.
  - Elytra lose 1 per second of flight, about 7 minutes in all.
- **Combining two items** in the crafting grid or grindstone adds 5%. The [anvil](https://minecraft.wiki/w/Anvil_mechanics) adds 12%, and 25% per unit of material. Each anvil use roughly doubles a hidden penalty, and 40 levels or more is refused.
- **[Unbreaking III](https://minecraft.wiki/w/Unbreaking)** makes tools last about 4× as long but armour only about 1.43×.
- **[Mending](https://minecraft.wiki/w/Mending)** repairs 2 durability per XP point.
- **Components:** removing `max_damage` and `damage` hides the bar and stops wear. Setting `unbreakable` does the same but adds a tooltip line. ([data components](https://minecraft.wiki/w/Data_component_format))

## Other games

- **[Terraria](https://terraria.wiki.gg/wiki/Guide:Game_progression):** nothing breaks. Pickaxe power gates the next ore, and bosses unlock new ores and areas. [Reforging](https://terraria.wiki.gg/wiki/Reforge) costs a third of an item's value and is the main coin sink.
- **[Starbound](https://www.starbounder.org/Tool):** the Matter Manipulator never breaks and gains power, area and liquid collection. Pickaxes became rare drops that can't be repaired.
- **[Valheim](https://allthings.how/valheim-how-to-repair-items-at-the-workbench/):** gear stops working at zero and is kept. Repair is free at the station that made it, so durability sets how long a trip lasts.
- **[Core Keeper](https://techraptor.net/gaming/news/core-keeper-update-adds-balancing-and-qof-improvements):** gear at zero is unusable, not destroyed. The repair station also reinforces gear for double durability and +15% effectiveness. The repair cost has changed between patches *(unverified which applies in 1.0)*.
- **Breath of the Wild:** its producer said breakable weapons make swinging a sword "a bit more strategic" ([Inverse](https://www.inverse.com/gaming/breath-of-the-wild-2-weapon-durability)). Critics called it "mundane resource management" ([Game Informer](https://www.gameinformer.com/opinion/2019/08/01/we-deserve-better-from-games-with-breakable-weapons)), and players hoard good weapons. Tears of the Kingdom kept breakage and added Fuse, which reviews called "much better and still annoying" ([Den of Geek](https://www.denofgeek.com/games/tears-of-the-kingdoms-weapon-durability-explained/)).
- **[Don't Starve](https://dontstarve.wiki.gg/wiki/Durability):** tools and armour are used up. That suits a game about scarcity.

## Minecraft mods

- **[What Durability?](https://modrinth.com/mod/what-durability)** (~283K) removes durability, with an allow-list. Supports 26.3. The author says it suits objective-driven RPG packs more than survival.
- **[No Durability](https://modrinth.com/mod/nodurability)** (~37K) removes it completely. Fabric, MIT, 26.1.
- **[No Breaking Items](https://minecraftbible.com/mods/project/no-breaking-items)** locks items at 0 until repaired (listing only, page not fetched).
- **[Unbreakable (Durability Rework)](https://www.curseforge.com/minecraft/mc-mods/durability-rework)** weakens items step by step past zero, and they stay repairable.
- **[Tinkers' Construct](https://ftbwiki.org/Modifiers_(Tinker%27s_Construct))** repairs with the tool's head material or a Repair Kit, with no XP cost.
- **Ascendant Arcana** uses a renewable repair crystal. See [Ascendant Arcana](ascendant-arcana.md).
