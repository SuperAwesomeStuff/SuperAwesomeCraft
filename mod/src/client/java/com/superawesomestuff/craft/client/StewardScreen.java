package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.StewardScreenSync.QuestView;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The Steward's screen (docs/season-1/villages/README.md#the-steward). The Village tab shows the level and what the next
 * one needs; the Quests tab shows the board, with Hand in and Drop buttons.
 */
public class StewardScreen extends Screen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 222;
	private static final int BACKGROUND = 0xFFC6BEA6;
	private static final int LIGHT = 0xFFF2ECD8;
	private static final int DARK = 0xFF5A5040;
	private static final int BOX = 0xFFB4AA90;
	private static final int TEXT = 0xFF3A3226;
	private static final int SUBTLE = 0xFF6A604E;
	private static final int DONE = 0xFF2E7D32;
	private static final int TODO = 0xFF8A2A1E;
	private static final int GOLD = 0xFF8A6200;
	private static final int LINE = 11;
	private static final int ROW_H = 28;
	private static final int LIST_Y = 46;
	private static final int VISIBLE_ROWS = 6;
	private static final int BUTTON_W = 50;
	private static final int LEVEL_UP_W = 140;
	private static final int TAB_W = 44;
	/** Tabs sit on the left: toasts (advancements, chat notices) cover the top right of the window. */
	private static final int[] TAB_X = {8, 54, 100, 146};

	/** Remembered between openings, so pressing a button (which reopens the screen with fresh data) keeps your place. */
	private static int lastSteward = -1;
	private static boolean lastOnQuests = false;
	private static boolean lastOnYou = false;
	private static boolean lastOnMarket = false;
	private static int lastScroll = 0;

	private final StewardScreenSync.Payload info;
	private boolean onQuests;
	private boolean onYou;
	private boolean onMarket;
	private int scroll;
	/** The quest whose Drop button was clicked once; a second click drops it. */
	private int confirmDrop = -1;

	public StewardScreen(StewardScreenSync.Payload info) {
		super(Component.translatable("superawesomecraft.steward.title"));
		this.info = info;
		if (info.steward() == lastSteward) {
			this.onQuests = lastOnQuests;
			this.onYou = lastOnYou;
			this.onMarket = lastOnMarket;
			this.scroll = lastScroll;
		}
		lastSteward = info.steward();
	}

	/** Which tab is showing: "village", "quests", "market" or "you". For tests. */
	public String tab() {
		return this.onQuests ? "quests" : this.onMarket ? "market" : this.onYou ? "you" : "village";
	}

	public StewardScreenSync.Payload info() {
		return this.info;
	}

	/** The middle of the Hand in button on visible quest row {@code row}, in screen coordinates. For tests. */
	public int[] handInCenter(int row) {
		return new int[] {this.left() + WIDTH - 12 - 2 * BUTTON_W - 4 + BUTTON_W / 2, this.top() + LIST_Y + row * ROW_H + 6 + 7};
	}

	/** The middle of the Drop button on visible quest row {@code row}. For tests. */
	public int[] dropCenter(int row) {
		return new int[] {this.left() + WIDTH - 12 - BUTTON_W + BUTTON_W / 2, this.top() + LIST_Y + row * ROW_H + 6 + 7};
	}

	/** The middle of the Start the level-up button. For tests. */
	public int[] levelUpCenter() {
		return new int[] {this.left() + WIDTH / 2, this.top() + HEIGHT - 28 + 7};
	}

	/** Where tab {@code i}'s button is, in screen coordinates. For tests. */
	public int[] tabCenter(int i) {
		return new int[] {this.left() + TAB_X[i] + TAB_W / 2, this.top() + 7 + 7};
	}

	private int left() {
		return (this.width - WIDTH) / 2;
	}

	private int top() {
		return (this.height - HEIGHT) / 2;
	}

	private record Line(Component text, int color) {
	}

	private List<Line> villageLines() {
		List<Line> lines = new ArrayList<>();
		StewardScreenSync.Payload p = this.info;
		lines.add(new Line(Component.translatable("superawesomecraft.steward.level", p.level(), 5), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.steward.members", p.members()), TEXT));
		lines.add(new Line(Component.empty(), TEXT));
		if (p.needVillagers() == 0) {
			lines.add(new Line(Component.translatable("superawesomecraft.steward.max_level"), TEXT));
			return lines;
		}
		lines.add(new Line(Component.translatable("superawesomecraft.steward.next", p.level() + 1), TEXT));
		lines.add(progress("superawesomecraft.steward.need_villagers", p.withBedAndJob(), p.needVillagers()));
		lines.add(progress("superawesomecraft.steward.need_jobs", p.jobs(), p.needJobs()));
		lines.add(progress("superawesomecraft.steward.need_quests", p.questsAtLevel(), p.needQuests()));
		if (p.needDimensionQuests() > 0) {
			lines.add(progress("superawesomecraft.steward.need_dimension_quests." + p.dimension(), p.dimensionQuestsAtLevel(), p.needDimensionQuests()));
		}
		lines.add(new Line(Component.translatable("superawesomecraft.steward.raid", roman(p.raidOmen())), TEXT));
		return lines;
	}

	private static Line progress(String key, int have, int need) {
		return new Line(Component.translatable(key, Math.min(have, need), need), have >= need ? DONE : TODO);
	}

	private static String roman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> Integer.toString(n);
		};
	}

	private static String time(long seconds) {
		long minutes = (seconds + 59) / 60;
		return minutes >= 60 ? (minutes / 60) + "h " + (minutes % 60) + "m" : minutes + "m";
	}

	// Drawing

	private void bevel(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int topLeft, int bottomRight) {
		graphics.horizontalLine(x, x + w - 1, y, topLeft);
		graphics.verticalLine(x, y, y + h - 1, topLeft);
		graphics.horizontalLine(x, x + w - 1, y + h - 1, bottomRight);
		graphics.verticalLine(x + w - 1, y, y + h - 1, bottomRight);
	}

	private void button(GuiGraphicsExtractor graphics, int x, int y, int w, Component label, boolean active, int mouseX, int mouseY) {
		boolean hover = active && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 14;
		graphics.fill(x, y, x + w, y + 14, !active ? 0xFF9C9480 : hover ? 0xFFE8DFC2 : 0xFFD8CFB2);
		this.bevel(graphics, x, y, w, 14, active ? LIGHT : 0xFF8C8470, DARK);
		graphics.text(this.font, label, x + (w - this.font.width(label)) / 2, y + 3, active ? TEXT : 0xFF6E6656, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int x = this.left();
		int y = this.top();
		graphics.fill(x, y, x + WIDTH, y + HEIGHT, BACKGROUND);
		this.bevel(graphics, x, y, WIDTH, HEIGHT, LIGHT, DARK);
		if (this.info.level() == 0) {
			graphics.text(this.font, this.title, x + (WIDTH - this.font.width(this.title)) / 2, y + 10, TEXT, false);
			graphics.text(this.font, Component.translatable("superawesomecraft.steward.no_village"), x + 12, y + 30, TEXT, false);
			return;
		}
		Component name = Component.literal(this.info.name());
		graphics.text(this.font, name, x + WIDTH - 12 - this.font.width(name), y + 10, TEXT, false);
		boolean onVillage = !this.onQuests && !this.onYou && !this.onMarket;
		this.button(graphics, x + TAB_X[0], y + 7, TAB_W, Component.translatable("superawesomecraft.steward.tab.village"), !onVillage, mouseX, mouseY);
		this.button(graphics, x + TAB_X[1], y + 7, TAB_W, Component.translatable("superawesomecraft.steward.tab.quests"), !this.onQuests, mouseX, mouseY);
		this.button(graphics, x + TAB_X[2], y + 7, TAB_W, Component.translatable("superawesomecraft.steward.tab.market"), !this.onMarket, mouseX, mouseY);
		this.button(graphics, x + TAB_X[3], y + 7, TAB_W, Component.translatable("superawesomecraft.steward.tab.you"), !this.onYou, mouseX, mouseY);
		if (this.onMarket) {
			this.extractMarket(graphics, x, y);
		} else if (this.onYou) {
			this.extractYou(graphics, x, y);
		} else if (this.onQuests) {
			this.extractQuests(graphics, x, y, mouseX, mouseY);
		} else {
			int lineY = y + 32;
			for (Line line : this.villageLines()) {
				graphics.text(this.font, line.text(), x + 12, lineY, line.color(), false);
				lineY += LINE;
			}
			if (this.info.raidActive()) {
				graphics.text(this.font, Component.translatable("superawesomecraft.steward.raid_active"), x + 12, y + HEIGHT - 26, TODO, false);
			} else if (this.info.needVillagers() > 0) {
				int bx = x + (WIDTH - LEVEL_UP_W) / 2;
				int by = y + HEIGHT - 28;
				this.button(graphics, bx, by, LEVEL_UP_W, Component.translatable("superawesomecraft.steward.start_level_up"), this.info.ready(), mouseX, mouseY);
				if (this.info.ready() && hovering(mouseX, mouseY, bx, by, LEVEL_UP_W)) {
					graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.steward.start_hint", this.info.level() + 1), mouseX, mouseY);
				}
			}
		}
	}

	private static final String[] BANDS = {"newcomer", "friend", "trusted", "hero"};
	private static final int[] BAND_FROM = {0, 20, 60, 150};
	private static final int[] BAND_OFF = {0, 10, 20, 30};

	private void extractYou(GuiGraphicsExtractor graphics, int x, int y) {
		StewardScreenSync.Payload p = this.info;
		int total = p.standingQuests() + p.standingRaids() + p.standingPresence();
		int band = Math.max(0, Math.min(p.band(), BANDS.length - 1));
		List<Line> lines = new ArrayList<>();
		lines.add(new Line(Component.translatable("superawesomecraft.standing.title", total), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.standing.band_line",
			Component.translatable("superawesomecraft.standing.band." + BANDS[band]), BAND_OFF[band]), DONE));
		if (band + 1 < BANDS.length) {
			lines.add(new Line(Component.translatable("superawesomecraft.standing.next_band", BAND_FROM[band + 1] - total,
				Component.translatable("superawesomecraft.standing.band." + BANDS[band + 1]), BAND_OFF[band + 1]), SUBTLE));
		} else {
			lines.add(new Line(Component.translatable("superawesomecraft.standing.top_band"), SUBTLE));
		}
		lines.add(new Line(Component.empty(), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.standing.from"), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.standing.quests", p.standingQuests()), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.standing.raids", p.standingRaids()), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.standing.presence", p.standingPresence()), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.standing.today", p.presenceToday(), 5), SUBTLE));
		int lineY = y + 32;
		for (Line line : lines) {
			graphics.text(this.font, line.text(), x + 12, lineY, line.color(), false);
			lineY += LINE;
		}
	}

	private void extractMarket(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.text(this.font, Component.translatable("superawesomecraft.market.header"), x + 12, y + 30, SUBTLE, false);
		List<StewardScreenSync.MarketRow> rows = this.info.market();
		if (rows.isEmpty()) {
			graphics.text(this.font, Component.translatable("superawesomecraft.market.none"), x + 12, y + 46, TEXT, false);
			return;
		}
		for (int i = 0; i < rows.size(); i++) {
			StewardScreenSync.MarketRow row = rows.get(i);
			int column = i % 3;
			int rowY = y + 44 + (i / 3) * 18;
			int rowX = x + 12 + column * 94;
			graphics.item(row.item(), rowX, rowY);
			int color = row.sold() >= row.demand() ? TODO : TEXT;
			graphics.text(this.font, Component.literal(row.sold() + " / " + row.demand()), rowX + 20, rowY + 4, color, false);
		}
	}

	private void extractQuests(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		StewardScreenSync.Payload p = this.info;
		graphics.text(this.font, Component.translatable("superawesomecraft.steward.quests.header", p.inProgress(), 6, time(p.refreshSeconds())),
			x + 12, y + 30, SUBTLE, false);
		List<QuestView> quests = p.quests();
		if (quests.isEmpty()) {
			graphics.text(this.font, Component.translatable("superawesomecraft.steward.quests.empty"), x + 12, y + LIST_Y + 4, TEXT, false);
			return;
		}
		this.scroll = Math.max(0, Math.min(this.scroll, quests.size() - VISIBLE_ROWS));
		boolean full = p.inProgress() >= 6;
		for (int i = 0; i < VISIBLE_ROWS && i + this.scroll < quests.size(); i++) {
			QuestView quest = quests.get(i + this.scroll);
			int rowY = y + LIST_Y + i * ROW_H;
			graphics.fill(x + 8, rowY, x + WIDTH - 8, rowY + ROW_H - 2, BOX);
			this.bevel(graphics, x + 8, rowY, WIDTH - 16, ROW_H - 2, DARK, LIGHT);
			graphics.item(quest.icon(), x + 12, rowY + 5);
			Component title = this.font.width(quest.title()) > WIDTH - 50 - 2 * BUTTON_W
				? Component.literal(this.font.plainSubstrByWidth(quest.title().getString(), WIDTH - 56 - 2 * BUTTON_W) + "…") : quest.title();
			graphics.text(this.font, title, x + 32, rowY + 4, quest.dimension() ? GOLD : TEXT, false);
			String detail = quest.progress() + " / " + quest.amount() + "   " + Component.translatable("superawesomecraft.steward.quest.reward", quest.emeralds()).getString();
			if (quest.mine() > 0) {
				detail += "   " + Component.translatable("superawesomecraft.steward.quest.yours", quest.mine()).getString();
			}
			graphics.text(this.font, detail, x + 32, rowY + 15, SUBTLE, false);
			int buttonY = rowY + 6;
			int handX = x + WIDTH - 12 - 2 * BUTTON_W - 4;
			int dropX = x + WIDTH - 12 - BUTTON_W;
			if (quest.handIn()) {
				boolean canStart = quest.started() || !full;
				this.button(graphics, handX, buttonY, BUTTON_W, Component.translatable("superawesomecraft.steward.quest.hand_in"),
					quest.available() > 0 && canStart, mouseX, mouseY);
				if (!canStart && hovering(mouseX, mouseY, handX, buttonY, BUTTON_W)) {
					graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.steward.quest.full"), mouseX, mouseY);
				}
			}
			if (quest.started()) {
				Component label = this.confirmDrop == quest.id() ? Component.literal("Sure?") : Component.translatable("superawesomecraft.steward.quest.abandon");
				this.button(graphics, dropX, buttonY, BUTTON_W, label, true, mouseX, mouseY);
				if (hovering(mouseX, mouseY, dropX, buttonY, BUTTON_W)) {
					graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.steward.quest.abandon_hint"), mouseX, mouseY);
				}
			}
			if (quest.dimension() && mouseX >= x + 32 && mouseX < handX && mouseY >= rowY && mouseY < rowY + ROW_H - 2) {
				graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.steward.quest.needed_for_level"), mouseX, mouseY);
			}
		}
	}

	private static boolean hovering(double mouseX, double mouseY, int x, int y, int w) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 14;
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		// 26.3 numbers the left button 1, not 0.
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || this.info.level() == 0) {
			return super.mouseClicked(event, doubleClick);
		}
		double mx = event.x();
		double my = event.y();
		int x = this.left();
		int y = this.top();
		for (int tab = 0; tab < TAB_X.length; tab++) {
			if (hovering(mx, my, x + TAB_X[tab], y + 7, TAB_W)) {
				this.onQuests = tab == 1;
				this.onMarket = tab == 2;
				this.onYou = tab == 3;
				return true;
			}
		}
		if (!this.onQuests && !this.onYou && !this.onMarket && this.info.ready() && !this.info.raidActive()
			&& hovering(mx, my, x + (WIDTH - LEVEL_UP_W) / 2, y + HEIGHT - 28, LEVEL_UP_W)) {
			this.send(StewardScreenSync.Action.START_LEVEL_UP, 0);
			return true;
		}
		if (this.onQuests) {
			List<QuestView> quests = this.info.quests();
			boolean full = this.info.inProgress() >= 6;
			for (int i = 0; i < VISIBLE_ROWS && i + this.scroll < quests.size(); i++) {
				QuestView quest = quests.get(i + this.scroll);
				int buttonY = y + LIST_Y + i * ROW_H + 6;
				int handX = x + WIDTH - 12 - 2 * BUTTON_W - 4;
				int dropX = x + WIDTH - 12 - BUTTON_W;
				if (quest.handIn() && quest.available() > 0 && (quest.started() || !full) && hovering(mx, my, handX, buttonY, BUTTON_W)) {
					this.send(StewardScreenSync.Action.HAND_IN, quest.id());
					return true;
				}
				if (quest.started() && hovering(mx, my, dropX, buttonY, BUTTON_W)) {
					if (this.confirmDrop == quest.id()) {
						this.send(StewardScreenSync.Action.ABANDON, quest.id());
					} else {
						this.confirmDrop = quest.id();
					}
					return true;
				}
			}
		}
		this.confirmDrop = -1;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.onQuests) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.info.quests().size() - VISIBLE_ROWS));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void send(int action, int quest) {
		lastOnQuests = this.onQuests;
		lastOnYou = this.onYou;
		lastOnMarket = this.onMarket;
		lastScroll = this.scroll;
		ClientPlayNetworking.send(new StewardScreenSync.Action(this.info.steward(), action, quest));
	}

	@Override
	public void removed() {
		lastOnQuests = this.onQuests;
		lastOnYou = this.onYou;
		lastOnMarket = this.onMarket;
		lastScroll = this.scroll;
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
