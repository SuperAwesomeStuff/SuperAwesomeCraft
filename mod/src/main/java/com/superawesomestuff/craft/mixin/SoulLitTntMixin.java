package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.superawesomestuff.craft.stronghold.StrongholdItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TntBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A soul flint and steel lights TNT as an ordinary one does. */
@Mixin(TntBlock.class)
public abstract class SoulLitTntMixin {
	@ModifyExpressionValue(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
	private boolean superawesomecraft$orSoulFlintAndSteel(boolean lights, @Local(argsOnly = true) ItemStack stack) {
		return lights || stack.is(StrongholdItems.SOUL_FLINT_AND_STEEL);
	}
}
