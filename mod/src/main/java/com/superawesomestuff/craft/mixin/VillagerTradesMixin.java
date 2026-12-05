package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageMembers;
import com.superawesomestuff.craft.village.VillageTrades;
import com.superawesomestuff.craft.village.trade.Market;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Villagers trade at their Village's level, with fixed prices (docs/season-1/villages/README.md#trades): no trading XP
 * levels, and no price changes from demand, gossip or curing. Hero of the Village works as in vanilla (see
 * {@link VillageTrades#percent}).
 */
@Mixin(Villager.class)
public abstract class VillagerTradesMixin {
	@Inject(method = "shouldIncreaseLevel", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$noTradingLevels(CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(false);
	}

	@Inject(method = "updateSpecialPrices", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$fixedPrices(Player player, CallbackInfo ci) {
		VillageTrades.updatePrices((Villager) (Object) this, player);
		ci.cancel();
	}

	@Inject(method = "updateTrades", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$catalogueOffers(ServerLevel level, CallbackInfo ci) {
		if (VillageTrades.buildCatalogueOffers(level, (Villager) (Object) this)) {
			ci.cancel();
		}
	}

	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void superawesomecraft$recordVanillaOffers(ServerLevel level, CallbackInfo ci) {
		VillageTrades.vanillaBuiltOffers((Villager) (Object) this);
	}

	@Inject(method = "rewardTradeXp", at = @At("HEAD"))
	private void superawesomecraft$recordSale(MerchantOffer offer, CallbackInfo ci) {
		Villager villager = (Villager) (Object) this;
		if (villager.level() instanceof ServerLevel level && villager.getTradingPlayer() != null) {
			Village village = VillageMembers.cachedVillageOf(level, villager);
			if (village != null && Market.isBuy(offer)) {
				Market.recordSale(level.getServer(), village, offer, villager.getTradingPlayer());
				if (villager.getTradingPlayer() instanceof net.minecraft.server.level.ServerPlayer trader) {
					com.superawesomestuff.craft.village.trade.MarketSync.send(trader, village);
				}
				VillageTrades.updatePrices(villager, villager.getTradingPlayer());
			} else if (!Market.isBuy(offer)) {
				Market.recordPurchase(villager, village, offer, villager.getTradingPlayer());
			}
		}
	}

	/** Logs a Villager taking a job (docs/season-1/villages/README.md#playtest-log), so the playtest can spot trading halls. */
	@Inject(method = "setVillagerData", at = @At("HEAD"))
	private void superawesomecraft$logJob(net.minecraft.world.entity.npc.villager.VillagerData data, CallbackInfo ci) {
		Villager villager = (Villager) (Object) this;
		if (!(villager.level() instanceof ServerLevel level) || villager.tickCount == 0) {
			return;
		}
		var before = villager.getVillagerData().profession();
		var after = data.profession();
		if (!before.is(net.minecraft.world.entity.npc.villager.VillagerProfession.NONE) || after.is(net.minecraft.world.entity.npc.villager.VillagerProfession.NONE)
			|| after.is(com.superawesomestuff.craft.village.Stewards.KEY)) {
			return;
		}
		com.google.gson.JsonObject json = new com.google.gson.JsonObject();
		json.addProperty("profession", after.unwrapKey().map(key -> key.identifier().toString()).orElse("?"));
		json.addProperty("dimension", level.dimension().identifier().toString());
		json.addProperty("x", villager.getBlockX());
		json.addProperty("y", villager.getBlockY());
		json.addProperty("z", villager.getBlockZ());
		Village village = VillageMembers.cachedVillageOf(level, villager);
		if (village != null) {
			json.addProperty("village", village.id.toString());
		}
		com.superawesomestuff.craft.playtest.PlaytestLog.worldEvent("villager_job", json);
	}

	@ModifyArg(method = "startTrading", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/npc/villager/Villager;openTradingScreen(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/network/chat/Component;I)V"),
		index = 2)
	private int superawesomecraft$showVillageLevel(int level) {
		return VillageTrades.displayLevel((Villager) (Object) this);
	}
}
