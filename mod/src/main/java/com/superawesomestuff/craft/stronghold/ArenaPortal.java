package com.superawesomestuff.craft.stronghold;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The other end of every crying obsidian portal. As with the End's platform, each arrival repairs it and clears the space round it,
 * so nobody arrives in a wall or over lava, even in a Nether that was explored before it had an arena.
 */
public final class ArenaPortal {
	/** The middle of its floor. */
	public static final BlockPos ARENA = new BlockPos(0, Island.FLOOR, 0);
	private static final ChunkPos CHUNK = ChunkPos.containing(ARENA);
	private static final int FLOOR = Island.DRUM_HEIGHT;
	/** A block of the portal itself, to tell whether it's lit. */
	private static final BlockPos INSIDE = new BlockPos(0, FLOOR + 4, 0);
	/** Where the portal goes in the frame. */
	static final BoundingBox OPENING = new BoundingBox(-2, FLOOR + 1, 0, 2, FLOOR + 8, 0);
	private static @Nullable CompletableFuture<?> drawing;

	private ArenaPortal() {
	}

	/** Gets the arena ready while someone stands in a portal, so that the game doesn't stop for it when they arrive. Safe to call every tick. */
	static void prepare(@Nullable ServerLevel nether) {
		if (nether != null && nether.getGameTime() % 10 == 0) {
			nether.getChunkSource().addTicketWithRadius(TicketType.PORTAL, CHUNK, 3);
			if (drawing == null || drawing.isDone()) {
				long seed = nether.getSeed();
				drawing = CompletableFuture.runAsync(() -> Island.model(seed), Util.backgroundExecutor());
			}
		}
	}

	public static TeleportTransition arrive(ServerLevel nether) {
		nether.getChunk(CHUNK.x(), CHUNK.z());
		Arenas.Arena arena = Arenas.get(nether).at(Vec3.atCenterOf(ARENA)).orElse(null);
		// With no fight to win, it has to lead back from the start.
		restore(nether, ARENA, arena == null ? nether.getSeed() : arena.seed(), arena == null || arena.fight().isBeaten());
		Vec3 at = HordeFight.stand(nether, Vec3.atBottomCenterOf(ARENA.offset(Island.ARRIVAL)));
		return new TeleportTransition(nether, at, Vec3.ZERO, 0, 0, TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET));
	}

	/** For whatever isn't a player. */
	static TeleportTransition toSpawn(MinecraftServer server, Entity entity) {
		ServerLevel level = server.findRespawnDimension();
		Vec3 at = Vec3.atBottomCenterOf(entity.adjustSpawnLocation(level, level.getRespawnData().pos()));
		return new TeleportTransition(level, at, Vec3.ZERO, entity.getYRot(), entity.getXRot(), TeleportTransition.PLACE_PORTAL_TICKET);
	}

	static boolean isLit(ServerLevel level, BlockPos middle) {
		return level.getBlockState(middle.offset(INSIDE)).is(StrongholdItems.PORTAL);
	}

	/** Once he has been beaten. */
	static void light(ServerLevel level, BlockPos middle, long seed) {
		restore(level, middle, seed, true);
		level.playSound(null, middle.offset(INSIDE), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1, 0.8F);
	}

	/** Puts back the portal, the floor round it and where you arrive. What was in the way drops as items, but nothing that stores something is touched. */
	static void restore(ServerLevel level, BlockPos middle, long seed, boolean lit) {
		ArenaModel model = Island.model(seed);
		Arenas.Arena arena = Arenas.get(level).at(Vec3.atCenterOf(middle)).orElse(null);
		for (BlockPos at : BlockPos.betweenClosed(-5, FLOOR - 1, -3, 5, FLOOR + 11, 7)) {
			BlockState wanted = model.get(at.getX(), at.getY(), at.getZ());
			if (wanted == null) {
				continue;
			}
			if (lit && OPENING.isInside(at)) {
				wanted = StrongholdItems.PORTAL.defaultBlockState();
			}
			BlockPos pos = middle.offset(at);
			BlockState now = level.getBlockState(pos);
			if (!now.is(wanted.getBlock()) && !now.hasBlockEntity()) {
				if (!now.isAir() && !now.is(StrongholdItems.PORTAL)) {
					level.destroyBlock(pos, true);
				}
				level.setBlock(pos, wanted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				if (arena != null) {
					arena.fight().mended(pos);
				}
				if (!wanted.isAir() && !wanted.is(StrongholdItems.PORTAL) && !wanted.is(Blocks.CRYING_OBSIDIAN)) {
					level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			}
		}
	}
}
