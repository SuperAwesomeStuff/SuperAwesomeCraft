package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.superawesomestuff.craft.nether.NetherFurnace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cats sit on a Nether furnace only while it's lit, as they do on a furnace. Vanilla checks that for its own block alone. */
@Mixin(CatSitOnBlockGoal.class)
abstract class CatOnNetherFurnaceMixin {
	@ModifyReturnValue(method = "isValidTarget", at = @At("RETURN"))
	private boolean superawesomecraft$onlyWhileLit(boolean valid, LevelReader level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return valid && (!state.is(NetherFurnace.BLOCK) || state.getValue(FurnaceBlock.LIT));
	}
}
