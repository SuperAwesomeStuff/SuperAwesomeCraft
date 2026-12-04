package com.superawesomestuff.craft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.superawesomestuff.craft.mount.MountStats;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No XP: the HUD never shows the experience bar or level number. The contextual bar slot still shows the locator bar
 * and mount jump bar as in vanilla. Riding a horse, donkey or mule, the level number's place shows the mount's top speed
 * in blocks a second instead (docs/season-1/getting-around/README.md#horses-donkeys-and-mules).
 */
@Mixin(Hud.class)
public class HudMixin {
	/** Vanilla's experience level green. */
	private static final int SPEED_COLOUR = -8323296;

	@Shadow
	@Final
	private Minecraft minecraft;

	@ModifyExpressionValue(
		method = {"extractHotbarAndDecorations", "nextContextualInfoState"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;hasExperience()Z")
	)
	private boolean superawesomecraft$hideExperience(boolean original) {
		return false;
	}

	@Inject(
		method = "extractHotbarAndDecorations",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V")
	)
	private void superawesomecraft$mountSpeed(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (minecraft.player == null || !(minecraft.player.getVehicle() instanceof AbstractHorse horse) || !MountStats.applies(horse)
			|| horse.getControllingPassenger() != minecraft.player) {
			return;
		}
		String text = String.format(Locale.ROOT, "%.1f", MountStats.blocksPerSecond(horse));
		Font font = minecraft.font;
		int x = (graphics.guiWidth() - font.width(text)) / 2;
		int y = graphics.guiHeight() - 24 - 9 - 2;
		// Outlined like the vanilla level number.
		graphics.text(font, text, x + 1, y, -16777216, false);
		graphics.text(font, text, x - 1, y, -16777216, false);
		graphics.text(font, text, x, y + 1, -16777216, false);
		graphics.text(font, text, x, y - 1, -16777216, false);
		graphics.text(font, text, x, y, SPEED_COLOUR, false);
	}
}
