# Season 1 shields

**Status: Decided** (December 2026) and built in 0.9.0. From the first singleplayer playtest of 0.7.0. The numbers are a first pass.

## The problem

- **The shield did the defending.** In the solo run it blocked 6,882 damage, more than the 5,879 the player took, and the iron armour carried no enchantments at all. Holding right-click against everything made armour and Protection pointless.

## What changes

- **Projectiles and explosions are blocked in full**, as in vanilla. The shield is still the answer to Skeletons, Pillagers' crossbows and Creepers.
- **A melee hit is only half blocked**, unless it's **parried**.
- **A parry** is a melee hit that lands within **0.35 seconds (7 ticks)** of the shield coming up (after vanilla's own quarter-second raise). A parry blocks it in full and throws the attacker back, with a clang and sparks. Miss the window and the hit still lands, half of it through the shield.
- **Bulwark** (shields, I to II) keeps its 50% less knockback a level while held, and instead of a 15% chance a level to disarm on any block, it widens the parry window by **0.15 seconds a level**, and **every parry disarms** the attacker for 5 seconds (a player's weapon goes on cooldown; a mob's hits do nothing).
- Axes still knock shields down as in vanilla.

## Design lens

- **MDA:** read the swing, raise the shield at the last moment, punish the attacker. Feelings: **mastery** and **timing**.
- **Skill floor and ceiling:** a player who can't time parries still halves every melee hit and blocks every arrow, so the shield stays useful. Parrying is the optional depth; the reward is a cleaner fight, not more damage.
- **Snowball:** none. It makes melee fights a little harder for everyone, which gives armour and Protection their job back.
- **Technical parity:** shields still block explosions and projectiles exactly as before, so nothing that relies on them changes.
- **Latency:** the window is judged on the server and is wider than the raise delay, so it should survive a normal ping. Watch it on the dev server.

## What counts as fixed

Written before the playtest so it can fail:

- The shield blocks **less than the damage players take** over the playtest (vanilla stats `damage_blocked_by_shield` and `damage_taken`).
- **Protection shows up on armour** (see [day and night](day-and-night.md#what-counts-as-fixed)).
- **Parries happen**: the playtest log's `shield_parries` count is above zero for most players who fight.

## Code

`combat.Shields` (the rules) and `BulwarkMixin` (wraps vanilla's `applyItemBlocking`). Tests: `EnchantingTests.shieldsHalfBlockMeleeUnlessParried` and `bulwarkWidensTheParryAndDisarms`.
