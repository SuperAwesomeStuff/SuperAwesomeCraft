package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.village.build.BuildGhosts;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Action;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Entry;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Material;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Status;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The Builder's screens (docs/season-1/villages/README.md#the-builder).
 *
 * <ul>
 * <li>At the Builder's Bench, with a blueprint in hand: pick a vanilla village building from any biome, see it in 3D
 * (drag to turn it) with what it costs, and choose it for the blueprint.</li>
 * <li>On the Builder: what he's building and where, his progress, what's stopping him and what the chest still needs,
 * with Build and Drop for a plan that's waiting and Stop while he builds.</li>
 * </ul>
 */
public class BuilderScreen extends Screen {
	private static final int WIDTH = 330;
	private static final int HEIGHT = 232;
	private static final int TEXT = VillageUi.TEXT;
	private static final int SUBTLE = VillageUi.SUBTLE;
	private static final int DONE = VillageUi.GOOD;
	private static final int TODO = VillageUi.BAD;
	private static final String[] BIOMES = {"plains", "desert", "savanna", "snowy", "taiga"};
	private static final int TAB_W = 46;
	private static final int TAB_Y = 19;
	private static final int LIST_X = 8;
	private static final int LIST_Y = 37;
	private static final int LIST_W = 120;
	private static final int ROW = 12;
	private static final int VISIBLE = 13;
	private static final int PREVIEW_H = 72;
	private static final int GRID_COLUMNS = 4;
	private static final int GRID_ROWS = 3;
	private static final float PITCH = 30.0F;

	/** Buildings' blocks for the preview, as the server sent them. */
	private static final Map<String, BuildGhosts.Preview> PREVIEWS = new ConcurrentHashMap<>();

	private final int builder;
	/** True at the bench (picking a building for a blueprint), false on a Builder (his job). */
	private final boolean bench;
	private final List<Entry> buildings;
	private Status status;
	private String biome = BIOMES[0];
	private String selected = "";
	private int scroll;
	private int ticks;
	private float yaw = 0.0F;
	private String yawFor = "";
	/** Whether the villager this screen belongs to has been seen in the world since it opened. */
	private boolean seenVillager;

	public BuilderScreen(BuilderScreenSync.Payload payload) {
		super(Component.translatable(payload.builder() == BuilderScreenSync.BENCH ? "superawesomecraft.builder.bench_title" : "superawesomecraft.builder.title"));
		this.builder = payload.builder();
		this.bench = payload.builder() == BuilderScreenSync.BENCH;
		this.buildings = payload.buildings();
		this.status = payload.status();
		this.selected = this.status.building();
	}

	/** Keeps a building's blocks for the preview. */
	static void receivePreview(BuildGhosts.Preview preview) {
		PREVIEWS.put(preview.building(), preview);
	}

	public int builder() {
		return this.builder;
	}

	public boolean bench() {
		return this.bench;
	}

	public Status status() {
		return this.status;
	}

	public String selected() {
		return this.selected;
	}

	/** True once the selected building's preview has arrived. For tests. */
	public boolean previewReady() {
		return PREVIEWS.containsKey(this.selected);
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
		return new int[] {this.left() + LIST_X + i * (TAB_W + 2) + TAB_W / 2, this.top() + TAB_Y + 7};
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

	/** The middle of the 3D preview. For tests. */
	public int[] previewCenter() {
		return new int[] {this.paneX() + this.paneW() / 2, this.previewTop() + this.previewH() / 2};
	}

	public float yaw() {
		return this.yaw;
	}

	public void update(Status status) {
		this.status = status;
		if (!this.bench) {
			this.selected = status.building();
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

	/** The right-hand pane: beside the list at the bench, the whole width on a Builder. */
	private int paneX() {
		return this.left() + (this.bench ? 136 : 8);
	}

	private int paneW() {
		return this.bench ? WIDTH - 136 - 8 : 150;
	}

	private int previewTop() {
		return this.top() + LIST_Y - (this.bench ? 0 : 16);
	}

	private int previewH() {
		return this.bench ? PREVIEW_H : 150;
	}

	@Override
	public void onClose() {
		if (!this.bench) {
			ClientPlayNetworking.send(new Action(this.builder, Action.CLOSE, ""));
		}
		super.onClose();
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.selected.isEmpty() && !PREVIEWS.containsKey(this.selected) && this.ticks % 10 == 0) {
			ClientPlayNetworking.send(new Action(this.builder, Action.PREVIEW, this.selected));
		}
		this.ticks++;
		if (this.bench) {
			return;
		}
		// Like vanilla's trade screen, close once the Builder is gone or out of reach.
		// (Only once he's been seen, so a screen opened without him, as the tests do, stays open.)
		var entity = this.minecraft.level == null ? null : this.minecraft.level.getEntity(this.builder);
		if (entity != null) {
			this.seenVillager = true;
		}
		if (this.seenVillager && (entity == null || !entity.isAlive() || this.minecraft.player == null
			|| this.minecraft.player.distanceToSqr(entity) > com.superawesomestuff.craft.village.Talking.RANGE * com.superawesomestuff.craft.village.Talking.RANGE)) {
			this.onClose();
			return;
		}
		if (this.ticks % 20 == 0) {
			ClientPlayNetworking.send(new Action(this.builder, Action.REFRESH, ""));
		}
	}

	// Buttons: each knows where it is, so drawing and clicking agree.

	private record Button(int x, int y, int w, Component label, boolean active, int action) {
	}

	private List<Button> buttons() {
		int y = this.top() + HEIGHT - 22;
		if (this.bench) {
			return List.of(new Button(this.paneX(), y, this.paneW(), Component.translatable("superawesomecraft.builder.choose"), !this.selected.isEmpty(), Action.CHOOSE));
		}
		int right = this.left() + WIDTH - 8;
		return switch (this.status.state()) {
			case BuilderScreenSync.BUILDING -> List.of(new Button(right - 60, y, 60, Component.translatable("superawesomecraft.builder.stop"), true, Action.CANCEL));
			case BuilderScreenSync.PLANNED -> List.of(
				new Button(right - 124, y, 60, Component.translatable("superawesomecraft.builder.build"), this.status.inTheWay() == 0, Action.START),
				new Button(right - 60, y, 60, Component.translatable("superawesomecraft.builder.cancel"), true, Action.CANCEL));
			default -> List.of();
		};
	}

	// Drawing

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int x = this.left();
		int y = this.top();
		VillageUi.panel(graphics, x, y, WIDTH, HEIGHT);
		VillageUi.title(graphics, this.font, this.title, x + 8, y + 7);
		if (this.bench) {
			for (int i = 0; i < BIOMES.length; i++) {
				VillageUi.button(graphics, this.font, x + LIST_X + i * (TAB_W + 2), y + TAB_Y, TAB_W, 14,
					Component.translatable("superawesomecraft.builder.biome." + BIOMES[i]), true, BIOMES[i].equals(this.biome), mouseX, mouseY);
			}
			this.extractList(graphics, x, y, mouseX, mouseY);
			this.extractCatalogueEntry(graphics, y, mouseX, mouseY);
		} else {
			this.extractJob(graphics, x, y, mouseX, mouseY);
		}
		for (Button button : this.buttons()) {
			VillageUi.button(graphics, this.font, button.x, button.y, button.w, 14, button.label, button.active, false, mouseX, mouseY);
		}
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
			String name = this.font.plainSubstrByWidth(entry.name(), LIST_W - 10);
			graphics.text(this.font, name, listX + 5, rowY + 2, light ? 0xFFFFFFFF : TEXT, light);
		}
		if (shown.size() > VISIBLE) {
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.scroll", this.scroll + 1, Math.min(shown.size(), this.scroll + VISIBLE), shown.size()),
				listX, listY + VISIBLE * ROW + 7, SUBTLE, false);
		}
	}

	/** The 3D preview of {@code building}, or a placeholder while its blocks are on the way. */
	private void extractPreview(GuiGraphicsExtractor graphics, String building, int px, int py, int pw, int ph) {
		VillageUi.inset(graphics, px, py, pw, ph, 0xFF6B6B6B);
		BuildGhosts.Preview preview = PREVIEWS.get(building);
		if (preview == null) {
			graphics.text(this.font, "…", px + pw / 2 - 3, py + ph / 2 - 4, 0xFFFFFFFF, true);
			return;
		}
		if (!this.yawFor.equals(building)) {
			this.yaw = frontYaw(preview);
			this.yawFor = building;
		}
		graphics.enableScissor(px + 1, py + 1, px + pw - 1, py + ph - 1);
		BuildingPreviewRenderer.submit(graphics, preview.blocks(), preview.sizeX(), preview.sizeY(), preview.sizeZ(), this.yaw, PITCH,
			px + 1, py + 1, px + pw - 1, py + ph - 1);
		graphics.disableScissor();
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.drag"), px + 4, py + ph - 11, 0xFFE0E0E0, true);
	}

	/** At the bench: the picked building, what it costs, and how blueprints work. */
	private void extractCatalogueEntry(GuiGraphicsExtractor graphics, int y, int mouseX, int mouseY) {
		int paneX = this.paneX();
		int paneW = this.paneW();
		int previewY = y + LIST_Y;
		Entry entry = this.selectedEntry();
		if (entry == null) {
			VillageUi.inset(graphics, paneX, previewY, paneW, PREVIEW_H, 0xFF6B6B6B);
			int lineY = previewY + 8;
			for (var line : this.font.split(Component.translatable("superawesomecraft.builder.bench_how"), paneW - 12)) {
				graphics.text(this.font, line, paneX + 6, lineY, 0xFFFFFFFF, true);
				lineY += 10;
			}
			return;
		}
		this.extractPreview(graphics, entry.id(), paneX, previewY, paneW, PREVIEW_H);
		int lineY = previewY + PREVIEW_H + 4;
		graphics.text(this.font, entry.name(), paneX, lineY, TEXT, false);
		Component size = Component.translatable("superawesomecraft.builder.size", entry.sizeX(), entry.sizeZ(), entry.sizeY(), entry.blocks());
		graphics.text(this.font, size, paneX + paneW - this.font.width(size), lineY, SUBTLE, false);
		lineY += 11;
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.materials"), paneX, lineY, TEXT, false);
		this.extractMaterials(graphics, entry.materials(), paneX, lineY + 10, this.top() + HEIGHT - 24, mouseX, mouseY);
	}

	/** On a Builder: his job, or how to give him one. */
	private void extractJob(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
		Status s = this.status;
		int infoX = this.paneX() + this.paneW() + 8;
		int infoW = x + WIDTH - 8 - infoX;
		if (s.state() == BuilderScreenSync.NONE) {
			int lineY = y + LIST_Y;
			graphics.text(this.font, Component.translatable("superawesomecraft.builder.no_job"), x + 8, lineY, TEXT, false);
			lineY += 14;
			for (var line : this.font.split(Component.translatable("superawesomecraft.builder.job_how"), WIDTH - 16)) {
				graphics.text(this.font, line, x + 8, lineY, SUBTLE, false);
				lineY += 10;
			}
			return;
		}
		this.extractPreview(graphics, s.building(), this.paneX(), this.previewTop(), this.paneW(), this.previewH());
		int lineY = y + LIST_Y - 16;
		graphics.text(this.font, this.font.plainSubstrByWidth(s.name(), infoW), infoX, lineY, TEXT, false);
		lineY += 10;
		graphics.text(this.font, Component.translatable("superawesomecraft.builder.size", s.sizeX(), s.sizeZ(), s.sizeY(), s.total()), infoX, lineY, SUBTLE, false);
		lineY += 11;
		Component where = s.state() == BuilderScreenSync.BUILDING
			? Component.translatable("superawesomecraft.builder.progress", s.placed(), s.total())
			: Component.translatable("superawesomecraft.builder.planned_at", s.x(), s.y(), s.z());
		graphics.text(this.font, where, infoX, lineY, DONE, false);
		lineY += 11;
		for (Component problem : s.problems()) {
			for (var line : this.font.split(problem, infoW)) {
				graphics.text(this.font, line, infoX, lineY, TODO, false);
				lineY += 9;
			}
		}
		lineY += 2;
		List<Material> needs = s.needs();
		graphics.text(this.font, Component.translatable(needs.isEmpty() ? "superawesomecraft.builder.has_everything" : "superawesomecraft.builder.still_needs"),
			infoX, lineY, needs.isEmpty() ? DONE : TEXT, false);
		this.extractMaterials(graphics, needs, infoX, lineY + 10, this.top() + HEIGHT - 24, mouseX, mouseY);
	}

	private void extractMaterials(GuiGraphicsExtractor graphics, List<Material> grid, int gx, int gy, int bottom, int mouseX, int mouseY) {
		int maxRows = Math.max(0, Math.min(GRID_ROWS, (bottom - gy) / 18));
		int cells = maxRows * GRID_COLUMNS;
		for (int i = 0; i < grid.size() && i < cells; i++) {
			Material material = grid.get(i);
			int cellX = gx + (i % GRID_COLUMNS) * 40;
			int cellY = gy + (i / GRID_COLUMNS) * 18;
			if (i == cells - 1 && grid.size() > cells) {
				graphics.text(this.font, Component.translatable("superawesomecraft.builder.more", grid.size() - cells + 1), cellX + 2, cellY + 5, SUBTLE, false);
				break;
			}
			ItemStack stack = new ItemStack(material.item());
			VillageUi.inset(graphics, cellX, cellY, 18, 18, VillageUi.SLOT);
			graphics.item(stack, cellX + 1, cellY + 1);
			graphics.text(this.font, "×" + material.count(), cellX + 20, cellY + 5, TEXT, false);
			if (VillageUi.hovering(mouseX, mouseY, cellX, cellY, 38, 18)) {
				graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.builder.material_tooltip", stack.getHoverName(), material.count()), mouseX, mouseY);
			}
		}
	}

	/** The turn that shows the building's door side first, so the preview starts from the front. */
	private static float frontYaw(BuildGhosts.Preview preview) {
		for (BuildGhosts.GhostBlock block : preview.blocks()) {
			if (block.state().getBlock() instanceof DoorBlock
				&& block.state().getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER) {
				int x = block.pos().getX();
				int z = block.pos().getZ();
				int[] distance = {z, preview.sizeZ() - 1 - z, x, preview.sizeX() - 1 - x};
				float[] yaws = {180.0F, 0.0F, 90.0F, 270.0F};
				int best = 0;
				for (int i = 1; i < 4; i++) {
					if (distance[i] < distance[best]) {
						best = i;
					}
				}
				return yaws[best] + 30.0F;
			}
		}
		return 30.0F;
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
		if (this.bench) {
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
					if (!PREVIEWS.containsKey(this.selected)) {
						ClientPlayNetworking.send(new Action(this.builder, Action.PREVIEW, this.selected));
					}
					return true;
				}
			}
		}
		for (Button button : this.buttons()) {
			if (button.active && VillageUi.hovering(mx, my, button.x, button.y, button.w, 14)) {
				ClientPlayNetworking.send(new Action(this.builder, button.action, button.action == Action.CHOOSE ? this.selected : ""));
				if (button.action == Action.CHOOSE) {
					this.onClose();
				}
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT
			&& VillageUi.hovering(event.x(), event.y(), this.paneX(), this.previewTop(), this.paneW(), this.previewH())) {
			this.yaw = (this.yaw + (float) dx * 2.0F) % 360.0F;
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.bench) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.shown().size() - VISIBLE));
		}
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
