package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.Charters;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With nothing in the payment slots, vanilla offers no result at all. A selected free trade (see
 * {@link Charters#isFree}) offers its result anyway.
 */
@Mixin(MerchantContainer.class)
public abstract class FreeTradeContainerMixin {
	@Shadow
	@Final
	private Merchant merchant;
	@Shadow
	private @Nullable MerchantOffer activeOffer;
	@Shadow
	private int selectionHint;
	@Shadow
	private int futureXp;

	@Shadow
	public abstract ItemStack getItem(int slot);

	@Shadow
	public abstract void setItem(int slot, ItemStack stack);

	@Inject(method = "updateSellItem", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$freeTrade(CallbackInfo ci) {
		if (!this.getItem(0).isEmpty() || !this.getItem(1).isEmpty()) {
			return;
		}
		MerchantOffers offers = this.merchant.getOffers();
		if (this.selectionHint < 0 || this.selectionHint >= offers.size()) {
			return;
		}
		MerchantOffer offer = offers.get(this.selectionHint);
		if (Charters.isFree(offer) && !offer.isOutOfStock()) {
			this.activeOffer = offer;
			this.setItem(2, offer.assemble());
			this.futureXp = 0;
			this.merchant.notifyTradeUpdated(this.getItem(2));
			ci.cancel();
		}
	}
}
