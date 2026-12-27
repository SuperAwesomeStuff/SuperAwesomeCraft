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
 * A big vein, placed as vanilla places ore: anywhere in the rock, whether or not it shows. If the spot it picks is in the air, there's
 * no vein. Unlike vanilla's ore it has an exact size, and it keeps out of structures.
 *
 * @param blocks how many blocks of ore it has. It gets fewer only where it runs out of rock.
 * @param height where it starts. The origin only gives the column.
 */
public record OreVein(BlockState ore, IntProvider blocks, HeightProvider height) implements Feature {
	public static final MapCodec<OreVein> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BlockState.CODEC.fieldOf("ore").forGetter(OreVein::ore),
		IntProviders.POSITIVE_CODEC.fieldOf("blocks").forGetter(OreVein::blocks),
		HeightProvider.CODEC.fieldOf("height").forGetter(OreVein::height)).apply(i, OreVein::new));
	/** Up to this many blocks are added to each distance, for a ragged edge. */
	private static final double RAGGED = 1.5;

	@Override
	public MapCodec<OreVein> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		Room room = new Room(level, ChunkPos.containing(origin), new HashMap<>());
		BlockPos start = origin.atY(height.sample(random, VerticalAnchor.Context.from(generator, level)));
		if (!room.allows(start) || !level.getBlockState(start).is(BlockTags.BASE_STONE_NETHER)) {
			return false;
		}
		grow(level, random, start, room);
		return true;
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
					queue.add(new Next(next, Math.sqrt(next.distSqr(start)) + random.nextDouble() * RAGGED));
				}
			}
		}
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
