# Playtest tools

Scripts for reading a Minecraft server's player data after a playtest. Put each playtest's copied server data in `docs/private/playtest-<date>/serverdata/` (git-ignored, because it contains player names). For the dev server, `tools/devserver.sh pull <date>` copies it there.

- `nbt.py`: minimal reader for gzipped NBT files.
- `stats.py`, `timeline.py`, `sessions.py`: print stats, advancement timelines and play sessions.
- `build_dashboard.py`: builds a self-contained HTML dashboard.
- `events.py`: summarises the mod's own playtest log against every Season 1 system's "What counts as fixed": the six [enchanting measures](../../docs/season-1/enchanting/README.md#playtest-measures) (pace, spending, variety, usage, repairs, retention), [Villages](../../docs/season-1/villages/README.md#what-counts-as-fixed) (Emerald income and spending by player and source, who took part, quest categories, levels, raids, jobs taken), [graves](../../docs/season-1/graves/README.md#what-counts-as-fixed) (collected, how fast, left behind, who stopped playing after a death), [beacons](../../docs/season-1/beacons/README.md#what-counts-as-fixed) (placed, grew, time at someone else's) and [getting around](../../docs/season-1/getting-around/README.md#what-counts-as-fixed) (time riding and horse breeding from the log; riding versus walking, horses and rails placed from the vanilla stats files), the [Nether Stronghold](../../docs/season-1/nether-stronghold.md#watch-in-the-playtest) (forts found with and without an Eye, tries per win by group size, where groups got stuck) and [day and night](../../docs/season-1/day-and-night.md#what-counts-as-fixed) (monsters killed on the surface by day and by night, and Protection by the time players reach the Nether) and [the Nether](../../docs/season-1/nether.md) (hours and chestplate in each biome, diamonds, Ancient Debris and TNT by dimension, deaths). It also prints each player's last hour of play, their notes, loot taken, and the server's changed settings and tick times. Fights that an `/arena` command touched are left out unless you add `--tests`. Add `--json` for machine-readable output.

## The mod's playtest log

Vanilla stats can't see what was enchanted, what it cost, or when gear hit 0, so the mod writes its own log on dedicated servers: one JSON line per event in `world/superawesomecraft/playtest/<date>.jsonl`. `devserver.sh pull` copies it. Settings are in `config/superawesomecraft/playtest-log.json` (`enabled`, `singleplayer`, `snapshot_minutes`).

| `type` | When | Fields |
| --- | --- | --- |
| `join`, `leave` | a player joins or leaves | position: `dim`, `biome`, `x`, `y`, `z` |
| `snapshot` | every 5 minutes, per online player | position, `health`, `max_health`, `food`, `mode`, `gear` (each carried item), `counts` and `stats` (below) |
| `counts` | on leave, on death and on leaving a dimension, what they did since the last `snapshot` or `counts` | `dim` (where they did it), `counts`, `stats` |
| `note` | a player writes `/note <text>` | position, `text` |
| `server_started`, `server_reloaded` | the server starts, or `/reload` succeeds (a world event) | `mod_version`, `minecraft_version`, `dedicated`, `difficulty`, `game_rules` (those that differ from vanilla's defaults), `settings` (by file, those that differ from the mod's; `null` for an entry that was taken out) |
| `server_performance` | with each round of snapshots, if anyone is online (a world event) | `players`, `ms_average`, `ms_worst`, `slow_windows`, `windows`. A window is the average of 100 ticks, and a slow one is over 50 ms |
| `enchant` | an enchantment is added or raised at the table | `enchantment`, `from`, `to`, `via` (`materials` or `book`), `cost`, `item` |
| `unenchant` | an enchantment is removed | `enchantment`, `from`, `cost`, `item` |
| `slot_upgrade` | a slot upgrade is applied | `upgrade`, `cost`, `item` |
| `book_merge` | two books are combined at the anvil | `item` |
| `transfer` | enchantments are moved to a new item at the anvil | `from` (the old item), `item` (the new one) |
| `repair` | gear is repaired in the crafting grid | `materials`, `damage_before`, `item`, `chestplate` (when the chestplate inside an armored Elytra was repaired) |
| `elytra_armored` | an Elytra and a chestplate are combined at the anvil | `chestplate`, `item` |
| `elytra_split` | an armored Elytra is split at the grindstone | `chestplate` |
| `gear_broken` | gear hits 0 durability | `item` |
| `death` | a player dies | position, `cause`, `killer` |
| `change_dimension` | a player changes dimension | position (in the new one), `from` |
| `village_created`, `village_moved` | a Steward claims an unmarked bell outside every Village, or a marked bell somewhere new | `village`, `village_name`, `level`, `dim`, `x`, `y`, `z` (the bell) |
| `village_cleared` | a marked bell is cleared with Paper (by the player who took the result) | as above |
| `steward_assigned` | a Villager takes a bell | `claim` (`new_village`, `continued`, `extra_bell`), `x`, `y`, `z`, `village` |
| `quest_contribution` | a player hands in items, or a kill, breed or visit counts toward a quest | `village`, `quest` (template id), `category`, `amount`, `emeralds` (contribution pay) |
| `quest_completed` | a quest finishes | `village`, `quest`, `category`, `bonus`, `split` (player UUID → bonus Emeralds) |
| `quest_rerolled` | a player pays to swap a quest for a new one | `village`, `quest`, `new_quest`, `progress`, `amount`, `fee` |
| `level_up_started` | a player starts a Village's level-up raid | the Village fields, `to_level`, `raid_omen`, `waves` |
| `raid_won`, `raid_lost` | a level-up raid ends | the Village fields (`level` is the new level after a win), `heroes` (wins) |
| `standing_gained` | standing from being in a Village or killing mobs near it (quest and raid standing are in their own events) | `village`, `source` (`time`, `kill`), `amount` |
| `band_reached` | a player reaches a new discount band | `village`, `band` |
| `charter_given` | a player takes a Villager Charter from the Wandering Trader's free trade (0.9.0; before, on right-click) | `left` (this visit) |
| `charter_used` | a player uses a Charter | `x`, `y`, `z` |
| `village_bought` | a player sells goods to a Villager (a buy trade) | `village`, `item`, `count`, `emeralds`, `sold_today` |
| `village_sold` | a player buys from a Villager (a sell trade), in a Village or not | `village` (if in one), `profession`, `item`, `count`, `cost` (what was paid, after discounts), `full_price` (Emeralds before discounts) |
| `villager_job` | a Villager takes a job, other than Steward (a world event) | `profession`, `dimension`, `x`, `y`, `z`, `village` (if in one) |
| `builder_commissioned` | a player starts a Builder's job | `building`, `blocks`, `x`, `y`, `z`, `village` |
| `builder_finished` | a Builder finishes a building (a world event) | `building`, `blocks`, `x`, `y`, `z`, `village` |
| `grave_created` | a player dies and their things go into a grave | `dimension`, `x`, `y`, `z` (the grave), `cause` (the pose: `fall`, `fire`, `arrow`…), `stacks`, `distance` (from the death spot), `gear` (tools, armour and enchanted items) |
| `grave_placement_failed` | there was no room for a grave, so the items dropped | `dimension`, `x`, `y`, `z` (the death spot), `stacks` |
| `grave_collected` | a grave is sneak-right-clicked or mined | `dimension`, `x`, `y`, `z`, `how` (`collected` or `mined`), `own` (the owner did it), `seconds_since_death`, `stacks`, `put_back` (stacks back in their old slot), `dropped` (stacks that didn't fit, or spilled when mined) |
| `grave_open` | on server stop, each grave still holding items (a world event) | `owner`, `name`, `dimension`, `x`, `y`, `z`, `stacks`, `seconds_since_death` |
| `mount_bred` | a player breeds a horse, donkey or mule | `kind`, `foal` and `parents` (each `speed` in blocks a second, `jump` strength, `health`) |
| `teleport_used` | a player drinks a Potion of Teleportation | `to` (`home` or `player`), `target` and `target_name` (players), `from_dimension`, `from_x`, `from_y`, `from_z`, `to_dimension`, `distance` (same dimension) or `dimension_change` |
| `stronghold_found` | a player in survival gets to their first Nether Stronghold | `used_eye` (whether they had ever used an Eye of Nether), `x`, `z` (the fort) |
| `necromancer_fight_started` | the fight starts, or goes on after everyone had died or left. Each is one try (a world event) | `players` (alive on the island), `scaled_for` (the number of players the fight is scaled for, which doesn't drop when they die), `wave`, `health` (of the necromancer, 0 to 1), `test: true` if an `/arena` command ever started or changed this fight, or it started with only players in creative there, `again: true` if he had been beaten before it |
| `necromancer_summoned` | four soul lanterns burn out and bring him back, just before that fight starts (a world event) | as `necromancer_fight_started`, so `players` and `scaled_for` are who he came back for. `again` is always there |
| `necromancer_wave_started` | a wave starts, the first one of a try included (a world event) | as above |
| `necromancer_fight_stopped` | everyone has died or left (a world event) | as above, `how` (`died` or `left`, for the last ones there), `phase` (`shielded`, `exposed`, or `withdrawn` between two waves, when `wave` is already the next one) |
| `necromancer_fight_won` | the necromancer is beaten (a world event) | as `necromancer_fight_started` |
| `necromancer_beaten` | the piglin necromancer is beaten, for each player who fought (when they get their prizes) | `test` and `again` as above, for the fight they won |
| `beacon_placed` | a player places a beacon | `x`, `y`, `z`, `dimension` |
| `beacon_changed` | a player adds or takes off a beacon level | `x`, `y`, `z`, `dimension`, `placer` (UUID, if known), `layers`, `power`, `range`, `effects` (running effect id to level), `effect`, `added` |
| `beacon_power` | a beacon's pyramid power changes (a world event) | as `beacon_changed`, without `effect` and `added` |

Every line also has `t` (milliseconds since 1970), and `player` (UUID), `name` and `played` unless no player caused it (`village_created`, `village_moved`, `steward_assigned`, `quest_completed`, `raid_won`, `raid_lost`, `grave_open`, `beacon_power`, `villager_job`, `necromancer_fight_*`, `necromancer_wave_started`, `necromancer_summoned`, `server_*`). `played` is vanilla's play time in ticks, which stops while singleplayer is paused. An item is `id`, `chestplate` (the one inside an armored Elytra), `ench`, `stored` (books), `damage`, `max_damage`, `slots_used`, `slots`, `upgrades`, and `maxed` when every slot is used and every enchantment is at its top level. `cost` entries are `{item, count}`, with `#tag` for tag costs; `creative: true` marks events by creative players, who pay nothing.

`stats` is how much each vanilla statistic rose, nested as in vanilla's stats files. Every `snapshot` and `counts` line belongs to one dimension, so adding them up by `dim` shows what was done where.

Counters: `excavating_blocks`, `harvesting_blocks`, `felling_logs`, `harvesting_replants`, `harvesting_tilled`, `smelting_items`, `magnetism_items`, `beheading_heads`, `bulwark_disarms`, `grapple_hooks`, `beacon_seconds` (4 per beacon pulse received), `beacon_seconds_others` (the same, from beacons someone else placed), `ride_seconds_horse`, `ride_seconds_minecart`, `ride_seconds_boat`, `ride_seconds_other` (seconds spent riding each; horses include donkeys and mules, minecarts include classic ones), `loot_containers_opened`, `loot_frames_taken`, `monster_kills_surface_day`, `monster_kills_surface_night` and `monster_kills_covered` (Overworld only; leaves aren't cover, but water 2 or more blocks deep is, and a thunderstorm counts as night), `idle_seconds` (after a minute with no key held, no action and no turning; riding in a minecart without touching anything counts). Horse and minecart travel comes from the vanilla stats (`horse_one_cm`, `minecart_one_cm`).

**In singleplayer the log is off** until `singleplayer` is `true`. `/note` says so if it is. Copy the world's `superawesomecraft/playtest/` and `players/` folders into `serverdata/world/`.

New systems record through `PlaytestLog.event` (one-off actions) and `PlaytestLog.count` (frequent ones); add them to this table.

```sh
python -I tools/playtest/events.py docs/private/playtest-<date>/serverdata
```

```sh
cd docs/private/playtest-2026-09/serverdata
python -I ../../../../tools/playtest/build_dashboard.py . ../dashboard
```

`post_discussions.py` is the one-off script that posted the starter GitHub Discussions.
