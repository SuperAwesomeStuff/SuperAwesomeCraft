package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Barrier;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Passage;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;

/** Everything between the rooms: the way in, the passages and what stands in them, and the stairs. */
final class StrongholdPassages {
	private static final int HEIGHT = StrongholdShell.PASSAGE_HEIGHT, ARCH = StrongholdShell.DOOR_HEIGHT;

	private StrongholdPassages() {
	}

	// ---- The way in

	/** Stairs two wide, winding round a pillar. They stop right under the slab, so the way in has to be dug out. */
	static Blueprint wayIn(Blueprint plan, int height) {
		for (int up = 0; up <= height; up++) {
			for (int x = -4; x <= 4; x++) {
				for (int z = -4; z <= 4; z++) {
					int ring = Math.max(Math.abs(x), Math.abs(z));
					if (ring <= 1) {
						plan.build(x, up, z, up % 6 == 0 ? Part.BAND : Part.PIER);
					} else if (ring < 4) {
						plan.open(x, up, z);
					} else if (up >= Kind.ENTRANCE.height() - StrongholdRooms.PLATFORM) {
						boolean corner = Math.abs(x) >= 3 && Math.abs(z) >= 3;
						plan.build(x, up, z, up % 6 == 0 ? Part.BAND : corner ? Part.PIER : Part.WALL);
					}
				}
			}
		}
		// Each side climbs three steps to a landing in the corner. At the top, the landing goes on until it would take the headroom of
		// the flight below.
		int top = height - 2, up = 0;
		for (int side = 0; ; side++) {
			Direction out = Direction.from2DDataValue(side % 4), along = out.getClockWise();
			for (int step = -1; step <= 3; step++) {
				boolean climbs = step <= 1 && up < top;
				BlockPos below = plan.origin.above(top - 1).relative(out, 2).relative(along, step);
				if (up == top && IntStream.rangeClosed(1, 4).anyMatch(down -> !plan.isOpen(below.below(down)))) {
					return plan;
				}
				for (int width = 2; width <= 3; width++) {
					BlockPos pos = plan.origin.above(climbs ? up : up - 1).relative(out, width).relative(along, step);
					if (climbs) {
						plan.put(pos, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, along), Part.BAND);
						if (up > 0) {
							plan.put(pos.below(), StrongholdBlocks.state(Blocks.STONE_BRICKS), Part.BAND);
						}
					} else {
						plan.put(pos, StrongholdBlocks.state(Blocks.POLISHED_DEEPSLATE), Part.BAND);
					}
				}
				up += climbs ? 1 : 0;
			}
		}
	}

	// ---- Passages

	/** The same rhythm as a room: an arch two thick, then a bay with a niche on each closed side. */
	static Blueprint passage(Blueprint plan, Passage passage) {
		if (passage.count() > 0) {
			StrongholdHallways.draw(plan, passage);
			StrongholdAging.grow(plan);
			return plan;
		}
		for (int right = -2; right <= 2; right++) {
			for (int forward = -2; forward <= 2; forward++) {
				column(plan, passage, right, forward);
			}
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (!passage.open().contains(side) && !passage.tight().contains(side)) {
				niche(plan, passage, side);
			}
		}
		if (passage.barrier() != Barrier.NONE) {
			barrier(plan, passage.barrier());
		} else {
			StrongholdShell.lamp(plan, 0, HEIGHT - 1, 0);
		}
		StrongholdAging.grow(plan);
		return plan;
	}

	/** The plainest cell: three wide, with walls on the sides that aren't open and an arch on those that are. */
	private static void column(Blueprint plan, Passage passage, int right, int forward) {
		int across = Math.abs(right), along = Math.abs(forward);
		Direction side = across == 2 && along < 2 ? plan.side(right) : along == 2 && across < 2 ? plan.ahead(forward) : null;
		boolean arch = side != null && passage.open().contains(side);
		boolean corner = across == 2 && along == 2;
		for (int up = -2; up <= HEIGHT + 1; up++) {
			if (up < 0) {
				plan.build(right, up, forward, across == 2 || along == 2 ? Part.LANE : Part.FLOOR);
			} else if (corner) {
				plan.build(right, up, forward, up == 0 ? Part.BAND : Part.PIER);
			} else if (arch) {
				int beside = across == 2 ? forward : right;
				if (up >= ARCH) {
					plan.build(right, up, forward, Part.PIER);
				} else if (up == ARCH - 1 && beside != 0) {
					plan.corbel(right, up, forward, across == 2 ? plan.ahead(beside) : plan.side(beside), Part.PIER);
				} else {
					plan.open(right, up, forward);
				}
			} else if (side != null || up >= HEIGHT) {
				plan.build(right, up, forward, side == null ? Part.CEILING : up == 0 ? Part.BAND : Part.WALL);
			} else {
				plan.open(right, up, forward);
			}
		}
	}

	/** A recess three wide and three high, with something left behind or nothing. */
	static void niche(Blueprint plan, Passage passage, Direction side) {
		BlockPos middle = plan.origin.relative(side, 2);
		Direction along = side.getClockWise();
		for (int across = -1; across <= 1; across++) {
			BlockPos foot = middle.relative(along, across);
			for (int up = -1; up <= 3; up++) {
				BlockPos back = foot.above(up).relative(side);
				plan.build(plan.right(back), up, plan.forward(back), up == 0 ? Part.BAND : up < 0 ? Part.FLOOR : Part.WALL);
			}
			for (int up = 0; up < 3; up++) {
				BlockPos pos = foot.above(up);
				if (up == 2 && across != 0) {
					plan.corbel(plan.right(pos), up, plan.forward(pos), across > 0 ? along : along.getOpposite(), Part.PIER);
				} else {
					plan.clear(pos);
				}
			}
		}
		float r = plan.blocks.random(middle, 50);
		if (r < 0.3F) {
			StrongholdShell.lamp(plan, plan.right(middle), 2, plan.forward(middle));
		} else if (r < 0.62F && passage.barrier() == Barrier.NONE) {
			StrongholdProps.niche(plan, passage.wing(), middle, side);
			StrongholdProps.support(plan);
		}
	}

	private static void barrier(Blueprint plan, Barrier barrier) {
		for (int right = -2; right <= 2; right++) {
			for (int up = 0; up < HEIGHT; up++) {
				boolean open = plan.isOpen(plan.at(right, up, 0)), wide = Math.abs(right) == 2;
				switch (barrier) {
					case GATE -> {
						if (!wide && up < ARCH) {
							plan.bars(right, up, -2);
						}
					}
					case WALL -> {
						// One top corner has fallen out.
						if (open && Math.hypot(right - 1, up - 4) > 1.5) {
							plan.build(right, up, 0, Part.ROUGH);
						}
					}
					default -> { }
				}
			}
		}
		if (barrier == Barrier.HEAP) {
			int[] heap = {1, 3, 2, 1};
			for (int i = 0; i < heap.length; i++) {
				for (int right = -2; right <= 2; right++) {
					for (int up = 0; up < heap[i] - (right > 0 ? 1 : 0); up++) {
						BlockPos pos = plan.at(right, up, i - 2);
						if (plan.isOpen(pos)) {
							plan.put(pos, plan.blocks.rubble(pos), Part.PROP);
						}
					}
				}
			}
		}
	}

	// ---- Stairs

	/** Down one floor, a block at a time, with a flat bit at each end. */
	static Blueprint stair(Blueprint plan, int drop) {
		for (int forward = 0; forward < StrongholdShell.STAIR_LENGTH; forward++) {
			int feet = feet(forward, drop);
			boolean step = feet(forward + 1, drop) < feet;
			int floor = step ? feet - 1 : feet;
			boolean arch = forward % 5 == 0 || forward % 5 == 4;
			int height = arch ? ARCH : HEIGHT;
			for (int right = -2; right <= 2; right++) {
				int across = Math.abs(right);
				for (int up = floor - 2; up <= feet + HEIGHT + 1; up++) {
					boolean inside = across <= 1 && up >= floor && up < feet + height;
					if (inside && arch && across == 1 && up == feet + height - 1) {
						plan.corbel(right, up, forward, plan.side(right), Part.PIER);
					} else if (inside) {
						plan.open(right, up, forward);
					} else {
						plan.build(right, up, forward, up < floor ? Part.FLOOR : arch ? Part.PIER : across <= 1 ? Part.CEILING : up == feet ? Part.BAND : Part.WALL);
					}
				}
				if (step && across <= 1) {
					plan.step(right, floor, forward, plan.ahead(-1));
				}
			}
			if (forward % 10 == 7) {
				StrongholdShell.lamp(plan, 0, feet + height - 1, forward);
			}
		}
		StrongholdAging.grow(plan);
		return plan;
	}

	private static int feet(int forward, int drop) {
		return -Math.clamp(forward - 1, 0, drop);
	}
}
