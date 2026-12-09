# Season 1 tweaks

**Status: Decided** (December 2026). Small changes the group always added to its servers as Vanilla Tweaks data packs, built into the mod from 0.5.2 so every server and singleplayer world has them without installing anything. Vanilla Tweaks' terms allow adapting its packs into a free project with credit; the credit is in [CREDITS.md](../../CREDITS.md) and, inside the mod, `mod/src/main/resources/credits.txt`. Homes, spawn and tpa are left for the [home, spawn and friends](playtest-wishlist.md#home-spawn-and-tp-without-commands) design, and FancyUI isn't included.

| Data pack | What it does in the mod | How |
| --- | --- | --- |
| Anti enderman grief | Endermen can't pick up blocks | `data/minecraft/tags/block/enderman_holdable.json` replaced with an empty list |
| Anti ghast grief | Ghast fireballs don't break blocks. Unlike the pack, they still explode, hurt what they hit and start fires, so fights stay the same | `TweaksFireballMixin` (explosions of large fireballs never interact with blocks) |
| Cauldron concrete | Concrete powder thrown into a water cauldron turns into concrete, the whole stack, once a second. The water stays | `TweaksCauldronMixin` |
| Cauldron mud | Dirt, coarse dirt and rooted dirt thrown into a water cauldron turn into mud | `TweaksCauldronMixin` |
| Double shulker shells | Every Shulker drops two shells (replaces [earlier Shulker boxes](playtest-wishlist.md#earlier-shulker-boxes-dropped)) | `data/minecraft/loot_table/entities/shulker.json` |
| Dragon drops | The Ender Dragon drops an Elytra and the dragon egg every time it's killed | `data/minecraft/loot_table/entities/ender_dragon.json` |
| Fast leaf decay | Leaves cut off from every log fall within about a second, instead of over minutes | `TweaksLeavesMixin` |
| More effective tools | Pickaxes break glass, glowstone, sea lanterns, heads and the like fast; axes beds, candles, cactus and honeycomb blocks; hoes carpets; shovels cake | `data/minecraft/tags/block/mineable/*.json` (added to vanilla's lists) |
| Multiplayer sleep | **Replaced in 0.9.0:** sleeping no longer skips the night ([day and night](day-and-night.md)); the rule is set to 101 once per world. If a server sets it back to 100 or less, the chat says who went to bed, as the pack did | `Tweaks` |
| No Phantoms | **Added in 0.9.1.** Phantoms are off: with [day and night](day-and-night.md), sleep no longer skips the night, so players who never use a bed would get them, and the group turns them off anyway. Set once per world through the `spawn_phantoms` game rule (0.9.1 turns it off on old worlds too), so a server can turn them back on. Phantom Membrane can still be crafted from Leather and Chorus Fruit | `Tweaks` |
| Player head drops | A player killed by a player drops their head, signed "Killed by …"; a placed head keeps its name and lore when mined | `data/minecraft/loot_table/entities/player.json`, `blocks/player_head.json` |
| Unlock all recipes | Every recipe is in the recipe book, from joining and after every `/reload` | `Tweaks` |
| Wood stripper | The stonecutter strips logs, wood, stems, hyphae and bamboo blocks, and turns wood back into logs | `data/superawesomecraft/recipe/stripping/` |
| More Mob Heads | A player's kill has the pack's small chance (0.5–33% by mob, more with Looting) to drop the mob's head, with the right variant. Beheading adds its own 10% a level on top, and never doubles up. Minecraft 26.4's Frostbite isn't in the pack yet, so its head (0.8.0) uses a texture from minecraft-heads.com and the Husk's chances ([research](../research/more-mob-heads.md#minecraft-264-the-frostbite)) | the pack's head tables in `data/more_mob_heads/`, rolled by `Tweaks` and by [Beheading](enchanting/README.md#new-enchantments) |

Already in the mod before: graves ([Season 1 graves](graves/README.md)), timber (the [Felling](enchanting/README.md#new-enchantments) enchantment; the timber pack itself would make Felling pointless, so it isn't included), armored elytra ([getting around](getting-around/README.md#armored-elytra)) and bat membranes (Phantom Membrane is craftable).

**On servers that still have the packs installed:** remove them. They'd double up: More Mob Heads would roll heads twice, and graves would make two graves.

**Tests:** `TweaksTests` (the loot tables, tags and recipes, unlocked recipes, the sleep and Phantom rules, the longer day, cauldrons, leaves and ghast fireballs).
