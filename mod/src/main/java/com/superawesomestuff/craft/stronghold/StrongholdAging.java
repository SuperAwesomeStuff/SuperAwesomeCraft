package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Cell;
import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What time and the Nether did to a finished room. Damage comes in a few big bites with the rubble under them, because that's
 * how a wall falls. Growth spreads from the portal and covers whole patches (docs/research/minecraft-building.md#ruins-and-corruption).
 */
final class StrongholdAging {
	private StrongholdAging() {
	}

	/**
	 * Brings down one corner. The rock behind shows where the wall was, and the rubble slopes out one block for each block down.
	 *
	 * @param right which corner, as a position on the pier lines
	 */
	static void collapse(Blueprint plan, int right, int forward, int size) {
		BlockPos corner = plan.at(right, 0, forward);
		for (BlockPos pos : plan.positions()) {
			int up = plan.up(pos);
			double out = Math.hypot(pos.getX() - corner.getX(), pos.getZ() - corner.getZ());
			double ragged = plan.blocks.patch(pos, 2.5F, 21) * 3 - 1.5;
			Cell cell = plan.get(pos);
			if (up >= 0 && out < size - up * 0.8 + ragged && (cell.open() || cell.part() != Part.WALL)) {
				plan.put(pos, plan.blocks.rubble(pos), Part.ROUGH);
			} else if (up > 0 && !cell.open() && out + Math.abs(up - size) * 0.5 < size + ragged) {
				boolean edge = plan.get(pos.above()) == null || Direction.Plane.HORIZONTAL.stream().anyMatch(d -> plan.get(pos.relative(d)) == null);
				if (edge) {
					plan.put(pos, plan.blocks.rubble(pos), Part.ROUGH);
				} else {
					plan.clear(pos);
				}
			}
		}
	}

	/** Covers whatever faces the room, then thickens in the corners, and hangs from the ceiling. */
	static void grow(Blueprint plan) {
		StrongholdBlocks blocks = plan.blocks;
		for (BlockPos pos : plan.positions()) {
			Cell cell = plan.get(pos);
			float close = plan.closeness(pos);
			if (cell.part() == Part.PROP || cell.open() || !blocks.overgrown(pos, cell.part(), close) || !facesRoom(plan, pos)) {
				continue;
			}
			boolean scorched = isScorched(plan, pos);
			if (scorched && cell.part() == Part.FLOOR) {
				continue;
			}
			if (cell.state().getBlock() instanceof StairBlock) {
				plan.put(pos, Blocks.BLACKSTONE_STAIRS.withPropertiesOf(cell.state()), cell.part());
			} else {
				plan.put(pos, scorched ? blocks.burnt(pos) : blocks.growth(pos, plan.isOpen(pos.above())), cell.part());
			}
		}
		for (BlockPos pos : plan.positions()) {
			float close = plan.closeness(pos);
			if (!plan.isOpen(pos) || close < 0.55F || isScorched(plan, pos)) {
				continue;
			}
			boolean walkway = Math.abs(plan.right(pos)) <= 1 || Math.abs(plan.forward(pos)) <= 1;
			long walls = Direction.Plane.HORIZONTAL.stream().filter(d -> isGrowth(plan, pos.relative(d))).count();
			if (!walkway && walls > 0 && isGrowth(plan, pos.below()) && blocks.patch(pos, 3, 22) < 0.25F + close * 0.25F + walls * 0.08F) {
				plan.put(pos, blocks.growth(pos, true), Part.ROUGH);
			}
		}
		for (BlockPos pos : plan.positions()) {
			if (!plan.isOpen(pos)) {
				continue;
			}
			float r = blocks.random(pos, 23);
			if (r < 0.1F && plan.isBuilt(pos.below()) && plan.get(pos.below()).state().is(Blocks.CRIMSON_NYLIUM)) {
				plan.put(pos, StrongholdBlocks.state(r < 0.08F ? Blocks.CRIMSON_ROOTS : Blocks.CRIMSON_FUNGUS), Part.PROP);
			} else if (r > 0.86F && blocks.patch(pos, 4, 24) < 0.42F && isGrowth(plan, pos.above())) {
				vine(plan, pos, 2 + (int) (blocks.random(pos, 25) * 6));
			}
		}
	}

	private static boolean isScorched(Blueprint plan, BlockPos pos) {
		return Math.hypot(plan.right(pos), plan.forward(pos)) < plan.scorched;
	}

	private static boolean facesRoom(Blueprint plan, BlockPos pos) {
		return Direction.stream().anyMatch(d -> {
			Cell next = plan.get(pos.relative(d));
			return next != null && (next.open() || next.part() == Part.PROP || next.state().getBlock() instanceof StairBlock);
		});
	}

	private static boolean isGrowth(Blueprint plan, BlockPos pos) {
		if (!plan.isBuilt(pos)) {
			return false;
		}
		BlockState state = plan.get(pos).state();
		return state.is(Blocks.NETHERRACK) || state.is(Blocks.CRIMSON_NYLIUM) || state.is(Blocks.NETHER_WART_BLOCK) || state.is(Blocks.BLACKSTONE);
	}

	/** Hangs down, but always leaves room to walk under. */
	private static void vine(Blueprint plan, BlockPos top, int length) {
		BlockPos end = top;
		for (int i = 1; i < length && plan.isOpen(end.below()) && plan.up(end) > 4; i++) {
			end = end.below();
		}
		if (plan.up(end) < 3) {
			return;
		}
		for (BlockPos pos = top; pos.getY() > end.getY(); pos = pos.below()) {
			plan.put(pos, StrongholdBlocks.state(Blocks.WEEPING_VINES_PLANT), Part.PROP);
		}
		plan.put(end, StrongholdBlocks.state(Blocks.WEEPING_VINES), Part.PROP);
	}
}
