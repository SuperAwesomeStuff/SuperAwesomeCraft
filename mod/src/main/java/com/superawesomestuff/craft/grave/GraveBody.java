package com.superawesomestuff.craft.grave;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Where a grave's body lies, shared by the server (which works out the droop against blocks) and the renderer, so the
 * two always agree. Distances are in blocks, measured from the centre of the grave block's floor. The torso sits in the
 * grave's own block; the head reaches into the next block one way and the legs into the next block the other way.
 *
 * <p>Body frame: {@code forward} points from the feet to the head, along the floor. The body lies on its back (face up)
 * or on its front ({@link GraveBlockEntity#onBack()}).
 */
public final class GraveBody {
	/** How high above the floor the limbs' joints are (half a lying body's thickness). */
	public static final double JOINT_HEIGHT = 0.125;
	/** Torso: from {@code -TORSO_HALF} to {@code +TORSO_HALF} along forward. */
	public static final double TORSO_HALF = 0.375;
	public static final double HEAD_LENGTH = 0.5;
	public static final double LIMB_LENGTH = 0.75;
	/** How far the arms sit from the middle, sideways. */
	public static final double ARM_SIDE = 0.375;
	public static final double LEG_SIDE = 0.125;
	/** The most a part can hang down, in degrees. */
	public static final float MAX_DROOP = 80, MAX_HEAD_DROOP = 45;
	/** The most a part can fold up against a wall it would otherwise go into, in degrees. */
	public static final float MAX_RAISE = 88, MAX_HEAD_RAISE = 70;

	private GraveBody() {
	}

	/** The way the head points, for a body lying at {@code yaw} (degrees, like an entity's). */
	public static Vec3 forward(float yaw) {
		float r = yaw * Mth.DEG_TO_RAD;
		return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
	}

	/** The body's own right, along the floor. */
	public static Vec3 right(float yaw, boolean onBack) {
		Vec3 f = forward(yaw);
		// Standing, right = forward x up. Lying on the back, the face points up and the head forward, so right = up x forward.
		Vec3 up = new Vec3(0, 1, 0);
		return onBack ? up.cross(f) : f.cross(up);
	}

	/** Where a part's joint is (the neck, a shoulder or a hip), relative to the floor's centre. */
	public static Vec3 joint(int part, float yaw, boolean onBack) {
		Vec3 f = forward(yaw);
		Vec3 r = right(yaw, onBack);
		Vec3 up = new Vec3(0, JOINT_HEIGHT, 0);
		return switch (part) {
			case GraveBlockEntity.HEAD -> f.scale(TORSO_HALF).add(up);
			case GraveBlockEntity.RIGHT_ARM -> f.scale(TORSO_HALF - 0.1).add(r.scale(ARM_SIDE)).add(up);
			case GraveBlockEntity.LEFT_ARM -> f.scale(TORSO_HALF - 0.1).add(r.scale(-ARM_SIDE)).add(up);
			case GraveBlockEntity.RIGHT_LEG -> f.scale(-TORSO_HALF).add(r.scale(LEG_SIDE)).add(up);
			default -> f.scale(-TORSO_HALF).add(r.scale(-LEG_SIDE)).add(up);
		};
	}

	/** Which way a part reaches from its joint when it lies flat: the head forward, the limbs back toward the feet. */
	public static Vec3 reach(int part, float yaw) {
		Vec3 f = forward(yaw);
		return part == GraveBlockEntity.HEAD ? f : f.scale(-1);
	}

	public static double length(int part) {
		return part == GraveBlockEntity.HEAD ? HEAD_LENGTH : LIMB_LENGTH;
	}

	/** The tip of a part hanging {@code droop} degrees below flat. */
	public static Vec3 tip(int part, float yaw, boolean onBack, float droop) {
		double a = droop * Mth.DEG_TO_RAD;
		double length = length(part);
		Vec3 along = reach(part, yaw).scale(Math.cos(a) * length);
		return joint(part, yaw, onBack).add(along).add(0, -Math.sin(a) * length, 0);
	}

	/**
	 * How the limbs splay on the floor, in degrees away from the body (positive: outwards), for each part. Every grave
	 * looks a little different: a small random amount from the grave's seed is added to the cause's pose.
	 */
	public static float[] splay(GraveCause cause, long seed) {
		RandomSource random = RandomSource.create(seed);
		float[] base = switch (cause) {
			// Flat on the back, limbs flung wide.
			case FALL -> new float[] {0, 55, 55, 25, 25};
			// Thrown: limbs every which way.
			case EXPLOSION -> new float[] {0, 70, 35, 30, 10};
			// Curled up against the cold.
			case FREEZE -> new float[] {0, -10, -10, -5, -5};
			// Arms reaching forward.
			case DROWN -> new float[] {0, 150, 150, 8, 8};
			case CRUSHED -> new float[] {0, 85, 85, 30, 30};
			default -> new float[] {0, 18, 18, 8, 8};
		};
		float[] splay = new float[GraveBlockEntity.PARTS];
		for (int i = 0; i < splay.length; i++) {
			float jitter = i == GraveBlockEntity.HEAD ? 25 : 20;
			splay[i] = base[i] + (random.nextFloat() - 0.5F) * jitter;
		}
		return splay;
	}
}
