package com.superawesomestuff.craft.enchanting;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * The Grapple line's shape: from the hook, round the block corners it bends at, to the point the player holds it by.
 * The server and the rider's client each keep their own, and move it every tick.
 */
public final class GrappleLine {
	private static final int MAX_BENDS = 8;
	/** How far off a block's edge the line runs. */
	private static final double CLEARANCE = 0.05;
	/** How much further out the body is pulled, so a player 0.6 wide fits round the corner. */
	private static final double BODY = 0.3;
	/** A block this close to either end of a stretch doesn't block it: the hook and the hands may touch one. */
	private static final double END_SLACK = 0.1;
	/** This close to where a corner pulls the body, they're round it. */
	private static final double ROUND = 0.35;
	/** Bends keep this far from the ends of an edge, where the next block starts. */
	private static final double EDGE_END = 0.01;

	/**
	 * Where the line bends round a block's edge. {@code at} is where the line runs, and {@code out} is the way out of the
	 * block: -1 or 1 on the two axes across the edge, 0 along it.
	 */
	public record Bend(Vec3 at, Vec3 out) {
		/** Whether it's a top edge, one a player can get onto. */
		public boolean lip() {
			return out.y > 0;
		}

		/** Where the rope pulls the player. */
		public Vec3 pull() {
			return at.add(out.x * BODY, 0, out.z * BODY);
		}

		/** The height to stand on at a lip. */
		public double top() {
			return at.y - CLEARANCE;
		}
	}

	private final Vec3 hook;
	/** From the hook's end. */
	private final List<Bend> bends = new ArrayList<>();
	/** The last hold point. */
	private Vec3 end;

	private GrappleLine(Vec3 hook) {
		this.hook = hook;
		this.end = hook;
	}

	/**
	 * The line's first shape. The hook's own flight is clear, so running the end back along it to the hand and pulling
	 * the line taut leaves the bends the cast went over.
	 */
	public static GrappleLine along(Level level, Vec3 hook, List<Vec3> flight, Vec3 hold) {
		GrappleLine line = new GrappleLine(hook);
		for (int i = flight.size() - 1; i >= 0; i--) {
			line.moveTo(level, flight.get(i));
		}
		line.moveTo(level, hold);
		return line;
	}

	/** The hold point has moved to {@code hold}. */
	public void moveTo(Level level, Vec3 hold) {
		bend(level, hold);
		pullTaut(level, hold);
		dropMissing(level, hold);
		Bend last = last();
		if (last != null && !last.lip() && hold.distanceTo(last.pull()) <= ROUND) {
			// The body has reached the corner. The line may catch on something else on its way off it.
			bends.removeLast();
			end = last.at();
			bend(level, hold);
		}
		end = hold;
	}

	public Vec3 hook() {
		return hook;
	}

	/** The bend nearest the player, if there is one. */
	public @Nullable Bend last() {
		return bends.isEmpty() ? null : bends.getLast();
	}

	/** Where the line bends, from the hook's end. */
	public List<Vec3> corners() {
		return bends.stream().map(Bend::at).toList();
	}

	/** The line's length from the hook to the last bend. */
	public double wrapped() {
		double length = 0;
		Vec3 from = hook;
		for (Bend bend : bends) {
			length += from.distanceTo(bend.at());
			from = bend.at();
		}
		return length;
	}

	/** Adds the bends the line catches on as its end moves from {@link #end} to {@code hold}. */
	private void bend(Level level, Vec3 hold) {
		while (bends.size() < MAX_BENDS) {
			Vec3 point = bends.isEmpty() ? hook : bends.getLast().at();
			// With the old line blocked too, a block has been put in it: it passes straight through until it's clear.
			if (hit(level, hold, point) == null || hit(level, end, point) != null) {
				return;
			}
			// Bisect for the moment it first catches.
			double clear = 0;
			double caught = 1;
			for (int i = 0; i < 14; i++) {
				double middle = (clear + caught) / 2;
				if (hit(level, end.lerp(hold, middle), point) == null) {
					clear = middle;
				} else {
					caught = middle;
				}
			}
			Bend bend = edge(level, end.lerp(hold, caught), point);
			for (int i = 0; i < 3 && bend != null && hit(level, bend.at(), point) != null; i++) {
				// In an inside corner another block can be in the way on the far side of the bend. The line bends round that one first.
				bend = edge(level, bend.at(), point);
			}
			if (bend == null || bend.at().distanceToSqr(point) < 1e-6) {
				return;
			}
			bends.add(bend);
			end = end.lerp(hold, clear);
			if (hit(level, end, bend.at()) != null) {
				// Another block is already in the way of the new bend. Follow the line from there, to bend round that too.
				end = bend.at();
			}
		}
	}

	/** Drops the bends the line no longer touches. */
	private void pullTaut(Level level, Vec3 hold) {
		for (int i = bends.size() - 1; i >= 0; i--) {
			Vec3 before = i == 0 ? hook : bends.get(i - 1).at();
			boolean last = i == bends.size() - 1;
			Vec3 after = last ? hold : bends.get(i + 1).at();
			if (hit(level, after, before) == null && !(last && (underLip(bends.get(i), hold) || underOverhang(bends.get(i), hold)))) {
				bends.remove(i);
			}
		}
	}

	/** Once a bend's block is gone, lays the line again from there on, so it falls onto whatever is left under it. */
	private void dropMissing(Level level, Vec3 hold) {
		for (int i = 0; i < bends.size(); i++) {
			Bend bend = bends.get(i);
			if (solid(level, bend.at().subtract(bend.out().scale(2 * CLEARANCE)))) {
				continue;
			}
			List<Bend> loose = bends.subList(i, bends.size());
			List<Vec3> path = new ArrayList<>(loose.stream().map(Bend::at).toList());
			loose.clear();
			path.add(hold);
			end = path.getFirst();
			for (Vec3 point : path) {
				bend(level, point);
				end = point;
			}
			return;
		}
	}

	/** Whether they still hang right under the lip: their hands see over it before their body can get over. */
	private static boolean underLip(Bend bend, Vec3 hold) {
		return bend.lip() && hold.distanceTo(bend.at()) <= Grapple.HOP_REACH && hold.y - Grapple.HOLD_HEIGHT < bend.top();
	}

	/** Whether their body is still in under an overhang: their hands come out past its edge before it can go up. */
	private static boolean underOverhang(Bend bend, Vec3 hold) {
		double past = (hold.x - bend.at().x) * bend.out().x + (hold.z - bend.at().z) * bend.out().z;
		return bend.out().y < 0 && hold.distanceTo(bend.at()) <= Grapple.HOP_REACH && hold.y < bend.at().y && past < BODY - CLEARANCE - 0.01;
	}

	/** The first block in the way from {@code from} to {@code to}, or null. */
	private static @Nullable BlockHitResult hit(Level level, Vec3 from, Vec3 to) {
		Vec3 along = to.subtract(from);
		double length = along.length();
		if (length <= 2 * END_SLACK) {
			return null;
		}
		Vec3 slack = along.scale(END_SLACK / length);
		BlockHitResult hit = level.clip(new ClipContext(from.add(slack), to.subtract(slack),
			ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		return hit.getType() == HitResult.Type.MISS ? null : hit;
	}

	/** The bend round the edge that the barely blocked line from {@code from} to {@code to} cuts, or null. */
	private static @Nullable Bend edge(Level level, Vec3 from, Vec3 to) {
		BlockHitResult hit = hit(level, from, to);
		if (hit == null) {
			return null;
		}
		AABB box = null;
		double first = Double.MAX_VALUE;
		for (AABB part : boxes(level, hit.getBlockPos())) {
			double at = part.contains(from) ? 0 : part.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
			if (at < first) {
				box = part;
				first = at;
			}
		}
		if (box == null) {
			return null;
		}
		Bend best = null;
		double nearest = Double.MAX_VALUE;
		for (Direction.Axis along : Direction.Axis.values()) {
			Direction.Axis a = along == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X;
			Direction.Axis b = along == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z;
			for (int sideA = -1; sideA <= 1; sideA += 2) {
				for (int sideB = -1; sideB <= 1; sideB += 2) {
					Vec3 start = new Vec3(box.minX, box.minY, box.minZ)
						.with(a, sideA > 0 ? box.max(a) : box.min(a))
						.with(b, sideB > 0 ? box.max(b) : box.min(b));
					Vec3 point = closest(start.with(along, box.min(along) + EDGE_END), start.with(along, box.max(along) - EDGE_END), from, to);
					double distance = distance(point, from, to);
					Vec3 outA = Vec3.ZERO.with(a, sideA * CLEARANCE);
					Vec3 outB = Vec3.ZERO.with(b, sideB * CLEARANCE);
					// An outer corner of what's built, not a seam between blocks: air on both sides and diagonally.
					if (distance < nearest && !solid(level, point.add(outA).subtract(outB)) && !solid(level, point.add(outB).subtract(outA))
						&& !solid(level, point.add(outA).add(outB))) {
						nearest = distance;
						best = new Bend(point.add(outA).add(outB), Vec3.ZERO.with(a, sideA).with(b, sideB));
					}
				}
			}
		}
		return best;
	}

	private static List<AABB> boxes(Level level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty()).toAabbs().stream()
			.map(box -> box.move(pos)).toList();
	}

	private static boolean solid(Level level, Vec3 at) {
		BlockPos pos = BlockPos.containing(at);
		// Fences and walls stand half a block into the cell above.
		return boxes(level, pos).stream().anyMatch(box -> box.contains(at))
			|| boxes(level, pos.below()).stream().anyMatch(box -> box.contains(at));
	}

	/** The point of the segment a to b nearest the segment p to q. */
	private static Vec3 closest(Vec3 a, Vec3 b, Vec3 p, Vec3 q) {
		Vec3 d = b.subtract(a);
		Vec3 e = q.subtract(p);
		Vec3 r = a.subtract(p);
		double cross = d.dot(e);
		double denominator = d.lengthSqr() * e.lengthSqr() - cross * cross;
		double s = denominator > 1e-9 ? Math.clamp((cross * e.dot(r) - d.dot(r) * e.lengthSqr()) / denominator, 0, 1) : 0;
		double t = (cross * s + e.dot(r)) / e.lengthSqr();
		if (t < 0 || t > 1) {
			s = Math.clamp((Math.clamp(t, 0, 1) * cross - d.dot(r)) / d.lengthSqr(), 0, 1);
		}
		return a.add(d.scale(s));
	}

	private static double distance(Vec3 point, Vec3 from, Vec3 to) {
		Vec3 along = to.subtract(from);
		double t = Math.clamp(point.subtract(from).dot(along) / along.lengthSqr(), 0, 1);
		return point.distanceTo(from.add(along.scale(t)));
	}
}
