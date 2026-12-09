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
import net.minecraft.world.item.ItemStack;

/**
 * The Builder's screen (docs/season-1/villages/README.md#the-builder), laid out like a villager's trade screen: what his
 * chest still needs down the left, the building in 3D on the right with where it is and anything in the way, and his
 * blueprint slot with Start (or Stop) above your inventory.
 */
public class BuilderMenuScreen extends AbstractContainerScreen<BuilderMenu> {
	private static final int WIDTH = 276;
	private static final int HEIGHT = 194;
	private static final int LIST_X = 5;
	private static final int LIST_Y = 18;
	private static final int PREVIEW_X = 104;
	private static final int PREVIEW_Y = 18;
	private static final int PREVIEW_W = 80;
	private static final int PREVIEW_H = 56;
	private static final int INFO_X = 190;
	private static final int BUTTON_X = 160;
	private static final int BUTTON_Y = BuilderMenu.SLOT_Y - 2;
	private static final int BUTTON_W = 108;
	private static final int BUTTON_H = 20;

	private Status status = Status.EMPTY;
	private int scroll;
	private int ticks;
	private final BuilderUi.Turn turn = new BuilderUi.Turn();

	public BuilderMenuScreen(BuilderMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.inventoryLabelX = BuilderMenu.INVENTORY_X;
		this.inventoryLabelY = BuilderMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		this.titleLabelX = 100 + (WIDTH - 100 - this.font.width(this.title)) / 2;
		this.titleLabelY = 6;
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
			? new int[] {this.leftPos + BUTTON_X + BUTTON_W / 2, this.topPos + BUTTON_Y + BUTTON_H / 2} : null;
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
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		float a = graphics.partialTicks();
		int x = this.leftPos;
		int y = this.topPos;
		VillageUi.panel(graphics, x, y, WIDTH, HEIGHT);
		for (Slot slot : this.menu.slots) {
			VillageUi.inset(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18, VillageUi.SLOT);
		}
		Button button = this.button();
		if (button != null) {
			BuilderUi.button(graphics, this.font, x + BUTTON_X, y + BUTTON_Y, BUTTON_W, BUTTON_H, button.label, button.active, mouseX, mouseY);
		}
		Status s = this.status;
		Component label = Component.translatable("superawesomecraft.builder.needs");
		graphics.text(this.font, label, x + LIST_X + (BuilderUi.ROW_W - this.font.width(label)) / 2, y + 6, VillageUi.TEXT, false);
		this.extractNeeds(graphics, x, y, mouseX, mouseY);

		int infoW = WIDTH - INFO_X - 6;
		if (s.state() == BuilderScreenSync.NONE) {
			VillageUi.inset(graphics, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, PREVIEW_H, 0xFF6B6B6B);
			int lineY = y + PREVIEW_Y;
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.no_job"), x + INFO_X, lineY, VillageUi.TEXT, false);
			lineY += 11;
			List<Component> lines = s.problems().isEmpty() ? List.of(Component.translatable("superawesomecraft.builder.job_how")) : s.problems();
			for (Component line : lines) {
				for (var part : this.font.split(line, infoW)) {
					if (lineY > y + PREVIEW_Y + PREVIEW_H) {
						break;
					}
					graphics.text(this.font, part, x + INFO_X, lineY, s.problems().isEmpty() ? VillageUi.SUBTLE : VillageUi.BAD, false);
					lineY += 9;
				}
			}
			return;
		}
		BuilderUi.preview(graphics, this.font, s.building(), this.turn, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, PREVIEW_H);
		int lineY = y + PREVIEW_Y;
		graphics.text(this.font, this.font.plainSubstrByWidth(s.name(), infoW), x + INFO_X, lineY, VillageUi.TEXT, false);
		lineY += 11;
		Component where = s.state() == BuilderScreenSync.BUILDING
			? Component.translatable("superawesomecraft.builder.progress", s.placed(), s.total())
			: Component.translatable("superawesomecraft.builder.planned_at", s.x(), s.y(), s.z());
		for (var part : this.font.split(where, infoW)) {
			graphics.text(this.font, part, x + INFO_X, lineY, VillageUi.GOOD, false);
			lineY += 9;
		}
		lineY += 2;
		for (Component problem : s.problems()) {
			for (var part : this.font.split(problem, infoW)) {
				if (lineY > y + PREVIEW_Y + PREVIEW_H) {
					break;
				}
				graphics.text(this.font, part, x + INFO_X, lineY, VillageUi.BAD, false);
				lineY += 9;
			}
		}
	}

	/** What the chest still needs, as trade-screen rows. */
	private void extractNeeds(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		List<Material> needs = this.status.needs();
		this.scroll = Math.max(0, Math.min(this.scroll, needs.size() - BuilderUi.ROWS));
		if (needs.isEmpty() && this.status.state() != BuilderScreenSync.NONE) {
			int lineY = y + LIST_Y + 4;
			for (var part : this.font.split(Component.translatable("superawesomecraft.builder.has_everything"), BuilderUi.ROW_W)) {
				graphics.text(this.font, part, x + LIST_X + 2, lineY, VillageUi.GOOD, false);
				lineY += 9;
			}
		}
		for (int i = 0; i < BuilderUi.ROWS && i + this.scroll < needs.size(); i++) {
			Material material = needs.get(i + this.scroll);
			int rx = x + LIST_X;
			int ry = y + LIST_Y + i * BuilderUi.ROW_H;
			boolean over = VillageUi.hovering(mouseX, mouseY, rx, ry, BuilderUi.ROW_W, BuilderUi.ROW_H);
			BuilderUi.button(graphics, rx, ry, BuilderUi.ROW_W, BuilderUi.ROW_H, over, true);
			ItemStack stack = new ItemStack(material.item());
			graphics.fakeItem(stack, rx + 5, ry + 2);
			graphics.text(this.font, "× " + material.count(), rx + 26, ry + 6, 0xFFFFFFFF, true);
			if (over) {
				graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
			}
		}
		BuilderUi.scroller(graphics, x + LIST_X + BuilderUi.ROW_W + 1, y + LIST_Y, needs.size(), this.scroll);
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		Button button = this.button();
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && button != null && button.active
			&& VillageUi.hovering(event.x(), event.y(), this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, BUTTON_W, BUTTON_H)) {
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

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (VillageUi.hovering(mouseX, mouseY, this.leftPos + LIST_X, this.topPos + LIST_Y, BuilderUi.ROW_W + 8, BuilderUi.ROWS * BuilderUi.ROW_H)) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.status.needs().size() - BuilderUi.ROWS));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
}
