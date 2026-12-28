# Season 1 tweaks

Small changes built in so every world has them. All but wood cutting are ones the group always added as Vanilla Tweaks data packs. Credit is in [CREDITS.md](../../CREDITS.md).

| Tweak | What it does | Where |
| --- | --- | --- |
| Anti enderman grief | Endermen can't pick up blocks | `enderman_holdable` tag |
| Anti ghast grief | Ghast fireballs don't break blocks. They still explode, hurt and start fires, unlike the pack's | `TweaksFireballMixin` |
| Cauldron concrete and mud | Concrete powder or dirt thrown into a water cauldron converts, a whole stack at once | `TweaksCauldronMixin` |
| Double shulker shells | Every Shulker drops two shells | `shulker` loot table |
| Dragon drops | The Ender Dragon always drops an Elytra and its egg | `ender_dragon` loot table |
| Fast leaf decay | Cut-off leaves fall within about a second | `TweaksLeavesMixin` |
| More effective tools | Pickaxes break glass and glowstone fast, axes beds and cactus, hoes carpets, shovels cake | `mineable/` tags |
| Player head drops | A player killed by a player drops their head, and a placed head keeps its name | `player` loot table |
| More Mob Heads | A player's kill can drop the mob's head, at the pack's chances. Beheading adds its own 10% a level | `data/more_mob_heads/`, `Tweaks` |
| Unlock all recipes | Every recipe is in the recipe book | `Tweaks` |
| Wood cutting | The stonecutter cuts wood into stairs, slabs and fences, and logs into doors, gates and trapdoors too. One plank gives 1 stairs, 2 slabs or 1 fence. One log gives its planks (4, or 2 from a bamboo block), as many stairs or fences, or twice as many slabs. It also gives 2 doors (1 from a bamboo block), 1 gate or 1 trapdoor. Bamboo mosaic is cut from bamboo the same way, with no fence | `recipe/woodcutting/`, written by `tools/wood/build.py` |
| Wood stripper | The stonecutter strips logs, and turns wood back into logs | `recipe/stripping/`, written by `tools/wood/build.py` |
| No sleep skipping, no Phantoms | See [day and night](day-and-night.md) | `Tweaks` |

- **Felling replaces the timber pack,** which would make the enchantment pointless.
- **Servers that still have these packs should remove them.** More Mob Heads would roll twice, and graves would make two graves.
- **The Frostbite's head** isn't in the pack yet, so it uses a texture from minecraft-heads.com ([research](../research/more-mob-heads.md#minecraft-264-the-frostbite)).
