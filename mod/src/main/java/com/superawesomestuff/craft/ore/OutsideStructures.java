package com.superawesomestuff.craft.ore;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Keeps a vein clear of structures, whose blackstone, basalt and soul sand look like rock to it. */
public enum OutsideStructures implements PlacementFilter {
	INSTANCE;

	public static final MapCodec<OutsideStructures> CODEC = MapCodec.unit(INSTANCE);
	/** Further than any of our veins reaches from the spot it's placed at. */
	public static final int VEIN_REACH = 5;

	@Override
	public MapCodec<OutsideStructures> codec() {
		return CODEC;
	}

	@Override
	public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
		BoundingBox vein = new BoundingBox(origin).inflatedBy(VEIN_REACH);
		return ChunkPos.rangeClosed(ChunkPos.containing(origin), 1)
			.filter(chunk -> vein.intersects(chunk.getMinBlockX(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), chunk.getMaxBlockZ()))
			.flatMap(chunk -> pieces(context.level(), chunk).stream()).noneMatch(vein::intersects);
	}

	private static List<BoundingBox> pieces(WorldGenLevel level, ChunkPos chunk) {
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
					start.getPieces().stream().map(StructurePiece::getBoundingBox).forEach(boxes::add);
				}
			}
		}
		return boxes;
	}
}
