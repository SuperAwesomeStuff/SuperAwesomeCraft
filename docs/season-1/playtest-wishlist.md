# Season 1 playtest wishlist

**Status: Decided** that every system here ships in Season 1, the "Also in" ones included. **Villages, graves and getting around are Decided and built (in the 0.4.x test builds). The beacon rework (0.5.0) and brewing (0.5.2) are Decided and built. Home/spawn/friends is Decided and built (the Potion of Teleportation, 0.6.0). Earlier Shulker boxes were dropped (December 2026): Shulkers drop two shells instead.** Each entry links to where the idea already appears in the docs, so the pieces aren't scattered. Promote an entry's design to Leaning or Decided (and into [vision.md](../vision.md)) once it's designed.

**Scope:** Season 1 is Gear (enchanting, durability, no XP) plus everything on this page ([vision.md](../vision.md#seasons)). Each new system logs what players do with it through the mod's playtest log (`PlaytestLog`, see [tools/playtest](../../tools/playtest/README.md)), so the playtest can tell which system changed how people play.

## In Season 1

### Beacon rework

- Range depends on the blocks the pyramid is built from, not only its size.
- Some way to raise the level of the effects.
- Maybe more effects.
- **Decided (December 2026): [Season 1 beacons](beacons/README.md).** Pyramid blocks give power (copper and iron 1, gold 2, emerald 4, diamond 8, Netherite 32, up to 6 layers); the first effect is free, each extra effect or level costs 100, and what's left is range. Every beneficial potion effect except Water Breathing, plus Haste, uncapped; Resistance multiplies so it never reaches immunity. No payment item; a new screen. Still late game, Nether Star included.
- Already in the docs: the beacon as a shared build ([vision.md](../vision.md#vision-statement), [enchanting](enchanting/README.md) "Being near the group").

### Villages

- Started as a Villager trading rework similar in spirit to the Super Awesome Villagers datapack; now a full Village system: the Steward, Prosperity levels, quests and standing discounts, Builders and level-up raids.
- Design: [Season 1 Villages](villages/README.md).
- Also in the docs:
  - [Enchanting](enchanting/README.md): what Villagers may never sell (Blaze Rods, Wither Skeleton Skulls, Shulker Shells, combat or loot books, enchanted gear).
  - [vision.md](../vision.md#villages-and-raids): Villages and Raids, and the September 2026 playtest, where selling everything to Villagers for Emeralds made every route end at the same activity.

### Getting around

- Minecarts, horse changes, maybe a grapple hook and a glider.
- **Decided (December 2026): [Season 1 getting around](getting-around/README.md).** Horses get a higher floor, quicker breeding with plain carrots and apples, a speed readout and leaf pass-through. Normal minecarts use the experimental physics and a copper classic cart keeps the old ones. Copper powered rails. No glider, travel cart or gold rail. Grapple on fishing rods was built and then dropped in 0.4.4 ([what we tried](getting-around/README.md#grapple-dropped)).
- Earlier notes:
  - [vision.md](../vision.md#adventuring) and [design map](../design-map.md#getting-around): better mounts (faster breeding, higher baseline, horses carry chests, donkeys wear armor, leaves don't block them), a glider-like step between horse and Elytra, copper powered rails, gold rails and the Travel cart.
  - [Minecarts and rails research](../research/minecarts-and-rails.md).
  - Grapple on fishing rods as a possible enchantment ([design map](../design-map.md#gear), [enchantment candidates](../research/enchantment-candidates.md)).

### Death rework

- Graves or corpses, maybe like the [Simple Corpse](https://modrinth.com/mod/simple-corpse/versions) mod.
- Ways to teleport back to your grave, or bring your grave to you. **On hold** (December 2026); see [Season 1 graves](graves/README.md#on-hold).
- Already in the docs:
  - [vision.md](../vision.md#adventuring) and [GLOSSARY](../../GLOSSARY.md): graves never despawn; mid-game tools locate, reclaim or return you to them.
  - [Design map](../design-map.md#progression), "Arena in the destination": paid remote recovery as the alternative to a corpse run, so it must arrive before the first arena.
- **Baseline:** the Vanilla Tweaks Graves datapack is what the group normally plays with, so start from how it feels: right-click puts every item back in its old slot, only the owner can open it, it never despawns, it never breaks blocks, a void death leaves it on a slab at the bottom of the world, and your coordinates go in chat. Our locate, remote reclaim and teleport-back tools would be new on top of that. Its grave keeps the XP vanilla would drop; ours holds none, since XP is gone, and that needs explaining in game.
- Research: [graves and corpses](../research/graves-and-corpses.md). Simple Corpse has no Fabric build and is All Rights Reserved, so it's a look-and-feel reference only; we'd build our own. Universal Graves (Fabric, 26.3, LGPL) is the stopgap or code to study.
- **Decided (December 2026) and built (0.3.0): a corpse like Simple Corpse, written from scratch.** It's a body in your skin, lying where you died and holding your items.
  - **Only the owner** can mine it or collect from it.
  - **Sneak-right-click** puts every item back in its old slot and drops leftovers at your feet. **Mining it** drops everything on the ground.
  - **Your corpse's coordinates go in chat** when you die, at least until there's a locate tool.
  - **The full set of death poses**, as in Simple Corpse (arrows, frozen, withered, slimed and so on).
  - **Void deaths, the End's included:** the corpse floats in the lowest space of the world in that column, just above the void, with nothing under it (it's a block, so it needs no slab). You build down to it. **Lava deaths:** it floats on top of the lava.
  - Teleporting to the corpse and bringing it to you are on hold. Design: [Season 1 graves](graves/README.md). How to build it: [corpse implementation research](../research/corpse-implementation.md).
- Points from the research still to settle:
  - "Bring the grave to you" (like You're in Grave Danger's Death Scroll) suits the arena idea. "Teleport to the grave" would skip an arena's one-way entry unless it's blocked there.
  - Costs in items, not levels, since there's no XP.

### /home, /spawn and /tp without commands

- Survival-friendly, vanilla-like ways to get home, get to spawn and reach other players.
- **Decided (December 2026): [Season 1 teleportation](teleportation/README.md).** One brewed potion (Awkward Potion and an Ender Pearl): while holding it, look at a friend's floating head to teleport to them, or straight down at the home symbol to go to your respawn point. Extra chest loot, 15% for 3–5.
- Would tie into grave teleporting above, which is on hold.

## Also in Season 1

### Potions and brewing

- Brewing went unused in the September 2026 playtest ([vision.md](../vision.md)).
- **Decided and built (December 2026, 0.5.2): [Season 1 brewing](brewing/README.md).** Identical potions stack to 16; the brewing stand stays vanilla. Nothing else changes.

### Earlier Shulker boxes (dropped)

- **Dropped (December 2026).** Shulker boxes stay where vanilla has them, in the End. Instead, every Shulker drops two shells, as the group's usual "double shulker shells" data pack did; that's now built in ([tweaks](tweaks.md)).
- Earlier notes: "Backpacks and earlier Shulkers" ([design map](../design-map.md#getting-around), [vision.md](../vision.md#adventuring)), listed as Convenience.

### Day and night (from the first solo playtest)

- **Decided and built (December 2026, 0.9.0): [Season 1 day and night](day-and-night.md).** Sleep doesn't skip the night; daytime is 50% longer (15 minutes, night 10, after Terraria); night quests on the Village board.

### Shields (from the first solo playtest)

- **Decided and built (December 2026, 0.9.0): [Season 1 shields](shields.md).** Projectiles and explosions are blocked in full; melee only half, unless parried just after raising the shield (a full block that throws the attacker back). Bulwark widens the window and disarms on a parry.
