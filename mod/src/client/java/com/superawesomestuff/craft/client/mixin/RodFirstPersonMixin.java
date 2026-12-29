package com.superawesomestuff.craft.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.superawesomestuff.craft.client.RodPoses;
import com.superawesomestuff.craft.client.RodWindUp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The rod in first person: it swings back over the shoulder about the grip as the cast charges, and whips forward when
 * let go.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class RodFirstPersonMixin {
	/** Where the hand grips the rod and which way it points at rest, from the item's own origin. */
	@Unique
	private static final Vector3fc GRIP = new Vector3f(0, -0.31F, 0.2F);
	@Unique
	private static final Vector3fc AT_REST = new Vector3f(0, 0.94F, -0.34F).normalize();
	/**
	 * Fully wound back, over the shoulder: which way the right hand's rod points, and how far the hand has moved. The
	 * hand mostly lifts. Any further forward and it looks like pushing the handle, not drawing the tip back.
	 */
	@Unique
	private static final Vector3fc WOUND = new Vector3f(0.15F, 0.93F, 0.33F).normalize();
	@Unique
	private static final Vector3fc WOUND_HAND = new Vector3f(-0.2F, 0.25F, -0.15F);
	/** The same at the far end of the throw. */
	@Unique
	private static final Vector3fc THROWN = new Vector3f(-0.05F, 0.6F, -0.8F).normalize();
	@Unique
	private static final Vector3fc THROWN_HAND = new Vector3f(-0.06F, 0.2F, -0.12F);

	@Unique
	private static RodWindUp.@Nullable Pose superawesomecraft$pose(InteractionHand hand, float partialTicks) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return null;
		}
		RodWindUp.Pose pose = ((RodPoses.Winder) player).superawesomecraft$windUp().pose(player, partialTicks);
		return pose != null && pose.arm() == hand.asArm(player.getMainArm()) ? pose : null;
	}

	/** Using an item dips it out of view and back, which would jolt the start of the wind-up. */
	@ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float superawesomecraft$holdStill(float inverseArmHeight, PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state,
		float partialTicks, float xRot, InteractionHand hand) {
		return superawesomecraft$pose(hand, partialTicks) == null ? inverseArmHeight : 0;
	}

	/** The cast is its own swing: vanilla's on top would jerk the rod. */
	@WrapWithCondition(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemSwingAnimation(Lnet/minecraft/world/InteractionHand;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/LivingEntity$SwingDescription;ILnet/minecraft/world/entity/HumanoidArm;)V"))
	private boolean superawesomecraft$noSwingWhileCasting(FirstPersonHandsAndItemsRenderer renderer, InteractionHand hand, float attack,
		PoseStack poseStack, @Nullable SwingDescription swing, int invert, HumanoidArm arm) {
		LocalPlayer player = Minecraft.getInstance().player;
		RodWindUp.Pose pose = player == null ? null : ((RodPoses.Winder) player).superawesomecraft$windUp().pose(player, 0);
		return pose == null || pose.arm() != arm;
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void superawesomecraft$windRod(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partialTicks,
		float xRot, InteractionHand hand, float attack, ItemStack item, float inverseArmHeight, PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector, int lightCoords, CallbackInfo ci) {
		RodWindUp.Pose pose = superawesomecraft$pose(hand, partialTicks);
		if (pose == null || !(item.getItem() instanceof FishingRodItem)) {
			return;
		}
		float out = pose.arm() == HumanoidArm.RIGHT ? 1 : -1;
		boolean back = pose.wound() >= 0;
		float amount = back ? pose.wound() : -pose.wound() / RodWindUp.THROW;
		Vector3fc toward = back ? WOUND : THROWN;
		Vector3fc moved = back ? WOUND_HAND : THROWN_HAND;
		Quaternionf turn = new Quaternionf().slerp(new Quaternionf().rotationTo(AT_REST, new Vector3f(out * toward.x(), toward.y(), toward.z())), amount);
		poseStack.translate(GRIP.x() + out * moved.x() * amount, GRIP.y() + moved.y() * amount, GRIP.z() + moved.z() * amount);
		poseStack.rotate(turn);
		poseStack.translate(-GRIP.x(), -GRIP.y(), -GRIP.z());
	}
}
