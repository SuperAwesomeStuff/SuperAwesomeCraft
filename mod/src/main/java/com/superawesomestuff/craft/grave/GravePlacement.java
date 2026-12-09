package com.superawesomestuff.craft.grave;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/**
 * Where a grave goes (docs/season-1/graves/README.md#where-the-grave-goes). It never breaks or replaces a block: only
 * air, water and replaceable plants or snow layers count as room. From the death spot it rises out of lava, looks for
 * room (upwards first, then a few blocks outwards), then sinks through air and water until something holds it up. Lava
 * holds it up, so a grave floats on a lava lake. With nothing below at all it sinks to the bottom of the world and
 * floats there, just above the void: it's a block, so it needs nothing under it.
 */
public final class GravePlacement {
	private GravePlacement() {
	}

	/** Where to put the grave, or null if there's no room within {@code searchDistance}. */
	public static @Nullable BlockPos find(ServerLevel level, BlockPos death, int searchDistance, boolean protectVoid, boolean protectLava) {
		int minY = level.getMinY();
		int maxY = level.getMaxY();
		if (death.getY() < minY && !protectVoid) {
			return null;
		}
		WorldBorder border = level.getWorldBorder();
		BlockPos start = new BlockPos(
			Math.clamp(death.getX(), (int) Math.ceil(border.getMinX()), (int) Math.floor(border.getMaxX()) - 1),
			Math.clamp(death.getY(), minY, maxY),
			Math.clamp(death.getZ(), (int) Math.ceil(border.getMinZ()), (int) Math.floor(border.getMaxZ()) - 1));

		// Out of lava, up to its surface.
		boolean inLava = false;
		while (start.getY() < maxY && isLava(level, start)) {
			inLava = true;
			start = start.above();
		}
		if (inLava && !protectLava) {
			return null;
		}

		BlockPos spot = findRoom(level, start, searchDistance, minY, maxY);
		if (spot == null) {
			return null;
		}
		// Sink through air and water until something holds it up (or the bottom of the world).
		while (spot.getY() > minY && sinksThrough(level, spot.below())) {
			spot = spot.below();
		}
		return spot;
	}

	private static @Nullable BlockPos findRoom(ServerLevel level, BlockPos start, int distance, int minY, int maxY) {
		for (int dy = 0; dy <= distance && start.getY() + dy <= maxY; dy++) {
			BlockPos pos = start.above(dy);
			if (hasRoom(level, pos)) {
				return pos;
			}
		}
		for (int r = 1; r <= distance; r++) {
			for (int dy = -1; dy <= distance; dy++) {
				int y = start.getY() + dy;
				if (y < minY || y > maxY) {
					continue;
				}
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
							continue;
						}
						BlockPos pos = new BlockPos(start.getX() + dx, y, start.getZ() + dz);
						if (level.getWorldBorder().isWithinBounds(pos) && hasRoom(level, pos)) {
							return pos;
						}
					}
				}
			}
		}
		return null;
	}

	/** Air, water, or a replaceable plant or snow layer, with no block entity (so never another grave). */
	public static boolean hasRoom(ServerLevel level, BlockPos pos) {
		if (level.isOutsideBuildHeight(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (state.hasBlockEntity() || state.getBlock() instanceof GraveBlock) {
			return false;
		}
		FluidState fluid = state.getFluidState();
		if (fluid.is(FluidTags.LAVA)) {
			return false;
		}
		return state.isAir() || state.canBeReplaced();
	}

	private static boolean sinksThrough(ServerLevel level, BlockPos pos) {
		if (!hasRoom(level, pos)) {
			return false;
		}
		// Plants and snow layers hold it up; only air and water let it sink.
		BlockState state = level.getBlockState(pos);
		return state.isAir() || (state.getFluidState().is(FluidTags.WATER) && state.getCollisionShape(level, pos).isEmpty()
			&& state.is(net.minecraft.world.level.block.Blocks.WATER));
	}

	private static boolean isLava(ServerLevel level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.LAVA);
	}
}
