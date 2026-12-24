package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.superawesomestuff.craft.village.build.BuildGhosts;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jspecify.annotations.Nullable;

/** A building in 3D that you drag to turn, on the Builder's Bench and the Builder's screen. */
final class BuildingPreview extends AbstractWidget {
	static final int WIDTH = 80;
	static final int HEIGHT = 68;
	private static final float PITCH = 30.0F;
	/** Buildings' blocks, as the server sent them. */
	private static final Map<String, BuildGhosts.Preview> RECEIVED = new ConcurrentHashMap<>();

	/** The building's id, or "" for an empty box. */
	private String building = "";
	private float yaw;
	/** Whether {@link #yaw} has been set to the building's front. */
	private boolean faced;

	BuildingPreview() {
		super(0, 0, WIDTH, HEIGHT, CommonComponents.EMPTY);
	}

	static void receive(BuildGhosts.Preview preview) {
		RECEIVED.put(preview.building(), preview);
	}

	void show(String building) {
		if (!building.equals(this.building)) {
			this.building = building;
			this.faced = false;
		}
		this.setTooltip(this.ready() ? Tooltip.create(Component.translatable("superawesomecraft.builder.drag")) : null);
	}

	/** Whether there's a building to show and its blocks have arrived. */
	boolean ready() {
		return RECEIVED.containsKey(this.building);
	}

	float yaw() {
		return this.yaw;
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		int x = this.getX();
		int y = this.getY();
		VanillaUi.portraitBox(graphics, x, y, WIDTH, HEIGHT);
		if (this.building.isEmpty()) {
			return;
		}
		BuildGhosts.Preview preview = RECEIVED.get(this.building);
		if (preview == null) {
			graphics.centeredText(Minecraft.getInstance().font, CommonComponents.ELLIPSIS, x + WIDTH / 2, y + HEIGHT / 2 - 4, VanillaUi.DISABLED);
			return;
		}
		if (!this.faced) {
			this.yaw = frontYaw(preview);
			this.faced = true;
		}
		graphics.enableScissor(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1);
		BuildingPreviewRenderer.submit(graphics, preview.blocks(), preview.sizeX(), preview.sizeY(), preview.sizeZ(), this.yaw, PITCH,
			x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1);
		graphics.disableScissor();
		if (this.isHovered()) {
			graphics.requestCursor(CursorTypes.RESIZE_EW);
		}
	}

	@Override
	protected void onDrag(MouseButtonEvent event, double dx, double dy) {
		this.yaw = (this.yaw + (float) dx * 2.0F) % 360.0F;
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
	}

	@Override
	public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
		return null;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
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
