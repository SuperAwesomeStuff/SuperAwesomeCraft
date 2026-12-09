package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.Charters;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A free trade (see {@link Charters#isFree}) takes empty payment slots and takes nothing from them. */
@Mixin(MerchantOffer.class)
public abstract class FreeTradeMixin {
	@Inject(method = "satisfiedBy", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$freeTakesNothing(ItemStack buyA, ItemStack buyB, CallbackInfoReturnable<Boolean> cir) {
		if (Charters.isFree((MerchantOffer) (Object) this)) {
			cir.setReturnValue(buyA.isEmpty() && buyB.isEmpty());
		}
	}

	@Inject(method = "take", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$freeCostsNothing(ItemStack buyA, ItemStack buyB, CallbackInfoReturnable<Boolean> cir) {
		if (Charters.isFree((MerchantOffer) (Object) this)) {
			cir.setReturnValue(buyA.isEmpty() && buyB.isEmpty());
		}
	}
}
