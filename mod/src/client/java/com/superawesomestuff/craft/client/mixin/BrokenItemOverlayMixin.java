package com.superawesomestuff.craft.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gear at 0 durability stops working instead of breaking (docs/season-1/enchanting/README.md#durability), so it needs to
 * look broken: a red wash over the slot and a full red bar, wherever items are drawn (hotbar, inventory, chests).
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class BrokenItemOverlayMixin {
	/** Translucent red, over the item's icon. */
	private static final int WASH = 0x70FF2020;
	private static final int BAR = 0xFFFF2020;

	@Shadow
	public abstract void fill(GuiPipeline pipeline, int x0, int y0, int x1, int y1, int color);

	@Inject(method = "itemBar", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$brokenLooksBroken(ItemStack stack, int x, int y, CallbackInfo ci) {
		if (stack.isDamageableItem() && stack.isBroken()) {
			this.fill(GuiPipeline.DEFAULT, x, y, x + 16, y + 16, WASH);
			int left = x + 2;
			int top = y + 13;
			this.fill(GuiPipeline.DEFAULT, left, top, left + 13, top + 2, 0xFF000000);
			this.fill(GuiPipeline.DEFAULT, left, top, left + 13, top + 1, BAR);
			ci.cancel();
		}
	}
}
