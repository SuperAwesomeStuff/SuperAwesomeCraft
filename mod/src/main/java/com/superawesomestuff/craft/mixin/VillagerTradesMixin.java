package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.VillageTrades;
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
 * levels, and no discounts from gossip, curing or Hero of the Village.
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

	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void superawesomecraft$recordVanillaOffers(ServerLevel level, CallbackInfo ci) {
		VillageTrades.vanillaBuiltOffers((Villager) (Object) this);
	}

	@ModifyArg(method = "startTrading", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/npc/villager/Villager;openTradingScreen(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/network/chat/Component;I)V"),
		index = 2)
	private int superawesomecraft$showVillageLevel(int level) {
		return VillageTrades.displayLevel((Villager) (Object) this);
	}
}
