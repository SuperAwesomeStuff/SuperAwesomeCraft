# Season 1 enchanting

Each item has a few slots, each enchantment takes one, and each has a fixed price in one material. Every price is in [recipes](recipes.md).

## The problem

The September 2026 server ran the Super Awesome Enchanting catalyst table: pick an enchantment, pay a catalyst per level. Netherite was unbreakable, and Villagers sold the catalysts.

1. **It ran out.** The fastest player had full Netherite with maxed enchantments in about 6 hours.
2. **Everyone ended up with the same gear.** With no limit, enchanting was a checklist.
3. **It could be bought.** The top trader made over 2,400 trades.
4. **It needs a new cost,** because XP is gone.

Randomness, convenience, shared progress and material sinks were not the problem, so the design doesn't try to solve them.

## What counts as fixed

- The fastest player takes at least **three times as long** to reach max Power gear (about 18 hours).
- Most players are **still spending materials on enchanting in their second week**.
- Players end up with **visibly different enchantments** on the same kind of item.

## No XP

XP, its bar and its orbs are gone, and nothing costs levels. Mobs still carry their hidden XP value, so Sculk Catalysts spread as in vanilla.

## The table

- **Recipe:** 1 Book, 2 Lapis Lazuli and 4 Amethyst Blocks in the vanilla shape, so enchanting starts in the iron age.
- **All enchanting happens here.** The item goes on the left and the enchantments are a list, each with its price and the level you have. Picking one moves its materials from your inventory into the three material slots, with what you're short of shown faded, and **Enchant** buys it. When Enchant is off, its tooltip says why. An enchantment is dimmed while the table has too few bookshelves for it.
- **Removing an enchantment** is the cross on its row, and asks for a second click.
- **Books can't go in the item slot,** and are never applied to gear at the anvil. The anvil renames, combines two enchanted books by vanilla's rules, and [moves enchantments](#moving-enchantments). All of that is free.

## Bookshelves

- **Power is 2 per bookshelf and never under 8,** counted as vanilla does, up to 15 bookshelves.
- **Each level needs power of at least its vanilla minimum cost,** whether materials or a book pay for it. Efficiency I, II and III need 0, 6 and 11 bookshelves, and Silk Touch 8. Level I of Sharpness, Protection and Power needs none.
- **All 15** are needed for anything that costs more than 30, and for enchantments a vanilla table never gives, such as Frost Walker and Swift Sneak.
- **This mod's enchantments** have their own costs: 5 bookshelves for Excavating, Felling, Smelting, Magnetism, Harvesting, Step Assist and Grapple I, 10 for Reach II and Grapple II, 15 for Beheading III and Rebounding III.
- **A book needs the bookshelves for the level it gives,** not for the levels in between. Removals and slot upgrades need none.

### Blazing Bookshelves

A bookshelf that lets the table make levels IV and V. Whoever brings the Blaze Rods home does it for everyone at that table.

- **Recipe:** a bookshelf in the middle, 4 Blaze Rods on the sides and 4 Crimson Planks in the corners.
- **Level IV needs 5 round the table, and level V needs 10.** Efficiency needs none, because mining speed is Convenience.
- **Each one is also an ordinary bookshelf,** so a table can use only Blazing ones.
- **Books need them too,** so apart from Efficiency, nobody can buy or combine their way to level IV before someone has been to the Nether.
- **It drops itself when broken,** so a table can move. It doesn't burn, and it glows as much as a Magma Block.

## Slots

- **Every enchantment uses one slot, at any level.**
- **The material sets the slots:**

  | Material | Slots |
  | --- | --- |
  | Wood, stone, leather | 1 |
  | Copper, iron, chainmail, bow, crossbow, shield, fishing rod, turtle shell | 2 |
  | Diamond, trident, mace | 3 |
  | Gold, Netherite | 4 |

- **Three slot upgrades add one slot each,** once per item, from the Overworld, the Nether and the End. A gold or Netherite item can reach 7.
- **Removing an enchantment** at the table or a grindstone frees its slot and loses the materials.
- **Smithing to Netherite** keeps the enchantments.

A diamond pickaxe fits Efficiency, Unbreaking and one of Silk Touch, Fortune or Excavating. Builder comfort fits on a diamond tool, and the third slot is the real choice.

**Damage enchantments mix on one weapon, and Protections on one armour piece,** because each already costs a slot. Vanilla's 80% cap on enchantment protection still applies. Only effects that contradict stay exclusive: Silk Touch with Fortune or Smelting, Fire Aspect with Frost Aspect, Riptide with Loyalty or Channeling, Depth Strider with Frost Walker, Multishot with Piercing.

## Why the prices look like this

- **One material each, dearer every level.** Low levels are cheap to try, and a farm doesn't make high levels free.
- **Levels IV and V need [Blazing Bookshelves](#blazing-bookshelves),** so top Power waits until someone has been to the Nether. 10 take 40 Blaze Rods, once per table.
- **The last slot upgrade needs Shulker Shells,** so maxed gear needs the End.
- **Fortune and Looting stop at III,** so they stay Overworld and nobody rushes a blaze spawner for them.
- **Materials share themes:** redstone is speed, lapis is luck, slime is push, blaze rods are fire. No material repeats on one item's list where that can be avoided.
- **Instant-mining stone needs Efficiency V on diamond plus Haste II.** That gives a mining speed of about 48 against the 45 stone needs, so it lands on the group's beacon. Deepslate needs 90, which takes Haste IX. Gold mines faster, so it needs only Haste I for stone and Haste VII for deepslate.
- **Villagers may sell the bulk materials,** Amethyst Shards included, but nothing on the [never-sold list](../villages/README.md#trades). Slots and Era materials protect the climb, not every ingredient.

## Durability

- **Gear never breaks.** At 0 it stops working until it's repaired, with vanilla's break sound, a red wash and a full red bar.
- **Repair in the crafting grid:** the item plus its own material, free. A full repair takes as much of the material as the recipe did: 3 Diamonds for a pickaxe, 8 for a chestplate. Each piece gives back an equal share.
- **Netherite repairs with Diamonds,** as many as the diamond item it's made from. The ingot doesn't count.
- **Gear vanilla can't repair:** bows, crossbows and fishing rods use String, tridents Prismarine Shards, shields, shears and flint and steel Iron Ingots, and brushes Copper Ingots. Elytra use Phantom Membrane, which can be crafted from Leather and Chorus Fruit. Tooltips say what repairs an item.
- **A plain spare of the same tool** also repairs it. The enchantments and slot upgrades stay, and vanilla's 5% bonus applies. Two enchanted tools don't combine.
- **Durability comes from the recipe too.** Each material is worth a fixed amount per piece, and a tool, weapon or armour piece has that much for every piece in its recipe. So a diamond pickaxe has 3 × 781.
- **Unbreaking** uses a slot, and Mending is gone.

| Material | Per piece in tools | Per piece in armour |
| --- | --- | --- |
| Wood | 30 | |
| Leather | | 11 |
| Stone | 66 | |
| Copper | 95 | 25 |
| Chainmail | | 34 |
| Iron | 125 | 34 |
| Gold | 16 | 16 |
| Diamond | 781 | 76 |
| Netherite | 1,016 | 85 |

- **The values are vanilla's average.** A material's six tools take 12 pieces together and an armour set takes 24, so each value is vanilla's total over those, rounded. Tools and armour are separate because vanilla's armour has about a tenth of the durability per Diamond.
- **What that changes from vanilla:** pickaxes and axes last 50% longer, and shovels and spears half as long. Swords and hoes are the same. Helmets, chestplates and leggings last a little longer, and boots about 30% less.
- **Everything else keeps vanilla's durability,** and only its repairs follow the recipe: 3 String for a bow, 1 Iron Ingot for a shield. Tridents and Elytra have no recipe, so they take 2.

**Code:** `durability/`. `RecipeDurability` has the numbers, and a test checks its piece counts against the loaded recipes.

## New enchantments

A new enchantment must do something no existing one does. If it does the same thing as a vanilla one, it uses that name and goes on more items. More candidates are in the [research](../../research/enchantment-candidates.md).

| Enchantment | Items | Max | What it does |
| --- | --- | --- | --- |
| **Excavating** | Pick, shovel | I | Digs 3×3 on blocks the tool is good at. Digging is slower unless the block would be mined instantly |
| **Felling** | Axe | I | Cuts a whole tree. The logs must touch natural leaves or a Nether fungus's wart blocks, so log buildings are safe |
| **Harvesting** | Hoe | I | Mines and tills 3×3. Right-clicking a ripe crop harvests and replants every ripe crop in the 3×3 |
| **Reach** | Chestplate | II | +1 block per level for breaking and placing. Never for hitting mobs |
| **Magnetism** | Any tool or weapon | I | Drops from your own mining and melee kills go into your inventory |
| **Smelting** | Pick, shovel, axe | I | Mined blocks drop their smelted form, with no bonus drops |
| **Step Assist** | Boots | I | Step up full blocks |
| **Grapple** | Fishing rod | II | The hook sticks to blocks and the player climbs or swings on the line. Casts 8 blocks further per level ([how it works](../getting-around/README.md#grapple)) |
| **Beheading** | Sword, axe | III | 10% per level for a kill to drop the mob's head ([mob heads](../../research/more-mob-heads.md)) |
| **Bane of Illagers** | Melee weapons | V | Extra damage to illagers |
| **Frost Aspect** | Melee weapons | II | 26.4's Freezing effect for 4 seconds a level. After 7 seconds the target takes damage, five times as much for Blazes, Magma Cubes and Striders |
| **Rebounding** | Chestplate | III | Knocks melee attackers away |
| **Bulwark** | Shield | II | 50% less knockback per level while held, raised or not. Blocking a melee hit has a 15% chance per level to disarm the attacker for 5 seconds: a mob's hits do nothing, and a player's weapon goes on cooldown and its attacks do nothing. The cooldown covers every item of that type, but switching to a different weapon gets around it. Bare hands can't be disarmed |

- Crouch to use Excavating, Felling or Harvesting on a single block. Every block they break costs durability.
- **Breach** also goes on swords, axes and spears.
- **Left out on purpose:** Icy Thorns (too close to Thorns), Air Affinity (no useful way to fly and mine), and bonus ore, extra fishing loot, a second Looting and raw max health (all too strong).

## Found books and random gear

- **A found book raises an enchantment to the book's level.** Put it in a material slot. The enchantment comes off the book. It still needs a slot and the [bookshelves](#bookshelves) for that level, but no materials.
- **Loot, fishing and mob gear cap every enchantment at level III,** so found gear is an early boost. Two books of level III make a level IV at the anvil, and four make a level V. They save the materials, but the table still needs its [Blazing Bookshelves](#blazing-bookshelves).
- **Librarians sell Convenience books only.**
- **Curses** come only from loot, don't use a slot, and can be removed at the table for a price.

## Moving enchantments

Without this, enchanting iron gear would be wasted the moment you find diamonds.

- **At the anvil,** an unenchanted item on the left takes everything from an enchanted one of the same kind on the right, in any material. Curses and slot upgrades move too. It's free, and the old item is used up.
- **They have to fit.** If the new item has too few slots, the anvil gives nothing and says how many it needs.

## Playtest measures

`tools/playtest/events.py` works these out. "Max Power gear" means an item with every slot used and every enchantment at its top level.

1. **Pace:** hours to max Power gear for the fastest player, and how many reach it.
2. **Spending:** materials per player per week on enchanting, repairs and slot upgrades.
3. **Variety:** how much enchantments differ between players on the same kind of item. Watch that general Protection still gets used, and that Sharpness with Breach isn't the only sword.
4. **Usage:** which enchantments get picked, how often they're moved, and how early players start.
5. **Repairs:** how often gear hits 0, and whether repairing feels like a chore.
6. **Retention:** players still enchanting in week two.

## Open questions

- Are 16 and 4 per level the right amounts, and are Diamonds alone the right price for repairing Netherite?
- A full repair of diamond armour costs 24 Diamonds. Is that too much at 76 per piece? At 110 no piece would last less than in vanilla.
- Does a shovel with half of vanilla's durability hurt builders?
- Is 96 Lapis enough of a brake on Fortune III and Looting III, which multiply income?
- Are three damage enchantments, or every Protection, too strong together?
- Do Blazing Bookshelves leave enough reason to go on hunting Blazes, and do players share a table or each build their own?
- Free moves mean early spending is never lost, so max gear costs less in total. Does the pace goal survive that?

## Code

- `enchanting/EnchantRules` has the rules, and `EnchantingRecipes` the default prices. The live ones are in `enchanting.json`, which the server sends to clients.
- `enchanting/BlazingBookshelf` is the block. `blazing_bookshelves` in `enchanting.json` sets how many each level needs. `tools/enchanting/blazing_bookshelf.py` draws its texture.
- Slot counts are the item tags `superawesomecraft:enchant_slots/1` to `4`.
- Leaving an enchantment out of the settings file means the table can't make it.
