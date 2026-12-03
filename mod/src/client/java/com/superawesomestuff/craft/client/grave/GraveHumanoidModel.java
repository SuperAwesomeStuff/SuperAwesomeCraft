package com.superawesomestuff.craft.client.grave;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * A humanoid model (the player's body or a piece of armour) posed by a {@link GravePose} instead of by walking and
 * swinging. Every part's overlay (sleeves, trousers, jacket, hat) follows its part.
 */
public class GraveHumanoidModel extends HumanoidModel<GravePose> {
	public GraveHumanoidModel(ModelPart root) {
		super(root, RenderTypes::entityTranslucent);
	}

	@Override
	public void setupAnim(GravePose pose) {
		this.resetPose();
		this.head.xRot = pose.headX;
		this.head.yRot = pose.headY;
		this.head.zRot = pose.headZ;
		this.head.z += pose.headLift;
		this.rightArm.z += pose.rightArmLift;
		this.leftArm.z += pose.leftArmLift;
		this.rightArm.xRot = pose.rightArmX;
		this.rightArm.zRot = pose.rightArmZ;
		this.leftArm.xRot = pose.leftArmX;
		this.leftArm.zRot = pose.leftArmZ;
		this.rightLeg.xRot = pose.rightLegX;
		this.rightLeg.zRot = pose.rightLegZ;
		this.leftLeg.xRot = pose.leftLegX;
		this.leftLeg.zRot = pose.leftLegZ;
	}

	public ModelPart part(int index) {
		return switch (index) {
			case 0 -> this.head;
			case 1 -> this.body;
			case 2 -> this.rightArm;
			case 3 -> this.leftArm;
			case 4 -> this.rightLeg;
			default -> this.leftLeg;
		};
	}
}
