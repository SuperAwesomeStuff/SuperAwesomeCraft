# Season 1 graves

**Status: Decided.** The rules below were agreed in December 2026: a grave that works and looks like the Simple Corpse mod, built from scratch, on top of what the Vanilla Tweaks Graves data pack already does for the group. The numbers are a first pass. Tools to find a grave from far away, bring it to you or teleport to it are **on hold** (December 2026): the group wants to see how plain graves play first. See [On hold](#on-hold). Part of the [playtest wishlist](../playtest-wishlist.md#death-rework).

**Built:**

- **0.3.0:** everything on this page. The grave block and its record; the death hook (just before vanilla drops the inventory, after the loot table and before Curse of Vanishing); placement; sneak-right-click to collect and mining to spill, owner only; the index of graves; `graves.json`; the playtest events; and the body: skin, armour, held items, every death pose with its decorations (arrows, stingers, thorns, a dripstone tip, slime or magma cubes, soot for fire and wither, frost for freezing), random splay, droop and lowering, waterlogging and snow, drawn from 128 blocks. A plain right-click only says whose grave it is and how to open it; holding something without sneaking uses it as usual, so you can still build next to a grave.
- **0.3.1:** more variety in how bodies lie. What you held lies on the ground beside you, a random way out from the body and spun at random (flat things flat, blocks and lanterns upright), resting on whatever is below. A head or legs that would go into a wall fold up against it, so a body at the bottom of a 1x1 hole lies crumpled with its legs up the wall; on stairs the body drapes over the step.
- **0.3.2:** nothing hangs in the air. Every pose keeps the limbs on the floor (a barely-there roll, no raised knees); an arm across the chest rests on it; frozen bodies huddle with their arms crossed; and the server checks what's under each limb in the direction it actually points, so a splayed arm droops over a drop too.
- **Code:** `com.superawesomestuff.craft.grave` and `client.grave`.
- **Tests:** `GraveTests` (game tests) and `GraveClientTest`, which dies for real in singleplayer and on a dedicated server (a fall, a lava lake, the End's void, stairs, a 1x1 hole, buried by sand and gravel, a magma block), photographs every body, and collects and mines graves with real key presses. Held items tested: tools, weapons, bows, a trident, a mace, a spear, a shield, a lantern, blocks, food, potions and buckets.

Background: [graves and corpses](../../research/graves-and-corpses.md) (what Vanilla Tweaks Graves, Simple Corpse and other mods do) and [corpse implementation](../../research/corpse-implementation.md) (how to build it on Fabric 26.3).

**Terms.** The domain word is still **grave** ([GLOSSARY](../../../GLOSSARY.md)). In Season 1 a grave looks like the player's body lying where they died, so "corpse" below only describes the look.

**Licence.** Simple Corpse is All Rights Reserved. It's a reference for how the grave should behave and look, nothing more. Write our code from scratch, and don't copy or closely paraphrase its code (or henkelmax's Corpse). Universal Graves (LGPL-3.0) is fine to study.

## The problem

- **Vanilla death is harsh.** Items despawn after 5 minutes, burn in lava and vanish in the void. Losing a full kit is a classic reason to quit, and in the September 2026 playtest the players who fell behind drifted away ([vision.md](../../vision.md#the-problem)).
- **The group already expects graves.** They play with Vanilla Tweaks Graves on almost every server. Season 1 can't feel like a step backwards from it.
- **A small stone grave is easy to miss**, and before there's any locate tool, finding it matters.

## What counts as fixed

Written before the playtest so it can fail:

- **Almost every grave gets collected.** Graves left with items in them at the end of the playtest are rare, apart from deliberate ones.
- **Nobody quits within a day of losing their gear to a death.** The playtest log lines up `death` and `grave_collected` against the last time each player logged in.
- **Going back for a grave doesn't take long.** Most graves are collected within about 20 minutes of the death. If many take much longer, finding them is too hard without a locate tool.

## How it works

### When you die

- **Every item you carry goes into a grave**: the hotbar, inventory, armour, offhand and the item on your cursor, each with the slot it came from.
- **Curse of Vanishing items still vanish**, as in vanilla. With `keepInventory` on, or in spectator mode, there's no grave. With nothing to put in it, there's no grave either.
- **Loot from your death stays on the ground.** Anything a loot table adds (such as your head from a Beheading kill) belongs to whoever killed you.
- **No XP.** Season 1 has no XP, so a grave holds only items. A line in the death message says so, since Vanilla Tweaks players expect their XP back.
- **Your grave's coordinates and dimension go in chat**, to you only.

### What it looks like

- **Your body, in your skin, lying where you died.** It shows your armour, and what you held lies beside it. Simple Corpse shows neither, so this is a step up.
- **Posed by how you died**, with the full set of looks:
  - arrows or bee stingers stuck in you (vanilla already counts them)
  - frozen (huddled, arms crossed on the chest, frosted over), withered or burnt (soot)
  - drowned (face down, in the water)
  - fallen (flat on your back, limbs wide)
  - thrown away from an explosion (settled into the crater a moment later)
  - cactus or berry-bush thorns, a dripstone tip, or slime or magma cubes on you
  - crushed by an anvil or falling block
  - fallen away from whoever hit you
  - anything else lies in a default pose
- **No two look the same.** Each grave splays the limbs a little differently, lies a little turned and rolled, and may have an arm laid across the chest or flung up past the head, or the legs crossed. No limb is ever held up in the air: everything rests on the floor, the body, or hangs down over a drop.
- **Limbs droop over ledges**, and the body sits lower on slabs, paths, carpets and snow layers. If you dig out the block under a limb, the limb flops down. A part that would go into a wall folds up against it (a 1x1 hole, a step up).
- **What you held lies on the ground beside you**, a random way out and spun at random.
- **Water and snow.** A grave can lie waterlogged on the bottom. In snow it gets a partial snow cover.
- **Visible from 128 blocks**, twice the usual distance for blocks like this, so you can spot it from afar.

### Getting your items back

- **Only you can open your grave.** Other players can't mine it or collect from it. Creative players still can, so admins can clear graves.
- **Sneak-right-click** puts every item back in the slot it came from. Armour only goes back into an empty armour slot. Anything that doesn't fit drops at your feet, where only you can pick it up.
- **Mining it** (quickly, for you) drops everything on the ground instead. However the grave is removed, its items drop; nothing is ever deleted with it.
- **It never despawns** and has no timer.
- **It's safe.** Explosions, the Wither and the Ender Dragon can't break it. Hoppers can't take from it or put into it, and pistons can't move it.
- **Other players can't see what's inside.** Their game is only sent what it needs to draw the body.

### Where the grave goes

Placement follows Vanilla Tweaks Graves, which the group knows:

- **It never breaks or replaces a block.** It goes where you died. If that space is full (you suffocated in a wall, or another grave is there), it moves up, then searches a few blocks outwards. Grass, flowers and single snow layers count as empty.
- **Two deaths in one spot** get two graves side by side.
- **Lava:** the grave floats on top of the lava, in the first open space above it. It's a block, so it needs nothing under it.
- **Water:** the grave stays on the bottom, waterlogged.
- **The void, in every dimension, the End included:** the grave goes in the lowest space of the world in that column, just above the void. It's a block, so it floats there with nothing under it and nothing is placed. You build down to it and sneak-right-click it. In the End that means y 0, below the islands. (Vanilla Tweaks Graves puts a cobblestone slab under its grave entity; a block doesn't need one.)
- **A floating grave lies flat.** With no ground under any limb, nothing droops.
- **If there's truly nowhere to put it**, the items drop on the ground and you're told.

## Who it serves

- **Everyone, mostly the slower and less experienced players.** A death never wipes out hours of play, which is what makes falling behind turn into quitting.
- **Explorers.** Exploring far away is risky but not ruinous, which is the vision's "painless but not free" ([Adventuring](../../vision.md#adventuring)).
- **Not Power.** It adds no combat strength. Any later tool to find or fetch a grave would be Convenience.

## Design lens

- **MDA:** die, then go back for your own body, which you can see from far away. The feeling is **dread** on the way back and **relief** on reaching it. The posed body also makes deaths into stories ("look, they're full of arrows").
- **Lodestar:** it doesn't push the world forward directly. It keeps players in the game, so they still can. It serves "Always a next horizon" by taking away the main reason to give up. It's a safety net, not side content.
- **Borrowed:** Simple Corpse works because a body is a landmark that needs no UI. That holds on our server, and the chat coordinates make up for the missing locate tool. Vanilla Tweaks works because it never loses items and gives everything back in the right slots. We keep both.
- **Economy:** a grave isn't a tap or a drain. It only keeps vanilla's death loss from happening. The one way it could break the economy is a **duplication bug** (items dropping twice, or a grave copied in creative). The tests must cover that.
- **Snowball:** vanilla death punishes players who are already behind (worse gear, more deaths, more loss). Graves remove that downward spiral, and they don't speed up players who are ahead.
- **Optimise the fun out:** deliberate deaths gain nothing a bed doesn't already give, because your items stay behind at the grave. Graves as safe storage are less handy than a chest.
- **Presence:** a big, visible body and a chat line fit a system that touches every player at their worst moment.
- **Skill floor and ceiling:** the floor rises a lot (new players stop losing everything). The challenge that's left, getting back to the body, is real but optional.
- **Hypothesis:** see [What counts as fixed](#what-counts-as-fixed).
- **Degenerate strategies to watch:**
  - **A grave in someone else's base** that only its owner can remove. It has a low collision box, so you can walk over it. If it blocks a doorway or a farm, the owner or an admin clears it.
  - **Graves as markers.** Dying on purpose to leave an unbreakable landmark. This is harmless, and the log will show it.

## Building it

Built in this order, from the [implementation research](../../research/corpse-implementation.md#suggested-order):

1. **Server first, with a stand-in look.**
   - The grave block (the mod's first custom block) and its block entity.
   - The death hook that captures items and slots.
   - Placement, sneak-collect, mining, owner-only.
   - A small world-wide index of graves (owner, place, time, item count) so a locate tool can be added later without changing the save format.
   - The settings file and playtest events, with game tests.
2. **The lying body in your skin**, with armour and held items, drawn from 128 blocks.
3. **The poses by cause of death**, the random splay, overlays and stuck-on parts (arrows first).
4. **Drooping limbs and lowering**, re-checked when a nearby block changes. Snow and water touches.
5. **Aiming at the whole body**, not just its block.

## Settings

`config/superawesomecraft/graves.json`, built like `villages.json`: `enabled` (off: items drop as in vanilla), `owner_only`, `restore_slots`, `location_in_chat`, `search_distance` (8 blocks) and `protect_void_deaths` and `protect_lava_deaths`. The 128-block view distance is a client constant, not a server setting.

## Playtest log

The existing `death` event already records where and why. New events:

- `grave_created`: where, the cause category, the number of stacks and the main items.
- `grave_placement_failed`: items dropped on the ground instead.
- `grave_collected`: sneak-collected or mined, time since death, distance from the death spot, stacks put back in their slot, stacks dropped as leftovers.
- `grave_open`: on server stop, each grave that still holds items, so the dashboard can show abandoned ones.

Fields are listed in [tools/playtest](../../../tools/playtest/README.md).

## On hold

Not planned for now (December 2026). Season 1 ships with the chat coordinates and the body you can see from 128 blocks, and the playtest decides whether more is needed. If it comes back, the December brainstorm had:

- **Finding it:** a death compass given on respawn, vanilla's Recovery Compass pointed at the grave with an earlier recipe, or a short particle trail toward the body.
- **Bringing it to you:** a bell-like block built at home that pulls your body beside it for a price, a Village service that fetches it for Emeralds, friends carrying a body home as an item only the owner can open, or a slow pull that takes longer the further away the body is.
- **Going to it:** a pearl-like item with a warm-up, or a "rise at your body" choice on the death screen that uses up a carried item. Either has to be blocked in arenas ([design map](../../design-map.md#progression), "Arena in the destination") and cost enough that dying isn't a free trip somewhere.
- Costs are items, not XP. Going to the grave might share a system with the /home, /spawn and /tp replacements ([design map](../../design-map.md#getting-around)).

## Open questions

- Is the End's void grave, floating at y 0, too much of a trek in practice? If the playtest says so, that's the case for taking a bring-it-to-you tool off hold.
