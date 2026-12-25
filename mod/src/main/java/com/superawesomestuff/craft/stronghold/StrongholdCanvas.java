package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/** Places blocks for the part of a Nether Stronghold that falls in one chunk. Everything outside that chunk is skipped. */
final class StrongholdCanvas {
	/** Neighbours don't react, as in world generation. Otherwise {@code /place} would break vines while it draws them. */
	private static final int PLACE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private final WorldGenLevel level;
	private final BoundingBox chunk;
	final StrongholdBlocks blocks;
	private final List<BlockPos> connecting = new ArrayList<>();

	StrongholdCanvas(WorldGenLevel level, BoundingBox chunk, StrongholdBlocks blocks) {
		this.level = level;
		this.chunk = chunk;
		this.blocks = blocks;
	}

	void set(BlockPos pos, BlockState state) {
		if (!chunk.isInside(pos)) {
			return;
		}
		level.setBlock(pos, state, PLACE);
		if (!state.getFluidState().isEmpty()) {
			level.scheduleTick(pos, state.getFluidState().getType(), 0);
		}
		Block block = state.getBlock();
		if (block instanceof FenceBlock || block instanceof IronBarsBlock || block instanceof WallBlock) {
			connecting.add(pos.immutable());
		}
	}

	void set(BlockPos pos, Block block) {
		set(pos, block.defaultBlockState());
	}

	/** Every spot of a box that's in this chunk. */
	void within(BoundingBox box, Consumer<BlockPos> draw) {
		if (box.intersects(chunk)) {
			BlockPos.betweenClosed(Math.max(box.minX(), chunk.minX()), Math.max(box.minY(), chunk.minY()), Math.max(box.minZ(), chunk.minZ()),
				Math.min(box.maxX(), chunk.maxX()), Math.min(box.maxY(), chunk.maxY()), Math.min(box.maxZ(), chunk.maxZ())).forEach(draw);
		}
	}

	/** Whether there's nothing here. Also works a little way into the chunks around, but calls anything further away solid. */
	boolean isAir(BlockPos pos) {
		return level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4) && level.getBlockState(pos).isAir();
	}

	/** Blocks of air, water or lava from here down to the ground. 0 if this is outside the chunk, or there's no ground within {@code most}. */
	int gapBelow(BlockPos from, int most) {
		if (!chunk.isInside(from)) {
			return 0;
		}
		for (int down = 0; down <= most && !level.isOutsideBuildHeight(from.below(down)); down++) {
			BlockState state = level.getBlockState(from.below(down));
			if (!state.isAir() && state.getFluidState().isEmpty()) {
				return down;
			}
		}
		return 0;
	}

	/** Every kind of room with a chest has a table of its own. */
	private static ResourceKey<LootTable> loot(Kind room) {
		return ResourceKey.create(Registries.LOOT_TABLE, SuperAwesomeCraft.id("chests/nether_stronghold/" + room.name().toLowerCase(Locale.ROOT)));
	}

	static BlockState chestFacing(Direction facing) {
		return Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
	}

	/** Gives a chest what people kept in this kind of room. Each player rolls their own (docs/season-1/loot/README.md). */
	void fillChest(BlockPos pos, Kind room) {
		if (chunk.isInside(pos) && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
			chest.setLootTable(loot(room), (long) (blocks.random(pos, 20) * Integer.MAX_VALUE));
		}
	}

	/** One of the piglins from the first invasion. It's neutral, as in vanilla, and never despawns. */
	void zombifiedPiglin(BlockPos pos) {
		if (!chunk.isInside(pos)) {
			return;
		}
		var piglin = EntityTypes.ZOMBIFIED_PIGLIN.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (piglin != null) {
			piglin.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, blocks.random(pos, 21) * 360, 0);
			piglin.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
			piglin.setPersistenceRequired();
			level.addFreshEntityWithPassengers(piglin);
		}
	}

	/** Joins up fences, bars and walls. Ones at the edge of the chunk are joined later, when the next chunk is there. */
	void connect() {
		for (BlockPos pos : connecting) {
			BlockState state = level.getBlockState(pos);
			BlockState joined = Block.updateFromNeighbourShapes(state, level, pos);
			if (joined != state) {
				level.setBlock(pos, joined, PLACE);
			}
			level.getChunk(pos).markPosForPostProcessing(pos);
		}
	}
}
