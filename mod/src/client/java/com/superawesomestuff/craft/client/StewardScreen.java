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
	private static final int TEXT = VillageUi.TEXT;
	private static final int SUBTLE = VillageUi.SUBTLE;
	private static final int DONE = VillageUi.GOOD;
	private static final int TODO = VillageUi.BAD;
	private static final int GOLD = VillageUi.GOLD;
	private static final int LINE = 11;
	private static final int ROW_H = 28;
	private static final int LIST_Y = 46;
	private static final int VISIBLE_ROWS = 6;
	private static final int BUTTON_W = 50;
	private static final int LEVEL_UP_W = 140;
	/** How wide a quest's title can be before it's cut short (every built-in title fits; a test checks). */
	public static final int TITLE_W = WIDTH - 50 - 2 * BUTTON_W;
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
	private int confirmReroll = -1;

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

	/** The middle of the Reroll button on visible quest row {@code row}. For tests. */
	public int[] rerollCenter(int row) {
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
		lines.add(progress("superawesomecraft.steward.need_quests", p.questsAtLevel(), p.needQuests()));
		if (p.needDimensionQuests() > 0) {
			lines.add(progress("superawesomecraft.steward.need_dimension_quests." + p.dimension(), p.dimensionQuestsAtLevel(), p.needDimensionQuests()));
		}
		int waves = p.maxWaves();
		lines.add(new Line(waves > 0
			? Component.translatable("superawesomecraft.steward.raid_short", roman(p.raidOmen()), waves)
			: Component.translatable("superawesomecraft.steward.raid", roman(p.raidOmen())), TEXT));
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

	private void button(GuiGraphicsExtractor graphics, int x, int y, int w, Component label, boolean active, int mouseX, int mouseY) {
		VillageUi.button(graphics, this.font, x, y, w, 14, label, active, false, mouseX, mouseY);
	}

	private void tab(GuiGraphicsExtractor graphics, int x, int y, String key, boolean current, int mouseX, int mouseY) {
		VillageUi.button(graphics, this.font, x, y, TAB_W, 14, Component.translatable(key), true, current, mouseX, mouseY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int x = this.left();
		int y = this.top();
		VillageUi.panel(graphics, x, y, WIDTH, HEIGHT);
		if (this.info.level() == 0) {
			graphics.text(this.font, this.title, x + (WIDTH - this.font.width(this.title)) / 2, y + 10, TEXT, false);
			graphics.text(this.font, Component.translatable("superawesomecraft.steward.no_village"), x + 12, y + 30, TEXT, false);
			return;
		}
		Component name = Component.literal(this.info.name());
		graphics.text(this.font, name, x + WIDTH - 12 - this.font.width(name), y + 10, TEXT, false);
		boolean onVillage = !this.onQuests && !this.onYou && !this.onMarket;
		this.tab(graphics, x + TAB_X[0], y + 7, "superawesomecraft.steward.tab.village", onVillage, mouseX, mouseY);
		this.tab(graphics, x + TAB_X[1], y + 7, "superawesomecraft.steward.tab.quests", this.onQuests, mouseX, mouseY);
		this.tab(graphics, x + TAB_X[2], y + 7, "superawesomecraft.steward.tab.market", this.onMarket, mouseX, mouseY);
		this.tab(graphics, x + TAB_X[3], y + 7, "superawesomecraft.steward.tab.you", this.onYou, mouseX, mouseY);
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

	/** Band names by {@code Standing.Band} order; their thresholds and discounts come from the server. */
	private static final String[] BANDS = {"newcomer", "friend", "trusted", "hero", "champion", "legend"};

	private void extractYou(GuiGraphicsExtractor graphics, int x, int y) {
		StewardScreenSync.Payload p = this.info;
		int total = p.standingQuests() + p.standingRaids() + p.standingPresence();
		int band = Math.max(0, Math.min(p.band(), BANDS.length - 1));
		List<Line> lines = new ArrayList<>();
		lines.add(new Line(Component.translatable("superawesomecraft.standing.title", total), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.standing.band_line",
			Component.translatable("superawesomecraft.standing.band." + BANDS[band]), p.bandOff()), DONE));
		if (p.nextBandFrom() >= 0 && band + 1 < BANDS.length) {
			lines.add(new Line(Component.translatable("superawesomecraft.standing.next_band", Math.max(1, p.nextBandFrom() - total),
				Component.translatable("superawesomecraft.standing.band." + BANDS[band + 1]), p.nextBandOff()), SUBTLE));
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
		graphics.text(this.font, Component.translatable("superawesomecraft.market.header", time(this.info.marketResetSeconds())), x + 12, y + 30, SUBTLE, false);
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
			VillageUi.inset(graphics, rowX - 1, rowY - 1, 18, 18, VillageUi.SLOT);
			graphics.item(row.item(), rowX, rowY);
			int color = row.sold() >= row.demand() ? TODO : TEXT;
			graphics.text(this.font, Component.literal(row.sold() + " / " + row.demand()), rowX + 20, rowY + 4, color, false);
		}
	}

	private void extractQuests(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		StewardScreenSync.Payload p = this.info;
		graphics.text(this.font, Component.translatable("superawesomecraft.steward.quests.header", p.inProgress(), p.maxInProgress(), time(p.refreshSeconds())),
			x + 12, y + 30, SUBTLE, false);
		List<QuestView> quests = p.quests();
		if (quests.isEmpty()) {
			graphics.text(this.font, Component.translatable("superawesomecraft.steward.quests.empty"), x + 12, y + LIST_Y + 4, TEXT, false);
			return;
		}
		this.scroll = Math.max(0, Math.min(this.scroll, quests.size() - VISIBLE_ROWS));
		boolean full = p.inProgress() >= p.maxInProgress();
		for (int i = 0; i < VISIBLE_ROWS && i + this.scroll < quests.size(); i++) {
			QuestView quest = quests.get(i + this.scroll);
			int rowY = y + LIST_Y + i * ROW_H;
			VillageUi.row(graphics, x + 8, rowY, WIDTH - 16, ROW_H - 2, VillageUi.ROW);
			graphics.item(quest.icon(), x + 12, rowY + 5);
			boolean cut = this.font.width(quest.title()) > TITLE_W;
			Component title = cut ? Component.literal(this.font.plainSubstrByWidth(quest.title().getString(), TITLE_W - 6) + "…") : quest.title();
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
			Component label = this.confirmReroll == quest.id()
				? Component.translatable("superawesomecraft.steward.quest.reroll_confirm", this.info.rerollFee())
				: Component.translatable("superawesomecraft.steward.quest.reroll");
			this.button(graphics, dropX, buttonY, BUTTON_W, label, true, mouseX, mouseY);
			if (hovering(mouseX, mouseY, dropX, buttonY, BUTTON_W)) {
				graphics.setTooltipForNextFrame(Component.translatable(quest.started()
					? "superawesomecraft.steward.quest.reroll_hint_started" : "superawesomecraft.steward.quest.reroll_hint", this.info.rerollFee()), mouseX, mouseY);
			}
			boolean overText = mouseX >= x + 32 && mouseX < handX && mouseY >= rowY && mouseY < rowY + ROW_H - 2;
			if (overText && cut) {
				graphics.setTooltipForNextFrame(quest.title(), mouseX, mouseY);
			} else if (overText && quest.dimension()) {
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
			boolean full = this.info.inProgress() >= this.info.maxInProgress();
			for (int i = 0; i < VISIBLE_ROWS && i + this.scroll < quests.size(); i++) {
				QuestView quest = quests.get(i + this.scroll);
				int buttonY = y + LIST_Y + i * ROW_H + 6;
				int handX = x + WIDTH - 12 - 2 * BUTTON_W - 4;
				int dropX = x + WIDTH - 12 - BUTTON_W;
				if (quest.handIn() && quest.available() > 0 && (quest.started() || !full) && hovering(mx, my, handX, buttonY, BUTTON_W)) {
					this.send(StewardScreenSync.Action.HAND_IN, quest.id());
					return true;
				}
				if (hovering(mx, my, dropX, buttonY, BUTTON_W)) {
					if (this.confirmReroll == quest.id()) {
						this.confirmReroll = -1;
						this.send(StewardScreenSync.Action.REROLL, quest.id());
					} else {
						this.confirmReroll = quest.id();
					}
					return true;
				}
			}
		}
		this.confirmReroll = -1;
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

	/** Whether the villager this screen belongs to has been seen in the world since it opened. */
	private boolean seenVillager;

	@Override
	public void onClose() {
		ClientPlayNetworking.send(new StewardScreenSync.Action(this.info.steward(), StewardScreenSync.Action.CLOSE, 0));
		super.onClose();
	}

	@Override
	public void tick() {
		super.tick();
		// Like vanilla's trade screen, close once the Steward is gone or out of reach.
		// (Only once he's been seen, so a screen opened without him, as the tests do, stays open.)
		var entity = this.minecraft.level == null ? null : this.minecraft.level.getEntity(this.info.steward());
		if (entity != null) {
			this.seenVillager = true;
		}
		if (this.seenVillager && (entity == null || !entity.isAlive() || this.minecraft.player == null
			|| this.minecraft.player.distanceToSqr(entity) > com.superawesomestuff.craft.village.Talking.RANGE * com.superawesomestuff.craft.village.Talking.RANGE)) {
			this.onClose();
		}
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
