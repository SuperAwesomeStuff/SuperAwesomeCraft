package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.MarkedBells;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A marked bell that falls out of the world comes back instead of vanishing. */
@Mixin(Entity.class)
public abstract class MarkedBellVoidMixin {
	@Inject(method = "onBelowWorld", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$rescueMarkedBell(CallbackInfo ci) {
		if ((Object) this instanceof ItemEntity item && MarkedBells.rescueFromVoid(item)) {
			ci.cancel();
		}
	}
}
