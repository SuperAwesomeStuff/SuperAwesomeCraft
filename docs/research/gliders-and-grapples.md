# Research: Gliders and Grapples

Background for the "movement step between horse and Elytra" in [vision.md](../vision.md), the open question of what the glider is and how you get it, and the Grapple (T13) and Double Jump (A8) rows in [enchantment candidates](enchantment-candidates.md). Gathered December 2026 from minecraft.wiki, the Modrinth pages and GitHub source of each mod, and the 26.3 game jar (Mojang mappings). The target is Java 26.3.

## Speeds to place a glider against

All in blocks per second on flat ground, from minecraft.wiki's Transportation page unless noted.

| Method | Blocks/s | Notes |
|---|---|---|
| Walking | 4.3 | |
| Sprinting | 5.6 | |
| Sprint-jumping | 7.1 | 9.7 under a 2-high ceiling, 16 under one on ice |
| Camel, sprinting | 8.0 | |
| Horse, average / best possible | 9.5 / 14.6 | Donkeys and mules share the 14.6 cap on Java |
| Boat on water | 8.0 | |
| Boat on ice or packed ice / blue ice | 40 / 72.7 | Needs a built road |
| Minecart on powered rail | 8.0 | 11.3 on diagonals; see [minecarts](minecarts-and-rails.md) |
| Nautilus, underwater | 6.5 | Dash of about 12 blocks every 2 s |
| Happy ghast, ridden | 3.6 | Flies; up to 4 riders |
| Creative flight / sprint-flight | 11 / 22 | For reference only |
| Elytra, gliding level (0° pitch) | 30 | About 3 blocks/s of sink, 10:1 glide ratio |
| Elytra, steady firework boost | 33.5 | Rockets cost no durability |
| Elytra, diving 52° / 90° | 67 / 78 | |
| Riptide III trident, one throw | 21 blocks | In rain or standing in water; 15 underwater |

- The gap is real: nothing between the 14.6 blocks/s best horse and the 30 blocks/s Elytra works off-road. Ice boats and the Travel cart are faster but need built routes.
- The happy ghast is vanilla's only early flight, and it's *slower than walking*. It's for building and sightseeing, not travel.

## Vanilla Elytra physics

- **How it starts.** Press jump in mid-air while wearing an item that can glide. Gliding stops on landing, in water, or when the item reaches 1 durability.
- **Numbers.** Best glide ratio about 10:1 at level pitch. Lowest sink about 1.5 blocks/s at 12–15° nose up, near the 7.2 blocks/s minimum speed. Range from height h is roughly h × 10.
- **Durability.** 432 points, 1 per second of gliding: 7 min 12 s, or about 29 min with Unbreaking III. Each phantom membrane repairs 25% in an anvil.
- **The code (26.3).** `LivingEntity.updateFallFlyingMovement` adds `getEffectiveGravity() × (−1 + cos²(pitch) × 0.75)` each tick, turns sink into forward speed using pitch, then multiplies by drag of 0.99 horizontally and 0.98 vertically. `getEffectiveGravity()` reads the **`minecraft:gravity` attribute** (default 0.08). With Slow Falling while falling, it is capped at 0.01.
- **Gravity scales speed, not glide ratio.** Every term except gravity is proportional to velocity, so steady speed and sink scale linearly with gravity while the ratio stays near 10:1. A small simulation of the bytecode's formula gives:
  - gravity 0.08 (vanilla): 30 blocks/s forward and 3.0 down at level pitch
  - gravity 0.04: 15 forward and 1.5 down
  - Slow Falling (0.01): 3.8 forward and 0.4 down
  - These are untested in game, but the vanilla line matches the wiki's 30 blocks/s and 10:1.
- **Rockets ignore gravity.** A firework pulls velocity toward 1.5 blocks/tick along your look direction, so any gliding player reaches about 33.5 blocks/s with rockets. `FireworkRocketItem.use` only checks `isFallFlying()`.

## The `minecraft:glider` data component

- **Present in 26.3.** It was added in 1.21.2. In the 26.3 jar, `DataComponents.GLIDER` is a `Unit` component, a flag with no settings.
- **How it works.** `LivingEntity.canGlideUsing(stack, slot)` is true when the stack has `glider`, has `equippable` for that same slot, and its next damage won't break it. Any slot works, including head (the wiki's example is a nether star worn on the head). While gliding, one random valid glider item loses 1 durability every second.
- **What data alone can do.** An item with `glider`, `equippable` and an `attribute_modifiers` entry lowering `minecraft:gravity` in that slot glides on true Elytra physics at a slower speed, for example about 15 blocks/s at half gravity. It renders with `equippable.asset_id`, so it can show its own wing or kite model.
- **Problems with data alone.**
  - Fireworks still work, so a "weak glider" becomes an Elytra the moment you light a rocket. Blocking that needs a mixin on `FireworkRocketItem.use`, which is what Glide Away does in reverse.
  - Lower gravity also applies while walking and jumping with the item worn: higher jumps and slower falls. That might suit a glider, or might not.
  - If worn in the chest slot, it takes the chestplate's place, the same choice the Elytra forces.
- **Mods already rely on it.** Fuzs' Hang Glider checks `DataComponents.GLIDER` to tell whether you're wearing an Elytra.

## Glider mods

- **Paragliders (Tictim).** GPL-3.0. Fabric, Forge and NeoForge, up to 26.3.
  - Breath of the Wild style: hold the paraglider and jump from a height.
  - The source caps sink at 0.05 blocks/tick, which is 1 block/s. Fires create updrafts that lift you at up to 0.25 blocks/tick (5 blocks/s); wind sources can be set by block tag or datapack.
  - A stamina system (configurable, can be turned off) limits glide time. Spirit Orbs from structures, bosses and raids are traded at Goddess Statues for Heart Containers or Stamina Vessels.
  - Cheap recipe: 4 sticks and 3 leather (older generated recipe; may differ in 26.x *(unverified)*).
  - Forward speed is configurable; the default value wasn't checked *(unverified)*.
- **Hang Glider (Fuzs).** MIT. Fabric, Forge and NeoForge, up to 26.3. Client and server. A port of gr8pefish's Open Glider; OpenBlocks had a similar hang glider in 1.7–1.12 *(details unverified)*.
  - Right-click to deploy it in hand, then fall. It won't deploy while you wear any `glider` item.
  - Each tick it adds a fixed forward push along your facing (0.025 blocks/tick) and multiplies vertical speed by 0.55. Holding Shift dives faster. Wind is noise-based and grows with height, rain and glider damage.
  - Estimated from its config and vanilla air movement: about 8 forward and 1.9 down, roughly 4:1 *(untested)*. The reinforced glider is about 11.6 forward, roughly 6:1 *(untested)*.
  - Recipes: wing (sticks and leather or rabbit hide), iron framework, glider. The reinforced glider adds phantom membranes. Durability 818 (reinforced 2202), with a 1-in-200 chance of losing a point each tick, so about 1 point per 10 s.
- **Glide Away! (Patbox).** LGPL-3.0. Fabric and Quilt, up to 26.3. **Server-side only, built on Polymer.**
  - Using the item while airborne spawns a glider entity that you ride. The entity runs a copy of the Elytra formula with gravity 0.068 and heavier drag (0.985 and 0.96).
  - By the same simulation that's about 15 forward and 2.2 down at level pitch, roughly 7:1 *(untested)*.
  - Rain raises gravity to 0.09. Fire and campfires up to 32 blocks below (campfires 24) and lava up to 6 below push you up but wear the glider faster.
  - Durability 300 (variants 400), repaired with phantom membrane, enchantable. It costs extra durability if you open it while falling fast.
  - Game rules control firework boosting (off by default) and sneak-release.
  - "Wind in a Bottle" (glass bottle + wind charge) launches you, or pushes the glider, on a 1 s cooldown.
  - Recipe: sticks, wool and phantom membrane.
- **Reliable Gliders (evanbones).** Code MIT, assets All Rights Reserved. Fabric, Forge and NeoForge, up to 26.3.
  - Hold it in either hand and jump. It caps sink at 0.05 blocks/tick (1 block/s), and forward speed is ordinary air control, about walking speed *(estimate)*. Sprinting is disabled while gliding.
  - Blocks in the `updraft_blocks` tag (fire, lava, campfire) lift you, up to 15 blocks above them.
  - Durability 864, 1 per second. No fall damage while gliding. Dyeable.
  - Recipe: 2 phantom membranes, 3 leather, 3 sticks.
- **Others.** Gliders (Venomhack), Gliding, and Spawn Glider (Elytra-style gliding inside a spawn area) exist; none was checked in detail.
- **Two families.**
  - "Parachute" gliders cap your fall and keep walking-speed control: Paragliders, Reliable Gliders.
  - "Wing" gliders turn height into speed with their own Elytra-like physics: Glide Away, Hang Glider, or vanilla physics with lower gravity.
  - Parachute gliders are a safety and scouting tool. Wing gliders are real travel.
- **Server checks.** Glide Away and Reliable Gliders reset the server's "above ground" counter each tick, or the vanilla server kicks the player for flying. Any glider of our own needs the same.

## Grapple hooks

- **Grappling Hook Mod (yyon).** GPL-3.0. Forge only on the main repo, with branches up to 1.21.1.
  - A rope you swing on, with optional upgrades from a modification table: motor (pull), double hooks, rocket, ender staff, magnet, forcefield.
  - Default rope 30 blocks (configurable to 200). The rope snaps if stretched 5 blocks past max. Blocks can be blacklisted.
  - Movement runs client-side with server sync. Fabric ports are grapplemod-restitched and its fork **Skybound** (GPL-3.0, Fabric and NeoForge 1.21.1, smithing-table upgrades, server-stored rope state, `useLimitedHook` game rule).
  - No 26.x Fabric build was found.
- **Grapple enchantment (Enchancement, MoriyaShiine).** All Rights Reserved licence, so no code reuse. Up to 26.3.
  - Fishing-rod enchantment, levels I–II. The bobber sticks to the block it hits. Reeling in gives a single yank of 0.2 × the offset to the bobber, capped at 4 × level blocks per axis, which is at most about 16 blocks/s per axis at level I.
  - Your vertical speed resets first if the bobber is above you. It breaks when the block changes or the line passes 64 blocks. Each yank costs 1 durability.
  - Server-side velocity with `syncVelocity`, so it needs no client physics.
- **Others.** Yori3o's Grappling Hooks (Fabric 1.21–1.21.1), Grappling Hooks (GeckoLib), and Grapple (Fabric 1.21.5, fishing rod based). None is on 26.x Fabric.
- **Pull versus swing.**
  - A pull (yank or motor) is simple, works with server-side velocity, and reads clearly.
  - A swinging rope is the fun one, but it needs client-side physics and a rope renderer, and is harder to keep in sync.
  - Either way it covers short hops (cliffs, ravines, trees), not travel.

## Other mobility in vanilla and elsewhere

- **Wind charge.** Fired at your feet, it launches you about 6 blocks up; you only take fall damage below the height of the burst. Cooldown 0.5 s, stacks to 64. One breeze rod makes 4, and trial chamber vaults also drop them. Mid-game (trial chambers), but a strong cheap "jump" item.
- **Mace with Wind Burst.** Each level adds 8 blocks of launch after a smash attack. Needs a heavy core (7.5% from ominous vaults), so late-game.
- **Riptide.** 9/15/21 blocks per throw in rain or water at I/II/III, 1 durability each. With an Elytra in rain it exceeds 500 blocks/s (MC-147173). Weather-gated.
- **Happy ghast (1.21.6).**
  - Get one by placing a dried ghast in water: about 20 minutes to a ghastling, then 20 minutes to grow up. On Java each snowball fed cuts 10% off the remaining growth time.
  - Ride it with a harness (leather, glass and wool *(layout unverified)*). Up to 4 riders, 20 HP.
  - Ridden speed is `flying_speed` (0.05) × 3.9 blocks/tick in the look direction, about 3.6 blocks/s. A mod could speed it up by changing that attribute.
  - The dried ghast comes from Nether soul sand valleys *(unverified)*, so it's an early-Nether project.
- **Nautilus (1.21.11).** Tame with pufferfish, saddle it, and ride underwater at up to 6.5 blocks/s. Dash about 12 blocks every 2 s, and you can breathe while riding. Nautilus armour exists.
  - The 26.1–26.3 changelogs add no further movement items or mounts that were found (26.1's golden dandelion only stops ghastlings growing).
- **Terraria.** Hooks are the first mobility upgrade (the Grappling Hook reaches about 19 tiles). There are 16 pre-Hardmode and 11 Hardmode hooks, ending with the Lunar Hook (4 hooks, 34 tiles). Wings are mostly Hardmode; only the rare Fledgling Wings come earlier. So a hook comes early, and flight much later.
- **Valheim.** No glider. The Feather Cape (Mistlands, late game) gives slow fall and no fall damage *(unverified, wiki unreachable)*. Gliding as a late perk rather than a travel tier.

## Relevance

- **A wing glider at about 12–16 blocks/s with a 6–7:1 ratio** sits just above the best horse (14.6) and at half the Elytra's speed (30). It needs height to go far, so it's a hill-and-cliff tool, not an Elytra replacement.
- **The cheapest build reuses vanilla physics.** A `glider` item with a gravity modifier gives vanilla-feel flight at whatever fraction of Elytra speed we pick. That leaves three choices:
  - Block fireworks while it's worn, or it becomes an Elytra with rockets.
  - Pick its slot: a back or chest slot competes with armour; head or legs don't.
  - Decide whether its gravity change while walking is a feature.
- **A custom entity (Glide Away's approach)** avoids the gravity side effects and the firework problem, and allows updrafts over campfires. That's a readable, buildable way to gain height, and it works for both parachute and wing styles.
- **Getting it.** Every mod uses sticks with leather or wool. Phantom membrane gates the "good" version in Glide Away, Reliable Gliders and Hang Glider. That fits "cheap early Convenience": leather/wool for the base glider, membrane or a Sky material for a better tier.
- **Grapple on fishing rods** is a short-range hop that works server-side. It suits early game and doesn't compete with the glider. A swinging rope is a bigger, client-heavy project. *(Update, December 2026: we built both a burst pull and a swinging rope in 0.4.0 to 0.4.3 and dropped them in 0.4.4. Every version made climbing trivial, especially under the Nether's roof. See [Season 1 getting around](../season-1/getting-around/README.md#grapple-dropped).)*
- **Double Jump and wind charges overlap.** A wind charge already gives a 6-block launch, so a glider plus a wind charge or Wind in a Bottle is a vanilla-adjacent way to take off from flat ground. That may make Double Jump redundant.
- **The happy ghast is not the missing step.** At 3.6 blocks/s it's a social flying platform. A faster-ghast upgrade via `flying_speed` is an option, but it would be a group vehicle, not personal travel.
- **Keep the Elytra the top tier.** Durability per second, no rockets, and a sink rate that needs height keep a glider below it.

## Sources

- https://minecraft.wiki/w/Transportation
- https://minecraft.wiki/w/Elytra
- https://minecraft.wiki/w/Data_component_format
- https://minecraft.wiki/w/Happy_Ghast
- https://minecraft.wiki/w/Nautilus
- https://minecraft.wiki/w/Wind_Charge
- https://minecraft.wiki/w/Mace
- https://minecraft.wiki/w/Riptide
- Minecraft 26.3 jar, Mojang mappings: `LivingEntity.updateFallFlyingMovement`, `getEffectiveGravity`, `canGlideUsing`, `updateFallFlying`; `DataComponents.GLIDER`; `HappyGhast.travel`, `createAttributes`
- https://modrinth.com/mod/paragliders and https://github.com/Tictim/Paraglider (`PlayerMovement.java`, generated recipes)
- https://modrinth.com/mod/hang-glider and https://github.com/Fuzss/hangglider (branch 26.3.x: `ServerConfig`, `PlayerGlidingHandler`, `WindHelper`, `ModRecipeProvider`)
- https://modrinth.com/mod/glide-away and https://github.com/Patbox/GlideAway (`GliderEntity`, `GlideItems`, `GlideGamerules`, `WindInABottleItem`, `FireworkRocketItemMixin`, `RecipesProvider`)
- https://modrinth.com/mod/reliable-gliders and https://github.com/evanbones/Reliable-Gliders (`PlayerMixin`, `ModConfig`, `ModItems`, 26.x recipe)
- https://modrinth.com/mod/gliders, https://modrinth.com/mod/gliding
- https://github.com/yyon/grapplemod (README, branch 1.21.1 `GrappleConfig`)
- https://modrinth.com/mod/grapplemod-skybound
- https://github.com/MoriyaShiine/enchancement (`grapple.json`, `grapplingfishingbobber/FishingHookMixin`, `FishingRodItemMixin`)
- https://terraria.wiki.gg/wiki/Hooks
- https://terraria.wiki.gg/wiki/Wings
