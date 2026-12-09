package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.beacon.BeaconPower;
import com.superawesomestuff.craft.beacon.PowerBeaconMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The power beacon's screen (docs/season-1/beacons/README.md#the-beacon-screen): every effect in two rows, left-click to add a
 * level, right-click to take one off, the level as a Roman numeral in the icon's corner, and the pyramid's power, what's
 * spent and the range along the bottom.
 */
public class PowerBeaconScreen extends AbstractContainerScreen<PowerBeaconMenu> {
	private static final int WIDTH = 146;
	private static final int HEIGHT = 116;
	private static final int PER_ROW = 5;
	private static final int TILE = 22;
	private static final int GAP = 5;
	private static final int GRID_X = (WIDTH - (PER_ROW * TILE + (PER_ROW - 1) * GAP)) / 2;
	private static final int GRID_Y = 20;
	private static final int INFO_Y = GRID_Y + 2 * (TILE + GAP) + 4;
	private static final float SMALL = 0.75F;

	private static final int BACKGROUND = 0xFFC6C6C6;
	private static final int DARK = 0xFF373737;
	private static final int LIGHT = 0xFFFFFFFF;
	private static final int TEXT = 0xFF404040;
	private static final int NUMERAL = 0xFFFFFFFF;
	private static final int NUMERAL_LOW = 0xFFFF7070;

	private static final Identifier BUTTON = Identifier.withDefaultNamespace("container/beacon/button");
	private static final Identifier BUTTON_SELECTED = Identifier.withDefaultNamespace("container/beacon/button_selected");
	private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("container/beacon/button_highlighted");
	private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("container/beacon/button_disabled");

	public PowerBeaconScreen(PowerBeaconMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.inventoryLabelY = -10000;
	}

	private int tileX(int effect) {
		return this.leftPos + GRID_X + effect % PER_ROW * (TILE + GAP);
	}

	private int tileY(int effect) {
		return this.topPos + GRID_Y + effect / PER_ROW * (TILE + GAP);
	}

	private int effectAt(double mouseX, double mouseY) {
		for (int i = 0; i < BeaconPower.EFFECTS.size(); i++) {
			int x = this.tileX(i);
			int y = this.tileY(i);
			if (mouseX >= x && mouseX < x + TILE && mouseY >= y && mouseY < y + TILE) {
				return i;
			}
		}
		return -1;
	}

	private static Component roman(int level) {
		return Component.translatable("enchantment.level." + level);
	}

	private void small(GuiGraphicsExtractor graphics, Component text, int x, int y, int color, boolean shadow) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(SMALL, SMALL);
		graphics.text(this.font, text, 0, 0, color, shadow);
		graphics.pose().popMatrix();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		float a = graphics.partialTicks();
		int x = this.leftPos;
		int y = this.topPos;
		graphics.fill(x, y, x + WIDTH, y + HEIGHT, BACKGROUND);
		graphics.horizontalLine(x, x + WIDTH - 1, y, LIGHT);
		graphics.verticalLine(x, y, y + HEIGHT - 1, LIGHT);
		graphics.horizontalLine(x, x + WIDTH - 1, y + HEIGHT - 1, DARK);
		graphics.verticalLine(x + WIDTH - 1, y, y + HEIGHT - 1, DARK);

		int hovered = this.effectAt(mouseX, mouseY);
		for (int i = 0; i < BeaconPower.EFFECTS.size(); i++) {
			int tx = this.tileX(i);
			int ty = this.tileY(i);
			int level = this.menu.level(i);
			boolean usable = level > 0 || this.menu.canAdd(i);
			Identifier sprite = !usable ? BUTTON_DISABLED : i == hovered ? BUTTON_HIGHLIGHTED : level > 0 ? BUTTON_SELECTED : BUTTON;
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, tx, ty, TILE, TILE);
			graphics.blitSprite(GuiPipeline.TEXTURED, Hud.getMobEffectSprite(BeaconPower.EFFECTS.get(i)), tx + 2, ty + 2, 18, 18);
			if (level > 0) {
				int active = this.menu.active(i);
				this.small(graphics, roman(level), tx + 2, ty + TILE - 8, active < level ? NUMERAL_LOW : NUMERAL, true);
			}
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		int xm = graphics.mouseX();
		int ym = graphics.mouseY();
		int power = this.menu.power();
		graphics.text(this.font, Component.translatable("superawesomecraft.beacon.power", power, this.menu.layers()), 8, INFO_Y, TEXT, false);
		graphics.text(this.font, Component.translatable("superawesomecraft.beacon.spent", this.menu.spent()), 8, INFO_Y + 11, TEXT, false);
		graphics.text(this.font, Component.translatable("superawesomecraft.beacon.range", this.menu.range()), 8, INFO_Y + 22, TEXT, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		float a = graphics.partialTicks();
		int effect = this.effectAt(mouseX, mouseY);
		if (effect >= 0) {
			graphics.setTooltipForNextFrame(this.font, this.tooltip(effect), Optional.empty(), mouseX, mouseY);
		}
	}

	private List<Component> tooltip(int effect) {
		List<Component> lines = new ArrayList<>();
		int level = this.menu.level(effect);
		Component name = BeaconPower.EFFECTS.get(effect).value().getDisplayName();
		lines.add(level > 0 ? Component.translatable("superawesomecraft.beacon.effect_level", name, roman(level)) : name);
		int active = this.menu.active(effect);
		if (active < level) {
			lines.add(Component.translatable(active > 0 ? "superawesomecraft.beacon.running_at" : "superawesomecraft.beacon.not_running",
				roman(Math.max(active, 1))).withColor(0xFF7070));
		}
		if (level >= BeaconPower.maxLevel(effect)) {
			lines.add(Component.translatable(BeaconPower.maxLevel(effect) == 1 ? "superawesomecraft.beacon.one_level" : "superawesomecraft.beacon.top_level")
				.withColor(0xA0A0A0));
		} else {
			int next = this.menu.steps() == 0 ? 0 : this.menu.stepCost();
			Component cost = next == 0 ? Component.translatable("superawesomecraft.beacon.free")
				: Component.translatable("superawesomecraft.beacon.cost", next);
			lines.add(Component.translatable("superawesomecraft.beacon.next", cost)
				.withColor(this.menu.canAdd(effect) ? 0x90FF90 : 0xFF7070));
		}
		return lines;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int effect = this.effectAt(event.x(), event.y());
		if (effect >= 0 && (event.button() == InputConstants.MOUSE_BUTTON_LEFT || event.button() == InputConstants.MOUSE_BUTTON_RIGHT)) {
			int id = PowerBeaconMenu.button(effect, event.button() == InputConstants.MOUSE_BUTTON_LEFT);
			if (this.menu.clickMenuButton(this.minecraft.player, id)) {
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
