package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.client.GrappleRopeClient;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the Grapple rope after the player's own movement. See {@link GrappleRopeClient}. */
@Mixin(LocalPlayer.class)
public abstract class GrappleLocalPlayerMixin {
	@Inject(method = "aiStep", at = @At("TAIL"))
	private void superawesomecraft$rope(CallbackInfo ci) {
		GrappleRopeClient.tick((LocalPlayer) (Object) this);
	}
}
