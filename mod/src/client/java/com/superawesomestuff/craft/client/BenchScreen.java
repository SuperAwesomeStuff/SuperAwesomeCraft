package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.village.build.BenchMenu;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Action;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Entry;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Material;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Builder's Bench (docs/season-1/villages/README.md#the-builder), laid out like a villager's trade screen: the
 * buildings of the biome tab on top down the left, the picked one in 3D on the right, and a blueprint in, drawn
 * blueprint out, above your inventory.
 */
public class BenchScreen extends AbstractContainerScreen<BenchMenu> {
	private static final int WIDTH = 276;
	private static final int HEIGHT = 194;
	/** Room above the panel for the biome tabs. */
	private static final int TAB_ROOM = 28;
	private static final String[] BIOMES = {"plains", "desert", "savanna", "snowy", "taiga"};
	private static final ItemStack[] BIOME_ICONS = {new ItemStack(Items.GRASS_BLOCK), new ItemStack(Items.SAND), new ItemStack(Items.ACACIA_SAPLING),
		new ItemStack(Items.SNOW_BLOCK), new ItemStack(Items.SPRUCE_SAPLING)};
	private static final int LIST_X = 5;
	private static final int LIST_Y = 18;
	private static final int PREVIEW_X = 104;
	private static final int PREVIEW_Y = 18;
	private static final int PREVIEW_W = 80;
	private static final int PREVIEW_H = 56;
	private static final int INFO_X = 190;

	private String biome = BIOMES[0];
	private int scroll;
	private int ticks;
	private final BuilderUi.Turn turn = new BuilderUi.Turn();

	public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.inventoryLabelX = BenchMenu.INVENTORY_X;
		this.inventoryLabelY = BenchMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		// Centre the panel and its tabs together.
		this.topPos = (this.height - HEIGHT - TAB_ROOM) / 2 + TAB_ROOM;
		// Slots are widgets placed at init from 26.4, so place them again at the new height.
		this.updateSlotWidgets();
		this.titleLabelX = 100 + (WIDTH - 100 - this.font.width(this.title)) / 2;
		this.titleLabelY = 6;
	}

	// For tests.

	/** The picked building's id, or "". */
	public String selected() {
		int index = this.menu.selected();
		return index < 0 || index >= this.menu.catalogue().size() ? "" : this.menu.catalogue().get(index).id();
	}

	public boolean previewReady() {
		return BuilderUi.hasPreview(this.selected());
	}

	public float yaw() {
		return this.turn.yaw;
	}

	public int[] biomeCenter(String biome) {
		int i = java.util.Arrays.asList(BIOMES).indexOf(biome);
		return new int[] {this.tabX(i) + 13, this.topPos - 14};
	}

	public int[] rowCenter(String id) {
		List<Entry> shown = this.shown();
		for (int i = 0; i < BuilderUi.ROWS && i + this.scroll < shown.size(); i++) {
			if (shown.get(i + this.scroll).id().equals(id)) {
				return new int[] {this.leftPos + LIST_X + BuilderUi.ROW_W / 2, this.topPos + LIST_Y + i * BuilderUi.ROW_H + BuilderUi.ROW_H / 2};
			}
		}
		return null;
	}

	public int[] previewCenter() {
		return new int[] {this.leftPos + PREVIEW_X + PREVIEW_W / 2, this.topPos + PREVIEW_Y + PREVIEW_H / 2};
	}

	/** The middle of menu slot {@code index} (0 the blueprint in, 1 the drawn blueprint out, then the inventory). */
	public int[] slotCenter(int index) {
		Slot slot = this.menu.slots.get(index);
		return new int[] {this.leftPos + slot.x + 8, this.topPos + slot.y + 8};
	}

	private int tabX(int i) {
		return this.leftPos + 4 + i * 27;
	}

	private List<Entry> shown() {
		return this.menu.catalogue().stream().filter(entry -> entry.biome().equals(this.biome)).toList();
	}

	private Entry selectedEntry() {
		int index = this.menu.selected();
		return index < 0 || index >= this.menu.catalogue().size() ? null : this.menu.catalogue().get(index);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		String selected = this.selected();
		if (!selected.isEmpty() && !BuilderUi.hasPreview(selected) && this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(BuilderScreenSync.BENCH, Action.PREVIEW, selected));
		}
		this.ticks++;
	}

	// Drawing

	private void tab(GuiGraphicsExtractor graphics, int i, boolean selected) {
		int x = this.tabX(i);
		int y = this.topPos - 28;
		graphics.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(
			"container/creative_inventory/tab_top_" + (selected ? "selected_" : "unselected_") + (i + 1)), x, y, 26, 32);
		graphics.item(BIOME_ICONS[i], x + 5, y + (selected ? 9 : 10));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		float a = graphics.partialTicks();
		int x = this.leftPos;
		int y = this.topPos;
		for (int i = 0; i < BIOMES.length; i++) {
			if (!BIOMES[i].equals(this.biome)) {
				this.tab(graphics, i, false);
			}
		}
		VillageUi.panel(graphics, x, y, WIDTH, HEIGHT);
		this.tab(graphics, java.util.Arrays.asList(BIOMES).indexOf(this.biome), true);
		for (int i = 0; i < BIOMES.length; i++) {
			if (VillageUi.hovering(mouseX, mouseY, this.tabX(i), y - 28, 26, 28)) {
				graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.builder.biome." + BIOMES[i]), mouseX, mouseY);
			}
		}
		for (Slot slot : this.menu.slots) {
			VillageUi.inset(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18, VillageUi.SLOT);
		}
		graphics.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace("container/furnace/burn_progress"), x + 174, y + BenchMenu.SLOT_Y, 24, 16);
		Component label = Component.translatable("superawesomecraft.builder.buildings");
		graphics.text(this.font, label, x + LIST_X + (BuilderUi.ROW_W - this.font.width(label)) / 2, y + 6, VillageUi.TEXT, false);

		List<Entry> shown = this.shown();
		this.scroll = Math.max(0, Math.min(this.scroll, shown.size() - BuilderUi.ROWS));
		int selected = this.menu.selected();
		for (int i = 0; i < BuilderUi.ROWS && i + this.scroll < shown.size(); i++) {
			Entry entry = shown.get(i + this.scroll);
			int rx = x + LIST_X;
			int ry = y + LIST_Y + i * BuilderUi.ROW_H;
			boolean over = VillageUi.hovering(mouseX, mouseY, rx, ry, BuilderUi.ROW_W, BuilderUi.ROW_H);
			boolean chosen = selected >= 0 && this.menu.catalogue().get(selected).id().equals(entry.id());
			BuilderUi.button(graphics, rx, ry, BuilderUi.ROW_W, BuilderUi.ROW_H, over || chosen, true);
			graphics.text(this.font, this.font.plainSubstrByWidth(entry.name(), BuilderUi.ROW_W - 10), rx + 5, ry + 6, 0xFFFFFFFF, true);
		}
		BuilderUi.scroller(graphics, x + LIST_X + BuilderUi.ROW_W + 1, y + LIST_Y, shown.size(), this.scroll);

		Entry entry = this.selectedEntry();
		if (entry == null) {
			VillageUi.inset(graphics, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, PREVIEW_H, 0xFF6B6B6B);
			int lineY = y + PREVIEW_Y + 2;
			for (var line : this.font.split(Component.translatable("superawesomecraft.builder.bench_how"), WIDTH - INFO_X - 6)) {
				graphics.text(this.font, line, x + INFO_X, lineY, VillageUi.SUBTLE, false);
				lineY += 9;
			}
			return;
		}
		BuilderUi.preview(graphics, this.font, entry.id(), this.turn, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, PREVIEW_H);
		int infoW = WIDTH - INFO_X - 6;
		graphics.text(this.font, this.font.plainSubstrByWidth(entry.name(), infoW), x + INFO_X, y + PREVIEW_Y, VillageUi.TEXT, false);
		graphics.text(this.font, entry.sizeX() + "×" + entry.sizeZ() + "×" + entry.sizeY(), x + INFO_X, y + PREVIEW_Y + 11, VillageUi.SUBTLE, false);
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.blocks", entry.blocks()), x + INFO_X, y + PREVIEW_Y + 22, VillageUi.SUBTLE, false);
		Component materials = Component.translatable("superawesomecraft.builder.materials");
		graphics.text(this.font, materials, x + INFO_X, y + PREVIEW_Y + 38, VillageUi.TEXT, false);
		if (VillageUi.hovering(mouseX, mouseY, x + INFO_X, y + PREVIEW_Y + 36, this.font.width(materials), 11)) {
			graphics.setTooltipForNextFrame(this.font, materialLines(entry.materials()), Optional.empty(), mouseX, mouseY);
		}
	}

	private static List<Component> materialLines(List<Material> materials) {
		List<Component> lines = new ArrayList<>();
		for (Material material : materials) {
			lines.add(Component.literal(material.count() + " × ").append(new ItemStack(material.item()).getHoverName()).withStyle(ChatFormatting.GRAY));
		}
		return lines;
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			double mx = event.x();
			double my = event.y();
			for (int i = 0; i < BIOMES.length; i++) {
				if (VillageUi.hovering(mx, my, this.tabX(i), this.topPos - 28, 26, 28)) {
					this.biome = BIOMES[i];
					this.scroll = 0;
					return true;
				}
			}
			List<Entry> shown = this.shown();
			for (int i = 0; i < BuilderUi.ROWS && i + this.scroll < shown.size(); i++) {
				if (VillageUi.hovering(mx, my, this.leftPos + LIST_X, this.topPos + LIST_Y + i * BuilderUi.ROW_H, BuilderUi.ROW_W, BuilderUi.ROW_H)) {
					Entry entry = shown.get(i + this.scroll);
					this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.menu.catalogue().indexOf(entry));
					if (!BuilderUi.hasPreview(entry.id())) {
						ClientPlayNetworking.send(new Action(BuilderScreenSync.BENCH, Action.PREVIEW, entry.id()));
					}
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT
			&& VillageUi.hovering(event.x(), event.y(), this.leftPos + PREVIEW_X, this.topPos + PREVIEW_Y, PREVIEW_W, PREVIEW_H)) {
			this.turn.yaw = (this.turn.yaw + (float) dx * 2.0F) % 360.0F;
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (VillageUi.hovering(mouseX, mouseY, this.leftPos + LIST_X, this.topPos + LIST_Y, BuilderUi.ROW_W + 8, BuilderUi.ROWS * BuilderUi.ROW_H)) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.shown().size() - BuilderUi.ROWS));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
}
