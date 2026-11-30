package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.superawesomestuff.craft.village.build.BuildGhosts;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Draws Builders' planned buildings in the world the way Litematica draws a schematic (docs/research/litematica-rendering.md):
 * ghost blocks at half opacity with a sky-blue film and edges where nothing's built yet, a red film where something else
 * is in the way, orange where the right block faces the wrong way, nothing where the right block is already there, and
 * a yellow box around the whole building. Each block is checked against the world every frame.
 */
public final class BuildGhostRenderer {
	static final float GHOST_ALPHA = 0.5F;
	static final int MISSING = 0x2C33B3E6;
	static final int MISSING_EDGE = 0xFF33B3E6;
	static final int IN_THE_WAY = 0x4CFF3333;
	static final int IN_THE_WAY_EDGE = 0xFFFF3333;
	static final int WRONG_STATE = 0x4CFF9010;
	static final int WRONG_STATE_EDGE = 0xFFFF9010;
	static final int BOX = 0xFFFFB300;
	/** How far away ghost blocks are drawn. */
	private static final double DRAW_DISTANCE = 128;

	public enum Look {
		/** The right block is already there: nothing is drawn. */
		DONE,
		/** Air or grass: the ghost block with a sky-blue film. */
		MISSING,
		/** The right block facing the wrong way: an orange film. */
		WRONG_STATE,
		/** Something else is in the way: a red film. */
		IN_THE_WAY
	}

	private record Ghost(List<BuildGhosts.GhostBlock> blocks, Map<BlockPos, BlockState> byPos, BlockPos min, BlockPos max) {
	}

	private static final Map<Integer, Ghost> GHOSTS = new ConcurrentHashMap<>();

	private BuildGhostRenderer() {
	}

	static void init() {
		ClientPlayNetworking.registerGlobalReceiver(BuildGhosts.Payload.TYPE, (payload, context) -> {
			if (payload.blocks().isEmpty()) {
				GHOSTS.remove(payload.builder());
				return;
			}
			Map<BlockPos, BlockState> byPos = new HashMap<>();
			for (BuildGhosts.GhostBlock block : payload.blocks()) {
				byPos.put(block.pos(), block.state());
			}
			GHOSTS.put(payload.builder(), new Ghost(payload.blocks(), byPos, payload.min(), payload.max()));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			GHOSTS.clear();
			GhostModels.clear();
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(BuildGhostRenderer::render);
	}

	/** How many Builders' ghosts this client is showing. For tests. */
	public static int showing() {
		return GHOSTS.size();
	}

	/** How the ghost block at {@code pos} looks now, or null if no ghost has a block there. For tests. */
	public static Look lookAt(BlockPos pos) {
		ClientLevel level = Minecraft.getInstance().level;
		for (Ghost ghost : GHOSTS.values()) {
			BlockState target = ghost.byPos.get(pos);
			if (target != null && level != null) {
				return look(level.getBlockState(pos), target);
			}
		}
		return null;
	}

	static Look look(BlockState current, BlockState target) {
		if (current.equals(target)) {
			return Look.DONE;
		}
		if (current.is(target.getBlock())) {
			return Look.WRONG_STATE;
		}
		if (current.isAir() || current.canBeReplaced()) {
			return Look.MISSING;
		}
		return Look.IN_THE_WAY;
	}

	private static void render(LevelRenderContext context) {
		ClientLevel level = Minecraft.getInstance().level;
		if (GHOSTS.isEmpty() || level == null) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		SubmitNodeCollector out = context.submitNodeCollector();
		for (Ghost ghost : GHOSTS.values()) {
			poseStack.pushPose();
			poseStack.translate(ghost.min.getX() - camera.x, ghost.min.getY() - camera.y, ghost.min.getZ() - camera.z);
			VoxelShape box = Shapes.create(0, 0, 0, ghost.max.getX() - ghost.min.getX() + 1, ghost.max.getY() - ghost.min.getY() + 1,
				ghost.max.getZ() - ghost.min.getZ() + 1);
			out.submitShapeOutline(poseStack, box, RenderTypes.lines(), BOX, 1.0F, false);
			poseStack.popPose();
			for (BuildGhosts.GhostBlock block : ghost.blocks) {
				BlockPos pos = block.pos();
				if (pos.distToCenterSqr(camera) > DRAW_DISTANCE * DRAW_DISTANCE) {
					continue;
				}
				BlockState current = level.getBlockState(pos);
				Look look = look(current, block.state());
				if (look == Look.DONE) {
					continue;
				}
				poseStack.pushPose();
				poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
				switch (look) {
					case MISSING -> {
						BlockState target = block.state();
						out.submitCustomGeometry(poseStack, Sheets.translucentBlockItemSheet(), (pose, buffer) ->
							GhostModels.emit(pose, buffer, target, GHOST_ALPHA, direction -> hidden(ghost, level, pos, direction)));
						film(poseStack, out, MISSING);
						VoxelShape shape = target.getShape(level, pos);
						out.submitShapeOutline(poseStack, shape.isEmpty() ? Shapes.block() : shape, RenderTypes.lines(), MISSING_EDGE, 1.0F, false);
					}
					case WRONG_STATE -> {
						film(poseStack, out, WRONG_STATE);
						out.submitShapeOutline(poseStack, Shapes.block(), RenderTypes.lines(), WRONG_STATE_EDGE, 1.0F, false);
					}
					default -> {
						film(poseStack, out, IN_THE_WAY);
						out.submitShapeOutline(poseStack, Shapes.block(), RenderTypes.lines(), IN_THE_WAY_EDGE, 1.0F, false);
					}
				}
				poseStack.popPose();
			}
		}
	}

	/** Faces against another solid ghost block (or a solid block already built there) are hidden, as in Litematica. */
	private static boolean hidden(Ghost ghost, ClientLevel level, BlockPos pos, Direction direction) {
		BlockPos next = pos.relative(direction);
		BlockState neighbour = ghost.byPos.get(next);
		if (neighbour != null && neighbour.isSolidRender() && !level.getBlockState(next).equals(neighbour)) {
			return true;
		}
		return level.getBlockState(next).isSolidRender();
	}

	/** A coloured film over a block, a hair larger than it so it doesn't flicker against the block's faces. */
	private static void film(PoseStack poseStack, SubmitNodeCollector out, int color) {
		out.submitCustomGeometry(poseStack, RenderTypes.debugFilledBox(), (pose, buffer) -> box(pose, buffer, -0.002F, 1.002F, color));
	}

	private static void box(PoseStack.Pose pose, VertexConsumer buffer, float lo, float hi, int color) {
		// Down, up, north, south, west, east.
		quad(pose, buffer, color, lo, lo, lo, hi, lo, lo, hi, lo, hi, lo, lo, hi);
		quad(pose, buffer, color, lo, hi, lo, lo, hi, hi, hi, hi, hi, hi, hi, lo);
		quad(pose, buffer, color, lo, lo, lo, lo, hi, lo, hi, hi, lo, hi, lo, lo);
		quad(pose, buffer, color, lo, lo, hi, hi, lo, hi, hi, hi, hi, lo, hi, hi);
		quad(pose, buffer, color, lo, lo, lo, lo, lo, hi, lo, hi, hi, lo, hi, lo);
		quad(pose, buffer, color, hi, lo, lo, hi, hi, lo, hi, hi, hi, hi, lo, hi);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int color, float... xyz) {
		for (int i = 0; i < 12; i += 3) {
			buffer.addVertex(pose, xyz[i], xyz[i + 1], xyz[i + 2]).setColor(color);
		}
	}
}
