package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.build.BuildGhosts;
import com.superawesomestuff.craft.village.build.BuilderScreenSync.Material;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** What the Builder's Bench and the Builder's screen both draw: a building in 3D, and a grid of materials. */
final class BuilderUi {
	static final float PITCH = 30.0F;
	private static final int GRID_COLUMNS = 4;

	/** Buildings' blocks for the preview, as the server sent them. */
	private static final Map<String, BuildGhosts.Preview> PREVIEWS = new ConcurrentHashMap<>();

	private BuilderUi() {
	}

	static void receivePreview(BuildGhosts.Preview preview) {
		PREVIEWS.put(preview.building(), preview);
	}

	static boolean hasPreview(String building) {
		return PREVIEWS.containsKey(building);
	}

	/** Which way a preview is turned, so dragging turns it and a new building starts from its front. */
	static final class Turn {
		float yaw;
		String building = "";
	}

	/** {@code building} in 3D, or "…" while its blocks are on the way. */
	static void preview(GuiGraphicsExtractor graphics, Font font, String building, Turn turn, int px, int py, int pw, int ph) {
		VillageUi.inset(graphics, px, py, pw, ph, 0xFF6B6B6B);
		BuildGhosts.Preview preview = PREVIEWS.get(building);
		if (preview == null) {
			graphics.text(font, "…", px + pw / 2 - 3, py + ph / 2 - 4, 0xFFFFFFFF, true);
			return;
		}
		if (!turn.building.equals(building)) {
			turn.yaw = frontYaw(preview);
			turn.building = building;
		}
		graphics.enableScissor(px + 1, py + 1, px + pw - 1, py + ph - 1);
		BuildingPreviewRenderer.submit(graphics, preview.blocks(), preview.sizeX(), preview.sizeY(), preview.sizeZ(), turn.yaw, PITCH,
			px + 1, py + 1, px + pw - 1, py + ph - 1);
		graphics.disableScissor();
		graphics.text(font, Component.translatable("superawesomecraft.builder.drag"), px + 4, py + ph - 11, 0xFFE0E0E0, true);
	}

	/** A grid of materials from {@code (gx, gy)}, as many rows as fit above {@code bottom}. */
	static void materials(GuiGraphicsExtractor graphics, Font font, List<Material> grid, int gx, int gy, int bottom, int mouseX, int mouseY) {
		int rows = Math.max(0, (bottom - gy) / 18);
		int cells = rows * GRID_COLUMNS;
		for (int i = 0; i < grid.size() && i < cells; i++) {
			Material material = grid.get(i);
			int cellX = gx + (i % GRID_COLUMNS) * 40;
			int cellY = gy + (i / GRID_COLUMNS) * 18;
			if (i == cells - 1 && grid.size() > cells) {
				graphics.text(font, Component.translatable("superawesomecraft.builder.more", grid.size() - cells + 1), cellX + 2, cellY + 5, VillageUi.SUBTLE, false);
				break;
			}
			ItemStack stack = new ItemStack(material.item());
			VillageUi.inset(graphics, cellX, cellY, 18, 18, VillageUi.SLOT);
			graphics.item(stack, cellX + 1, cellY + 1);
			graphics.text(font, "×" + material.count(), cellX + 20, cellY + 5, VillageUi.TEXT, false);
			if (VillageUi.hovering(mouseX, mouseY, cellX, cellY, 38, 18)) {
				graphics.setTooltipForNextFrame(Component.translatable("superawesomecraft.builder.material_tooltip", stack.getHoverName(), material.count()), mouseX, mouseY);
			}
		}
	}

	/** The turn that shows the building's door side first. */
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
}
