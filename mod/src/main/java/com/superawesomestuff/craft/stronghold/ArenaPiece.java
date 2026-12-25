package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** The whole {@link Island}, placed one chunk at a time. */
public class ArenaPiece extends StructurePiece {
	public static final StructurePieceType TYPE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, SuperAwesomeCraft.id("nether_arena"),
		(StructurePieceType.ContextlessType) ArenaPiece::new);
	/** Neighbours don't react, as in world generation. */
	private static final int PLACE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private final BlockPos middle;
	private final long seed;

	public ArenaPiece(BlockPos middle, long seed) {
		super(TYPE, 0, box(middle));
		this.middle = middle;
		this.seed = seed;
	}

	public ArenaPiece(CompoundTag tag) {
		super(TYPE, tag);
		this.middle = tag.read("Middle", BlockPos.CODEC).orElseThrow();
		this.seed = tag.getLongOr("Seed", 0);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.store("Middle", BlockPos.CODEC, this.middle);
		tag.putLong("Seed", this.seed);
	}

	BlockPos middle() {
		return this.middle;
	}

	long seed() {
		return this.seed;
	}

	private static BoundingBox box(BlockPos middle) {
		return BoundingBox.fromCorners(middle.offset(-ArenaModel.RADIUS, -ArenaModel.DOWN, -ArenaModel.RADIUS), middle.offset(ArenaModel.RADIUS, ArenaModel.UP, ArenaModel.RADIUS));
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox,
		ChunkPos chunk, BlockPos reference) {
		BoundingBox all = this.boundingBox;
		draw(level, this.middle, this.seed, BlockPos.betweenClosed(Math.max(all.minX(), chunkBox.minX()), Math.max(all.minY(), chunkBox.minY()), Math.max(all.minZ(), chunkBox.minZ()),
			Math.min(all.maxX(), chunkBox.maxX()), Math.min(all.maxY(), chunkBox.maxY()), Math.min(all.maxZ(), chunkBox.maxZ())));
	}

	/** Builds all of it at once in a world that's already there. */
	public static void build(WorldGenLevel level, BlockPos middle, long seed) {
		BoundingBox all = box(middle);
		draw(level, middle, seed, BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ()));
	}

	private static void draw(WorldGenLevel level, BlockPos middle, long seed, Iterable<BlockPos> within) {
		ArenaModel model = Island.model(seed);
		List<BlockPos> joined = new ArrayList<>();
		for (BlockPos pos : within) {
			int x = pos.getX() - middle.getX(), y = pos.getY() - middle.getY(), z = pos.getZ() - middle.getZ();
			BlockState state = model.get(x, y, z);
			if (state != null) {
				level.setBlock(pos, state, PLACE);
				Block block = state.getBlock();
				if (block instanceof FenceBlock || block instanceof IronBarsBlock || block instanceof WallBlock || block instanceof StairBlock) {
					joined.add(pos.immutable());
				}
			} else if (opensOnto(model, x, y, z) && level.getBlockState(pos).is(Blocks.LAVA)) {
				// Lava in the cavern's walls would run into it.
				level.setBlock(pos, Blocks.NETHERRACK.defaultBlockState(), PLACE);
			}
		}
		for (BlockPos pos : joined) {
			level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), PLACE);
			// The next chunk may not be there yet.
			level.getChunk(pos).markPosForPostProcessing(pos);
		}
		for (BlockPos pos : within) {
			var kind = model.chests.get(pos.subtract(middle));
			if (kind != null && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
				chest.setLootTable(StrongholdCanvas.loot(kind), seed + pos.asLong());
			}
		}
	}

	/** Whether there's open space beside this or under it. */
	private static boolean opensOnto(ArenaModel model, int x, int y, int z) {
		for (Direction way : Direction.values()) {
			if (way != Direction.UP && model.isOpen(x + way.getStepX(), y + way.getStepY(), z + way.getStepZ())) {
				return true;
			}
		}
		return false;
	}
}
