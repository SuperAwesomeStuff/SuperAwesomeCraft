# Season 1: the Nether

What the dimension itself offers, besides [the Nether Stronghold](nether-stronghold.md). Anything not listed is vanilla. What's agreed but not built is in [the design map](../design-map.md#the-nether).

## Netherite armour

**Each piece gives 1 more armour point than vanilla,** so a full set has 24 instead of 20. The target is that Netherite against Nether mobs that hit 1.5 times as hard feels like diamond does in vanilla.

| A Piglin's sword hit, no enchantments | Normal | Hard |
| --- | ---: | ---: |
| Vanilla hit, full diamond | 2.2 | 3.8 |
| 1.5 times the hit, full Netherite | 2.4 | 3.6 |
| 1.5 times the hit, full Netherite with vanilla's 20 points | 3.6 | 6.2 |

- **Points over 20 count against big hits.** A hit wears armour points down before they're capped at 20, so the extra ones absorb that. Against small hits a full set already blocks vanilla's maximum of 80%, which is why 2 more a piece would mostly be wasted.
- **It counts everywhere,** not only in the Nether, and one piece gives its own point.
- **Toughness, knockback resistance and animal armour are vanilla.**
- **Points over 20 show in diamond blue on top of the armour bar,** from the left, with half icons for odd numbers. The bar itself stays vanilla's, with no second row.
- **Netherite made before this has it too,** and so does an [Armored Elytra](getting-around/README.md#armored-elytra) with a Netherite chestplate inside. A piece whose attributes were set by a command keeps them.

**Gold armour is the trade-off:** one piece keeps Piglins calm, for more damage from everything else. That's vanilla's own gold armour, unchanged.

**Code:** `armour/NetheriteArmour` changes the items' default attributes, and `ArmourBarMixin` draws the bar. An Armored Elytra saves its armour, so `ArmoredElytraStackMixin` works it out again whenever one is loaded.
