package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.village.build.BuilderMenu;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Action;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Material;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Status;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The Builder's screen (docs/season-1/villages/README.md#the-builder): a slot in his inventory for a placed blueprint.
 * With one in it you see the building in 3D, where it'll go, what the chest by his bench still needs and anything in the
 * way; Start sets him to work, and the blueprint can come back out. While he builds: his progress, and Stop.
 */
public class BuilderMenuScreen extends AbstractContainerScreen<BuilderMenu> {
	private static final int WIDTH = 330;
	private static final int HEIGHT = 222;
	private static final int PREVIEW_X = 8;
	private static final int PREVIEW_Y = 18;
	private static final int PREVIEW_W = 120;
	private static final int PREVIEW_H = 106;
	private static final int INFO_X = 136;
	/** Beside the blueprint slot. */
	private static final int BUTTON_X = 200;
	private static final int BUTTON_W = 122;
	private static final int BUTTON_Y = 141;

	private Status status = Status.EMPTY;
	private int ticks;
	private final BuilderUi.Turn turn = new BuilderUi.Turn();

	public BuilderMenuScreen(BuilderMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.titleLabelX = 8;
		this.titleLabelY = 7;
		this.inventoryLabelX = BuilderMenu.INVENTORY_X;
		this.inventoryLabelY = BuilderMenu.INVENTORY_Y - 11;
	}

	public int builder() {
		return this.menu.builderId();
	}

	public Status status() {
		return this.status;
	}

	/** True once the job's building has its 3D preview. For tests. */
	public boolean previewReady() {
		return BuilderUi.hasPreview(this.status.building());
	}

	public void update(Status status) {
		this.status = status;
	}

	/** The middle of the button for {@code action} (Start or Stop), or null if it isn't showing or can't be pressed. */
	public int[] buttonCenter(int action) {
		Button button = this.button();
		return button != null && button.action == action && button.active
			? new int[] {this.leftPos + BUTTON_X + BUTTON_W / 2, this.topPos + BUTTON_Y + 7} : null;
	}

	/** The middle of menu slot {@code index} (0 is his blueprint slot, then the inventory). */
	public int[] slotCenter(int index) {
		Slot slot = this.menu.slots.get(index);
		return new int[] {this.leftPos + slot.x + 8, this.topPos + slot.y + 8};
	}

	private record Button(Component label, boolean active, int action) {
	}

	private Button button() {
		return switch (this.status.state()) {
			case BuilderScreenSync.BUILDING -> new Button(Component.translatable("superawesomecraft.builder.stop"), true, Action.CANCEL);
			case BuilderScreenSync.PLANNED -> new Button(Component.translatable("superawesomecraft.builder.start"), this.status.inTheWay() == 0, Action.START);
			default -> null;
		};
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (!this.status.building().isEmpty() && !BuilderUi.hasPreview(this.status.building()) && this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(this.builder(), Action.PREVIEW, this.status.building()));
		}
		if (++this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(this.builder(), Action.REFRESH, ""));
		}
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
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.blueprint_slot"), x + BuilderMenu.SLOT_X - 1, y + this.inventoryLabelY, VillageUi.TEXT, false);
		Button button = this.button();
		if (button != null) {
			VillageUi.button(graphics, this.font, x + BUTTON_X, y + BUTTON_Y, BUTTON_W, 14, button.label, button.active, false, mouseX, mouseY);
		}
		Status s = this.status;
		int infoX = x + INFO_X;
		int infoW = WIDTH - INFO_X - 8;
		if (s.state() == BuilderScreenSync.NONE) {
			VillageUi.inset(graphics, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, PREVIEW_H, 0xFF6B6B6B);
			int lineY = y + PREVIEW_Y;
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.no_job"), infoX, lineY, VillageUi.TEXT, false);
			lineY += 12;
			for (Component problem : s.problems()) {
				for (var line : this.font.split(problem, infoW)) {
					graphics.text(this.font, line, infoX, lineY, VillageUi.BAD, false);
					lineY += 9;
				}
			}
			lineY += 3;
			for (var line : this.font.split(Component.translatable("superawesomecraft.builder.job_how"), infoW)) {
				graphics.text(this.font, line, infoX, lineY, VillageUi.SUBTLE, false);
				lineY += 9;
			}
			return;
		}
		BuilderUi.preview(graphics, this.font, s.building(), this.turn, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, PREVIEW_H);
		int lineY = y + PREVIEW_Y;
		graphics.text(this.font, this.font.plainSubstrByWidth(s.name(), infoW), infoX, lineY, VillageUi.TEXT, false);
		lineY += 10;
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.size", s.sizeX(), s.sizeZ(), s.sizeY(), s.total()), infoX, lineY, VillageUi.SUBTLE, false);
		lineY += 11;
		Component where = s.state() == BuilderScreenSync.BUILDING
			? Component.translatable("superawesomecraft.builder.progress", s.placed(), s.total())
			: Component.translatable("superawesomecraft.builder.planned_at", s.x(), s.y(), s.z());
		graphics.text(this.font, where, infoX, lineY, VillageUi.GOOD, false);
		lineY += 11;
		for (Component problem : s.problems()) {
			for (var line : this.font.split(problem, infoW)) {
				graphics.text(this.font, line, infoX, lineY, VillageUi.BAD, false);
				lineY += 9;
			}
		}
		lineY += 2;
		List<Material> needs = s.needs();
		graphics.text(this.font, Component.translatable(needs.isEmpty() ? "superawesomecraft.builder.has_everything" : "superawesomecraft.builder.still_needs"),
			infoX, lineY, needs.isEmpty() ? VillageUi.GOOD : VillageUi.TEXT, false);
		BuilderUi.materials(graphics, this.font, needs, infoX, lineY + 10, y + this.inventoryLabelY - 2, mouseX, mouseY);
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		Button button = this.button();
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && button != null && button.active
			&& VillageUi.hovering(event.x(), event.y(), this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, BUTTON_W, 14)) {
			ClientPlayNetworking.send(new Action(this.builder(), button.action, ""));
			return true;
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
}
