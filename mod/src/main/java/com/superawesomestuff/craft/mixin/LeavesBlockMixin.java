package com.superawesomestuff.craft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Ridden mounts pass through leaves (docs/season-1/getting-around/README.md#horses-donkeys-and-mules), after Leaf Me
 * Alone (MIT). A mount a player is steering ignores leaves, and so does the camera of a player riding one. Everything
 * else, the same horse with nobody on it included, still collides. Runs on both sides, since the rider's client moves
 * the mount.
 */
@Mixin(LeavesBlock.class)
public abstract class LeavesBlockMixin extends Block {
	protected LeavesBlockMixin(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() != null
			&& entityContext.getEntity().getControllingPassenger() instanceof Player) {
			return Shapes.empty();
		}
		return super.getCollisionShape(state, level, pos, context);
	}

	@Override
	protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() instanceof Player player) {
			Entity vehicle = player.getVehicle();
			if (vehicle != null && vehicle.getControllingPassenger() == player) {
				return Shapes.empty();
			}
		}
		return super.getVisualShape(state, level, pos, context);
	}
}
