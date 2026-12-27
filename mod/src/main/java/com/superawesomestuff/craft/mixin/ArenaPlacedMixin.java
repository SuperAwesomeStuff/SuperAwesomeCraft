package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.stronghold.Arenas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Notes what players place in an arena, which is all the necromancer can break (docs/season-1/nether-stronghold.md). */
@Mixin(BlockItem.class)
public abstract class ArenaPlacedMixin {
	@WrapOperation(method = "place", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/BlockItem;placeBlock(Lnet/minecraft/world/item/context/BlockPlaceContext;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean superawesomecraft$notePlaced(BlockItem item, BlockPlaceContext context, BlockState state, Operation<Boolean> original) {
		BlockPos pos = context.getClickedPos();
		// A second slab or another candle only adds to a block, and that may have been there before him.
		boolean adds = context.getLevel().getBlockState(pos).is(state.getBlock());
		boolean done = original.call(item, context, state);
		if (done && !adds && context.getLevel() instanceof ServerLevel level && context.getPlayer() != null) {
			Arenas.placed(level, pos);
		}
		return done;
	}
}
