package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.beacon.BeaconPower;
import com.superawesomestuff.craft.beacon.PowerBeaconMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * The power beacon's screen (docs/season-1/beacons/README.md#the-beacon-screen), on vanilla's beacon buttons and frame:
 * every effect in two rows, left-click to add a level, right-click to take one off, the level as a Roman numeral in the
 * icon's corner. Under them, how much of the pyramid's power is left, and the range.
 */
public class PowerBeaconScreen extends AbstractContainerScreen<PowerBeaconMenu> {
	private static final int WIDTH = 176;
	private static final int HEIGHT = 122;
	private static final int PER_ROW = 5;
	private static final int TILE = 22;
	private static final int STEP = TILE + 2;
	private static final int GRID_X = (WIDTH - (PER_ROW * STEP - 2)) / 2;
	private static final int GRID_Y = 27;
	private static final int FRAME_H = GRID_Y + 2 * STEP - 2;
	private static final int POWER_Y = 87;
	private static final int BAR_X = (WIDTH - VanillaUi.BAR_W) / 2;
	private static final int BAR_Y = POWER_Y + 10;
	private static final int RANGE_Y = BAR_Y + 9;

	/** Vanilla's colour for the headings in the beacon's frame. */
	private static final int HEADING = 0xFFE0E0E0;
	private static final int NUMERAL_LOW = 0xFFFF7070;

	private static final Identifier BUTTON = Identifier.withDefaultNamespace("container/beacon/button");
	private static final Identifier BUTTON_SELECTED = Identifier.withDefaultNamespace("container/beacon/button_selected");
	private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("container/beacon/button_highlighted");
	private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("container/beacon/button_disabled");

	private final List<EffectButton> buttons = new ArrayList<>();
	private @Nullable HoverLabel powerLabel;

	public PowerBeaconScreen(PowerBeaconMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		this.buttons.clear();
		for (int i = 0; i < BeaconPower.EFFECTS.size(); i++) {
			this.buttons.add(this.addRenderableWidget(new EffectButton(i,
				this.leftPos + GRID_X + i % PER_ROW * STEP, this.topPos + GRID_Y + i / PER_ROW * STEP)));
		}
		this.powerLabel = this.addRenderableWidget(new HoverLabel(this.leftPos + BAR_X, this.topPos + POWER_Y - 1, VanillaUi.BAR_W,
			RANGE_Y - POWER_Y, CommonComponents.EMPTY));
		this.update();
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.update();
	}

	private void update() {
		this.buttons.forEach(EffectButton::update);
		this.powerLabel.setMessage(this.powerLine());
		this.powerLabel.setTooltip(Tooltip.create(CommonComponents.joinLines(
			Component.translatable("superawesomecraft.beacon.layers", this.menu.layers(), this.menu.power()),
			Component.translatable("superawesomecraft.beacon.power_how").withStyle(ChatFormatting.GRAY))));
	}

	private Component powerLine() {
		return Component.translatable("superawesomecraft.beacon.power", Math.max(0, this.menu.power() - this.menu.spent()), this.menu.power());
	}

	/** Whether the pyramid lost power that levels were bought with. */
	private boolean isShort() {
		return this.menu.activeSteps() < this.menu.steps();
	}

	/** The middle of the button of effect {@code index}, for tests. */
	public int[] effectCenter(int index) {
		return VanillaUi.centre(this.buttons.get(index));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		VanillaUi.panel(graphics, this.leftPos, this.topPos, WIDTH, HEIGHT);
		VanillaUi.beaconFrame(graphics, this.leftPos + 7, this.topPos + 7, WIDTH - 14, FRAME_H);
		int power = this.menu.power();
		VanillaUi.bar(graphics, this.leftPos + BAR_X, this.topPos + BAR_Y, power == 0 ? 0 : (float) (power - this.menu.spent()) / power);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.centeredText(this.font, this.title, WIDTH / 2, 14, HEADING);
		boolean isShort = this.isShort();
		VanillaUi.centredLabel(graphics, this.font,
			isShort ? Component.translatable("superawesomecraft.beacon.short", this.menu.spent(), this.menu.power()) : this.powerLine(),
			WIDTH / 2, POWER_Y, WIDTH - 14, isShort ? VanillaUi.BAD : VanillaUi.LABEL);
		VanillaUi.centredLabel(graphics, this.font, Component.translatable("superawesomecraft.beacon.range", this.menu.range()),
			WIDTH / 2, RANGE_Y, WIDTH - 14, VanillaUi.LABEL);
	}

	/** One effect: left-click (or Enter) adds a level, right-click (or Ctrl+Enter) takes one off. */
	private final class EffectButton extends AbstractButton {
		private final int effect;
		private final Identifier icon;

		EffectButton(int effect, int x, int y) {
			super(x, y, TILE, TILE, BeaconPower.EFFECTS.get(effect).value().getDisplayName());
			this.effect = effect;
			this.icon = Hud.getMobEffectSprite(BeaconPower.EFFECTS.get(effect));
		}

		void update() {
			this.active = PowerBeaconScreen.this.menu.level(this.effect) > 0 || PowerBeaconScreen.this.menu.canAdd(this.effect);
			this.setTooltip(this.tooltip());
		}

		@Override
		protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
			return buttonInfo.isLeftMouse() || buttonInfo.isRightMouse();
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			this.press(!event.buttonInfo().isRightMouse());
		}

		@Override
		public void onPress(InputWithModifiers input) {
			this.press(!input.hasControlDown());
		}

		private void press(boolean add) {
			PowerBeaconScreen screen = PowerBeaconScreen.this;
			int id = PowerBeaconMenu.button(this.effect, add);
			if (screen.menu.clickMenuButton(screen.minecraft.player, id)) {
				AbstractWidget.playButtonClickSound(screen.minecraft.getSoundManager());
				screen.minecraft.gameMode.handleInventoryButtonClick(screen.menu.containerId, id);
			}
		}

		/** Only a click that does something makes a sound: see {@link #press}. */
		@Override
		public void playDownSound(SoundManager soundManager) {
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			int level = PowerBeaconScreen.this.menu.level(this.effect);
			Identifier sprite = !this.active ? BUTTON_DISABLED : this.isHighlighted() ? BUTTON_HIGHLIGHTED : level > 0 ? BUTTON_SELECTED : BUTTON;
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, this.getX(), this.getY(), TILE, TILE);
			graphics.blitSprite(GuiPipeline.TEXTURED, this.icon, this.getX() + 2, this.getY() + 2, 18, 18);
			if (level > 0) {
				Component numeral = VanillaUi.numeral(level);
				graphics.text(PowerBeaconScreen.this.font, numeral, this.getRight() - 1 - PowerBeaconScreen.this.font.width(numeral), this.getBottom() - 9,
					PowerBeaconScreen.this.menu.active(this.effect) < level ? NUMERAL_LOW : VanillaUi.WHITE, true);
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}

		private Tooltip tooltip() {
			PowerBeaconMenu menu = PowerBeaconScreen.this.menu;
			List<Component> lines = new ArrayList<>();
			int level = menu.level(this.effect);
			int active = menu.active(this.effect);
			lines.add(level > 0 ? Component.translatable("superawesomecraft.beacon.effect_level", this.getMessage(), VanillaUi.numeral(level)) : this.getMessage());
			if (active < level) {
				lines.add((active > 0 ? Component.translatable("superawesomecraft.beacon.running_at", VanillaUi.numeral(active))
					: Component.translatable("superawesomecraft.beacon.not_running")).withStyle(ChatFormatting.RED));
			}
			if (level >= BeaconPower.maxLevel(this.effect)) {
				lines.add(Component.translatable("superawesomecraft.beacon.top_level").withStyle(ChatFormatting.GRAY));
			} else {
				Component cost = menu.steps() == 0 ? Component.translatable("superawesomecraft.beacon.free")
					: Component.translatable("superawesomecraft.beacon.cost", menu.stepCost());
				boolean canAdd = menu.canAdd(this.effect);
				lines.add(Component.translatable("superawesomecraft.beacon.next", cost).withStyle(canAdd ? ChatFormatting.GRAY : ChatFormatting.RED));
				if (canAdd) {
					lines.add(Component.translatable("superawesomecraft.beacon.add").withStyle(ChatFormatting.GRAY));
				}
			}
			if (level > 0) {
				lines.add(Component.translatable("superawesomecraft.beacon.take").withStyle(ChatFormatting.GRAY));
			}
			return Tooltip.create(CommonComponents.joinLines(lines));
		}
	}
}
