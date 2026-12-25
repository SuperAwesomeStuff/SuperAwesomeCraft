package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.StrongholdLayout.Ground;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Spike;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Where the warnings on the surface stand. The idea is one for marking nuclear waste (docs/research/builders-and-warnings.md):
 * bursts of long spikes that each fan out from one point, as if something came up through the ground.
 */
final class StrongholdWarnings {
	/** How long the longest spike of each burst is. */
	private static final int[] BURSTS = {30, 22, 16};
	/** From the middle of the slab to where a burst starts. */
	private static final int DISTANCE = 16;
	/** How deep the point is that they fan out from. */
	private static final int BURIED = 3;
	private static final int LONG = 5, SHORT = 5;

	private final RandomSource random;
	private final List<Spike> spikes = new ArrayList<>();

	private StrongholdWarnings(RandomSource random) {
		this.random = random;
	}

	static List<Spike> create(int x, int z, RandomSource random, Ground ground) {
		StrongholdWarnings out = new StrongholdWarnings(random);
		double turn = random.nextDouble() * Math.PI * 2;
		for (int i = 0; i < BURSTS.length; i++) {
			double away = turn + (i + out.between(-0.12, 0.12)) * Math.PI * 2 / BURSTS.length;
			int bx = x + (int) Math.round(Math.cos(away) * DISTANCE), bz = z + (int) Math.round(Math.sin(away) * DISTANCE);
			out.burst(new BlockPos(bx, ground.at(bx, bz) - BURIED, bz), away, BURSTS[i]);
		}
		return out.spikes;
	}

	/** One long spike that's nearly upright, some that lean well over, and short ones low down between them. */
	private void burst(BlockPos root, double away, int length) {
		spike(root, away + between(-0.6, 0.6), between(8, 16), length);
		double turn = random.nextDouble() * Math.PI * 2;
		for (int i = 0; i < LONG; i++) {
			double angle = turn + (i + between(-0.2, 0.2)) * Math.PI * 2 / LONG;
			// Ones that point at the slab stand up straighter, so that they don't hide it.
			double tilt = Math.cos(angle - away) < -0.4 ? between(22, 28) : between(32, 54);
			spike(root, angle, tilt, length * between(0.55, 0.88));
		}
		for (int i = 0; i < SHORT; i++) {
			spike(root, turn + (i + between(0.2, 0.8)) * Math.PI * 2 / SHORT, between(50, 70), length * between(0.4, 0.55));
		}
	}

	/** @param tilt degrees from upright */
	private void spike(BlockPos root, double angle, double tilt, double length) {
		double out = Math.sin(tilt * Mth.DEG_TO_RAD) * length, up = Math.cos(tilt * Mth.DEG_TO_RAD) * length;
		BlockPos tip = root.offset((int) Math.round(Math.cos(angle) * out), (int) Math.round(up), (int) Math.round(Math.sin(angle) * out));
		spikes.add(new Spike(root, tip, (float) (1 + length / 13)));
	}

	private double between(double from, double to) {
		return Mth.lerp(random.nextDouble(), from, to);
	}
}
