package com.superawesomestuff.craft.mixin;

import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Villagers don't level up from trading, so the trade screen has no XP bar. */
@Mixin(AbstractVillager.class)
public abstract class NoTradeProgressBarMixin {
	@Inject(method = "showProgressBar", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$noProgressBar(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Villager) {
			cir.setReturnValue(false);
		}
	}
}
