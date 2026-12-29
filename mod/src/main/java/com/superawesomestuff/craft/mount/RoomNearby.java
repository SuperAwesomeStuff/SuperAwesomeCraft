package com.superawesomestuff.craft.mount;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Decides whether a mount has enough room where its rider teleports to, and where else they can arrive
 * (docs/season-1/getting-around/README.md#horses-donkeys-and-mules). It walks outwards from there as a player could,
 * through doors and up ladders, so they don't end up on a roof or in a sealed cave. The nearest place under the open sky
 * wins, then the nearest one indoors with space to walk around, then any that fits. If there's no way to one, it's the
 * nearest place on the surface, or the nearest cave in the Nether, and then the first place straight up.
 */
final class RoomNearby {
	/** How far from the arrival point it looks, in blocks along each axis. */
	static final int REACH = 16;
	/** The widest mount, the Happy Ghast, reaches this far past the block it's placed at. */
	private static final int MARGIN = 3;
	/** Indoors, a mount needs this many blocks it can walk to, as in a room of 5 by 5. */
	private static final int SPACE = 16;
	private static final int DROP = 3;
	/** What a player walks onto without jumping. */
	private static final double LOW = 0.6;

	private final ServerLevel level;
	private final Vec3 from;
	private final EntityType<?> type;
	private final double width;
	private final double height;
	/** Whether it's a Nautilus, which dries out on land, or an undead one, which burns there. */
	private final boolean swims;
	/** Whether riders come off it under water. They don't on a Skeleton Horse. */
	private final boolean sheds;
	private final Map<BlockPos, Optional<Vec3>> fits = new HashMap<>();
	/** Blocks in places with less than {@link #SPACE}. */
	private final Set<BlockPos> cramped = new HashSet<>();

	/** For a {@code mount} that is {@code height} tall with whoever is on it. Loads the chunks around {@code from}. */
	RoomNearby(ServerLevel level, Vec3 from, LivingEntity mount, double height) {
		this.level = level;
		this.from = from;
		this.type = mount.getType();
		this.width = mount.getBbWidth();
		this.height = height;
		this.swims = this.type.builtInRegistryHolder().is(EntityTypeTags.AQUATIC);
		this.sheds = this.type.builtInRegistryHolder().is(EntityTypeTags.DISMOUNTS_UNDERWATER);
	}

	/** Whether a mount at {@code spot} is in water if it lives there, and otherwise not so deep that its rider comes off. */
	boolean canStay(Vec3 spot) {
		return this.swims ? isWater(BlockPos.containing(spot)) : !this.sheds || !isWater(BlockPos.containing(spot.add(0, this.height - 0.5, 0)));
	}

	/** Whether a mount at {@code spot}, where it fits, is indoors with too little space to walk around. */
	boolean isCramped(Vec3 spot) {
		if (isWater(BlockPos.containing(spot))) {
			return false;
		}
		List<BlockPos> under = new ArrayList<>();
		// It may stand on the line between two blocks.
		for (int side = 0; side < 4; side++) {
			BlockPos pos = feet(spot.add(side % 2 * -0.5, 0, side / 2 * -0.5));
			if (isOutdoors(pos)) {
				return false;
			}
			BlockPos floor = land(pos, REACH);
			if (floor != null) {
				under.add(floor);
				continue;
			}
			// On top of a fence, say, it's the floor beside it that counts.
			for (Direction beside : Direction.Plane.HORIZONTAL) {
				floor = isOpen(pos.relative(beside)) ? land(pos.relative(beside), DROP) : null;
				if (floor != null) {
					under.add(floor);
				}
			}
		}
		return !under.isEmpty() && !hasSpace(under);
	}

	/**
	 * The best place. {@code tight} is a cramped one that was found already. Null only if the mount lives in water and there's
	 * none.
	 */
	@Nullable Vec3 find(@Nullable Vec3 tight) {
		int around = REACH + MARGIN;
		ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(this.from.add(-around, 0, -around))), ChunkPos.containing(BlockPos.containing(this.from.add(around, 0, around))))
			.forEach(chunk -> this.level.getChunk(chunk.x(), chunk.z()));
		Vec3 reachable = walk(tight);
		if (reachable != null) {
			return reachable;
		}
		if (this.swims) {
			Vec3 roomy = cave(true);
			return roomy != null ? roomy : cave(false);
		}
		Vec3 nearest = this.level.dimensionType().hasCeiling() ? cave(true) : surface();
		return nearest != null ? nearest : above();
	}

	private @Nullable Vec3 walk(@Nullable Vec3 tight) {
		BlockPos start = feet(this.from);
		Queue<BlockPos> next = new ArrayDeque<>();
		// What's through iron doors comes last, and only as a way outdoors, so that a pearl doesn't get anyone into a vault.
		Queue<BlockPos> locked = new ArrayDeque<>();
		boolean unlocked = false;
		Set<BlockPos> seen = new HashSet<>();
		BlockPos floor = land(start, REACH);
		// Some places aren't floor, like the top of a fence, but there's a way down beside them.
		visit(floor != null ? floor : start, start, next, seen);
		Vec3 indoors = null;
		while (!next.isEmpty() || !locked.isEmpty()) {
			unlocked |= next.isEmpty();
			BlockPos pos = next.isEmpty() ? locked.remove() : next.remove();
			if (!seen.add(pos)) {
				continue;
			}
			boolean outdoors = isOutdoors(pos);
			Vec3 spot = outdoors || indoors == null && !unlocked ? fit(pos) : null;
			if (spot != null) {
				if (outdoors) {
					return spot;
				}
				tight = tight == null ? spot : tight;
				if (hasSpace(List.of(pos))) {
					indoors = spot;
				}
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos beside = pos.relative(side);
				if (isOpen(beside)) {
					BlockPos below = land(beside, DROP);
					visit(below, start, isLocked(pos, side) || below != null && isLocked(below) ? locked : next, seen);
				} else if (isPassable(pos.above()) && isPassable(pos.above(2)) && isOpen(beside.above()) && isFloor(beside)) {
					visit(beside.above(), start, isLocked(pos) || isLocked(pos.above(), side) || isLocked(beside.above()) ? locked : next, seen);
				}
			}
			if (isClimbable(pos) && isPassable(pos.above()) && isOpen(pos.above())) {
				visit(pos.above(), start, isLocked(pos) || isLocked(pos.above()) ? locked : next, seen);
			}
			if ((isClimbable(pos) || isClimbable(pos.below())) && isOpen(pos.below())) {
				visit(pos.below(), start, isLocked(pos) || isLocked(pos.below()) ? locked : next, seen);
			}
		}
		return indoors != null ? indoors : tight;
	}

	/** Whether the mount can walk to {@link #SPACE} blocks from {@code from}, a step up or down at a time. */
	private boolean hasSpace(List<BlockPos> from) {
		Queue<BlockPos> next = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		for (BlockPos pos : from) {
			if (this.cramped.contains(pos)) {
				return false;
			}
			if (fit(pos) != null && seen.add(pos)) {
				next.add(pos);
			}
		}
		while (!next.isEmpty()) {
			BlockPos pos = next.remove();
			for (Direction side : Direction.Plane.HORIZONTAL) {
				for (int up = -1; up <= 1; up++) {
					BlockPos beside = pos.relative(side).above(up);
					if (!seen.contains(beside) && fit(beside) != null) {
						seen.add(beside);
						next.add(beside);
					}
				}
			}
			if (seen.size() >= SPACE) {
				return true;
			}
		}
		this.cramped.addAll(seen);
		return false;
	}

	private void visit(@Nullable BlockPos pos, BlockPos start, Queue<BlockPos> next, Set<BlockPos> seen) {
		if (pos != null && pos.distChessboard(start) <= REACH && !seen.contains(pos)) {
			next.add(pos);
		}
	}

	/** The nearest place on the surface, however far down the player is. */
	private @Nullable Vec3 surface() {
		BlockPos centre = BlockPos.containing(this.from);
		Vec3 best = null;
		for (BlockPos column : BlockPos.betweenClosed(centre.offset(-REACH, 0, -REACH), centre.offset(REACH, 0, REACH))) {
			BlockPos top = new BlockPos(column.getX(), surfaceAt(column), column.getZ());
			Vec3 spot = top.getY() > this.level.getMinY() && isOpen(top) ? fit(top) : null;
			if (spot != null && (best == null || spot.distanceToSqr(this.from) < best.distanceToSqr(this.from))) {
				best = spot;
			}
		}
		return best;
	}

	/** The nearest place under the Nether's roof, if {@code roomy} with space to walk around, whether or not there's a way to it. */
	private @Nullable Vec3 cave(boolean roomy) {
		BlockPos centre = BlockPos.containing(this.from);
		int roof = this.level.getMinY() + this.level.dimensionType().logicalHeight();
		Vec3 best = null;
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-REACH, -REACH, -REACH), centre.offset(REACH, REACH, REACH))) {
			if (pos.getY() < roof && isOpen(pos) && (best == null || pos.distToCenterSqr(this.from) < best.distanceToSqr(this.from))) {
				BlockPos at = pos.immutable();
				Vec3 spot = fit(at);
				if (spot != null && (!roomy || hasSpace(List.of(at)))) {
					best = spot;
				}
			}
		}
		return best;
	}

	/** The first place straight up where the mount can stand or float. There is always one, if only on top of everything. */
	private Vec3 above() {
		int top = this.level.getMaxY() + 1;
		BlockPos start = BlockPos.containing(this.from).atY(Math.min(BlockPos.containing(this.from).getY(), top));
		IntStream heights = IntStream.rangeClosed(start.getY(), top);
		int roof = this.level.getMinY() + this.level.dimensionType().logicalHeight();
		if (this.level.dimensionType().hasCeiling() && start.getY() < roof) {
			// The top of the Nether's roof is hard to get off, so straight down comes before it.
			heights = IntStream.concat(IntStream.range(start.getY(), roof), IntStream.concat(
				IntStream.iterate(start.getY() - 1, y -> y >= this.level.getMinY(), y -> y - 1), IntStream.rangeClosed(roof, top)));
		}
		for (int y : heights.toArray()) {
			Vec3 spot = fit(start.atY(y));
			spot = spot == null && isWater(start.atY(y)) ? clear(start.atY(y)) : spot;
			if (spot != null) {
				return spot;
			}
		}
		// It could be on top of a wall, or over lava.
		for (int y = start.getY(); y < top; y++) {
			Vec3 spot = clear(start.atY(y));
			if (spot != null) {
				return spot;
			}
		}
		return insideBorder(Vec3.atBottomCenterOf(start.atY(top)));
	}

	/** Where the mount is clear of blocks and lava at {@code pos}, whatever is below, and can stay. */
	private @Nullable Vec3 clear(BlockPos pos) {
		for (double x : new double[] {0.5, 0, 1}) {
			for (double z : new double[] {0.5, 0, 1}) {
				Vec3 spot = insideBorder(Vec3.atLowerCornerOf(pos).add(x, 0, z));
				AABB box = MountTeleport.box(spot, this.width, this.height);
				if (canStay(spot) && this.level.noBlockCollision(null, box)
					&& BlockPos.betweenClosedStream(box).noneMatch(at -> this.level.getFluidState(at).is(FluidTags.LAVA))) {
					return spot;
				}
			}
		}
		return null;
	}

	/** {@code spot}, moved in if a mount there would stick out of the world border. */
	private Vec3 insideBorder(Vec3 spot) {
		WorldBorder border = this.level.getWorldBorder();
		if (!border.isWithinBounds(this.from)) {
			return spot;
		}
		double half = this.width / 2;
		return new Vec3(Math.max(border.getMinX() + half, Math.min(border.getMaxX() - half, spot.x)), spot.y,
			Math.max(border.getMinZ() + half, Math.min(border.getMaxZ() - half, spot.z)));
	}

	/** Where the mount stands if it fits at {@code pos}, in the middle of the block or shifted half a block. */
	private @Nullable Vec3 fit(BlockPos pos) {
		Optional<Vec3> known = this.fits.get(pos);
		if (known == null) {
			known = Optional.ofNullable(findFit(pos));
			this.fits.put(pos, known);
		}
		return known.orElse(null);
	}

	private @Nullable Vec3 findFit(BlockPos pos) {
		double low = top(pos);
		double floor = low > 0 || this.swims ? low : top(pos.below()) - 1;
		if (low > LOW || (this.swims ? !isWater(pos) : low == 0 && !isFloor(pos.below()))) {
			return null;
		}
		for (double x = 0.5; x <= 1; x += 0.5) {
			for (double z = 0.5; z <= 1; z += 0.5) {
				Vec3 spot = new Vec3(pos.getX() + x, pos.getY() + floor, pos.getZ() + z);
				AABB box = MountTeleport.box(spot, this.width, this.height);
				if (MountTeleport.isInBorder(this.level, this.from, box) && this.level.noBlockCollision(null, box)
					&& BlockPos.betweenClosedStream(box.expandTowards(0, -1, 0)).allMatch(this::isSafe)) {
					return spot;
				}
			}
		}
		return null;
	}

	private boolean isSafe(BlockPos pos) {
		BlockState state = this.level.getBlockState(pos);
		return (state.getFluidState().isEmpty() || this.swims && isWater(pos)) && !this.type.isBlockDangerous(state) && !NodeEvaluator.isBurningBlock(state) && !state.is(BlockTags.PORTALS);
	}

	private boolean isOutdoors(BlockPos pos) {
		return !this.level.dimensionType().hasCeiling() && pos.getY() >= surfaceAt(pos);
	}

	private int surfaceAt(BlockPos pos) {
		return this.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
	}

	/** The block that someone at {@code at} has their feet in, or the one below if a ceiling leaves no room for their head. */
	private BlockPos feet(Vec3 at) {
		BlockPos pos = BlockPos.containing(at);
		double top = top(pos);
		if (top > LOW && at.y > pos.getY() + top - 1e-4) {
			// On something nearly a block high, such as a path.
			return pos.above();
		}
		return !isOpen(pos) && isOpen(pos.below()) && !isLocked(pos.below()) ? pos.below() : pos;
	}

	/** Falls from {@code pos} to something to stand, climb or swim on, at most {@code drop} blocks down. */
	private @Nullable BlockPos land(BlockPos pos, int drop) {
		for (int i = 0; i <= drop && isOpen(pos); i++, pos = pos.below()) {
			if (top(pos) > 0 || isFloor(pos.below()) || isClimbable(pos)) {
				return pos;
			}
		}
		return null;
	}

	/** Whether a player fits with their feet at {@code pos}. */
	private boolean isOpen(BlockPos pos) {
		return (isPassable(pos) || top(pos) <= LOW) && isPassable(pos.above());
	}

	private boolean isPassable(BlockPos pos) {
		BlockState state = this.level.getBlockState(pos);
		Block block = state.getBlock();
		return !state.getFluidState().is(FluidTags.LAVA)
			&& (block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock || state.is(BlockTags.CLIMBABLE)
				|| state.getCollisionShape(this.level, pos).isEmpty());
	}

	/** Whether someone at {@code pos} who goes to that {@code side} passes through an iron door. */
	private boolean isLocked(BlockPos pos, Direction side) {
		return BlockPos.betweenClosedStream(pos, pos.above())
			.anyMatch(at -> ironPanel(at) == side || ironPanel(at.relative(side)) == side.getOpposite());
	}

	/** Whether an iron trapdoor lies between the feet and the head of someone at {@code pos}. */
	private boolean isLocked(BlockPos pos) {
		return ironPanel(pos) == Direction.UP || ironPanel(pos.above()) == Direction.DOWN;
	}

	/** The side of the block that an iron door or trapdoor there covers. */
	private @Nullable Direction ironPanel(BlockPos pos) {
		BlockState state = this.level.getBlockState(pos);
		if (!state.is(Blocks.IRON_TRAPDOOR) && !(state.getBlock() instanceof DoorBlock door && !door.type().canOpenByHand())) {
			return null;
		}
		AABB panel = state.getCollisionShape(this.level, pos).bounds();
		for (Direction.Axis axis : Direction.Axis.VALUES) {
			if (panel.max(axis) - panel.min(axis) < 0.5) {
				return panel.min(axis) == 0 ? axis.getNegative() : axis.getPositive();
			}
		}
		return null;
	}

	private boolean isWater(BlockPos pos) {
		return this.level.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Whether a player can go straight up and down at {@code pos}: a ladder, water, or the trapdoor at the end of a ladder. */
	private boolean isClimbable(BlockPos pos) {
		BlockState state = this.level.getBlockState(pos);
		return state.is(BlockTags.CLIMBABLE) || isWater(pos) || state.getBlock() instanceof TrapDoorBlock;
	}

	/** Something to stand on that isn't as high as a fence. */
	private boolean isFloor(BlockPos pos) {
		double top = top(pos);
		return top > 0 && top <= 1;
	}

	private double top(BlockPos pos) {
		VoxelShape shape = this.level.getBlockState(pos).getCollisionShape(this.level, pos);
		return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
	}
}
