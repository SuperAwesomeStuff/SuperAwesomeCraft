package com.superawesomestuff.craft.stronghold;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which block goes where. Every part of a room has one block of its own, and anything that varies does so in patches a few blocks
 * wide: mixing blocks one by one only makes noise (docs/research/minecraft-building.md#palettes). The same position always gives the same block, so parts drawn in
 * different chunks match up.
 *
 * <p>Nothing here may be something that opens the Nether or starts brewing: no Soul Soil, Soul Sand, Nether Wart, quartz or
 * glowstone (docs/design-map.md#the-nether-stronghold).
 */
final class StrongholdBlocks {
	/** From root to tip. */
	private static final Block[] SPIKE = {Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.BLACKSTONE};

	private final long seed;

	StrongholdBlocks(long seed) {
		this.seed = seed;
	}

	/** A steady random number from 0 to 1 for a position. {@code salt} gives a different one for each use. */
	float random(int x, int y, int z, int salt) {
		long h = seed + salt * 0x9E3779B97F4A7C15L;
		h = (h ^ x * 0xBF58476D1CE4E5B9L) * 0x94D049BB133111EBL;
		h = (h ^ (h >>> 29) ^ y * 0xD6E8FEB86659FD93L) * 0xBF58476D1CE4E5B9L;
		h = (h ^ (h >>> 32) ^ z * 0x9E3779B97F4A7C15L) * 0x94D049BB133111EBL;
		return ((h ^ (h >>> 31)) >>> 40) / (float) (1 << 24);
	}

	float random(BlockPos pos, int salt) {
		return random(pos.getX(), pos.getY(), pos.getZ(), salt);
	}

	/** Like {@link #random}, but nearby positions get similar numbers, so it makes patches about {@code size} blocks wide. */
	float patch(BlockPos pos, float size, int salt) {
		float x = pos.getX() / size, y = pos.getY() / size, z = pos.getZ() / size;
		int x0 = Mth.floor(x), y0 = Mth.floor(y), z0 = Mth.floor(z);
		float fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0);
		float[] layer = new float[2];
		for (int dy = 0; dy < 2; dy++) {
			layer[dy] = Mth.lerp(fz,
				Mth.lerp(fx, random(x0, y0 + dy, z0, salt), random(x0 + 1, y0 + dy, z0, salt)),
				Mth.lerp(fx, random(x0, y0 + dy, z0 + 1, salt), random(x0 + 1, y0 + dy, z0 + 1, salt)));
		}
		return Mth.lerp(fy, layer[0], layer[1]);
	}

	private static float smooth(float t) {
		return t * t * (3 - 2 * t);
	}

	private static float ramp(float from, float to, float value) {
		return smooth(Math.clamp((value - from) / (to - from), 0F, 1F));
	}

	/** Whether Nether growth has covered this spot. It takes the plain walls first, so the piers and ribs still show through. */
	boolean overgrown(BlockPos pos, Blueprint.Part part, float closeness) {
		float reached = Mth.lerp(ramp(0.35F, 1, closeness), 0.05F, 0.82F) - (part.frame ? 0.35F : 0);
		return closeness > 0.35F && patch(pos, 6, 1) * 0.75F + patch(pos, 2.5F, 2) * 0.25F < reached;
	}

	/** What the builders used. Each part of a room has one block, and only ever wears or gathers moss. */
	BlockState planned(BlockPos pos, Blueprint.Part part, StrongholdPalette palette) {
		return state(switch (part) {
			case WALL -> worn(pos, palette.wall());
			case CEILING -> worn(pos, palette.ceiling());
			case PIER, RIB -> worn(pos, palette.frame());
			case BAND -> palette.band();
			case FLOOR -> worn(pos, palette.floor());
			case LANE -> palette.lane();
			case ROUGH -> patch(pos, 3, 5) < 0.3F ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE;
			case PROP -> throw new IllegalArgumentException("A prop has a block of its own");
		});
	}

	private Block worn(BlockPos pos, StrongholdPalette.Material material) {
		if (patch(pos, 3, 3) < 0.38F && random(pos, 4) < 0.6F) {
			return material.worn();
		}
		return material.block() == Blocks.STONE_BRICKS && patch(pos, 3, 5) < 0.27F ? Blocks.MOSSY_STONE_BRICKS : material.block();
	}

	/** Rock that nobody cut. */
	BlockState rock(BlockPos pos) {
		float r = patch(pos, 6, 27);
		return state(r < 0.36F ? Blocks.TUFF : r > 0.68F ? Blocks.SMOOTH_BASALT : Blocks.DEEPSLATE);
	}

	/** Netherrack, with veins of magma and patches of wart and blackstone. {@code top} is ground you can walk on. */
	BlockState growth(BlockPos pos, boolean top) {
		if (Math.abs(patch(pos, 5, 9) - 0.5F) < 0.01F) {
			return state(Blocks.MAGMA_BLOCK);
		}
		float kind = patch(pos, 4, 10);
		if (kind < 0.27F) {
			return state(Blocks.NETHER_WART_BLOCK);
		}
		if (kind > 0.74F) {
			return state(Blocks.BLACKSTONE);
		}
		return state(top && patch(pos, 5, 6) < 0.55F ? Blocks.CRIMSON_NYLIUM : Blocks.NETHERRACK);
	}

	/** What the portal does to stone right next to it. */
	BlockState burnt(BlockPos pos) {
		return state(patch(pos, 4, 10) > 0.68F ? Blocks.BLACKSTONE : random(pos, 105) < 0.05F ? Blocks.MAGMA_BLOCK : Blocks.NETHERRACK);
	}

	BlockState rubble(BlockPos pos) {
		return state(patch(pos, 2.5F, 7) < 0.45F ? Blocks.COBBLED_DEEPSLATE : Blocks.COBBLESTONE);
	}

	/** The black slab on the surface: a rim, cracks that run out from the middle, and moss creeping in from the grass. */
	BlockState slab(BlockPos pos, double out, int radius) {
		if (patch(pos, 3, 17) < 0.2F + out / radius * 0.22F) {
			return state(Blocks.MOSS_BLOCK);
		}
		if (out > radius - 2) {
			return state(Blocks.POLISHED_DEEPSLATE);
		}
		boolean crack = Math.abs(patch(pos, 5, 11) - 0.5F) < 0.04F;
		return state(crack ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE_TILES);
	}

	/** Paler where they all meet, and black at the tips. */
	BlockState spike(BlockPos pos, double along) {
		int shade = (int) (along * SPIKE.length + random(pos, 13) * 0.8 - 0.4);
		return state(SPIKE[Math.clamp(shade, 0, SPIKE.length - 1)]);
	}

	static BlockState state(Block block) {
		return block.defaultBlockState();
	}
}
