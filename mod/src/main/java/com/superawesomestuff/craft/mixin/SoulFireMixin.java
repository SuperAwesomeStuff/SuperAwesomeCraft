package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoulFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Soul fire burns on any floor, for the soul flint and steel. An ordinary one still only makes it on Soul Sand and Soul Soil. */
@Mixin(SoulFireBlock.class)
public abstract class SoulFireMixin {
	@ModifyReturnValue(method = "canSurvive", at = @At("RETURN"))
	private boolean superawesomecraft$onAnyFloor(boolean survives, BlockState state, LevelReader level, BlockPos pos) {
		return survives || level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}
}
