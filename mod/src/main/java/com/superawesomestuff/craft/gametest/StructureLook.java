package com.superawesomestuff.craft.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Measures what makes a generated structure look good or bad, the way docs/research/minecraft-building.md measured vanilla's.
 * It only looks at whole blocks that face the inside, so draw the inside with cave air.
 *
 * @param flatRun  half of all wall faces are in a flat stretch this long or shorter. Vanilla: 2 or 3. A bare room: its width
 * @param sameNext how often a block has the same block beside it. Vanilla: 0.84 to 0.88. Low means noise
 * @param blocks   every block that makes up at least 1%, most common first
 */
record StructureLook(int flatRun, double sameNext, List<String> blocks) {
	static StructureLook measure(ServerLevel level, BoundingBox box) {
		Map<Block, Integer> counts = new HashMap<>();
		List<Integer> runs = new ArrayList<>();
		int same = 0, pairs = 0;
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (!level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
				continue;
			}
			boolean inside = false;
			for (Direction direction : Direction.values()) {
				if (!faces(level, pos, direction)) {
					continue;
				}
				inside = true;
				if (direction.getAxis().isHorizontal()) {
					Direction along = direction.getClockWise();
					int run = 1;
					for (int way : new int[] {-1, 1}) {
						for (int i = 1; i < 64 && faces(level, pos.relative(along, way * i), direction); i++) {
							run++;
						}
					}
					runs.add(run);
				}
			}
			if (inside) {
				Block block = level.getBlockState(pos).getBlock();
				counts.merge(block, 1, Integer::sum);
				for (Direction next : List.of(Direction.EAST, Direction.SOUTH, Direction.UP)) {
					BlockState other = level.getBlockState(pos.relative(next));
					if (other.isCollisionShapeFullBlock(level, pos.relative(next))) {
						pairs++;
						same += other.is(block) ? 1 : 0;
					}
				}
			}
		}
		runs.sort(null);
		int total = counts.values().stream().mapToInt(i -> i).sum();
		List<String> blocks = counts.entrySet().stream().filter(e -> e.getValue() * 100 >= total)
			.sorted(Comparator.comparing(e -> -e.getValue()))
			.map(e -> e.getKey().getDescriptionId().replaceFirst(".*\\.", "") + " " + e.getValue() * 100 / total + "%").toList();
		return new StructureLook(runs.get(runs.size() / 2), (double) same / pairs, blocks);
	}

	private static boolean faces(ServerLevel level, BlockPos pos, Direction direction) {
		return level.getBlockState(pos).isCollisionShapeFullBlock(level, pos) && level.getBlockState(pos.relative(direction)).is(Blocks.CAVE_AIR);
	}
}
