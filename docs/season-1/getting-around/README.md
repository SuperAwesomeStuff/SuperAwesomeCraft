# Season 1 getting around

**Status: Decided.** Agreed in December 2026 for the [playtest wishlist](../playtest-wishlist.md#getting-around) (issue #14). It covers horses, minecarts and a Grapple enchantment for fishing rods. The glider, the travel cart and the gold rail were dropped. Feeding golden food to train a horse waits for the playtest (see [Not now](#not-now)). The numbers are a first pass.

**Built (mod 0.4.0):**

- **Horses:** the floor (7.55 blocks a second, a 3.1-block jump) under the vanilla ceiling; wild horses squeezed above it; donkeys and mules start at it; mounts saved before the change are lifted to it when they load; carrots and apples breed tamed adults; foals spread 25% of the range; the top speed above the bar while riding; ridden mounts and their riders' cameras pass through leaves.
- **Minecarts:** copper powered rails; every vanilla cart on the experimental physics, chosen per cart on both sides (the world's feature flag stays off); five copper classic carts with their own items, recipes, dispenser behaviour and copper texture; `minecarts.json` with `max_speed` 1000. On track powered all the way, a normal cart reached 73 blocks a second in testing; a classic cart held 8.
- **Grapple:** levels I and II, Slime Balls at the table, sold by Librarians at level 2. **0.4.3:** a Grapple rod only casts with footing (on the ground, climbing, in water, or flying in creative). **0.4.2:** the cast is a vanilla rod's; the hook sticks where it first touches, and the spot is synced so both sides pin it there with no bobber physics (no wobble); a jump while hanging near the hook hops over the edge (the client holds the push toward the hook until the feet clear the edge, since pressing against the wall cancels it). **0.4.1** made it a rope: the server sticks the hook and syncs that it holds, drops it on a jump (sent by the client so a quick tap is never missed) and keeps the rider from fall damage and the floating kick; the rider's client runs the pendulum, winch and slack, since the client moves its own player. Water turns it back into a normal bobber.
- **Code:** `com.superawesomestuff.craft.mount`, `cart`, `enchanting.Grapple` and their mixins. **Tests:** `MountTests`, `CartTests` and the enchanting tests (game tests); `MountClientTest` (rides through a leaf wall and reads the speed), `CartClientTest` (rides both carts down a powered track) and `GrappleClientTest` (casts a normal rod's distance at a 4-block wall, checks the hook holds still, winches up, hangs past the server's floating limit, hops over the edge onto the top, checks a jump on the ground only lets go, swings under a low roof past the hook, checks the rod won't cast in mid-air but does again after landing, then fishes in a pond), in singleplayer and on a dedicated server.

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
- **Grapple gets used.** At least two players put it on a fishing rod and hook more than 50 times.

## How it works

### Horses, donkeys and mules

- **Higher floor, same ceiling.** The lowest any horse, donkey or mule can be is **7.55 blocks a second** (faster than sprinting at 5.6) and a **3.1-block jump**. The ceiling stays vanilla: 14.6 blocks a second and a 5.9-block jump. Health keeps its vanilla range (15–30).
- **Wild horses** roll the vanilla way, squeezed into the new range, so the average wild horse is about 11 blocks a second with a 4.4-block jump.
- **Donkeys and mules start at the floor:** 7.55 blocks a second and a 3.1-block jump (vanilla donkeys jump about 1.6 blocks). They have the same ceiling as horses, so breeding can raise them all the way to the top. They start worse than horses, not capped lower.
- **Breeding:**
  - **Plain carrots and apples work**, as well as golden carrots and golden apples.
  - **Foals vary more:** a foal's random spread is 25% of the range, up from vanilla's 15%, so good foals come sooner. Bad foals still happen, so choosing which to keep still matters.
  - The 5-minute wait between breedings and the 20-minute growing up (or hay bales) are unchanged.
- **Seeing speed:** while you ride, the number above the bar (where vanilla shows your XP level, which this mod has no use for) shows the horse's **top speed in blocks a second**, for example `11.8`. The jump bar works as normal.
- **Leaves:** a mount a player is riding passes through leaves. Everything else, including the same horse when nobody's riding it, still collides with them. Based on Leaf Me Alone (MIT).
- **Unchanged:** taming, saddles, armour, which mounts carry chests, step height, the camel, the llama, the happy ghast and the nautilus.

### Minecarts

- **Powered rails are made from copper:** 6 copper ingots, a stick and a redstone dust make 6, the same shape as vanilla's gold recipe. The block itself is unchanged.
- **Every normal minecart uses the experimental minecart physics**: it holds the track at speed, takes corners and slopes smoothly and keeps momentum. This includes chest, hopper, furnace, TNT and command block minecarts, and carts already in the world or in mineshafts. The speed limit is a setting that starts at **1000**, the same as the group's experimental worlds, so in practice the track decides how fast a cart goes.
- **Classic minecarts keep vanilla's old physics** for technical builds. A **classic minecart** is crafted like a minecart but with **5 copper ingots** instead of iron. Combining it with a chest, hopper, furnace or TNT makes the classic version of that cart. Classic carts behave exactly like vanilla carts do today (8 blocks a second, snapping, stacking, dispenser behaviour), and look like a minecart with a copper tint.
- **Breaking a cart** drops the matching item, so a classic cart stays classic.

### Grapple (fishing rod enchantment)

A new enchantment, added to [Season 1 enchanting](../enchanting/README.md#new-enchantments) under its usual rules (one slot, one material).

A **rope with a winch**, for climbing cliffs, caves and swinging under roofs (the Nether's ceiling especially), not for fast travel. Changed in 0.4.1: the first version (0.4.0) threw you to the hook in one burst, which played as far too strong. Changed again in 0.4.2: the 0.4.1 hook flew straight and fast, so it grabbed anything in sight, and swinging off the Nether's ceiling played like an Elytra. Changed again in 0.4.3: even with a normal cast, chaining hooks along the Nether's ceiling still made it travel, so a Grapple rod now only casts from solid footing.

- **It casts exactly like a normal fishing rod**: same speed, same arc, same short reach. The hook sticks to the first block it touches (top, side or underside), and holds still there. The rope is as long as you are far from it. A missed cast that lands on the floor sticks there too: jump or switch items to drop it.
- **It only casts from solid footing:** standing on the ground, on a ladder or vine, or in water. Not while hanging or falling. One swing, then you land before the next cast, so it can't carry you along a ceiling.
- **The rope holds you** at that length like a pendulum: you swing, and the movement keys pump the swing. On the ground it works like a leash.
- **Hold use to winch in** slowly: 4 blocks a second at level I, 6 at level II. **Hold sneak to let rope out**, to lower yourself down.
- **Jump to let go.** Your swing carries you, so a well-timed release flings you forward. **Hanging within about 2.5 blocks of the hook, the jump is a hop** just high enough to clear the top of the block the hook is in, and it puts you on top. Standing on the ground, a jump only lets go.
- **While the rope holds, you take no fall damage.** Let go high up and you fall as normal.
- **In water it fishes as normal**, so it doesn't rule out Lure or Luck of the Sea.
- **Levels:** I lets the rope out to 24 blocks and winches at 4 blocks a second; II lets it out to 40 and winches at 6. The cast is the same at both.
- **Group:** Convenience. **Material:** Slime Balls.
- Each time the hook sticks costs 1 durability.

## Who it serves

- **Everyone.** A wild horse is always worth riding, and cheap copper rails make a line between homes realistic early. This is the vision's "travel tools that keep distant homes connected to the group" ([vision.md](../../vision.md)).
- **Builders and technical players.** A rail line is something one player builds and everyone uses. Classic carts keep every vanilla contraption working.
- **Breeders.** A visible speed number and cheap food turn breeding into a quick, readable project with a top horse at the end.
- **Explorers and fighters.** Grapple gets you up cliffs, out of ravines and across gaps without a pillar of dirt.

## Design lens

- **MDA:** ride or roll instead of walking, breed a faster horse, swing up a cliff. The feelings are **freedom** (going where you want quickly) and **pride** (a horse or a rail line you made yourself).
- **Lodestar:** rail lines and good horses are things one player makes that others use ("Progress is shared by building and giving"). Everything here is Convenience, so it's cheap ("Convenience is cheap, Power is earned").
- **Borrowed:** the minecart rework works in vanilla's experiment because carts finally stay on fast track. The group already chose it in their own worlds. Leaf Me Alone works because riding through a forest is the main time a horse gets stuck. Enchancement's Grapple works because it's one quick, readable move. All of that holds on a small friends server.
- **Economy:** copper rails move rails from a gold sink to a copper sink, which is roughly ten times easier to get. Carrots and apples for breeding are farmed goods with no other big sink. Nothing here makes or drains Emeralds.
- **Snowball:** faster travel helps whoever has it reach new places sooner. The floor mostly helps players who are behind: their first wild horse is already decent.
- **Optimise the fun out:** the efficient route is to breed one top horse and build rails between homes. Both are what we want players to do. The risk is a rail line nobody shares. Lines are visible in the world, so the playtest will show it.
- **Presence:** small, cheap changes that touch every trip.
- **Skill floor and ceiling:** the floor rises (any horse beats walking, and rails are cheap). Breeding to the top and timing Grapple swings are the optional depth.
- **Hypothesis:** see [What counts as fixed](#what-counts-as-fixed).
- **Degenerate strategies to watch:**
  - **Very fast carts** loading chunks faster than the server can generate them. A fully powered line reaches about 73 blocks a second, more than twice an Elytra. Watch server lag on long new-physics lines. The speed limit is a setting.
  - **Grapple to skip structure puzzles or arenas.** Fine for now. A Stronghold design can block hooking onto its blocks if needed.
  - **Classic carts mixed up with normal ones.** The copper tint and the item name tell them apart.

## Building it

1. **Horses:** the leaf pass-through, the new floor and wild rolls, donkey and mule stats, breeding food and spread, and the speed number.
2. **Minecarts:** the copper powered rail recipe, new physics for normal carts on server and client, classic minecarts with their items, recipes and dispenser behaviour, and the speed setting.
3. **Grapple:** the enchantment, its table recipe and durability, the stuck bobber, the rope (swing, winch, slack, letting go), and the client feedback.

Tests: game tests for the stats, breeding, recipes, and cart physics choice; client game tests that ride a horse through a forest, read the speed number, ride both kinds of cart on a test track, and grapple up a cliff with real key presses.

## Settings

`config/superawesomecraft/minecarts.json`: `max_speed` (1000), the top speed of normal carts in blocks a second. The horse changes, the cart physics and Grapple have no switches: the client has to agree with the server on all three, and a server setting the client can't see would make mounts and carts stutter.

## Playtest log

- `grapple_hooks`: a counter per player (each time the hook sticks), in the usual snapshots.

The vanilla distance stats (`horse_one_cm`, `minecart_one_cm`) cover riding, and the existing `quest_contribution` and snapshot events cover breeding. Fields are listed in [tools/playtest](../../../tools/playtest/README.md).

## Not now

- **Golden food trains a horse** (an Idea for if horses still go unused): glistering melon, golden carrots and golden apples raise a horse's stats a little each, up to a cap, and foals don't inherit the training. Parked December 2026.
- **The glider** between horse and Elytra. Dropped for now. The research holds the options.
- **The travel cart and gold rail.** Replaced by giving normal carts the new physics.
- **Chests on horses and armour on donkeys**, from the earlier vision. Dropped: horses change as little as possible.
- **A faster happy ghast.** Not asked for.
