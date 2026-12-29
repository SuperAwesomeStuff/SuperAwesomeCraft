package com.superawesomestuff.craft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.superawesomestuff.craft.client.GrappleLineState;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A stuck Grapple hook's line is drawn taut: straight from the bobber round the corners it bends at to the hand, which
 * is the line its physics checks. Every other line is vanilla's.
 */
@Mixin(FishingHookRenderer.class)
public abstract class GrappleLineRenderMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/projectile/FishingHook;Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;F)V",
		at = @At("TAIL"))
	private void superawesomecraft$line(FishingHook entity, FishingHookRenderState state, float partialTicks, CallbackInfo ci) {
		GrappleRope rope = GrappleRope.holding(entity);
		List<Vec3> line = null;
		if (rope != null && entity.getPlayerOwner() != null) {
			Vec3 hook = entity.getPosition(partialTicks);
			line = new ArrayList<>();
			line.add(new Vec3(0, 0.25, 0));
			for (Vec3 corner : rope.superawesomecraft$corners()) {
				line.add(corner.subtract(hook));
			}
			line.add(superawesomecraft$inFront(entity, entity.getPlayerOwner().getEyePosition(partialTicks), hook.add(0, 0.25, 0).add(state.lineOriginOffset)).subtract(hook));
		}
		((GrappleLineState) state).superawesomecraft$setLine(line);
	}

	/**
	 * The hand's end of the line, out of any wall their face is up against. It stays in line with their eye, so in first
	 * person it still meets the rod.
	 */
	@Unique
	private static Vec3 superawesomecraft$inFront(FishingHook hook, Vec3 eye, Vec3 hand) {
		BlockHitResult wall = hook.level().clip(new ClipContext(eye, hand, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, hook));
		return wall.getType() == HitResult.Type.MISS ? hand : wall.getLocation().lerp(eye, 0.1);
	}

	/** The second piece of geometry is the line; the first is the bobber. */
	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V"))
	private void superawesomecraft$taut(SubmitNodeCollector collector, PoseStack poseStack, RenderType type,
		SubmitNodeCollector.CustomGeometryRenderer vanilla, Operation<Void> original, @Local(argsOnly = true) FishingHookRenderState state) {
		List<Vec3> line = ((GrappleLineState) state).superawesomecraft$line();
		if (line == null) {
			original.call(collector, poseStack, type, vanilla);
			return;
		}
		float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
		original.call(collector, poseStack, type, (SubmitNodeCollector.CustomGeometryRenderer) (pose, buffer) -> {
			for (int i = 1; i < line.size(); i++) {
				Vec3 from = line.get(i - 1);
				Vec3 to = line.get(i);
				Vec3 along = to.subtract(from).normalize();
				for (Vec3 at : new Vec3[] {from, to}) {
					buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(0xFF000000)
						.setNormal(pose, (float) along.x, (float) along.y, (float) along.z).setLineWidth(width);
				}
			}
		});
	}
}
