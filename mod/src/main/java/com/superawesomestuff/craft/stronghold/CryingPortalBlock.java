package com.superawesomestuff.craft.stronghold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.portal.TeleportTransition;
import org.jspecify.annotations.Nullable;

/**
 * The portal in a crying obsidian frame. From anywhere it leads to the {@link Island}, and from the Nether it leads home, as the
 * End's does. It looks and feels like an ordinary Nether portal, but the game doesn't count it as one, so the two never link.
 *
 * <p>A generated one stays lit whatever happens to its frame, because losing it would close the way to the Nether.
 */
public class CryingPortalBlock extends NetherPortalBlock {
	/** Whether a player lit it, so that it goes out with its frame ({@link CryingFrame}). */
	public static final BooleanProperty NEEDS_FRAME = BooleanProperty.create("needs_frame");

	public CryingPortalBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(NEEDS_FRAME, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(NEEDS_FRAME);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour,
		BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		Direction.Axis axis = state.getValue(AXIS);
		boolean face = directionToNeighbour.getAxis().isHorizontal() && directionToNeighbour.getAxis() != axis;
		boolean stays = !state.getValue(NEEDS_FRAME) || face || neighbourState.is(this) || CryingFrame.isWhole(level, pos, axis);
		return stays ? state : Blocks.AIR.defaultBlockState();
	}

	/** Not even a bucket of water puts out a generated one. */
	@Override
	protected boolean canBeReplaced(BlockState state, Fluid fluid) {
		return state.getValue(NEEDS_FRAME) && super.canBeReplaced(state, fluid);
	}

	/** Monsters don't follow, or the fort's zombified piglins would wander into the arena. */
	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
		if (entity instanceof Enemy) {
			return;
		}
		if (entity instanceof ServerPlayer && level instanceof ServerLevel server && level.dimension() != Level.NETHER) {
			ArenaPortal.prepare(server.getServer().getLevel(Level.NETHER));
		}
		super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
	}

	@Override
	public @Nullable TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos portalEntryPos) {
		ServerLevel nether = level.getServer().getLevel(Level.NETHER);
		if (level != nether) {
			return nether == null ? null : ArenaPortal.arrive(nether);
		}
		if (entity instanceof ServerPlayer player) {
			return player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.PLAY_PORTAL_SOUND);
		}
		return ArenaPortal.toSpawn(level.getServer(), entity);
	}
}
