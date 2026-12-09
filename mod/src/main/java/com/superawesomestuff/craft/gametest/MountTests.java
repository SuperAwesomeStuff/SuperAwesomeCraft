package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.mount.MountStats;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Run with {@code ./gradlew runGametest}. Covers the horses part of docs/season-1/getting-around/README.md. */
@SuppressWarnings("removal")
public class MountTests {
	private static final double EPSILON = 1e-6;

	@SuppressWarnings("removal")
	private static <T extends AbstractHorse> T spawn(GameTestHelper helper, EntityType<T> type) {
		T mount = type.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), EntitySpawnReason.SPAWN_ITEM_USE);
		helper.assertTrue(mount != null, "spawned");
		return mount;
	}

	private static double speed(AbstractHorse horse) {
		return horse.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
	}

	private static double jump(AbstractHorse horse) {
		return horse.getAttributeBaseValue(Attributes.JUMP_STRENGTH);
	}

	@GameTest
	public void wildHorsesAreNeverUnderTheFloor(GameTestHelper helper) {
		double slowest = 1, fastest = 0, lowest = 1, sum = 0;
		int count = 200;
		for (int i = 0; i < count; i++) {
			Horse horse = spawn(helper, EntityTypes.HORSE);
			slowest = Math.min(slowest, speed(horse));
			fastest = Math.max(fastest, speed(horse));
			lowest = Math.min(lowest, jump(horse));
			helper.assertTrue(jump(horse) <= MountStats.MAX_JUMP + EPSILON, "jump under the ceiling");
			sum += speed(horse);
			horse.discard();
		}
		helper.assertTrue(slowest >= MountStats.MIN_SPEED - EPSILON, "slowest wild horse " + slowest + " is at least the floor");
		helper.assertTrue(fastest <= MountStats.MAX_SPEED + EPSILON, "fastest " + fastest + " under the ceiling");
		helper.assertTrue(lowest >= MountStats.MIN_JUMP - EPSILON, "lowest jump " + lowest + " is at least the floor");
		double average = sum / count * MountStats.BLOCKS_PER_SECOND;
		helper.assertTrue(average > 10 && average < 12, "average wild horse " + average + " blocks a second is about 11");
		helper.succeed();
	}

	@GameTest
	public void donkeysAndMulesStartAtTheFloorAndLlamasStayVanilla(GameTestHelper helper) {
		for (EntityType<? extends AbstractHorse> type : java.util.List.of(EntityTypes.DONKEY, EntityTypes.MULE)) {
			AbstractHorse mount = spawn(helper, type);
			helper.assertValueEqual(speed(mount), MountStats.MIN_SPEED, "speed of " + type);
			helper.assertValueEqual(jump(mount), MountStats.MIN_JUMP, "jump of " + type);
		}
		Llama llama = spawn(helper, EntityTypes.LLAMA);
		helper.assertValueEqual(jump(llama), 0.5, "llama jump");
		helper.succeed();
	}

	@GameTest
	public void donkeysCanBeBredPastTheirStartAndFoalsStayInRange(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Donkey a = spawn(helper, EntityTypes.DONKEY);
		Donkey b = spawn(helper, EntityTypes.DONKEY);
		double best = 0;
		for (int i = 0; i < 300; i++) {
			AbstractHorse foal = (AbstractHorse) a.getBreedOffspring(level, b);
			helper.assertTrue(foal != null, "a foal");
			helper.assertTrue(speed(foal) >= MountStats.MIN_SPEED - EPSILON && speed(foal) <= MountStats.MAX_SPEED + EPSILON, "foal speed in range: " + speed(foal));
			helper.assertTrue(jump(foal) >= MountStats.MIN_JUMP - EPSILON && jump(foal) <= MountStats.MAX_JUMP + EPSILON, "foal jump in range: " + jump(foal));
			double health = foal.getAttributeBaseValue(Attributes.MAX_HEALTH);
			helper.assertTrue(health >= MountStats.MIN_HEALTH - EPSILON && health <= MountStats.MAX_HEALTH + EPSILON, "foal health in range: " + health);
			best = Math.max(best, speed(foal));
		}
		// From two floor donkeys, foals reach above the floor (vanilla's spread of the old range barely moved them).
		helper.assertTrue(best * MountStats.BLOCKS_PER_SECOND > 8.2, "best donkey foal " + best * MountStats.BLOCKS_PER_SECOND + " blocks a second");
		helper.succeed();
	}

	@GameTest
	public void foalsCentreOnTheirBetterParent(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Horse a = spawn(helper, EntityTypes.HORSE);
		Horse b = spawn(helper, EntityTypes.HORSE);
		a.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
		b.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25);
		double sum = 0;
		int better = 0, count = 400;
		for (int i = 0; i < count; i++) {
			AbstractHorse foal = (AbstractHorse) a.getBreedOffspring(level, b);
			sum += speed(foal);
			if (speed(foal) > 0.3) {
				better++;
			}
		}
		double average = sum / count;
		helper.assertTrue(Math.abs(average - 0.3) < 0.01, "foals average near the better parent, not the pair: " + average);
		helper.assertTrue(better > count * 3 / 10 && better < count * 7 / 10, "about half beat the better parent: " + better);
		helper.succeed();
	}

	@GameTest
	public void plainCarrotsAndApplesBreedTamedAdults(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = false;
		for (ItemStack food : new ItemStack[] {new ItemStack(Items.CARROT, 2), new ItemStack(Items.APPLE, 2)}) {
			Horse horse = spawn(helper, EntityTypes.HORSE);
			horse.setTamed(true);
			horse.setHealth(horse.getMaxHealth());
			player.setItemInHand(InteractionHand.MAIN_HAND, food);
			horse.fedFood(player, food);
			helper.assertTrue(horse.isInLove(), "a tamed adult fed " + food.getItem() + " is ready to breed");
			helper.assertValueEqual(food.getCount(), 1, "one " + food.getItem() + " eaten");
			Horse wild = spawn(helper, EntityTypes.HORSE);
			wild.fedFood(player, food);
			helper.assertFalse(wild.isInLove(), "an untamed horse isn't ready to breed");
		}
		helper.succeed();
	}

	@GameTest
	public void mountsSavedUnderTheFloorAreLiftedOnLoad(GameTestHelper helper) {
		Donkey old = spawn(helper, EntityTypes.DONKEY);
		old.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.5);
		old.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.15);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		old.saveWithoutId(output);
		Donkey loaded = EntityTypes.DONKEY.create(helper.getLevel(), EntitySpawnReason.LOAD);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
		helper.assertValueEqual(jump(loaded), MountStats.MIN_JUMP, "jump lifted");
		helper.assertValueEqual(speed(loaded), MountStats.MIN_SPEED, "speed lifted");
		helper.succeed();
	}

	@GameTest
	public void aRiddenHorsePassesThroughLeavesAndNothingElseDoes(GameTestHelper helper) {
		BlockPos leaves = new BlockPos(4, 2, 4);
		helper.setBlock(leaves, Blocks.OAK_LEAVES);
		BlockState state = helper.getBlockState(leaves);
		BlockPos abs = helper.absolutePos(leaves);
		Horse horse = spawn(helper, EntityTypes.HORSE);
		horse.setTamed(true);
		horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		helper.assertFalse(state.getCollisionShape(helper.getLevel(), abs, CollisionContext.of(horse)).isEmpty(), "leaves are solid to a horse nobody rides");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = horse.position();
		player.snapTo(at.x, at.y, at.z, 0, 0);
		helper.assertTrue(player.startRiding(horse), "mounted");
		helper.assertTrue(horse.getControllingPassenger() == player, "the player steers");
		helper.assertTrue(state.getCollisionShape(helper.getLevel(), abs, CollisionContext.of(horse)).isEmpty(), "leaves let a ridden horse through");
		helper.assertTrue(state.getVisualShape(helper.getLevel(), abs, CollisionContext.of(player)).isEmpty(), "the rider's camera passes through leaves");
		ServerPlayer walker = helper.makeMockServerPlayerInLevel();
		helper.assertFalse(state.getCollisionShape(helper.getLevel(), abs, CollisionContext.of(walker)).isEmpty(), "leaves are solid to a player on foot");
		helper.assertFalse(helper.getBlockState(leaves).getCollisionShape(helper.getLevel(), abs, CollisionContext.empty()).isEmpty(), "and to everything else");
		helper.succeed();
	}

	@GameTest
	public void aSaddledHorseNobodyRidesStaysPut(GameTestHelper helper) {
		Horse horse = spawn(helper, EntityTypes.HORSE);
		horse.setTamed(true);
		var stroll = new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(horse, 0.7);
		stroll.trigger();
		helper.assertFalse(MountStats.staysPut(horse), "an unsaddled horse roams");
		horse.setItemSlot(net.minecraft.world.entity.EquipmentSlot.SADDLE, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SADDLE));
		helper.assertTrue(MountStats.staysPut(horse), "a saddled one stays put");
		helper.assertFalse(stroll.canUse(), "so it doesn't wander off");
		var panic = new net.minecraft.world.entity.ai.goal.PanicGoal(horse, 1.2);
		horse.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F);
		helper.assertFalse(panic.canUse(), "or bolt when hurt");
		helper.succeed();
	}
}
