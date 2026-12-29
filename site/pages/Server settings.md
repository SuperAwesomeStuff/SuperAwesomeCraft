group: Getting started
icon: minecraft:repeater
redirects: Settings, Configuration, Playtest log > Playtest log

**Server settings** are files in `config/superawesomecraft/`, one for each system. Each file is written with the default values the first time a server or a [[singleplayer]] world starts. Changes take effect after `/reload` or a restart. `playtest-log.json` needs a restart. Deleting a file brings back its defaults.

An update keeps the existing files. If a version changes a setting, its release notes say which file is affected and what to do.

## Files

| File | Setting | Effect |
| --- | --- | --- |
| `enchanting.json` | Recipes | The price of every [[Enchanting|enchantment]] |
| `enchanting.json` | `blazing_bookshelves` | `from_level` is the first level that needs [[Blazing Bookshelf|blazing bookshelves]], and `per_level` is how many it needs. Each level after that needs as many again. `except` lists enchantments that need none |
| `enchanting.json` | `slot_upgrades`, `curse_removal` | The price of each [[Enchanting#Extra slots|extra slot]] and of removing a curse |
| `villages.json` | `builder` | `enabled` turns the [[Builder]], his bench and [[blueprint]]s on or off. `work_range` is how close he has to be to a building. `seconds_per_block` is how fast he builds. `max_blueprint_size` is the longest side of a copied build |
| `villages.json` | Levels | The villagers, [[quest]]s, Raid Omen level and most raid waves for each [[Village|village level]]. 0 waves means an ordinary raid |
| `villages.json` | Quests | The size of the board, the refresh time, the reroll price, and each quest's amount, pay and level. `"enabled": false` removes a quest |
| `villages.json` | Prices | The [[standing]] bands, crowding, the Hero of the Village discount, how often daily demand resets, and how many [[Villager Charter]]s a wandering trader has |
| `graves.json` | `enabled` | Whether deaths leave a [[grave]] |
| `graves.json` | `owner_only` | Whether only the owner can open or mine a grave |
| `graves.json` | `restore_slots` | Whether items go back to the slots they came from |
| `graves.json` | `location_in_chat` | Whether the player is told where the grave is |
| `graves.json` | `search_distance` | How far to look for free space for a grave |
| `graves.json` | `protect_void_deaths`, `protect_lava_deaths` | Whether deaths in the void and in lava leave a grave |
| `beacons.json` | `block_power`, `base_range`, `step_cost`, `max_layers` | The power of each [[beacon]] block, the range without spare power, the price of an effect or level, and the most layers counted |
| `minecarts.json` | `max_speed` | The top speed of ordinary [[minecart]]s in blocks per second, from 1 to 1000 |
| `day-and-night.json` | `day_length` | How long [[Daylight cycle|daytime]] is compared with vanilla, from 1 to 4 |
| `playtest-log.json` | `enabled`, `singleplayer`, `snapshot_minutes` | Whether a server and a singleplayer world keep the [[#Playtest log|playtest log]], and how often it records each player |

If a file has a mistake in it, the server keeps the settings it had and says so in its log. `playtest-log.json` goes back to its defaults instead.

## Game rules

Two changes are ordinary [[game rule]]s, set once for each world. A server can change them back.

- `players_sleeping_percentage` is 101, so sleeping doesn't skip the night. At 100 or less, it does.
- `spawn_phantoms` is off.

## Playtest log

A server keeps a log of how the mod is played in `world/superawesomecraft/playtest/`. The log stays on the server and is used to balance the mod. It doesn't record chat or anything outside the game, except what a player writes with `/note`, and singleplayer worlds don't keep one unless `singleplayer` is turned on. It records:

- players joining, leaving, dying and changing dimension, and the biome they were in
- each player's position, health and gear, every 5 minutes by default, with what their statistics rose by
- monsters killed on the surface and under cover, and time spent idle
- notes written with `/note`
- the mod's version, the difficulty, changed game rules and settings, and how long the server's ticks take
- enchanting, repairs, broken gear and what each cost
- blocks mined, crops harvested and other uses of the mod's [[enchanting|enchantments]]
- [[Villager Charter]]s given out and used
- village levels, jobs, quests, standing, trades, Builder jobs and copied blueprints
- graves, and how long they take to collect
- loot chests opened and item frames taken
- horses bred, time spent riding, beacons placed, and potions of teleportation drunk and where they led
- nether strongholds found, and each attempt at the [[piglin necromancer]]

### Notes

`/note <text>` writes a message into the playtest log, with the time and the player's position. Any player can use it, and nobody else on the server sees it. If the log is off, it says that nothing was saved.
