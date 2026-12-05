package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.beacon.BeaconConfig;
import com.superawesomestuff.craft.beacon.BeaconPower;
import com.superawesomestuff.craft.beacon.PowerBeacon;
import com.superawesomestuff.craft.beacon.Resistance;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** Run with {@code ./gradlew runGametest}. Covers docs/season-1/beacons/README.md. */
@SuppressWarnings("removal")
public class BeaconTests {
	private static final int HASTE = BeaconPower.index(MobEffects.HASTE);
	private static final int SPEED = BeaconPower.index(MobEffects.SPEED);
	private static final int NIGHT_VISION = BeaconPower.index(MobEffects.NIGHT_VISION);

	/** Fills a layer of the pyramid under a beacon at {@code beacon}: {@code step} 1 is the 3×3 right under it. */
	private static void layer(GameTestHelper helper, BlockPos beacon, int step, Block block) {
		for (int x = -step; x <= step; x++) {
			for (int z = -step; z <= step; z++) {
				helper.setBlock(beacon.offset(x, -step, z), block);
			}
		}
	}

	@GameTest
	public void theFirstEffectIsFreeEachStepCostsAHundredAndTheRestIsRange(GameTestHelper helper) {
		int cost = 100;
		helper.assertValueEqual(BeaconPower.cost(0, cost), 0, "nothing set");
		helper.assertValueEqual(BeaconPower.cost(1, cost), 0, "first effect is free");
		helper.assertValueEqual(BeaconPower.cost(3, cost), 200, "two more steps");
		helper.assertValueEqual(BeaconPower.range(164, 1, 20, cost), 184, "full iron, one effect");
		helper.assertValueEqual(BeaconPower.range(164, 2, 20, cost), 84, "full iron, two effects");
		helper.assertValueEqual(BeaconPower.range(272, 3, 20, cost), 92, "2-layer diamond with Haste III");

		List<Integer> steps = new ArrayList<>();
		helper.assertTrue(BeaconPower.add(steps, HASTE, 9, cost), "first effect on a 9-power pyramid");
		helper.assertFalse(BeaconPower.add(steps, HASTE, 9, cost), "Haste II needs 100");
		helper.assertTrue(BeaconPower.add(steps, HASTE, 328, cost), "Haste II on full gold");
		helper.assertTrue(BeaconPower.add(steps, HASTE, 328, cost), "Haste III");
		helper.assertTrue(BeaconPower.add(steps, SPEED, 328, cost), "and Speed I");
		helper.assertFalse(BeaconPower.add(steps, SPEED, 328, cost), "no power left for Speed II");
		helper.assertValueEqual(BeaconPower.range(328, steps.size(), 20, cost), 48, "full gold: Haste III and Speed I at 48");

		helper.assertTrue(BeaconPower.add(steps, NIGHT_VISION, 2000, cost), "Night Vision I");
		helper.assertFalse(BeaconPower.add(steps, NIGHT_VISION, 2000, cost), "Night Vision has only level I");

		// Losing power switches the latest steps off without forgetting them, and no new step goes on meanwhile.
		helper.assertValueEqual(BeaconPower.affordable(steps, 150, cost), 2, "150 power runs Haste II only");
		helper.assertValueEqual(BeaconPower.levels(steps, 2)[HASTE], 2, "Haste II running");
		helper.assertFalse(BeaconPower.add(steps, SPEED, 150, cost), "no new steps while some are off");

		helper.assertTrue(BeaconPower.remove(steps, HASTE), "take a Haste level off");
		helper.assertValueEqual(BeaconPower.levels(steps, steps.size())[HASTE], 2, "Haste II left");
		helper.assertFalse(BeaconPower.remove(steps, BeaconPower.index(MobEffects.STRENGTH)), "nothing to take off");
		helper.succeed();
	}

	@GameTest
	public void effectsAreBeneficialPotionEffectsPlusHasteAndScaleWithoutLimit(GameTestHelper helper) {
		helper.assertValueEqual(BeaconPower.EFFECTS.size(), 10, "ten effects");
		for (var effect : List.of(MobEffects.SPEED, MobEffects.HASTE, MobEffects.JUMP_BOOST, MobEffects.STRENGTH, MobEffects.RESISTANCE, MobEffects.REGENERATION)) {
			helper.assertValueEqual(BeaconPower.maxLevel(BeaconPower.index(effect)), BeaconPower.TOP_LEVEL, effect + " has no limit");
		}
		for (var effect : List.of(MobEffects.FIRE_RESISTANCE, MobEffects.NIGHT_VISION, MobEffects.INVISIBILITY, MobEffects.SLOW_FALLING)) {
			helper.assertValueEqual(BeaconPower.maxLevel(BeaconPower.index(effect)), 1, effect + " is level I only");
		}
		for (var effect : List.of(MobEffects.LUCK, MobEffects.WATER_BREATHING, MobEffects.HEALTH_BOOST, MobEffects.ABSORPTION, MobEffects.SATURATION, MobEffects.INSTANT_HEALTH,
			MobEffects.HERO_OF_THE_VILLAGE, MobEffects.CONDUIT_POWER, MobEffects.DOLPHINS_GRACE)) {
			helper.assertValueEqual(BeaconPower.index(effect), -1, effect + " isn't offered");
		}
		helper.succeed();
	}

	@GameTest
	public void blocksGivePowerByMaterialAndPyramidsCountMoreLayers(GameTestHelper helper) {
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.COPPER_BLOCK.weathering().unaffected().defaultBlockState()), 1, "copper");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.COPPER_BLOCK.waxed().oxidized().defaultBlockState()), 1, "waxed oxidised copper");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.CUT_COPPER.weathering().unaffected().defaultBlockState()), 0, "cut copper doesn't count");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.IRON_BLOCK.defaultBlockState()), 1, "iron");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.GOLD_BLOCK.defaultBlockState()), 2, "gold");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.EMERALD_BLOCK.defaultBlockState()), 4, "emerald");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.DIAMOND_BLOCK.defaultBlockState()), 8, "diamond");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.NETHERITE_BLOCK.defaultBlockState()), 32, "netherite");
		helper.assertValueEqual(BeaconPower.blockPower(Blocks.STONE.defaultBlockState()), 0, "stone");
		helper.assertValueEqual(BeaconConfig.get().maxLayers, 6, "six layers by default");

		BlockPos beacon = new BlockPos(3, 4, 3);
		layer(helper, beacon, 1, Blocks.DIAMOND_BLOCK);
		layer(helper, beacon, 2, Blocks.COPPER_BLOCK.weathering().exposed());
		helper.setBlock(beacon.offset(-2, -2, -2), Blocks.GOLD_BLOCK);
		layer(helper, beacon, 3, Blocks.IRON_BLOCK);
		helper.setBlock(beacon.offset(3, -3, 3), Blocks.STONE);
		BlockPos at = helper.absolutePos(beacon);
		BeaconPower.Pyramid pyramid = BeaconPower.scan(helper.getLevel(), at.getX(), at.getY(), at.getZ());
		helper.assertValueEqual(pyramid.layers(), 2, "the third layer has a stone gap");
		helper.assertValueEqual(pyramid.power(), 9 * 8 + 24 + 2, "9 diamond, 24 copper and 1 gold");
		helper.succeed();
	}

	@GameTest(maxTicks = 400)
	public void aBeaconGivesItsSetupToPlayersInRange(GameTestHelper helper) {
		BlockPos beacon = new BlockPos(3, 2, 3);
		layer(helper, beacon, 1, Blocks.NETHERITE_BLOCK);
		helper.setBlock(beacon, Blocks.BEACON);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos stand = helper.absolutePos(new BlockPos(3, 2, 6));
		player.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
		PowerBeacon power = (PowerBeacon) helper.getBlockEntity(beacon, BeaconBlockEntity.class);
		helper.succeedWhen(() -> {
			helper.assertValueEqual(power.superawesomecraft$power(), 288, "a 3x3 of netherite is 288 power");
			if (power.superawesomecraft$steps().isEmpty()) {
				helper.assertTrue(power.superawesomecraft$click(player, HASTE, true), "Haste I");
				helper.assertTrue(power.superawesomecraft$click(player, HASTE, true), "Haste II");
				helper.assertTrue(power.superawesomecraft$click(player, HASTE, true), "Haste III");
				helper.assertTrue(power.superawesomecraft$click(player, NIGHT_VISION, false) == false, "nothing to take off");
				helper.assertFalse(power.superawesomecraft$click(player, SPEED, true), "only 88 left: no Speed");
			}
			MobEffectInstance haste = player.getEffect(MobEffects.HASTE);
			helper.assertTrue(haste != null && haste.getAmplifier() == 2, "the player has Haste III, has " + haste);
		});
	}

	@GameTest
	public void resistanceMultipliesAndNeverReachesImmunity(GameTestHelper helper) {
		helper.assertValueEqual(Resistance.damageAfter(10, 1), 8.0F, "level I is vanilla's 20%");
		helper.assertTrue(Math.abs(Resistance.damageAfter(10, 3) - 5.12F) < 1e-4, "level III takes 48.8% off");
		helper.assertTrue(Resistance.damageAfter(10, 5) > 3.2F, "level V still lets a third through");
		helper.assertTrue(Resistance.damageAfter(10, 20) > 0, "level XX isn't immunity");

		Pig pig = EntityTypes.PIG.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), EntitySpawnReason.COMMAND);
		helper.assertTrue(pig != null, "a pig");
		pig.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 4));
		pig.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 5);
		helper.assertTrue(Math.abs(pig.getHealth() - (10 - 5 * 0.32768F)) < 1e-3, "Resistance V takes 67% off, health " + pig.getHealth());
		helper.succeed();
	}

	@GameTest
	public void oldBeaconsKeepTheirEffects(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		helper.setBlock(at, Blocks.BEACON);
		BeaconBlockEntity beacon = helper.getBlockEntity(at, BeaconBlockEntity.class);
		CompoundTag tag = new CompoundTag();
		tag.putString("primary_effect", "minecraft:speed");
		tag.putString("secondary_effect", "minecraft:speed");
		beacon.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		helper.assertValueEqual(((PowerBeacon) beacon).superawesomecraft$steps(), List.of(SPEED, SPEED), "Speed II becomes two Speed steps");

		CompoundTag saved = beacon.saveWithoutMetadata(helper.getLevel().registryAccess());
		helper.assertTrue(saved.contains("superawesomecraft:beacon_steps"), "steps are saved");
		BeaconBlockEntity copy = new BeaconBlockEntity(beacon.getBlockPos(), beacon.getBlockState());
		copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.assertValueEqual(((PowerBeacon) copy).superawesomecraft$steps(), List.of(SPEED, SPEED), "and loaded back");
		helper.succeed();
	}

	@GameTest
	public void settingsAreChecked(GameTestHelper helper) {
		BeaconConfig.Settings defaults = BeaconConfig.fromJson(BeaconConfig.toJson(new BeaconConfig.Settings()));
		helper.assertValueEqual(defaults.blockPower.get("minecraft:netherite_block"), 32, "netherite default");
		helper.assertValueEqual(defaults.stepCost, 100, "step cost default");
		helper.assertValueEqual(defaults.baseRange, 20, "base range default");
		boolean threw = false;
		try {
			BeaconConfig.fromJson("{\"max_layers\": 0}");
		} catch (IllegalArgumentException e) {
			threw = true;
		}
		helper.assertTrue(threw, "0 layers is refused");
		helper.succeed();
	}

	@GameTest
	public void placingABeaconRecordsWhoPlacedIt(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEACON));
		helper.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
		BlockPos floor = helper.absolutePos(new BlockPos(2, 0, 2));
		List<com.google.gson.JsonObject> events = new java.util.concurrent.CopyOnWriteArrayList<>();
		java.util.function.Consumer<com.google.gson.JsonObject> listener = line -> {
			if (line.has("type") && line.get("type").getAsString().equals("beacon_placed")) {
				events.add(line);
			}
		};
		com.superawesomestuff.craft.playtest.PlaytestLog.addListener(listener);
		try {
			net.minecraft.world.item.Items.BEACON.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
				new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false)));
		} finally {
			com.superawesomestuff.craft.playtest.PlaytestLog.removeListener(listener);
		}
		helper.assertValueEqual(events.size(), 1, "one beacon_placed event");
		helper.assertValueEqual(events.get(0).get("player").getAsString(), player.getUUID().toString(), "who placed it");
		PowerBeacon beacon = (PowerBeacon) helper.getBlockEntity(new BlockPos(2, 1, 2), BeaconBlockEntity.class);
		helper.assertValueEqual(beacon.superawesomecraft$placer(), player.getUUID(), "the beacon remembers its placer");
		helper.succeed();
	}
}
