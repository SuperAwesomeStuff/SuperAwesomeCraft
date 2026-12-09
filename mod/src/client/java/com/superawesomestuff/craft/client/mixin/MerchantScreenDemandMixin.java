package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.client.ClientMarket;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows the Village's daily demand for the selected buy trade, in the bar under the title ({@link ClientMarket}). */
@Mixin(MerchantScreen.class)
public abstract class MerchantScreenDemandMixin extends AbstractContainerScreen<MerchantMenu> {
	@Shadow
	private int selectedOfferIndex;

	private MerchantScreenDemandMixin(MerchantMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 276, 166);
	}

	@Inject(method = "extractContents", at = @At("TAIL"))
	private void superawesomecraft$demandBar(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		ClientMarket.draw(graphics, this.font, this.menu, this.selectedOfferIndex, this.leftPos, this.topPos, graphics.mouseX(), graphics.mouseY());
	}
}
