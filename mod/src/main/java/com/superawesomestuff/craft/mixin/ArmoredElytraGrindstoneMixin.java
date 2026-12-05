package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Splitting an armored Elytra at the grindstone, as in the Armored Elytra mod (MIT): with the Elytra alone in an input
 * slot, the result is its chestplate, exactly as it is now. Taking it ({@code ArmoredElytraGrindstoneSlotMixin}) leaves the
 * plain Elytra in the input slot. Nothing is disenchanted and no wear is undone.
 */
@Mixin(GrindstoneMenu.class)
public abstract class ArmoredElytraGrindstoneMixin {
	@Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$split(ItemStack input, ItemStack additional, CallbackInfoReturnable<ItemStack> cir) {
		if (ArmoredElytra.isArmored(input) && additional.isEmpty()) {
			cir.setReturnValue(ArmoredElytra.chestplate(input).copy());
		} else if (ArmoredElytra.isArmored(additional) && input.isEmpty()) {
			cir.setReturnValue(ArmoredElytra.chestplate(additional).copy());
		} else if (ArmoredElytra.isArmored(input) || ArmoredElytra.isArmored(additional)) {
			cir.setReturnValue(ItemStack.EMPTY);
		}
	}
}
