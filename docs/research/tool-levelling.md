# Research: Tool Levelling

**Status:** background. Tool levelling is parked, and this note is where to start if it returns. Gathered November 2026 from mod pages, the official Tinkers' Construct FAQ, mod source code and game wikis. Player-level skills are in [skills systems](skills-systems.md).

*(source)* marks what was read in code. *(unverified)* marks a claim from one secondary source, or one where sources disagree.

## What the sources show

- **People like progress they can't lose.** Final Fantasy IX, Path of Exile gems, Minecraft Dungeons points and Tinkers' refundable modifiers all keep it when gear changes.
- **People like an upgrade they choose.** Tetra's honing is a choice at a workbench. Random rolls (Apotheosis affixes, Terraria reforging, Path of Exile socket colours) become slot-machine play.
- **People complain when levels have no cap and stack on a fixed slot budget.** Every Tinkers' levelling addon author warns that it breaks balance.
- **One-off collection goals read as achievements, not grind.** Tinkers' 3 gives a slot for a mob head, a music disc or a book.

## Tinkers' Construct levelling addons

The base mod never had levelling: "Tool leveling was added by an addon, it was never part of the base mod" ([FAQ](https://slimeknights.github.io/faq/tinkers-construct-3)).

- **[Iguana Tinker Tweaks](https://github.com/iguanaman/IguanaTweaksTConstruct)** (1.7.10) is the version people remember fondly. *(source)*
  - Tools earn XP by doing their job. There are six levels with a hard cap, from Clumsy to Master, and each costs 1.35× the last.
  - `toolLevelingExtraModifiers` takes the free slots off new tools and gives them back through levelling. It redistributes slots and adds none, except for the random bonuses that are on by default.
  - A new pickaxe has to earn its mining tier through use, or a mob head as a shortcut.
  - It drew much less criticism for power than the later addons *(unverified)*.
- **[Tinkers' Tool Leveling](https://www.curseforge.com/minecraft/mc-mods/tinkers-tool-leveling)** (1.10 to 1.12.2): each level gives 1 free modifier and costs twice the last, with "currently no upper limit." Players name it as what made tools overpowered ([example](https://reddit.rtrace.io/r/feedthebeast/comments/12w7cy8/modpack_cook_needs_ur_intel_what_are_ur_biggest/jhhs0pa/?context=3)).
- **[Tinkers' Levelling Addon](https://modrinth.com/mod/tinkers-levelling-addon)** (1.16.5 to 1.20.1): levelling is opt-in per item and costs 1 ability slot. The tooltip previews the order of rewards. The cap is configurable.

### Tinkers' Construct 3 (1.16+): typed slots from materials and milestones

From the official [FAQ](https://slimeknights.github.io/faq/tinkers-construct-3) and [What's New](https://slimeknights.github.io/docs/whats-new). Recipes are in [Tinkers' Construct](tinkers-construct.md).

- **Slot types:** upgrades are common, each roughly one level of a cheap enchantment. Abilities are rarer and stronger, such as Silk Touch. Defense slots are for armour and shields. Slotless modifiers and material traits use none.
- **Starting slots:** small tools have 3 upgrade slots and large tools 2. Most tools have 1 ability slot.
- **Gaining slots** takes no XP. Four one-off items (Writable, Harmonious, Recapitated, Resurrected) each add an upgrade slot. Rose gold adds one per part. Gilded trades 1 ability slot for 2 upgrade slots. Only Draconic and Rebalanced add ability slots.
- **Caps:** "most melee, harvest and ranged tools have a maximum of 10 upgrade slots, 2 ability slots, and rebalanced's bonus," or 15 upgrade slots with Gilded.
- Removing a modifier restores its slot. A tool at zero durability stops working but keeps its modifiers *(not re-checked in the 3.x docs)*.
- **On levelling:** no plans to add it, because "since 1.16, leveling isn't needed for extra slots." The goal: "Tinkers' Construct by design does not have best tools."

## Other games and mods

| Reference | What works | What fails |
|---|---|---|
| [Tetra](https://github.com/mickelus/tetra) *(source)* | After 450 uses, plus 200 per point of integrity cost, an item can be honed. The player picks the improvement | Swapping a part loses that part's progress |
| [Path of Exile](https://www.poewiki.net/wiki/Gems) | Skill gems gain XP while socketed and keep it when moved | Random socket and link colours |
| [Final Fantasy IX](https://www.cavesofnarshe.com/ff9/support-abilities.php) | Using gear teaches the character its ability permanently, so players try new gear | Old gear is worthless late on |
| [Minecraft Dungeons](https://minecraft.gamepedia.com/Minecraft_Dungeons:Level) | Points belong to the player and are spent on items. Salvaging refunds them all | Levels are pure XP grind |
| [Apotheosis](https://www.minecraft-guides.com/mod/apotheosis/) | Gems come back out of sockets | Random rarity pushes players to reroll |
| [Dark Souls 3](https://darksouls3.wiki.fextralife.com/Upgrades) | Fixed material ladders anyone can read | Investment is scarce and can't move, so players commit early *(inference)* |
| [Valheim](https://www.pcgamer.com/valheim-workbench-upgrade-level) | Better gear needs a better workbench, so progress shows in the base | Skills drain on death |
| [Core Keeper](https://core-keeper.fandom.com/wiki/Skills) | A talent point every 5 levels | 100 levels of +1 |

## Problems any design has to solve

- **Losing the tool** to lava, the void or breakage loses its history. So does an upgrade to the next material, unless levels carry over. Then players delay upgrading.
- **A second tool of the same type** shouldn't mean levelling from zero.
- **AFK levelling.** Any XP for repetition becomes a farm: fishing rods, swords at grinders, autoclickers. Tools are a little safer than player skills, because automated farms don't hold your tool.
- **Tool rotation.** A daily XP allowance per tool is dodged by carrying five pickaxes. It has to be per player per tool type.
- **Power.** A slot earned by levelling a weapon or armour is Power from hours played.
- **Builders and explorers don't swing tools.** Mining, forestry, farming and fighting map onto tools. Building and exploring mostly don't, and no fix was tested.

## The parked sketch

It was never built or tested. Its main ideas, for a restart:

- Each tool has a short track of five levels with a hard cap. Weapons and armour have none.
- Levels only unlock optional tool modes such as vein-mining, tree-felling or area replanting. They never add enchantment slots, because use would then buy Fortune and yield would compound.
- Most XP comes from firsts (a new block type, biome or structure). Repetition pays in full for about an hour a day per player per tool type, then 5%.
- What a player learns stays with the player. A new tool of a type they have already maxed starts at level 2.

The full draft is in this file's git history.
