package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Blue Ice waters farmland within 2 blocks, at the heights vanilla looks for water (docs/season-1/nether.md#blue-ice-waters-farmland). */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandMixin {
	@ModifyReturnValue(method = "isNearWater", at = @At("RETURN"))
	private static boolean superawesomecraft$orBlueIce(boolean nearWater, LevelReader level, BlockPos pos) {
		return nearWater || level.findBlocksIn(pos.offset(-2, 0, -2), pos.offset(2, 1, 2)).filterState(state -> state.is(Blocks.BLUE_ICE)).anyMatched();
	}
}
