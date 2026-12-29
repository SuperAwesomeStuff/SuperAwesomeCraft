package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.client.RodPoses;
import com.superawesomestuff.craft.client.RodWindUp;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class RodPoseStateMixin implements RodPoses.Posed {
	@Unique
	private RodWindUp.@Nullable Pose superawesomecraft$rodPose;

	@Override
	public RodWindUp.@Nullable Pose superawesomecraft$rodPose() {
		return superawesomecraft$rodPose;
	}

	@Override
	public void superawesomecraft$setRodPose(RodWindUp.@Nullable Pose pose) {
		superawesomecraft$rodPose = pose;
	}
}
