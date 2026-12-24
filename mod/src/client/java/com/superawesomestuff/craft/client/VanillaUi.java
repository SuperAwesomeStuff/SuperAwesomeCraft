package com.superawesomestuff.craft.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.narration.GroupNarration;
import net.minecraft.client.gui.navigation.ScreenAxis;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The parts our container screens are drawn from. Each is cut out of a vanilla texture and stretched to size, so the
 * screens match the game's own, resource packs included.
 */
final class VanillaUi {
	/** Vanilla's container label colour. */
	static final int LABEL = 0xFF404040;
	static final int SUBTLE = 0xFF5E5E5E;
	static final int GOOD = 0xFF1B6E1B;
	static final int BAD = 0xFFA01010;
	static final int WHITE = 0xFFFFFFFF;
	/** Vanilla's text on a button that can't be pressed. */
	static final int DISABLED = 0xFFA0A0A0;

	/** The trade screen's list: its rows, and how much wider it is than them with its scroll bar. */
	static final int ROW_W = 88;
	static final int ROW_H = 20;
	private static final int TRADE_LIST_W = 97;

	private static final Identifier VILLAGER = Identifier.withDefaultNamespace("textures/gui/container/villager.png");
	private static final Identifier STONECUTTER = Identifier.withDefaultNamespace("textures/gui/container/stonecutter.png");
	private static final Identifier BEACON = Identifier.withDefaultNamespace("textures/gui/container/beacon.png");
	private static final Identifier INVENTORY = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
	private static final Identifier SLOT_HIGHLIGHT_BACK = Identifier.withDefaultNamespace("container/slot_highlight_back");
	private static final Identifier SLOT_HIGHLIGHT_FRONT = Identifier.withDefaultNamespace("container/slot_highlight_front");
	private static final Identifier BAR_BACKGROUND = Identifier.withDefaultNamespace("container/villager/experience_bar_background");
	private static final Identifier BAR_CURRENT = Identifier.withDefaultNamespace("container/villager/experience_bar_current");
	static final int BAR_W = 102;
	static final int BAR_H = 5;

	private VanillaUi() {
	}

	/** Draws the {@code uw}×{@code vh} box at (u, v) of a texture at any size: corners as they are, edges and middle stretched. */
	private static void nineSlice(GuiGraphicsExtractor graphics, Identifier texture, int textureW, int u, int v, int uw, int vh, int border,
		int x, int y, int w, int h) {
		int[] toX = {x, x + border, x + w - border};
		int[] toY = {y, y + border, y + h - border};
		int[] toW = {border, w - 2 * border, border};
		int[] toH = {border, h - 2 * border, border};
		int[] fromU = {u, u + border, u + uw - border};
		int[] fromV = {v, v + border, v + vh - border};
		int[] from = {border, 1, border};
		for (int column = 0; column < 3; column++) {
			for (int row = 0; row < 3; row++) {
				graphics.blit(GuiPipeline.TEXTURED, texture, toX[column], toY[row], fromU[column], fromV[row], toW[column], toH[row],
					from[column], from[row], textureW, 256);
			}
		}
	}

	/** A container's grey panel. */
	static void panel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		nineSlice(graphics, VILLAGER, 512, 0, 0, 276, 166, 4, x, y, w, h);
	}

	/** The dark box the stonecutter keeps its recipes in. */
	static void darkBox(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		nineSlice(graphics, STONECUTTER, 256, 51, 14, 66, 56, 1, x, y, w, h);
	}

	/** The groove for the stonecutter's 12-wide scroll bar. */
	static void scrollGroove(GuiGraphicsExtractor graphics, int x, int y, int h) {
		nineSlice(graphics, STONECUTTER, 256, 118, 14, 14, 56, 1, x, y, 14, h);
	}

	/** The beacon's dark frame. */
	static void beaconFrame(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		nineSlice(graphics, BEACON, 256, 7, 4, 216, 97, 4, x, y, w, h);
	}

	/** The black box the inventory shows you in. */
	static void portraitBox(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		nineSlice(graphics, INVENTORY, 256, 25, 7, 51, 72, 1, x, y, w, h);
	}

	/** The trade screen's list box with its scroll bar groove, {@code h} tall. Its rows start 1 in from the corner. */
	static void tradeList(GuiGraphicsExtractor graphics, int x, int y, int h) {
		graphics.blit(GuiPipeline.TEXTURED, VILLAGER, x, y, 4, 17, TRADE_LIST_W, 1, TRADE_LIST_W, 1, 512, 256);
		graphics.blit(GuiPipeline.TEXTURED, VILLAGER, x, y + 1, 4, 18, TRADE_LIST_W, h - 2, TRADE_LIST_W, 1, 512, 256);
		graphics.blit(GuiPipeline.TEXTURED, VILLAGER, x, y + h - 1, 4, 158, TRADE_LIST_W, 1, TRADE_LIST_W, 1, 512, 256);
	}

	static void slots(GuiGraphicsExtractor graphics, List<Slot> slots, int left, int top) {
		for (Slot slot : slots) {
			graphics.blitSprite(GuiPipeline.TEXTURED, SLOT, left + slot.x - 1, top + slot.y - 1, 18, 18);
		}
	}

	/** The big slot a result comes out of, around the item at (x, y). */
	static void resultSlot(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blit(GuiPipeline.TEXTURED, VILLAGER, x - 5, y - 5, 215, 32, 26, 26, 512, 256);
	}

	/** The trade screen's big arrow, 22×15. */
	static void arrow(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blit(GuiPipeline.TEXTURED, VILLAGER, x, y, 186, 38, 22, 15, 512, 256);
	}

	/** The trade screen's progress bar, {@code filled} (0 to 1) full. */
	static void bar(GuiGraphicsExtractor graphics, int x, int y, float filled) {
		graphics.blitSprite(GuiPipeline.TEXTURED, BAR_BACKGROUND, x, y, BAR_W, BAR_H);
		int w = Math.clamp((int) (BAR_W * filled), 0, BAR_W);
		if (w > 0) {
			graphics.blitSprite(GuiPipeline.TEXTURED, BAR_CURRENT, BAR_W, BAR_H, 0, 0, x, y, w, BAR_H);
		}
	}

	/** An item that belongs in an empty slot, faded as the recipe book shows a recipe you're short of. */
	static void ghostItem(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int count, int x, int y) {
		graphics.fill(x, y, x + 16, y + 16, 0x30FF0000);
		graphics.fakeItem(stack, x, y);
		graphics.fill(x, y, x + 16, y + 16, 0x30FFFFFF);
		graphics.itemDecorations(font, stack, x, y, Integer.toString(count));
	}

	/** An item where a slot is, lit up under the mouse as a slot is. For screens that aren't containers. */
	static void slotItem(GuiGraphicsExtractor graphics, Font font, ItemStack stack, @Nullable String count, int x, int y, boolean highlighted) {
		if (highlighted) {
			graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_HIGHLIGHT_BACK, x - 4, y - 4, 24, 24);
		}
		if (!stack.isEmpty()) {
			graphics.item(stack, x, y);
			graphics.itemDecorations(font, stack, x, y, count);
		}
		if (highlighted) {
			graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_HIGHLIGHT_FRONT, x - 4, y - 4, 24, 24);
		}
	}

	/** Text on a widget, from its left edge. Too long, it slides back and forth as vanilla's buttons do. */
	static void slidingText(GuiGraphicsExtractor graphics, AbstractWidget owner, Component text, int left, int right) {
		graphics.textRendererForWidget(owner, GuiGraphicsExtractor.HoveredTextEffects.NONE)
			.acceptScrolling(text, left, left, right, owner.getY(), owner.getBottom());
	}

	/** A level as vanilla writes it, up to the ten it has Roman numerals for. */
	static Component numeral(int level) {
		return level >= 1 && level <= 10 ? Component.translatable("enchantment.level." + level) : Component.literal(Integer.toString(level));
	}

	/** A centred label with no shadow, cut short with "..." if it's wider than {@code maxW}. */
	static void centredLabel(GuiGraphicsExtractor graphics, Font font, Component text, int centreX, int y, int maxW, int color) {
		String shown = fit(font, text, maxW);
		graphics.text(font, shown, centreX - font.width(shown) / 2, y, color, false);
	}

	static String fit(Font font, Component text, int maxW) {
		String full = text.getString();
		return font.width(full) <= maxW ? full : font.plainSubstrByWidth(full, maxW - font.width("...")).stripTrailing() + "...";
	}

	/** Wrapped text with no shadow, as many lines as fit above {@code bottom}. Returns the y under the last one. */
	static int paragraph(GuiGraphicsExtractor graphics, Font font, FormattedText text, int x, int y, int w, int bottom, int color) {
		for (var line : font.split(text, w)) {
			if (y + 8 > bottom) {
				break;
			}
			graphics.text(font, line, x, y, color, false);
			y += 9;
		}
		return y;
	}

	/** The trade screen's scrolling list around {@code rows}, {@code height} tall. */
	static ScrollableLayout tradeListArea(Minecraft minecraft, Layout rows, int height, int x, int y) {
		ScrollableLayout area = new ScrollableLayout(minecraft, rows, height,
			new AbstractScrollArea.ScrollbarSettings(Identifier.withDefaultNamespace("container/villager/scroller"),
				Identifier.withDefaultNamespace("container/villager/scroller_disabled"), null, 6, 27, ROW_H, false),
			1, ScrollableLayout.ReserveStrategy.RIGHT, listNarration());
		area.setMinWidth(ROW_W);
		return place(area, height, x, y);
	}

	/** The stonecutter's scroll bar on a list {@code width} wide and {@code height} tall. */
	static ScrollableLayout wideListArea(Minecraft minecraft, Layout rows, int width, int height, int rowHeight, int x, int y) {
		ScrollableLayout area = new ScrollableLayout(minecraft, rows, height,
			new AbstractScrollArea.ScrollbarSettings(Identifier.withDefaultNamespace("container/stonecutter/scroller"),
				Identifier.withDefaultNamespace("container/stonecutter/scroller_disabled"), null, 12, 15, rowHeight, false),
			3, ScrollableLayout.ReserveStrategy.RIGHT, listNarration());
		area.setMinWidth(width);
		return place(area, height, x, y);
	}

	private static GroupNarration listNarration() {
		return GroupNarration.list("narrator.position.list", "narration.group_navigation.usage.trade", ScreenAxis.VERTICAL);
	}

	private static ScrollableLayout place(ScrollableLayout area, int height, int x, int y) {
		area.setPosition(x, y);
		area.setMinHeight(height);
		area.arrangeElements();
		area.setTabGroup(3);
		area.allowTabNavigationInside(false);
		return area;
	}

	/** Scrolls {@code row} into view and returns its middle. For tests. */
	static int[] centreInView(ScrollableLayout area, AbstractWidget row) {
		if (row.getY() < area.getY()) {
			area.setScrollAmount(area.getScrollAmount() - (area.getY() - row.getY()));
		} else if (row.getBottom() > area.getY() + area.getHeight()) {
			area.setScrollAmount(area.getScrollAmount() + row.getBottom() - area.getY() - area.getHeight());
		}
		return centre(row);
	}

	static int[] centre(AbstractWidget widget) {
		return new int[] {widget.getX() + widget.getWidth() / 2, widget.getY() + widget.getHeight() / 2};
	}
}
