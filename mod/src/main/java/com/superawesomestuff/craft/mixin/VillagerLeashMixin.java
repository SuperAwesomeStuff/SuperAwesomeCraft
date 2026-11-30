package com.superawesomestuff.craft.mixin;

import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Leads work on Villagers, so moving them is easy (docs/season-1/villages/README.md#getting-villagers). */
@Mixin(AbstractVillager.class)
public abstract class VillagerLeashMixin {
	@Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$leashable(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Villager) {
			cir.setReturnValue(true);
		}
	}
}
