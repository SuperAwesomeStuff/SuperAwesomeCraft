package com.superawesomestuff.craft.grave;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How a grave's body rests on the blocks around it (docs/season-1/graves/README.md#what-it-looks-like), worked out on
 * the server and saved with the grave so every client draws the same thing:
 * <ul>
 * <li><b>Lowered:</b> on a bottom slab, path, farmland or snow layers, the body sits down on the real top.</li>
 * <li><b>Droop:</b> each limb and the head tilts down from flat in small steps until its tip would touch something,
 * so limbs flop over ledges.</li>
 * <li><b>Floating:</b> with nothing under the torso at all (the void, a lava lake), it lies flat and nothing droops.</li>
 * </ul>
 */
public final class GraveDroop {
	private static final float STEP = 5;
	/** How far below a tip to look for something holding it up. */
	private static final double TOUCH = 0.06;

	private GraveDroop() {
	}

	public static void settle(BlockGetter level, BlockPos pos, GraveBlockEntity grave) {
		float lowered = lowered(level, pos);
		double floorY = pos.getY() - lowered;
		Vec3 floor = new Vec3(pos.getX() + 0.5, floorY, pos.getZ() + 0.5);
		boolean floating = !solidAt(level, floor.add(0, -TOUCH, 0));
		float[] droop = new float[GraveBlockEntity.PARTS];
		if (!floating) {
			GraveBody.Limbs limbs = GraveBody.limbs(grave.cause(), grave.seed(), grave.onBack());
			for (int part = 0; part < GraveBlockEntity.PARTS; part++) {
				// An arm laid on the chest rests on the body, not on the ground.
				if (limbs.lift()[part] == 0) {
					droop[part] = droop(level, floor, grave.yaw(), grave.onBack(), part, limbs.splay()[part]);
				}
			}
		}
		BlockState below = level.getBlockState(pos.below());
		boolean inSnow = below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.POWDER_SNOW) || below.is(Blocks.SNOW)
			|| level.getBlockState(pos).is(BlockTags.SNOW);
		grave.settle(droop, lowered, floating, inSnow);
	}

	/** How far below the block's floor the body sits, from the top of whatever is under it. */
	static float lowered(BlockGetter level, BlockPos pos) {
		BlockPos below = pos.below();
		VoxelShape shape = level.getBlockState(below).getCollisionShape(level, below);
		if (shape.isEmpty()) {
			return 0;
		}
		double top = shape.max(net.minecraft.core.Direction.Axis.Y);
		return top > 0 && top < 1 ? (float) (1 - top) : 0;
	}

	private static float droop(BlockGetter level, Vec3 floor, float yaw, boolean onBack, int part, float splay) {
		float max = part == GraveBlockEntity.HEAD ? GraveBody.MAX_HEAD_DROOP : GraveBody.MAX_DROOP;
		if (solidAt(level, floor.add(GraveBody.tip(part, yaw, onBack, splay, 0)))) {
			// Lying flat it would go into a wall (a 1x1 hole, a step up): fold it up against the wall instead.
			float maxUp = part == GraveBlockEntity.HEAD ? GraveBody.MAX_HEAD_RAISE : GraveBody.MAX_RAISE;
			for (float angle = -STEP; angle > -maxUp; angle -= STEP) {
				Vec3 tip = floor.add(GraveBody.tip(part, yaw, onBack, splay, angle));
				Vec3 middle = floor.add(GraveBody.tip(part, yaw, onBack, splay, angle).add(GraveBody.joint(part, yaw, onBack)).scale(0.5));
				if (!solidAt(level, tip) && !solidAt(level, middle)) {
					return angle;
				}
			}
			return -maxUp;
		}
		for (float angle = 0; angle < max; angle += STEP) {
			Vec3 tip = floor.add(GraveBody.tip(part, yaw, onBack, splay, angle));
			// Lying flat, the underside of the limb is JOINT_HEIGHT below the line through the joint.
			Vec3 under = tip.add(0, -GraveBody.JOINT_HEIGHT * Math.cos(Math.toRadians(angle)) - TOUCH, 0);
			if (solidAt(level, under) || solidAt(level, tip)) {
				return angle;
			}
		}
		return max;
	}

	private static boolean solidAt(BlockGetter level, Vec3 point) {
		BlockPos pos = BlockPos.containing(point);
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof GraveBlock) {
			// Another grave's body holds a limb up as well as a slab would.
			return point.y - pos.getY() < 0.25;
		}
		VoxelShape shape = state.getCollisionShape(level, pos);
		if (shape.isEmpty()) {
			return false;
		}
		Vec3 local = point.subtract(pos.getX(), pos.getY(), pos.getZ());
		for (AABB box : shape.toAabbs()) {
			if (box.inflate(1e-4).contains(local)) {
				return true;
			}
		}
		return false;
	}
}
