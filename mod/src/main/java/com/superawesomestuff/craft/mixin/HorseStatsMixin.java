package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.mount.MountStats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.equine.Horse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wild horses roll the vanilla way, squeezed above the floor (docs/season-1/getting-around/README.md). */
@Mixin(Horse.class)
public abstract class HorseStatsMixin {
	@Inject(method = "randomizeAttributes", at = @At("TAIL"))
	private void superawesomecraft$squeeze(RandomSource random, CallbackInfo ci) {
		MountStats.squeezeWild((Horse) (Object) this);
	}
}
