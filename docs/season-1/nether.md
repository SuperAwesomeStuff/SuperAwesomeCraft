# Season 1: the Nether

The Nether as a place to explore, work and live in, once [the Nether Stronghold](nether-stronghold.md) has opened the way. Apart from the Stronghold's arena and portals, anything not listed here is vanilla, terrain generation included. [The design map](../design-map.md#the-nether) has what's agreed but not built.

Background: [vanilla's reasons to go and Nether mods](../research/nether-overhauls.md).

## Blue Ice waters farmland

Water can't be placed in the Nether, so vanilla farmland there stays dry and crops grow slowly.

- **Blue Ice within 2 blocks waters farmland,** sideways or diagonally, level with it or one block above. Water still reaches 4 blocks, at the same heights.
- **One block waters a 5x5,** itself in the middle, so 24 crops. Water does 80.
- **Only Blue Ice.** Ice and Packed Ice don't count.
- **It works in every dimension,** because a rule that only held in the Nether would be harder to learn.
- **Everything else is vanilla:** how fast farmland gets wet and dries out, how fast crops grow, and trampling. Sugar Cane still needs real water beside it.

**Code:** `FarmlandMixin`. It looks for Blue Ice only when vanilla found no water.
