package com.superawesomestuff.craft.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.superawesomestuff.craft.client.cart.ClassicCartRenderers;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.AbstractMinecartRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Classic minecarts get the copper cart texture. See {@link ClassicCartRenderers}. */
@Mixin(AbstractMinecartRenderer.class)
public abstract class ClassicCartTextureMixin {
	@ModifyArg(method = "submit", index = 3, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/resources/Identifier;III)V"))
	private Identifier superawesomecraft$copper(Model<?> model, Object state, PoseStack poseStack, Identifier texture, int light, int overlay, int outline) {
		return state instanceof ClassicCartRenderers.Classic ? ClassicCartRenderers.TEXTURE : texture;
	}
}
