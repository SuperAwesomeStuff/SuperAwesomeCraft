package com.superawesomestuff.craft.beacon;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The rules of the power beacon (docs/season-1/beacons/README.md). Every block in the pyramid gives power by material; the
 * first effect at level I is free, every other step (another effect, or a level on one) costs a flat amount, and whatever
 * power is left over is range. A beacon's setup is the list of steps in the order they were added, so if the pyramid
 * loses power the latest steps switch off first and come back when the power does.
 */
public final class BeaconPower {
	/** Every effect a beacon can give, in screen order. The order is also the menu's button numbering. */
	public static final List<Holder<MobEffect>> EFFECTS = List.of(
		MobEffects.SPEED, MobEffects.HASTE, MobEffects.JUMP_BOOST, MobEffects.STRENGTH, MobEffects.RESISTANCE, MobEffects.REGENERATION,
		MobEffects.FIRE_RESISTANCE, MobEffects.NIGHT_VISION, MobEffects.INVISIBILITY, MobEffects.SLOW_FALLING);
	/** The first this many effects have no level limit; the rest only have level I (higher levels do nothing in the game). */
	public static final int SCALING = 6;
	/** The game can't hold an effect above level 256 (amplifier 255). */
	public static final int TOP_LEVEL = 256;

	private BeaconPower() {
	}

	public static int maxLevel(int effect) {
		return effect < SCALING ? TOP_LEVEL : 1;
	}

	public static int index(Holder<MobEffect> effect) {
		return EFFECTS.indexOf(effect);
	}

	/** What {@code steps} steps cost: the first is free. */
	public static int cost(int steps, int stepCost) {
		return Math.max(0, steps - 1) * stepCost;
	}

	/** Range in blocks for a pyramid of {@code power} running {@code activeSteps} steps. */
	public static int range(int power, int activeSteps, int baseRange, int stepCost) {
		return baseRange + Math.max(0, power - cost(activeSteps, stepCost));
	}

	/** How many of the steps, from the first, the power can pay for. */
	public static int affordable(List<Integer> steps, int power, int stepCost) {
		if (steps.isEmpty()) {
			return 0;
		}
		return Math.min(steps.size(), power / stepCost + 1);
	}

	/** Each effect's level in the first {@code count} steps. */
	public static int[] levels(List<Integer> steps, int count) {
		int[] levels = new int[EFFECTS.size()];
		for (int i = 0; i < count && i < steps.size(); i++) {
			int effect = steps.get(i);
			if (effect >= 0 && effect < levels.length) {
				levels[effect]++;
			}
		}
		return levels;
	}

	/** Whether one more level of {@code effect} can go on: under its limit, and paid for by the pyramid. */
	public static boolean canAdd(List<Integer> steps, int effect, int power, int stepCost) {
		if (effect < 0 || effect >= EFFECTS.size()) {
			return false;
		}
		if (levels(steps, steps.size())[effect] >= maxLevel(effect)) {
			return false;
		}
		return cost(steps.size() + 1, stepCost) <= power && affordable(steps, power, stepCost) == steps.size();
	}

	/** Adds a level of {@code effect} if it can go on. */
	public static boolean add(List<Integer> steps, int effect, int power, int stepCost) {
		if (!canAdd(steps, effect, power, stepCost)) {
			return false;
		}
		steps.add(effect);
		return true;
	}

	/** Takes the latest level of {@code effect} off. */
	public static boolean remove(List<Integer> steps, int effect) {
		int last = steps.lastIndexOf(effect);
		if (last < 0) {
			return false;
		}
		steps.remove(last);
		return true;
	}

	/** The power one block gives, or 0 if it can't be part of a pyramid. */
	public static int blockPower(BlockState state) {
		Integer power = BeaconConfig.get().blockPower.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
		if (power != null) {
			return power;
		}
		return state.is(BlockTags.BEACON_BASE_BLOCKS) ? 1 : 0;
	}

	public record Pyramid(int layers, int power) {
	}

	/** Counts complete layers under the beacon at x, y, z, up to the configured most, and their power. */
	public static Pyramid scan(Level level, int x, int y, int z) {
		int layers = 0;
		int power = 0;
		int most = BeaconConfig.get().maxLayers;
		for (int step = 1; step <= most; step++) {
			int ly = y - step;
			if (ly < level.getMinY()) {
				break;
			}
			int layerPower = 0;
			boolean complete = true;
			for (int lx = x - step; lx <= x + step && complete; lx++) {
				for (int lz = z - step; lz <= z + step; lz++) {
					int blockPower = blockPower(level.getBlockState(new BlockPos(lx, ly, lz)));
					if (blockPower <= 0) {
						complete = false;
						break;
					}
					layerPower += blockPower;
				}
			}
			if (!complete) {
				break;
			}
			layers = step;
			power += layerPower;
		}
		return new Pyramid(layers, power);
	}
}
