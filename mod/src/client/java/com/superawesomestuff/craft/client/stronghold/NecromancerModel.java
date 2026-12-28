package com.superawesomestuff.craft.client.stronghold;

import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/** A stooped piglin in a hooded robe. Every attack has a pose of its own, so that you can tell which one is coming. */
final class NecromancerModel extends EntityModel<NecromancerModel.State> {
	/** How far the hook of his crook is turned towards you. */
	private static final float HOOK = -0.5F;

	static final class State extends LivingEntityRenderState {
		Pose pose = Pose.STANDING;
		boolean shielded;
		List<NecromancerMagic.Beam> beams = List.of();
		/** From 0 to 1, how close he is to blowing up. */
		float dying;
		/** From 0 to 1, how much he's in the air. */
		float flying;
	}

	/**
	 * How he holds himself, in radians. The arms and head are turned from upright, whatever his back does.
	 *
	 * @param back  how far he stoops
	 * @param head  how far his head hangs, on top of where he looks
	 * @param crook how far the crook tips forward
	 * @param kneel how many pixels he sinks into his robe
	 */
	record Pose(float back, float head, float rightX, float rightZ, float leftX, float leftZ, float crook, float kneel) {
		static final Pose STANDING = new Pose(0.36F, 0, -0.42F, 0.42F, -0.12F, -0.14F, 0, 0);
		/** The crook in front of him, both hands on it. */
		private static final Pose WAITING = new Pose(0.3F, 0.2F, -0.95F, -0.3F, -0.95F, 0.45F, 0, 0);
		private static final Pose STUNNED = new Pose(0.95F, 0.6F, -1.25F, 0.15F, -0.1F, -0.1F, 0, 4);
		/** The crook points along the beam. */
		private static final Pose BEAM = new Pose(0.5F, 0, -1.4F, 0.1F, 0.55F, -0.4F, 1.3F, 0);
		/** An open hand held out at whoever it's for. */
		private static final Pose HEX = new Pose(0.25F, 0, 0.3F, 0.55F, -1.6F, 0.15F, 0, 0);
		/** Bent back, with his arms thrown out. */
		private static final Pose DYING = new Pose(-0.35F, -0.55F, -0.5F, 1.9F, -0.5F, -1.9F, 0, 0);
		private static final Pose RAISE = new Pose(0.05F, -0.3F, -2.7F, -0.5F, -2.7F, 0.5F, 0, 0);

		static Pose of(PiglinNecromancer.Act act) {
			return switch (act.cast()) {
				case HEX -> HEX;
				case BEAM -> BEAM;
				case RAISE -> RAISE;
				case NONE -> switch (act.stance()) {
					case STUNNED -> STUNNED;
					case WITHDRAWN -> WAITING;
					case DYING -> DYING;
					case SHIELDED, FIGHTING -> STANDING;
				};
			};
		}

		Pose to(Pose next, float t) {
			return new Pose(Mth.lerp(t, this.back, next.back), Mth.lerp(t, this.head, next.head), Mth.lerp(t, this.rightX, next.rightX),
				Mth.lerp(t, this.rightZ, next.rightZ), Mth.lerp(t, this.leftX, next.leftX), Mth.lerp(t, this.leftZ, next.leftZ),
				Mth.lerp(t, this.crook, next.crook), Mth.lerp(t, this.kneel, next.kneel));
		}
	}

	private final ModelPart hips, torso, head, sash, rightArm, leftArm, rightLeg, leftLeg, crook, lantern, rightEar, leftEar;

	NecromancerModel(ModelPart root) {
		super(root);
		this.hips = root.getChild("hips");
		this.torso = this.hips.getChild("torso");
		this.sash = this.hips.getChild("sash");
		this.head = this.torso.getChild("head");
		this.rightEar = this.head.getChild("right_ear");
		this.leftEar = this.head.getChild("left_ear");
		this.rightArm = this.torso.getChild("right_arm");
		this.leftArm = this.torso.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
		this.crook = this.rightArm.getChild("crook");
		this.lantern = this.crook.getChild("lantern");
	}

	@Override
	public void setupAnim(State state) {
		super.setupAnim(state);
		Pose pose = state.pose;
		float age = state.ageInTicks, step = Mth.cos(state.walkAnimationPos * 0.6662F) * state.walkAnimationSpeed * (1 - state.flying);
		float breath = Mth.sin(age * 0.09F) * 0.04F, back = pose.back + breath * 0.5F;

		this.torso.xRot = back;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD + pose.head - back;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.rightEar.zRot += Mth.cos(age * 0.1F) * 0.08F;
		this.leftEar.zRot -= Mth.cos(age * 0.12F) * 0.08F;
		this.rightArm.setRotation(pose.rightX - back + breath - step * 0.3F, 0, pose.rightZ);
		this.leftArm.setRotation(pose.leftX - back - breath + step * 0.6F, 0, pose.leftZ - breath);

		// The robe swings with his steps, and trails when he flies.
		float trail = state.flying * (0.2F + Mth.sin(age * 0.12F) * 0.06F);
		this.rightLeg.xRot = step * 0.7F + trail;
		this.leftLeg.xRot = -step * 0.7F + trail * 1.3F;
		this.sash.xRot += Math.min(0, -Math.abs(step) * 0.6F) + trail * 0.5F;
		for (ModelPart part : new ModelPart[] {this.hips, this.rightLeg, this.leftLeg}) {
			part.y += pose.kneel;
			// He sits back as he kneels, or he would hang his head out of his hitbox.
			part.z += pose.kneel * 1.75F;
		}
		this.rightLeg.yScale = this.leftLeg.yScale = this.sash.yScale = 1 - pose.kneel / 14;

		// Whatever his arm does, the crook only tips as far as the pose says, and the lantern hangs straight down.
		Matrix3f hand = turn(this.torso).mul(turn(this.rightArm)), held = new Matrix3f().rotateX(pose.crook).rotateY(HOOK);
		aim(this.crook, hand, held);
		float swing = Mth.sin(age * 0.11F) * 0.07F;
		aim(this.lantern, held, new Matrix3f().rotateX(swing + step * 0.15F).rotateZ(swing * 0.8F).rotateY(HOOK));
	}

	private static Matrix3f turn(ModelPart part) {
		return new Matrix3f().rotationZYX(part.zRot, part.yRot, part.xRot);
	}

	/** Turns the part so that it ends up at {@code wanted}, when what it's fixed to is at {@code parent}. */
	private static void aim(ModelPart part, Matrix3f parent, Matrix3f wanted) {
		Vector3f angles = new Matrix3f(parent).transpose().mul(wanted).getEulerAnglesZYX(new Vector3f());
		part.setRotation(angles.x, angles.y, angles.z);
	}
}
