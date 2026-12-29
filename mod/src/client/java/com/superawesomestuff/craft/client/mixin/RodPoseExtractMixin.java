package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.client.RodPoses;
import com.superawesomestuff.craft.client.RodWindUp;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands a player's rod pose to what draws them in the world. */
@Mixin(AvatarRenderer.class)
public abstract class RodPoseExtractMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL"))
	private void superawesomecraft$rodPose(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		RodWindUp.Pose pose = entity instanceof AbstractClientPlayer player
			? ((RodPoses.Winder) player).superawesomecraft$windUp().pose(player, partialTicks) : null;
		((RodPoses.Posed) state).superawesomecraft$setRodPose(pose);
		if (pose != null && pose.casting()) {
			// The cast is its own swing: vanilla's on top would jerk the arm.
			state.swingAnimation = 0;
		}
	}
}
