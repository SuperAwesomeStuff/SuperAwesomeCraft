# Research: Quest Boards and Rotating Task Systems

**Status:** built, see [Season 1 Villages](../season-1/villages/README.md). Gathered November 2026 from mod source, wikis and interviews. Useful for tuning pay, refresh and quest mix. The Terraria Angler is in [Terraria NPCs](terraria-npcs.md#services-not-items).

## What decides whether a board works

- **Income multiplies with boards unless something is capped per player.** Bountiful has no per-player cap, so the limit is its refresh rate times every board a player can reach. *Unverified:* whether players farm it across villages; no discussion was found. Village Quest gives each player one Daily per reset day, wherever they take it.
- **Obligation tires players more than repetition does.** Ion Hazzikostas on World of Warcraft's Pandaria dailies: players "would feel obligated to do them". He later called going from too many dailies to none a failure too ([AusGamers](https://www.ausgamers.com/features/read/3244280), [Blizzpro](https://blizzpro.com/2015/06/13/world-of-warcraft-qa-with-ion-hazzikostas-recap/), read as search excerpts).
- **Banking removes the penalty for a missed day.** WoW [emissaries](https://warcraft.wiki.gg/wiki/Emissary) arrive one a day and each lasts 3 days, in three slots. Destiny 2 replaced weekly bounties with Seasonal Challenges that stay open all season ([GamesRadar](https://gamesradar.com/destiny-2-hopes-to-remove-fomo-with-new-weekly-challenges-and-updated-bright-dust-payouts)). *Unverified:* Bungie's own wording.
- **Ask only for what players can reach.** Stardew's Help Wanted never requests a Sandfish before the Desert is unlocked, or a monster the player can't reach ([Stardew wiki](https://stardewvalleywiki.com/Quests), archived copy).
- **Counting only fresh work stops a board becoming a sell-from-chest shop.** Stardew's Gathering quests count items collected after accepting. In Village Quest "mine, harvest, craft, smelt, breed" must happen after acceptance, while "bring, deliver" check items at hand-in.
- **Players accept harder tasks when the card shows the extra pay.** Monster Hunter World's [Investigations](https://monsterhunterworld.wiki.fextralife.com/Investigations) roll attempts (3 to 8), time (15/30/50 minutes), faints (1 to 5) and 2 to 5 bonus slots. Harsher conditions give more gold slots. Deep Rock Galactic's [Warnings](https://deeprockgalactic.wiki.gg/wiki/Missions) make missions harder for more pay.
- **Cap the special reward, leave the base pay open.** Each Deep Rock Galactic [Deep Dive](https://deeprockgalactic.wiki.gg/wiki/Deep_Dives) core can be earned once per variant per week. Repeats still pay the ordinary rate, so nobody needs to grind them.
- **Front-loading suits short sessions.** Animal Crossing's Nook Miles+ pays double for the first five tasks each day, according to [a guide](https://game8.co/games/Animal-Crossing-New-Horizons/archives/285213). *Unverified:* the exact count and multipliers.
- **Gathering quests need a motive.** Davide Aversa calls them "a cheap, uninspired, way to make feel the player busy" unless gathering is part of the experience players expect. He suggests putting something the player wants in the goblin outpost instead of asking for 10 goblins ([Game Developer](https://www.gamedeveloper.com/design/game-design-discussion-gathering-quests-sucks), 2019).

## Rewards other than currency

- **Permanent unlocks.** Stardew's Special Orders are posted every Monday with 7 to 28 days to finish, and pay recipes, shop stock and new buildings.
- **A currency only one shop takes.** Mr. Qi's orders offer two extreme challenges every Monday for Qi Gems, which only his shop accepts.
- **Milestones.** Every 3 Help Wanted completions earn a Prize Ticket.
- **Risk-backed multipliers.** A Sea of Thieves [Emissary](https://seaofthieves.wiki.gg/wiki/Emissary) flag raises company loot by grade, from +33% at Grade 2 to +150% at Grade 5. Sinking loses it. The top rewards are cosmetic. [Voyages](https://seaofthieves.wiki.gg/wiki/Voyages) are done by the whole crew, and pay doesn't change with crew size.

## Minecraft mods

### Bountiful

[Modrinth](https://modrinth.com/mod/bountiful), [docs](https://kambrik.ejekta.io/mods/bountiful/), [source](https://github.com/ejektaflex/Bountiful) (`dev` branch, August 2026).

- **Licence and versions.** Modrinth and `gradle.properties` say LGPL-3.0, while GitHub detects GPL-3.0. Released up to 1.21.1. A 26.1.2 port was unreleased.
- **Themes.** A board has 21 bounty slots and 3 Decree slots. A Decree item maps to objective and reward pools, all defined in JSON.
- **Worth matching** (`BountyCreator.kt`). It picks 1 or 2 rewards, each an amount times `unitWorth`, splits the total into 1 or 2 pieces, and picks an objective worth within ±25% of each piece. If nothing fits, it adds objectives until 50% of the worth is covered. Imbalance is deliberate.
- **Refresh.** Every `updateFrequencySecs` (default 45 seconds) it adds 1 bounty, or 2 with 18 or more free slots. From 12 filled slots it prunes 1 or 2, oldest favoured. Catch-up after unloading stops at 21 updates.
- **Deadline.** 750 seconds plus about 0.35 × each objective's worth × a per-entry multiplier.
- **Reputation.** Per board, pooled across all players. Rare rewards become likelier and objectives shrink by rep / 75 (40% at rep 30, approaching about 66%).

### Village Quest

[Modrinth](https://modrinth.com/mod/village-quest), [source and wiki](https://github.com/topasmusic/village-quest). Fabric, 1.21.11, 26.2 and 26.3, version 2.6.4 (November 2026). Code LGPL-3.0, assets All Rights Reserved.

- A Questmaster NPC offers Daily, Weekly, Story and relic quests, plus Village Projects.
- One Daily per player, reset at 06:00 server time, with one free reroll of an unaccepted Daily.
- Combat was removed from the Daily rotation. *Unverified:* the author's reason.
- Multi-step quests (harvest, then bake) show one stage at a time.

### Village Bounties

[Modrinth](https://modrinth.com/mod/village-bounties). MIT, version 1.3 (November 2026). One active bounty per player. The board refreshes on completion, and each completion grants one reroll. Version 1.3 made refreshes "less likely to repeat recent jobs".

### Others

- [Villager Quests](https://modrinth.com/mod/villager-quests) (Forge 1.20.1) cut its quests to "1-2 objectives maximum instead of overwhelming requests".
- [Simple Quests](https://modrinth.com/mod/simple-quests) is a server-side, data-pack framework with cooldowns and no quests included.
- *Unverified:* CurseForge-only mods weren't searched.
