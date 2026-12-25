package com.superawesomestuff.craft.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.superawesomestuff.craft.client.stronghold.BeamShake;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The view shakes near the necromancer's beam, in the same place as it tilts when you're hurt. */
@Mixin(GameRenderer.class)
abstract class BeamShakeMixin {
	@Shadow
	@Final
	private GameRenderState gameRenderState;

	@Inject(method = "bobHurt", at = @At("HEAD"))
	private void superawesomecraft$shake(CameraRenderState camera, PoseStack poseStack, CallbackInfo info) {
		BeamShake.apply(poseStack, camera.cameraEntityPartialTicks, (float) this.gameRenderState.optionsRenderState.damageTiltStrength);
	}
}
