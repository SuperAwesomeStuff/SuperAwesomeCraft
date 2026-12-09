package com.superawesomestuff.craft.mixin;

import net.minecraft.util.Mth;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fixed prices (docs/season-1/villages/README.md#trades): demand never builds up, so trading a lot never makes an offer
 * dearer. Special prices (standing discounts, crowding) still apply.
 */
@Mixin(MerchantOffer.class)
public abstract class FixedPriceOfferMixin {
	@Shadow
	private int demand;

	@Shadow
	private int specialPriceDiff;

	@Inject(method = "updateDemand", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$noDemand(CallbackInfo ci) {
		this.demand = 0;
		ci.cancel();
	}

	@Inject(method = "getModifiedCostCount", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$ignoreDemand(ItemCost cost, CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(Math.clamp(cost.count() + this.specialPriceDiff, 1, cost.itemStack().getMaxStackSize()));
	}
}
