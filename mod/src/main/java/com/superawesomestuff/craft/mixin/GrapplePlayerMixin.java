package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleRider;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The player's side of the Grapple rope: the {@link GrappleRider} memory, and no Elytra while it holds. */
@Mixin(Player.class)
public abstract class GrapplePlayerMixin implements GrappleRider {
	@Unique
	private boolean superawesomecraft$roped;

	@Override
	public boolean superawesomecraft$roped() {
		return superawesomecraft$roped;
	}

	@Override
	public void superawesomecraft$setRoped() {
		superawesomecraft$roped = true;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$rememberTheRope(CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (GrappleRope.holding(player.fishing) != null) {
			superawesomecraft$roped = true;
		} else if (superawesomecraft$roped && Grapple.grounded(player)) {
			superawesomecraft$roped = false;
		}
	}

	/** Jump winches the rope, so pressing it while the rope holds mustn't open an Elytra too. */
	@Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$stayOnTheRope(CallbackInfoReturnable<Boolean> cir) {
		if (GrappleRope.holding(((Player) (Object) this).fishing) != null) {
			cir.setReturnValue(false);
		}
	}
}
