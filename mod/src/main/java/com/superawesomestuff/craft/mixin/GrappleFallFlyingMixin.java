package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.GrappleRope;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Jump winches the Grapple rope, so pressing it while the rope holds mustn't open an Elytra too. */
@Mixin(Player.class)
public abstract class GrappleFallFlyingMixin {
	@Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$stayOnTheRope(CallbackInfoReturnable<Boolean> cir) {
		if (GrappleRope.holding(((Player) (Object) this).fishing) != null) {
			cir.setReturnValue(false);
		}
	}
}
