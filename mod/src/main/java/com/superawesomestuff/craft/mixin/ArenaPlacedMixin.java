package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.stronghold.Arenas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Notes what players place in an arena, which is all the necromancer can break (docs/season-1/nether-stronghold.md). */
@Mixin(BlockItem.class)
public abstract class ArenaPlacedMixin {
	@WrapOperation(method = "place", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
	private void superawesomecraft$notePlaced(Block block, Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack, Operation<Void> original) {
		original.call(block, level, pos, state, by, stack);
		if (level instanceof ServerLevel server && by instanceof Player) {
			Arenas.placed(server, pos);
		}
	}
}
