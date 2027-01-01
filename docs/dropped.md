# Dropped designs

What we tried or designed and rejected, and why. Check here before you propose something, and don't bring one of these back without new evidence. Full texts are in git: `git show c6ad0e2:<path>`.

## Progression and platform

- **Personal progression with catch-up easing** (November 2026). Clearing a Stronghold unlocked the next Era only for the player who cleared it. It stopped players from joining friends, and it needed a check on every gated thing. [World progression](design-map.md#eras-and-strongholds) replaced it. (`docs/adr/0002-personal-progression-with-catch-up-easing.md`)
- **Turning vanilla's Stronghold into the Nether Stronghold** (December 2026), with its portal room as the arena. The user chose to leave vanilla's Stronghold alone, so ours is a new structure.
- **Fighting for the Nether on the Overworld side** (December 2026), with the win lighting the portal. The [Nether Stronghold's](season-1/nether-stronghold.md) portal is already lit and the fight is on the other side, like the Dragon's.
- **Portal frames made from their destination's material** (December 2026). The lighter comes from the Nether instead, so portals stay ordinary obsidian.
- **Cheese-proof arenas** (December 2026): unbreakable or tool-gated dungeon walls, sealed doors, and blocking building or teleports. This is still Minecraft, and the Dragon fight has none of them.
- **An Eye of Nether made from Crying Obsidian** (December 2026), with a Spider Eye. Players would have to find a Ruined Portal first, and nobody should need one random structure to find another.
- **An Eye of Nether made from a Gold Ingot or a Spider Eye** (December 2026), with an Ender Pearl. A playtester didn't like the gold one, and the user didn't want Spider Eyes in it.
- **Piglins rushing the Nether Stronghold's portal** (December 2026), with the ones that got through coming back as zombies. They know the Overworld turns them, so they wouldn't go.
- **Letting others into a dimension as guests.** They would still meet "you can't do that yet" inside.
- **A datapack, or a server-only Polymer mod.** See [how we build it](vision.md#how-we-build-it). (`docs/adr/0001-fabric-client-and-server-mod.md`)

## Enchanting

Slots replaced four full designs. Their texts are in `docs/season-1/enchanting/retired/`.

- **Catalysts and Capacity.** Each item had a points budget, each level a fixed recipe, and found books unlocked higher levels. A fast player would finish their items and be done.
- **The Archive.** The whole server researched levels and base stats together. Gear-focused players would feel their effort diluted.
- **Runes.** Enchantments were items you kept and moved between sockets. The collection stops growing once everyone has their runes.
- **The library.** Books on Chiseled Bookshelves were never used up, and unlocked their enchantments for anyone at that table. It served shared progress, which enchanting doesn't have to drive, and did nothing about everyone ending up with the same gear.
- **Blaze Rods for each level IV and V** (December 2026), 4 a level. Every player paid them again for every item. [Blazing Bookshelves](season-1/enchanting/README.md#blazing-bookshelves) are paid for once, and everyone at the table benefits.
- **Books that skip the bookshelves** (December 2026). Eight of a Librarian's Feather Falling I books made level IV for 32 Emeralds, before anyone had been to the Nether.
- **Two kinds of slot,** for upgrades and abilities. One kind is simpler and forces the same choice.
- **Augments.** Parts slotted into gear for raw stats, after Ascendant Arcana's Relics. They played like a second enchanting system, and nobody could find the recipes without a viewer.
- **Mending and unbreakable gear.** Both cancel repairs. In September unbreakable gear also pulled builders into the Netherite grind.
- **Durability from the recipe.** Each material was worth a fixed amount per piece, so a pickaxe had three times a shovel's durability. Shovels lost half of vanilla's durability and boots almost a third, and worn gear in old worlds could turn up broken. Only the [repair cost](season-1/enchanting/README.md#durability) follows the recipe.

## Getting around

### Earlier Grapples

Four versions of [Grapple](season-1/getting-around/README.md#grapple) were playtested (0.4.0 to 0.4.3). All were fun, and all made climbing trivial.

| Version | How it worked | What happened |
| --- | --- | --- |
| 0.4.0 | The hook stuck to a block and threw you to it. | A free launch to anywhere in sight. |
| 0.4.1 | You hung from a rope, swung, and winched in slowly. | Swinging along the Nether's ceiling played like an Elytra. |
| 0.4.2 | The same rope with a normal rod's cast. | Fine in the Overworld, but it still reached the Nether roof. |
| 0.4.3 | You could cast only with your feet on something. | Most climbing was still trivial. |

The last two used vanilla's cast, which reaches about 12 blocks across but nearly 30 straight up. 0.4.3's rule only checked the player's feet when they cast. Today's Grapple flies a lower arc, and needs a landing between hooks. The old code is in git history up to 0.4.3.

### Other travel

- **The travel cart and gold rail.** Normal carts got the new physics instead.
- **Chests on horses and armour on donkeys.** Mounts change as little as possible.
- **Higher jumps and automatic step-up** for every player. Movement stays vanilla, and Step Assist is an enchantment.

## Villages

- **Building rules** (room, roof, light and floor-space checks). They push how people build, and about half of vanilla's own workplaces would fail a 12-tile rule. [Crowding](season-1/villages/README.md#crowding) replaced them.
- **Counting sleepers at midnight for crowding.** Skipped nights charged Villagers who hadn't reached bed yet. Beds are counted instead.
- **A minimum number of different jobs per level.** Growing Villages get there anyway.
- **Paying for level-ups in Emeralds or materials.** Handing piles of blocks to Villagers who never use them felt arbitrary. Quests are the cost.
- **A salary for standing.** Veterans would pull ahead on income. Standing gives discounts instead.
- **A Market tab or Market Villager** listing every trade. Separate professions keep each menu about one thing and make the Village a place to walk around.
- **A cap on menu length** (25 trades). Each stage needs room for what players want by then.
- **Kill quests near the Village.** Lit, guarded Villages hardly ever see mobs that close.
- **Gold tools and weapons as trades.** Nobody used them.

## Everything else

- **Three other arenas for the necromancer** (December 2026): a castle courtyard, terraces round a pit, and a roofless great hall. The user liked the Island best. Its bridges went too, because they made it easy to leave and looked cut off where they met the Nether.
- **The necromancer's bone spikes and blue skull** (December 2026). They were an Evoker's and a Wither's attacks. The hex and the beam are his own, and the hex does more to keep players moving.
- **Soul fire that stops the necromancer from raising the dead** (December 2026). Braziers big enough to notice got in the way and blocked stairs. Piglins also keep away from soul fire, so it worked against luring them somewhere and made the fight one mechanic too many.
- **A Nether Stronghold built round one great shaft** (December 2026). You could drop a water bucket at the top and be on the last floor in seconds.
- **Copper in the Nether Stronghold** (December 2026). It belongs to Trial Chambers.
- **Nether Strongholds laid out as rings or as one long line of halls** (December 2026). They felt like the Warren's hallways in a different order. Different hallways matter more than a different plan.
- **The Hollow, a second kind of Nether Stronghold** (December 2026). It was built from cobbled deepslate and spruce, with its portal in a keep on a lava lake and giant ribs on the surface. The Warren's blocks looked better, so it's the only fort now, and it took over the Hollow's hallways.
- **Dead ground round the Nether Stronghold's entrance** (December 2026). Gravel and tuff looked wrong on a place abandoned this long, so the grass stays.
- **Piglin camps, piglin villages and set calm areas in the Nether** (December 2026). The user isn't interested in them.
- **Ancient Debris in visible veins, with soft netherrack** (December 2026). It would have stopped strip-mining without slower digging, but TNT would no longer be a way to find debris. Netherrack as hard as stone does the job and keeps blasting worthwhile.
- **Big ore veins in the Nether** (December 2026). They had 8 to 110 blocks, with about one vein in a chunk. In a test world the user could hardly find any. With vanilla's sizes and more veins there's less ore, but it's found far more often.
- **A depth for each ore in the Nether** (December 2026). Players already think of the Nether as below the Overworld, so all of it counts as deep and the biome says which ore to look for. Layers like home's also put Coal and Copper on the ceiling, where walkers hardly ever saw them.
- **Every Nether ore vein on a surface near the ground** (December 2026). It was easy to reach, but the user wanted the Nether's ores to generate more like vanilla's. Only the extra veins of a biome's favourites do it now.
- **Shulker boxes before the End** (December 2026). Every Shulker drops two shells instead, and [crates](season-1/nether.md#crates) are a smaller box for the Nether.
- **Beacon payment items, and Water Breathing from beacons.**
- **Half-blocked melee hits and parries** (December 2026). Shields are vanilla again. A hit was blocked in full only just after the shield came up. Vanilla's 0.25-second raise delay and mobs that hit without a wind-up made the timing a guess, and a half-blocked hit played no hurt sound. Bulwark's disarm on every parry went with them, and it has its chance to disarm on a block again.
- **Shields that tire** (December 2026). An instant shield that bashed on left-click and ran down a meter, either with time held or with damage blocked. It was tried in a test world and wasn't liked.
