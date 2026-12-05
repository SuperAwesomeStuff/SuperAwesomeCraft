# Season 1 brewing

**Status: Decided.** Agreed in December 2026 for the [playtest wishlist](../playtest-wishlist.md#potions-and-brewing) (issue #17). The whole rework is one change: **identical potions stack**. Everything else about brewing stays vanilla.

**Built (mod 0.5.2):** potions, splash potions and lingering potions stack to 16, like honey bottles. **Code:** `com.superawesomestuff.craft.brewing.StackingPotions`. **Tests:** `BrewingTests` (stack sizes, which potions stack together, drinking one from a stack, and the brewing stand still taking one bottle per slot).

## How it works

- **Identical potions stack to 16.** Two potions stack only if they're exactly the same: same item (drinkable, splash or lingering) and same potion (Swiftness and long Swiftness don't stack). Water bottles stack too.
- **Drinking or throwing uses one** from the stack; the empty bottle goes to your inventory.
- **The brewing stand is unchanged.** Each bottle slot still holds one potion, shift-clicking a stack fills each empty slot with one, and hoppers still can't add a second potion to a filled slot.

## Why so small

Brewing went unused in the September 2026 playtest. Carrying potions one per slot is the friction players notice most, so the rework removes that and leaves the rest alone until the playtest shows whether brewing still goes unused.

## Related

- [Season 1 beacons](../beacons/README.md) made Resistance multiply for every source, so Turtle Master's Resistance is weaker than vanilla's (III: 60% to 49%). Left as is for now.
