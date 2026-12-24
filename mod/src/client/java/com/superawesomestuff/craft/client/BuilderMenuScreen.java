package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.build.BuilderMenu;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Action;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Material;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Status;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The Builder's screen (docs/season-1/villages/README.md#the-builder), laid out like a villager's trade screen: what his
 * chest still needs down the left, the building in 3D on the right with where it is and anything in the way, and his
 * blueprint slot with Start (or Stop) above your inventory.
 */
public class BuilderMenuScreen extends AbstractContainerScreen<BuilderMenu> {
	private static final int WIDTH = 276;
	private static final int HEIGHT = 206;
	private static final int LIST_X = 5;
	private static final int LIST_Y = 18;
	private static final int LIST_H = 179;
	private static final int PREVIEW_X = 104;
	private static final int PREVIEW_Y = 18;
	private static final int INFO_X = 190;
	private static final int INFO_W = 80;
	private static final int INFO_BOTTOM = PREVIEW_Y + BuildingPreview.HEIGHT + 1;
	private static final int BUTTON_X = 161;
	private static final int BUTTON_Y = BuilderMenu.SLOT_Y - 2;
	private static final int BUTTON_W = 108;

	private Status status = Status.EMPTY;
	private int ticks;
	private int readyAt;
	private final BuildingPreview preview = new BuildingPreview();
	private @Nullable ScrollableLayout list;
	private @Nullable Button button;
	private @Nullable HoverLabel problems;

	public BuilderMenuScreen(BuilderMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.inventoryLabelX = BuilderMenu.INVENTORY_X - 1;
		this.inventoryLabelY = BuilderMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		this.titleLabelX = 100 + (WIDTH - 100 - this.font.width(this.title)) / 2;
		this.preview.setPosition(this.leftPos + PREVIEW_X, this.topPos + PREVIEW_Y);
		this.addRenderableWidget(this.preview);
		this.button = this.addRenderableWidget(new SinglePressButton(this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, BUTTON_W, 20,
			Component.translatable("superawesomecraft.builder.start"), pressed -> {
				ClientPlayNetworking.send(new Action(this.builder(), this.buttonAction(), ""));
				this.readyAt = this.ticks + SinglePressButton.REST_TICKS;
				this.updateButton();
			}));
		this.problems = this.addRenderableWidget(new HoverLabel(this.leftPos + INFO_X, this.topPos + PREVIEW_Y, INFO_W, BuildingPreview.HEIGHT,
			CommonComponents.EMPTY));
		this.listNeeds();
		this.updateButton();
	}

	@Override
	protected void updateSlotWidgets() {
		List<SlotWidget> widgets = new ArrayList<>();
		Tooltip empty = Tooltip.create(Component.translatable("superawesomecraft.builder.builder_slot"));
		for (Slot slot : this.menu.slots) {
			widgets.add(new SlotWidget(slot, this.minecraft, WIDTH, this.leftPos, this.topPos,
				SlotWidget.defaultTooltipWithCustomEmpty(this.minecraft, at -> at.index == 0 ? empty : null)));
		}
		this.setSlotWidgets(widgets);
	}

	public int builder() {
		return this.menu.builderId();
	}

	public Status status() {
		return this.status;
	}

	public void update(Status status) {
		boolean relist = !status.needs().equals(this.status.needs());
		this.status = status;
		this.preview.show(status.building());
		if (this.button != null) {
			if (relist) {
				this.listNeeds();
			}
			this.updateButton();
		}
	}

	private int buttonAction() {
		return this.status.state() == BuilderScreenSync.BUILDING ? Action.CANCEL : Action.START;
	}

	private void updateButton() {
		int state = this.status.state();
		boolean building = state == BuilderScreenSync.BUILDING;
		this.button.setMessage(Component.translatable(building ? "superawesomecraft.builder.stop" : "superawesomecraft.builder.start"));
		this.button.active = this.ticks >= this.readyAt && (building || state == BuilderScreenSync.PLANNED && this.status.inTheWay() == 0);
		Component why = !this.status.problems().isEmpty() ? CommonComponents.joinLines(this.status.problems())
			: state == BuilderScreenSync.NONE ? Component.translatable("superawesomecraft.builder.start_no_plan") : null;
		this.button.setTooltip(this.button.active || why == null ? null : Tooltip.create(why));
		Component problems = CommonComponents.joinLines(this.status.problems());
		this.problems.setMessage(problems);
		this.problems.setTooltip(this.status.problems().isEmpty() ? null : Tooltip.create(problems));
		this.problems.active = !this.status.problems().isEmpty();
	}

	private void listNeeds() {
		double scrolled = 0;
		if (this.list != null) {
			scrolled = this.list.getScrollAmount();
			this.list.visitWidgets(this::removeWidget);
		}
		LinearLayout layout = LinearLayout.vertical();
		for (Material material : this.status.needs()) {
			layout.addChild(new Need(material));
		}
		this.list = VanillaUi.tradeListArea(this.minecraft, layout, LIST_H, this.leftPos + LIST_X, this.topPos + LIST_Y);
		this.list.setScrollAmount(scrolled);
		this.list.visitWidgets(this::addRenderableWidget);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (!this.status.building().isEmpty() && !this.preview.ready() && this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(this.builder(), Action.PREVIEW, this.status.building()));
		}
		this.preview.show(this.status.building());
		this.updateButton();
		if (++this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(this.builder(), Action.REFRESH, ""));
		}
	}

	// For tests.

	public boolean previewReady() {
		return this.preview.ready();
	}

	/** The middle of the button if it does {@code action} (Start or Stop), or null if it doesn't or can't be pressed. */
	public int[] buttonCenter(int action) {
		return this.button.active && this.buttonAction() == action ? VanillaUi.centre(this.button) : null;
	}

	/** The middle of menu slot {@code index} (0 is his blueprint slot, then the inventory). */
	public int[] slotCenter(int index) {
		Slot slot = this.menu.slots.get(index);
		return new int[] {this.leftPos + slot.x + 8, this.topPos + slot.y + 8};
	}

	// Drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		VanillaUi.panel(graphics, this.leftPos, this.topPos, WIDTH, HEIGHT);
		VanillaUi.tradeList(graphics, this.leftPos + LIST_X - 1, this.topPos + LIST_Y - 1, LIST_H + 3);
		VanillaUi.slots(graphics, this.menu.slots, this.leftPos, this.topPos);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		VanillaUi.centredLabel(graphics, this.font, Component.translatable("superawesomecraft.builder.needs"), 53, 6, VanillaUi.ROW_W, VanillaUi.LABEL);
		Status s = this.status;
		if (s.needs().isEmpty()) {
			Component line = Component.translatable(s.state() == BuilderScreenSync.NONE
				? "superawesomecraft.builder.needs_none" : "superawesomecraft.builder.has_everything");
			graphics.textWithWordWrap(this.font, line, LIST_X + 4, LIST_Y + 4, VanillaUi.ROW_W - 8, VanillaUi.WHITE, true);
		}
		int y = PREVIEW_Y;
		if (s.state() == BuilderScreenSync.NONE) {
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.no_job"), INFO_X, y, VanillaUi.LABEL, false);
			if (s.problems().isEmpty()) {
				VanillaUi.paragraph(graphics, this.font, Component.translatable("superawesomecraft.builder.job_how"), INFO_X, y + 10, INFO_W, INFO_BOTTOM,
					VanillaUi.SUBTLE);
				return;
			}
			y += 10;
		} else {
			graphics.text(this.font, VanillaUi.fit(this.font, Component.literal(s.name()), INFO_W), INFO_X, y, VanillaUi.LABEL, false);
			Component where = s.state() == BuilderScreenSync.BUILDING
				? Component.translatable("superawesomecraft.builder.progress", s.placed(), s.total())
				: Component.translatable("superawesomecraft.builder.planned_at", s.x(), s.y(), s.z());
			y = VanillaUi.paragraph(graphics, this.font, where, INFO_X, y + 10, INFO_W, INFO_BOTTOM, VanillaUi.SUBTLE);
		}
		for (Component problem : s.problems()) {
			y = VanillaUi.paragraph(graphics, this.font, problem, INFO_X, y + 1, INFO_W, INFO_BOTTOM, VanillaUi.BAD);
		}
	}

	/** A material his chest is short of. */
	private final class Need extends HoverLabel {
		private final ItemStack stack;
		private final int count;

		Need(Material material) {
			super(0, 0, VanillaUi.ROW_W, VanillaUi.ROW_H, new ItemStack(material.item()).getHoverName());
			this.stack = new ItemStack(material.item());
			this.count = material.count();
			this.setTooltip(Tooltip.createForItem(Screen.getTooltipFromItem(BuilderMenuScreen.this.minecraft, this.stack), this.stack));
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
			super.extractWidgetRenderState(graphics);
			int x = this.getX() + 3;
			int y = this.getY() + 2;
			graphics.fakeItem(this.stack, x, y);
			graphics.itemDecorations(BuilderMenuScreen.this.font, this.stack, x, y, Integer.toString(this.count));
			VanillaUi.slidingText(graphics, this, this.getMessage(), x + 20, this.getRight() - 2);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			output.add(NarratedElementType.TITLE, Component.translatable("narration.count_and_item", this.count, this.getMessage()));
		}
	}
}
