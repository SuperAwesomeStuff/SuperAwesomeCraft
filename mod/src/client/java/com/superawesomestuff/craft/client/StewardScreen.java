package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.StewardScreenSync.QuestView;
import com.superawesomestuff.craft.village.Talking;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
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
 * the Village's progress toward its next level. The button by the output swaps the picked quest for a new one, on the
 * second click. What's picked is named over the slots, with what to do about it under them; tooltips carry the details.
 */
public class StewardScreen extends Screen {
	private static final Identifier VILLAGER_LOCATION = Identifier.withDefaultNamespace("textures/gui/container/villager.png");
	private static final Identifier OUT_OF_STOCK = Identifier.withDefaultNamespace("container/villager/out_of_stock");
	private static final Identifier ARROW = Identifier.withDefaultNamespace("container/villager/trade_arrow");
	private static final Identifier ARROW_OUT = Identifier.withDefaultNamespace("container/villager/trade_arrow_out_of_stock");
	private static final Identifier REROLL_ICON = Identifier.fromNamespaceAndPath("superawesomecraft", "steward/reroll");
	private static final Identifier CONFIRM_ICON = Identifier.withDefaultNamespace("container/beacon/confirm");
	private static final int IMAGE_W = 276;
	private static final int IMAGE_H = 166;
	private static final int LIST_X = 5;
	private static final int LIST_Y = 18;
	private static final int LIST_H = 139;
	private static final int INPUT_X = 136;
	private static final int OUTPUT_X = 220;
	private static final int SLOT_Y = 37;
	private static final int BAR_X = 136;
	private static final int BAR_Y = 16;
	/** The middle and width of the text over and under the slots. */
	private static final int TEXT_CENTRE = BAR_X + VanillaUi.BAR_W / 2;
	private static final int TEXT_W = 160;
	private static final int REROLL_X = 247;
	private static final int REROLL_Y = 35;
	/** How long the reroll button waits for its second click. */
	private static final int CONFIRM_TICKS = 60;
	private static final int GOLD = 0xFFFFAA00;
	/** {@link #selected} for the level-up offer. */
	private static final int LEVEL_UP = -2;
	private static final int NOTHING = -1;
	/** Band names by {@code Standing.Band} order; their thresholds and discounts come from the server. */
	private static final String[] BANDS = {"newcomer", "friend", "trusted", "hero", "champion", "legend"};

	private StewardScreenSync.Payload info;
	private final List<Offer> offers = new ArrayList<>();
	private @Nullable ScrollableLayout list;
	private @Nullable Output output;
	private @Nullable Reroll reroll;
	private @Nullable HoverLabel titleLabel;
	private @Nullable HoverLabel questsLabel;
	private @Nullable HoverLabel levelBar;
	/** The selected quest's id, {@link #LEVEL_UP} or {@link #NOTHING}. */
	private int selected;
	private int ticks;
	/** Whether the villager this screen belongs to has been seen in the world since it opened. */
	private boolean seenVillager;

	public StewardScreen(StewardScreenSync.Payload info) {
		super(Component.translatable("superawesomecraft.steward.title"));
		this.info = info;
		this.selected = info.ready() ? LEVEL_UP : !info.quests().isEmpty() ? info.quests().getFirst().id()
			: info.needVillagers() > 0 ? LEVEL_UP : NOTHING;
	}

	public StewardScreenSync.Payload info() {
		return this.info;
	}

	/** Shows the Village as it is after a hand-in, reroll or level-up, without losing your place. */
	public void update(StewardScreenSync.Payload info) {
		this.info = info;
		if (this.selected == LEVEL_UP ? info.needVillagers() == 0 : this.selectedQuest() == null) {
			this.selected = NOTHING;
		}
		if (this.list != null) {
			this.refresh();
		}
	}

	@Override
	protected void init() {
		super.init();
		int x = this.left();
		int y = this.top();
		this.titleLabel = this.addRenderableWidget(new HoverLabel(0, y + 4, 0, 11, CommonComponents.EMPTY));
		this.questsLabel = this.addRenderableWidget(new HoverLabel(x + LIST_X, y + 4, VanillaUi.ROW_W, 11,
			Component.translatable("superawesomecraft.steward.quests_label")));
		this.levelBar = this.addRenderableWidget(new HoverLabel(x + BAR_X, y + BAR_Y - 1, VanillaUi.BAR_W, VanillaUi.BAR_H + 2, CommonComponents.EMPTY));
		this.output = this.addRenderableWidget(new Output(x + OUTPUT_X, y + SLOT_Y));
		this.reroll = this.addRenderableWidget(new Reroll(x + REROLL_X, y + REROLL_Y));
		this.output.setTabOrderGroup(4);
		this.reroll.setTabOrderGroup(5);
		this.listOffers(this.trades());
		this.refresh();
	}

	/** The level-up (a null entry) when there's a next level, then the quests. */
	private List<@Nullable QuestView> trades() {
		List<@Nullable QuestView> trades = new ArrayList<>();
		if (this.info.needVillagers() > 0) {
			trades.add(null);
		}
		trades.addAll(this.info.quests());
		return trades;
	}

	private void refresh() {
		List<@Nullable QuestView> quests = this.trades();
		if (!quests.stream().map(StewardScreen::id).toList().equals(this.offers.stream().map(offer -> id(offer.quest)).toList())) {
			this.listOffers(quests);
		}
		for (int i = 0; i < quests.size(); i++) {
			this.offers.get(i).update(quests.get(i));
		}
		Component title = this.titleLine();
		this.titleLabel.setMessage(title);
		this.titleLabel.setWidth(this.font.width(title));
		this.titleLabel.setX(this.left() + TEXT_CENTRE - this.font.width(title) / 2);
		this.titleLabel.setTooltip(this.info.level() == 0 ? null : tooltip(this.standing()));
		this.questsLabel.setTooltip(this.info.level() == 0 ? null : Tooltip.create(Component.translatable("superawesomecraft.steward.quests.header",
			this.info.inProgress(), this.info.maxInProgress(), ClientMarket.time(this.info.refreshSeconds()))));
		this.levelBar.setMessage(Component.translatable("superawesomecraft.steward.next", this.info.level() + 1));
		this.levelBar.setTooltip(this.info.level() == 0 ? null : tooltip(this.checklist()));
		this.output.update();
		this.reroll.disarm();
	}

	private static int id(@Nullable QuestView quest) {
		return quest == null ? LEVEL_UP : quest.id();
	}

	private void listOffers(List<@Nullable QuestView> quests) {
		double scrolled = 0;
		if (this.list != null) {
			scrolled = this.list.getScrollAmount();
			this.list.visitWidgets(this::removeWidget);
		}
		this.offers.clear();
		LinearLayout layout = LinearLayout.vertical();
		for (QuestView quest : quests) {
			this.offers.add(layout.addChild(new Offer(quest)));
		}
		this.list = VanillaUi.tradeListArea(this.minecraft, layout, LIST_H, this.left() + LIST_X, this.top() + LIST_Y);
		this.list.setScrollAmount(scrolled);
		this.list.visitWidgets(this::addRenderableWidget);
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
		return VanillaUi.centreInView(this.list, this.offers.get(index));
	}

	/** The middle of the output slot, where you take the Emeralds (or the bell) from. */
	public int[] outputCenter() {
		return VanillaUi.centre(this.output);
	}

	/** The middle of the button that swaps the picked quest. */
	public int[] rerollCenter() {
		return VanillaUi.centre(this.reroll);
	}

	/** Which offer index quest {@code id} is at, for tests. */
	public int indexOf(int questId) {
		for (int i = 0; i < this.offers.size(); i++) {
			if (id(this.offers.get(i).quest) == questId) {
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

	private boolean blockedByFull(QuestView quest) {
		return quest.handIn() && !quest.started() && this.info.inProgress() >= this.info.maxInProgress();
	}

	/** How many of {@code quest}'s items would go in now: what you have, up to what it needs, if it can take more. */
	private int giving(QuestView quest) {
		return !quest.handIn() || this.blockedByFull(quest) ? 0 : Math.max(0, Math.min(quest.available(), quest.amount() - quest.progress()));
	}

	private Component titleLine() {
		return this.info.level() == 0 ? this.title
			: Component.translatable("superawesomecraft.steward.title_level", this.info.name(), this.info.level());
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

	/** What to do about the selected offer, for the line under the slots. */
	private Component statusLine() {
		if (this.selected == LEVEL_UP) {
			if (this.info.raidActive()) {
				return Component.translatable("superawesomecraft.steward.raid_active").withColor(VanillaUi.BAD);
			}
			return this.info.ready() ? Component.translatable("superawesomecraft.steward.take_bell").withColor(VanillaUi.GOOD)
				: this.firstUnmet().copy().withColor(VanillaUi.BAD);
		}
		QuestView quest = this.selectedQuest();
		if (quest == null) {
			return Component.translatable("superawesomecraft.steward.pick").withColor(VanillaUi.SUBTLE);
		}
		if (this.blockedByFull(quest)) {
			return Component.translatable("superawesomecraft.steward.quest.full").withColor(VanillaUi.BAD);
		}
		if (this.giving(quest) > 0) {
			return Component.translatable("superawesomecraft.steward.take_emeralds").withColor(VanillaUi.GOOD);
		}
		if (quest.handIn()) {
			return Component.translatable("superawesomecraft.steward.bring", quest.amount() - quest.progress()).withColor(VanillaUi.SUBTLE);
		}
		return Component.translatable("superawesomecraft.steward.offer.progress", quest.progress(), quest.amount()).withColor(VanillaUi.SUBTLE);
	}

	private Component firstUnmet() {
		StewardScreenSync.Payload p = this.info;
		if (p.withBedAndJob() < p.needVillagers()) {
			return Component.translatable("superawesomecraft.steward.need_villagers_short", p.withBedAndJob(), p.needVillagers());
		}
		if (p.questsAtLevel() < p.needQuests()) {
			return Component.translatable("superawesomecraft.steward.need_quests", p.questsAtLevel(), p.needQuests());
		}
		return Component.translatable("superawesomecraft.steward.need_dimension_quests." + p.dimension(), p.dimensionQuestsAtLevel(), p.needDimensionQuests());
	}

	// Tooltips

	private static Tooltip tooltip(List<Component> lines) {
		return Tooltip.create(CommonComponents.joinLines(lines));
	}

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
		lines.add(Component.translatable("superawesomecraft.steward.raid", VanillaUi.numeral(p.raidOmen())).withStyle(ChatFormatting.GRAY));
		if (p.maxWaves() > 0) {
			lines.add(Component.translatable("superawesomecraft.steward.raid_waves", p.maxWaves()).withStyle(ChatFormatting.GRAY));
		}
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
		lines.add(Component.translatable("superawesomecraft.steward.offer.pays_how").withStyle(ChatFormatting.GRAY));
		if (quest.mine() > 0) {
			lines.add(Component.translatable("superawesomecraft.steward.quest.yours", quest.mine()).withStyle(ChatFormatting.GRAY));
		}
		if (quest.dimension()) {
			lines.add(Component.translatable("superawesomecraft.steward.quest.needed_for_level").withStyle(ChatFormatting.GOLD));
		}
		if (this.blockedByFull(quest)) {
			lines.add(Component.translatable("superawesomecraft.steward.quest.full").withStyle(ChatFormatting.RED));
		} else if (quest.handIn()) {
			if (quest.available() == 0) {
				lines.add(Component.translatable("superawesomecraft.steward.offer.none_to_hand_in").withStyle(ChatFormatting.GRAY));
			}
		} else if (!quest.lead().getString().isEmpty()) {
			lines.add(quest.lead().copy().withStyle(ChatFormatting.AQUA));
			if (quest.map()) {
				lines.add(Component.translatable("superawesomecraft.steward.offer.map_hint").withStyle(ChatFormatting.GREEN));
			}
		} else {
			lines.add(Component.translatable("superawesomecraft.steward.offer.anywhere_hint").withStyle(ChatFormatting.GRAY));
		}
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

	// Drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, VILLAGER_LOCATION, this.left(), this.top(), 0.0F, 0.0F, IMAGE_W, IMAGE_H, 512, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int x = this.left();
		int y = this.top();
		graphics.text(this.font, this.titleLabel.getMessage(), this.titleLabel.getX(), y + 6, VanillaUi.LABEL, false);
		VanillaUi.centredLabel(graphics, this.font, this.questsLabel.getMessage(), x + 53, y + 6, VanillaUi.ROW_W, VanillaUi.LABEL);
		graphics.text(this.font, Component.translatable("container.inventory"), x + 107, y + 72, VanillaUi.LABEL, false);
		this.extractInventory(graphics, x, y);
		if (this.info.level() == 0) {
			graphics.textWithWordWrap(this.font, Component.translatable("superawesomecraft.steward.no_village"), x + LIST_X + 4, y + LIST_Y + 4,
				VanillaUi.ROW_W - 8, VanillaUi.WHITE, true);
			return;
		}
		if (this.info.needVillagers() > 0) {
			VanillaUi.bar(graphics, x + BAR_X, y + BAR_Y, this.levelProgress());
		}
		QuestView quest = this.selectedQuest();
		if (this.selected == LEVEL_UP) {
			VanillaUi.centredLabel(graphics, this.font, Component.translatable("superawesomecraft.steward.start_level_up"), x + TEXT_CENTRE, y + 24, TEXT_W,
				VanillaUi.LABEL);
			if (!this.canLevelUp()) {
				graphics.blitSprite(GuiPipeline.TEXTURED, OUT_OF_STOCK, x + 182, y + 35, 28, 21);
			}
		} else if (quest != null) {
			VanillaUi.centredLabel(graphics, this.font, quest.title(), x + TEXT_CENTRE, y + 24, TEXT_W, VanillaUi.LABEL);
			this.extractInput(graphics, quest, x + INPUT_X, y + SLOT_Y);
		}
		Component status = this.statusLine();
		VanillaUi.centredLabel(graphics, this.font, status, x + TEXT_CENTRE, y + 61, TEXT_W, 0xFF000000 | status.getStyle().getColor().getValue());
	}

	/** What you'd hand in, or, faded, what you have none of. */
	private void extractInput(GuiGraphicsExtractor graphics, QuestView quest, int x, int y) {
		int giving = this.giving(quest);
		ItemStack items = quest.icon().copyWithCount(1);
		if (giving > 0) {
			VanillaUi.slotItem(graphics, this.font, items, Integer.toString(giving), x, y, false);
		} else if (quest.handIn()) {
			VanillaUi.ghostItem(graphics, this.font, items, quest.amount() - quest.progress(), x, y);
		}
	}

	/** Your inventory, where vanilla's trade screen has it, so you can see what you can hand in. */
	private void extractInventory(GuiGraphicsExtractor graphics, int x, int y) {
		var inventory = this.minecraft.player.getInventory();
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		for (int slot = 0; slot < 36; slot++) {
			int sx = x + 108 + (slot % 9) * 18;
			int sy = slot < 9 ? y + 142 : y + 84 + (slot / 9 - 1) * 18;
			ItemStack stack = inventory.getItem(slot);
			boolean over = mouseX >= sx - 1 && mouseX < sx + 17 && mouseY >= sy - 1 && mouseY < sy + 17;
			VanillaUi.slotItem(graphics, this.font, stack, null, sx, sy, over);
			if (over && !stack.isEmpty()) {
				graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
			}
		}
	}

	// Input

	private void send(int action, int quest) {
		ClientPlayNetworking.send(new StewardScreenSync.Action(this.info.steward(), action, quest));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}
		if (this.minecraft.options.keyInventory.matches(event)) {
			this.onClose();
			return true;
		}
		return false;
	}

	@Override
	public void onClose() {
		this.send(StewardScreenSync.Action.CLOSE, 0);
		super.onClose();
	}

	@Override
	public void tick() {
		super.tick();
		this.ticks++;
		this.reroll.update();
		// Like vanilla's trade screen, close once the Steward is gone or out of reach.
		// (Only once he's been seen, so a screen opened without him, as the tests do, stays open.)
		var entity = this.minecraft.level.getEntity(this.info.steward());
		if (entity != null) {
			this.seenVillager = true;
		}
		if (this.seenVillager && (entity == null || !entity.isAlive()
			|| this.minecraft.player.distanceToSqr(entity) > Talking.RANGE * Talking.RANGE)) {
			this.onClose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	/** A quest, or the level-up (no quest), on the trade screen's button. */
	private final class Offer extends Button {
		private @Nullable QuestView quest;

		Offer(@Nullable QuestView quest) {
			super(0, 0, VanillaUi.ROW_W, VanillaUi.ROW_H, CommonComponents.EMPTY, button -> ((Offer) button).select(), DEFAULT_NARRATION);
			this.quest = quest;
			this.setOverrideRenderHighlightedSprite(() -> this.isHighlighted() || id(this.quest) == StewardScreen.this.selected);
		}

		private void select() {
			StewardScreen.this.selected = id(this.quest);
			StewardScreen.this.output.update();
			StewardScreen.this.reroll.disarm();
		}

		void update(@Nullable QuestView quest) {
			this.quest = quest;
			this.setMessage(quest == null ? Component.translatable("superawesomecraft.steward.start_level_up") : quest.title());
			this.setTooltip(tooltip(quest == null ? StewardScreen.this.levelUpLines() : StewardScreen.this.questLines(quest)));
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			this.extractDefaultSprite(graphics);
			StewardScreen screen = StewardScreen.this;
			int x = this.getX();
			int y = this.getY() + 2;
			if (this.quest == null) {
				graphics.fakeItem(Raid.getOminousBannerInstance(screen.minecraft.level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)), x + 5, y);
				graphics.blitSprite(GuiPipeline.TEXTURED, screen.canLevelUp() ? ARROW : ARROW_OUT, x + 55, y + 3, 10, 9);
				ItemStack bell = new ItemStack(Items.BELL);
				graphics.fakeItem(bell, x + 68, y);
				graphics.itemDecorations(screen.font, bell, x + 68, y, Integer.toString(screen.info.level() + 1));
				return;
			}
			graphics.fakeItem(this.quest.icon(), x + 5, y);
			if (this.quest.handIn()) {
				graphics.itemDecorations(screen.font, this.quest.icon(), x + 5, y, Integer.toString(this.quest.amount() - this.quest.progress()));
				if (this.quest.dimension()) {
					graphics.text(screen.font, "✦", x + 38, y + 4, GOLD, true);
				}
				graphics.blitSprite(GuiPipeline.TEXTURED, screen.blockedByFull(this.quest) ? ARROW_OUT : ARROW, x + 55, y + 3, 10, 9);
			} else {
				String done = this.quest.progress() + "/" + this.quest.amount();
				graphics.text(screen.font, done, x + 46 - screen.font.width(done) / 2, y + 4, this.quest.dimension() ? GOLD : VanillaUi.WHITE, true);
			}
			ItemStack pay = emeralds(this.quest.emeralds());
			graphics.fakeItem(pay, x + 68, y);
			graphics.itemDecorations(screen.font, pay, x + 68, y, Integer.toString(this.quest.emeralds()));
		}
	}

	private static ItemStack emeralds(int count) {
		return new ItemStack(Items.EMERALD, Math.clamp(count, 1, 64));
	}

	/** The output slot: the Emeralds for a hand-in, a map to a visit's target, or the bell that starts the raid. */
	private final class Output extends Button {
		private ItemStack stack = ItemStack.EMPTY;
		private int action;

		Output(int x, int y) {
			super(x, y, 16, 16, CommonComponents.EMPTY, button -> {}, DEFAULT_NARRATION);
		}

		void update() {
			StewardScreen screen = StewardScreen.this;
			QuestView quest = screen.selectedQuest();
			this.stack = ItemStack.EMPTY;
			List<Component> lines = new ArrayList<>();
			if (screen.selected == LEVEL_UP && screen.canLevelUp()) {
				this.stack = new ItemStack(Items.BELL);
				this.action = StewardScreenSync.Action.START_LEVEL_UP;
				lines.add(Component.translatable("superawesomecraft.steward.level_up_take", screen.info.level() + 1));
			} else if (quest != null && quest.map()) {
				this.stack = new ItemStack(quest.campMap() ? Items.ABANDONED_CAMP_MAP : Items.FILLED_MAP);
				this.action = StewardScreenSync.Action.MAP;
				lines.add(Component.translatable("superawesomecraft.steward.offer.map_take"));
			} else if (quest != null && screen.giving(quest) > 0) {
				this.stack = emeralds(quest.payNow());
				this.action = StewardScreenSync.Action.HAND_IN;
				lines.add(Component.translatable("superawesomecraft.steward.offer.take", screen.giving(quest), quest.payNow()));
				lines.add(Component.translatable("superawesomecraft.steward.offer.bonus").withStyle(ChatFormatting.GRAY));
			}
			this.active = !this.stack.isEmpty();
			this.setMessage(lines.isEmpty() ? CommonComponents.EMPTY : lines.getFirst());
			this.setTooltip(lines.isEmpty() ? null : tooltip(lines));
		}

		@Override
		public void onPress(InputWithModifiers input) {
			StewardScreen.this.send(this.action, this.action == StewardScreenSync.Action.START_LEVEL_UP ? 0 : StewardScreen.this.selected);
		}

		/** Slots don't click. */
		@Override
		public void playDownSound(SoundManager soundManager) {
		}

		@Override
		protected void handleCursor(GuiGraphicsExtractor graphics) {
			if (this.active) {
				super.handleCursor(graphics);
			}
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			String count = this.action == StewardScreenSync.Action.HAND_IN && this.active
				? Integer.toString(Objects.requireNonNull(StewardScreen.this.selectedQuest()).payNow()) : null;
			VanillaUi.slotItem(graphics, StewardScreen.this.font, this.stack, count, this.getX(), this.getY(), this.isHighlighted());
		}
	}

	/** Swaps the picked quest for a new one, for a fee, on the second click. */
	private final class Reroll extends Button {
		private int armedUntil;

		Reroll(int x, int y) {
			super(x, y, 20, 20, Component.translatable("superawesomecraft.steward.reroll"), button -> {}, DEFAULT_NARRATION);
		}

		private boolean armed() {
			return StewardScreen.this.ticks < this.armedUntil;
		}

		void disarm() {
			this.armedUntil = 0;
			this.update();
		}

		void update() {
			StewardScreen screen = StewardScreen.this;
			QuestView quest = screen.selectedQuest();
			this.setVisible(quest != null);
			if (quest == null) {
				return;
			}
			int fee = screen.info.rerollFee();
			this.active = screen.minecraft.player.getInventory().countItem(Items.EMERALD) >= fee;
			List<Component> lines = new ArrayList<>();
			lines.add(this.getMessage());
			lines.add(Component.translatable("superawesomecraft.steward.reroll.fee", fee).withStyle(this.active ? ChatFormatting.GRAY : ChatFormatting.RED));
			if (quest.started()) {
				lines.add(Component.translatable("superawesomecraft.steward.reroll.started").withStyle(ChatFormatting.RED));
			}
			if (this.armed()) {
				lines.add(Component.translatable("superawesomecraft.steward.reroll.confirm").withStyle(ChatFormatting.YELLOW));
			}
			this.setTooltip(tooltip(lines));
		}

		@Override
		public void onPress(InputWithModifiers input) {
			if (this.armed()) {
				StewardScreen.this.send(StewardScreenSync.Action.REROLL, StewardScreen.this.selected);
				this.disarm();
			} else {
				this.armedUntil = StewardScreen.this.ticks + CONFIRM_TICKS;
				this.update();
			}
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			this.extractDefaultSprite(graphics);
			if (this.armed()) {
				graphics.blitSprite(GuiPipeline.TEXTURED, CONFIRM_ICON, this.getX() + 1, this.getY() + 1, 18, 18);
			} else {
				graphics.blitSprite(GuiPipeline.TEXTURED, REROLL_ICON, this.getX() + 3, this.getY() + 3, 14, 14,
					this.active ? VanillaUi.WHITE : VanillaUi.DISABLED);
			}
		}
	}
}
