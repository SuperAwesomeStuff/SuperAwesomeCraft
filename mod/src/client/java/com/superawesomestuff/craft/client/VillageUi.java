package com.superawesomestuff.craft.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The village screens' look, matching vanilla containers (the villager trade screen) and the enchanting screen: a grey
 * panel with white and dark bevels, slot-grey insets for rows and lists, vanilla button sprites, and dark label text.
 */
final class VillageUi {
	static final int PANEL = 0xFFC6C6C6;
	static final int PANEL_LIGHT = 0xFFFFFFFF;
	static final int PANEL_DARK = 0xFF555555;
	static final int OUTLINE = 0xFF000000;
	static final int SLOT = 0xFF8B8B8B;
	static final int SLOT_DARK = 0xFF373737;
	static final int ROW = 0xFFA8A8A8;
	static final int ROW_HOVER = 0xFFB8B8B8;
	static final int ROW_SELECTED = 0xFFDCDCDC;
	/** Vanilla's container label colour. */
	static final int TEXT = 0xFF404040;
	static final int SUBTLE = 0xFF5E5E5E;
	static final int GOOD = 0xFF1B6E1B;
	static final int BAD = 0xFFA01010;
	static final int GOLD = 0xFF7A5600;

	private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
	private static final Identifier BUTTON_HOVER = Identifier.withDefaultNamespace("widget/button_highlighted");
	private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");

	private VillageUi() {
	}

	/** A vanilla container panel: black outline, white top-left and dark bottom-right bevel, grey face. */
	static void panel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		graphics.fill(x + 1, y, x + w - 1, y + h, OUTLINE);
		graphics.fill(x, y + 1, x + w, y + h - 1, OUTLINE);
		graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
		graphics.fill(x + 1, y + 1, x + w - 2, y + 3, PANEL_LIGHT);
		graphics.fill(x + 1, y + 1, x + 3, y + h - 2, PANEL_LIGHT);
		graphics.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, PANEL_DARK);
		graphics.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, PANEL_DARK);
	}

	/** A sunken area, like a slot or the trade list: dark top-left edge, white bottom-right edge. */
	static void inset(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int face) {
		graphics.fill(x, y, x + w, y + h, face);
		graphics.horizontalLine(x, x + w - 1, y, SLOT_DARK);
		graphics.verticalLine(x, y, y + h - 1, SLOT_DARK);
		graphics.horizontalLine(x, x + w - 1, y + h - 1, PANEL_LIGHT);
		graphics.verticalLine(x + w - 1, y, y + h - 1, PANEL_LIGHT);
	}

	/** A raised row inside an inset list, like a trade offer. */
	static void row(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int face) {
		graphics.fill(x, y, x + w, y + h, face);
		graphics.horizontalLine(x, x + w - 1, y, PANEL_LIGHT);
		graphics.verticalLine(x, y, y + h - 1, PANEL_LIGHT);
		graphics.horizontalLine(x, x + w - 1, y + h - 1, PANEL_DARK);
		graphics.verticalLine(x + w - 1, y, y + h - 1, PANEL_DARK);
	}

	static boolean hovering(double mouseX, double mouseY, int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	/** A vanilla button. {@code pressed} draws it as the current tab (the disabled sprite, label still readable). */
	static void button(GuiGraphicsExtractor graphics, Font font, int x, int y, int w, int h, Component label, boolean active, boolean pressed,
		int mouseX, int mouseY) {
		boolean hover = active && !pressed && hovering(mouseX, mouseY, x, y, w, h);
		Identifier sprite = !active || pressed ? BUTTON_DISABLED : hover ? BUTTON_HOVER : BUTTON;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h);
		int color = pressed ? 0xFFFFFF80 : active ? 0xFFFFFFFF : 0xFFA0A0A0;
		String text = font.plainSubstrByWidth(label.getString(), w - 4);
		graphics.text(font, text, x + (w - font.width(text)) / 2, y + (h - 8) / 2, color, true);
	}

	/** A panel title, in vanilla's label colour. */
	static void title(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y) {
		graphics.text(font, text, x, y, TEXT, false);
	}
}
