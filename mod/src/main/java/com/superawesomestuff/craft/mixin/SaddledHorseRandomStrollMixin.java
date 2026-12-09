package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.mount.MountStats;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A saddled horse nobody is riding stays put (see {@link MountStats#staysPut}). */
@Mixin(RandomStrollGoal.class)
public abstract class SaddledHorseRandomStrollMixin {
	@Shadow
	@Final
	protected PathfinderMob mob;

	@Inject(method = {"canUse", "canContinueToUse"}, at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$staysPut(CallbackInfoReturnable<Boolean> cir) {
		if (MountStats.staysPut(this.mob)) {
			cir.setReturnValue(false);
		}
	}
}
