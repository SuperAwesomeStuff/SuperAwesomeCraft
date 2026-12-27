package com.superawesomestuff.craft.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Armour points over 20 are drawn on top of vanilla's full armour bar, from the left, in Netherite's plum
 * (docs/season-1/nether.md#netherite-armour). They tint vanilla's own icon, so resource packs still apply.
 */
@Mixin(Hud.class)
public class ArmourBarMixin {
	private static final int VANILLA_POINTS = 20;
	/** Netherite armour's own dark plum, lightened so it can't be mistaken for vanilla's dark empty icon. */
	private static final int COLOUR = 0xFFB06A8C;

	@Shadow
	@Final
	private static Identifier ARMOR_FULL_SPRITE;

	@Inject(method = "extractArmor", at = @At("TAIL"))
	private static void superawesomecraft$pointsOverTwenty(GuiGraphicsExtractor graphics, Player player, int yLineBase, int numHealthRows,
		int healthRowHeight, int xLeft, CallbackInfo ci) {
		int extra = Math.min(player.getArmorValue() - VANILLA_POINTS, VANILLA_POINTS);
		int y = yLineBase - (numHealthRows - 1) * healthRowHeight - 10;
		for (int point = 0; point < extra; point += 2) {
			// An odd last point colours the icon's left half, where vanilla's half icon is filled.
			int width = point + 1 < extra ? 9 : 5;
			graphics.blitSprite(GuiPipeline.TEXTURED, ARMOR_FULL_SPRITE, 9, 9, 0, 0, xLeft + point * 4, y, width, 9, COLOUR);
		}
	}
}
