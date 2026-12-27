# Season 1: the Nether

What the dimension itself offers, besides [the Nether Stronghold](nether-stronghold.md). Anything not listed is vanilla. What's agreed but not built is in [the design map](../design-map.md).

## Crates

A small Shulker box you can make as soon as you reach the Nether. It fills the gap between a Bundle, which holds one stack, and a Shulker box, which holds 27.

- **Recipe:** a chest with 8 Warped Planks round it.
- **It has 9 slots and keeps its contents when broken,** by hand, by an explosion or by a piston. In Creative it drops only if there's something in it. If the item itself burns or is destroyed, the contents spill out.
- **No nesting.** Crates and Shulker boxes can't go inside a crate, and a crate can't go inside a Shulker box or a Bundle, by hand or by hopper, dropper or crafter. Bundles can go inside a crate.
- **It carries its name,** from an anvil, between the item, the block and its screen. The item's tooltip lists what's inside.

It works like a Shulker box in these ways too:

- **Crates don't stack,** even when empty.
- **Pistons break it** instead of moving it.
- **Dispensers place it,** hoppers fill and empty it, and comparators read how full it is.
- **Opening or breaking one near piglins makes them angry,** as with every container.

It differs from one in these:

- **It opens with a block on top,** because it has no lid that moves.
- **An axe is the fastest tool,** since it's wood. Like other Nether wood, it doesn't burn.
- **It only comes in one colour.**

**Per-player loot doesn't apply:** crates don't generate anywhere and can't hold a loot table.

**Watch in the playtest:** whether players carry several, and whether that makes Shulker boxes less of a reason to go to the End. The *Crates Opened* statistic counts how often each player opens one.

**Code:** `crate/`, and `ShulkerBoxNestingMixin` for what goes into a Shulker box by machine. `tools/crate/textures.py` draws its textures.
