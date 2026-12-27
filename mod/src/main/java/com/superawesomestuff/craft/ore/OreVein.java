package com.superawesomestuff.craft.ore;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * A vein that shows on a wall or ceiling. From a spot in the air above or below its origin it looks sideways or up for rock, and
 * grows from there.
 *
 * @param blocks how many blocks of ore it has. It gets fewer only where it runs out of rock.
 * @param height where to look for that spot in the air. The origin only gives the column.
 * @param ground how far below that spot there has to be something to stand on, so nobody has to bridge a lava lake or build up to the roof
 */
public record OreVein(BlockState ore, IntProvider blocks, HeightProvider height, int ground) implements Feature {
	public static final MapCodec<OreVein> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BlockState.CODEC.fieldOf("ore").forGetter(OreVein::ore),
		IntProviders.POSITIVE_CODEC.fieldOf("blocks").forGetter(OreVein::blocks),
		HeightProvider.CODEC.fieldOf("height").forGetter(OreVein::height),
		ExtraCodecs.POSITIVE_INT.fieldOf("ground").forGetter(OreVein::ground)).apply(i, OreVein::new));
	/** Most spots are inside rock, or have none in reach. With this many, nearly every column finds one. */
	private static final int TRIES = 64;
	/** Features may only write one chunk away, so this leaves 8 blocks for the vein itself. */
	private static final int REACH = 8;
	/** How much further away a block with no open side counts, so the vein spreads over the wall a little more than into it. */
	private static final double BURIED = 1.2;
	/** Up to this many blocks are added to each distance, for a ragged edge. */
	private static final double RAGGED = 1.5;

	@Override
	public MapCodec<OreVein> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		Room room = new Room(level, ChunkPos.containing(origin), new HashMap<>());
		VerticalAnchor.Context heights = VerticalAnchor.Context.from(generator, level);
		for (int tries = 0; tries < TRIES; tries++) {
			BlockPos air = origin.atY(height.sample(random, heights));
			BlockPos start = level.isEmptyBlock(air) && hasGround(level, air) ? findRock(level, random, air) : null;
			if (start != null && room.allows(start)) {
				grow(level, random, start, room);
				return true;
			}
		}
		return false;
	}

	/** Whether there's something to stand on not far below. Lava isn't. */
	private boolean hasGround(WorldGenLevel level, BlockPos air) {
		for (int down = 1; down <= ground; down++) {
			BlockState state = level.getBlockState(air.below(down));
			if (!state.isAir()) {
				return state.getFluidState().isEmpty();
			}
		}
		return false;
	}

	/** The first block in a random direction, from level to straight up. Null if it isn't rock, or is too far. */
	private static BlockPos findRock(WorldGenLevel level, RandomSource random, BlockPos air) {
		double up = random.nextDouble();
		double turn = random.nextDouble() * Math.TAU;
		double sideways = Math.sqrt(1 - up * up);
		for (double along = 1; along <= REACH; along += 0.5) {
			BlockPos pos = BlockPos.containing(air.getX() + 0.5 + Math.cos(turn) * sideways * along, air.getY() + 0.5 + up * along,
				air.getZ() + 0.5 + Math.sin(turn) * sideways * along);
			BlockState state = level.getBlockState(pos);
			if (!state.isAir()) {
				return state.is(BlockTags.BASE_STONE_NETHER) ? pos : null;
			}
		}
		return null;
	}

	/** Takes the nearest rock first, always joined to what it already has. */
	private void grow(WorldGenLevel level, RandomSource random, BlockPos start, Room room) {
		record Next(BlockPos pos, double cost) {
		}
		int wanted = blocks.sample(random);
		int placed = 0;
		Set<BlockPos> seen = new HashSet<>();
		PriorityQueue<Next> queue = new PriorityQueue<>(Comparator.comparingDouble(Next::cost));
		seen.add(start);
		queue.add(new Next(start, 0));
		while (placed < wanted && !queue.isEmpty()) {
			BlockPos pos = queue.poll().pos();
			level.setBlock(pos, ore, Block.UPDATE_CLIENTS);
			placed++;
			for (Direction side : Direction.values()) {
				BlockPos next = pos.relative(side);
				if (seen.add(next) && room.allows(next) && level.getBlockState(next).is(BlockTags.BASE_STONE_NETHER)) {
					double distance = Math.sqrt(next.distSqr(start)) * (isOpen(level, next, room) ? 1 : BURIED);
					queue.add(new Next(next, distance + random.nextDouble() * RAGGED));
				}
			}
		}
	}

	private static boolean isOpen(WorldGenLevel level, BlockPos pos, Room room) {
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			if (room.inReach(beside) && level.isEmptyBlock(beside)) {
				return true;
			}
		}
		return false;
	}

	/** Where the vein may go: at most one chunk from its own, and never in a structure, whose blackstone and basalt look like rock. */
	private record Room(WorldGenLevel level, ChunkPos middle, Map<ChunkPos, List<BoundingBox>> built) {
		boolean inReach(BlockPos pos) {
			return middle.getChessboardDistance(ChunkPos.containing(pos)) <= 1 && !level.isOutsideBuildHeight(pos);
		}

		boolean allows(BlockPos pos) {
			return inReach(pos) && built.computeIfAbsent(ChunkPos.containing(pos), this::pieces).stream().noneMatch(box -> box.isInside(pos));
		}

		private List<BoundingBox> pieces(ChunkPos chunk) {
			StructureManager structures = level.getLevel().structureManager();
			if (level instanceof WorldGenRegion region) {
				structures = structures.forWorldGenRegion(region);
			}
			List<BoundingBox> boxes = new ArrayList<>();
			for (Map.Entry<Structure, LongSet> in : level.getChunk(chunk.x(), chunk.z(), ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) {
				for (LongIterator starts = in.getValue().iterator(); starts.hasNext(); ) {
					ChunkPos at = ChunkPos.unpack(starts.nextLong());
					if (!level.hasChunk(at.x(), at.z())) {
						// It starts further away than a feature can look, so where its pieces are isn't known. Keep out of the whole chunk.
						return List.of(BoundingBox.infinite());
					}
					StructureStart start = structures.getStartForStructure(in.getKey(), level.getChunk(at.x(), at.z(), ChunkStatus.STRUCTURE_STARTS));
					if (start != null) {
						start.getPieces().stream().map(StructurePiece::getBoundingBox).filter(box -> near(box, chunk)).forEach(boxes::add);
					}
				}
			}
			return boxes;
		}

		private static boolean near(BoundingBox box, ChunkPos chunk) {
			return box.intersects(chunk.getMinBlockX(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), chunk.getMaxBlockZ());
		}
	}
}
