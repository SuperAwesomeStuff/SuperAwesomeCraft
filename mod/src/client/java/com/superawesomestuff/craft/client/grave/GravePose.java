package com.superawesomestuff.craft.client.grave;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/**
 * The angles a grave's body is drawn with, in radians, for {@link GraveHumanoidModel}. The models are shared by every
 * grave, and vanilla poses a model again just before drawing it, so each submit carries its own pose.
 */
public class GravePose extends HumanoidRenderState {
	public float headX, headY, headZ;
	public float rightArmX, rightArmZ, leftArmX, leftArmZ;
	public float rightLegX, rightLegZ, leftLegX, leftLegZ;
	/** How far the head sits off the floor side, in model pixels, so its bigger cube rests on the floor. */
	public float headLift;
	/** How far an arm laid across the chest sits toward the front, in model pixels, so it rests on the chest. */
	public float rightArmLift, leftArmLift;
	/** How far the whole body rolls onto one side, in degrees. */
	public float roll;
}
