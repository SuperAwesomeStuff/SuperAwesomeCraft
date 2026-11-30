package com.superawesomestuff.craft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A block's model quads with our own colour and alpha, for the Builder's ghost and preview. Blocks drawn by a block
 * entity (chests, beds, signs) have no quads and draw nothing here; the ghost's coloured film still shows them.
 */
final class GhostModels {
	/** Grass and leaves are grey in their textures and tinted in the world; ghosts use one plain green. */
	private static final int FOLIAGE = 0xFF6FA84A;
	private static final Map<BlockState, Quads> CACHE = new ConcurrentHashMap<>();

	private record Quads(Map<Direction, List<BakedQuad>> culled, List<BakedQuad> unculled) {
		boolean isEmpty() {
			return this.unculled.isEmpty() && this.culled.values().stream().allMatch(List::isEmpty);
		}
	}

	private GhostModels() {
	}

	static void clear() {
		CACHE.clear();
	}

	private static Quads quads(BlockState state) {
		return CACHE.computeIfAbsent(state, s -> {
			List<BlockStateModelPart> parts = new ArrayList<>();
			Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s).collectParts(RandomSource.create(42L), parts);
			Map<Direction, List<BakedQuad>> culled = new EnumMap<>(Direction.class);
			List<BakedQuad> unculled = new ArrayList<>();
			for (BlockStateModelPart part : parts) {
				for (Direction direction : Direction.values()) {
					culled.computeIfAbsent(direction, d -> new ArrayList<>()).addAll(part.getQuads(direction));
				}
				unculled.addAll(part.getQuads(null));
			}
			return new Quads(culled, unculled);
		});
	}

	static boolean hasModel(BlockState state) {
		return !quads(state).isEmpty();
	}

	/**
	 * Emits {@code state}'s quads into {@code buffer} at {@code pose}, faded to {@code alpha} and lightly shaded by side.
	 * Faces whose direction {@code hide} accepts are skipped (for example faces against another solid ghost block).
	 */
	static void emit(PoseStack.Pose pose, VertexConsumer buffer, BlockState state, float alpha, @Nullable Predicate<Direction> hide) {
		Quads quads = quads(state);
		QuadInstance instance = new QuadInstance();
		instance.setLightCoords(0xF000F0);
		for (Direction direction : Direction.values()) {
			if (hide != null && hide.test(direction)) {
				continue;
			}
			for (BakedQuad quad : quads.culled.get(direction)) {
				put(pose, buffer, quad, alpha, instance);
			}
		}
		for (BakedQuad quad : quads.unculled) {
			put(pose, buffer, quad, alpha, instance);
		}
	}

	private static void put(PoseStack.Pose pose, VertexConsumer buffer, BakedQuad quad, float alpha, QuadInstance instance) {
		int base = quad.materialInfo().isTinted() ? FOLIAGE : 0xFFFFFFFF;
		float shade = switch (quad.direction()) {
			case UP -> 1.0F;
			case DOWN -> 0.5F;
			case NORTH, SOUTH -> 0.8F;
			default -> 0.6F;
		};
		int color = ARGB.color(Math.round(alpha * 255), Math.round(ARGB.red(base) * shade), Math.round(ARGB.green(base) * shade),
			Math.round(ARGB.blue(base) * shade));
		instance.setColor(color);
		buffer.putBakedQuad(pose, quad, instance);
	}
}
