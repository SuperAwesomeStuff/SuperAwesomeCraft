package com.superawesomestuff.craft.stronghold;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * What {@link HordeFight} needs to know about the place it's in. Every position is counted from the middle of the floor.
 *
 * @param circles where the worshippers stand, the ones that fill up first in front. He comes down in the first one in the first wave, and so on
 * @param seat where the necromancer floats while nothing can hurt him, in the middle of everything
 * @param waits where he floats before the fight starts, in sight of whoever arrives
 * @param entrances where the horde comes from, the main one first
 * @param posts where crossbow piglins keep watch, each across from the one before
 * @param yard whether standing here starts the fight
 */
public record Ground(List<Circle> circles, BlockPos seat, BlockPos waits, List<BlockPos> entrances, List<BlockPos> posts, Predicate<BlockPos> yard) {
	/** For a fight out in the open, with no arena round it. */
	static final Ground ANYWHERE = new Ground(List.of(Circle.at(12, 0, 0), Circle.at(-12, 0, 0)), new BlockPos(0, 10, 0), new BlockPos(0, 10, 0),
		List.of(new BlockPos(0, 0, 20), new BlockPos(0, 0, -20)), List.of(), at -> true);

	/**
	 * How many of the worshippers stand in each circle. The first two share a small number. Once there are enough for two or more in every
	 * circle, the rest get a quarter each, rounded down, and what's left goes to the first two.
	 *
	 * @param all an even number
	 */
	int[] share(int all) {
		int[] each = new int[this.circles.size()];
		int others = each.length - 2, left = all;
		if (all >= each.length * 2) {
			for (int c = 2; c < each.length; c++) {
				each[c] = all / each.length;
			}
			left -= others * (all / each.length);
		}
		each[0] = left - left / 2;
		each[1] = left / 2;
		return each;
	}

	/** @param landing where he comes down once his shield breaks */
	public record Circle(BlockPos middle, int radius, BlockPos landing) {
		static Circle at(int x, int y, int z) {
			BlockPos middle = new BlockPos(x, y, z);
			return new Circle(middle, 3, middle);
		}
	}

	/** What the arena is made of, to tell it from what players put there. */
	@FunctionalInterface
	public interface Original {
		/** Null where the world is as it always was. */
		@Nullable Block at(BlockPos fromMiddle);

		/** What an older version of the arena had here, if that's something else. A world keeps the arena it was made with. */
		default @Nullable Block before(BlockPos fromMiddle) {
			return null;
		}
	}
}
