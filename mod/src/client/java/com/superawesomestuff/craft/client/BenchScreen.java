package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.village.build.BenchMenu;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Action;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Entry;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The Builder's Bench (docs/season-1/villages/README.md#the-builder): put a blueprint in the slot, pick a vanilla village
 * building from any biome (see it in 3D, drag to turn it, with what it costs) and choose it: it's written onto the
 * blueprint.
 */
public class BenchScreen extends AbstractContainerScreen<BenchMenu> {
	private static final int WIDTH = 330;
	private static final int HEIGHT = 222;
	private static final String[] BIOMES = {"plains", "desert", "savanna", "snowy", "taiga"};
	private static final int TAB_W = 46;
	private static final int TAB_Y = 17;
	private static final int LIST_X = 8;
	private static final int LIST_Y = 33;
	private static final int LIST_W = 120;
	private static final int ROW = 12;
	private static final int VISIBLE = 6;
	private static final int PANE_X = 136;
	private static final int PANE_W = WIDTH - PANE_X - 8;
	private static final int PREVIEW_H = 58;
	/** Beside the blueprint slot. */
	private static final int CHOOSE_X = 200;
	private static final int CHOOSE_Y = 141;
	private static final int CHOOSE_W = 122;

	private String biome = BIOMES[0];
	private String selected = "";
	private int scroll;
	private int ticks;
	private final BuilderUi.Turn turn = new BuilderUi.Turn();

	public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.titleLabelX = 8;
		this.titleLabelY = 7;
		this.inventoryLabelX = BenchMenu.INVENTORY_X;
		this.inventoryLabelY = BenchMenu.INVENTORY_Y - 11;
	}

	// For tests.

	public String selected() {
		return this.selected;
	}

	public boolean previewReady() {
		return BuilderUi.hasPreview(this.selected);
	}

	public float yaw() {
		return this.turn.yaw;
	}

	public int[] biomeCenter(String biome) {
		int i = java.util.Arrays.asList(BIOMES).indexOf(biome);
		return new int[] {this.leftPos + LIST_X + i * (TAB_W + 2) + TAB_W / 2, this.topPos + TAB_Y + 7};
	}

	public int[] rowCenter(String id) {
		List<Entry> shown = this.shown();
		for (int i = 0; i < VISIBLE && i + this.scroll < shown.size(); i++) {
			if (shown.get(i + this.scroll).id().equals(id)) {
				return new int[] {this.leftPos + LIST_X + LIST_W / 2, this.topPos + LIST_Y + 2 + i * ROW + ROW / 2};
			}
		}
		return null;
	}

	public int[] previewCenter() {
		return new int[] {this.leftPos + PANE_X + PANE_W / 2, this.topPos + LIST_Y + PREVIEW_H / 2};
	}

	/** The middle of Choose, or null while there's nothing to choose (no building picked or no blueprint in the slot). */
	public int[] chooseCenter() {
		return this.canChoose() ? new int[] {this.leftPos + CHOOSE_X + CHOOSE_W / 2, this.topPos + CHOOSE_Y + 7} : null;
	}

	/** The middle of menu slot {@code index} (0 is the blueprint slot, then the inventory). */
	public int[] slotCenter(int index) {
		Slot slot = this.menu.slots.get(index);
		return new int[] {this.leftPos + slot.x + 8, this.topPos + slot.y + 8};
	}

	private boolean canChoose() {
		return !this.selected.isEmpty() && !this.menu.blueprint().isEmpty();
	}

	private List<Entry> shown() {
		return this.menu.catalogue().stream().filter(entry -> entry.biome().equals(this.biome)).toList();
	}

	private Entry selectedEntry() {
		for (Entry entry : this.menu.catalogue()) {
			if (entry.id().equals(this.selected)) {
				return entry;
			}
		}
		return null;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (!this.selected.isEmpty() && !BuilderUi.hasPreview(this.selected) && this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(BuilderScreenSync.BENCH, Action.PREVIEW, this.selected));
		}
		this.ticks++;
	}

	// Drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int x = this.leftPos;
		int y = this.topPos;
		VillageUi.panel(graphics, x, y, WIDTH, HEIGHT);
		for (Slot slot : this.menu.slots) {
			VillageUi.inset(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18, VillageUi.SLOT);
		}
		for (int i = 0; i < BIOMES.length; i++) {
			VillageUi.button(graphics, this.font, x + LIST_X + i * (TAB_W + 2), y + TAB_Y, TAB_W, 14,
				Component.translatable("superawesomecraft.builder.biome." + BIOMES[i]), true, BIOMES[i].equals(this.biome), mouseX, mouseY);
		}
		this.extractList(graphics, x, y, mouseX, mouseY);
		this.extractEntry(graphics, x, y, mouseX, mouseY);
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.blueprint_slot"), x + BenchMenu.SLOT_X - 1, y + this.inventoryLabelY, VillageUi.TEXT, false);
		VillageUi.button(graphics, this.font, x + CHOOSE_X, y + CHOOSE_Y, CHOOSE_W, 14,
			Component.translatable("superawesomecraft.builder.choose"), this.canChoose(), false, mouseX, mouseY);
	}

	private void extractList(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		List<Entry> shown = this.shown();
		this.scroll = Math.max(0, Math.min(this.scroll, shown.size() - VISIBLE));
		int listX = x + LIST_X;
		int listY = y + LIST_Y;
		VillageUi.inset(graphics, listX, listY, LIST_W, VISIBLE * ROW + 4, VillageUi.SLOT);
		for (int i = 0; i < VISIBLE && i + this.scroll < shown.size(); i++) {
			Entry entry = shown.get(i + this.scroll);
			int rowY = listY + 2 + i * ROW;
			boolean hover = VillageUi.hovering(mouseX, mouseY, listX + 2, rowY, LIST_W - 4, ROW);
			if (entry.id().equals(this.selected)) {
				graphics.fill(listX + 1, rowY, listX + LIST_W - 1, rowY + ROW, VillageUi.ROW_SELECTED);
			} else if (hover) {
				graphics.fill(listX + 1, rowY, listX + LIST_W - 1, rowY + ROW, VillageUi.ROW_HOVER);
			}
			boolean light = !entry.id().equals(this.selected) && !hover;
			graphics.text(this.font, this.font.plainSubstrByWidth(entry.name(), LIST_W - 10), listX + 5, rowY + 2, light ? 0xFFFFFFFF : VillageUi.TEXT, light);
		}
		if (shown.size() > VISIBLE) {
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.scroll", this.scroll + 1, Math.min(shown.size(), this.scroll + VISIBLE), shown.size()),
				listX, listY + VISIBLE * ROW + 6, VillageUi.SUBTLE, false);
		}
	}

	private void extractEntry(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		int paneX = x + PANE_X;
		int previewY = y + LIST_Y;
		Entry entry = this.selectedEntry();
		if (entry == null) {
			VillageUi.inset(graphics, paneX, previewY, PANE_W, PREVIEW_H, 0xFF6B6B6B);
			int lineY = previewY + 6;
			for (var line : this.font.split(Component.translatable("superawesomecraft.builder.bench_how"), PANE_W - 12)) {
				graphics.text(this.font, line, paneX + 6, lineY, 0xFFFFFFFF, true);
				lineY += 10;
			}
			return;
		}
		BuilderUi.preview(graphics, this.font, entry.id(), this.turn, paneX, previewY, PANE_W, PREVIEW_H);
		int lineY = previewY + PREVIEW_H + 4;
		graphics.text(this.font, entry.name(), paneX, lineY, VillageUi.TEXT, false);
		Component size = Component.translatable("superawesomecraft.builder.size", entry.sizeX(), entry.sizeZ(), entry.sizeY(), entry.blocks());
		graphics.text(this.font, size, paneX + PANE_W - this.font.width(size), lineY, VillageUi.SUBTLE, false);
		BuilderUi.materials(graphics, this.font, entry.materials(), paneX, lineY + 11, y + this.inventoryLabelY - 2, mouseX, mouseY);
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			double mx = event.x();
			double my = event.y();
			int x = this.leftPos;
			int y = this.topPos;
			for (int i = 0; i < BIOMES.length; i++) {
				if (VillageUi.hovering(mx, my, x + LIST_X + i * (TAB_W + 2), y + TAB_Y, TAB_W, 14)) {
					this.biome = BIOMES[i];
					this.scroll = 0;
					return true;
				}
			}
			List<Entry> shown = this.shown();
			for (int i = 0; i < VISIBLE && i + this.scroll < shown.size(); i++) {
				if (VillageUi.hovering(mx, my, x + LIST_X + 2, y + LIST_Y + 2 + i * ROW, LIST_W - 4, ROW)) {
					this.selected = shown.get(i + this.scroll).id();
					if (!BuilderUi.hasPreview(this.selected)) {
						ClientPlayNetworking.send(new Action(BuilderScreenSync.BENCH, Action.PREVIEW, this.selected));
					}
					return true;
				}
			}
			if (this.canChoose() && VillageUi.hovering(mx, my, x + CHOOSE_X, y + CHOOSE_Y, CHOOSE_W, 14)) {
				ClientPlayNetworking.send(new Action(BuilderScreenSync.BENCH, Action.CHOOSE, this.selected));
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT
			&& VillageUi.hovering(event.x(), event.y(), this.leftPos + PANE_X, this.topPos + LIST_Y, PANE_W, PREVIEW_H)) {
			this.turn.yaw = (this.turn.yaw + (float) dx * 2.0F) % 360.0F;
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (VillageUi.hovering(mouseX, mouseY, this.leftPos + LIST_X, this.topPos + LIST_Y, LIST_W, VISIBLE * ROW + 4)) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.shown().size() - VISIBLE));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
}
