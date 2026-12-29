package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.client.RodPoses;
import com.superawesomestuff.craft.client.RodWindUp;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Follows each player's rod wind-up. See {@link RodWindUp}. */
@Mixin(AbstractClientPlayer.class)
public abstract class RodWinderMixin implements RodPoses.Winder {
	@Unique
	private final RodWindUp superawesomecraft$windUp = new RodWindUp();

	@Override
	public RodWindUp superawesomecraft$windUp() {
		return superawesomecraft$windUp;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$wind(CallbackInfo ci) {
		superawesomecraft$windUp.tick((AbstractClientPlayer) (Object) this);
	}
}
