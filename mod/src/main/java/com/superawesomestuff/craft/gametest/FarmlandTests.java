package com.superawesomestuff.craft.gametest;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Run with {@code ./gradlew runGametest}. Covers Blue Ice watering farmland (docs/season-1/nether.md#blue-ice-waters-farmland). */
public class FarmlandTests {
	/** Above the Nether's roof, where there's only air. The blocks around it are in four chunks and two layers of sections. */
	private static final BlockPos NETHER_FARM = new BlockPos(3200, 159, 3200);

	@GameTest
	public void blueIceWatersFarmlandWithinTwoBlocksInTheNether(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		for (BlockPos offset : BlockPos.betweenClosed(-5, -1, -5, 5, 2, 5)) {
			if (offset.getX() == 0 && offset.getZ() == 0) {
				continue;
			}
			boolean near = Math.abs(offset.getX()) <= 2 && Math.abs(offset.getZ()) <= 2 && (offset.getY() == 0 || offset.getY() == 1);
			helper.assertValueEqual(moistureBeside(nether, NETHER_FARM, Blocks.BLUE_ICE, offset, 0), near ? 7 : 0, "moisture with Blue Ice at " + offset.toShortString());
		}
		helper.succeed();
	}

	@GameTest
	public void onlyBlueIceWatersFarmlandAndItDriesOutWithoutIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos farm = helper.absolutePos(new BlockPos(1, 1, 1)), beside = new BlockPos(1, 0, 0);
		for (Block ice : List.of(Blocks.ICE, Blocks.PACKED_ICE, Blocks.FROSTED_ICE)) {
			helper.assertValueEqual(moistureBeside(level, farm, ice, beside, 0), 0, "moisture beside " + ice);
		}
		helper.assertValueEqual(moistureBeside(level, farm, Blocks.BLUE_ICE, beside, 0), 7, "moisture beside Blue Ice, in the Overworld too");
		helper.assertValueEqual(moistureBeside(level, farm, Blocks.BLUE_ICE, beside, 7), 7, "it stays wet");
		helper.assertValueEqual(moistureBeside(level, farm, Blocks.AIR, beside, 7), 6, "it dries out one step at a time");

		level.setBlock(farm, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.getBlockState(farm).randomTick(level, farm, level.getRandom());
		helper.assertTrue(level.getBlockState(farm).is(Blocks.DIRT), "dry farmland with nothing planted turns to dirt");
		level.removeBlock(farm, false);
		helper.succeed();
	}

	@GameTest
	public void waterStillReachesFourBlocksAndBlueIceTwo(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos farm = helper.absolutePos(new BlockPos(1, 1, 1));
		for (int away = 1; away <= 5; away++) {
			BlockPos offset = new BlockPos(away, 0, 0);
			helper.assertValueEqual(moistureBeside(level, farm, Blocks.WATER, offset, 0), away <= 4 ? 7 : 0, "moisture with water " + away + " blocks away");
			helper.assertValueEqual(moistureBeside(level, farm, Blocks.BLUE_ICE, offset, 0), away <= 2 ? 7 : 0, "moisture with Blue Ice " + away + " blocks away");
		}
		helper.succeed();
	}

	/** What one random tick makes of farmland with wheat on it and {@code block} at {@code offset}. Leaves nothing behind. */
	private static int moistureBeside(ServerLevel level, BlockPos farm, Block block, BlockPos offset, int moisture) {
		BlockPos other = farm.offset(offset);
		level.setBlock(farm, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, moisture), Block.UPDATE_CLIENTS);
		level.setBlock(farm.above(), Blocks.WHEAT.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(other, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.getBlockState(farm).randomTick(level, farm, level.getRandom());
		BlockState after = level.getBlockState(farm);
		for (BlockPos pos : List.of(other, farm.above(), farm)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		return after.getValue(FarmlandBlock.MOISTURE);
	}
}
