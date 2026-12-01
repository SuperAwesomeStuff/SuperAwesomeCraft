# Research: How vanilla raids work (Java 26.3)

Background for any design that touches raids on Villages: what starts a raid, how big it is, how it ends and what the player gets for winning. Gathered November 2026, mainly from the decompiled Java 26.3 game code (Mojang mappings) in a local copy, especially `net/minecraft/world/entity/raid/Raid.java` and `Raids.java`. That code is the authority for this version. Where the [Minecraft Wiki][wiki-raid] agrees it is cited too, and differences are listed in [§9](#9-where-the-wiki-and-the-263-code-differ). Code is cited as `File.java Lnn`. Every path is under `net/minecraft/` in the decompiled source (not public, so there's no URL). Anything marked *Unverified* couldn't be confirmed from these sources.

**Summary.**

- **Starting a raid.** Drink an Ominous Bottle (Bad Omen I–V for 100 minutes). Walk into a village and Bad Omen turns into **Raid Omen** of the same level. The raid starts 30 seconds later.
- **Waves.** Easy has 3 waves, Normal 5 and Hard 7. At Raid Omen II or higher there is one extra **bonus wave**, a copy of the final wave.
- **Higher omen levels** make raider weapons more likely to be enchanted (0/10/25/50/75% for levels I–V). The Hero of the Village level matches the omen level.
- **Winning and losing.** You win by killing every raider of the last wave. You lose if the raid centre stops counting as a village. After 48,000 active ticks (40 minutes) the raid quietly stops.
- **Range.** The raid covers players and raiders within **96 blocks** of its centre.
- **Hero of the Village** lasts 40 minutes. It gives a 30% trade discount at level I, rising 6.25% per level to 55% at level V, and villagers throw gifts.

## 1. Starting a raid

### Bad Omen

- **Ominous Bottles are the only normal source of Bad Omen.** Drinking one gives `BAD_OMEN` for `EFFECT_DURATION = 120000` ticks (100 minutes). The effect's amplifier is the bottle's `ominous_bottle_amplifier` component, an integer from 0 to 4, so the bottle gives Bad Omen I to V (`world/item/component/OminousBottleAmplifier.java` L21-32). The wiki agrees: "Bad Omen effect for 100 minutes", level I–V ([Ominous Bottle][wiki-bottle]).
- **Bottle sources in 26.3:**
  - **Pillager captains outside a raid.** A pillager captain that is *not* in a raid always drops one, at a random level I–V (amplifier `between(0, 4)`). The loot condition is `RaiderPredicate.CAPTAIN_WITHOUT_RAID` (`data/loot/packs/VanillaEntityLoot.java` L647-663).
  - **No bottles from other captains.** The vindicator loot table has only emeralds (same file, L1017-1028), so vindicator captains don't drop bottles. The wiki says the same and links bug MC-270014 as "Works As Intended" ([Ominous Bottle#Mob_loot][wiki-bottle-loot]).
  - **No bottles from raid captains.** A captain killed during a raid drops nothing, because of the "without raid" condition.
  - **Trial chamber vaults.** The normal vault reward pool `TRIAL_CHAMBERS_REWARD_COMMON` has bottles of amplifier 0–1 (levels I–II) at weight 2. The ominous vault pool `TRIAL_CHAMBERS_REWARD_OMINOUS_UNIQUE` has amplifier 2–4 (levels III–V) at weight 1 (`data/loot/packs/VanillaChestLoot.java` L1092-1118, L1209-1231). The wiki gives overall chances of 16.5% and 13.9% ([Ominous Bottle#Generated_loot][wiki-bottle-loot]). *Unverified:* those overall percentages. They depend on the parent tables' roll counts, which weren't traced.
- **Killing a captain no longer gives Bad Omen directly.** In 26.3, `Raider.die` only removes the raider from its raid and records the killer as a hero (`world/entity/raid/Raider.java` L115-133). The only code that applies `BAD_OMEN` is the Ominous Bottle (a search of the whole source finds no other caller). The wiki's history section describes the old behaviour, where patrol captains gave 1–6 levels ([Raid#History][wiki-raid-hist]).

### Bad Omen → Raid Omen (the 1.21 change)

- **Bad Omen checks every tick.** `BadOmenMobEffect.applyEffectTick` runs on every tick. It converts when all of these hold: the target is a non-spectator `ServerPlayer`, the difficulty isn't Peaceful, `level.isVillage(player.blockPosition())` is true, and either there's no raid there or that raid's omen level is still below 5. It then gives `RAID_OMEN` for **600 ticks (30 s)** at the same amplifier and stores the player's current block position as the **raid omen position**. Returning false removes Bad Omen (`world/effect/BadOmenMobEffect.java`).
- **Raid Omen fires on its last tick.** `RaidOmenMobEffect.shouldApplyEffectTickThisTick` is true only when `remainingDuration == 1`. Then it calls `level.getRaids().createOrExtendRaid(player, raidOmenPosition)` (`world/effect/RaidOmenMobEffect.java`). Milk or death clears the effect before then and cancels the raid ([Raid Omen#Effect][wiki-omen]).
- **What counts as a village.** `ServerLevel.isVillage(pos)` is `isCloseToVillage(pos, 1)`: the 16³ section containing the position is within 1 section of a section holding an *occupied* village point of interest (a claimed bed, job site or bell) (`server/level/ServerLevel.java` L1654-1666). The wiki puts it the same way: a 3×3×3 subchunk region around claimed POIs ([Raid#Starting][wiki-raid-start]).
- **History.** Raid Omen was added in 24w13a (1.20.5, behind the Update 1.21 experiment). From then on, raids "are now ominous events" triggered by Raid Omen instead of Bad Omen. It shipped without the experiment in 1.21 (24w18a) ([Raid Omen#History][wiki-omen-hist], [Raid#History][wiki-raid-hist]). 1.21.2 (24w33a, 24w35a) made a triggered raid not start if no spawn point is found within 96 blocks vertically ([Raid#History][wiki-raid-hist]). In 26.3 that check is `Mth.abs(spawnY - center.getY()) <= 96` in `findRandomSpawnPos` (`Raid.java` L672).

### Creating the raid (`Raids.createOrExtendRaid`)

- **When it refuses.** It returns null for spectators, when the `raids` game rule is off, or when the environment attribute `CAN_START_RAID` is false at that position (`world/entity/raid/Raids.java` L102-114). The wiki says Java raids can happen in any dimension except the Nether, through that attribute ([Raid#Spawning][wiki-raid]).
- **Raid centre.** The centre is the average position of all **occupied** village POIs within **64 blocks** of the stored raid omen position. If there are none, it is the omen position itself (`Raids.java` L116-132).
- **Joining an existing raid.** If an active raid already lies within 96 blocks of that centre, it is reused (`getOrCreateRaid` → `level.getRaidAt`, L147-150). Otherwise a new `Raid(center, difficulty)` is made, and that fixes `numGroups` from the difficulty at that moment (`Raid.java` L128-135).
- **Omen levels stack.** The player's Raid Omen is absorbed if the raid hasn't started, **or** if its omen level is still below 5 (`Raids.java` L139-141). `absorbRaidOmen` adds `amplifier + 1` to `raidOmenLevel`, clamped to 0–`DEFAULT_MAX_RAID_OMEN_LEVEL` (5) (`Raid.java` L247-261). So a second player, or a second bottle, can push an already running raid's level up.
- **Pre-raid countdown.** A new raid begins with `raidCooldownTicks = 300` (15 s). The bar fills over that time, then wave 1 spawns (`Raid.java` L130, L313-330).

## 2. Raid Omen levels I–V

`raidOmenLevel` is 1–5. Level I comes from Bad Omen I. The level changes three things, all read when needed rather than fixed at the start:

| Level | Bonus wave (`hasBonusWave`: `raidOmenLevel > 1`) | Weapon enchant odds (`getEnchantOdds`) | Hero of the Village level |
|---|---|---|---|
| I | no | 0% | I |
| II | yes | 10% | II |
| III | yes | 25% | III |
| IV | yes | 50% | IV |
| V | yes | 75% | V |

Sources: `Raid.java` L451-453, L792-803, and L398 (Hero amplifier `raidOmenLevel - 1`). The wiki gives only the 10% and 75% end points ("10% chance starting at Raid Omen II and up to a 75% chance at Raid Omen V") ([Raid#Java_Edition_2][wiki-raid-waves]).

**What enchanted means.** Each raider rolls `random.nextFloat() <= getEnchantOdds()` when it spawns (`applyRaidBuffs`):

- **Vindicators** always get an iron axe. On a successful roll the axe gets **Sharpness I**, or **Sharpness II** in waves above 5 (`world/entity/monster/illager/Vindicator.java` L168-180, `world/item/enchantment/providers/VanillaEnchantmentProviders.java` L28-29).
- **Pillagers** get a new crossbow with **Quick Charge I** in waves 4–5, or **Quick Charge II** in waves above 5. In **waves 1–3 a successful roll does nothing**: the provider is null and the crossbow isn't replaced (`world/entity/monster/illager/Pillager.java` L234-253, `VanillaEnchantmentProviders.java` L26-27).
- **Evokers, witches and ravagers** have empty `applyRaidBuffs` and get nothing (`Evoker.java` L130, `Witch.java` L255, `Ravager.java` L326).

## 3. Number of waves

- **`getNumGroups(difficulty)`:** Peaceful 0, **Easy 3, Normal 5, Hard 7** (`Raid.java` L783-790). The value is stored as `numGroups` when the raid is created and saved as `group_count`. Changing the difficulty mid-raid doesn't change it. The wiki agrees ([Raid#Java_Edition_2][wiki-raid-waves]).
- **Bonus wave.** With `raidOmenLevel > 1` there is one extra group after the last normal one: 4, 6 or 8 in total (`hasMoreWaves`, `shouldSpawnBonusGroup`, L443-461). The bonus wave reuses the final wave's composition: `getDefaultNumSpawns` reads `spawnsPerWaveBeforeBonus[numGroups]` (L740-742). Because the level is read live, raising the omen level to II or more before the last wave ends also adds a bonus wave. *Unverified in-game*, but it follows from the code.
- **Between waves.** When no raiders are left and more waves remain, a 300-tick (15 s) cooldown runs and the bar fills again. The next wave spawns when the cooldown reaches 0 (L306-331, L602-604). Spawning has to find a valid spot (see [§5](#5-win-loss-and-timeouts)).
- **Bedrock is different.** It has a fixed 3/5/7 waves with no bonus wave ([Raid#Bedrock_Edition_2][wiki-raid-waves]). Bedrock isn't covered further here.

## 4. Who spawns in each wave

### Base table (`Raid.RaiderType.spawnsPerWaveBeforeBonus`)

`Raid.java` L828-833. Index 0 is unused. The column is the wave (group) number, and the bonus wave uses column `numGroups`.

| Raider | W1 | W2 | W3 | W4 | W5 | W6 | W7 |
|---|---|---|---|---|---|---|---|
| Pillager | 4 | 3 | 3 | 4 | 4 | 4 | 2 |
| Vindicator | 0 | 2 | 0 | 1 | 4 | 2 | 5 |
| Evoker | 0 | 0 | 0 | 0 | 1 | 1 | 2 |
| Witch | 0 | 0 | 0 | 3 | 0 | 0 | 1 |
| Ravager | 0 | 0 | 1 | 0 | 1 | 0 | 2 |

Easy uses W1–W3, plus W3 again as its bonus. Normal uses W1–W5, plus W5 again. Hard uses W1–W7, plus W7 again.

### Random extra spawns (`getPotentialBonusSpawns`)

Each raider type adds `random.nextInt(bonusSpawns + 1)` to the base count, separately for every wave (`Raid.java` L744-777). It uses the difficulty at the spawn position at spawn time:

| Raider | Easy | Normal | Hard |
|---|---|---|---|
| Pillager | +1 at 25% (`bonusSpawns = nextInt(2)`, then `nextInt(bonusSpawns+1)`) | +0 or +1, 50% each | +0, +1 or +2, ⅓ each |
| Vindicator | +1 at 25% | +0 or +1, 50% each | +0, +1 or +2, ⅓ each |
| Witch | never | +0 or +1 (50%), but not in waves 1, 2 or 4 | same as Normal |
| Ravager | never | +0 or +1 (50%), **bonus wave only** | same as Normal |
| Evoker | never | never | never |

The witch rule uses the actual group number, so the bonus wave (group 6 on Normal, 8 on Hard) qualifies.

### Ravager riders

Riders are spawned on top of the counts above, one per ravager (`Raid.java` L541-558):

- **Group number exactly 5** (`getNumGroups(NORMAL)`): each ravager gets a **pillager** rider. That applies on Normal *and* Hard, because it tests the group number, not the difficulty.
- **Group number 7 or higher** (`getNumGroups(HARD)`): the first ravager gets an **evoker**, and every further ravager gets a **vindicator**. That covers Hard wave 7 and the Hard bonus wave (8).
- **Any other group: no rider.** That covers wave 3 on every difficulty, Easy's bonus wave (group 4) and Normal's bonus wave (group 6).

### Resulting ranges per wave (entities, riders counted separately)

Worked out from the tables above:

| Difficulty | W1 | W2 | W3 | W4 | W5 | W6 | W7 | Bonus | Total without / with bonus |
|---|---|---|---|---|---|---|---|---|---|
| Easy | 4–6 | 5–7 | 4–6 | | | | | 4–6 (P 3–4, V 0–1, 1 ravager) | 13–19 / 17–25 |
| Normal | 4–6 | 5–7 | 4–7 | 8–10 | 11–14 (incl. 1 pillager rider) | | | 10–14 (P 4–5, V 4–5, E 1, W 0–1, R 1–2, no riders) | 32–44 / 42–58 |
| Hard | 4–8 | 5–9 | 4–9 | 8–12 | 11–16 (incl. 1 pillager rider) | 7–12 | 14–19 (incl. evoker + vindicator riders) | 14–21 (P 2–4, V 5–7, E 2, W 1–2, R 2–3, riders 3–4) | 53–85 / 67–106 |

### The captain

- **Who leads.** The first raider spawned that `canBeLeader()` becomes the wave's leader. It is made a patrol leader and given the **ominous banner** on its head, with a head drop chance of 2.0, so the banner always drops (`Raid.java` L534-538, L722-726).
- **Spawn order** is `VINDICATOR, EVOKER, PILLAGER, WITCH, RAVAGER`. Witches and ravagers return false from `canBeLeader` (`Witch.java`, `Ravager.java` L330). So the leader is a vindicator if the wave has one, otherwise an evoker, otherwise a pillager.

## 5. Win, loss and timeouts

All in `Raid.tick` (`Raid.java` L269-428). Status is one of `ONGOING`, `VICTORY`, `LOSS` or `STOPPED` (L809-813).

- **Victory.** The raid has started, no waves remain (bonus included) and no raiders are alive. After `POST_RAID_TICK_LIMIT` (40 ticks) the status becomes `VICTORY` and every recorded hero gets Hero of the Village (L389-405).
- **Loss.** Each tick, if the centre isn't a village, the raid first tries to move its centre to the nearest village section within 2 sections (`moveRaidCenterToNearbyVillageSection`, L430-436). If it still isn't a village, the result is `LOSS` when at least one wave has spawned, and `stop()` otherwise (L287-297). In practice that means every bed, job site and bell near the centre has been unclaimed (villagers dead) or destroyed ([Raid#Defeat][wiki-raid]).
- **After victory or loss.** Raiders and villagers celebrate for `MAX_CELEBRATION_TICKS` (600 ticks, 30 s). The bar reads "Raid – Victory" or "Raid – Defeat", then the raid is removed (L409-426).
- **Timeout.** `ticksActive` counts up only while the centre's chunk is loaded. At `RAID_TIMEOUT_TICKS` (**48000**, 40 minutes) the raid calls `stop()`. It is neither a win nor a loss: no Hero effect, and the bar disappears (L299-303). The wiki says the same, and that leftover raiders stay until killed ([Raid#Expiring][wiki-raid]).
- **Other ways a raid stops:**
  - The difficulty is Peaceful (L274-277).
  - The `raids` game rule is turned off (`Raids.tick`, L81-83).
  - A wave can't find a spawn position after more than 5 failed attempts of `findRandomSpawnPos(level, 20)` (L370-387). Positions are searched on a ring of 32 × `howFar` blocks round the centre that shrinks as the cooldown counts down. Spots inside the village are allowed only in the last 7 seconds (`ALLOW_SPAWNING_WITHIN_VILLAGE_SECONDS_THRESHOLD`). The ground must suit a ravager (or be snow), and the spot must be within 96 blocks vertically (L661-689).

## 6. Raid centre, radius and the raid bar

- **96-block radius.** `VALID_RAID_RADIUS` is 96 and `VALID_RAID_RADIUS_SQR` is 9216 (L104-105). `ServerLevel.getRaidAt(pos)` returns the nearest *active* raid whose centre is closer than 96 blocks, as a 3D sphere using `distSqr` (`ServerLevel.java` L1674-1676, `Raids.getNearbyRaid` L160-173).
- **The bar is shown to every living player within that radius.** It is refreshed every 20 ticks (`validPlayer`, `updatePlayers`, L211-233).
- **Raiders leave the raid in three cases:**
  - They get **112 blocks** or more from the centre (`RAID_REMOVAL_THRESHOLD_SQR` 12544) or change dimension.
  - They are older than 600 ticks, outside the village, and have had no action for more than 2400 ticks; after 30 such checks (`OUTSIDE_RAID_BOUNDS_TIMEOUT`) they are dropped.
  - These checks run every 20 ticks (`updateRaiders`, L463-496).
  
  Removed raiders take their health off the bar's total (L610-624). Raid raiders don't despawn while they belong to a raid (`Raider.removeWhenFarAway`).
- **Joining mid-raid.** A raider with `canJoinRaid` set that wanders within 96 blocks of an active raid joins its current wave (`Raider.aiStep`). Only `Raid.joinRaid` sets that flag (a search finds no other caller of `setCanJoinRaid`), so ordinary patrols and outpost illagers don't join.
- **Raid bar.** It is a red `ServerBossEvent` with the `NOTCHED_10` style, titled "Raid" (L120-122):
  - **During a cooldown** it fills from 0 to 1 over the 300 ticks (L329).
  - **During a wave** it shows the alive raiders' current health ÷ the wave's `totalHealth` (`updateBossbar`, L586-588).
  - **At 2 raiders or fewer** the title becomes "Raid – Raiders Remaining: N" (`LOW_MOB_THRESHOLD`, L336-341).
  - **After victory** the bar is set to 0 progress.
- **Wave horn.** A raid horn plays to every player within 64 blocks of the spawn point, and to everyone on the bar. It sounds from 13 blocks away from the player, in the spawn's direction (`playSound`, L498-514).

## 7. Block breaking

Raiders don't mine or blow up blocks. The only block damage in 26.3 is:

- **Ravagers and leaves.** A ravager that bumps into something horizontally destroys any `LeavesBlock` in its slightly inflated hitbox (with drops). If it broke nothing, it jumps instead (`world/entity/monster/Ravager.java` L146-162).
- **Ravagers and crops.** A ravager walking through a crop destroys it (`CropBlock.java` L156, and the same in `PitcherCropBlock.java` L116).
- **Vindicators and doors.** Vindicators have a `VindicatorBreakDoorGoal` that works only on **Normal and Hard** and only while they're in an active raid (`Vindicator.java` L52, L182-192). It uses `BreakDoorGoal`'s minimum of 240 ticks (12 s) per door (`BreakDoorGoal.java` L21-27). The wiki says vindicators "can sometimes break a wooden door" on Normal (marked [verify]) or Hard ([Raid#Illagers][wiki-raid]). The code confirms Normal.

All three need the `mobGriefing` game rule. The vindicator door goal is assumed to follow the shared `BreakDoorGoal` griefing check. *Unverified:* that check wasn't read in `BreakDoorGoal`. Not covered here: evoker fangs and vexes, and ravager roar knockback, which hit entities, not blocks.

## 8. Hero of the Village

- **Who gets it.** Any player who kills a raider during the raid is added to `heroesOfTheVillage` (`Raider.die`, L124-127). On victory, each hero that is still loaded in that level and isn't a spectator gets `HERO_OF_THE_VILLAGE` for **48000 ticks (40 min)** at amplifier `raidOmenLevel - 1`, plus the raid-win stat and advancement trigger (`Raid.java` L395-404). *Approximate:* `level.getEntity(uuid)` means a hero who has logged off, or is in another dimension, at the moment of victory gets nothing.
- **Trade discount.** For each trade, the first cost item drops by `max(1, floor((0.3 + 0.0625 × amplifier) × baseCount))` (`world/entity/npc/villager/Villager.java` L409-424). That works out to **I 30%, II 36.25%, III 42.5%, IV 48.75%, V 55%**, always at least one item off. It applies to all villagers, not just the defended village. The wiki gives the same formula and says the same ([Hero of the Village#Price_decrement][wiki-hero]).
- **Gifts.** `GiveGiftToHero` makes a villager that can see a hero walk up and, within 5 blocks, throw an item from a loot table chosen by profession. Babies use `BABY_VILLAGER_GIFT` (a poppy) and jobless villagers use `UNEMPLOYED_GIFT` (wheat seeds). Then it waits **600 + nextInt(6001)** ticks (30 s to 5.5 min) before the next gift (`world/entity/ai/behavior/GiveGiftToHero.java` L20-38, L107-135). The wiki lists the item pools: chainmail from armorers, cooked meat from butchers, a book from librarians, and so on. It says gifts only happen while villagers are idle, working or meeting at the bell, not at night ([Hero of the Village#Gifts][wiki-hero]). *Unverified:* the schedule restriction. It lives in the villager brain's activity setup, which wasn't traced.

## 9. Where the wiki and the 26.3 code differ

- **Raid centre.** The [Raid Omen][wiki-omen] page says the centre is "the position where the player triggered the start of a raid after the Raid Omen expiration". The [Raid][wiki-raid-start] page says it is the average claimed-POI position within 64 blocks. The code matches the Raid page. The 64-block search starts from where the player stood when Bad Omen turned into Raid Omen (`setRaidOmenPosition` in `BadOmenMobEffect`), not where they are when it expires.
- **Hero of the Village level.** The wiki says it equals "the level of Bad Omen the raid was started with" ([Hero of the Village#Causes][wiki-hero]). The code uses the raid's *final* `raidOmenLevel`, which grows when more Raid Omen is absorbed mid-raid (`Raids.java` L139-141). If nobody adds omen during the raid, the two agree.
- **Enchantment odds** for Raid Omen III and IV aren't on the wiki page. The code gives 25% and 50%. The wiki also doesn't mention that pillagers in waves 1–3 never get enchanted crossbows, whatever the odds.
- **Composition totals.** The wiki's per-wave totals come out 1–2 lower than the ranges above for waves with ravager riders, for example Normal wave 5 at "10 – 13" against 11–14 here. That is probably because it counts a ravager and its rider as one. The fetched wiki table also lost its column alignment, so the individual cells weren't compared. *Unverified:* the cell-by-cell wiki table. See [Raid#Java_Edition_2][wiki-raid-waves].
- **Bad Omen from captains.** The wiki history covers patrol and outpost captains giving Bad Omen in older versions. In 26.3 nothing but the Ominous Bottle applies Bad Omen. A captain outside a raid drops a bottle if it's a pillager, and only the banner otherwise.

## 10. Sources

- Decompiled Minecraft Java 26.3, Mojang mappings, local copy (not public). Files under `net/minecraft/`:
  - `world/entity/raid/Raid.java`, `Raids.java`, `Raider.java`
  - `world/effect/BadOmenMobEffect.java`, `RaidOmenMobEffect.java`, `MobEffects.java`
  - `world/item/component/OminousBottleAmplifier.java`
  - `data/loot/packs/VanillaEntityLoot.java`, `VanillaChestLoot.java`
  - `world/item/enchantment/providers/VanillaEnchantmentProviders.java`
  - `world/entity/monster/illager/Pillager.java`, `Vindicator.java`, `Evoker.java`
  - `world/entity/monster/Ravager.java`, `Witch.java`
  - `world/level/block/CropBlock.java`, `PitcherCropBlock.java`
  - `world/entity/ai/goal/BreakDoorGoal.java`
  - `world/entity/npc/villager/Villager.java`
  - `world/entity/ai/behavior/GiveGiftToHero.java`
  - `server/level/ServerLevel.java`
- Minecraft Wiki, [Raid][wiki-raid] (sections Starting, Raid wave composition, Defeat, Victory, Expiring, Illagers, History), [Raid Omen][wiki-omen], [Ominous Bottle][wiki-bottle], [Hero of the Village][wiki-hero]. Read November 2026. The wiki sidebar lists 26.3 as the latest Java release, but its Raid history stops at 1.21.2 (24w35a).
- [Java Edition 1.21][wiki-121] changelog page: only partly read (it is very long). It confirms the Ominous Bottle's Bad Omen I–V at 1:40:00. *Unverified:* the full raid-related changelog text. The Raid and Raid Omen history sections were used instead.

[wiki-raid]: https://minecraft.wiki/w/Raid
[wiki-raid-start]: https://minecraft.wiki/w/Raid#Starting
[wiki-raid-waves]: https://minecraft.wiki/w/Raid#Java_Edition_2
[wiki-raid-hist]: https://minecraft.wiki/w/Raid#History
[wiki-omen]: https://minecraft.wiki/w/Raid_Omen#Effect
[wiki-omen-hist]: https://minecraft.wiki/w/Raid_Omen#History
[wiki-bottle]: https://minecraft.wiki/w/Ominous_Bottle
[wiki-bottle-loot]: https://minecraft.wiki/w/Ominous_Bottle#Obtaining
[wiki-hero]: https://minecraft.wiki/w/Hero_of_the_Village
[wiki-121]: https://minecraft.wiki/w/Java_Edition_1.21
