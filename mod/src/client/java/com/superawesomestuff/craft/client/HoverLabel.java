package com.superawesomestuff.craft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

/** A part of a screen that has a tooltip but can't be clicked. Draws only an outline, while the keyboard is on it. */
class HoverLabel extends AbstractWidget {
	HoverLabel(int x, int y, int width, int height, Component message) {
		super(x, y, width, height, message);
		this.setTabOrderGroup(8);
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		if (this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
			graphics.outline(this.getX(), this.getY(), this.getWidth(), this.getHeight(), VanillaUi.WHITE);
		}
	}

	@Override
	protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
		return false;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, this.getMessage());
	}
}
