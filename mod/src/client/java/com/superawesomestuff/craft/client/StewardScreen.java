package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.StewardScreenSync.QuestView;
import com.superawesomestuff.craft.village.Talking;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The Steward's screen (docs/season-1/villages/README.md#the-steward), laid out as vanilla's villager trade screen:
 * the Steward's "trades" are the Village's quests. A hand-in quest is a trade (the items it still needs for its
 * Emeralds): pick it and the items you have go in the input slot, and taking the Emeralds from the output hands them
 * in. Kills, breeding and visits show their progress instead of an arrow. The first offer starts the level-up (a red
 * X until the Village is ready), and the bar under the title, where a vanilla villager shows his level progress, shows
 * the Village's progress toward its next level. Shift-click a quest twice to reroll it. Tooltips carry the details:
 * the bar the checklist, the title your standing, the Quests label the board's timer.
 */
public class StewardScreen extends Screen {
	private static final Identifier VILLAGER_LOCATION = Identifier.withDefaultNamespace("textures/gui/container/villager.png");
	private static final Identifier OUT_OF_STOCK = Identifier.withDefaultNamespace("container/villager/out_of_stock");
	private static final Identifier BAR_BACKGROUND = Identifier.withDefaultNamespace("container/villager/experience_bar_background");
	private static final Identifier BAR_CURRENT = Identifier.withDefaultNamespace("container/villager/experience_bar_current");
	private static final Identifier SCROLLER = Identifier.withDefaultNamespace("container/villager/scroller");
	private static final Identifier SCROLLER_DISABLED = Identifier.withDefaultNamespace("container/villager/scroller_disabled");
	private static final Identifier ARROW = Identifier.withDefaultNamespace("container/villager/trade_arrow");
	private static final Identifier ARROW_OUT = Identifier.withDefaultNamespace("container/villager/trade_arrow_out_of_stock");
	private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
	private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");
	private static final int IMAGE_W = 276;
	private static final int IMAGE_H = 166;
	private static final int LABEL = 0xFF404040;
	private static final int OFFERS = 7;
	private static final int OFFER_X = 5;
	private static final int OFFER_Y = 18;
	private static final int OFFER_W = 88;
	private static final int OFFER_H = 20;
	private static final int INPUT_X = 136;
	private static final int OUTPUT_X = 220;
	private static final int SLOT_Y = 37;
	private static final int BAR_X = 136;
	private static final int BAR_Y = 16;
	private static final int BAR_W = 102;
	/** {@link #selected} for the level-up offer. */
	private static final int LEVEL_UP = -2;
	/** Band names by {@code Standing.Band} order; their thresholds and discounts come from the server. */
	private static final String[] BANDS = {"newcomer", "friend", "trusted", "hero", "champion", "legend"};

	/** Remembered between openings: each button reopens the screen with fresh data, and you keep your place. */
	private static int lastSteward = -1;
	private static int lastScroll = 0;
	private static int lastSelected = -1;

	private final StewardScreenSync.Payload info;
	/** The offers in order: the level-up (a null entry) when there's a next level, then the quests. */
	private final List<@Nullable QuestView> offers = new ArrayList<>();
	private int scroll;
	/** The selected quest's id, {@link #LEVEL_UP}, or -1 for nothing. */
	private int selected = -1;
	/** The quest shift-clicked once; a second shift-click rerolls it. */
	private int confirmReroll = -1;
	/** Whether the villager this screen belongs to has been seen in the world since it opened. */
	private boolean seenVillager;

	public StewardScreen(StewardScreenSync.Payload info) {
		super(Component.translatable("superawesomecraft.steward.title"));
		this.info = info;
		if (info.needVillagers() > 0) {
			this.offers.add(null);
		}
		this.offers.addAll(info.quests());
		if (info.steward() == lastSteward) {
			this.scroll = lastScroll;
			this.selected = lastSelected;
		}
		lastSteward = info.steward();
		this.scroll = Math.max(0, Math.min(this.scroll, this.offers.size() - OFFERS));
	}

	public StewardScreenSync.Payload info() {
		return this.info;
	}

	private int left() {
		return (this.width - IMAGE_W) / 2;
	}

	private int top() {
		return (this.height - IMAGE_H) / 2;
	}

	// For tests: where to click, in screen coordinates.

	/** The middle of offer {@code index} (0 is the level-up when there is one), scrolled into view. */
	public int[] offerCenter(int index) {
		this.scroll = Math.max(0, Math.min(index, this.offers.size() - OFFERS));
		return new int[] {this.left() + OFFER_X + OFFER_W / 2, this.top() + OFFER_Y + (index - this.scroll) * OFFER_H + OFFER_H / 2};
	}

	/** The middle of the output slot, where you take the Emeralds (or the bell) from. */
	public int[] outputCenter() {
		return new int[] {this.left() + OUTPUT_X + 8, this.top() + SLOT_Y + 8};
	}

	/** Which offer index quest {@code id} is at, for tests. */
	public int indexOf(int questId) {
		for (int i = 0; i < this.offers.size(); i++) {
			QuestView quest = this.offers.get(i);
			if (quest != null && quest.id() == questId) {
				return i;
			}
		}
		return -1;
	}

	private @Nullable QuestView selectedQuest() {
		for (QuestView quest : this.info.quests()) {
			if (quest.id() == this.selected) {
				return quest;
			}
		}
		return null;
	}

	private boolean canLevelUp() {
		return this.info.ready() && !this.info.raidActive();
	}

	/** How many of {@code quest}'s items would go in now: what you have, up to what it needs, if it can take more. */
	private int giving(QuestView quest) {
		boolean full = this.info.inProgress() >= this.info.maxInProgress();
		if (!quest.handIn() || (!quest.started() && full)) {
			return 0;
		}
		return Math.max(0, Math.min(quest.available(), quest.amount() - quest.progress()));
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
		return ClientMarket.time(seconds);
	}

	private Component titleLine() {
		return this.info.level() == 0 ? this.title
			: Component.translatable("superawesomecraft.steward.title_level", this.info.name(), this.info.level());
	}

	// Tooltips

	private List<Component> checklist() {
		StewardScreenSync.Payload p = this.info;
		List<Component> lines = new ArrayList<>();
		if (p.needVillagers() == 0) {
			lines.add(Component.translatable("superawesomecraft.steward.max_level"));
			return lines;
		}
		lines.add(Component.translatable("superawesomecraft.steward.next", p.level() + 1).withStyle(ChatFormatting.YELLOW));
		lines.add(progress("superawesomecraft.steward.need_villagers", p.withBedAndJob(), p.needVillagers()));
		lines.add(progress("superawesomecraft.steward.need_quests", p.questsAtLevel(), p.needQuests()));
		if (p.needDimensionQuests() > 0) {
			lines.add(progress("superawesomecraft.steward.need_dimension_quests." + p.dimension(), p.dimensionQuestsAtLevel(), p.needDimensionQuests()));
		}
		lines.add((p.maxWaves() > 0 ? Component.translatable("superawesomecraft.steward.raid_short", roman(p.raidOmen()), p.maxWaves())
			: Component.translatable("superawesomecraft.steward.raid", roman(p.raidOmen()))).withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("superawesomecraft.steward.members", p.members()).withStyle(ChatFormatting.GRAY));
		return lines;
	}

	private static Component progress(String key, int have, int need) {
		return Component.literal(have >= need ? "✔ " : "✘ ").withStyle(have >= need ? ChatFormatting.GREEN : ChatFormatting.RED)
			.append(Component.translatable(key, Math.min(have, need), need).withStyle(ChatFormatting.WHITE));
	}

	private List<Component> standing() {
		StewardScreenSync.Payload p = this.info;
		int total = p.standingQuests() + p.standingRaids() + p.standingPresence();
		int band = Math.max(0, Math.min(p.band(), BANDS.length - 1));
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("superawesomecraft.standing.band_line",
			Component.translatable("superawesomecraft.standing.band." + BANDS[band]), p.bandOff()).withStyle(ChatFormatting.GREEN));
		lines.add(Component.translatable("superawesomecraft.standing.title", total));
		if (p.nextBandFrom() >= 0 && band + 1 < BANDS.length) {
			lines.add(Component.translatable("superawesomecraft.standing.next_band", Math.max(1, p.nextBandFrom() - total),
				Component.translatable("superawesomecraft.standing.band." + BANDS[band + 1]), p.nextBandOff()).withStyle(ChatFormatting.GRAY));
		} else {
			lines.add(Component.translatable("superawesomecraft.standing.top_band").withStyle(ChatFormatting.GRAY));
		}
		lines.add(Component.translatable("superawesomecraft.standing.quests", p.standingQuests()).withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("superawesomecraft.standing.raids", p.standingRaids()).withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("superawesomecraft.standing.presence", p.standingPresence()).withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("superawesomecraft.standing.today", p.presenceToday(), 5).withStyle(ChatFormatting.GRAY));
		return lines;
	}

	private List<Component> questLines(QuestView quest) {
		List<Component> lines = new ArrayList<>();
		lines.add(quest.title().copy().withStyle(quest.dimension() ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
		lines.add(Component.translatable("superawesomecraft.steward.offer.progress", quest.progress(), quest.amount()));
		lines.add(Component.translatable("superawesomecraft.steward.offer.pays", quest.emeralds()));
		if (quest.mine() > 0) {
			lines.add(Component.translatable("superawesomecraft.steward.quest.yours", quest.mine()).withStyle(ChatFormatting.GRAY));
		}
		if (quest.dimension()) {
			lines.add(Component.translatable("superawesomecraft.steward.quest.needed_for_level").withStyle(ChatFormatting.GOLD));
		}
		boolean full = this.info.inProgress() >= this.info.maxInProgress();
		if (quest.handIn()) {
			if (!quest.started() && full) {
				lines.add(Component.translatable("superawesomecraft.steward.quest.full").withStyle(ChatFormatting.RED));
			} else if (quest.available() == 0) {
				lines.add(Component.translatable("superawesomecraft.steward.offer.none_to_hand_in").withStyle(ChatFormatting.GRAY));
			} else {
				lines.add(Component.translatable("superawesomecraft.steward.offer.hand_in_hint").withStyle(ChatFormatting.GREEN));
			}
		} else if (!quest.lead().getString().isEmpty()) {
			lines.add(quest.lead().copy().withStyle(ChatFormatting.AQUA));
			if (quest.map()) {
				lines.add(Component.translatable("superawesomecraft.steward.offer.map_hint").withStyle(ChatFormatting.GREEN));
			}
		} else {
			lines.add(Component.translatable("superawesomecraft.steward.offer.anywhere_hint").withStyle(ChatFormatting.GRAY));
		}
		lines.add((this.confirmReroll == quest.id()
			? Component.translatable("superawesomecraft.steward.offer.reroll_confirm", this.info.rerollFee()).withStyle(ChatFormatting.YELLOW)
			: Component.translatable(quest.started() ? "superawesomecraft.steward.offer.reroll_hint_started" : "superawesomecraft.steward.offer.reroll_hint",
				this.info.rerollFee()).withStyle(ChatFormatting.GRAY)));
		return lines;
	}

	private List<Component> levelUpLines() {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("superawesomecraft.steward.start_level_up").withStyle(ChatFormatting.YELLOW));
		if (this.info.raidActive()) {
			lines.add(Component.translatable("superawesomecraft.steward.raid_active").withStyle(ChatFormatting.RED));
			return lines;
		}
		lines.add(Component.translatable("superawesomecraft.steward.start_hint", this.info.level() + 1));
		lines.addAll(this.checklist());
		return lines;
	}

	private void tooltip(GuiGraphicsExtractor graphics, List<Component> lines, int mouseX, int mouseY) {
		graphics.setTooltipForNextFrame(this.font, lines, Optional.empty(), mouseX, mouseY);
	}

	// Drawing

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		float a = graphics.partialTicks();
		int x = this.left();
		int y = this.top();
		graphics.blit(GuiPipeline.TEXTURED, VILLAGER_LOCATION, x, y, 0.0F, 0.0F, IMAGE_W, IMAGE_H, 512, 256);

		Component title = this.titleLine();
		int titleX = x + 49 + IMAGE_W / 2 - this.font.width(title) / 2;
		graphics.text(this.font, title, titleX, y + 6, LABEL, false);
		Component questsLabel = Component.translatable("superawesomecraft.steward.quests_label");
		int questsX = x + 5 - this.font.width(questsLabel) / 2 + 48;
		graphics.text(this.font, questsLabel, questsX, y + 6, LABEL, false);
		graphics.text(this.font, Component.translatable("container.inventory"), x + 107, y + 72, LABEL, false);
		this.extractInventory(graphics, x, y, mouseX, mouseY);

		if (this.info.level() == 0) {
			int lineY = y + OFFER_Y + 4;
			for (var line : this.font.split(Component.translatable("superawesomecraft.steward.no_village"), OFFER_W - 4)) {
				graphics.text(this.font, line, x + OFFER_X + 2, lineY, LABEL, false);
				lineY += 10;
			}
			return;
		}

		// The level's progress, in vanilla's experience bar.
		if (this.info.needVillagers() > 0) {
			graphics.blitSprite(GuiPipeline.TEXTURED, BAR_BACKGROUND, x + BAR_X, y + BAR_Y, BAR_W, 5);
			int w = Math.min(BAR_W, (int) (BAR_W * this.levelProgress()));
			if (w > 0) {
				graphics.blitSprite(GuiPipeline.TEXTURED, BAR_CURRENT, BAR_W, 5, 0, 0, x + BAR_X, y + BAR_Y, w, 5);
			}
		}

		this.extractOffers(graphics, x, y, mouseX, mouseY);
		this.extractSlots(graphics, x, y, mouseX, mouseY);

		if (mouseY >= y + 4 && mouseY < y + 15 && mouseX >= titleX && mouseX < titleX + this.font.width(title)) {
			this.tooltip(graphics, this.standing(), mouseX, mouseY);
		} else if (mouseY >= y + 4 && mouseY < y + 15 && mouseX >= questsX && mouseX < questsX + this.font.width(questsLabel)) {
			this.tooltip(graphics, List.of(Component.translatable("superawesomecraft.steward.quests.header", this.info.inProgress(),
				this.info.maxInProgress(), time(this.info.refreshSeconds()))), mouseX, mouseY);
		} else if (mouseX >= x + BAR_X && mouseX < x + BAR_X + BAR_W && mouseY >= y + BAR_Y - 2 && mouseY < y + BAR_Y + 7) {
			this.tooltip(graphics, this.checklist(), mouseX, mouseY);
		}
	}

	/** How far along the next level is: each requirement counts equally. */
	private float levelProgress() {
		StewardScreenSync.Payload p = this.info;
		float sum = Math.min(1F, (float) p.withBedAndJob() / p.needVillagers()) + Math.min(1F, (float) p.questsAtLevel() / Math.max(1, p.needQuests()));
		int parts = 2;
		if (p.needDimensionQuests() > 0) {
			sum += Math.min(1F, (float) p.dimensionQuestsAtLevel() / p.needDimensionQuests());
			parts++;
		}
		return sum / parts;
	}

	private void extractOffers(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		ItemStack banner = this.minecraft.level == null ? new ItemStack(Items.CROSSBOW)
			: Raid.getOminousBannerInstance(this.minecraft.level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN));
		List<Component> hover = null;
		for (int i = 0; i < OFFERS && i + this.scroll < this.offers.size(); i++) {
			QuestView quest = this.offers.get(i + this.scroll);
			int bx = x + OFFER_X;
			int by = y + OFFER_Y + i * OFFER_H;
			boolean over = mouseX >= bx && mouseX < bx + OFFER_W && mouseY >= by && mouseY < by + OFFER_H;
			boolean chosen = quest == null ? this.selected == LEVEL_UP : this.selected == quest.id();
			graphics.blitSprite(GuiPipeline.TEXTURED, over || chosen ? BUTTON_HIGHLIGHTED : BUTTON, bx, by, OFFER_W, OFFER_H);
			int iy = by + 2;
			if (quest == null) {
				graphics.fakeItem(banner, bx + 5, iy);
				graphics.blitSprite(GuiPipeline.TEXTURED, this.canLevelUp() ? ARROW : ARROW_OUT, bx + 55, iy + 3, 10, 9);
				ItemStack bell = new ItemStack(Items.BELL);
				graphics.fakeItem(bell, bx + 68, iy);
				graphics.itemDecorations(this.font, bell, bx + 68, iy, Integer.toString(this.info.level() + 1));
				if (over) {
					hover = this.levelUpLines();
				}
				continue;
			}
			graphics.fakeItem(quest.icon(), bx + 5, iy);
			if (quest.handIn()) {
				graphics.itemDecorations(this.font, quest.icon(), bx + 5, iy, Integer.toString(quest.amount() - quest.progress()));
				if (quest.dimension()) {
					graphics.text(this.font, "✦", bx + 38, iy + 4, 0xFFFFAA00, true);
				}
				graphics.blitSprite(GuiPipeline.TEXTURED, ARROW, bx + 55, iy + 3, 10, 9);
			} else {
				String done = quest.progress() + "/" + quest.amount();
				graphics.text(this.font, done, bx + 46 - this.font.width(done) / 2, iy + 4, quest.dimension() ? 0xFFFFAA00 : 0xFFFFFFFF, true);
			}
			ItemStack pay = new ItemStack(Items.EMERALD, Math.max(1, Math.min(64, quest.emeralds())));
			graphics.fakeItem(pay, bx + 68, iy);
			graphics.itemDecorations(this.font, pay, bx + 68, iy, Integer.toString(quest.emeralds()));
			if (over) {
				hover = this.questLines(quest);
			}
		}
		// Vanilla's scroller.
		int steps = this.offers.size() + 1 - OFFERS;
		if (steps > 1) {
			int leftOver = 139 - (27 + (steps - 1) * 139 / steps);
			int stepHeight = 1 + leftOver / steps + 139 / steps;
			int offset = this.scroll == steps - 1 ? 113 : Math.min(113, this.scroll * stepHeight);
			graphics.blitSprite(GuiPipeline.TEXTURED, SCROLLER, x + 94, y + 18 + offset, 6, 27);
		} else {
			graphics.blitSprite(GuiPipeline.TEXTURED, SCROLLER_DISABLED, x + 94, y + 18, 6, 27);
		}
		if (hover != null) {
			this.tooltip(graphics, hover, mouseX, mouseY);
		}
	}

	private void extractSlots(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		boolean overOutput = mouseX >= x + OUTPUT_X && mouseX < x + OUTPUT_X + 16 && mouseY >= y + SLOT_Y && mouseY < y + SLOT_Y + 16;
		if (this.selected == LEVEL_UP && this.info.needVillagers() > 0) {
			if (!this.canLevelUp()) {
				graphics.blitSprite(GuiPipeline.TEXTURED, OUT_OF_STOCK, x + 83 + 99, y + 35, 28, 21);
				return;
			}
			graphics.item(new ItemStack(Items.BELL), x + OUTPUT_X, y + SLOT_Y);
			if (overOutput) {
				graphics.fill(x + OUTPUT_X, y + SLOT_Y, x + OUTPUT_X + 16, y + SLOT_Y + 16, 0x80FFFFFF);
				this.tooltip(graphics, List.of(Component.translatable("superawesomecraft.steward.level_up_take", this.info.level() + 1)), mouseX, mouseY);
			}
			return;
		}
		QuestView quest = this.selectedQuest();
		if (quest == null) {
			return;
		}
		if (quest.map()) {
			// A visit quest: the Steward gives a free map to the place (an Abandoned Camp Map for the camp quest).
			ItemStack map = new ItemStack(quest.campMap() ? Items.ABANDONED_CAMP_MAP : Items.FILLED_MAP);
			graphics.item(map, x + OUTPUT_X, y + SLOT_Y);
			if (overOutput) {
				graphics.fill(x + OUTPUT_X, y + SLOT_Y, x + OUTPUT_X + 16, y + SLOT_Y + 16, 0x80FFFFFF);
				this.tooltip(graphics, List.of(Component.translatable("superawesomecraft.steward.offer.map_take")), mouseX, mouseY);
			}
			return;
		}
		int giving = this.giving(quest);
		if (giving <= 0) {
			return;
		}
		ItemStack items = quest.icon().copyWithCount(1);
		graphics.item(items, x + INPUT_X, y + SLOT_Y);
		graphics.itemDecorations(this.font, items, x + INPUT_X, y + SLOT_Y, Integer.toString(giving));
		ItemStack pay = new ItemStack(Items.EMERALD, Math.max(1, Math.min(64, quest.payNow())));
		graphics.item(pay, x + OUTPUT_X, y + SLOT_Y);
		graphics.itemDecorations(this.font, pay, x + OUTPUT_X, y + SLOT_Y, Integer.toString(quest.payNow()));
		if (overOutput) {
			graphics.fill(x + OUTPUT_X, y + SLOT_Y, x + OUTPUT_X + 16, y + SLOT_Y + 16, 0x80FFFFFF);
			MutableComponent line = Component.translatable("superawesomecraft.steward.offer.take", giving, quest.payNow());
			this.tooltip(graphics, List.of(line, Component.translatable("superawesomecraft.steward.offer.bonus").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
		}
	}

	/** Your inventory, where vanilla's trade screen has it, so you can see what you can hand in. */
	private void extractInventory(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		if (this.minecraft.player == null) {
			return;
		}
		var inventory = this.minecraft.player.getInventory();
		for (int slot = 0; slot < 36; slot++) {
			int sx = x + 108 + (slot % 9) * 18;
			int sy = slot < 9 ? y + 142 : y + 84 + (slot / 9 - 1) * 18;
			ItemStack stack = inventory.getItem(slot);
			if (!stack.isEmpty()) {
				graphics.item(stack, sx, sy);
				graphics.itemDecorations(this.font, stack, sx, sy);
			}
			if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
				graphics.fill(sx, sy, sx + 16, sy + 16, 0x80FFFFFF);
				if (!stack.isEmpty()) {
					graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
				}
			}
		}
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
		for (int i = 0; i < OFFERS && i + this.scroll < this.offers.size(); i++) {
			int by = y + OFFER_Y + i * OFFER_H;
			if (mx >= x + OFFER_X && mx < x + OFFER_X + OFFER_W && my >= by && my < by + OFFER_H) {
				QuestView quest = this.offers.get(i + this.scroll);
				if (quest != null && (event.hasShiftDown() || this.minecraft.hasShiftDown())) {
					if (this.confirmReroll == quest.id()) {
						this.confirmReroll = -1;
						this.send(StewardScreenSync.Action.REROLL, quest.id());
					} else {
						this.confirmReroll = quest.id();
					}
					return true;
				}
				this.confirmReroll = -1;
				this.selected = quest == null ? LEVEL_UP : quest.id();
				return true;
			}
		}
		if (mx >= x + OUTPUT_X && mx < x + OUTPUT_X + 16 && my >= y + SLOT_Y && my < y + SLOT_Y + 16) {
			if (this.selected == LEVEL_UP && this.canLevelUp()) {
				this.send(StewardScreenSync.Action.START_LEVEL_UP, 0);
				return true;
			}
			QuestView quest = this.selectedQuest();
			if (quest != null && quest.map()) {
				this.send(StewardScreenSync.Action.MAP, quest.id());
				return true;
			}
			if (quest != null && this.giving(quest) > 0) {
				this.send(StewardScreenSync.Action.HAND_IN, quest.id());
				return true;
			}
		}
		this.confirmReroll = -1;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.offers.size() > OFFERS) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.offers.size() - OFFERS));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void send(int action, int quest) {
		lastScroll = this.scroll;
		lastSelected = this.selected;
		ClientPlayNetworking.send(new StewardScreenSync.Action(this.info.steward(), action, quest));
	}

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
			|| this.minecraft.player.distanceToSqr(entity) > Talking.RANGE * Talking.RANGE)) {
			this.onClose();
		}
	}

	@Override
	public void removed() {
		lastScroll = this.scroll;
		lastSelected = this.selected;
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
