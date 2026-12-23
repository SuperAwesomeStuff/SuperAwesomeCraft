# Research: Colony Survival

**Status:** open, feeds Village guards (parked) and later Raids. Checked November 2026 against version 0.18, with guard and threat numbers from 0.9 onwards.

Colony Survival is a voxel colony builder by Pipliz, in Early Access since June 2017 ([Steam](https://store.steampowered.com/app/366090/Colony_Survival/)). Colonists do the work and guards defend against monsters every night. The code is closed. Only the JSON and C# modding API is open.

Mechanics come from the community [Miraheze wiki][wiki] unless noted. Player opinion is a small sample: 10 [top-rated negative][neg] and 10 [recent positive][pos] Steam reviews, plus two forum threads. *Unverified* marks anything those sources couldn't confirm.

## What went wrong with guards and how it was fixed

- **Spawning that continues all night rewards farming and stalling.** Monsters killed near their spawn used to respawn, and long mazes ran out the clock until sunrise killed the rest. In 2017 a player won by day 3 with a maze ([thread][day3]). The fixes were to remove death at sunrise and, in 2018, to spawn a fixed number per night "regardless of path length and guard placement" ([Blog 48][b48]).
- **Defenders that can be sealed in never lose.** Monsters never break blocks. If walls fully enclose the colony, **Siege Mode** starts and colonists eat at about 10 times the normal rate. Players therefore leave one path open to the banner and defend it.
- **Wall-breaking monsters were rejected** ([Blog 95][b95]). Simple ones act like "termites", so spreading guards around the whole perimeter becomes "the only valid solution". An AI that reads any player-built fortress is "bordering on the impossible".
- **Gates were rejected** in the same post. Monsters can't queue, and players would build "a maze with 50 gates". Doors arrived in 0.10, and monsters use them too.
- **Scaling with colonist count punished the wrong players** ([Blog 154][b154], [Blog 158][b158], [Blog 203][b203]). It hurt inefficient colonies and "a beautiful colony instead of a hyper efficient one". Efficient players reached the endgame with few colonists. Guards and ammo crafters raised the threat they fought, "a vicious cycle" ([0.9.0 post][threat-update]).
- **Milestone threat fixed that and felt scripted.** Since 0.9.0 threat comes mostly from research the player chooses, and each research shows its cost in threat. A 2023 review says "there's no real threat in this game".
- **Once the maze works, the player has nothing to do.** "Nightime is boring because your colonists are asleep, with guards only standing in one spot." Reviewers who want change ask for monsters that do something other than walk and absorb damage, such as climbing walls or shooting.
- **What players like** is designing killzones and walls of archers, and a readable rhythm where growth raises the threat.

## How a guard works

- **A guard is a job block.** It's crafted from the weapon itself (1 Bow and 1 Leather for a bow guard). The player places it where the guard should stand, and any unemployed colonist takes the job.
- **Guards never move from their post.** They shoot any monster within a sphere, up or down, if they have line of sight from head to head. Towers and funnels matter because of this.
- **They pick the strongest monster they can kill in one shot,** so a musket guard doesn't waste a shot on a weak one.
- **Each shot uses one round from the colony's shared stockpile.** With no ammo they don't shoot. Reviews call running out of food and ammo at night the only real way to fail.
- **Day and night guards are separate job blocks.** Shifts overlap at dusk and dawn. The wiki pages disagree on the exact hours. A full day is 12 real minutes, about 4.5 of them night.
- **Each colonist costs a free bed and meals to recruit,** then eats one meal a day.
- **They are fragile.** Monsters attack the nearest colonist, guards included.
- **The player uses the same weapons at the same damage.** Defence comes from numbers, with dozens to hundreds of guards.

| Guard | Range (blocks) | Damage | Reload (s) | Max ammo per shift |
| --- | ---: | ---: | ---: | ---: |
| Slinger | 12 | 25 | 3 | 150 |
| Bow | 18 to 20 (wikis differ) | 75 | 5 | 90 |
| Crossbow | 25 | 200 | 8 | 56 |
| Musket | 30 | 500 | 7 | 64 |
| Grenade Launcher | 18 | 250 in a 3-block radius | 12 | 38 |
| Handcannon | 10 | 1,300 | 10 | 45 |
| Poison | 10 | 1,800 over 45 s | 12 | 38 |

The strongest weapons have the shortest range, so those guards stand close to the path with longer-range guards behind them.

## Monsters and threat

- **There is one enemy in six health tiers.** They run from 25 HP at 2.0 blocks per second to 25,000 HP at 1.7. The strongest takes 334 bow shots or 50 musket shots, so each tier makes older weapons obsolete. The figures come from community testing.
- **Targets are the closest of the banner, colonists and players.** Monsters turn aside for a colonist only if the path is shorter than about 100 blocks. If one reaches the banner, random colonists take damage until all are dead.
- **Very long mazes break monster pathing** at a few hundred blocks, and that triggers Siege Mode.
- **Nothing spawns inside the safe zone,** a cube 30 blocks in every direction from the banner. Colony Points can raise it to 100.
- **Threat has three sources.** No monsters come until the colony passes 25 colonists. *Unverified:* the exact spawn-count formula.
  - Each colonist above 25 adds 0.3, rising per colonist. 100 colonists with no research give about 22.5.
  - Research adds permanent threat, for example Anvil +30, Iron Age +100 and Prestige V +1,000.
  - Some blocks add threat while placed.
- **Outposts split threat by colonist count.** A **Threat Banner** adds 10 threat and counts as 150 colonists in the split, so players can build "dedicated 'superfortresses' that lure monsters away from other colonies".
- **A slow upward drift was considered in 2018.** Threat would have risen a point a day at a fixed population. Only the visible number shipped.

## Other defences

- **Traps** give a last line and a clear sign that guards aren't enough ([Blog 206][b206]). They include a Dropper (500 damage), Caltrops (slow to 60%) and Rope (freeze for 10 s). A Trap Fixer colonist reloads traps within 50 blocks, only by day.
- **The Sacred Failsafe** banks points from everyday meals ([0.9.0 post][threat-update]). When monsters breach the defences it spends them to damage every monster, closest first. It covers a night when "you run out of copper ingots, your ammo storage is depleted and monsters walk right into your colony".
- **The Alarm Bell** rings when a monster walks over it.

## Growth and ownership

- **Happiness was removed in 0.8.0.** Each colonist added unhappiness, which "strongly disincentivized population growth" ([Blog 180][b180]). Colony Points replaced it. Since 0.9.0 they come from selling goods, and they buy capacity, safe-zone radius and player health.
- **Colonies can be shared or separate.** Since 0.18 players can ask to join another colony from its banner. *Unverified:* what the owner and diplomacy settings allow.
- **Offensive raids on "MonsterForts" were floated in 2021** ([Blog 192][b192]) and hadn't shipped.

## Sources

The Steam posts were read through Steam's news feed. The older [Fandom wiki](https://colonysurvival.fandom.com/wiki/) was used for Siege Mode and history and is mostly outdated. Reddit and Steam's review API couldn't be read.

[wiki]: https://colonysurvival.miraheze.org/wiki/
[day3]: https://steamcommunity.com/app/366090/discussions/0/2333276539606475742/
[b48]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/2391853754538759997
[b95]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/3763229740645942309
[b154]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/3142896212091996741
[b158]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/3444639924498365491
[b180]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/3856733252009651441
[b192]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/4059402835313160011
[b203]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/4020014731798651728
[b206]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/4698935641759114813
[threat-update]: https://steamstore-a.akamaihd.net/news/externalpost/steam_community_announcements/5000716037442665845
[neg]: https://steamcommunity.com/app/366090/negativereviews/?browsefilter=toprated
[pos]: https://steamcommunity.com/app/366090/positivereviews/?browsefilter=mostrecent
