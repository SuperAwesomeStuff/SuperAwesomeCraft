package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A double chest with loot in either half opens each looted half as the player's own copy ({@link PersonalLoot}). */
@Mixin(ChestBlock.class)
public abstract class PersonalLootChestMixin {
	@Inject(method = "getMenuProvider", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$doubleLootChest(BlockState state, Level level, BlockPos pos, CallbackInfoReturnable<MenuProvider> cir) {
		MenuProvider provider = PersonalLoot.doubleChest(state, level, pos);
		if (provider != null) {
			cir.setReturnValue(provider);
		}
	}
}
