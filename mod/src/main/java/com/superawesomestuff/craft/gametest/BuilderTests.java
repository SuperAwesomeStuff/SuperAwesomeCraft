package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.crate.Crates;
import net.minecraft.server.level.ServerPlayer;
import com.superawesomestuff.craft.village.build.Blueprints;
import com.superawesomestuff.craft.village.build.BuildGhosts;
import com.superawesomestuff.craft.village.build.BuildingCatalogue;
import com.superawesomestuff.craft.village.build.Builders;
import com.superawesomestuff.craft.village.build.CustomBlueprints;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import com.superawesomestuff.craft.village.VillageConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Bees;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperGolemStatueBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

/**
 * Run with {@code ./gradlew runGametest}. Covers docs/season-1/villages/README.md#the-builder: the catalogue of vanilla
 * village buildings, what each block costs, building from the chest by his bench (and only that chest), never removing
 * blocks, and turning plans.
 */
public class BuilderTests {
	private static final Identifier SMALL_HOUSE = Identifier.withDefaultNamespace("village/desert/houses/desert_small_house_4");
	private static final Identifier LAMP = Identifier.withDefaultNamespace("village/plains/houses/plains_accessory_1");

	private static Villager builder(GameTestHelper helper, BlockPos at, BlockPos bench) {
		VillageConfig.get().builder.enabled = true;
		ServerLevel level = helper.getLevel();
		helper.setBlock(bench, Builders.BENCH);
		Villager villager = helper.spawn(EntityTypes.VILLAGER, at);
		villager.setNoAi(true);
		villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), Builders.KEY));
		villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), helper.absolutePos(bench)));
		return villager;
	}

	private static Container chest(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, Blocks.CHEST);
		return (Container) helper.getLevel().getBlockEntity(helper.absolutePos(at));
	}

	private static void fill(GameTestHelper helper, Container chest, Map<Item, Integer> materials) {
		int slot = 0;
		for (Map.Entry<Item, Integer> entry : materials.entrySet()) {
			int left = entry.getValue();
			while (left > 0) {
				helper.assertTrue(slot < chest.getContainerSize(), "the materials fit in one chest");
				int count = Math.min(left, new ItemStack(entry.getKey()).getMaxStackSize());
				chest.setItem(slot++, new ItemStack(entry.getKey(), count));
				left -= count;
			}
		}
	}

	private static int items(Container chest) {
		int total = 0;
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			total += chest.getItem(slot).getCount();
		}
		return total;
	}

	private static void clear(ServerLevel level, AABB box) {
		BlockPos.betweenClosedStream(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1))
			.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	@GameTest
	public void catalogueHasEveryVanillaVillageBuilding(GameTestHelper helper) {
		List<BuildingCatalogue.Building> all = BuildingCatalogue.all(helper.getLevel().getServer());
		helper.assertValueEqual(all.size(), 152, "every house template from the five village biomes");
		Set<String> biomes = new HashSet<>();
		for (BuildingCatalogue.Building building : all) {
			biomes.add(building.biome());
			helper.assertFalse(building.id().getPath().contains("zombie"), "no zombie village variants: " + building.id());
			helper.assertFalse(building.materials().isEmpty(), "every building costs something: " + building.id());
			int fromSteps = 0;
			for (BuildingCatalogue.Step step : building.steps()) {
				BlockState state = step.state();
				helper.assertFalse(state.isAir() || state.is(Blocks.JIGSAW) || state.is(Blocks.STRUCTURE_VOID), "only real blocks: " + building.id());
				for (ItemStack cost : step.costs()) {
					helper.assertFalse(cost.is(Items.FARMLAND) || cost.is(Items.DIRT_PATH) || cost.is(Items.GRASS_BLOCK) || cost.isEmpty(),
						"only items you can get in survival: " + building.id() + " " + cost);
					fromSteps += cost.getCount();
				}
				if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
					boolean upper = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
					helper.assertValueEqual(step.costs().isEmpty(), upper, "doors and tall plants cost one item: " + building.id());
				}
				if (state.hasProperty(BlockStateProperties.BED_PART)) {
					boolean head = state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
					helper.assertValueEqual(step.costs().isEmpty(), head, "beds cost one item: " + building.id());
				}
				if (state.hasProperty(BlockStateProperties.AGE_7)) {
					helper.assertValueEqual(state.getValue(BlockStateProperties.AGE_7), 0, "crops are planted, not grown: " + building.id());
				}
			}
			helper.assertValueEqual(building.materials().values().stream().mapToInt(Integer::intValue).sum(), fromSteps, "the material list adds up: " + building.id());
		}
		helper.assertValueEqual(biomes, Set.copyOf(BuildingCatalogue.BIOMES), "all five biomes");
		helper.succeed();
	}

	@GameTest
	public void blocksCostWhatYoudUseYourself(GameTestHelper helper) {
		BlockPos at = BlockPos.ZERO;
		var door = BuildingCatalogue.step(at, Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
		var doorTop = BuildingCatalogue.step(at, Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		helper.assertValueEqual(door.costs().size(), 1, "a door costs one door");
		helper.assertTrue(door.costs().get(0).is(Items.OAK_DOOR), "an oak door");
		helper.assertTrue(doorTop.costs().isEmpty(), "its top half is free");
		var slab = BuildingCatalogue.step(at, Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE));
		helper.assertValueEqual(slab.costs().get(0).getCount(), 2, "a double slab costs two slabs");
		var farmland = BuildingCatalogue.step(at, Blocks.FARMLAND.defaultBlockState());
		helper.assertTrue(farmland.costs().get(0).is(Items.DIRT), "Farmland costs Dirt");
		var wheat = BuildingCatalogue.step(at, Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7));
		helper.assertValueEqual(wheat.state().getValue(BlockStateProperties.AGE_7), 0, "grown wheat is planted as seeds");
		helper.assertTrue(wheat.costs().get(0).is(Items.WHEAT_SEEDS), "and costs seeds");
		var vines = BuildingCatalogue.step(at, Blocks.CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.BERRIES, true));
		helper.assertFalse(vines.state().getValue(BlockStateProperties.BERRIES), "Cave Vines are planted without berries");
		var pot = BuildingCatalogue.step(at, Blocks.POTTED_POPPY.defaultBlockState());
		helper.assertValueEqual(pot.costs().size(), 2, "a potted flower costs a pot and the flower");
		var water = BuildingCatalogue.step(at, Blocks.WATER.defaultBlockState());
		helper.assertTrue(water.costs().isEmpty(), "water is free");
		var cauldron = BuildingCatalogue.step(at, Blocks.WATER_CAULDRON.defaultBlockState());
		helper.assertTrue(cauldron.costs().get(0).is(Items.CAULDRON), "a filled cauldron costs a cauldron");
		helper.assertTrue(BuildingCatalogue.step(at, Blocks.AIR.defaultBlockState()) == null, "air isn't built");
		helper.succeed();
	}

	@GameTest
	public void plansTurnAroundTheirCorner(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building lamp = BuildingCatalogue.get(level.getServer(), LAMP);
		helper.assertTrue(lamp != null, "the lamp post is in the catalogue");
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		BlockPos corner = helper.absolutePos(new BlockPos(3, 1, 3));
		for (Rotation rotation : Rotation.values()) {
			Builders.planAt(villager, lamp, corner, rotation, null);
			Builders.Job job = villager.getAttached(Builders.JOB);
			AABB box = Builders.box(lamp, job);
			helper.assertValueEqual(BlockPos.containing(box.minX, box.minY, box.minZ), corner, "the box starts at the corner: " + rotation);
			for (BuildingCatalogue.Step step : lamp.steps()) {
				BlockPos pos = lamp.place(step, job.origin(), job.rotation());
				helper.assertTrue(box.contains(net.minecraft.world.phys.Vec3.atCenterOf(pos)), "every block is inside the box: " + rotation);
			}
		}
		Builders.planAt(villager, lamp, corner, Rotation.NONE, null);
		helper.assertTrue(Builders.adjust(villager, 1, 2), "a plan can be turned and moved");
		Builders.Job job = villager.getAttached(Builders.JOB);
		helper.assertValueEqual(job.rotation(), Rotation.CLOCKWISE_90, "turned");
		AABB box = Builders.box(lamp, job);
		helper.assertValueEqual(BlockPos.containing(box.minX, box.minY, box.minZ), corner.above(2), "moved up, same corner");
		villager.discard();
		helper.succeed();
	}

	@GameTest
	public void planShowsAGhostOfEveryBlock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building house = BuildingCatalogue.get(level.getServer(), SMALL_HOUSE);
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		var watcher = helper.makeMockServerPlayerInLevel();
		watcher.teleportTo(villager.getX(), villager.getY(), villager.getZ());
		Builders.planAt(villager, house, helper.absolutePos(new BlockPos(2, 1, 2)), Rotation.NONE, null);
		Builders.Job job = villager.getAttached(Builders.JOB);
		var ghosts = BuildGhosts.blocks(level, villager);
		helper.assertValueEqual(ghosts.size(), house.blocks(), "a ghost block for every block of the plan");
		for (int i = 0; i < house.blocks(); i++) {
			BuildingCatalogue.Step step = house.steps().get(i);
			helper.assertValueEqual(ghosts.get(i).pos(), house.place(step, job.origin(), job.rotation()), "each where its block goes");
			helper.assertValueEqual(ghosts.get(i).state(), step.state(), "showing that block, facing the way it will");
		}
		helper.assertTrue(BuildGhosts.viewers(villager).contains(watcher.getUUID()), "players nearby are sent the ghost");
		Builders.adjust(villager, 1, 0);
		ghosts = BuildGhosts.blocks(level, villager);
		int facingChanged = 0;
		for (int i = 0; i < house.blocks(); i++) {
			BlockState unturned = house.steps().get(i).state();
			helper.assertValueEqual(ghosts.get(i).state(), unturned.rotate(Rotation.CLOCKWISE_90), "every ghost block turns with the plan");
			if (!unturned.rotate(Rotation.CLOCKWISE_90).equals(unturned)) {
				facingChanged++;
			}
		}
		helper.assertTrue(facingChanged > 0, "the house has blocks that face a way (stairs, doors)");
		Builders.start(level, villager, null);
		helper.assertTrue(BuildGhosts.blocks(level, villager).isEmpty() && !BuildGhosts.showing(villager), "the ghost goes once he starts");
		Builders.cancel(villager);
		Builders.planAt(villager, house, helper.absolutePos(new BlockPos(2, 1, 2)), Rotation.NONE, null);
		helper.assertTrue(BuildGhosts.showing(villager), "a new plan shows again");
		Builders.cancel(villager);
		helper.assertTrue(!BuildGhosts.showing(villager), "and goes when the plan is dropped");
		watcher.discard();
		villager.discard();
		helper.succeed();
	}

	@GameTest
	public void plansPutTheDoorFacingYou(GameTestHelper helper) {
		BuildingCatalogue.Building house = BuildingCatalogue.get(helper.getLevel().getServer(), SMALL_HOUSE);
		helper.assertTrue(house.front() != null, "the house has a door");
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			Rotation rotation = Builders.facingYou(house, facing);
			helper.assertValueEqual(rotation.rotate(house.front()), facing.getOpposite(), "looking " + facing + ", the door faces back at you");
		}
		helper.assertTrue(BuildingCatalogue.get(helper.getLevel().getServer(), LAMP).front() == null, "a lamp post has no front");
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void builderBuildsFromTheChestByHisBench(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building house = BuildingCatalogue.get(level.getServer(), SMALL_HOUSE);
		helper.assertTrue(house != null, "the small desert house is in the catalogue");
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		Container other = chest(helper, new BlockPos(0, 1, 2));
		fill(helper, other, house.materials());
		int otherBefore = items(other);
		Builders.planAt(villager, house, helper.absolutePos(new BlockPos(2, 1, 2)), Rotation.CLOCKWISE_90, null);
		Builders.Job job = villager.getAttached(Builders.JOB);
		AABB box = Builders.box(house, job);

		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.NOT_STARTED, "nothing happens until someone starts it");
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.STARTED, "started");
		Builders.Result first = Builders.step(level, villager);
		helper.assertValueEqual(first, Builders.Result.MISSING, "the chest by his bench is empty, and he never takes from any other chest");
		helper.assertValueEqual(items(other), otherBefore, "the other chest is untouched");

		fill(helper, chest, house.materials());
		Builders.Result result = Builders.Result.PLACED;
		int tries = 0;
		while (result == Builders.Result.PLACED && tries++ < house.blocks() + 5) {
			result = Builders.step(level, villager);
		}
		helper.assertValueEqual(result, Builders.Result.DONE, "he finishes the house");
		helper.assertTrue(villager.getAttached(Builders.JOB) == null, "and the job is done");
		for (BuildingCatalogue.Step step : house.steps()) {
			BlockPos pos = house.place(step, job.origin(), job.rotation());
			helper.assertValueEqual(level.getBlockState(pos), step.state().rotate(job.rotation()), "every block is where the template has it");
		}
		helper.assertValueEqual(items(chest), 0, "it used exactly the listed materials");
		helper.assertValueEqual(items(other), otherBefore, "the other chest is still untouched");
		clear(level, box);
		villager.discard();
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void builderNeverRemovesBlocks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building house = BuildingCatalogue.get(level.getServer(), SMALL_HOUSE);
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		fill(helper, chest, house.materials());
		Builders.planAt(villager, house, helper.absolutePos(new BlockPos(2, 1, 2)), Rotation.NONE, null);
		Builders.Job job = villager.getAttached(Builders.JOB);
		AABB box = Builders.box(house, job);

		// Grass and flowers are fine to build over; anything else is in the way.
		BlockPos firstPos = house.place(house.steps().get(0), job.origin(), job.rotation());
		level.setBlock(firstPos, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_CLIENTS);
		helper.assertTrue(Builders.inTheWay(level, house, job, 0, 10).isEmpty(), "grass isn't in the way");
		level.setBlock(firstPos, Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
		helper.assertValueEqual(Builders.inTheWay(level, house, job, 0, 10), List.of(firstPos), "a player's block is in the way");
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.IN_THE_WAY, "he won't start with something in the way");
		level.setBlock(firstPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.STARTED, "cleared, he starts");

		// Something put in the way partway through: he waits, and leaves it alone.
		BuildingCatalogue.Step later = house.steps().get(house.blocks() / 2);
		BlockPos laterPos = house.place(later, job.origin(), job.rotation());
		level.setBlock(laterPos, Blocks.OBSIDIAN.defaultBlockState(), Block.UPDATE_CLIENTS);
		Builders.Result result = Builders.Result.PLACED;
		int tries = 0;
		while (result == Builders.Result.PLACED && tries++ < house.blocks() + 5) {
			result = Builders.step(level, villager);
		}
		helper.assertValueEqual(result, Builders.Result.IN_THE_WAY, "he stops at the block in the way");
		helper.assertTrue(level.getBlockState(laterPos).is(Blocks.OBSIDIAN), "and never removes it");
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.IN_THE_WAY, "he keeps waiting");
		helper.assertTrue(villager.getAttached(Builders.JOB) != null, "the job stays");

		level.setBlock(laterPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "cleared, he carries on");
		Builders.cancel(villager);
		helper.assertTrue(villager.getAttached(Builders.JOB) == null, "a job can be dropped; what's built stays");
		helper.assertTrue(!level.getBlockState(firstPos).isAir(), "the first block is still there");
		clear(level, box);
		villager.discard();
		helper.succeed();
	}

	@GameTest
	public void turningTheBuilderOffRetiresHim(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		BuildingCatalogue.Building house = BuildingCatalogue.all(level.getServer()).getFirst();
		Builders.planAt(villager, house, helper.absolutePos(new BlockPos(2, 1, 2)), Rotation.NONE, null);
		helper.assertTrue(villager.getAttached(Builders.JOB) != null, "he has a plan");
		helper.assertTrue(new VillageConfig.BuilderEnabled().test(null), "the recipe and job site load while he's on");

		VillageConfig.get().builder.enabled = false;
		try {
			helper.assertFalse(new VillageConfig.BuilderEnabled().test(null), "and don't while he's off");
			var poi = level.registryAccess().lookupOrThrow(Registries.POINT_OF_INTEREST_TYPE).getOrThrow(Builders.POI);
			var profession = level.registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION).getOrThrow(Builders.KEY).value();
			helper.assertFalse(profession.acquirableJobSite().test(poi), "nobody can take the job");
			Builders.tick(level, villager);
			helper.assertFalse(Builders.isBuilder(villager), "an existing Builder loses the job");
			helper.assertTrue(villager.getVillagerData().profession().is(VillagerProfession.NONE), "and is free to take another");
			helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).isEmpty(), "he lets go of the bench");
			helper.assertTrue(villager.getAttached(Builders.JOB) == null, "his plan goes");
			helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(0, 1, 0))).is(Builders.BENCH), "the bench itself stays");
		} finally {
			VillageConfig.get().builder.enabled = true;
		}
		villager.discard();
		helper.succeed();
	}

	/** Faces {@code player} along {@code facing}. */
	private static void face(ServerPlayer player, net.minecraft.core.Direction facing) {
		player.setYRot(facing.toYRot());
		player.setYHeadRot(facing.toYRot());
	}

	@GameTest(maxTicks = 100)
	public void aPlacedBlueprintInTheBuildersSlotIsHisPlan(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building house = BuildingCatalogue.get(level.getServer(), SMALL_HOUSE);
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		face(player, net.minecraft.core.Direction.SOUTH);
		ItemStack blueprint = new ItemStack(Blueprints.BLUEPRINT);
		helper.assertTrue(Blueprints.data(blueprint).blank(), "a new blueprint is blank");

		// A blank blueprint in his slot is no plan, and his screen says why.
		Builders.setBlueprint(villager, blueprint.copy());
		helper.assertTrue(villager.getAttached(Builders.JOB) == null, "no plan from a blank blueprint");
		helper.assertFalse(com.superawesomestuff.craft.village.build.BuilderScreenSync.status(level, villager).problems().isEmpty(), "his screen says why");
		Builders.setBlueprint(villager, ItemStack.EMPTY);

		// Chosen at the bench, then placed: the door faces whoever placed it.
		Blueprints.choose(blueprint, house);
		helper.assertValueEqual(Blueprints.data(blueprint).building().orElse(null), SMALL_HOUSE, "the bench writes the building on it");
		helper.assertTrue(blueprint.has(net.minecraft.core.component.DataComponents.ITEM_MODEL), "and it looks drawn on");
		BlockPos anchor = helper.absolutePos(new BlockPos(4, 1, 1));
		helper.assertTrue(Blueprints.place(level, player, blueprint, anchor), "placed");
		Blueprints.Data placed = Blueprints.data(blueprint);
		helper.assertValueEqual(placed.rotation(), Builders.facingYou(house, net.minecraft.core.Direction.SOUTH), "turned so its door faces the player");
		BlockPos origin = placed.origin().orElseThrow().pos();
		AABB box = Builders.box(house, new Builders.Job(house.id(), origin, placed.rotation(), false, java.util.Optional.empty()));
		helper.assertValueEqual((int) Math.floor(box.minZ), anchor.getZ(), "its near edge is on the block clicked, running away from the player");
		helper.assertTrue(box.minX <= anchor.getX() && box.maxX > anchor.getX(), "centred across the click");
		helper.assertValueEqual((int) Math.floor(box.minY), anchor.getY(), "floor level with it");

		// In his slot it's his plan, ghost and all; out of it, the plan goes.
		clear(level, box);
		Builders.setBlueprint(villager, blueprint.copy());
		Builders.Job job = villager.getAttached(Builders.JOB);
		helper.assertTrue(job != null && !job.started(), "the placed blueprint is his plan, waiting for Start");
		helper.assertValueEqual(job.origin(), origin, "exactly where it was placed");
		helper.assertFalse(com.superawesomestuff.craft.village.build.BuildGhosts.blocks(level, villager).isEmpty(), "its ghost shows to everyone nearby");
		Builders.setBlueprint(villager, ItemStack.EMPTY);
		helper.assertTrue(villager.getAttached(Builders.JOB) == null, "taking the blueprint out drops the plan");

		// Back in, Start, then out again: he carries on.
		Builders.setBlueprint(villager, blueprint.copy());
		helper.assertValueEqual(Builders.start(level, villager, player), Builders.Start.STARTED, "started");
		Builders.setBlueprint(villager, ItemStack.EMPTY);
		helper.assertTrue(villager.getAttached(Builders.JOB) != null && villager.getAttached(Builders.JOB).started(), "taking it out after Start doesn't stop him");

		// Left in his slot, the blueprint stays with him, and drops if he loses the job.
		Builders.setBlueprint(villager, blueprint.copy());
		helper.assertTrue(Builders.blueprintOf(villager).is(Blueprints.BLUEPRINT), "it stays in his slot");
		villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), net.minecraft.world.entity.npc.villager.VillagerProfession.NONE));
		Builders.tick(level, villager);
		helper.assertTrue(Builders.blueprintOf(villager).isEmpty(), "losing the job drops it");
		clear(level, box);
		villager.discard();
		helper.succeed();
	}

	@GameTest
	public void aCustomBlueprintCopiesTheBoxBetweenItsCorners(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0)).discard();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		face(player, net.minecraft.core.Direction.NORTH);
		helper.setBlock(new BlockPos(2, 3, 2), Blocks.STONE_BRICKS);
		helper.setBlock(new BlockPos(3, 3, 2), Blocks.DIRT);
		helper.setBlock(new BlockPos(4, 4, 3), Blocks.STONE_BRICKS);
		helper.setBlock(new BlockPos(3, 5, 3), Blocks.OAK_PLANKS);
		ItemStack blueprint = new ItemStack(Blueprints.BLUEPRINT);

		helper.assertFalse(Blueprints.lock(level, player, blueprint), "nothing to lock without corners");
		Blueprints.corner(level, player, blueprint, helper.absolutePos(new BlockPos(4, 4, 3)));
		helper.assertTrue(Blueprints.data(blueprint).cornerA().isPresent() && Blueprints.data(blueprint).cornerB().isEmpty(), "the first corner");
		Blueprints.corner(level, player, blueprint, helper.absolutePos(new BlockPos(2, 3, 2)));
		helper.assertTrue(Blueprints.data(blueprint).cornerB().isPresent(), "the second corner");

		// The planks sit one above the box: grow its top into the air instead of placing a marker block.
		helper.assertTrue(Blueprints.nudge(level, blueprint, net.minecraft.core.Direction.UP, 1), "grows upward");
		helper.assertTrue(Blueprints.nudge(level, blueprint, net.minecraft.core.Direction.EAST, 1), "and east");
		helper.assertTrue(Blueprints.nudge(level, blueprint, net.minecraft.core.Direction.EAST, -1), "and shrinks back");
		ItemStack thin = new ItemStack(Blueprints.BLUEPRINT);
		Blueprints.corner(level, player, thin, helper.absolutePos(new BlockPos(2, 3, 2)));
		Blueprints.corner(level, player, thin, helper.absolutePos(new BlockPos(2, 3, 2)));
		helper.assertFalse(Blueprints.nudge(level, thin, net.minecraft.core.Direction.UP, -1), "never thinner than one block");

		helper.assertTrue(Blueprints.lock(level, player, blueprint), "locked in");
		Blueprints.Data data = Blueprints.data(blueprint);
		helper.assertTrue(data.custom(), "a custom blueprint");
		helper.assertValueEqual(data.label(), "3×3×2", "named by its size");
		BuildingCatalogue.Building copy = BuildingCatalogue.get(level.getServer(), data.building().orElseThrow());
		helper.assertTrue(copy != null, "the copy is saved with the world, and the catalogue finds it");
		helper.assertValueEqual(copy.blocks(), 4, "every block in the box, the dirt too, and no air");
		helper.assertValueEqual(copy.materials().get(Items.DIRT), 1, "natural blocks count like any other");
		helper.assertValueEqual(copy.front(), net.minecraft.core.Direction.SOUTH, "its door is on the side the player faced it from");

		// Too big, or nothing in it: refused, and the blueprint stays blank.
		ItemStack big = new ItemStack(Blueprints.BLUEPRINT);
		Blueprints.corner(level, player, big, helper.absolutePos(new BlockPos(0, 1, 0)));
		Blueprints.corner(level, player, big, helper.absolutePos(new BlockPos(0, 1, Blueprints.maxSize() + 5)));
		helper.assertFalse(Blueprints.lock(level, player, big), "too big to copy");
		ItemStack empty = new ItemStack(Blueprints.BLUEPRINT);
		Blueprints.corner(level, player, empty, helper.absolutePos(new BlockPos(5, 6, 5)));
		Blueprints.corner(level, player, empty, helper.absolutePos(new BlockPos(6, 7, 6)));
		helper.assertFalse(Blueprints.lock(level, player, empty), "nothing to copy in thin air");
		helper.assertTrue(Blueprints.data(big).blank() && Blueprints.data(empty).blank(), "both stay blank");
		helper.succeed();
	}

	@GameTest
	public void aBlueprintInTheCraftingGridGoesBackToBlank(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, SuperAwesomeCraft.id("blueprint_clear"));
		var recipe = server.getRecipeManager().byKey(key);
		helper.assertTrue(recipe.isPresent(), "the wipe recipe loads");
		ItemStack used = new ItemStack(Blueprints.BLUEPRINT);
		Blueprints.choose(used, BuildingCatalogue.get(server, SMALL_HOUSE));
		var input = net.minecraft.world.item.crafting.CraftingInput.of(1, 1, java.util.List.of(used));
		var crafting = (net.minecraft.world.item.crafting.CraftingRecipe) recipe.get().value();
		helper.assertTrue(crafting.matches(input, helper.getLevel()), "a used blueprint fits it");
		ItemStack result = crafting.assemble(input);
		helper.assertTrue(result.is(Blueprints.BLUEPRINT) && Blueprints.data(result).blank(), "and comes out blank");
		helper.succeed();
	}

	@GameTest
	public void theBuilderWorksAtTheSiteAndOnlyThere(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building lamp = BuildingCatalogue.get(level.getServer(), LAMP);
		Villager villager = builder(helper, new BlockPos(0, 1, 0), new BlockPos(1, 1, 0));
		villager.getBrain().setActiveActivityIfPossible(net.minecraft.world.entity.schedule.Activity.WORK);
		BlockPos corner = helper.absolutePos(new BlockPos(0, 1, 0)).offset(20, 0, 20);
		Builders.planAt(villager, lamp, corner, Rotation.NONE, null);
		Builders.Job job = villager.getAttached(Builders.JOB);
		clear(level, Builders.box(lamp, job));
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.STARTED, "started");
		job = villager.getAttached(Builders.JOB);

		helper.assertFalse(Builders.atSite(villager, lamp, job), "20 blocks off, he isn't at the site");
		helper.assertTrue(Builders.working(villager), "and it's working hours");
		Builders.goToSite(level, villager, lamp, job);
		var target = villager.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
		helper.assertTrue(target.isPresent(), "so he sets off for it");
		BlockPos goal = target.get().getTarget().currentBlockPosition();
		helper.assertTrue(Builders.box(lamp, job).inflate(3).contains(net.minecraft.world.phys.Vec3.atCenterOf(goal).with(net.minecraft.core.Direction.Axis.Y,
			Builders.box(lamp, job).minY + 0.5)), "to a spot right by it");

		villager.teleportTo(corner.getX() - 1.5, corner.getY(), corner.getZ() + 0.5);
		helper.assertTrue(Builders.atSite(villager, lamp, job), "next to it, he's at the site and builds");
		clear(level, Builders.box(lamp, job));
		villager.discard();
		helper.succeed();
	}

	/** The bench works like a stonecutter: blueprint in, pick a building, take the drawn blueprint out. */
	@GameTest
	public void theBenchDrawsABuildingOntoTheBlueprint(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		VillageConfig.get().builder.enabled = true;
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var catalogue = com.superawesomestuff.craft.village.build.BuilderScreenSync.catalogue(level);
		var menu = new com.superawesomestuff.craft.village.build.BenchMenu(1, player.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL, catalogue);
		menu.getSlot(com.superawesomestuff.craft.village.build.BenchMenu.INPUT).set(new ItemStack(Blueprints.BLUEPRINT));
		helper.assertTrue(menu.getSlot(com.superawesomestuff.craft.village.build.BenchMenu.OUTPUT).getItem().isEmpty(), "nothing out until a building is picked");
		int house = -1;
		for (int i = 0; i < catalogue.size(); i++) {
			if (catalogue.get(i).id().equals(SMALL_HOUSE.toString())) {
				house = i;
			}
		}
		helper.assertTrue(menu.clickMenuButton(player, house), "picking a building");
		ItemStack out = menu.getSlot(com.superawesomestuff.craft.village.build.BenchMenu.OUTPUT).getItem();
		helper.assertValueEqual(Blueprints.data(out).building().orElse(null), SMALL_HOUSE, "the drawn blueprint is in the output");
		helper.assertValueEqual(out.getCount(), 1, "one at a time");
		menu.getSlot(com.superawesomestuff.craft.village.build.BenchMenu.OUTPUT).onTake(player, out);
		helper.assertTrue(menu.blueprint().isEmpty(), "taking it uses up the blank");
		helper.assertTrue(menu.getSlot(com.superawesomestuff.craft.village.build.BenchMenu.OUTPUT).getItem().isEmpty(), "so nothing's left in the output");
		helper.succeed();
	}

	/** No building asks for an item a survival player can't have: a Large Fern costs a Fern, Tall Grass Short Grass. */
	@GameTest
	public void noBuildingNeedsAnItemSurvivalCantGet(GameTestHelper helper) {
		var unobtainable = java.util.Set.of(Items.LARGE_FERN, Items.TALL_GRASS, Items.PETRIFIED_OAK_SLAB, Items.BEDROCK, Items.SPAWNER,
			Items.BUDDING_AMETHYST, Items.REINFORCED_DEEPSLATE, Items.FARMLAND, Items.DIRT_PATH, Items.INFESTED_STONE, Items.INFESTED_COBBLESTONE);
		for (BuildingCatalogue.Building building : BuildingCatalogue.all(helper.getLevel().getServer())) {
			for (Item item : building.materials().keySet()) {
				helper.assertFalse(unobtainable.contains(item), building.id() + " asks for " + item);
			}
		}
		var fern = BuildingCatalogue.step(BlockPos.ZERO, Blocks.LARGE_FERN.defaultBlockState());
		helper.assertTrue(fern != null && fern.costs().getFirst().is(Items.FERN), "a Large Fern costs a Fern");
		helper.assertTrue(BuildingCatalogue.step(BlockPos.ZERO, Blocks.BEDROCK.defaultBlockState()) == null, "Bedrock isn't built at all");
		helper.succeed();
	}

	/** Closing his screen with a blueprint still in his slot, he throws it back, and a plan he hadn't started goes. */
	@GameTest
	public void leavingTheBuilderGetsTheBlueprintBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building house = BuildingCatalogue.get(level.getServer(), SMALL_HOUSE);
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ItemStack blueprint = new ItemStack(Blueprints.BLUEPRINT);
		Blueprints.choose(blueprint, house);
		Blueprints.place(level, player, blueprint, helper.absolutePos(new BlockPos(4, 1, 1)));
		var menu = new com.superawesomestuff.craft.village.build.BuilderMenu(1, player.getInventory(), villager);
		Builders.setBlueprint(villager, blueprint.copy());
		helper.assertTrue(villager.getAttached(Builders.JOB) != null, "it's his plan while it's in his slot");
		menu.removed(player);
		helper.assertTrue(Builders.blueprintOf(villager).isEmpty(), "his slot is empty once the screen closes");
		helper.assertTrue(villager.getAttached(Builders.JOB) == null, "and the plan he hadn't started goes with it");
		boolean thrown = !level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, villager.getBoundingBox().inflate(4),
			item -> item.getItem().is(Blueprints.BLUEPRINT)).isEmpty();
		helper.assertTrue(thrown, "he throws it back");
		villager.discard();
		helper.succeed();
	}

	/** He builds bottom up, and anything the chest lacks is skipped until it turns up, rather than stopping him. */
	@GameTest(maxTicks = 200)
	public void builderSkipsWhatsMissingAndBuildsBottomUp(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuildingCatalogue.Building house = BuildingCatalogue.get(level.getServer(), SMALL_HOUSE);
		int lastY = Integer.MIN_VALUE;
		for (BuildingCatalogue.Step step : house.steps()) {
			helper.assertTrue(step.pos().getY() >= lastY, "the plan goes bottom up, a layer at a time");
			lastY = step.pos().getY();
		}
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		Builders.planAt(villager, house, helper.absolutePos(new BlockPos(2, 1, 2)), Rotation.CLOCKWISE_90, null);
		Builders.Job job = villager.getAttached(Builders.JOB);
		clear(level, Builders.box(house, job));
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.STARTED, "started");

		// Everything but one material: he places all the rest, then waits for it.
		Item held = house.materials().keySet().iterator().next();
		java.util.Map<Item, Integer> most = new java.util.LinkedHashMap<>(house.materials());
		int heldBack = most.remove(held);
		fill(helper, chest, most);
		Builders.Result result = Builders.Result.PLACED;
		for (int tries = 0; result == Builders.Result.PLACED && tries < house.blocks() + 5; tries++) {
			result = Builders.step(level, villager);
		}
		helper.assertValueEqual(result, Builders.Result.MISSING, "with only that left, he waits for it");
		int placed = 0;
		int missing = 0;
		for (BuildingCatalogue.Step step : house.steps()) {
			boolean there = level.getBlockState(house.place(step, job.origin(), job.rotation())).equals(step.state().rotate(job.rotation()));
			boolean needsHeld = step.costs().stream().anyMatch(cost -> cost.is(held));
			if (needsHeld) {
				missing += there ? 0 : 1;
			} else if (there || !step.costs().isEmpty()) {
				placed += there ? 1 : 0;
				helper.assertTrue(there, "everything not needing " + held + " is built: " + step.state());
			}
		}
		helper.assertTrue(missing > 0, "the blocks needing it wait");

		// It turns up: he finishes.
		fill(helper, chest, java.util.Map.of(held, heldBack));
		result = Builders.Result.PLACED;
		for (int tries = 0; result == Builders.Result.PLACED && tries < house.blocks() + 5; tries++) {
			result = Builders.step(level, villager);
		}
		helper.assertValueEqual(result, Builders.Result.DONE, "and he finishes");
		clear(level, Builders.box(house, job));
		villager.discard();
		helper.succeed();
	}

	@GameTest
	public void builderLeavesAFullCrateInTheChest(GameTestHelper helper) {
		usesOnlyAnEmptyOne(helper, Crates.BLOCK);
	}

	@GameTest
	public void builderLeavesAFullShulkerBoxInTheChest(GameTestHelper helper) {
		usesOnlyAnEmptyOne(helper, Blocks.SHULKER_BOX);
	}

	/** Copies a build with {@code box} in it, then has him build it from a chest with a full one, and later an empty one too. */
	private static void usesOnlyAnEmptyOne(GameTestHelper helper, Block box) {
		ServerLevel level = helper.getLevel();
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		BlockPos original = new BlockPos(5, 1, 5);
		helper.setBlock(original, box);
		Identifier design = CustomBlueprints.capture(level, helper.absolutePos(original), helper.absolutePos(original), Direction.SOUTH);
		BlockPos site = new BlockPos(3, 1, 3);
		Builders.planAt(villager, BuildingCatalogue.get(level.getServer(), design), helper.absolutePos(site), Rotation.NONE, null);
		ItemStack full = new ItemStack(box);
		full.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.DIAMOND, 64))));
		chest.setItem(0, full.copy());
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.STARTED, "started");

		Builders.Result result = Builders.step(level, villager);
		helper.assertTrue(ItemStack.matches(chest.getItem(0), full), "the full one stays in the chest with its contents, but slot 0 has " + chest.getItem(0));
		helper.assertValueEqual(result, Builders.Result.MISSING, "he waits for an empty one");
		helper.assertBlockPresent(Blocks.AIR, site);
		helper.assertValueEqual(Builders.stillNeeds(level, villager), Map.of(box.asItem(), 1), "his screen lists it as still needed");

		chest.setItem(1, new ItemStack(box));
		helper.assertTrue(Builders.stillNeeds(level, villager).isEmpty(), "an empty one is all he needs");
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.DONE, "he builds with it");
		helper.assertBlockPresent(box, site);
		helper.assertTrue(chest.getItem(1).isEmpty(), "the empty one is used");
		helper.assertTrue(ItemStack.matches(chest.getItem(0), full), "and the full one is still untouched");
		villager.discard();
		helper.succeed();
	}

	@GameTest
	public void builderKeepsTheBeesInAHive(GameTestHelper helper) {
		keepsWhatsOnTheItem(helper, Blocks.BEEHIVE, DataComponents.BEES, new Bees(List.of(BeehiveBlockEntity.Occupant.create(0))));
	}

	@GameTest
	public void builderKeepsTheBeesInABeeNest(GameTestHelper helper) {
		keepsWhatsOnTheItem(helper, Blocks.BEE_NEST, DataComponents.BEES, new Bees(List.of(BeehiveBlockEntity.Occupant.create(0))));
	}

	@GameTest
	public void builderKeepsABannersPattern(GameTestHelper helper) {
		var patterns = helper.getLevel().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
		keepsWhatsOnTheItem(helper, Blocks.BANNER.white(), DataComponents.BANNER_PATTERNS,
			new BannerPatternLayers.Builder().add(patterns.getOrThrow(BannerPatterns.CREEPER), DyeColor.RED).build());
	}

	@GameTest
	public void builderKeepsADecoratedPotsSherds(GameTestHelper helper) {
		keepsWhatsOnTheItem(helper, Blocks.DECORATED_POT, DataComponents.POT_DECORATIONS, new PotDecorations(
			Optional.of(new ItemStackTemplate(Items.ANGLER_POTTERY_SHERD)), Optional.empty(), Optional.empty(), Optional.empty()));
	}

	@GameTest
	public void builderKeepsAPlayerHeadsOwner(GameTestHelper helper) {
		keepsWhatsOnTheItem(helper, Blocks.PLAYER_HEAD, DataComponents.PROFILE, ResolvableProfile.createUnresolved(new UUID(1, 2)));
	}

	@GameTest
	public void builderKeepsAChestsName(GameTestHelper helper) {
		keepsWhatsOnTheItem(helper, Blocks.CHEST, DataComponents.CUSTOM_NAME, Component.literal("Tools"));
	}

	private static <T> void keepsWhatsOnTheItem(GameTestHelper helper, Block block, DataComponentType<T> component, T value) {
		ItemStack item = new ItemStack(block);
		item.set(component, value);
		BlockPos placed = buildOne(helper, block.defaultBlockState(), item);
		T kept = helper.getLevel().getBlockEntity(helper.absolutePos(placed)).collectComponents().get(component);
		helper.assertTrue(value.equals(kept), "what's on the item is on the block, but it has " + kept);
		helper.succeed();
	}

	/** The honey is the item's, not the copied hive's, or he'd make honey from nothing. */
	@GameTest
	public void builderKeepsAHivesHoney(GameTestHelper helper) {
		ItemStack honeyed = new ItemStack(Blocks.BEEHIVE);
		honeyed.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BlockStateProperties.LEVEL_HONEY, 5));
		helper.assertBlockProperty(buildOne(helper, Blocks.BEEHIVE.defaultBlockState(), honeyed), BlockStateProperties.LEVEL_HONEY, 5);
		BlockState full = Blocks.BEEHIVE.defaultBlockState().setValue(BlockStateProperties.LEVEL_HONEY, 5);
		helper.assertBlockProperty(buildOne(helper, full, new ItemStack(Blocks.BEEHIVE)), BlockStateProperties.LEVEL_HONEY, 0);
		helper.succeed();
	}

	/** What was in a copied block isn't on the blueprint's bill, so he builds it empty. Water is free, so it stays. */
	@GameTest
	public void builderBuildsCopiedBlocksEmpty(GameTestHelper helper) {
		BlockState water = Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3);
		Map<BlockState, BlockState> builtAs = Map.of(
			Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(BlockStateProperties.RESPAWN_ANCHOR_CHARGES, 4), Blocks.RESPAWN_ANCHOR.defaultBlockState(),
			Blocks.COMPOSTER.defaultBlockState().setValue(BlockStateProperties.LEVEL_COMPOSTER, 8), Blocks.COMPOSTER.defaultBlockState(),
			Blocks.LAVA_CAULDRON.defaultBlockState(), Blocks.CAULDRON.defaultBlockState(),
			Blocks.POWDER_SNOW_CAULDRON.defaultBlockState(), Blocks.CAULDRON.defaultBlockState(),
			Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HAS_BOOK, true), Blocks.LECTERN.defaultBlockState(),
			Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(BlockStateProperties.SLOT_5_OCCUPIED, true), Blocks.CHISELED_BOOKSHELF.defaultBlockState(),
			Blocks.JUKEBOX.defaultBlockState().setValue(BlockStateProperties.HAS_RECORD, true), Blocks.JUKEBOX.defaultBlockState(),
			Blocks.BREWING_STAND.defaultBlockState().setValue(BlockStateProperties.HAS_BOTTLE_2, true), Blocks.BREWING_STAND.defaultBlockState(),
			Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true), Blocks.FURNACE.defaultBlockState(),
			water, water);
		Set<BlockState> wrong = new HashSet<>();
		builtAs.forEach((copied, expected) -> {
			Item item = expected == water ? Items.CAULDRON : expected.getBlock().asItem();
			BlockState built = helper.getBlockState(buildOne(helper, copied, new ItemStack(item)));
			if (built != expected) {
				wrong.add(built);
			}
		});
		helper.assertValueEqual(wrong, Set.of(), "blocks not built as expected");
		helper.succeed();
	}

	/** One block can hold several of an item, and each one is on the bill. */
	@GameTest
	public void blocksHoldingSeveralOfAnItemCostThemAll(GameTestHelper helper) {
		BlockState threeSides = Blocks.GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.UP, true)
			.setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.EAST, true);
		Map<BlockState, Integer> costs = Map.of(
			Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3), 3,
			Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 4), 4,
			Blocks.WILDFLOWERS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 3), 3,
			Blocks.LEAF_LITTER.defaultBlockState().setValue(BlockStateProperties.SEGMENT_AMOUNT, 4), 4,
			Blocks.TURTLE_EGG.defaultBlockState().setValue(BlockStateProperties.EGGS, 4), 4,
			threeSides, 3,
			Blocks.RESIN_CLUMP.withPropertiesOf(threeSides), 3,
			Blocks.SCULK_VEIN.withPropertiesOf(threeSides), 3,
			Blocks.GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.DOWN, true), 1);
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Set<String> wrong = new HashSet<>();
		costs.forEach((state, count) -> {
			planCopy(helper, villager, new BlockPos(3, 1, 3), state);
			Map<Item, Integer> needs = Builders.stillNeeds(helper.getLevel(), villager);
			if (!needs.equals(Map.of(state.getBlock().asItem(), count))) {
				wrong.add(state + " should cost " + count + " but costs " + needs);
			}
		});
		villager.discard();
		helper.assertValueEqual(wrong, Set.of(), "blocks with the wrong cost");
		helper.succeed();
	}

	/** A statue item remembers its pose too, but the blueprint says how the block stands. */
	@GameTest
	public void theBlueprintSaysHowABlockIsPlaced(GameTestHelper helper) {
		BlockState star = Blocks.COPPER_GOLEM_STATUE.weathering().unaffected().defaultBlockState()
			.setValue(BlockStateProperties.COPPER_GOLEM_POSE, CopperGolemStatueBlock.Pose.STAR);
		BlockPos placed = buildOne(helper, star, new ItemStack(star.getBlock()));
		helper.assertBlockProperty(placed, BlockStateProperties.COPPER_GOLEM_POSE, CopperGolemStatueBlock.Pose.STAR);
		helper.succeed();
	}

	/** Copies a build of just {@code state}, has him build it with {@code item}, and returns where he placed it. */
	private static BlockPos buildOne(GameTestHelper helper, BlockState state, ItemStack item) {
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		BlockPos site = new BlockPos(3, 1, 3);
		helper.setBlock(site, Blocks.AIR);
		planCopy(helper, villager, site, state);
		chest.setItem(0, item);
		helper.assertValueEqual(Builders.start(helper.getLevel(), villager, null), Builders.Start.STARTED, "started");
		helper.assertValueEqual(Builders.step(helper.getLevel(), villager), Builders.Result.DONE, "he builds it");
		villager.discard();
		return site;
	}

	/** Copies a column of {@code states}, bottom up, and plans it at {@code site}. */
	private static void planCopy(GameTestHelper helper, Villager villager, BlockPos site, BlockState... states) {
		ServerLevel level = helper.getLevel();
		BlockPos original = new BlockPos(5, 1, 5);
		for (int y = 0; y < states.length; y++) {
			helper.setBlock(original.above(y), states[y]);
		}
		Identifier design = CustomBlueprints.capture(level, helper.absolutePos(original), helper.absolutePos(original.above(states.length - 1)), Direction.SOUTH);
		Builders.planAt(villager, BuildingCatalogue.get(level.getServer(), design), helper.absolutePos(site), Rotation.NONE, null);
	}

	@GameTest
	public void builderFinishesWhenAHiveHePlacedGetsHoney(GameTestHelper helper) {
		BlockState hive = Blocks.BEEHIVE.defaultBlockState();
		finishesAfterABlockChanges(helper, hive, hive.setValue(BlockStateProperties.LEVEL_HONEY, 1));
	}

	@GameTest
	public void builderFinishesWhenGrassGrowsOnDirtHePlaced(GameTestHelper helper) {
		finishesAfterABlockChanges(helper, Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState());
	}

	/** He places {@code placed} before the missing Stone under it, it turns into {@code changed}, and the Stone arrives. */
	private static void finishesAfterABlockChanges(GameTestHelper helper, BlockState placed, BlockState changed) {
		ServerLevel level = helper.getLevel();
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		BlockPos site = new BlockPos(3, 1, 3);
		planCopy(helper, villager, site, Blocks.STONE.defaultBlockState(), placed);
		Item item = placed.getBlock().asItem();
		chest.setItem(0, new ItemStack(item));
		Builders.start(level, villager, null);
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "he places it and leaves the Stone for later");

		helper.setBlock(site.above(), Blocks.AIR);
		helper.assertValueEqual(Builders.stillNeeds(level, villager), Map.of(Items.STONE, 1, item, 1), "if it's gone, he needs another");
		chest.setItem(0, new ItemStack(item));
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "and places it again");

		helper.setBlock(site.above(), changed);
		helper.assertValueEqual(Builders.stillNeeds(level, villager), Map.of(Items.STONE, 1), "it's changed, but it's still built");
		chest.setItem(0, new ItemStack(Items.STONE));
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "he places the Stone");
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.DONE, "and finishes");
		helper.assertValueEqual(helper.getBlockState(site.above()), changed, "leaving it as it was");
		villager.discard();
		helper.succeed();
	}

	/** Half a door costs nothing and waits for the other half, but not for one that's never coming. */
	@GameTest
	public void builderFinishesWhenSomeoneBreaksADoorHePlaced(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		BlockPos site = new BlockPos(3, 1, 3);
		BlockState bottom = Blocks.OAK_DOOR.defaultBlockState();
		planCopy(helper, villager, site, bottom, bottom.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		chest.setItem(0, new ItemStack(Items.OAK_DOOR));
		Builders.start(level, villager, null);
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "he places the bottom half");
		helper.setBlock(site, Blocks.AIR);
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.DONE, "it's gone, so there's nothing left to do");
		villager.discard();
		helper.succeed();
	}

	@GameTest
	public void builderFinishesWhenSomeoneSwapsADoorHePlacedAhead(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		Container chest = chest(helper, new BlockPos(1, 1, 0));
		BlockPos site = new BlockPos(3, 1, 3);
		BlockState bottom = Blocks.OAK_DOOR.defaultBlockState();
		planCopy(helper, villager, site, Blocks.STONE.defaultBlockState(), bottom, bottom.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		chest.setItem(0, new ItemStack(Items.OAK_DOOR));
		Builders.start(level, villager, null);
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "he places the bottom half and leaves the Stone for later");
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "then the top half");
		helper.setBlock(site.above(2), Blocks.AIR);
		helper.setBlock(site.above(), Blocks.COBBLESTONE);
		chest.setItem(0, new ItemStack(Items.STONE));
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.PLACED, "he places the Stone");
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.DONE, "and finishes, leaving the Cobblestone");
		helper.assertBlockPresent(Blocks.COBBLESTONE, site.above());
		villager.discard();
		helper.succeed();
	}

	/** A Cauldron is another block once something's in it, but it's still the Cauldron he'd build. */
	@GameTest
	public void aFilledCauldronIsAlreadyBuilt(GameTestHelper helper) {
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		BlockPos site = new BlockPos(3, 1, 3);
		planCopy(helper, villager, site, Blocks.LAVA_CAULDRON.defaultBlockState());
		helper.setBlock(site, Blocks.LAVA_CAULDRON);
		helper.assertValueEqual(Builders.start(helper.getLevel(), villager, null), Builders.Start.STARTED, "it isn't in the way");
		helper.assertValueEqual(Builders.step(helper.getLevel(), villager), Builders.Result.DONE, "and there's nothing left to build");
		helper.assertBlockPresent(Blocks.LAVA_CAULDRON, site);
		villager.discard();
		helper.succeed();
	}

	/** Another Builder carries on from what's there: an open gate is still that gate, but one facing the wrong way isn't. */
	@GameTest
	public void anotherBuilderCarriesOnPastAnOpenGate(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Villager villager = builder(helper, new BlockPos(0, 1, 7), new BlockPos(0, 1, 0));
		BlockPos site = new BlockPos(3, 1, 3);
		BlockState gate = Blocks.OAK_FENCE_GATE.defaultBlockState();
		planCopy(helper, villager, site, gate);
		helper.setBlock(site, gate.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.IN_THE_WAY, "one facing the wrong way is in the way");
		helper.setBlock(site, gate.setValue(BlockStateProperties.OPEN, true));
		helper.assertValueEqual(Builders.start(level, villager, null), Builders.Start.STARTED, "an open one isn't");
		helper.assertValueEqual(Builders.step(level, villager), Builders.Result.DONE, "and there's nothing left to build");
		villager.discard();
		helper.succeed();
	}
}
