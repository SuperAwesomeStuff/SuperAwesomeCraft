package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.mount.MountStats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Donkeys and mules spawn at the floor (docs/season-1/getting-around/README.md). Llamas stay vanilla. */
@Mixin(AbstractChestedHorse.class)
public abstract class ChestedHorseStatsMixin {
	@Inject(method = "randomizeAttributes", at = @At("TAIL"))
	private void superawesomecraft$floor(RandomSource random, CallbackInfo ci) {
		AbstractChestedHorse self = (AbstractChestedHorse) (Object) this;
		if (MountStats.applies(self)) {
			MountStats.lift(self);
		}
	}
}
