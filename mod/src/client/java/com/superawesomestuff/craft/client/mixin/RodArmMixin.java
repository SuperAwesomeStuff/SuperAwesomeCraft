package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.client.RodPoses;
import com.superawesomestuff.craft.client.RodWindUp;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The rod arm in third person: up and back over the shoulder as the cast charges, then forward. */
@Mixin(HumanoidModel.class)
public abstract class RodArmMixin {
	/** The arm's pitch fully wound back (past straight up, so the hand is behind the head) and fully thrown. */
	private static final float WOUND = -3.5F;
	private static final float THROWN = -1.7F;

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void superawesomecraft$windArm(HumanoidRenderState state, CallbackInfo ci) {
		if (!(state instanceof RodPoses.Posed posed) || posed.superawesomecraft$rodPose() == null) {
			return;
		}
		RodWindUp.Pose pose = posed.superawesomecraft$rodPose();
		ModelPart arm = ((HumanoidModel<?>) (Object) this).getArm(pose.arm());
		float out = pose.arm() == HumanoidArm.RIGHT ? 1 : -1;
		float wound = pose.wound();
		float amount = wound >= 0 ? wound : -wound / RodWindUp.THROW;
		arm.xRot = Mth.lerp(amount, arm.xRot, wound >= 0 ? WOUND : THROWN);
		arm.yRot = Mth.lerp(amount, arm.yRot, 0);
		arm.zRot = Mth.lerp(amount, arm.zRot, wound >= 0 ? out * 0.25F : 0);
	}
}
