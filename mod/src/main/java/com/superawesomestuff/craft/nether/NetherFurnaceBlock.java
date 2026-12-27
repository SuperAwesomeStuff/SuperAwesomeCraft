package com.superawesomestuff.craft.nether;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Vanilla's furnace block with a {@link NetherFurnaceBlockEntity} inside. */
class NetherFurnaceBlock extends FurnaceBlock {
	NetherFurnaceBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new NetherFurnaceBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createFurnaceTicker(level, type, NetherFurnace.BLOCK_ENTITY);
	}

	@Override
	protected void openContainer(Level level, BlockPos pos, Player player) {
		if (level.getBlockEntity(pos) instanceof NetherFurnaceBlockEntity furnace) {
			player.openMenu(furnace);
			player.awardStat(Stats.INTERACT_WITH_FURNACE);
		}
	}

	/** Vanilla's furnace, with the flames higher up, where this one's opening is. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		if (random.nextDouble() < 0.1) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, 1, false);
		}
		Direction front = state.getValue(FACING);
		double across = random.nextDouble() * 0.5 - 0.25;
		double x = pos.getX() + 0.5 + (front.getAxis() == Direction.Axis.X ? front.getStepX() * 0.52 : across);
		double y = pos.getY() + (5 + random.nextDouble() * 4) / 16;
		double z = pos.getZ() + 0.5 + (front.getAxis() == Direction.Axis.Z ? front.getStepZ() * 0.52 : across);
		level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
		level.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0, 0);
	}
}
