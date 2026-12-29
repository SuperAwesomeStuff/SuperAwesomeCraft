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
	private MountTeleport() {
	}

	/**
	 * Teleports the mount {@code player} rides, with everyone on it. Returns false, having moved nobody, if they aren't in
	 * the front seat of a living mount or it doesn't fit there.
	 */
	public static boolean teleport(ServerPlayer player, TeleportTransition to) {
		if (!(player.getVehicle() instanceof LivingEntity mount) || !mount.isAlive() || mount.getFirstPassenger() != player) {
			return false;
		}
		Vec3 spot = findRoom(mount, to.newLevel(), to.position());
		if (spot == null) {
			return false;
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
	private static @Nullable Vec3 findRoom(LivingEntity mount, ServerLevel level, Vec3 to) {
		double width = mount.getBbWidth();
		double height = mount.getSelfAndPassengers().mapToDouble(entity -> entity.getBoundingBox().maxY).max().orElseThrow() - mount.getY();
		// Chunks that aren't loaded have no collisions.
		ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(to)), 1).forEach(chunk -> level.getChunk(chunk.x(), chunk.z()));
		// A ceiling right above, as a pearl can hit, ends the step.
		AABB point = AABB.ofSize(to, 0.01, 0.01, 0.01);
		double step = Shapes.collide(Direction.Axis.Y, point, level.getBlockCollisions(mount, point.expandTowards(0, mount.maxUpStep(), 0)), mount.maxUpStep());
		AABB centres = AABB.ofSize(to, width, height, width).expandTowards(0, step, 0);
		return level.findFreePosition(mount, Shapes.create(centres), to.add(0, height / 2, 0), width, height, width)
			.map(centre -> centre.subtract(0, height / 2, 0)).orElse(null);
	}
}
