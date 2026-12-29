package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleLine;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A hop up over an edge, on the rope ({@link GrappleRopeClient}). It knows where the player stands afterwards, so it can
 * get them out from under what's overhead first, and set them down on something.
 */
final class GrappleHop {
	/** How long a hop may take to line up, and then again to land. */
	static final int TICKS = 20;
	/** How far out from the line's edge the middle of the body goes up. Up against a wall it's 0.25. */
	private static final double CLEAR = 0.3;
	/** How far in over the edge it's set down. The second is for a ledge with something on it. */
	private static final double[] DEEP = {0.25, 0.05};
	/** How much taller than the edge something on it or next to it may be. They're wider than the line, so it can be in their way. */
	private static final double TALLER = 1.5;
	/** How far along the edge it looks for room, in tenths of a block to either side. */
	private static final int ALONG = 5;
	/** Room to leave around where they go: the movement keys push them off course a little. */
	private static final double MARGIN = 0.03;
	/** The highest step the rope can leave them hanging in front of: what a jump would clear from the ground. */
	private static final double STEP = 1.25;

	/** The height to get their feet over. */
	private final double top;
	/** Where they line up, go up, and are set down. Only x and z count. */
	private final Vec3 under, rise, onto;
	private boolean launched;
	/** Whether their feet have been over the top, so they're on their way in. */
	private boolean cleared;

	private GrappleHop(double top, Vec3 under, Vec3 rise, Vec3 onto) {
		this.top = top;
		this.under = under;
		this.rise = rise;
		this.onto = onto;
	}

	/** Over a top edge that the line bends at, or null if there's no room for them on it. */
	static @Nullable GrappleHop over(LocalPlayer player, GrappleLine.Bend lip) {
		Vec3 out = new Vec3(lip.out().x, 0, lip.out().z);
		Vec3 along = new Vec3(out.z, 0, out.x).scale(ALONG * 0.1);
		AABB there = at(player, lip.at().subtract(out.scale(DEEP[0])), lip.top()).setMaxY(lip.top() + TALLER).expandTowards(along).expandTowards(along.scale(-1));
		TreeSet<Double> tops = new TreeSet<>(tops(player, there));
		tops.add(lip.top());
		for (double top : tops.subSet(lip.top(), true, lip.top() + TALLER, true)) {
			GrappleHop hop = find(player, lip.at(), out, top);
			if (hop != null) {
				return hop;
			}
		}
		return null;
	}

	/** Straight at a top edge, for a press of jump where {@link #over} finds no room. */
	static GrappleHop anyway(LocalPlayer player, GrappleLine.Bend lip) {
		Vec3 out = new Vec3(lip.out().x, 0, lip.out().z);
		return new GrappleHop(lip.top(), player.position(), lip.at().add(out.scale(CLEAR)), lip.at().subtract(out.scale(DEEP[0])));
	}

	/**
	 * Up the step they're pressed against, or something on it, if the rope can't lift them over it: it only brings their
	 * hands level with {@code anchor}. Null if there is no such step.
	 */
	static @Nullable GrappleHop up(LocalPlayer player, Vec3 anchor) {
		Vec3 in = anchor.subtract(player.position());
		for (Direction.Axis axis : Math.abs(in.x) > Math.abs(in.z) ? new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z} : new Direction.Axis[] {Direction.Axis.Z, Direction.Axis.X}) {
			Vec3 toward = Vec3.ZERO.with(axis, Math.signum(in.get(axis)));
			if (player.level().noCollision(player, player.getBoundingBox().move(toward.scale(0.01)))) {
				if (Math.abs(in.get(axis)) > Grapple.HOP_REACH) {
					// The rope still has a way to pull them, along whatever is at their side.
					return null;
				}
				continue;
			}
			Vec3 edge = player.position().add(toward.scale(0.25));
			AABB ahead = at(player, edge.add(toward.scale(DEEP[0])), player.getY());
			TreeSet<Double> tops = new TreeSet<>(tops(player, ahead));
			Double step = tops.higher(player.getY());
			if (step == null || step > player.getY() + STEP) {
				continue;
			}
			for (double top : tops.subSet(step, true, step + TALLER, true)) {
				GrappleHop hop = anchor.y <= top + Grapple.HOLD_HEIGHT ? find(player, edge, toward.scale(-1), top) : null;
				if (hop != null) {
					return hop;
				}
			}
		}
		return null;
	}

	/** How high everything in {@code box} reaches. */
	private static List<Double> tops(LocalPlayer player, AABB box) {
		List<Double> tops = new ArrayList<>();
		for (VoxelShape shape : player.level().getBlockCollisions(player, box)) {
			for (AABB part : shape.toAabbs()) {
				if (part.intersects(box)) {
					tops.add(part.maxY);
				}
			}
		}
		return tops;
	}

	/** A hop over {@code edge} onto {@code top}, at the nearest place along it with room to go up and ground to stand on. */
	private static @Nullable GrappleHop find(LocalPlayer player, Vec3 edge, Vec3 out, double top) {
		Vec3 along = new Vec3(out.z, 0, out.x);
		double outside = Math.max(CLEAR, player.position().subtract(edge).dot(out));
		for (double deep : DEEP) {
			for (int i = 0; i <= 2 * ALONG; i++) {
				Vec3 here = edge.add(along.scale((i % 2 == 0 ? -i / 2 : (i + 1) / 2) * 0.1));
				Vec3 onto = here.subtract(out.scale(deep));
				if (!free(player, at(player, onto, top + 0.1).inflate(MARGIN, 0, MARGIN)) || free(player, at(player, onto, top - 0.1))) {
					continue;
				}
				Vec3 under = here.add(out.scale(outside));
				if (free(player, rising(player, under, top).inflate(MARGIN, 0, MARGIN))) {
					return new GrappleHop(top, under, here.add(out.scale(CLEAR)), onto);
				}
				// The line can lie on the far edge of something thin, like a fence. Then they come from this side of it.
				Vec3 from = player.position();
				if (canRise(player, from, top) && free(player, at(player, from, top + 0.1).expandTowards(onto.x - from.x, 0, onto.z - from.z))) {
					return new GrappleHop(top, from, from, onto);
				}
			}
		}
		return null;
	}

	/** Whether they stand on what it hopped at, or higher. */
	boolean landed(LocalPlayer player) {
		return player.onGround() && player.getY() > top - 0.05;
	}

	/** Moves them for one tick. Returns whether that was the tick it took off. */
	boolean steer(LocalPlayer player) {
		if (!launched) {
			if (!canRise(player, player.position(), top)) {
				player.setDeltaMovement(toward(player, under, 0));
				return false;
			}
			launched = true;
			player.setDeltaMovement(toward(player, rise, Grapple.hop(player.position(), top, player.getDeltaMovement()).y));
			return true;
		}
		boolean over = player.getY() >= top - 0.05;
		cleared |= over;
		Vec3 left = (cleared ? onto : rise).subtract(player.position()).with(Direction.Axis.Y, 0);
		boolean there = cleared && left.lengthSqr() < 0.01;
		// Over the edge they go in just above the top, low enough for an opening two blocks high.
		player.setDeltaMovement(toward(player, cleared ? onto : rise, over && !there ? top + 0.1 - player.getY() : player.getDeltaMovement().y));
		return false;
	}

	private static Vec3 toward(LocalPlayer player, Vec3 to, double up) {
		return new Vec3(Math.clamp(to.x - player.getX(), -Grapple.HOP_TOWARD, Grapple.HOP_TOWARD), up,
			Math.clamp(to.z - player.getZ(), -Grapple.HOP_TOWARD, Grapple.HOP_TOWARD));
	}

	/** Whether nothing is overhead on the way from their height to {@code top}. */
	private static boolean canRise(LocalPlayer player, Vec3 at, double top) {
		return free(player, rising(player, at, top));
	}

	private static AABB rising(LocalPlayer player, Vec3 at, double top) {
		return at(player, at, player.getY()).expandTowards(0, Math.max(0, top + 0.1 - player.getY()), 0);
	}

	private static AABB at(LocalPlayer player, Vec3 at, double y) {
		return player.getBoundingBox().move(at.x - player.getX(), y - player.getY(), at.z - player.getZ());
	}

	private static boolean free(LocalPlayer player, AABB box) {
		return player.level().noCollision(player, box);
	}
}
