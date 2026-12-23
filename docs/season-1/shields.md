# Season 1 shields

## The problem

In the first solo playtest the shield blocked 6,882 damage, more than the 5,879 the player took. Holding right-click made armour and Protection pointless.

## How it works

- **Projectiles and explosions are blocked in full,** as in vanilla.
- **A melee hit is half blocked,** unless it's parried.
- **A parry** is a melee hit that lands within **0.35 seconds** of the shield coming up, after vanilla's own raise. It's blocked in full and throws the attacker back.
- **Bulwark** gives 50% less knockback per level while the shield is in either hand, raised or not. It widens the parry window by **0.15 seconds** per level. Every parry then disarms the attacker for 5 seconds.
- Axes still knock shields down.

A player who can't time parries still halves every melee hit and blocks every arrow. The reward for skill is a cleaner fight, not more damage.

## What counts as fixed

- The shield blocks **less than the damage players take** (`damage_blocked_by_shield` and `damage_taken`).
- **Protection shows up on armour.**
- **Parries happen:** `shield_parries` is above zero for most players who fight.

Watch latency. The server judges the parry window, so check it with a normal ping.

## Code

`combat/Shields` and `BulwarkMixin`.
