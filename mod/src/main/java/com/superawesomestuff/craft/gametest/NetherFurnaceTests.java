package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.nether.NetherFurnace;
import com.superawesomestuff.craft.nether.NetherFurnaceBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;

/** Run with {@code ./gradlew runGametest}. Covers the Nether furnace (docs/season-1/nether.md#the-nether-furnace). */
@SuppressWarnings("removal")
public class NetherFurnaceTests {
	private static final int INPUT = 0, FUEL = 1, RESULT = 2;
	private static final BlockPos AT = new BlockPos(3, 2, 3);

	private static AbstractFurnaceBlockEntity furnace(GameTestHelper helper, Block block, Item input, Item fuel, int fuelCount) {
		helper.setBlock(AT, Blocks.AIR);
		helper.setBlock(AT, block);
		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(AT, AbstractFurnaceBlockEntity.class);
		furnace.setItem(INPUT, new ItemStack(input, 64));
		furnace.setItem(FUEL, new ItemStack(fuel, fuelCount));
		return furnace;
	}

	/** Runs the furnace that many ticks at once. */
	private static void tick(GameTestHelper helper, int ticks) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(AT);
		for (int i = 0; i < ticks; i++) {
			AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), (AbstractFurnaceBlockEntity) level.getBlockEntity(pos));
		}
	}

	private static void smelts(GameTestHelper helper, Block block, Item input, Item result, int ticks, int perCoal) {
		AbstractFurnaceBlockEntity furnace = furnace(helper, block, input, Items.COAL, 1);
		String name = block.getName().getString();
		tick(helper, ticks - 1);
		helper.assertTrue(furnace.getItem(RESULT).isEmpty(), name + " isn't done a tick before " + ticks);
		tick(helper, 1);
		helper.assertTrue(furnace.getItem(RESULT).is(result), name + " makes " + result + " in " + ticks + " ticks, got " + furnace.getItem(RESULT));
		tick(helper, 2000);
		helper.assertValueEqual(furnace.getItem(RESULT).getCount(), perCoal, name + "'s items from one coal");
		helper.assertFalse(helper.getBlockState(AT).getValue(FurnaceBlock.LIT), name + " goes out");
	}

	@GameTest
	public void aCoalSmeltsTwelveAtOneAndAHalfTimesTheSpeed(GameTestHelper helper) {
		smelts(helper, NetherFurnace.BLOCK, Items.RAW_IRON, Items.IRON_INGOT, 133, 12);
		smelts(helper, NetherFurnace.BLOCK, Items.PORKCHOP, Items.COOKED_PORKCHOP, 133, 12);
		smelts(helper, NetherFurnace.BLOCK, Items.SAND, Items.GLASS, 133, 12);
		helper.succeed();
	}

	@GameTest
	public void vanillasFurnacesAreUnchanged(GameTestHelper helper) {
		smelts(helper, Blocks.FURNACE, Items.RAW_IRON, Items.IRON_INGOT, 200, 8);
		smelts(helper, Blocks.BLAST_FURNACE, Items.RAW_IRON, Items.IRON_INGOT, 100, 8);
		smelts(helper, Blocks.SMOKER, Items.PORKCHOP, Items.COOKED_PORKCHOP, 100, 8);
		helper.succeed();
	}

	@GameTest
	public void otherFuelsAlsoGoOneAndAHalfTimesAsFar(GameTestHelper helper) {
		AbstractFurnaceBlockEntity furnace = furnace(helper, NetherFurnace.BLOCK, Items.RAW_IRON, Items.COAL, 5);
		tick(helper, 5 * 1600 + 200);
		helper.assertValueEqual(furnace.getItem(RESULT).getCount(), 60, "items from five coal in a row");

		furnace = furnace(helper, NetherFurnace.BLOCK, Items.RAW_IRON, Items.BLAZE_ROD, 1);
		tick(helper, 2400 + 200);
		helper.assertValueEqual(furnace.getItem(RESULT).getCount(), 18, "items from a blaze rod, which does 12 in a furnace");
		helper.succeed();
	}

	@GameTest
	public void savingHalfwayKeepsItsProgress(GameTestHelper helper) {
		AbstractFurnaceBlockEntity before = furnace(helper, NetherFurnace.BLOCK, Items.RAW_IRON, Items.COAL, 1);
		tick(helper, 5 * 133 + 70);
		CompoundTag saved = before.saveWithoutMetadata(helper.getLevel().registryAccess());

		NetherFurnaceBlockEntity after = new NetherFurnaceBlockEntity(before.getBlockPos(), helper.getBlockState(AT));
		after.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(after);
		tick(helper, 62);
		helper.assertValueEqual(after.getItem(RESULT).getCount(), 5, "items a tick before the sixth is done");
		tick(helper, 1);
		helper.assertValueEqual(after.getItem(RESULT).getCount(), 6, "items once the sixth is done");
		tick(helper, 2000);
		helper.assertValueEqual(after.getItem(RESULT).getCount(), 12, "items from the coal, across the save");
		helper.succeed();
	}

	/** In real time: hoppers fill it from above and the side and empty it from below, and a comparator reads it. */
	@GameTest(maxTicks = 400)
	public void hoppersAndComparatorsWork(GameTestHelper helper) {
		helper.setBlock(AT.below(), Blocks.HOPPER);
		helper.setBlock(AT, NetherFurnace.BLOCK);
		helper.setBlock(AT.above(), Blocks.HOPPER);
		helper.setBlock(AT.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		helper.setBlock(AT.east().below(), Blocks.STONE);
		helper.setBlock(AT.east(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
		helper.getBlockEntity(AT.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.RAW_IRON, 2));
		helper.getBlockEntity(AT.west(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.COAL));
		boolean[] read = new boolean[1];
		helper.onEachTick(() -> read[0] |= helper.getBlockEntity(AT.east(), ComparatorBlockEntity.class).getOutputSignal() > 0);
		helper.runAfterDelay(40, () -> {
			BlockState state = helper.getBlockState(AT);
			helper.assertTrue(state.getValue(FurnaceBlock.LIT), "the hoppers' iron and coal light it");
			helper.assertValueEqual(state.getLightEmission(), 13, "light while lit");
			helper.assertTrue(read[0], "the comparator reads what's in it");
		});
		helper.succeedWhen(() -> {
			HopperBlockEntity below = helper.getBlockEntity(AT.below(), HopperBlockEntity.class);
			helper.assertTrue(below.countItem(Items.IRON_INGOT) == 2, "both ingots reach the hopper below");
			helper.assertValueEqual(helper.getBlockEntity(AT.east(), ComparatorBlockEntity.class).getOutputSignal(), 0, "the comparator once it's empty");
		});
	}

	@GameTest
	public void openingItShowsAFurnaceAndCountsAsOne(GameTestHelper helper) {
		helper.setBlock(AT, NetherFurnace.BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		int opened = player.getStats().getValue(Stats.CUSTOM.get(Stats.INTERACT_WITH_FURNACE));
		helper.useBlock(AT, player);
		helper.assertTrue(player.containerMenu instanceof FurnaceMenu, "it opens vanilla's furnace screen, got " + player.containerMenu);
		helper.assertValueEqual(player.getStats().getValue(Stats.CUSTOM.get(Stats.INTERACT_WITH_FURNACE)), opened + 1, "times a furnace was opened");
		helper.succeed();
	}

	@GameTest
	public void craftedFromAFurnaceNetherBricksAndCrimsonPlanks(GameTestHelper helper) {
		Item p = Items.CRIMSON_PLANKS, w = Items.WARPED_PLANKS, b = Items.NETHER_BRICKS;
		helper.assertTrue(CartTests.craft(helper, 3, 3, p, b, p, b, Items.FURNACE, b, p, b, p).is(NetherFurnace.ITEM), "crimson planks in the corners, nether bricks on the sides");
		helper.assertTrue(CartTests.craft(helper, 3, 3, w, b, w, b, Items.FURNACE, b, w, b, w).isEmpty(), "warped planks make nothing");
		helper.succeed();
	}

	@GameTest
	public void itDoesntReplaceAFurnaceInRecipes(GameTestHelper helper) {
		Item l = Items.OAK_LOG, i = Items.IRON_INGOT, s = Items.SMOOTH_STONE;
		for (Item furnace : new Item[] {Items.FURNACE, NetherFurnace.ITEM}) {
			boolean works = furnace == Items.FURNACE;
			helper.assertValueEqual(CartTests.craft(helper, 3, 3, null, l, null, l, furnace, l, null, l, null).is(Items.SMOKER), works, "a smoker from " + furnace);
			helper.assertValueEqual(CartTests.craft(helper, 3, 3, i, i, i, i, furnace, i, s, s, s).is(Items.BLAST_FURNACE), works, "a blast furnace from " + furnace);
			helper.assertValueEqual(CartTests.craft(helper, 2, 1, furnace, Items.MINECART).is(Items.FURNACE_MINECART), works, "a minecart with furnace from " + furnace);
		}
		helper.succeed();
	}

	@GameTest
	public void miningItDropsItAndWhatsInside(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		helper.setBlock(AT, NetherFurnace.BLOCK);
		NetherFurnaceBlockEntity furnace = helper.getBlockEntity(AT, NetherFurnaceBlockEntity.class);
		ItemStack named = new ItemStack(NetherFurnace.ITEM);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Smelty"));
		furnace.applyComponentsFromItemStack(named);
		furnace.setItem(INPUT, new ItemStack(Items.RAW_IRON, 64));
		furnace.setItem(FUEL, new ItemStack(Items.COAL, 3));
		BlockState state = helper.getBlockState(AT);
		player.getInventory().clearContent();
		helper.assertFalse(player.hasCorrectToolForDrops(state), "a bare hand gets nothing");
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
		helper.assertTrue(player.hasCorrectToolForDrops(state), "a wooden pickaxe mines it");
		player.gameMode.destroyBlock(helper.absolutePos(AT));
		var drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
		helper.assertTrue(drops.stream().anyMatch(s -> s.is(NetherFurnace.ITEM) && s.getHoverName().getString().equals("Smelty")), "it drops with its name, got " + drops);
		helper.assertTrue(drops.stream().filter(s -> s.is(Items.RAW_IRON)).mapToInt(ItemStack::getCount).sum() == 64, "the iron spills, got " + drops);
		helper.assertTrue(drops.stream().filter(s -> s.is(Items.COAL)).mapToInt(ItemStack::getCount).sum() == 3, "the coal spills, got " + drops);
		helper.succeed();
	}

	/** Vanilla lists solid blocks in a tag. One that isn't there lets rain through and doesn't suffocate. */
	@GameTest
	public void itIsAsSolidAsAFurnace(GameTestHelper helper) {
		helper.setBlock(AT, NetherFurnace.BLOCK);
		BlockPos pos = helper.absolutePos(AT);
		helper.assertTrue(helper.getBlockState(AT).isSuffocating(helper.getLevel(), pos), "it suffocates what's in it");
		helper.assertTrue(Heightmap.Types.MOTION_BLOCKING.isOpaque().test(helper.getBlockState(AT)), "rain stops on top of it");
		helper.succeed();
	}

	@GameTest
	public void catsSitOnItWhileItsLit(GameTestHelper helper) {
		class Goal extends CatSitOnBlockGoal {
			Goal() {
				super(helper.spawn(EntityTypes.CAT, new BlockPos(6, 2, 6)), 1);
			}

			@Override
			protected boolean isValidTarget(LevelReader level, BlockPos pos) {
				return super.isValidTarget(level, pos);
			}
		}
		Goal goal = new Goal();
		for (Block block : new Block[] {Blocks.FURNACE, NetherFurnace.BLOCK}) {
			for (boolean lit : new boolean[] {true, false}) {
				helper.setBlock(AT, block.defaultBlockState().setValue(FurnaceBlock.LIT, lit));
				helper.assertValueEqual(goal.isValidTarget(helper.getLevel(), helper.absolutePos(AT)), lit, block.getName().getString() + (lit ? ", lit" : ", cold"));
			}
		}
		helper.succeed();
	}
}
