package com.superawesomestuff.craft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.contextualbar.LocatorBar;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.waypoints.TrackedWaypoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The locator bar shows each player's face instead of a coloured dot, with a thin border in the colour the dot would have
 * been (their team colour, or the colour picked from their id). Anything that isn't a known player keeps the vanilla dot.
 */
@Mixin(LocatorBar.class)
public abstract class LocatorBarHeadsMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
	private void superawesomecraft$face(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color,
		Operation<Void> original, @Local(argsOnly = true) TrackedWaypoint waypoint) {
		PlayerInfo info = waypoint.id().left().map(uuid -> {
			var connection = Minecraft.getInstance().getConnection();
			return connection == null ? null : connection.getPlayerInfo(uuid);
		}).orElse(null);
		if (info == null) {
			original.call(graphics, pipeline, sprite, x, y, width, height, color);
			return;
		}
		graphics.fill(x - 1, y - 1, x + 9, y + 9, color | 0xFF000000);
		PlayerFaceExtractor.extractRenderState(graphics, info.getSkin(), x, y, 8);
	}
}
