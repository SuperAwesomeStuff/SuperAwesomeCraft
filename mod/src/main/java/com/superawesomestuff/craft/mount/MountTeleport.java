package com.superawesomestuff.craft.mount;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.DoubleStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/**
 * Ender Pearls and the Potion of Teleportation bring the mount along
 * (docs/season-1/getting-around/README.md#horses-donkeys-and-mules). Portals and commands don't come through here.
 */
public final class MountTeleport {
	/** Near enough to touching. */
	private static final double GAP = 0.01;

	private MountTeleport() {
	}

	/**
	 * Teleports the living mount {@code player} rides, with everyone on it. If it can't be at {@code to}, they all go to
	 * {@link RoomNearby}. If it fits but could hardly move, they only do if that's closer to {@code to} than the mount is now.
	 * Returns false, having moved nobody, if the player isn't in the front seat of a mount, or it lives in water and there's
	 * none nearby. In any other case the mount comes.
	 */
	public static boolean teleport(ServerPlayer player, TeleportTransition to) {
		if (!(player.getVehicle() instanceof LivingEntity mount) || !mount.isAlive() || mount.getFirstPassenger() != player) {
			return false;
		}
		ServerLevel level = to.newLevel();
		double height = mount.getSelfAndPassengers().mapToDouble(entity -> entity.getBoundingBox().maxY).max().orElseThrow() - mount.getY();
		Vec3 spot = findRoom(mount, height, level, to.position());
		RoomNearby around = new RoomNearby(level, to.position(), mount, height);
		if (spot == null || !around.canStay(spot)) {
			spot = around.find(null);
			if (spot == null) {
				return false;
			}
		} else if (around.isCramped(spot)) {
			Vec3 other = around.find(spot);
			if (mount.level() != level || other.distanceToSqr(to.position()) < mount.distanceToSqr(to.position())) {
				spot = other;
			}
		}
		// In another dimension it's a new entity.
		Entity arrived = mount.teleport(to.withPosition(spot));
		if (arrived != null) {
			arrived.resetFallDistance();
			// The rider's client can lose the mount while it loads chunks, and gets it back where it was last sent. Without this
			// that could still be the start, and the client, which steers, would take the mount back there.
			arrived.needsSync = true;
			arrived.placePortalTicket(arrived.blockPosition());
			// A pearl that came through a portal keeps its thrower from going straight back. The mount is what enters it.
			if (player.isOnPortalCooldown()) {
				arrived.setPortalCooldown();
			}
		}
		return true;
	}

	/**
	 * The nearest place to {@code to} where the mount and its riders are clear of blocks. They have to cover {@code to}, or
	 * stand up to a step above it with nothing in between, so they never end up behind a wall. It tries every half block and
	 * right up against what's around, because vanilla's exact search can take seconds for a Happy Ghast among fences.
	 */
	private static @Nullable Vec3 findRoom(LivingEntity mount, double height, ServerLevel level, Vec3 to) {
		double width = mount.getBbWidth();
		// Chunks that aren't loaded have no collisions.
		ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(to)), 1).forEach(chunk -> level.getChunk(chunk.x(), chunk.z()));
		// A ceiling right above, as a pearl can hit, ends the step.
		double step = reach(mount, level, to, Direction.UP, mount.maxUpStep());
		double up = step + reach(mount, level, to.add(0, step, 0), Direction.UP, height);
		double down = reach(mount, level, to, Direction.DOWN, height);
		List<Vec3> spots = new ArrayList<>();
		for (double y : between(to.y, Math.min(to.y, to.y - down + GAP / 2), to.y + Math.min(step, up - height))) {
			Vec3 at = new Vec3(to.x, y, to.z);
			double[] zs = across(mount, level, at, Direction.Axis.Z, width);
			for (double x : across(mount, level, at, Direction.Axis.X, width)) {
				for (double z : zs) {
					spots.add(new Vec3(x, y, z));
				}
			}
		}
		spots.sort(Comparator.comparingDouble(to::distanceToSqr));
		for (Vec3 spot : spots) {
			AABB box = box(spot, width, height);
			if (isInBorder(level, to, box) && level.noBlockCollision(mount, box)) {
				return spot;
			}
		}
		return null;
	}

	/** Whether {@code box} is inside the world border. Someone who teleports outside it takes the mount there. */
	static boolean isInBorder(ServerLevel level, Vec3 to, AABB box) {
		return level.getWorldBorder().isWithinBounds(box) || !level.getWorldBorder().isWithinBounds(to);
	}

	/** What a mount standing at {@code spot} takes up. */
	static AABB box(Vec3 spot, double width, double height) {
		return new AABB(spot, spot).inflate(width / 2, 0, width / 2).expandTowards(0, height, 0);
	}

	/** Where the middle of the mount can be along {@code axis} to cover {@code at} without touching what's on either side. */
	private static double[] across(LivingEntity mount, ServerLevel level, Vec3 at, Direction.Axis axis, double width) {
		double middle = at.get(axis);
		return between(middle, middle + width / 2 - reach(mount, level, at, axis.getNegative(), width),
			middle - width / 2 + reach(mount, level, at, axis.getPositive(), width));
	}

	/** The nearest point to {@code at}, both ends and every half block from {@code low} to {@code high}. */
	private static double[] between(double at, double low, double high) {
		DoubleStream.Builder points = DoubleStream.builder();
		if (low <= high) {
			points.add(Math.clamp(at, low, high)).add(low).add(high);
		}
		for (double half = Math.ceil((low - GAP) * 2) / 2; half <= high + GAP; half += 0.5) {
			points.add(half);
		}
		return points.build().distinct().toArray();
	}

	/** How far it is from {@code at} to the next block on that side, up to {@code most}. */
	private static double reach(LivingEntity mount, ServerLevel level, Vec3 at, Direction side, double most) {
		// Just above the floor, so that the floor isn't in the way.
		AABB point = AABB.ofSize(at.add(0, GAP / 2, 0), GAP / 2, GAP / 2, GAP / 2);
		double signed = most * side.getAxisDirection().getStep();
		return Math.abs(Shapes.collide(side.getAxis(), point, level.getBlockCollisions(mount, point.expandTowards(side.getUnitVec3().scale(most))), signed));
	}
}
