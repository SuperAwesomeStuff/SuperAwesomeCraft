# Research: Dungeons and Arena Fights in Minecraft

**Status:** open, feeds [Eras and Strongholds](../design-map.md#eras-and-strongholds). Checked December 2026. We ran none of the mods. The first four sections describe the linked source code, and *(source)* marks code elsewhere. *(opinion)* is one person's view. *(unverified)* means we couldn't confirm it.

## Twilight Forest

[Source](https://github.com/TeamTwilight/twilightforest) at `cbf6e9c`, NeoForge. Java code is LGPL-2.1, everything else All Rights Reserved.

- **Locks are per player.** Without the right advancements, a player can't break or place blocks, use chests or doors, or hurt mobs in a protected structure ([`ProgressionEvents`](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/events/ProgressionEvents.java)). Locked biomes hurt or hinder them.
- **One game rule, `twilightforest_enforced_progression`, turns this off.** The blocks below stay.
- **Tunnelling.** Force fields can't be mined. Stronghold shields can be mined from one face only, or removed with a boss trophy. Maze and castle walls are twice as hard as obsidian.
- **Bosses persist.** A boss appears when a player comes near and never despawns. The Naga and Hydra heal slowly after 30 and 50 seconds without damage. Nothing else resets, so a wiped group returns to a damaged boss.
- **Loot is shared,** one roll in one chest. A config option, off by default, adds loot per player who hit the boss, and 40 health (on Normal) per extra player nearby when it spawns, not for latecomers.
- **Finding it.** The Magic Map marks structures.
- **What went wrong.**
  - Only the killing blow gave progress, so friends needed [another boss](https://github.com/TeamTwilight/twilightforest/issues/745). Now everyone who hurt it does.
  - A modded teleport sword [passed force fields](https://github.com/TeamTwilight/twilightforest/issues/914).
  - Digging the floor above [woke the Minoshroom](https://github.com/TeamTwilight/twilightforest/issues/1489) from upstairs.
  - Mobs [can't path over force fields](https://github.com/TeamTwilight/twilightforest/issues/2082).

## The Aether

[Source](https://github.com/The-Aether-Team/The-Aether) at `e07d30e`, plus its [Nitrogen](https://github.com/The-Aether-Team/Nitrogen) library. Code LGPL-3.0, Aether assets All Rights Reserved.

- **Locked blocks.** Boss rooms and the whole Silver Dungeon are unbreakable until the boss dies.
- **Sealed room.** Starting the fight closes the doorways. The Slider and Valkyrie Queen ignore damage from attackers outside the room.
- **Death, leaving, arriving late.** The fight ([`BossRoomTracker`](https://github.com/The-Aether-Team/Nitrogen/blob/HEAD/src/main/java/com/aetherteam/nitrogen/entity/BossRoomTracker.java)) drops anyone who dies or leaves. They and latecomers stay shut out while anyone inside lives. When nobody is left, or the boss gets out, the doors open and the next fight starts at full health. Someone who logs out isn't dropped, so the doors may stay shut *(unverified)*.
- **Blocking in.** Bosses break ordinary blocks in their way, if `mobGriefing` is on.
- **Loot.** One key for one chest. Everyone in the room gets the kill advancement. Nothing scales with players.
- **Repeat fights.** None. A respawn command is [only requested](https://github.com/The-Aether-Team/The-Aether/issues/2045).
- **Finding it.** We found no locator or map.
- **What went wrong.**
  - Players hid from the Slider with trapdoors, clipped through blocks with parachutes, and used a corner it got stuck in after a teammate died ([1.5.1](https://modrinth.com/mod/aether/version/n02lF3gK)).
  - It chased dead players who had [respawned outside](https://modrinth.com/mod/aether/version/2411kUqF), and [lost interest](https://github.com/The-Aether-Team/The-Aether/issues/2456) when a block hid the player.
  - The Valkyrie Queen [destroyed players' graves](https://github.com/The-Aether-Team/The-Aether/issues/1843).

## L_Ender's Cataclysm

[Source](https://github.com/lender544/new1.20.1) at `8199372`, Forge and NeoForge. CC BY-NC-ND 4.0, and its licence bans ports.

- **Tunnelling.** Six structures have unbreakable blocks around some parts. The Ruined Citadel and Burning Arena have none. No arena seals.
- **Capped damage.** Main bosses take at most 20 to 25 damage per hit and 13 to 20 per second. It fades past a set range (12 to 38 blocks), to zero at 1.5 times that ([`IABoss_monster`](https://github.com/lender544/new1.20.1/blob/master/src/main/java/com/github/L_Ender/cataclysm/entity/InternalAnimationMonster/IABossMonsters/IABoss_monster.java)).
- **The per-second cap is shared by the whole group.** Ignis (450 health, 14 per second) lasts about 30 seconds at least, however many attack. Health doesn't grow with players.
- **Leaving.** With no target, a boss heals 25 health per second, and after 20 seconds teleports home.
- **Repeat fights.** Several bosses leave a respawner that takes an item.
- **Finding it.** Craftable eyes fly towards the structures.

## Bosses of Mass Destruction

[Source](https://github.com/barribob/bosses-of-mass-destruction) at `2fbd0dc`, Fabric up to 1.21.1. LGPL-3.0. An [unofficial port](https://github.com/MohgWorks/bosses-of-mass-destruction-reborn) to 26.4 says the assets are LGPL too.

- **Shooting from safety.** The Lich teleports into sight of an unseen attacker. Three bosses have 20 to 24 armour while idle. The Obsidilith is shielded while its rune pillars stand.
- **Leaving keeps progress.** Bosses heal 4 to 10 health per second with no target. For the Lich and Obsidilith this stops at the last quarter reached.
- **Starting.** Fill four altars, use an Eye of Ender, break a seal, or come near.
- **Repeat fights.** A crafted item, Brimstone Nectar, repairs the arena. Nothing scales with players.
- **Finding it.** Soul Stars fly to Lich towers, and Void Lilies point to the Void Blossom.
- **What went wrong.** Two friends left mid-fight, the Lich vanished and the world stayed [stuck at night](https://github.com/barribob/bosses-of-mass-destruction/issues/146). One player [distracted a boss with a golem](https://github.com/barribob/bosses-of-mass-destruction/issues/108) and shot it, which the author blames on another mod.

## Structure mods without a boss arena

- **YUNG's [Better Strongholds](https://github.com/YUNG-GANG/YUNGs-Better-Strongholds)** (LGPL-3.0) is jigsaw pieces with extra rules: at most one portal room, placed first where it fits, at least 8 pieces in and within 116 blocks *(source)*. We found no tunnelling protection. One [review](https://moddex.gg/mod/yungs-better-strongholds/reviews/3214) likes the grandeur but finds it out of place beside vanilla *(opinion, from a search excerpt)*.
- **YUNG's Better Dungeons** (LGPL-3.0) [crashed](https://github.com/YUNG-GANG/YUNGs-Better-Dungeons/issues/76) where it overlapped Better Strongholds.
- **When Dungeons Arise** ([source](https://github.com/Aureljz/WhenDungeonsArise--Fabric), code MIT, assets All Rights Reserved) has 30+ jigsaw structures. One [2022 update](https://modrinth.com/mod/when-dungeons-arise/version/tKxOjh70) nerfed loot, spread structures out and stopped large ones colliding. Maps in loot and trades lead to some.

## Servers with instanced dungeons

Both are closed source with fixed entrances.

**[Hypixel SkyBlock Catacombs](https://hypixelskyblock.minecraft.wiki/w/The_Catacombs)**

- Parties of 2 to 5, in five classes. Solo needs an unlock.
- Rooms: standard, puzzle, miniboss, trap, fairy (revives), blood, then boss. The party shares door keys.
- The dead become [ghosts](https://hypixelskyblock.minecraft.wiki/w/Ghosts). Early floors revive them after 15 to 100 seconds, later ones need a stone, healer or fairy. Entering the boss room revives everyone.
- Leavers return as ghosts. The run ends after 60 minutes or when nobody is alive.
- Each player opens their own loot chests. At launch, those who [contributed too little](https://hypixel.net/threads/2851991) often couldn't open chests.

**[Wynncraft raids](https://wynncraft.wiki.gg/wiki/Raids)**

- Four players. Three challenge rooms, a buff choice after each, then a boss.
- The dead and the reconnecting watch until the next room. Dying lowers that player's reward.
- Mob health scales to each player's own level, so everyone does the same share.
- Most of its [dungeons](https://wynncraft.wiki.gg/wiki/Dungeons) give a retry, from the start or the boss door.

## Gating the Nether

| Mod | Trigger | Vanilla portal | Applies to |
| --- | --- | --- | --- |
| [Netherlock'd](https://modrinth.com/mod/netherlocked) (Apache-2.0) | Beat the Wither | Sealed. Trying it starts the fight | World *(unverified)* |
| [Forbidden Portals](https://modrinth.com/mod/forbidden-portals) (CC0) | Beat the Warden | Pushes you back | Player *(unverified)* |
| [GuardianOfNether](https://github.com/Zyumie/GuardianOfNether) (plugin, ARR) | Beat a boss | Travel cancelled, mounts and teleports too *(source)* | World |
| [Restricted Portals](https://github.com/MoreThanHidden/RestrictedPortals) (LGPL-3.0) | Craft an item | Lights, travel cancelled *(source)* | Player |
| [Ruined Portals Only](https://modrinth.com/mod/ruined-portals-only) (MIT) | None | Lights only inside chosen structures | World |

[Deeper and Darker](https://github.com/KyaniteMods/DeeperAndDarker) (AGPL-3.0) opens its dimension from an existing structure: a Warden drop lights a Reinforced Deepslate frame *(source)*. We found no mod where a dungeon fight opens the first Nether portal.

## Anti-cheese methods compared

| Method | Stops | Known drawback |
| --- | --- | --- |
| Unbreakable walls | Tunnelling | Teleports and clipping still pass |
| Per-player area lock | Tunnelling, skipping | Locked friends can't help |
| Sealed doors | Leaving to heal, walking back | The dead and late wait outside |
| Ignoring hits from outside | Sniping | Needs exact room bounds |
| Range falloff | Sniping, bow camping | Weakens fair archery |
| Damage caps | One-shot builds | Extra players add little |
| Healing without a target | Hit and run | A wipe can erase progress |
| Boss breaks blocks | Pillars, blocking in | Can destroy graves |
| Teleport to target | Hiding, trapping the boss | Can leave the arena |
| Full reset when empty | Wearing it down over deaths | One survivor delays the reset |

Drawbacks not cited above are inferred. We found nothing on beds or ender pearls.
