package com.superawesomestuff.craft.mount;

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
	 * Teleports the living mount {@code player} rides, with everyone on it. If it doesn't fit at {@code to}, or could hardly
	 * move there, they all go to {@link RoomNearby}. Returns false, having moved nobody, if the player isn't in the front seat
	 * of one, or there's no room closer to {@code to} than the mount is now.
	 */
	public static boolean teleport(ServerPlayer player, TeleportTransition to) {
		if (!(player.getVehicle() instanceof LivingEntity mount) || !mount.isAlive() || mount.getFirstPassenger() != player) {
			return false;
		}
		ServerLevel level = to.newLevel();
		double height = mount.getSelfAndPassengers().mapToDouble(entity -> entity.getBoundingBox().maxY).max().orElseThrow() - mount.getY();
		Vec3 spot = findRoom(mount, height, level, to.position());
		RoomNearby around = new RoomNearby(level, to.position(), mount, height);
		if (spot == null) {
			spot = around.find(null);
			if (spot == null || mount.level() == level && spot.distanceToSqr(to.position()) >= mount.distanceToSqr(to.position())) {
				return false;
			}
		} else if (around.isCramped(spot)) {
			spot = around.find(spot);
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
	 * stand up to a step above it with nothing in between, so they never end up behind a wall.
	 */
	private static @Nullable Vec3 findRoom(LivingEntity mount, double height, ServerLevel level, Vec3 to) {
		double width = mount.getBbWidth();
		// Chunks that aren't loaded have no collisions.
		ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(to)), 1).forEach(chunk -> level.getChunk(chunk.x(), chunk.z()));
		// A ceiling right above, as a pearl can hit, ends the step.
		double step = reach(mount, level, to, Direction.UP, mount.maxUpStep());
		Vec3 above = to.add(0, step, 0);
		// The search below can take most of a second for a Happy Ghast in a house, so first see if the gap is wide enough.
		if (step + reach(mount, level, above, Direction.UP, height) + reach(mount, level, to, Direction.DOWN, height) < height - GAP
			|| !isWide(mount, level, to, width) && !isWide(mount, level, above, width)) {
			return null;
		}
		AABB centres = AABB.ofSize(to, width, height, width).expandTowards(0, step, 0);
		return level.findFreePosition(mount, Shapes.create(centres), to.add(0, height / 2, 0), width, height, width)
			.map(centre -> centre.subtract(0, height / 2, 0)).orElse(null);
	}

	private static boolean isWide(LivingEntity mount, ServerLevel level, Vec3 at, double width) {
		return reach(mount, level, at, Direction.EAST, width) + reach(mount, level, at, Direction.WEST, width) >= width - GAP
			&& reach(mount, level, at, Direction.SOUTH, width) + reach(mount, level, at, Direction.NORTH, width) >= width - GAP;
	}

	/** How far it is from {@code at} to the next block on that side, up to {@code most}. */
	private static double reach(LivingEntity mount, ServerLevel level, Vec3 at, Direction side, double most) {
		// Just above the floor, so that the floor isn't in the way.
		AABB point = AABB.ofSize(at.add(0, GAP / 2, 0), GAP / 2, GAP / 2, GAP / 2);
		double signed = most * side.getAxisDirection().getStep();
		return Math.abs(Shapes.collide(side.getAxis(), point, level.getBlockCollisions(mount, point.expandTowards(side.getUnitVec3().scale(most))), signed));
	}
}
