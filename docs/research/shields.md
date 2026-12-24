# Research: shields, blocking and parries

**Status:** feeds the shield question that is [on hold](../design-map.md#gear). Checked December 2026 against the Minecraft 26.4 sources (*source*), wiki pages and mod pages. Mod pages describe their own behaviour, and we didn't run the mods.

## How vanilla's shield works

- **The raise is drawn before it protects.** The item model switches to `shield_blocking` as soon as the player uses the shield (`assets/minecraft/items/shield.json`, *source*). Blocking starts 5 ticks (0.25 seconds) later, from `block_delay_seconds` (`LivingEntity.getItemBlockingWith`, *source*). Nothing on screen shows the difference.
- **It blocks nearly everything within 90° of where the player looks,** so 180° in total. Two things get through from the front: arrows with Piercing, and damage in the `bypasses_shield` tag, such as lava, lightning, a falling anvil and anything that ignores armour (`LivingEntity.applyItemBlocking`, *source*). The angle, the delay, and a flat and a percentage reduction per damage type are all data in the `blocks_attacks` component (*source*).
- **Partial blocks give the defender no hurt sound.** `LivingEntity.hurtServer` sends the damage event only when nothing was blocked. Otherwise it plays the block sound. The server's own hurt sound skips the player who was hit, because `Player.playSound` leaves out its source. The camera still tilts, because the health update sets `hurtTime` (*source*).
- **Partial blocks push the defender twice.** `blockedByItem` applies 0.5 and `dealDefaultKnockback` then applies 0.4. An unblocked hit applies only the 0.4 (*source*).
- **Attack does nothing while a shield is raised.** The client discards the click (`Minecraft`, *source*).
- **Axes and Wardens disable a shield for 5 seconds.** Any item can, through `disable_blocking_for_seconds` in its `weapon` component (*source*).
- **Durability:** 336. A blocked hit of 3 or more costs the damage + 1 (*source*).

## How a tired spear shows it

A raised spear passes through stages set by its `kinetic_weapon` component. It sways as the first one ends, then sags, then lowers. The sway is two sine waves of different speeds on the arm's position and angle, growing with time held (`SpearAnimations`, *source*). The timer restarts with each raise.

## How melee mobs attack

- **There is no wind-up.** `MeleeAttackGoal` swings and deals its damage in the same tick, as soon as the target is in reach and the cooldown is over. The default cooldown is 20 ticks (*source*).
- **Zombies raise their arms** when less than half of the cooldown is left (`ZombieAttackGoal`, *source*). That hints at a repeat hit, not at the first one.
- After a hit lands, only a stronger hit does anything for the next 10 ticks (*source*).

## What the statistics measure

- `damage_blocked_by_shield` counts damage **before** armour. `damage_taken` counts it **after** armour and Protection (*source*). Comparing them overstates the shield, and more so the better the armour.
- Neither splits melee from arrows and explosions.

## Mojang's Combat Tests (2019 and 2020, never released)

From the [Combat Tests page](https://minecraft.wiki/w/Java_Edition_Combat_Tests):

- Shields blocked **up to 5 melee damage**, or 10 with a banner, instead of all of it.
- The **0.25-second delay was removed**.
- The arc shrank from 180° to **148°**.
- Axes disabled a shield for 1.6 seconds instead of 5.
- Crouching raised the shield, and players could attack while crouch-shielding.
- An optional indicator showed the shield at the crosshair or hotbar.

## Mods

| Mod | What it does |
| --- | --- |
| [Responsive Shields](https://www.curseforge.com/minecraft/mc-mods/responsive-shields), [No Shield Delay](https://modrinth.com/mod/no-shield-delay) | Remove the raise delay. Both suggest 1 tick to discourage flicking the shield up between attacks. |
| [Better Shield!](https://modrinth.com/mod/better-shield!) | No delay. A parry stuns, and deflects projectiles where you look. **Attacking while blocking bashes.** It added a parry effect because new mechanics lacked feedback, and shows cooldown icons. |
| [Shield Expansion](https://modrinth.com/mod/shield-expansion) | A parry pushes melee attackers back, deflects projectiles and skips the shield's cooldown. Better shields have shorter parry windows. |
| [Shield Mechanics](https://www.curseforge.com/minecraft/mc-mods/shield-mechanics) | Blocks a configurable percentage. A shield in the off hand protects a little without being raised. |
| [Parry Shields](https://www.curseforge.com/minecraft/mc-mods/parry-shields) | Different shields reward a parry differently: a stun, reflected damage, a throw or a disarm. |
| [Fixed Minecraft](fixed-minecraft.md#what-clashes-with-decided-rules) | No raise delay. Holding a shield drains a stamina pool shared with sprinting and attacking. Swords block 50%. |

## Other games

| Game | What holding a block costs | The timed block | How the player can tell |
| --- | --- | --- | --- |
| [Valheim](https://valheim.weirdgloop.org/wiki/Blocking) | Up to 10 stamina a hit. The block fails if what gets through fills the stagger bar. | Raised under 0.25 seconds before the hit. Costs no stamina and staggers the attacker. | A red splash and a clang |
| [Elden Ring](https://eldenring.wiki.fextralife.com/Guarding) | Stamina a hit. At zero the player is stunned. | None on the raise. A heavy attack right **after** a block is a fast [guard counter](https://eldenring.wiki.fextralife.com/Guard+Counter). | An animation |
| [Smash Bros. Ultimate](https://www.ssbwiki.com/Shield) | The shield has 50 health, drains while held and stuns its user when it breaks. | [Perfect shield](https://www.ssbwiki.com/Perfect_shield): **letting go** of the shield within 5 frames of the hit. | The bubble shrinks. A perfect shield flashes and has its own sound. |
| [Terraria's Brand of the Inferno](https://terraria.wiki.gg/wiki/Parry) | Slow movement. Holding adds 20 defence and blocks nothing outright. | Raised up to 0.33 seconds before the hit. No damage, and the next strike deals 500%. | A sound and particles when the parry is ready again |
| [Sekiro](https://sekiroshadowsdietwice.wiki.fextralife.com/Posture) | Fills a posture bar that staggers the player when full. | A deflect can fill the bar but never breaks it. | The bar turns orange near its limit |

In Valheim, Elden Ring, Smash Bros. and Sekiro the player pays for a held block with a separate resource.

## Not verified

- [MC-279799](https://bugs.mojang.com/browse/MC-279799), reported as "the blocking animation ignores `block_delay_seconds`". The page didn't load, but the sources agree with it.
- Default numbers for the mods' parry windows. Their pages don't give any.
- How much of the Combat Tests' behaviour changed between snapshots.
