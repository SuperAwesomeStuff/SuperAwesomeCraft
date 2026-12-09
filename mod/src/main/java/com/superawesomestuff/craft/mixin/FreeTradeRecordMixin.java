package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.Charters;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Writes Charters taken from the Wandering Trader's free trade to the playtest log. */
@Mixin(WanderingTrader.class)
public abstract class FreeTradeRecordMixin {
	@Inject(method = "rewardTradeXp", at = @At("HEAD"))
	private void superawesomecraft$recordCharter(MerchantOffer offer, CallbackInfo ci) {
		WanderingTrader trader = (WanderingTrader) (Object) this;
		Charters.taken(offer, trader.getTradingPlayer());
	}
}
