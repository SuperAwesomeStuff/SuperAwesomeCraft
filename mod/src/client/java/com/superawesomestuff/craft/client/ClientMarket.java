package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.trade.MarketSync;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * The Village's daily demand on the villager trade screen (docs/season-1/villages/README.md#trades). Villagers don't
 * level up from trading, so the bar under the title, where vanilla shows that, is free: pick a buy trade and it shows
 * how much the Village has bought today, with what it still wants underneath and the details in its tooltip.
 */
public final class ClientMarket {
	private static final Identifier BAR_BACKGROUND = Identifier.withDefaultNamespace("container/villager/experience_bar_background");
	private static final Identifier BAR_CURRENT = Identifier.withDefaultNamespace("container/villager/experience_bar_current");
	private static final int BAR_X = 136;
	private static final int BAR_Y = 16;
	private static final int BAR_W = 102;

	private static MarketSync.Payload current = new MarketSync.Payload("", List.of(), 0);
	private static long resetAt;

	private ClientMarket() {
	}

	public static void receive(MarketSync.Payload payload) {
		current = payload;
		resetAt = System.currentTimeMillis() + payload.resetSeconds() * 1000L;
	}

	/** What the last Village traded with buys today. For tests. */
	public static List<MarketSync.Row> rows() {
		return current.rows();
	}

	/** The row for what {@code offer} buys, if it's a buy trade the Village has a daily amount for. */
	public static MarketSync.Row rowFor(MerchantOffer offer) {
		if (!offer.getResult().is(Items.EMERALD) || offer.getBaseCostA().is(Items.EMERALD)) {
			return null;
		}
		for (MarketSync.Row row : current.rows()) {
			if (ItemStack.isSameItem(row.item(), offer.getBaseCostA())) {
				return row;
			}
		}
		return null;
	}

	static String time(long seconds) {
		long minutes = Math.max(1, (seconds + 59) / 60);
		return minutes >= 60 ? (minutes / 60) + "h " + (minutes % 60) + "m" : minutes + "m";
	}

	/** Draws the demand bar for the selected offer. Called at the end of the trade screen's contents. */
	public static void draw(GuiGraphicsExtractor graphics, Font font, MerchantMenu menu, int selected, int left, int top, int mouseX, int mouseY) {
		if (selected < 0 || selected >= menu.getOffers().size()) {
			return;
		}
		MarketSync.Row row = rowFor(menu.getOffers().get(selected));
		if (row == null || row.demand() <= 0) {
			return;
		}
		int sold = Math.min(row.sold(), row.demand());
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BAR_BACKGROUND, left + BAR_X, top + BAR_Y, BAR_W, 5);
		int w = sold * BAR_W / row.demand();
		if (w > 0) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BAR_CURRENT, BAR_W, 5, 0, 0, left + BAR_X, top + BAR_Y, w, 5);
		}
		String left2 = time((resetAt - System.currentTimeMillis()) / 1000);
		boolean full = row.sold() >= row.demand();
		Component label = full ? Component.translatable("superawesomecraft.market.wanted_full", left2)
			: Component.translatable("superawesomecraft.market.wanted", row.demand() - row.sold());
		graphics.text(font, label, left + BAR_X + (BAR_W - font.width(label)) / 2, top + 23, 0xFF404040, false);
		if (mouseX >= left + BAR_X && mouseX < left + BAR_X + BAR_W && mouseY >= top + BAR_Y - 2 && mouseY < top + 33) {
			Component name = row.item().getHoverName();
			List<Component> lines = new java.util.ArrayList<>();
			lines.add(Component.translatable("superawesomecraft.market.tip_daily", current.village(), row.demand(), name));
			lines.add(Component.translatable("superawesomecraft.market.tip_sold", row.sold(), row.demand(), left2).withStyle(ChatFormatting.GRAY));
			if (full) {
				lines.add(Component.translatable("superawesomecraft.market.tip_past").withStyle(ChatFormatting.GRAY));
			}
			graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mouseX, mouseY);
		}
	}
}
