package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.enchanting.Cost;
import com.superawesomestuff.craft.enchanting.EnchantRules;
import com.superawesomestuff.craft.enchanting.SlotEnchantingMenu;
import com.superawesomestuff.craft.enchanting.SlotUpgrade;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/**
 * The Season 1 enchanting table's screen (docs/season-1/enchanting/README.md#the-table): vanilla's book over the item, and
 * what the item can have as a scrolling list of vanilla's enchantment buttons.
 */
public class SlotEnchantingScreen extends AbstractContainerScreen<SlotEnchantingMenu> {
	private static final int WIDTH = 256;
	private static final int HEIGHT = 222;
	private static final int LEFT_CENTRE = SlotEnchantingMenu.ITEM_X + 8;
	private static final int LIST_X = 71;
	private static final int LIST_Y = 9;
	private static final int ROW_W = 161;
	private static final int ROW_H = 19;
	private static final int LIST_H = 6 * ROW_H;
	private static final int BUTTON_X = 8;
	private static final int BUTTON_Y = 102;
	private static final int BUTTON_W = 58;
	private static final int CROSS = 14;

	/** Vanilla's colours for its enchantment buttons: text under the mouse, and the level. */
	private static final int TEXT_LIT = 0xFFFFFF80;
	private static final int LEVEL = 0xFF80FF20;

	private static final Identifier ROW = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot");
	private static final Identifier ROW_LIT = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot_highlighted");
	private static final Identifier ROW_OFF = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot_disabled");
	private static final int ROW_SPRITE_W = 108;
	private static final Identifier CROSS_SPRITE = Identifier.withDefaultNamespace("widget/cross_button");
	private static final Identifier CROSS_LIT = Identifier.withDefaultNamespace("widget/cross_button_highlighted");
	private static final Identifier DONE = Identifier.withDefaultNamespace("container/beacon/confirm");
	private static final Identifier BOOK_TEXTURE = Identifier.withDefaultNamespace("textures/entity/enchantment/enchanting_table_book.png");
	private static final List<Identifier> EMPTY_ITEM_ICONS = List.of(
		Identifier.withDefaultNamespace("container/slot/sword"), Identifier.withDefaultNamespace("container/slot/pickaxe"),
		Identifier.withDefaultNamespace("container/slot/chestplate"), Identifier.withDefaultNamespace("container/slot/shield"));

	/** One thing the table can do to the item. {@code key} identifies it while the item changes. */
	private record Entry(Object key, @Nullable Holder<Enchantment> enchantment, int registryId, @Nullable SlotUpgrade upgrade, int level,
		EnchantRules.Check add, EnchantRules.@Nullable Check remove) {
		/** Whether the item has none of it and can't have it now. */
		boolean locked() {
			return !this.add.ok() && this.level == 0;
		}

		boolean done() {
			return this.add.status() == EnchantRules.Status.MAX_LEVEL || this.add.status() == EnchantRules.Status.ALREADY_APPLIED;
		}

		Component name() {
			return this.upgrade != null ? Component.translatable("superawesomecraft.enchanting.add_slot", this.upgrade.title())
				: this.enchantment.value().description();
		}
	}

	/** A material a selected entry still needs, shown in an empty material slot. */
	private record Missing(ItemStack stack, int count) {
	}

	private final CyclingSlotBackground emptyItemIcon = new CyclingSlotBackground(SlotEnchantingMenu.ITEM_SLOT);
	private final List<Row> rows = new ArrayList<>();
	private @Nullable ScrollableLayout list;
	private @Nullable Button enchantButton;
	private @Nullable Object selectedKey;
	private ItemStack lastItem = ItemStack.EMPTY;
	private final SecondClick removal = new SecondClick();
	private int ticks;
	private int readyAt;
	private final Book book = new Book();

	public SlotEnchantingScreen(SlotEnchantingMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.inventoryLabelX = SlotEnchantingMenu.INVENTORY_X;
		this.inventoryLabelY = SlotEnchantingMenu.INVENTORY_Y - 12;
	}

	@Override
	protected void init() {
		super.init();
		this.book.model = new BookModel(this.minecraft.getEntityModels().bakeLayer(ModelLayers.BOOK));
		// The table plays its own sound.
		this.enchantButton = this.addRenderableWidget(new SinglePressButton(this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, BUTTON_W, 20,
			Component.translatable("superawesomecraft.enchanting.button.enchant"), button -> this.enchant()) {
			@Override
			public void playDownSound(SoundManager soundManager) {
			}
		});
		this.enchantButton.setTabOrderGroup(6);
		this.listEntries(this.entries(), this.list == null ? 0 : this.list.getScrollAmount());
		this.updateButton();
	}

	@Override
	protected void updateSlotWidgets() {
		List<SlotWidget> widgets = new ArrayList<>();
		for (Slot slot : this.menu.slots) {
			widgets.add(new SlotWidget(slot, this.minecraft, WIDTH, this.leftPos, this.topPos,
				SlotWidget.defaultTooltipWithCustomEmpty(this.minecraft, this::emptySlotTooltip)));
		}
		this.setSlotWidgets(widgets);
	}

	private @Nullable Tooltip emptySlotTooltip(Slot slot) {
		if (slot.index == SlotEnchantingMenu.ITEM_SLOT) {
			return Tooltip.create(Component.translatable("superawesomecraft.enchanting.hint"));
		}
		if (slot.index > SlotEnchantingMenu.LAST_MATERIAL_SLOT) {
			return null;
		}
		Missing missing = this.missingIn(slot.index);
		return missing != null ? Tooltip.createForItem(Screen.getTooltipFromItem(this.minecraft, missing.stack), missing.stack)
			: Tooltip.create(Component.translatable("superawesomecraft.enchanting.material_slot"));
	}

	private List<Entry> entries() {
		List<Entry> entries = new ArrayList<>();
		ItemStack item = this.menu.item();
		if (item.isEmpty()) {
			return entries;
		}
		Registry<Enchantment> registry = this.minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		List<Holder<Enchantment>> options = EnchantRules.options(item, registry);
		options.sort(Comparator.comparing(h -> h.value().description().getString()));
		for (Holder<Enchantment> enchantment : options) {
			int level = EnchantRules.enchantments(item).getLevel(enchantment);
			entries.add(new Entry(Objects.requireNonNull(EnchantRules.id(enchantment)), enchantment, registry.getId(enchantment.value()), null, level,
				EnchantRules.checkAddLevel(item, enchantment), level > 0 ? EnchantRules.checkRemove(item, enchantment) : null));
		}
		for (SlotUpgrade upgrade : SlotUpgrade.values()) {
			entries.add(new Entry(upgrade, null, -1, upgrade, EnchantRules.hasUpgrade(item, upgrade) ? 1 : 0, EnchantRules.checkUpgrade(item, upgrade), null));
		}
		return entries;
	}

	private List<Cost> costs(Entry entry) {
		return entry.enchantment != null && entry.add.ok() ? this.menu.addCosts(entry.enchantment, entry.add) : entry.add.costs();
	}

	private boolean usesBook(Entry entry) {
		return entry.enchantment != null && entry.add.ok() && this.menu.bookSlot(entry.enchantment) >= 0;
	}

	/** The level buying {@code entry} takes the enchantment to. */
	private int nextLevel(Entry entry) {
		return this.usesBook(entry) ? this.menu.bookTarget(entry.enchantment) : entry.level + 1;
	}

	/** Which bookshelves the entry's next level needs, if the table doesn't have them, or null. */
	private @Nullable Component missingShelves(Entry entry) {
		if (entry.enchantment == null || !entry.add.ok()) {
			return null;
		}
		int shelves = this.menu.missingShelves(entry.enchantment);
		int blazing = this.menu.missingBlazingShelves(entry.enchantment);
		if (shelves > 0 && blazing > 0) {
			return Component.translatable("superawesomecraft.enchanting.shelves_with_blazing", shelves, this.menu.shelves(), blazing, this.menu.blazingShelves());
		}
		return blazing > 0 ? Component.translatable("superawesomecraft.enchanting.blazing_shelves", blazing, this.menu.blazingShelves())
			: shelves > 0 ? Component.translatable("superawesomecraft.enchanting.shelves", shelves, this.menu.shelves()) : null;
	}

	/** How many of {@code cost} the player is short of, with the material slots and the inventory together. */
	private int shortOf(Cost cost) {
		if (this.minecraft.player.hasInfiniteMaterials()) {
			return 0;
		}
		Inventory inventory = this.minecraft.player.getInventory();
		int count = this.menu.materialCount(cost);
		for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
			if (cost.matches(inventory.getItem(i))) {
				count += inventory.getItem(i).getCount();
			}
		}
		return Math.max(0, cost.count() - count);
	}

	/** Why the material slots can't be filled with {@code costs}, or null. */
	private @Nullable Component paymentProblem(List<Cost> costs) {
		if (this.minecraft.player.hasInfiniteMaterials()) {
			return null;
		}
		if (costs.stream().anyMatch(cost -> this.shortOf(cost) > 0)) {
			return Component.translatable("superawesomecraft.enchanting.add_materials");
		}
		int stacks = 0;
		for (Cost cost : costs) {
			stacks += Mth.positiveCeilDiv(cost.count(), new ItemStack(cost.display()).getMaxStackSize());
		}
		int slots = 0;
		int books = 0;
		for (int i = SlotEnchantingMenu.FIRST_MATERIAL_SLOT; i <= SlotEnchantingMenu.LAST_MATERIAL_SLOT; i++) {
			slots++;
			books += this.menu.getSlot(i).getItem().is(Items.ENCHANTED_BOOK) ? 1 : 0;
		}
		if (stacks > slots) {
			return Component.translatable("superawesomecraft.enchanting.does_not_fit", slots);
		}
		return stacks > slots - books ? Component.translatable("superawesomecraft.enchanting.book_in_the_way") : null;
	}

	private @Nullable Entry selected() {
		for (Row row : this.rows) {
			if (row.entry.key.equals(this.selectedKey)) {
				return row.entry;
			}
		}
		return null;
	}

	/** What to show faded in the empty material slot {@code index}, if the selected entry is short of something. */
	private @Nullable Missing missingIn(int index) {
		Entry entry = this.selected();
		if (entry == null || this.menu.getSlot(index).hasItem()) {
			return null;
		}
		int empty = 0;
		for (int slot = SlotEnchantingMenu.FIRST_MATERIAL_SLOT; slot < index; slot++) {
			empty += this.menu.getSlot(slot).hasItem() ? 0 : 1;
		}
		List<Cost> short_ = this.costs(entry).stream().filter(cost -> this.shortOf(cost) > 0).toList();
		if (empty >= short_.size()) {
			return null;
		}
		Cost cost = short_.get(empty);
		return new Missing(new ItemStack(cost.display()), this.shortOf(cost));
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.ticks++;
		this.emptyItemIcon.tick(EMPTY_ITEM_ICONS);
		this.book.tick(this.menu.item());
		ItemStack item = this.menu.item();
		boolean otherItem = !ItemStack.isSameItem(item, this.lastItem);
		if (otherItem) {
			this.lastItem = item.copy();
			this.selectedKey = null;
		}
		List<Entry> entries = this.entries();
		if (!entries.stream().map(Entry::key).toList().equals(this.rows.stream().map(row -> row.entry.key).toList())) {
			this.listEntries(entries, otherItem ? 0 : this.list.getScrollAmount());
		}
		for (int i = 0; i < entries.size(); i++) {
			this.rows.get(i).update(entries.get(i));
		}
		this.updateButton();
	}

	private void listEntries(List<Entry> entries, double scrolled) {
		if (this.list != null) {
			this.list.visitWidgets(this::removeWidget);
		}
		this.rows.clear();
		LinearLayout layout = LinearLayout.vertical();
		for (Entry entry : entries) {
			this.rows.add(layout.addChild(new Row(entry)));
		}
		this.list = VanillaUi.wideListArea(this.minecraft, layout, ROW_W, LIST_H, ROW_H, this.leftPos + LIST_X, this.topPos + LIST_Y);
		this.list.setScrollAmount(scrolled);
		this.list.visitWidgets(this::addRenderableWidget);
	}

	private void updateButton() {
		Entry entry = this.selected();
		this.enchantButton.setMessage(Component.translatable(entry != null && entry.upgrade != null
			? "superawesomecraft.enchanting.button.add_slot" : "superawesomecraft.enchanting.button.enchant"));
		Component problem = this.menu.item().isEmpty() ? Component.translatable("superawesomecraft.enchanting.hint")
			: entry == null ? Component.translatable("superawesomecraft.enchanting.select") : this.problem(entry);
		if (problem == null) {
			problem = this.paymentProblem(this.costs(entry));
			if (problem == null && !this.menu.canPay(this.minecraft.player, this.costs(entry))) {
				problem = Component.translatable("superawesomecraft.enchanting.load_materials");
			}
		}
		this.enchantButton.active = problem == null && this.ticks >= this.readyAt;
		this.enchantButton.setTooltip(problem == null ? null : Tooltip.create(problem));
	}

	/** Why the entry can't be bought however much you pay, or null. */
	private @Nullable Component problem(Entry entry) {
		return entry.add.ok() ? this.missingShelves(entry) : Component.translatable(entry.add.status().translationKey());
	}

	private void send(int action, int argument) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, SlotEnchantingMenu.button(action, argument));
	}

	private void sendFill(Entry entry) {
		if (entry.upgrade != null) {
			this.send(SlotEnchantingMenu.ACTION_FILL_UPGRADE, entry.upgrade.ordinal());
		} else {
			this.send(SlotEnchantingMenu.ACTION_FILL_ENCHANTMENT, entry.registryId);
		}
	}

	private void select(Entry entry) {
		this.selectedKey = entry.key;
		this.removal.cancel();
		this.sendFill(entry);
		this.updateButton();
	}

	/** Buys the selected entry, then loads what its next level costs. */
	private void enchant() {
		Entry entry = this.selected();
		if (entry == null) {
			return;
		}
		if (entry.upgrade != null) {
			this.send(SlotEnchantingMenu.ACTION_UPGRADE, entry.upgrade.ordinal());
		} else {
			this.send(SlotEnchantingMenu.ACTION_ADD, entry.registryId);
		}
		this.sendFill(entry);
		this.readyAt = this.ticks + SinglePressButton.REST_TICKS;
		this.updateButton();
	}

	private boolean isConfirming(Entry entry) {
		return this.removal.isWaiting(entry.key, this.ticks);
	}

	private void remove(Entry entry) {
		if (this.paymentProblem(entry.remove.costs()) != null || !this.removal.click(entry.key, this.ticks)) {
			return;
		}
		this.send(SlotEnchantingMenu.ACTION_FILL_REMOVE, entry.registryId);
		this.send(SlotEnchantingMenu.ACTION_REMOVE, entry.registryId);
		Entry selected = this.selected();
		if (selected != null) {
			this.sendFill(selected);
		}
	}

	// For tests.

	/** The middle of the row of the enchantment called {@code name}, scrolled into view. */
	public int[] rowCenter(String name) {
		for (Row row : this.rows) {
			if (row.entry.name().getString().equals(name)) {
				return VanillaUi.centreInView(this.list, row);
			}
		}
		throw new IllegalArgumentException("No row called " + name);
	}

	/** The middle of the cross on the row of the enchantment called {@code name}. */
	public int[] crossCenter(String name) {
		int[] row = this.rowCenter(name);
		return new int[] {row[0] + ROW_W / 2 - 9, row[1]};
	}

	public int[] enchantCenter() {
		return VanillaUi.centre(this.enchantButton);
	}

	public boolean canEnchant() {
		return this.enchantButton.active;
	}

	// Drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		VanillaUi.panel(graphics, x, y, WIDTH, HEIGHT);
		VanillaUi.slots(graphics, this.menu.slots, x, y);
		VanillaUi.darkBox(graphics, x + LIST_X - 1, y + LIST_Y - 1, ROW_W + 2, LIST_H + 2);
		VanillaUi.scrollGroove(graphics, x + LIST_X + ROW_W + 2, y + LIST_Y - 1, LIST_H + 2);
		this.book.extract(graphics, x + LEFT_CENTRE - 19, y + 16);
		this.emptyItemIcon.extractRenderState(this.menu, graphics, x, y);
		for (int i = SlotEnchantingMenu.FIRST_MATERIAL_SLOT; i <= SlotEnchantingMenu.LAST_MATERIAL_SLOT; i++) {
			Missing missing = this.missingIn(i);
			if (missing != null) {
				Slot slot = this.menu.getSlot(i);
				VanillaUi.ghostItem(graphics, this.font, missing.stack, missing.count, x + slot.x, y + slot.y);
			}
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		ItemStack item = this.menu.item();
		if (item.isEmpty()) {
			int y = LIST_Y + LIST_H / 2 - 9;
			for (var line : this.font.split(Component.translatable("superawesomecraft.enchanting.hint"), ROW_W - 30)) {
				graphics.centeredText(this.font, line, LIST_X + ROW_W / 2, y, VanillaUi.DISABLED);
				y += 9;
			}
			return;
		}
		VanillaUi.centredLabel(graphics, this.font,
			Component.translatable("superawesomecraft.enchanting.slots", EnchantRules.usedSlots(item), EnchantRules.totalSlots(item)),
			LEFT_CENTRE, SlotEnchantingMenu.ITEM_Y + 19, 60, VanillaUi.LABEL);
	}

	/** An enchantment or slot upgrade, on vanilla's enchantment button. */
	private final class Row extends Button {
		private Entry entry;
		private boolean overCross;

		Row(Entry entry) {
			super(0, 0, ROW_W, ROW_H, entry.name(), button -> {}, DEFAULT_NARRATION);
			this.update(entry);
		}

		void update(Entry entry) {
			this.entry = entry;
			this.active = !entry.locked();
			this.overCross &= entry.remove != null;
			this.setTooltip(this.overCross ? this.removeTooltip() : this.tooltip());
		}

		private int crossX() {
			return this.getRight() - CROSS - 3;
		}

		private boolean isOverCross(double x, double y) {
			return this.entry.remove != null && x >= this.crossX() && x < this.crossX() + CROSS && y >= this.getY() + 2 && y < this.getY() + 2 + CROSS;
		}

		private boolean isSelected() {
			return this.entry.key.equals(SlotEnchantingScreen.this.selectedKey);
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			if (this.isOverCross(event.x(), event.y())) {
				SlotEnchantingScreen.this.remove(this.entry);
			} else {
				SlotEnchantingScreen.this.select(this.entry);
			}
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (!this.isActive()) {
				return false;
			}
			if (this.entry.remove != null && event.key() == InputConstants.KEY_DELETE) {
				if (event.repeat()) {
					return true;
				}
				SlotEnchantingScreen.this.remove(this.entry);
			} else if (event.isSelection()) {
				SlotEnchantingScreen.this.select(this.entry);
			} else {
				return false;
			}
			this.playDownSound(SlotEnchantingScreen.this.minecraft.getSoundManager());
			return true;
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			int x = this.getX();
			int y = this.getY();
			boolean lit = this.isActive() && (this.isHighlighted() || this.isSelected());
			boolean off = this.entry.locked() || SlotEnchantingScreen.this.missingShelves(this.entry) != null;
			Identifier sprite = lit ? ROW_LIT : off ? ROW_OFF : ROW;
			// Vanilla's button is 108 wide: its left part, repeated as needed, then its right half.
			int left = ROW_W - ROW_SPRITE_W / 2;
			for (int at = 0; at < left; at += ROW_SPRITE_W - 2) {
				int w = Math.min(ROW_SPRITE_W - 2, left - at);
				graphics.blitSprite(GuiPipeline.TEXTURED, sprite, ROW_SPRITE_W, ROW_H, at == 0 ? 0 : 1, 0, x + at, y, w, ROW_H);
			}
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, ROW_SPRITE_W, ROW_H, ROW_SPRITE_W / 2, 0, x + left, y, ROW_SPRITE_W / 2, ROW_H);
			if (this.isSelected()) {
				graphics.outline(x, y, ROW_W, ROW_H, VanillaUi.WHITE);
			}

			int textX = x + 21;
			if (this.entry.done()) {
				graphics.blitSprite(GuiPipeline.TEXTURED, DONE, x + 1, y + 1, 18, 18);
			} else {
				int iconX = x + 3;
				if (SlotEnchantingScreen.this.usesBook(this.entry)) {
					graphics.fakeItem(new ItemStack(Items.ENCHANTED_BOOK), iconX, y + 1);
					iconX += 18;
				}
				for (Cost cost : SlotEnchantingScreen.this.costs(this.entry)) {
					ItemStack stack = new ItemStack(cost.display());
					graphics.fakeItem(stack, iconX, y + 1);
					graphics.itemDecorations(SlotEnchantingScreen.this.font, stack, iconX, y + 1,
						(SlotEnchantingScreen.this.shortOf(cost) == 0 ? "" : ChatFormatting.RED.toString()) + cost.count());
					iconX += 18;
				}
				textX = Math.max(textX, iconX + 2);
			}

			int right = this.getRight() - 3;
			if (this.entry.remove != null) {
				boolean confirming = SlotEnchantingScreen.this.isConfirming(this.entry);
				boolean payable = SlotEnchantingScreen.this.paymentProblem(this.entry.remove.costs()) == null;
				this.overCross = this.isHovered() && this.isOverCross(graphics.mouseX(), graphics.mouseY());
				graphics.blitSprite(GuiPipeline.TEXTURED, payable && (this.overCross || confirming) ? CROSS_LIT : CROSS_SPRITE, this.crossX(), y + 2, CROSS, CROSS,
					confirming ? 0xFFFF6060 : payable ? VanillaUi.WHITE : 0xFF808080);
				right = this.crossX() - 3;
			} else {
				this.overCross = false;
			}
			if (this.entry.enchantment != null && this.entry.level > 0 && this.entry.enchantment.value().getMaxLevel() > 1) {
				Component level = VanillaUi.numeral(this.entry.level);
				right -= SlotEnchantingScreen.this.font.width(level);
				graphics.text(SlotEnchantingScreen.this.font, level, right, y + 6, LEVEL);
				right -= 4;
			}
			int color = lit ? TEXT_LIT : off ? VanillaUi.DISABLED : VanillaUi.WHITE;
			VanillaUi.slidingText(graphics, this, this.entry.name().copy().withColor(color & 0xFFFFFF), textX, right);
		}

		private Tooltip tooltip() {
			List<Component> lines = new ArrayList<>();
			Entry entry = this.entry;
			if (entry.enchantment != null) {
				lines.add(Enchantment.getFullname(entry.enchantment, entry.add.ok() ? SlotEnchantingScreen.this.nextLevel(entry) : Math.max(1, entry.level)));
				Identifier id = EnchantRules.id(entry.enchantment);
				Component description = Component.translatableWithFallback("superawesomecraft.enchanting.desc." + id.getNamespace() + "." + id.getPath(), "");
				if (!description.getString().isEmpty()) {
					lines.add(description.copy().withStyle(ChatFormatting.GRAY));
				}
			} else {
				lines.add(entry.name());
				lines.add(Component.translatable("superawesomecraft.enchanting.upgrade_detail").withStyle(ChatFormatting.GRAY));
			}
			lines.add(CommonComponents.EMPTY);
			if (SlotEnchantingScreen.this.usesBook(entry)) {
				lines.add(Component.translatable("superawesomecraft.enchanting.book").withStyle(ChatFormatting.GRAY));
			}
			SlotEnchantingScreen.this.addCostLines(lines, SlotEnchantingScreen.this.costs(entry));
			Component problem = SlotEnchantingScreen.this.problem(entry);
			if (problem != null) {
				lines.add(problem.copy().withStyle(entry.done() ? ChatFormatting.GREEN : ChatFormatting.RED));
			}
			if (entry.remove != null && SlotEnchantingScreen.this.minecraft.getLastInputType().isKeyboard()) {
				lines.add(Component.translatable(SlotEnchantingScreen.this.isConfirming(entry) ? "superawesomecraft.enchanting.remove_key_confirm"
					: "superawesomecraft.enchanting.remove_key").withStyle(ChatFormatting.GRAY));
				SlotEnchantingScreen.this.addCostLines(lines, entry.remove.costs());
				Component removeProblem = SlotEnchantingScreen.this.paymentProblem(entry.remove.costs());
				if (removeProblem != null) {
					lines.add(removeProblem.copy().withStyle(ChatFormatting.RED));
				}
			}
			return Tooltip.create(CommonComponents.joinLines(lines));
		}

		private Tooltip removeTooltip() {
			List<Component> lines = new ArrayList<>();
			lines.add(Component.translatable("superawesomecraft.enchanting.remove", this.entry.name()));
			SlotEnchantingScreen.this.addCostLines(lines, this.entry.remove.costs());
			Component problem = SlotEnchantingScreen.this.paymentProblem(this.entry.remove.costs());
			if (problem != null) {
				lines.add(problem.copy().withStyle(ChatFormatting.RED));
				return Tooltip.create(CommonComponents.joinLines(lines));
			}
			lines.add(SlotEnchantingScreen.this.isConfirming(this.entry) ? Component.translatable("superawesomecraft.enchanting.remove_confirm").withStyle(ChatFormatting.YELLOW)
				: Component.translatable("superawesomecraft.enchanting.remove_lost").withStyle(ChatFormatting.GRAY));
			return Tooltip.create(CommonComponents.joinLines(lines));
		}
	}

	private void addCostLines(List<Component> lines, List<Cost> costs) {
		for (Cost cost : costs) {
			lines.add(Component.translatable("superawesomecraft.enchanting.cost", cost.count(), new ItemStack(cost.display()).getHoverName())
				.withStyle(this.shortOf(cost) == 0 ? ChatFormatting.GRAY : ChatFormatting.RED));
		}
	}

	/** Vanilla's enchanting table book: open while there's an item, and turning its pages when the item changes. */
	private static final class Book {
		private final RandomSource random = RandomSource.create();
		private @Nullable BookModel model;
		private ItemStack last = ItemStack.EMPTY;
		private float flip;
		private float lastFlip;
		private float flipTarget;
		private float flipSpeed;
		private float open;
		private float lastOpen;

		void tick(ItemStack item) {
			if (!ItemStack.matches(item, this.last)) {
				this.last = item.copy();
				do {
					this.flipTarget += this.random.nextInt(4) - this.random.nextInt(4);
				} while (Math.abs(this.flip - this.flipTarget) <= 1.0F);
			}
			this.lastFlip = this.flip;
			this.lastOpen = this.open;
			this.open = Math.clamp(this.open + (item.isEmpty() ? -0.2F : 0.2F), 0.0F, 1.0F);
			float step = Math.clamp((this.flipTarget - this.flip) * 0.4F, -0.2F, 0.2F);
			this.flipSpeed += (step - this.flipSpeed) * 0.9F;
			this.flip += this.flipSpeed;
		}

		void extract(GuiGraphicsExtractor graphics, int x, int y) {
			float partial = graphics.partialTicks();
			graphics.book(this.model, BOOK_TEXTURE, 40.0F, Mth.lerp(partial, this.lastOpen, this.open), Mth.lerp(partial, this.lastFlip, this.flip),
				x, y, x + 38, y + 31);
		}
	}
}
