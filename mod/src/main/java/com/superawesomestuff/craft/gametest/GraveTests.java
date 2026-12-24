package com.superawesomestuff.craft.gametest;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.grave.GraveBlock;
import com.superawesomestuff.craft.grave.GraveBlockEntity;
import com.superawesomestuff.craft.grave.GraveCause;
import com.superawesomestuff.craft.grave.GraveConfig;
import com.superawesomestuff.craft.grave.GraveIndex;
import com.superawesomestuff.craft.grave.GravePlacement;
import com.superawesomestuff.craft.grave.Graves;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers docs/season-1/graves/README.md. */
public class GraveTests {
	private static final int HEAD = 39, CHEST = 38, OFFHAND = 40;

	/** A stone floor across the test area at y 0. */
	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
	}

	/** A survival player standing at {@code at} (relative). */
	@SuppressWarnings("removal")
	private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = false;
		player.getAbilities().invulnerable = false;
		Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(at));
		player.snapTo(pos.x, pos.y, pos.z, 0, 0);
		return player;
	}

	private static void kill(ServerPlayer player, DamageSource source) {
		player.setHealth(0);
		player.die(source);
	}

	private static DamageSource generic(GameTestHelper helper) {
		return helper.getLevel().damageSources().generic();
	}

	private static GraveBlockEntity graveAt(GameTestHelper helper, BlockPos relative) {
		helper.assertBlockPresent(Graves.BLOCK, relative);
		return (GraveBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
	}

	private static ItemStack enchanted(GameTestHelper helper, net.minecraft.world.item.Item item, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
		ItemStack stack = new ItemStack(item);
		stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), 1);
		return stack;
	}

	private static List<JsonObject> recording(Player player, Runnable body) {
		List<JsonObject> events = new CopyOnWriteArrayList<>();
		String id = player.getUUID().toString();
		Consumer<JsonObject> listener = line -> {
			if (line.has("player") && id.equals(line.get("player").getAsString())) {
				events.add(line);
			}
		};
		PlaytestLog.addListener(listener);
		try {
			body.run();
		} finally {
			PlaytestLog.removeListener(listener);
		}
		return events;
	}

	@GameTest
	public void everythingGoesIntoTheGraveAndBackIntoItsSlot(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		Inventory inventory = player.getInventory();
		inventory.setSelectedSlot(0);
		inventory.setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
		inventory.setItem(7, new ItemStack(Items.COBBLESTONE, 40));
		inventory.setItem(20, new ItemStack(Items.TORCH, 12));
		inventory.setItem(HEAD, new ItemStack(Items.IRON_HELMET));
		inventory.setItem(OFFHAND, new ItemStack(Items.SHIELD));
		inventory.setItem(3, enchanted(helper, Items.IRON_SWORD, Enchantments.VANISHING_CURSE));

		List<JsonObject> events = recording(player, () -> kill(player, generic(helper)));

		GraveBlockEntity grave = graveAt(helper, new BlockPos(4, 1, 4));
		helper.assertValueEqual(grave.stackCount(), 5, "stacks in the grave (the vanishing sword isn't kept)");
		helper.assertValueEqual(grave.owner(), player.getUUID(), "owner");
		helper.assertTrue(grave.worn(GraveBlockEntity.WORN_HEAD).is(Items.IRON_HELMET), "the body wears the helmet");
		helper.assertTrue(grave.worn(GraveBlockEntity.WORN_MAINHAND).is(Items.DIAMOND_PICKAXE), "the pickaxe lies beside the body");
		helper.assertTrue(grave.worn(GraveBlockEntity.WORN_OFFHAND).is(Items.SHIELD), "the body holds the shield");
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (slot != 3) {
				helper.assertTrue(inventory.getItem(slot).isEmpty(), "slot " + slot + " should be empty after death");
			}
		}
		helper.assertItemEntityNotPresent(Items.COBBLESTONE);
		helper.assertTrue(events.stream().anyMatch(e -> e.get("type").getAsString().equals("grave_created")), "grave_created is logged");

		// Back to life: the vanishing sword is gone (vanilla destroyed it), and collecting puts everything back.
		inventory.setItem(3, ItemStack.EMPTY);
		Graves.collect(player, helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 4)), grave);
		helper.assertTrue(inventory.getItem(0).is(Items.DIAMOND_PICKAXE), "pickaxe back in slot 0");
		helper.assertValueEqual(inventory.getItem(7).getCount(), 40, "cobblestone back in slot 7");
		helper.assertTrue(inventory.getItem(20).is(Items.TORCH), "torches back in slot 20");
		helper.assertTrue(inventory.getItem(HEAD).is(Items.IRON_HELMET), "helmet back on");
		helper.assertTrue(inventory.getItem(OFFHAND).is(Items.SHIELD), "shield back in the offhand");
		helper.assertBlockNotPresent(Graves.BLOCK, new BlockPos(4, 1, 4));
		helper.succeed();
	}

	@GameTest
	public void whatDoesntFitDropsForTheOwnerOnly(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
		kill(player, generic(helper));
		GraveBlockEntity grave = graveAt(helper, new BlockPos(4, 1, 4));
		// Respawned with a full inventory.
		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		Graves.collect(player, helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 4)), grave);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3),
			item -> item.getItem().is(Items.DIAMOND));
		helper.assertValueEqual(drops.size(), 1, "the diamonds drop at the owner's feet");
		helper.assertValueEqual(drops.getFirst().getItem().getCount(), 5, "all five");
		Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
		drops.getFirst().playerTouch(stranger);
		helper.assertFalse(drops.getFirst().isRemoved(), "a stranger can't pick them up");
		helper.assertValueEqual(stranger.getInventory().countItem(Items.DIAMOND), 0, "the stranger got nothing");
		helper.succeed();
	}

	@GameTest
	public void onlyTheOwnerCanMineIt(GameTestHelper helper) {
		floor(helper);
		ServerPlayer owner = player(helper, new BlockPos(4, 1, 4));
		owner.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(owner, generic(helper));
		BlockPos pos = helper.absolutePos(new BlockPos(4, 1, 4));
		var state = helper.getLevel().getBlockState(pos);
		Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertValueEqual(state.getDestroyProgress(stranger, helper.getLevel(), pos), 0.0F, "a stranger can't even start mining");
		helper.assertTrue(state.getDestroyProgress(owner, helper.getLevel(), pos) > 0.0F, "the owner can mine it");
		helper.assertTrue(Graves.canOpen(helper.makeMockPlayer(GameType.CREATIVE), graveAt(helper, new BlockPos(4, 1, 4))), "creative players can clear graves");
		helper.succeed();
	}

	@GameTest
	public void breakingItSpillsEverything(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.getInventory().setItem(0, new ItemStack(Items.GOLD_INGOT, 9));
		player.getInventory().setItem(1, new ItemStack(Items.BREAD, 3));
		kill(player, generic(helper));
		helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(4, 1, 4)), true, player);
		helper.assertItemEntityPresent(Items.GOLD_INGOT);
		helper.assertItemEntityPresent(Items.BREAD);
		helper.assertBlockNotPresent(Graves.BLOCK, new BlockPos(4, 1, 4));
		helper.succeed();
	}

	@GameTest
	public void keepInventoryMakesNoGrave(GameTestHelper helper) {
		floor(helper);
		ServerLevel level = helper.getLevel();
		boolean before = level.getGameRules().get(GameRules.KEEP_INVENTORY);
		level.getGameRules().set(GameRules.KEEP_INVENTORY, true, level.getServer());
		try {
			ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
			player.getInventory().setItem(0, new ItemStack(Items.APPLE));
			kill(player, generic(helper));
			helper.assertBlockNotPresent(Graves.BLOCK, new BlockPos(4, 1, 4));
			helper.assertTrue(player.getInventory().getItem(0).is(Items.APPLE), "the apple is kept");
		} finally {
			level.getGameRules().set(GameRules.KEEP_INVENTORY, before, level.getServer());
		}
		helper.succeed();
	}

	@GameTest
	public void anEmptyInventoryMakesNoGrave(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		kill(player, generic(helper));
		helper.assertBlockNotPresent(Graves.BLOCK, new BlockPos(4, 1, 4));
		helper.succeed();
	}

	@GameTest
	public void twoDeathsInOneSpotMakeTwoGraves(GameTestHelper helper) {
		floor(helper);
		ServerPlayer first = player(helper, new BlockPos(4, 1, 4));
		ServerPlayer second = player(helper, new BlockPos(4, 1, 4));
		first.getInventory().setItem(0, new ItemStack(Items.APPLE));
		second.getInventory().setItem(0, new ItemStack(Items.CARROT));
		kill(first, generic(helper));
		kill(second, generic(helper));
		GraveBlockEntity one = graveAt(helper, new BlockPos(4, 1, 4));
		helper.assertValueEqual(one.owner(), first.getUUID(), "the first grave is the first player's");
		int graves = 0;
		for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(7, 5, 7)))) {
			if (helper.getLevel().getBlockState(pos).is(Graves.BLOCK)) {
				graves++;
			}
		}
		helper.assertValueEqual(graves, 2, "graves");
		helper.succeed();
	}

	@GameTest
	public void neverReplacesABlock(GameTestHelper helper) {
		floor(helper);
		// Suffocated inside a wall two blocks high.
		helper.setBlock(4, 1, 4, Blocks.STONE);
		helper.setBlock(4, 2, 4, Blocks.STONE);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, generic(helper));
		helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 1, 4));
		helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 2, 4));
		graveAt(helper, new BlockPos(4, 3, 4));
		helper.succeed();
	}

	@GameTest
	public void aGraveFloatsOnTopOfLava(GameTestHelper helper) {
		floor(helper);
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(4, y, 4, Blocks.LAVA);
		}
		BlockPos spot = GravePlacement.find(helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 4)), 8, true, true);
		helper.assertValueEqual(spot, helper.absolutePos(new BlockPos(4, 4, 4)), "the first space above the lava");
		helper.succeed();
	}

	@GameTest
	public void aGraveSinksThroughAirAndWaterButNotOntoPlants(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(2, 1, 2, Blocks.WATER);
		helper.setBlock(2, 2, 2, Blocks.WATER);
		BlockPos inWater = GravePlacement.find(helper.getLevel(), helper.absolutePos(new BlockPos(2, 5, 2)), 8, true, true);
		helper.assertValueEqual(inWater, helper.absolutePos(new BlockPos(2, 1, 2)), "on the bottom of the water");
		helper.setBlock(5, 1, 5, Blocks.SHORT_GRASS);
		BlockPos onGrass = GravePlacement.find(helper.getLevel(), helper.absolutePos(new BlockPos(5, 4, 5)), 8, true, true);
		helper.assertValueEqual(onGrass, helper.absolutePos(new BlockPos(5, 2, 5)), "resting on the grass, not replacing it");
		helper.succeed();
	}

	@GameTest
	public void aGraveInWaterIsWaterlogged(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(4, 1, 4, Blocks.WATER);
		helper.setBlock(4, 2, 4, Blocks.WATER);
		ServerPlayer player = player(helper, new BlockPos(4, 2, 4));
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, helper.getLevel().damageSources().drown());
		GraveBlockEntity grave = graveAt(helper, new BlockPos(4, 1, 4));
		helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 4)).getValue(GraveBlock.WATERLOGGED), "waterlogged");
		helper.assertValueEqual(grave.cause(), GraveCause.DROWN, "cause");
		helper.assertFalse(grave.onBack(), "a drowned body lies face down");
		helper.succeed();
	}

	@GameTest
	public void explosionsCantBreakIt(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, generic(helper));
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 1.5, 3.5));
		helper.getLevel().explode(null, at.x, at.y, at.z, 4.0F, Level.ExplosionInteraction.TNT);
		graveAt(helper, new BlockPos(4, 1, 4));
		helper.succeed();
	}

	@GameTest
	public void hoppersCantTouchIt(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 2, 4));
		helper.setBlock(4, 1, 4, Blocks.HOPPER);
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, generic(helper));
		graveAt(helper, new BlockPos(4, 2, 4));
		helper.runAfterDelay(20, () -> {
			HopperBlockEntity hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(4, 1, 4)));
			helper.assertTrue(hopper.isEmpty(), "the hopper took nothing");
			helper.assertValueEqual(graveAt(helper, new BlockPos(4, 2, 4)).stackCount(), 1, "the apple is still in the grave");
			helper.succeed();
		});
	}

	@GameTest
	public void limbsDroopOverALedgeAndTheBodySitsOnASlab(GameTestHelper helper) {
		floor(helper);
		// A slab to lie on, at the edge of a drop: everything past z 4 is open air above a deep hole.
		for (int x = 0; x < 8; x++) {
			for (int z = 3; z < 8; z++) {
				helper.setBlock(x, 0, z, Blocks.AIR);
			}
		}
		helper.setBlock(4, 0, 4, Blocks.STONE);
		helper.setBlock(4, 1, 4, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
		ServerPlayer player = player(helper, new BlockPos(4, 2, 4));
		// Facing north (yaw 180): the head points north (toward the floor), the legs south over the drop.
		player.setYRot(180);
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, generic(helper));
		GraveBlockEntity grave = graveAt(helper, new BlockPos(4, 2, 4));
		helper.assertValueEqual(grave.lowered(), 0.5F, "on a bottom slab the body sits half a block down");
		helper.assertTrue(grave.droop(GraveBlockEntity.RIGHT_LEG) > 30, "the legs hang over the drop, got " + grave.droop(GraveBlockEntity.RIGHT_LEG));
		helper.assertFalse(grave.floating(), "it isn't floating");
		helper.succeed();
	}

	@GameTest
	public void inA1x1HoleTheHeadAndLegsFoldUpTheWalls(GameTestHelper helper) {
		floor(helper);
		for (int x = 3; x <= 5; x++) {
			for (int z = 3; z <= 5; z++) {
				for (int y = 1; y <= 2; y++) {
					if (x != 4 || z != 4) {
						helper.setBlock(x, y, z, Blocks.STONE);
					}
				}
			}
		}
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.setYRot(90);
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, generic(helper));
		GraveBlockEntity grave = graveAt(helper, new BlockPos(4, 1, 4));
		helper.assertTrue(grave.droop(GraveBlockEntity.LEFT_LEG) < -30, "the legs fold up the wall, got " + grave.droop(GraveBlockEntity.LEFT_LEG));
		helper.assertTrue(grave.droop(GraveBlockEntity.HEAD) < 0, "the head tilts up against the wall, got " + grave.droop(GraveBlockEntity.HEAD));
		helper.succeed();
	}

	@GameTest
	public void theCauseOfDeathSetsThePose(GameTestHelper helper) {
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		var sources = helper.getLevel().damageSources();
		pose(helper, player, GraveCause.NONE, sources.inWall());
		pose(helper, player, GraveCause.ARROW, sources.source(DamageTypes.ARROW));
		pose(helper, player, GraveCause.STING, sources.sting(null));
		pose(helper, player, GraveCause.FREEZE, sources.freeze());
		pose(helper, player, GraveCause.WITHER, sources.wither(), sources.source(DamageTypes.WITHER_SKULL));
		pose(helper, player, GraveCause.FIRE, sources.onFire(), sources.hotFloor(), sources.lava(), sources.lightningBolt());
		pose(helper, player, GraveCause.DROWN, sources.drown());
		pose(helper, player, GraveCause.FALL, sources.fall(), sources.flyIntoWall(), sources.source(DamageTypes.MACE_SMASH));
		pose(helper, player, GraveCause.EXPLOSION, sources.source(DamageTypes.EXPLOSION));
		pose(helper, player, GraveCause.CACTUS, sources.cactus());
		pose(helper, player, GraveCause.BERRY, sources.sweetBerryBush());
		pose(helper, player, GraveCause.DRIPSTONE, sources.stalagmite(), sources.fallingStalactite(player));
		pose(helper, player, GraveCause.CRUSHED, sources.source(DamageTypes.FALLING_ANVIL), sources.source(DamageTypes.FALLING_BLOCK));
		pose(helper, player, GraveCause.SLIME, sources.mobAttack(EntityTypes.SLIME.create(helper.getLevel(), EntitySpawnReason.COMMAND)));
		pose(helper, player, GraveCause.MAGMA, sources.mobAttack(EntityTypes.MAGMA_CUBE.create(helper.getLevel(), EntitySpawnReason.COMMAND)));
		pose(helper, player, GraveCause.ATTACK, sources.mobAttack(EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.COMMAND)));

		// What the player was suffering from counts too.
		player.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
		pose(helper, player, GraveCause.WITHER, sources.inWall());
		player.setArrowCount(1);
		pose(helper, player, GraveCause.ARROW, sources.inWall());
		player.setTicksFrozen(player.getTicksRequiredToFreeze());
		pose(helper, player, GraveCause.FREEZE, sources.inWall());

		// And the grave gets it.
		floor(helper);
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, sources.fallingStalactite(player));
		helper.assertValueEqual(graveAt(helper, new BlockPos(4, 1, 4)).cause(), GraveCause.DRIPSTONE, "the grave's cause");
		helper.succeed();
	}

	private static void pose(GameTestHelper helper, ServerPlayer player, GraveCause expected, DamageSource... deaths) {
		for (DamageSource death : deaths) {
			helper.assertValueEqual(GraveCause.of(player, death), expected, "pose for " + death.getMsgId());
		}
	}

	@GameTest
	public void aVoidDeathLeavesTheGraveAtTheBottomOfTheWorld(GameTestHelper helper) {
		ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		// The test server's worlds are all flat, so make a hole down to the void.
		BlockPos bottom = new BlockPos(5000, end.getMinY(), 5000);
		for (int y = 0; y < 8; y++) {
			end.setBlockAndUpdate(bottom.above(y), Blocks.AIR.defaultBlockState());
		}
		player.teleportTo(end, 5000.5, -70, 5000.5, Set.of(), 0, 0, false);
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, end.damageSources().fellOutOfWorld());
		helper.assertTrue(end.getBlockEntity(bottom) instanceof GraveBlockEntity grave && grave.stackCount() == 1 && grave.floating(),
			"a floating grave with the apple in it at " + bottom);
		end.removeBlock(bottom, false);
		helper.succeed();
	}

	@GameTest
	public void aGraveOnStairsOrLavaDoesntReplaceThem(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(2, 1, 2, Blocks.STONE_STAIRS);
		ServerPlayer onStairs = player(helper, new BlockPos(2, 1, 2));
		onStairs.snapTo(onStairs.getX(), onStairs.getY() + 0.5, onStairs.getZ(), 0, 0);
		onStairs.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(onStairs, generic(helper));
		helper.assertBlockPresent(Blocks.STONE_STAIRS, new BlockPos(2, 1, 2));
		graveAt(helper, new BlockPos(2, 2, 2));

		helper.setBlock(5, 1, 5, Blocks.LAVA);
		ServerPlayer inLava = player(helper, new BlockPos(5, 1, 5));
		inLava.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(inLava, helper.getLevel().damageSources().lava());
		GraveBlockEntity grave = graveAt(helper, new BlockPos(5, 2, 5));
		helper.assertTrue(grave.floating(), "a body on lava lies flat");
		helper.assertValueEqual(grave.cause(), GraveCause.FIRE, "cause");
		helper.succeed();
	}

	@GameTest
	public void playersGamesAreNeverToldWhatsInside(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.getInventory().setItem(HEAD, new ItemStack(Items.IRON_HELMET));
		player.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 5));
		kill(player, generic(helper));
		String sent = graveAt(helper, new BlockPos(4, 1, 4)).getUpdateTag(helper.getLevel().registryAccess()).toString();
		helper.assertTrue(sent.contains("iron_helmet"), "what the body wears is sent");
		helper.assertFalse(sent.contains("diamond"), "the rest isn't, got " + sent);
		helper.succeed();
	}

	@GameTest
	public void theIndexKnowsEveryGraveUntilItsGone(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.getInventory().setItem(0, new ItemStack(Items.APPLE));
		kill(player, generic(helper));
		GraveIndex index = GraveIndex.get(helper.getLevel().getServer());
		helper.assertValueEqual(index.of(player.getUUID()).size(), 1, "one grave listed");
		Graves.collect(player, helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 4)), graveAt(helper, new BlockPos(4, 1, 4)));
		helper.assertValueEqual(index.of(player.getUUID()).size(), 0, "gone once collected");
		helper.succeed();
	}

	@GameTest
	public void gravesCanBeTurnedOff(GameTestHelper helper) {
		floor(helper);
		GraveConfig.Settings before = GraveConfig.get();
		GraveConfig.Settings off = new GraveConfig.Settings();
		off.enabled = false;
		GraveConfig.install(off);
		try {
			ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
			player.getInventory().setItem(0, new ItemStack(Items.APPLE));
			kill(player, generic(helper));
			helper.assertBlockNotPresent(Graves.BLOCK, new BlockPos(4, 1, 4));
			helper.assertItemEntityPresent(Items.APPLE);
		} finally {
			GraveConfig.install(before);
		}
		helper.succeed();
	}

	@GameTest
	public void theCursorItemGoesIntoTheGraveToo(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		player.containerMenu.setCarried(new ItemStack(Items.EMERALD, 7));
		kill(player, generic(helper));
		GraveBlockEntity grave = graveAt(helper, new BlockPos(4, 1, 4));
		helper.assertValueEqual(grave.stackCount(), 1, "the emeralds on the cursor");
		helper.assertTrue(player.containerMenu.getCarried().isEmpty(), "nothing left on the cursor to drop");
		helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "nothing dropped");
		helper.succeed();
	}
}
