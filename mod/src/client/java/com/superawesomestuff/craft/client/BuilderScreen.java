package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Action;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Entry;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Material;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Status;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The Builder's screen (docs/season-1/villages/README.md#the-builder): pick a vanilla village building from any biome,
 * plan it in front of you, turn or move it, then start. While he builds it shows his progress and what's stopping him.
 */
public class BuilderScreen extends Screen {
	private static final int WIDTH = 320;
	private static final int HEIGHT = 222;
	private static final int BACKGROUND = 0xFFC6BEA6;
	private static final int LIGHT = 0xFFF2ECD8;
	private static final int DARK = 0xFF5A5040;
	private static final int BOX = 0xFFB4AA90;
	private static final int SELECTED = 0xFFE8DFC2;
	private static final int TEXT = 0xFF3A3226;
	private static final int SUBTLE = 0xFF6A604E;
	private static final int DONE = 0xFF2E7D32;
	private static final int TODO = 0xFF8A2A1E;
	private static final String[] BIOMES = {"plains", "desert", "savanna", "snowy", "taiga"};
	private static final int TAB_W = 50;
	private static final int LIST_X = 8;
	private static final int LIST_Y = 44;
	private static final int LIST_W = 124;
	private static final int ROW = 12;
	private static final int VISIBLE = 13;
	private static final int PANE_X = 140;
	private static final int GRID_COLUMNS = 4;
	private static final int GRID_ROWS = 4;

	private final int builder;
	private final List<Entry> buildings;
	private Status status;
	private String biome = BIOMES[0];
	private String selected = "";
	private int scroll;
	private int ticks;

	public BuilderScreen(BuilderScreenSync.Payload payload) {
		super(Component.translatable("superawesomecraft.builder.title"));
		this.builder = payload.builder();
		this.buildings = payload.buildings();
		this.status = payload.status();
		if (!this.status.building().isEmpty()) {
			this.select(this.status.building());
		}
	}

	public int builder() {
		return this.builder;
	}

	public Status status() {
		return this.status;
	}

	public String selected() {
		return this.selected;
	}

	/** The middle of the button for {@code action}, or null if it isn't showing or can't be pressed. For tests. */
	public int[] buttonCenter(int action) {
		for (Button button : this.buttons()) {
			if (button.action == action && button.active) {
				return new int[] {button.x + button.w / 2, button.y + 7};
			}
		}
		return null;
	}

	/** The middle of a biome tab. For tests. */
	public int[] biomeCenter(String biome) {
		int i = java.util.Arrays.asList(BIOMES).indexOf(biome);
		return new int[] {this.left() + LIST_X + i * (TAB_W + 2) + TAB_W / 2, this.top() + 23 + 7};
	}

	/** The middle of the list row for building {@code id}, or null if it isn't on screen. For tests. */
	public int[] rowCenter(String id) {
		List<Entry> shown = this.shown();
		for (int i = 0; i < VISIBLE && i + this.scroll < shown.size(); i++) {
			if (shown.get(i + this.scroll).id().equals(id)) {
				return new int[] {this.left() + LIST_X + LIST_W / 2, this.top() + LIST_Y + 2 + i * ROW + ROW / 2};
			}
		}
		return null;
	}

	public void update(Status status) {
		boolean changedBuilding = !status.building().equals(this.status.building());
		this.status = status;
		if (changedBuilding && !status.building().isEmpty()) {
			this.select(status.building());
		}
	}

	private void select(String id) {
		for (Entry entry : this.buildings) {
			if (entry.id().equals(id)) {
				this.selected = id;
				this.biome = entry.biome();
				List<Entry> shown = this.shown();
				int index = shown.indexOf(entry);
				if (index >= 0 && (index < this.scroll || index >= this.scroll + VISIBLE)) {
					this.scroll = Math.max(0, Math.min(index, shown.size() - VISIBLE));
				}
				return;
			}
		}
	}

	private List<Entry> shown() {
		return this.buildings.stream().filter(entry -> entry.biome().equals(this.biome)).toList();
	}

	private Entry selectedEntry() {
		for (Entry entry : this.buildings) {
			if (entry.id().equals(this.selected)) {
				return entry;
			}
		}
		return null;
	}

	private int left() {
		return (this.width - WIDTH) / 2;
	}

	private int top() {
		return (this.height - HEIGHT) / 2;
	}

	@Override
	public void tick() {
		super.tick();
		if (++this.ticks % 20 == 0) {
			ClientPlayNetworking.send(new Action(this.builder, Action.REFRESH, ""));
		}
	}

	// Buttons: each knows where it is, so drawing and clicking agree.

	private record Button(int x, int y, int w, Component label, boolean active, int action) {
	}

	private List<Button> buttons() {
		int x = this.left() + PANE_X;
		int y = this.top() + HEIGHT - 22;
		int state = this.status.state();
		Component plan = Component.translatable(state == BuilderScreenSync.PLANNED ? "superawesomecraft.builder.replan" : "superawesomecraft.builder.plan");
		if (state == BuilderScreenSync.BUILDING) {
			return List.of(new Button(x + WIDTH - PANE_X - 8 - 60, y, 60, Component.translatable("superawesomecraft.builder.stop"), true, Action.CANCEL));
		}
		if (state == BuilderScreenSync.PLANNED) {
			boolean clear = this.status.inTheWay() == 0;
			return List.of(
				new Button(x, y - 18, 172, plan, !this.selected.isEmpty(), Action.PLAN),
				new Button(x, y, 32, Component.translatable("superawesomecraft.builder.turn"), true, Action.ROTATE),
				new Button(x + 35, y, 32, Component.literal("▲"), true, Action.UP),
				new Button(x + 70, y, 32, Component.literal("▼"), true, Action.DOWN),
				new Button(x + 105, y, 32, Component.translatable("superawesomecraft.builder.build"), clear, Action.START),
				new Button(x + 140, y, 32, Component.translatable("superawesomecraft.builder.cancel"), true, Action.CANCEL)
			);
		}
		return List.of(new Button(x, y, 172, plan, !this.selected.isEmpty(), Action.PLAN));
	}

	private static boolean hovering(double mouseX, double mouseY, int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	// Drawing

	private void bevel(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int topLeft, int bottomRight) {
		graphics.horizontalLine(x, x + w - 1, y, topLeft);
		graphics.verticalLine(x, y, y + h - 1, topLeft);
		graphics.horizontalLine(x, x + w - 1, y + h - 1, bottomRight);
		graphics.verticalLine(x + w - 1, y, y + h - 1, bottomRight);
	}

	private void button(GuiGraphicsExtractor graphics, int x, int y, int w, Component label, boolean active, int mouseX, int mouseY) {
		boolean hover = active && hovering(mouseX, mouseY, x, y, w, 14);
		graphics.fill(x, y, x + w, y + 14, !active ? 0xFF9C9480 : hover ? 0xFFE8DFC2 : 0xFFD8CFB2);
		this.bevel(graphics, x, y, w, 14, active ? LIGHT : 0xFF8C8470, DARK);
		graphics.text(this.font, label, x + (w - this.font.width(label)) / 2, y + 3, active ? TEXT : 0xFF6E6656, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int x = this.left();
		int y = this.top();
		graphics.fill(x, y, x + WIDTH, y + HEIGHT, BACKGROUND);
		this.bevel(graphics, x, y, WIDTH, HEIGHT, LIGHT, DARK);
		graphics.text(this.font, this.title, x + 10, y + 9, TEXT, false);
		for (int i = 0; i < BIOMES.length; i++) {
			this.button(graphics, x + LIST_X + i * (TAB_W + 2), y + 23, TAB_W, Component.translatable("superawesomecraft.builder.biome." + BIOMES[i]),
				!BIOMES[i].equals(this.biome), mouseX, mouseY);
		}
		this.extractList(graphics, x, y, mouseX, mouseY);
		this.extractPane(graphics, x, y, mouseX, mouseY);
		for (Button button : this.buttons()) {
			this.button(graphics, button.x, button.y, button.w, button.label, button.active, mouseX, mouseY);
		}
	}

	private void extractList(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		List<Entry> shown = this.shown();
		this.scroll = Math.max(0, Math.min(this.scroll, shown.size() - VISIBLE));
		int listX = x + LIST_X;
		int listY = y + LIST_Y;
		graphics.fill(listX, listY, listX + LIST_W, listY + VISIBLE * ROW + 4, BOX);
		this.bevel(graphics, listX, listY, LIST_W, VISIBLE * ROW + 4, DARK, LIGHT);
		for (int i = 0; i < VISIBLE && i + this.scroll < shown.size(); i++) {
			Entry entry = shown.get(i + this.scroll);
			int rowY = listY + 2 + i * ROW;
			boolean planned = entry.id().equals(this.status.building());
			if (entry.id().equals(this.selected)) {
				graphics.fill(listX + 2, rowY, listX + LIST_W - 2, rowY + ROW, SELECTED);
			} else if (hovering(mouseX, mouseY, listX + 2, rowY, LIST_W - 4, ROW)) {
				graphics.fill(listX + 2, rowY, listX + LIST_W - 2, rowY + ROW, 0xFFC8BEA0);
			}
			String name = this.font.plainSubstrByWidth(entry.name(), LIST_W - 10);
			graphics.text(this.font, name, listX + 5, rowY + 2, planned ? DONE : TEXT, false);
		}
		if (shown.size() > VISIBLE) {
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.scroll", this.scroll + 1, Math.min(shown.size(), this.scroll + VISIBLE), shown.size()),
				listX, listY + VISIBLE * ROW + 7, SUBTLE, false);
		}
	}

	private void extractPane(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		int paneX = x + PANE_X;
		int lineY = y + 46;
		Entry entry = this.selectedEntry();
		Status s = this.status;
		boolean showingJob = s.state() != BuilderScreenSync.NONE && entry != null && entry.id().equals(s.building());
		if (entry == null) {
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.pick"), paneX, lineY, SUBTLE, false);
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.how"), paneX, lineY + 12, SUBTLE, false);
			return;
		}
		graphics.text(this.font, entry.name(), paneX, lineY, TEXT, false);
		lineY += 11;
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.size", entry.sizeX(), entry.sizeZ(), entry.sizeY(), entry.blocks()), paneX, lineY, SUBTLE, false);
		lineY += 13;
		List<Material> grid = entry.materials();
		Component gridTitle = Component.translatable("superawesomecraft.builder.materials");
		if (showingJob) {
			if (s.state() == BuilderScreenSync.BUILDING) {
				graphics.text(this.font, Component.translatable("superawesomecraft.builder.progress", s.placed(), s.total()), paneX, lineY, DONE, false);
			} else {
				graphics.text(this.font, Component.translatable("superawesomecraft.builder.planned_at", s.x(), s.y(), s.z()), paneX, lineY, DONE, false);
			}
			lineY += 11;
			for (Component problem : s.problems()) {
				for (var line : this.font.split(problem, WIDTH - PANE_X - 10)) {
					graphics.text(this.font, line, paneX, lineY, TODO, false);
					lineY += 10;
				}
			}
			grid = s.needs();
			gridTitle = Component.translatable(grid.isEmpty() ? "superawesomecraft.builder.has_everything" : "superawesomecraft.builder.still_needs");
			lineY += 2;
		}
		graphics.text(this.font, gridTitle, paneX, lineY, grid.isEmpty() && showingJob ? DONE : TEXT, false);
		lineY += 11;
		int maxRows = Math.max(1, Math.min(GRID_ROWS, (y + HEIGHT - 44 - lineY) / 18));
		int cells = maxRows * GRID_COLUMNS;
		for (int i = 0; i < grid.size() && i < cells; i++) {
			Material material = grid.get(i);
			int cellX = paneX + (i % GRID_COLUMNS) * 44;
			int cellY = lineY + (i / GRID_COLUMNS) * 18;
			if (i == cells - 1 && grid.size() > cells) {
				graphics.text(this.font, Component.translatable("superawesomecraft.builder.more", grid.size() - cells + 1), cellX, cellY + 4, SUBTLE, false);
				break;
			}
			ItemStack stack = new ItemStack(material.item());
			graphics.item(stack, cellX, cellY);
			graphics.text(this.font, "×" + material.count(), cellX + 17, cellY + 4, TEXT, false);
			if (hovering(mouseX, mouseY, cellX, cellY, 42, 16)) {
				graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.builder.material_tooltip", stack.getHoverName(), material.count()), mouseX, mouseY);
			}
		}
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		// 26.3 numbers the left button 1, not 0.
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		double mx = event.x();
		double my = event.y();
		int x = this.left();
		int y = this.top();
		for (int i = 0; i < BIOMES.length; i++) {
			if (hovering(mx, my, x + LIST_X + i * (TAB_W + 2), y + 23, TAB_W, 14)) {
				this.biome = BIOMES[i];
				this.scroll = 0;
				return true;
			}
		}
		List<Entry> shown = this.shown();
		for (int i = 0; i < VISIBLE && i + this.scroll < shown.size(); i++) {
			if (hovering(mx, my, x + LIST_X + 2, y + LIST_Y + 2 + i * ROW, LIST_W - 4, ROW)) {
				this.selected = shown.get(i + this.scroll).id();
				return true;
			}
		}
		for (Button button : this.buttons()) {
			if (button.active && hovering(mx, my, button.x, button.y, button.w, 14)) {
				ClientPlayNetworking.send(new Action(this.builder, button.action, button.action == Action.PLAN ? this.selected : ""));
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.shown().size() - VISIBLE));
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
