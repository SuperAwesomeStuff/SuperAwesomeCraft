# Season 1 getting around

**Status: Decided.** Agreed in December 2026 for the [playtest wishlist](../playtest-wishlist.md#getting-around) (issue #14). It covers horses and minecarts, plus the Armored Elytra and the locator bar's faces (both 0.5.2). The glider, the travel cart and the gold rail were dropped. A Grapple enchantment for fishing rods was built and tried in four versions (0.4.0 to 0.4.3), then dropped in 0.4.4; what we tried is logged under [Grapple (dropped)](#grapple-dropped). Feeding golden food to train a horse waits for the playtest (see [Not now](#not-now)). The numbers are a first pass.

**Built (mod 0.4.0):**

- **Horses:** the floor (7.55 blocks a second, a 3.1-block jump) under the vanilla ceiling; wild horses squeezed above it; donkeys and mules start at it; mounts saved before the change are lifted to it when they load; carrots and apples breed tamed adults; foals spread 25% of the range; the top speed above the bar while riding; ridden mounts and their riders' cameras pass through leaves.
- **Minecarts:** copper powered rails; every vanilla cart on the experimental physics, chosen per cart on both sides (the world's feature flag stays off); five copper classic carts with their own items, recipes, dispenser behaviour and copper texture; `minecarts.json` with `max_speed` 1000. On track powered all the way, a normal cart reached 73 blocks a second in testing; a classic cart held 8.
- **Grapple:** built in 0.4.0 to 0.4.3, removed in 0.4.4. See [Grapple (dropped)](#grapple-dropped).
- **Code:** `com.superawesomestuff.craft.mount`, `cart` and their mixins. **Tests:** `MountTests` and `CartTests` (game tests); `MountClientTest` (rides through a leaf wall and reads the speed), `CartClientTest` (rides both carts down a powered track), in singleplayer and on a dedicated server.

Background: [horses and mounts](../../research/horses-and-mounts.md), [minecarts and rails](../../research/minecarts-and-rails.md), [gliders and grapples](../../research/gliders-and-grapples.md).

## The problem

- **Almost nobody used a travel tool in the September 2026 playtest.** Across seven players: about 130 km walked and 82 km sprinted, 13 km by boat, 3.5 km on a horse (nearly all of it one player), and nothing at all by minecart or Elytra.
- **Horses aren't worth the trouble.** A wild horse can be slower than sprinting, and a good one is rare: only 3.6% of wild horses reach 80% of the speed range. Speed can't be seen, so breeding for it is guesswork. Ridden horses get stuck in leaves and on tree tops.
- **Minecarts are slow.** Vanilla carts top out at 8 blocks a second, the same as a middling horse, and powered rails cost a gold ingot each. The group's own worlds turned on the experimental minecart rework with its speed limit at 1000.

## What counts as fixed

Written before the playtest so it can fail:

- **Players ride.** Horse and minecart distance together reach at least a quarter of walking and sprinting distance (vanilla stats `horse_one_cm`, `minecart_one_cm`, `walk_one_cm`, `sprint_one_cm`).
- **Most players own a horse.** At least half the players ride one for more than 2 km.
- **Someone builds a rail line** of at least 200 rails between two places people go.

## How it works

### Horses, donkeys and mules

- **Higher floor, same ceiling.** The lowest any horse, donkey or mule can be is **7.55 blocks a second** (faster than sprinting at 5.6) and a **3.1-block jump**. The ceiling stays vanilla: 14.6 blocks a second and a 5.9-block jump. Health keeps its vanilla range (15–30).
- **Wild horses** roll the vanilla way, squeezed into the new range, so the average wild horse is about 11 blocks a second with a 4.4-block jump.
- **Donkeys and mules start at the floor:** 7.55 blocks a second and a 3.1-block jump (vanilla donkeys jump about 1.6 blocks). They have the same ceiling as horses, so breeding can raise them all the way to the top. They start worse than horses, not capped lower.
- **Breeding:**
  - **Plain carrots and apples work**, as well as golden carrots and golden apples.
  - **Foals take after the better parent** (0.9.0): a foal's stats centre on its better parent, give or take 15% of the range (most land near the middle), so about half of all foals beat the best parent and breeding climbs steadily to the top. Vanilla centres on the parents' average. From 0.4.0 to 0.8.0 the mod kept the average and widened the spread to 25%; in the playtest most foals came out worse than the good parent, and going from 12.5 to 14 blocks a second took many tries with only 2 foals better than their parents.
  - The 5-minute wait between breedings and the 20-minute growing up (or hay bales) are unchanged.
- **Seeing speed:** while you ride, the number above the bar (where vanilla shows your XP level, which this mod has no use for) shows the horse's **top speed in blocks a second**, for example `11.8`. The jump bar works as normal.
- **Leaves:** a mount a player is riding passes through leaves. Everything else, including the same horse when nobody's riding it, still collides with them. Based on Leaf Me Alone (MIT).
- **A saddled horse stays put** (0.9.0): a saddled horse, donkey or mule nobody is riding doesn't wander off or bolt when hurt, so you can hop off to explore. It can still be pushed, led on a lead and tempted with food. Take the saddle off and it roams again (a stable or pen still looks alive). In the playtest, a horse left for a few seconds walked so far it had to be fenced in every time.
- **Unchanged:** taming, armour, which mounts carry chests, step height, the camel, the llama, the happy ghast and the nautilus.

### Minecarts

- **Powered rails are made from copper:** 6 copper ingots, a stick and a redstone dust make 6, the same shape as vanilla's gold recipe. The block itself is unchanged.
- **Every normal minecart uses the experimental minecart physics**: it holds the track at speed, takes corners and slopes smoothly and keeps momentum. This includes chest, hopper, furnace, TNT and command block minecarts, and carts already in the world or in mineshafts. The speed limit is a setting that starts at **1000**, the same as the group's experimental worlds, so in practice the track decides how fast a cart goes.
- **Classic minecarts keep vanilla's old physics** for technical builds. A **classic minecart** is crafted like a minecart but with **5 copper ingots** instead of iron. Combining it with a chest, hopper, furnace or TNT makes the classic version of that cart. Classic carts behave exactly like vanilla carts do today (8 blocks a second, snapping, stacking, dispenser behaviour), and look like a minecart with a copper tint.
- **Breaking a cart** drops the matching item, so a classic cart stays classic.

## Who it serves

- **Everyone.** A wild horse is always worth riding, and cheap copper rails make a line between homes realistic early. This is the vision's "travel tools that keep distant homes connected to the group" ([vision.md](../../vision.md)).
- **Builders and technical players.** A rail line is something one player builds and everyone uses. Classic carts keep every vanilla contraption working.
- **Breeders.** A visible speed number and cheap food turn breeding into a quick, readable project with a top horse at the end.

## Design lens

- **MDA:** ride or roll instead of walking, breed a faster horse. The feelings are **freedom** (going where you want quickly) and **pride** (a horse or a rail line you made yourself).
- **Lodestar:** rail lines and good horses are things one player makes that others use ("Progress is shared by building and giving"). Everything here is Convenience, so it's cheap ("Convenience is cheap, Power is earned").
- **Borrowed:** the minecart rework works in vanilla's experiment because carts finally stay on fast track. The group already chose it in their own worlds. Leaf Me Alone works because riding through a forest is the main time a horse gets stuck. All of that holds on a small friends server.
- **Economy:** copper rails move rails from a gold sink to a copper sink, which is roughly ten times easier to get. Carrots and apples for breeding are farmed goods with no other big sink. Nothing here makes or drains Emeralds.
- **Snowball:** faster travel helps whoever has it reach new places sooner. The floor mostly helps players who are behind: their first wild horse is already decent.
- **Optimise the fun out:** the efficient route is to breed one top horse and build rails between homes. Both are what we want players to do. The risk is a rail line nobody shares. Lines are visible in the world, so the playtest will show it.
- **Presence:** small, cheap changes that touch every trip.
- **Skill floor and ceiling:** the floor rises (any horse beats walking, and rails are cheap). Breeding to the top is the optional depth.
- **Hypothesis:** see [What counts as fixed](#what-counts-as-fixed).
- **Degenerate strategies to watch:**
  - **Very fast carts** loading chunks faster than the server can generate them. A fully powered line reaches about 73 blocks a second, more than twice an Elytra. Watch server lag on long new-physics lines. The speed limit is a setting.
  - **Classic carts mixed up with normal ones.** The copper tint and the item name tell them apart.

## Building it

1. **Horses:** the leaf pass-through, the new floor and wild rolls, donkey and mule stats, breeding food and spread, and the speed number.
2. **Minecarts:** the copper powered rail recipe, new physics for normal carts on server and client, classic minecarts with their items, recipes and dispenser behaviour, and the speed setting.

Tests: game tests for the stats, breeding, recipes, and cart physics choice; client game tests that ride a horse through a forest, read the speed number and ride both kinds of cart on a test track.

## Settings

`config/superawesomecraft/minecarts.json`: `max_speed` (1000), the top speed of normal carts in blocks a second. The horse changes and the cart physics have no switches: the client has to agree with the server on both, and a server setting the client can't see would make mounts and carts stutter.

## Playtest log

- `mount_bred`: a player breeds a horse, donkey or mule, with the foal's and parents' speed, jump and health, so the playtest can see whether breeding climbs toward the top.
- `ride_seconds_horse`, `ride_seconds_minecart`, `ride_seconds_boat`, `ride_seconds_other`: counters for time spent riding (added in 0.5.1).

The vanilla distance stats (`horse_one_cm`, `minecart_one_cm`) cover distance. `tools/playtest/events.py` summarises all of it. Fields are listed in [tools/playtest](../../../tools/playtest/README.md).

## Armored Elytra

Decided December 2026 (0.5.2). Without it nobody wears a chestplate late game, because the wings matter more; the group usually adds the Vanilla Tweaks armored elytra data pack for this. Ours follows the [Armored Elytra mod](https://github.com/DorkixAzIgazi/armored-elytra) (MIT) for how it looks and feels, and fits our durability and enchanting rules. Background: [armored elytra research](../../research/armored-elytra.md).

- **Combine at the anvil:** an Elytra and any chestplate, in either slot. Free, like everything at our anvil. The result is an **Armored Elytra**: it glides, and gives the chestplate's armour, toughness, knockback resistance and enchantments.
- **Split at the grindstone:** put it in alone and the result is the chestplate; taking it leaves the plain Elytra behind. Both come back exactly as they are now, with their own wear and enchantments.
- **Each half keeps its own wear.** Hits wear the chestplate (with its own Unbreaking), flying wears the wings. A broken half stops on its own: broken wings don't glide but the armour still works, and a broken chestplate gives no armour or enchantments but the wings still fly. The durability bar shows the more worn half, and the tooltip shows both.
- **Each half repairs with its own material** in the crafting grid: Phantom Membrane for the wings, the chestplate's material for the chestplate (Diamonds for Netherite).
- **Enchantments stay with their half,** and both work while worn (the higher level where both have one). It can't be enchanted while combined: split it, change either piece, and combine again. The chestplate keeps its slots and slot upgrades.
- **Looks:** worn, the chestplate shows on the body and the wings behind; the icon is the chestplate in front of the wings.
- A Netherite chestplate makes it fireproof, and a gold one keeps Piglins calm.
- **Phantom Membrane** is the Elytra's repair material again, and can be crafted from Leather and Chorus Fruit, since Phantoms are usually turned off.
- **Code:** `com.superawesomestuff.craft.elytra.ArmoredElytra` (the chestplate rides in the `superawesomecraft:armored_elytra` component; the Elytra's enchantments, armour and fire resistance are worked out from both halves), `ArmoredElytra*` mixins, `GrindstoneAccessor`, and on the client `ArmoredElytraIconMixin`, `ArmoredElytraModelMixin`, `ArmoredElytraWingsMixin`, `ArmoredElytraTooltip`. **Tests:** `ArmoredElytraTests` (anvil in either order, armour when worn, wear by half, a broken half, repairs by half, no enchanting, the grindstone split, fire resistance and Piglins, the membrane recipe) and `ArmoredElytraClientTest` (screenshots of the worn model and the icon). **Playtest log:** `elytra_armored` and `elytra_split`, and `repair` events carry `chestplate` when the chestplate half was repaired.

## Small changes

- **The locator bar shows faces** (0.5.2): each player's waypoint on the locator bar is drawn as their face (with hat layer) inside a 1-pixel border in the colour vanilla would have used for the dot. Waypoints that aren't known players keep the vanilla dot. **Code:** `LocatorBarHeadsMixin` (client). **Test:** `LocatorBarClientTest` (a second player joins; the client tracks their waypoint and the screenshot shows the face).

## Not now

- **Golden food trains a horse** (an Idea for if horses still go unused): glistering melon, golden carrots and golden apples raise a horse's stats a little each, up to a cap, and foals don't inherit the training. Parked December 2026.
- **Grapple** on fishing rods. Dropped in 0.4.4 after four tries; see below.
- **The glider** between horse and Elytra. Dropped for now. The research holds the options.
- **The travel cart and gold rail.** Replaced by giving normal carts the new physics.
- **Chests on horses and armour on donkeys**, from the earlier vision. Dropped: horses change as little as possible.
- **A faster happy ghast.** Not asked for.

## Grapple (dropped)

A Grapple enchantment on fishing rods (levels I and II, Slime Balls at the table, Librarians at level 2) was built and playtested by the designer from 0.4.0 to 0.4.3, then taken out in 0.4.4. Every version was fun, and every version made vertical travel trivial. The aim was a way to get up steep slopes and hang from a cave ceiling to mine ore, not a travel tool.

| Version | How it worked | What happened |
| --- | --- | --- |
| 0.4.0 | The hook flew fast and straight and stuck to the first block it hit; using the rod again threw you to it in one burst. | Far too strong: a free launch anywhere in sight. Fun. |
| 0.4.1 | A rope instead of a burst: you swing from the stuck hook like a pendulum, hold use to winch in slowly, sneak to let rope out, jump to let go (your swing carries you). No fall damage while it holds. | The fast, straight hook grabbed anything, and swinging off the Nether's ceiling played like an Elytra. The most fun version. |
| 0.4.2 | The same rope, but cast exactly like a normal fishing rod (same speed and arc), the stuck hook pinned still on both sides, and a jump while hanging near the hook hops you over the edge (not on the ground). | Fine in the Overworld. In the Nether you could still get up to the roof and swing anywhere. |
| 0.4.3 | Only casts with your feet on something (ground, ladder or vine, water), so one swing at a time. | Still trivialised most vertical movement. Dropped. |

What we learned:

- **Any hook that holds you makes height free.** Short range, slow winch and normal casts didn't help, because the hard part of climbing is getting the first hold, and a rod gives you that from the ground.
- **The Nether roof is the worst case.** A ceiling over everything turns any swinging rope into flight.
- **How it was built**, for a future try: the server sticks the hook and syncs its position; the rider's client runs the rope (pendulum, winch, slack) in a `LocalPlayer.aiStep` mixin because the client moves its own player; a serverbound packet lets go on jump so a quick tap isn't missed; the server resets fall distance and the floating-kick counter while the hook holds. The code is in git history up to the 0.4.3 tag (`enchanting/Grapple*`, `GrappleHookMixin`, `GrappleRodMixin`, `GrappleRopeClient`, `GrappleClientTest`).
- **Old rods:** the enchantment's definition stays, named "Grapple (removed)" and doing nothing, so rods enchanted during 0.4.x still load. It can't be gained any more.

Ideas for a comeback are in the [design map](../../design-map.md): a grapple for arenas or minigames where free movement is the point, or a placed rope ladder for climbing that costs blocks.
