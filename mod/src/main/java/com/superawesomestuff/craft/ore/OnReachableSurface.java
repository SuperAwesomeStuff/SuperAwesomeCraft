package com.superawesomestuff.craft.ore;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

/**
 * Moves a vein to a wall, floor or ceiling that players can get to, so it shows. From a spot in the air somewhere in its column, it
 * looks in a random direction for rock. Without such a spot there's no vein.
 *
 * @param height where to look for the spot in the air
 * @param ground how far below that spot, and below the face it finds, there has to be something to stand on, so nobody has to bridge a lava lake or build up to the roof
 */
public record OnReachableSurface(HeightProvider height, int ground) implements PlacementModifier {
	public static final MapCodec<OnReachableSurface> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		HeightProvider.CODEC.fieldOf("height").forGetter(OnReachableSurface::height),
		ExtraCodecs.POSITIVE_INT.fieldOf("ground").forGetter(OnReachableSurface::ground)).apply(i, OnReachableSurface::new));
	/** What our veins replace. */
	public static final TagKey<Block> ROCK = TagKey.create(Registries.BLOCK, SuperAwesomeCraft.id("nether_ore_replaceables"));
	/** Most spots are inside rock, or have no ground in reach. With this many, most columns find one. */
	private static final int TRIES = 64;
	/** How far away the rock can be. Features may only write one chunk away, so this leaves enough for the vein itself. */
	private static final int REACH = 8;

	@Override
	public MapCodec<OnReachableSurface> codec() {
		return CODEC;
	}

	@Override
	public void modify(PlacementContext context, RandomSource random, BlockPos origin, Consumer<BlockPos> output) {
		for (int tries = 0; tries < TRIES; tries++) {
			BlockPos air = origin.atY(height.sample(random, context.verticalAnchorContext()));
			BlockPos rock = context.level().isEmptyBlock(air) && hasGround(context.level(), air) ? findRock(context.level(), random, air) : null;
			if (rock != null) {
				output.accept(rock);
				return;
			}
		}
	}

	@Override
	public InclusiveRange<Integer> modifyXzDomain(InclusiveRange<Integer> domain) {
		return new InclusiveRange<>(domain.minInclusive() - REACH, domain.maxInclusive() + REACH);
	}

	/** Whether there's something to stand on not far below. Lava isn't. */
	private boolean hasGround(WorldGenLevel level, BlockPos air) {
		for (int down = 1; down <= ground; down++) {
			BlockState state = level.getBlockState(air.below(down));
			if (!state.isAir()) {
				return state.getFluidState().isEmpty();
			}
		}
		return false;
	}

	/** The first block in a random direction. Null if it isn't rock, is too far, or has no ground below the side it's seen from. */
	private BlockPos findRock(WorldGenLevel level, RandomSource random, BlockPos air) {
		double up = random.nextDouble() * 2 - 1;
		double turn = random.nextDouble() * Math.TAU;
		double sideways = Math.sqrt(1 - up * up);
		BlockPos before = air;
		for (double along = 1; along <= REACH; along += 0.5) {
			BlockPos pos = air.offset(Mth.floor(0.5 + Math.cos(turn) * sideways * along), Mth.floor(0.5 + up * along), Mth.floor(0.5 + Math.sin(turn) * sideways * along));
			BlockState state = level.getBlockState(pos);
			if (!state.isAir()) {
				// Vanilla's ore ends up a block lower than where it's placed, on average.
				return state.is(ROCK) && hasGround(level, before) ? pos.above() : null;
			}
			before = pos;
		}
		return null;
	}
}
