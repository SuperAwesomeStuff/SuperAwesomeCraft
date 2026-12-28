package com.superawesomestuff.craft.fishing;

import net.minecraft.world.phys.Vec3;

/**
 * How a charged fishing rod cast flies (docs/season-1/getting-around/README.md): the longer the hold, the further the
 * bobber goes, on the same arc every time. A 45 degree cast comes down to the height it left from {@code reach} blocks
 * away, and a cast straight up rises half that.
 */
public final class RodCast {
	/** Ticks of holding use for the longest cast. */
	public static final int FULL_CHARGE = 20;
	/** The bobber's gravity in flight, in blocks a tick a tick. It flies with no drag. */
	public static final double GRAVITY = 0.05;
	/** A tap still casts this far. */
	public static final double MIN_REACH = 3;
	/** The full-charge reach in blocks, by Grapple level (0 is a rod without it). Also how far the rope lets out. */
	private static final double[] REACH = {12, 18, 24};

	private RodCast() {
	}

	public static int maxLevel() {
		return REACH.length - 1;
	}

	public static double maxReach(int grappleLevel) {
		return REACH[grappleLevel];
	}

	public static double reach(int chargeTicks, int grappleLevel) {
		return Math.max(MIN_REACH, maxReach(grappleLevel) * Math.min(1.0, (double) chargeTicks / FULL_CHARGE));
	}

	/** The launch velocity along the unit vector {@code look}. */
	public static Vec3 velocity(Vec3 look, double reach) {
		// The game applies gravity before it moves, so half a tick of it up front keeps each step on the true parabola.
		return look.scale(Math.sqrt(reach * GRAVITY)).add(0, GRAVITY / 2, 0);
	}
}
