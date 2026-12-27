# Season 1: the Nether

What the dimension itself offers, besides [the Nether Stronghold](nether-stronghold.md). Anything not listed is vanilla. What's agreed but not built is in [the design map](../design-map.md#the-nether).

## Blue Ice waters farmland

Water can't be placed in the Nether, so vanilla farmland there stays dry and crops grow slowly.

- **Blue Ice within 2 blocks waters farmland,** sideways or diagonally, level with it or one block above. Water still reaches 4 blocks, at the same heights.
- **One block waters a 5x5,** itself in the middle, so 24 crops. Water does 80.
- **Only Blue Ice.** Ice and Packed Ice don't count.
- **It works in every dimension,** because a rule that only held in the Nether would be harder to learn.
- **Everything else is vanilla:** how fast farmland gets wet and dries out, how fast crops grow, and trampling. Sugar Cane still needs real water beside it.

**Code:** `FarmlandMixin`. It looks for Blue Ice only when vanilla found no water.
