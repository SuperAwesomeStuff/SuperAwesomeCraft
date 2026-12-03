# Research: Building our own corpse on Fabric 26.3

How we'd build a death corpse that works and feels like Simple Corpse: a body in your skin where you died, posed by how you died, holding all your items, never despawning, mined (or sneak-right-clicked) to get the items back. What Simple Corpse *does* is already in [graves-and-corpses.md](graves-and-corpses.md). This note is about *how* we'd do it in our mod. Teleporting to the corpse and bringing it to you are left out for now. There's no XP in our mod, so the corpse holds items only.

Gathered December 2026 from:

- the 26.3 game code, decompiled with Loom's `genSources` in our `mod/` project (26.3 ships with Mojang's own names, so the class names below are the real ones)
- the Fabric API 0.166.2+26.3 jars our build already uses
- the Universal Graves source (commit 7f7508e, 3.13.0+26.3)
- the Simple Corpse 1.8.0 jar, looked at with `javap` for its class list, method names and string constants only

Anything marked *Unverified* couldn't be confirmed from these.

## Licence rule

- **Simple Corpse is All Rights Reserved**, and so is henkelmax's Corpse (no licence file). We only looked at Simple Corpse to see how it's organised: which classes exist, what it stores and what death causes it knows. Its code was not decompiled or copied. Everything below about it is described in our own words.
- **Our corpse must be written from scratch.** Don't copy or closely paraphrase Simple Corpse or Corpse code, and don't decompile them to "check how they did it".
- **Universal Graves is LGPL-3.0.** It's fine to study and cite. Copying code from it would bring LGPL terms with it, so take ideas and write our own code.
- **Our mod has no custom blocks yet.** The Builder's Bench is an item, and everything else so far is items, menus, components and mixins. The corpse would be our first block and block entity, so we'd also need the registration, blockstate, model and loot-table setup for the first time.

## 1. Block, block entity or entity?

**Recommendation: a block with a block entity**, the same as Simple Corpse and Universal Graves. Here is how the options compare in 26.3:

| | Block + block entity | Entity (like Corpse, or a vanilla Mannequin) |
|---|---|---|
| Unloaded chunks | Saved with the chunk. Nothing ticks, nothing can go wrong | Also saved with the chunk, but `/kill @e`, entity-clearing plugins and some mods remove it, along with the items |
| Staying put | Can't move. Gravity, water and knockback don't apply | Needs code to stop it being pushed, falling into the void or floating away |
| Collision and clicking | Normal block hit and mining. The body spills outside its own block (see below) | Its hitbox can be any size, so the whole body is easy to click |
| Mining | "Mine it to get your items" works like any block, with a crack overlay | No mining. Would need hit-to-break like Vanilla Tweaks |
| Explosions, the Wither | Very high blast resistance plus the vanilla `#wither_immune` and `#dragon_immune` block tags. Universal Graves does exactly this ([tags][ug-tags]) | Needs damage immunity code |
| Hoppers | Hoppers only see blocks that are a `Container` or `WorldlyContainerHolder` (`HopperBlockEntity.getBlockContainer`). If our block entity is neither, hoppers can't touch it | Hoppers only see entities that are a `Container`, so also safe |
| Pistons | Blocks with a block entity can't be pushed (`PistonBaseBlock.isPushable` returns false when `state.hasBlockEntity()`) | Pistons push entities |
| Rendering | A `BlockEntityRenderer`. View distance can be raised (see §2) | Entity render distance follows the player's entity distance setting |

- **Why not the vanilla Mannequin?** 26.3 has `net.minecraft.world.entity.decoration.Mannequin`: a player-shaped entity with a `ResolvableProfile` (the skin), equipment, and the poses standing, crouching, swimming, fall flying and sleeping. It would give us a lying body with armour almost for free, and Universal Graves can show one as a grave model. But it only has those five poses (no drooping limbs or cause-of-death poses), and it has all the entity drawbacks above. It's still a good **quick prototype**, or a model for what the render state needs.
- **The body is bigger than one block.** A lying player is about 2 blocks long. Simple Corpse keeps the corpse in one block and draws the body spilling over its neighbours. It has a client mixin on `GameRenderer`'s pick (`GameRendererMixin`, `CorpseTargeting`, `CorpseBodyShape`) so you can aim at the visible body, plus a matching outline. For a first version, only the block space needs to be clickable, with the torso sitting in it. Aiming at the whole body can come later.
- **Collision.** Give the block a low collision box (Simple Corpse uses one fixed shape) so players can walk over it, and a selection shape that fits the torso.

## 2. Drawing a lying body with the dead player's skin

### The 26.3 block entity renderer API

Verified in the 26.3 sources:

- **`BlockEntityRenderer<T extends BlockEntity, S extends BlockEntityRenderState>`** (`net.minecraft.client.renderer.blockentity`). It works in two steps, the same as entities since 1.21.2:
  - `createRenderState()` makes an empty state.
  - `extractRenderState(blockEntity, state, partialTicks, cameraPos, breakProgress)` copies what's needed from the block entity. The default fills position, block state, light and crack progress (`BlockEntityRenderState.extractBase`).
  - `submit(state, PoseStack, SubmitNodeCollector, CameraRenderState)` draws. It doesn't draw directly. It hands models to the collector (`submitNodeCollector.submitModel(model, modelState, poseStack, renderType, light, overlay, outlineColour)`), and cracks go through `submitCrumblingOverlay`.
- **View distance.** `getViewDistance()` defaults to **64** blocks, and `shouldRender` checks distance from the camera to the block's centre against it. Override it to return 128 for Simple Corpse's range (its renderer returns 128).
- **Off-screen.** `shouldRenderOffScreen()` (default false) moves a block entity into the "globally rendered" list instead of drawing it with its chunk section. Return true so limbs reaching into the next section don't vanish when that section is out of view.
- **The client still needs the chunk.** A corpse past the player's render distance (or the server's view distance) isn't loaded on the client at all. 128 blocks is 8 chunks, so this only matters on low settings.
- **Registration:** Fabric's `BlockEntityRendererRegistry.register(type, Renderer::new)` in `fabric-rendering-v1` 27.3.1 (part of Fabric API 0.166.2) takes a `BlockEntityRendererProvider`. Vanilla's `BlockEntityRenderers.register` is also public in 26.3.
- **What the renderer is given.** `BlockEntityRendererProvider.Context` includes:
  - `entityModelSet` and `bakeLayer(...)` for models
  - `itemModelResolver` for held items
  - `entityRenderer` (the `EntityRenderDispatcher`)
  - `playerSkinRenderCache`
- **A close vanilla model to follow:** `CopperGolemStatueBlockRenderer`. It's a block entity that draws an entity model in one of several poses, turned by a block state, with the crack overlay. Our renderer would have the same shape, with a player model instead.

### The skin

- **Store a `ResolvableProfile` in the block entity**, the way player heads do. `Player.getProfile()` returns `ResolvableProfile.createResolved(gameProfile)`, which already carries the skin texture property. `ResolvableProfile.CODEC` saves it and `STREAM_CODEC` sends it. Because the profile is already resolved, the client doesn't need to look it up again online.
- **Look it up on the client with `PlayerSkinRenderCache`** from the renderer context. Call `getOrDefault(profile)` once per frame, which is what `SkullBlockRenderer` does. It returns the default skin until the real one has downloaded, then switches. The `RenderInfo` gives `playerSkin()` (with `model()` saying slim or wide) and a ready `renderType()`. The cache expires entries after 5 minutes of not being used.
- **This fixes a Simple Corpse bug for free.** From its method names, Simple Corpse looks the skin up itself: the tab list first, then an online profile fetch, then the skin manager, with its own caches. Its 1.7.2 changelog fixed "repeated skin lookups causing lag". Using the vanilla cache avoids that whole class of bug.
- **Slim or wide.** Bake both `ModelLayers.PLAYER` and `ModelLayers.PLAYER_SLIM` and pick one by `playerSkin().model()`.

### Two ways to draw the body

- **A. Use vanilla's player renderer.**
  - Fill an `AvatarRenderState` in `extractRenderState`. Its fields:
    - `skin`
    - `headEquipment`, `chestEquipment`, `legsEquipment`, `feetEquipment`
    - `rightHandItemState` / `leftHandItemState`
    - `arrowCount`, `stingerCount`
    - `pose`, `bedOrientation`, `deathTime`, `bodyRot`, `isFullyFrozen`
  - Then call `context.entityRenderer().submit(state, camera, x, y, z, poseStack, collector)`.
  - `AvatarRenderer` then draws armour (`HumanoidArmorLayer`), held items (`PlayerItemInHandLayer`), stuck arrows (`ArrowLayer`) and bee stingers (`BeeStingerLayer`).
  - To make it lie down, set `pose = SLEEPING` with a `bedOrientation`. Or set `deathTime` to 20 or more, which tips the body 90° onto its side, like vanilla's death animation (`LivingEntityRenderer.setupRotations`).
  - Held items need resolving: `itemModelResolver.updateForTopItem(...)`, which doesn't need a living entity.
  - **The catch:** `LivingEntityRenderer.submit` calls `model.setupAnim(state)` every frame, which resets the limbs. So drooping limbs and custom poses would need a mixin or our own `AvatarRenderer` subclass.
  - Also `isFullyFrozen` makes vanilla shake the body, which looks wrong on a corpse. Show frozen with an overlay instead.
  - *Unverified:* whether every layer is happy with a hand-built state that has no entity behind it (fields like `id` and the parrots look safe).
- **B. Our own `PlayerModel`.**
  - Bake `PlayerModel` from the player layers, call `setupAnim` with a neutral state, then set each `ModelPart`'s rotations ourselves for the pose and droop. Submit it with the skin's render type.
  - Armour: bake `ModelLayers.PLAYER_ARMOR` / `PLAYER_SLIM_ARMOR` (an `ArmorModelSet`) and copy the body part angles onto it. *Unverified:* how to get an `EquipmentLayerRenderer` from a block entity renderer. The context doesn't include one, but the entity render context does.
  - Held items: resolve with `itemModelResolver` and submit at the hand, using `PlayerModel.translateToHand` for the position.
  - Arrows and stingers: draw them ourselves, which is easy (see §3).
- **Recommendation: B for the real thing, after a short spike of A.** A shows quickly how the lying body, armour and held items look. B is the only way to get Simple Corpse's look: limbs splayed at random, drooping over ledges, poses by cause. Its armour step is the main unknown.
- **What Simple Corpse appears to do:**
  - It doesn't use `PlayerModel`. It builds the six body parts itself, from matrices per part plus its own skin-UV quads.
  - It paints cause-of-death overlays (wither, snow, fire) onto a copy of the skin in a `DynamicTexture`, cached per skin and overlay.
  - Its renderer refers to no item or armour classes, so it probably **doesn't show armour or held items** at all. Showing them would be a step up from Simple Corpse. *Unverified:* not checked in-game.

## 3. Poses by cause of death

- **What Simple Corpse records.** Its stored data and string constants show these death causes: Arrow, Explosion, Wither, Freeze, Fire, Cactus, Berry, Sting, Stalactite, Magma, Slime, and None. It also stores:
  - a death direction (worked out from the attacker's look angle against yours)
  - a "backshot" flag (shot or hit from behind, so you fall the other way)
  - an in-snow flag
  - three random numbers that splay the limbs a little differently on each corpse
  - the player's scale (Pehkui)
  - a "needs fix" flag for explosion deaths
- **How it draws them, in our words:**
  - A pose (which way the body falls, how the limbs splay).
  - Skin overlays: wither, snow (frozen) and fire.
  - Extra small parts drawn onto random points on the body: arrows, bee stingers, cactus or berry thorns (in green or red), a dripstone tip, and small slime or magma cubes stuck to the body. "Slime" and "Magma" probably mean killed by a slime or magma cube. *Unverified.*
- **The explosion fix.** The explosion that killed you carves its crater *after* the corpse is placed. So Simple Corpse schedules one block tick a moment later to re-settle the corpse into the crater. That's the only scheduled tick it has.
- **26.3 damage types to map from.** All of these exist in `DamageTypes` and `DamageTypeTags`. Read `source.is(...)` on the death's `DamageSource`, plus a few facts about the player at the moment of death:

| Look | Damage types / tags | Extra data at death | How to draw it |
|---|---|---|---|
| Arrows stuck in | `ARROW`, `TRIDENT`, `MOB_PROJECTILE`, or the `IS_PROJECTILE` tag | `player.getArrowCount()` (vanilla already counts arrows stuck in you) | Arrow parts at random points on body faces, seeded per corpse. Vanilla's `StuckInBodyLayer` seeds its randomness from `state.id` the same way |
| Bee stingers | `STING` | `getStingerCount()` | Stinger parts |
| Frozen | `FREEZE`, `IS_FREEZING` | `isFullyFrozen()` | Pale or icy overlay, curled-up pose. No shaking |
| Withered | `WITHER`, `WITHER_SKULL`, or has the Wither effect | | Darkened skin overlay |
| Burnt | `IS_FIRE` (`IN_FIRE`, `ON_FIRE`, `LAVA`, `HOT_FLOOR`, `CAMPFIRE`, `FIREBALL`…), `IS_LIGHTNING` | | Charred overlay. Maybe smoke particles for a short while |
| Drowned | `DROWN`, `IS_DROWNING` | in water | Face down, waterlogged. *Not in Simple Corpse*, so this is our own idea |
| Fall | `FALL`, `IS_FALL`, `FLY_INTO_WALL`, `MACE_SMASH` | | Flat on the back, limbs splayed wide |
| Explosion | `IS_EXPLOSION` | where the blast was | Thrown away from the blast. Re-settle a moment later |
| Cactus or berry bush | `CACTUS`, `SWEET_BERRY_BUSH` | | Thorn parts |
| Dripstone | `FALLING_STALACTITE`, `STALAGMITE` | | A dripstone tip sticking out |
| Crushed | `FALLING_ANVIL`, `FALLING_BLOCK` | | Flattened pose. *Unverified* what Simple Corpse does: it checks these types, but only for placement |
| Hit by someone | `PLAYER_ATTACK`, `MOB_ATTACK`, `SPEAR`, `THORNS`… | attacker's direction | Fall away from the attacker, forward or backward |
| Anything else | | | Default lying pose with random splay |

- **How to do poses.** Each pose is a set of rotations per part (head, body, two arms, two legs) plus a body turn. A small random amount is added from a per-corpse seed so no two corpses look the same. Extra parts (arrows, thorns, stingers) are small boxes or vanilla models drawn on a random point of a random body face, with the point picked from the seed. Overlays are a second pass of the model with a translucent texture on top of the skin. That's simpler than Simple Corpse's way of painting them into a copy of the skin.
- **Store a cause category, not the raw damage type.** Work out the category on the server at death and save it in the block entity, like Simple Corpse. Then the client doesn't need to know about damage types, and we can change the mapping later.

## 4. Drooping over ledges, water, snow and slabs

- **What Simple Corpse appears to do** (from `CorpseLimbDroop` and the data keys it writes, in our words):
  - When the corpse is placed, the **server** checks each limb and the head in turn. It tilts the limb down from flat in small steps. At each step it looks at the block collision shapes under the limb's far end, and stops when the limb would touch something or reaches a maximum angle.
  - It saves the resulting angle per limb, plus the head's, in the block entity. The renderer just applies the saved angles.
  - It also works out how far the whole body should be **lowered**, for when the floor under it is lower than a full block. Bottom slabs, snow layers and the like count. The lowered amount is saved too.
  - *Unverified:* whether it does this again when a nearby block changes.
- **How we'd do it.** The same idea, written fresh:
  - On placement, work out the body's part positions from the pose and facing. For each limb, sweep the angle down until its tip meets a collision shape (`BlockState.getCollisionShape`) or reaches a cap, about 80° for limbs and less for the head.
  - Save the angles and the lowered amount.
  - Run it again from `updateShape` or `neighborChanged` so mining out the ledge makes the leg flop down. That's a nice touch players will notice.
  - Doing it on the server keeps every client the same and keeps the renderer simple.
- **Slabs and half blocks.** The corpse goes in the air block above the floor. If the floor's collision top is below that block's bottom (a bottom slab, a path block, farmland, snow layers, a carpet sitting lower down), lower the body by the gap. If the corpse's own space holds something replaceable (grass, a single snow layer), decide whether to replace it (see §6).
- **Water.** Make the block a `SimpleWaterloggedBlock` with a `WATERLOGGED` property, which is what Simple Corpse does. Universal Graves also sets it from the fluid at the spot.
- **Snow.** Simple Corpse flags a corpse "in snow" if the spot had snow, and draws a snow block in or around the body with a snow overlay. For us: if the spot is a snow layer or powder snow, set a flag and draw a partial snow cover. A frozen death in powder snow fits nicely here.

## 5. Storing and restoring items

### Capturing the drops

- **Fabric has no death-drops event.** `ServerLivingEntityEvents` has `ALLOW_DEATH` and `AFTER_DEATH`, and `ServerPlayerEvents` has `ALLOW_DEATH`, `COPY_FROM` and `AFTER_RESPAWN`. None of them lets you take the drops. Our playtest log already listens to `AFTER_DEATH`, which runs too late for this.
- **Use a mixin, the way Universal Graves does.** It injects into `LivingEntity.dropAllDeathLoot` just *before* the call to `dropEquipment` ([LivingEntityMixin][ug-mixin]). In 26.3, `dropAllDeathLoot` runs the loot table, then `dropEquipment`, then `dropExperience`. `Player.dropEquipment`, if `keep_inventory` is off, first destroys Curse of Vanishing items (`destroyVanishingCursedItems`) and then calls `inventory.dropAll()`. Taking the items out of the inventory before `dropEquipment` means vanilla drops nothing.
- **Order of steps:**
  1. If `GameRules.KEEP_INVENTORY` is on, or the player is a spectator, make no corpse. Vanilla skips the drop for spectators anyway.
  2. **Skip items vanilla would destroy.** Because we run before vanilla's own vanishing step, check each stack for `EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP` (what Curse of Vanishing uses) and leave it in the inventory for vanilla to delete. Universal Graves does this in `GravesApi.canAddItem` ([source][ug-api]).
  3. Take every other stack out of the inventory, recording its slot (see below). Also take the item held on the cursor (`player.inventoryMenu.getCarried()`), which Universal Graves records with slot -1.
  4. If nothing was taken, make no corpse.
- **Things that should still drop on the ground:**
  - The loot table step runs *before* our hook, so anything a loot table adds to a player death stays on the ground. That's right for things like a player head from our Beheading enchantment: the head is the killer's loot, not the victim's item.
  - XP: `dropExperience` still runs, but our `PlayerMixin` blocks all XP, so there's nothing to drop.
- **Other mods.** Whoever empties the inventory first wins, and the rest see nothing. Universal Graves and Simple Corpse would clash with ours, but we wouldn't ship them. Our pack has no extra slot mods (Trinkets, Accessories), so the vanilla inventory is the whole job. *Unverified:* the 2x2 crafting grid. Vanilla returns those items on close, and they may never reach `dropAll`.

### Recording slots

- **26.3 inventory slots** (`Inventory`):
  - 0–8: hotbar
  - 9–35: main inventory (`INVENTORY_SIZE` is 36)
  - 36–39: feet, legs, chest and head (`EQUIPMENT_SLOT_MAPPING`, from `EquipmentSlot.getIndex(36)`)
  - 40: offhand (`SLOT_OFFHAND`)
  - 41: body armour, and 42: saddle (players don't use these)
- **Store a list of (slot, stack) pairs.** Save it with `ItemStack.CODEC` through `ValueOutput` in `saveAdditional`. The 26.3 block entity save API is `saveAdditional(ValueOutput)` / `loadAdditional(ValueInput)`.
- **Keep a backup copy.** Simple Corpse saves a copy of the last death's items in the player's persistent data, for its `/simplecorpse restore` admin command. That's cheap insurance against bugs during playtests.

### Getting the items back

- **Sneak-right-click (`useWithoutItem`, server side):**
  - Owner only (see §7).
  - Put each stack back in its old slot if that slot is empty. Armour goes back only into an empty armour slot, so armour with Curse of Binding on is never swapped out (Vanilla Tweaks works the same way).
  - Anything else goes in through `inventory.add` / `placeItemBackInInventory`.
  - Leftovers drop at the player's feet with `ItemEntity.setTarget(ownerUuid)` (so only they can pick them up) and `setNoPickUpDelay()`.
  - Then remove the block. Clear the stored list *first*, so the removal step below doesn't drop the items a second time.
  - Universal Graves' `VanillaInventoryMask` has the same "exact slot, else closest" logic ([source][ug-mask]).
- **Mining drops everything.** 26.3 has `BlockEntity.preRemoveSideEffects(pos, state)`, which runs whenever the block is removed. Vanilla containers drop their contents there. Dropping our items there too (`Containers.dropContents`) means they hit the ground however the block goes: mined, `/setblock`, a mod. That's safer than only dropping them when a player breaks it. Give the block no loot table (`noLootTable()`), so it never drops itself.
- **Mining speed.** Make the block hard to break in general (very high resistance, unbreakable for others), and override `getDestroyProgress` so the owner mines it quickly. Simple Corpse acts like hardness 0.75 for allowed players. Universal Graves overrides `getDestroyProgress` and `playerWillDestroy` too ([GraveBlock][ug-block]).
- **No creative copies.** Make `getCloneItemStack` return empty. Otherwise ctrl-pick-block in creative could copy a corpse with its items. *Unverified:* whether 26.3 copies block entity data for a block that has no item. It's safer to block it anyway.

### Keep contents in world save data?

- **What Universal Graves does.** The grave's items live in a `SavedData` called `graves` (`GraveManager`, saved with the overworld's data storage) ([source][ug-manager]). The block entity only points at a grave id. That's what makes its `/graves` list, death compass and remote break work without loading the grave's chunk.
- **Recommendation for now: keep the items in the block entity**, the same as Simple Corpse. That gives one place where the items live, with nothing to fall out of sync. Next to it, keep a **small `SavedData` index**: for each corpse, its id, owner, dimension, position, time and item count, but no items. Our `VillageData` already shows the 26.3 `SavedData` / `SavedDataType` pattern. That's enough for a locate tool, a list command or a chat message later.
- **Later remote reclaim** can load the corpse's chunk with a short ticket and empty the block entity. Universal Graves already adds a chunk ticket around new graves (`addTicketWithRadius`). Moving the items into `SavedData` only pays off if remote reclaim becomes very common, or graves need to work with no block at all.
- **What to watch for with an index:**
  - Remove entries when the block goes, in `preRemoveSideEffects`.
  - Treat a missing block entity as "corpse gone".

## 6. Placement

- **Do it straight away, inside the death hook.** Then a second death in the same spot sees the first corpse's block and moves on. Simple Corpse's 1.8.0 fixed "two players dying in the same spot at the same moment" overwriting each other. Universal Graves places a temporary block first and the real one on the next tick.
- **Finding a free spot without replacing blocks:**
  1. Start at the death block position, kept inside the world's height and the world border. Universal Graves keeps graves inside the border.
  2. If the space is free, use it. "Free" means air, or a replaceable plant or snow layer (the `#replaceable` tag, which both Simple Corpse and Universal Graves use), with no block entity. Never an existing corpse.
  3. If not (you suffocated in a wall, or died on a corpse), try upward first, then a small search outwards. Universal Graves searches up to 8 blocks (`maxPlacementDistance`).
  4. In a liquid, move up through the fluid column to the surface (Universal Graves). Water is the exception: a corpse can sit waterlogged on the bottom, which looks right for a drowning.
  5. If nothing works, drop the items on the ground and tell the player. Simple Corpse added this in 1.8.0.
- **Void deaths** (Overworld, Nether): place the corpse at the lowest buildable Y in that column, with a cobblestone block under it if needed. Simple Corpse and Vanilla Tweaks both do this. *Since decided:* no block under it; the corpse is a block and floats on its own.
- **Lava deaths:** float up through the lava to the first non-lava space and put the corpse there, so it ends up on top of the lake. Simple Corpse has a 10-block lava range check (*Unverified:* exactly what it does). Universal Graves rises through any fluid. *Since decided:* it floats there with nothing under it; players reach it however they like.
- **End void: settled after this note was written.** It works the same as the other dimensions, following Vanilla Tweaks Graves: the corpse floats in the lowest space of the world in that column with nothing placed under it (it's a block, so it needs no support), at y 0 below the End islands, and players build down to reach it. The same goes for the Overworld and Nether, and a lava death floats the corpse on top of the lava. See [Season 1 graves](../season-1/graves/README.md#where-the-grave-goes). Options that were considered:
  - place it at the last solid block the player stood on (we'd track that)
  - place it on the main island or the obsidian platform
  - drop it into a remote-reclaim queue, which is the strongest argument for that Convenience tool

  If corpses ever sit near the End spawn platform, Universal Graves also stops the platform from deleting graves when it regenerates ([EndPlatformFeatureMixin][ug-endplatform]).

## 7. Owner-only access and multiplayer sync

- **Don't send the items to clients.** In 26.3, `getUpdateTag(HolderLookup.Provider)` and `getUpdatePacket()` decide what the client gets. Send only what the renderer needs:
  - the profile
  - the pose and cause category
  - the random seed
  - the droop angles and lowered amount
  - the snow and waterlogged flags
  - stuck arrow and stinger counts
  - the four armour stacks and two hand items, if we show them

  Simple Corpse changed to this in 1.8.0 so nearby players can't read what's inside. It also fixes its 1.7.2 bug of packets overloading with big inventories.
- **Showing armour means sending those six stacks.** That gives away a little to other players, but they'd see your armour on you anyway.
- **Owner-only mining.** In `getDestroyProgress`, return 0 for anyone who isn't the owner, so they can't even start. Creative players can still break it, so admins can clear corpses. Universal Graves also hooks `ServerLevel.mayInteract`, so non-owners are refused on the server even if a client misbehaves ([ServerLevelMixin][ug-mayinteract]).
- **Sneak-collect** checks the owner on the server in `useWithoutItem`.
- **The owner's name** can show in a tooltip or the Jade-style overlay without sending the items.

## 8. A rough build plan

### Pieces

| Piece | Side | What it does |
|---|---|---|
| `CorpseBlock` | both | Waterloggable. Low collision box, torso selection shape. No loot table, no clone item. Huge blast resistance, in `#wither_immune` and `#dragon_immune`. Owner-only `getDestroyProgress`. `useWithoutItem` for sneak-collect. `updateShape` re-runs droop |
| `CorpseBlockEntity` | both | Server: owner, profile, death time, item list with slots, cause, pose seed, droop angles. `getUpdateTag` sends render data only. `preRemoveSideEffects` drops whatever is left |
| `CorpseDeaths` (mixin on `LivingEntity.dropAllDeathLoot`, before `dropEquipment`) | server | keepInventory and spectator checks. Captures items and slots, skipping vanishing items. Works out the cause category and pose data, places the corpse, logs it |
| `CorpsePlacement` | server | Free-spot search. Void, lava and End rules. Fallback to dropping |
| `CorpseDroop` | server | Sweeps limb, head and lowered values against collision shapes |
| `CorpseLooting` | server | Owner check, restore to slots, leftovers to the owner, mining drops |
| `CorpseIndex` (`SavedData`) | server | Id, owner, dimension, position, time, item count. For later locate and reclaim tools |
| `CorpseConfig` | server | `config/superawesomecraft/corpses.json` (below) |
| `CorpseRenderer` + `CorpseRenderState` | client | Skin from `PlayerSkinRenderCache`, `PlayerModel` with poses and droop, overlays, extra parts, armour and held items. `getViewDistance` 128, `shouldRenderOffScreen` true |
| Body targeting mixin (later) | client | Lets players aim at the visible body outside its block |
| Game tests | both | Capture and restore (slots, leftovers, vanishing, keepInventory), placement cases, owner-only. A client test screenshot for the look, like `WikiScreenshotsClientTest` |

### Playtest log

- Use `PlaytestLog.event(player, type, data)`, as enchanting does from `SlotEnchantingMenu` and villages do from `Charters`, `Standing` and `QuestBoard`. Build `data` with `Snapshots.where(player)` and `PlaytestLog.item(stack)`.
- The existing `death` event already records where you died and why.
- New events:
  - `corpse_created`: corpse position and dimension, cause category, number of stacks, and the main items as `PlaytestLog.item` objects
  - `corpse_placement_failed`: items dropped instead
  - `corpse_collected`: collected or mined, seconds since death, distance from the death spot, stacks put back in their old slot, stacks dropped as leftovers
  - `corpse_broken`: when anyone other than the owner breaks it, if we ever allow that
- `worldEvent` could note corpses left untouched for a long time on server stop, so the dashboard can show abandoned corpses.

### Settings file

- `config/superawesomecraft/corpses.json`, built like `VillageConfig`:
  - a Gson `Settings` class with public fields and `LOWER_CASE_WITH_UNDERSCORES` naming
  - a `_readme` string and a `version` with `migrate()`
  - `check()` that throws on bad values, so a broken file keeps the previous settings
  - reloaded on server start (`reloadIfChanged`) and on `/reload` (`START_DATA_PACK_RELOAD`)
- Suggested fields:
  - `enabled`
  - `owner_only` (true)
  - `sneak_collect` (true)
  - `restore_slots` (true)
  - `location_in_chat`
  - `search_distance` (8)
  - `protect_void_deaths` and `protect_lava_deaths` (true)
- **View distance shouldn't go in this file.** The renderer runs on the client, so a server setting would need syncing. Keep 128 as a client constant, or sync it like `EnchantingRecipesSync`.

### Hardest parts

1. **Drawing the posed body**, especially armour on our own `PlayerModel` (route B).
2. **The droop geometry**, so limbs follow ledges without going through blocks.
3. **Placement edge cases**: lava lakes, the End, suffocation, two deaths at once.
4. **Aiming at a body bigger than its block.**

Capturing and restoring items is well-trodden and low-risk.

### Suggested order

1. **Server only, plain look.** Block, block entity, capture mixin, placement, restore and mine, owner-only, index, config, playtest events, game tests. Draw a stand-in (a vanilla player head or a plain box) so it's playable and testable straight away.
2. **Lying body with the skin.** A spike of route A to check armour and items, then route B with `PlayerModel`, view distance 128 and off-screen rendering.
3. **Poses by cause.** Categories, seeded splay, overlays, then extra parts (arrows first, since they're the most common death decoration).
4. **Droop and lowering**, with re-checks when neighbours change. Snow and water details.
5. **Body targeting and the outline.**
6. **Later:** locate, remote reclaim or teleport tools on top of the index.

## Sources

- Minecraft 26.3, decompiled with Fabric Loom `genSources` in `mod/` (Mojang names). Classes read:
  - `client/renderer/blockentity/BlockEntityRenderer`, `BlockEntityRendererProvider`, `BlockEntityRenderDispatcher`, `BlockEntityRenderers`, `SkullBlockRenderer`, `CopperGolemStatueBlockRenderer`, `state/BlockEntityRenderState`
  - `client/renderer/PlayerSkinRenderCache`
  - `client/model/player/PlayerModel`, `client/model/geom/ModelLayers`
  - `client/renderer/entity/player/AvatarRenderer`, `EntityRenderDispatcher`, `LivingEntityRenderer`, `state/AvatarRenderState`, `HumanoidRenderState`, `ArmedEntityRenderState`, `LivingEntityRenderState`, `layers/StuckInBodyLayer`
  - `client/renderer/item/ItemModelResolver`
  - `world/entity/decoration/Mannequin`
  - `world/item/component/ResolvableProfile`
  - `world/entity/LivingEntity` (`die`, `dropAllDeathLoot`), `world/entity/player/Player` (`dropEquipment`, `destroyVanishingCursedItems`, `getProfile`), `world/entity/player/Inventory`, `server/level/ServerPlayer` (`die`), `world/level/gamerules/GameRules`
  - `world/damagesource/DamageTypes`, `tags/DamageTypeTags`, `tags/BlockTags`
  - `world/level/block/entity/BlockEntity`, `HopperBlockEntity`, `world/level/block/piston/PistonBaseBlock`, `world/entity/item/ItemEntity`
- Fabric API 0.166.2+26.3 (pom and jars from our Gradle cache): `fabric-rendering-v1` 27.3.1 (`BlockEntityRendererRegistry`), `fabric-entity-events-v1` 6.0.4 (`ServerLivingEntityEvents`, `ServerPlayerEvents`), `fabric-object-builder-api-v1` 24.1.13 (`FabricBlockEntityTypeBuilder`). Source: https://github.com/FabricMC/fabric-api
- Universal Graves, https://github.com/Patbox/UniversalGraves at commit 7f7508e (3.13.0+26.3), and https://modrinth.com/mod/universal-graves:
  - [LivingEntityMixin][ug-mixin], [GraveUtils][ug-utils] (`createGrave`, `findGravePosition`), [VanillaInventoryMask][ug-mask], [GravesApi][ug-api], [GraveManager][ug-manager], [GraveBlock][ug-block], [ServerLevelMixin][ug-mayinteract], [EndPlatformFeatureMixin][ug-endplatform], [wither_immune and dragon_immune tags][ug-tags]
- Simple Corpse 1.8.0 jar, https://cdn.modrinth.com/data/l2IanFwi/versions/XDLbbcbt/simplecorpse-1.21.1-1.8.0.jar, and https://modrinth.com/mod/simple-corpse. Looked at with `javap -p` (class and method lists) and string constants only, for `CorpseRenderer`, `CorpseRenderTypes`, `CorpseCracks`, `CorpseBlock`, `CorpseBlockEntity`, `CorpseBodyShape`, `CorpseLimbDroop`, `CorpseDeathData`, `CorpseDeathEvents`, `CorpsePlacement`, `CorpseExplosions`, `CorpseTargeting` and `GameRendererMixin`. No code was decompiled or copied.
- Our own code: `mod/src/main/java/com/superawesomestuff/craft/playtest/PlaytestLog.java`, `PlaytestConfig.java`, `Snapshots.java`, `village/VillageConfig.java`, `village/VillageData.java`, `mixin/PlayerMixin.java`.

[ug-mixin]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/mixin/LivingEntityMixin.java
[ug-utils]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/other/GraveUtils.java
[ug-mask]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/other/VanillaInventoryMask.java
[ug-api]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/GravesApi.java
[ug-manager]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/grave/GraveManager.java
[ug-block]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/registry/GraveBlock.java
[ug-mayinteract]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/mixin/ServerLevelMixin.java
[ug-endplatform]: https://github.com/Patbox/UniversalGraves/blob/7f7508e/src/main/java/eu/pb4/graves/mixin/EndPlatformFeatureMixin.java
[ug-tags]: https://github.com/Patbox/UniversalGraves/tree/7f7508e/src/main/resources/data/minecraft/tags/block
