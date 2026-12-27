# Season 1: the Nether

What the dimension itself offers. The way in, the arena and the necromancer are on [the Nether Stronghold's page](nether-stronghold.md), and what's still to come is in the [design map](../design-map.md#the-nether).

Background: [vanilla's reasons to go and Nether mods](../research/nether-overhauls.md).

## The Nether furnace

An ordinary furnace, levelled up with crimson wood and nether bricks. It's one of the things that make the Nether worth living in, and it works in every dimension.

- **Recipe:** 3 crimson planks across the top, a furnace in the middle and 5 nether bricks (the block) round the rest, laid out the way the block looks.
- **It smelts everything a furnace does, 1.5 times as fast:** 133 ticks (about 6.7 seconds) an item instead of 200.
- **Fuel burns as long as in a furnace, so it does 1.5 times as many items.** Coal does 12 instead of 8.
- **A smoker or blast furnace is still faster at its own job,** at 2 times. Coal does 8 items there, so the Nether furnace is the one that saves fuel.
- **It uses vanilla's furnace recipes,** including any a data pack adds, and behaves like a furnace in every other way: hoppers, comparators, light, the recipe book, statistics, and cats, which sit on it while it's lit.
- **It doesn't replace a furnace in recipes.** Smokers, blast furnaces and minecarts with furnaces still need an ordinary one, so nobody uses it up by mistake.
- **Vanilla's furnace is unchanged.**

**In the code:** `NetherFurnace`. `tools/nether/furnace.py` draws its textures.
