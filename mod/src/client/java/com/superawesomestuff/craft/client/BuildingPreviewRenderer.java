package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.superawesomestuff.craft.village.build.BuildGhosts;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The 3D preview of a building on the Builder's screen: the building's real blocks, turned by {@code yaw} and tilted so
 * its roof and front show. Drawn into its own texture and redrawn only when the building or the angle changes.
 */
public class BuildingPreviewRenderer extends PictureInPictureRenderer<BuildingPreviewRenderer.State> {
	/** What to draw: blocks relative to the building's corner, its size, the angle, and where on screen. */
	public record State(List<BuildGhosts.GhostBlock> blocks, int sizeX, int sizeY, int sizeZ, float yaw, float pitch,
		int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds)
		implements PictureInPictureRenderState {
	}

	private @Nullable State drawn;

	/** Adds a preview of {@code blocks} filling the box from (x0, y0) to (x1, y1). */
	public static void submit(GuiGraphicsExtractor graphics, List<BuildGhosts.GhostBlock> blocks, int sizeX, int sizeY, int sizeZ,
		float yaw, float pitch, int x0, int y0, int x1, int y1) {
		// Fit the building's widest turned footprint and its height into the box.
		double across = Math.sqrt(sizeX * sizeX + sizeZ * sizeZ);
		double tall = sizeY * 0.9 + across * 0.45;
		float scale = (float) Math.min((x1 - x0) / (across * 0.95), (y1 - y0) / (tall * 0.9));
		ScreenRectangle scissor = graphics.scissorStack.peek();
		graphics.guiRenderState.addPicturesInPictureState(new State(blocks, sizeX, sizeY, sizeZ, yaw, pitch, x0, y0, x1, y1, scale, scissor,
			PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissor)));
	}

	@Override
	public Class<State> getRenderStateClass() {
		return State.class;
	}

	@Override
	protected boolean textureIsReadyToBlit(State state) {
		return state.equals(this.drawn);
	}

	@Override
	protected float getTranslateY(int height, int guiScale) {
		return height / 2.0F;
	}

	@Override
	protected void renderToTexture(State state, PoseStack poseStack, SubmitNodeCollector out) {
		this.drawn = state;
		Map<BlockPos, BlockState> byPos = new HashMap<>();
		for (BuildGhosts.GhostBlock block : state.blocks()) {
			byPos.put(block.pos(), block.state());
		}
		Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
		poseStack.rotateDegrees(Axis.XP, 180.0F + state.pitch());
		poseStack.rotateDegrees(Axis.YP, state.yaw());
		poseStack.translate(-state.sizeX() / 2.0F, -state.sizeY() / 2.0F, -state.sizeZ() / 2.0F);
		for (BuildGhosts.GhostBlock block : state.blocks()) {
			BlockPos pos = block.pos();
			BlockState blockState = block.state();
			poseStack.pushPose();
			poseStack.translate(pos.getX(), pos.getY(), pos.getZ());
			out.submitCustomGeometry(poseStack, Sheets.cutoutBlockItemSheet(), (pose, buffer) -> GhostModels.emit(pose, buffer, blockState, 1.0F,
				direction -> {
					BlockState next = byPos.get(pos.relative(direction));
					return next != null && next.isSolidRender();
				}));
			poseStack.popPose();
		}
	}

	@Override
	protected String getTextureLabel() {
		return "building preview";
	}
}
