# Season 1 Nether

Entering the Nether should feel like a jump in power: it's harder than the Overworld, and it's where players get stronger. The [Nether Stronghold](nether-stronghold.md) has a page of its own.

## Mobs that hit harder

The Nether's mobs hit players 1.5 times as hard, so that Netherite is worth getting, and Diamond is for whoever arrives in Iron. Gear isn't weaker in the Nether. The change is on the mobs' side.

- **Who:** Blazes, Ghasts, Hoglins, Zoglins, Magma Cubes, Piglins, Piglin Brutes, Wither Skeletons and Zombified Piglins. Mobs that also live elsewhere, such as Skeletons and Endermen, and the Wither hit as in vanilla.
- **The necromancer's piglins and zombified piglins** count too. His own beam and hexes don't.
- **It goes by mob, not by place.** The zombified piglins in the [Nether Stronghold](nether-stronghold.md) hit harder in the Overworld too.
- **Which hits:** melee and projectiles, with the explosion of a Ghast's fireball. Burning, the Wither effect and Thorns stay as they are. A fireball a player hits back is the player's, so it isn't increased.
- **Only players feel it.** The mobs' health, their behaviour and what they do to other mobs are vanilla, so farms work the same.
- **It adds to the difficulty.** Hard already multiplies damage to players by 1.5, so a hit there does 2.25 times what it does on Normal in vanilla.
- **Shields and armour see the bigger hit.** A shield still blocks all of it, but wears out faster: 13 durability for a Piglin's golden sword on Normal instead of 9.

Hits a Piglin's golden sword needs to kill, against armour without enchantments:

| | Vanilla, Iron | Now, Iron | Vanilla, Diamond | Now, Diamond |
| --- | --- | --- | --- | --- |
| Normal | 5 | 3 | 9 | 6 |
| Hard | 3 | 2 | 6 | 3 |

**Code:** the `hits_players_harder` entity type tag lists the mobs, and `NetherMobDamageMixin` has the multiplier.
