package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.build.BenchMenu;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Action;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Entry;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Material;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ItemTabButton;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The Builder's Bench (docs/season-1/villages/README.md#the-builder), laid out like a villager's trade screen: the
 * buildings of the biome tab on top down the left, the picked one in 3D on the right, and a blueprint in, drawn
 * blueprint out, above your inventory.
 */
public class BenchScreen extends AbstractContainerScreen<BenchMenu> {
	private static final int WIDTH = 276;
	private static final int HEIGHT = 206;
	/** How far the biome tabs stick out above the panel. */
	private static final int TAB_ROOM = 28;
	private static final int LIST_X = 5;
	private static final int LIST_Y = 18;
	private static final int LIST_H = 179;
	private static final int PREVIEW_X = 104;
	private static final int PREVIEW_Y = 18;
	private static final int INFO_X = 190;
	private static final int INFO_W = 80;
	private static final int MATERIALS_Y = PREVIEW_Y + 20;
	private static final int MATERIAL_COLUMNS = 4;
	private static final int MATERIAL_CELLS = 8;

	/** A tab per biome. Its buildings are the list on the left, so the tab itself holds nothing. */
	private record Biome(String key, Item icon) implements Tab {
		Component title() {
			return Component.translatable("superawesomecraft.builder.biome." + this.key);
		}

		@Override
		public void visitChildren(Consumer<AbstractWidget> childrenConsumer) {
		}

		@Override
		public void doLayout(ScreenRectangle screenRectangle) {
		}

		@Override
		public @Nullable Layout getLayout() {
			return null;
		}
	}

	private static final List<Biome> BIOMES = List.of(new Biome("plains", Items.GRASS_BLOCK), new Biome("desert", Items.SAND),
		new Biome("savanna", Items.ACACIA_SAPLING), new Biome("snowy", Items.SNOW_BLOCK), new Biome("taiga", Items.SPRUCE_SAPLING));

	private Biome biome = BIOMES.getFirst();
	private int ticks;
	private final BuildingPreview preview = new BuildingPreview();
	private final TabManager tabManager = new TabManager(widget -> {}, widget -> {}, tab -> this.showBiome((Biome) tab), tab -> {});
	private @Nullable TabNavigationBar tabs;
	private @Nullable ScrollableLayout list;
	/** The list's buttons by building id. */
	private final Map<String, Button> rows = new LinkedHashMap<>();

	public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.inventoryLabelX = BenchMenu.INVENTORY_X - 1;
		this.inventoryLabelY = BenchMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		// Centre the panel and its tabs together.
		this.topPos = (this.height - HEIGHT - TAB_ROOM) / 2 + TAB_ROOM;
		this.updateSlotWidgets();
		this.titleLabelX = 100 + (WIDTH - 100 - this.font.width(this.title)) / 2;

		TabNavigationBar.Builder builder = TabNavigationBar.builder(this.tabManager, this.leftPos, this.topPos - TAB_ROOM, WIDTH, 32,
			LinearLayout.Orientation.HORIZONTAL).spacing(1).name(Component.translatable("superawesomecraft.builder.biomes"));
		for (int i = 0; i < BIOMES.size(); i++) {
			Biome tab = BIOMES.get(i);
			String sprite = "container/creative_inventory/tab_top_%s_" + (i + 1);
			builder.addTabToGroup(TabNavigationBar.Align.LEFT_OR_TOP, ItemTabButton.builder(this.tabManager, tab, new WidgetSprites(
					Identifier.withDefaultNamespace(sprite.formatted("unselected")), Identifier.withDefaultNamespace(sprite.formatted("selected"))))
				.size(26, 32).icon(new ItemStack(tab.icon())).iconYOffset(1).message(tab.title()).build(), tab);
		}
		this.tabs = this.addWidget(builder.build());
		this.tabs.selectTab(BIOMES.indexOf(this.biome), false);
		this.showBiome(this.biome);

		this.preview.setPosition(this.leftPos + PREVIEW_X, this.topPos + PREVIEW_Y);
		this.addRenderableWidget(this.preview);
	}

	@Override
	protected void updateSlotWidgets() {
		List<SlotWidget> widgets = new ArrayList<>();
		Tooltip empty = Tooltip.create(Component.translatable("superawesomecraft.builder.bench_slot"));
		for (Slot slot : this.menu.slots) {
			widgets.add(new SlotWidget(slot, this.minecraft, WIDTH, this.leftPos, this.topPos,
				SlotWidget.defaultTooltipWithCustomEmpty(this.minecraft, at -> at.index == BenchMenu.INPUT ? empty : null)));
		}
		this.setSlotWidgets(widgets);
	}

	private void showBiome(Biome biome) {
		double scrolled = biome == this.biome && this.list != null ? this.list.getScrollAmount() : 0;
		this.biome = biome;
		if (this.list != null) {
			this.list.visitWidgets(this::removeWidget);
		}
		this.rows.clear();
		LinearLayout layout = LinearLayout.vertical();
		for (Entry entry : this.menu.catalogue()) {
			if (entry.biome().equals(biome.key())) {
				Button row = Button.builder(Component.literal(entry.name()), button -> this.pick(entry)).size(VanillaUi.ROW_W, VanillaUi.ROW_H).build();
				row.setOverrideRenderHighlightedSprite(() -> row.isHighlighted() || this.selected().equals(entry.id()));
				this.rows.put(entry.id(), layout.addChild(row));
			}
		}
		this.list = VanillaUi.tradeListArea(this.minecraft, layout, LIST_H, this.leftPos + LIST_X, this.topPos + LIST_Y);
		this.list.setScrollAmount(scrolled);
		this.list.visitWidgets(this::addRenderableWidget);
	}

	private void pick(Entry entry) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.menu.catalogue().indexOf(entry));
	}

	private @Nullable Entry selectedEntry() {
		int index = this.menu.selected();
		return index < 0 || index >= this.menu.catalogue().size() ? null : this.menu.catalogue().get(index);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		String selected = this.selected();
		this.preview.show(selected);
		if (!selected.isEmpty() && !this.preview.ready() && this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(BuilderScreenSync.BENCH, Action.PREVIEW, selected));
		}
		this.ticks++;
	}

	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY) {
		return super.hasClickedOutside(mouseX, mouseY) && (this.tabs == null || !this.tabs.isMouseOver(mouseX, mouseY));
	}

	// For tests.

	/** The picked building's id, or "". */
	public String selected() {
		Entry entry = this.selectedEntry();
		return entry == null ? "" : entry.id();
	}

	public boolean previewReady() {
		return this.preview.ready();
	}

	public float yaw() {
		return this.preview.yaw();
	}

	public int[] biomeCenter(String key) {
		for (GuiEventListener child : this.tabs.children()) {
			if (child instanceof TabButton button && button.tab() instanceof Biome tab && tab.key().equals(key)) {
				return VanillaUi.centre(button);
			}
		}
		return null;
	}

	/** The middle of a building's row, scrolled into view, or null if it's in another biome. */
	public int[] rowCenter(String id) {
		Button row = this.rows.get(id);
		return row == null ? null : VanillaUi.centreInView(this.list, row);
	}

	public int[] previewCenter() {
		return VanillaUi.centre(this.preview);
	}

	/** The middle of menu slot {@code index} (0 the blueprint in, 1 the drawn blueprint out, then the inventory). */
	public int[] slotCenter(int index) {
		Slot slot = this.menu.slots.get(index);
		return new int[] {this.leftPos + slot.x + 8, this.topPos + slot.y + 8};
	}

	// Drawing

	private void extractTabs(GuiGraphicsExtractor graphics, boolean selected) {
		for (GuiEventListener child : this.tabs.children()) {
			if (child instanceof TabButton button && button.isSelected() == selected) {
				button.extractRenderState(graphics);
			}
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		this.extractTabs(graphics, false);
		VanillaUi.panel(graphics, x, y, WIDTH, HEIGHT);
		this.extractTabs(graphics, true);
		VanillaUi.tradeList(graphics, x + LIST_X - 1, y + LIST_Y - 1, LIST_H + 3);
		VanillaUi.slots(graphics, this.menu.slots.stream().filter(slot -> slot.index != BenchMenu.OUTPUT).toList(), x, y);
		VanillaUi.resultSlot(graphics, x + BenchMenu.OUTPUT_X, y + BenchMenu.SLOT_Y);
		VanillaUi.arrow(graphics, x + 173, y + BenchMenu.SLOT_Y + 1);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		VanillaUi.centredLabel(graphics, this.font, Component.translatable("superawesomecraft.builder.buildings"), 53, 6, VanillaUi.ROW_W, VanillaUi.LABEL);
		Entry entry = this.selectedEntry();
		if (entry == null) {
			VanillaUi.paragraph(graphics, this.font, Component.translatable("superawesomecraft.builder.bench_how"), INFO_X, PREVIEW_Y, INFO_W,
				PREVIEW_Y + BuildingPreview.HEIGHT, VanillaUi.SUBTLE);
			return;
		}
		graphics.text(this.font, VanillaUi.fit(this.font, Component.literal(entry.name()), INFO_W), INFO_X, PREVIEW_Y, VanillaUi.LABEL, false);
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.size", entry.sizeX(), entry.sizeZ(), entry.sizeY()), INFO_X, PREVIEW_Y + 10, VanillaUi.SUBTLE, false);
		List<Material> materials = entry.materials();
		int shown = materials.size() > MATERIAL_CELLS ? MATERIAL_CELLS - 1 : materials.size();
		for (int i = 0; i < shown; i++) {
			ItemStack stack = new ItemStack(materials.get(i).item());
			int cellX = INFO_X + i % MATERIAL_COLUMNS * 20;
			int cellY = MATERIALS_Y + i / MATERIAL_COLUMNS * 18;
			graphics.fakeItem(stack, cellX, cellY);
			graphics.itemDecorations(this.font, stack, cellX, cellY, Integer.toString(materials.get(i).count()));
		}
		if (shown < materials.size()) {
			graphics.text(this.font, "+" + (materials.size() - shown), INFO_X + (MATERIAL_COLUMNS - 1) * 20 + 2, MATERIALS_Y + 23, VanillaUi.SUBTLE, false);
		}
		if (this.isHovering(INFO_X, MATERIALS_Y, INFO_W, 36, graphics.mouseX(), graphics.mouseY())) {
			graphics.setTooltipForNextFrame(this.font, materialLines(entry), Optional.empty(), graphics.mouseX(), graphics.mouseY());
		}
	}

	private static List<Component> materialLines(Entry entry) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("superawesomecraft.builder.materials"));
		for (Material material : entry.materials()) {
			lines.add(Component.translatable("superawesomecraft.builder.material", material.count(), new ItemStack(material.item()).getHoverName())
				.withStyle(ChatFormatting.GRAY));
		}
		return lines;
	}
}
