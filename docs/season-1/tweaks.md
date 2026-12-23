# Season 1 tweaks

Small changes the group always added as Vanilla Tweaks data packs, built in so every world has them. Credit is in [CREDITS.md](../../CREDITS.md).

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
| Wood stripper | The stonecutter strips logs, and turns wood back into logs | `recipe/stripping/` |
| No sleep skipping, no Phantoms | See [day and night](day-and-night.md) | `Tweaks` |

- **Felling replaces the timber pack,** which would make the enchantment pointless.
- **Servers that still have these packs should remove them.** More Mob Heads would roll twice, and graves would make two graves.
- **The Frostbite's head** isn't in the pack yet, so it uses a texture from minecraft-heads.com ([research](../research/more-mob-heads.md#minecraft-264-the-frostbite)).
