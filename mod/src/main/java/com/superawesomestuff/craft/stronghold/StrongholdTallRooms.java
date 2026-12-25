package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;

/** Rooms with doors on two floors, and a way up inside. You always see the other floor before you know how to get there. */
final class StrongholdTallRooms {
	private static final int LEVEL = StrongholdPlanner.LEVEL;
	/** Where the gallery starts, counting from the middle. The rest of the way to the wall is floor. */
	private static final int EDGE = 4;

	private StrongholdTallRooms() {
	}

	/** Three flights round the walls. They pass over one door and come out by another. */
	static void stairwell(Blueprint plan) {
		gallery(plan, Kind.STAIRWELL, EDGE, 1, 4);
		for (int out = 5; out <= 7; out++) {
			for (int step = 0; step < 3; step++) {
				flight(plan, out, step, 2 + step, plan.ahead(1));
			}
			for (int step = 0; step < 9; step++) {
				flight(plan, 4 - step, 3 + step, out, plan.side(-1));
			}
			for (int step = 0; step < 4; step++) {
				flight(plan, -out, 12 + step, 4 - step, plan.ahead(-1));
			}
			for (int along = 5; along <= 7; along++) {
				for (int up = 0; up < 3; up++) {
					plan.build(out, up, along, up == 2 ? Part.FLOOR : Part.WALL);
				}
				plan.build(-out, 11, along, Part.FLOOR);
				plan.build(-out, 10, along, Part.PIER);
			}
		}
		for (int side : new int[] {-EDGE, EDGE}) {
			for (int end : new int[] {-EDGE, EDGE}) {
				for (int up = 0; up < LEVEL; up++) {
					plan.build(side, up, end, up % 8 == 0 ? Part.PIER : Part.BAND);
				}
			}
		}
		StrongholdProps.chandelier(plan, 0, 11, 0);
		firePit(plan, 0);
		StrongholdProps.goods(plan, -7, -7, 3);
	}

	/** One long flight up the left wall, behind the columns. */
	static void galleryHall(Blueprint plan) {
		Kind kind = Kind.GALLERY_HALL;
		gallery(plan, kind, 9, -5, 0);
		for (int step = 0; step < LEVEL; step++) {
			for (int out = 5; out <= 7; out++) {
				flight(plan, -out, step, 10 - step, plan.ahead(-1));
			}
		}
		for (int side : new int[] {-1, 1}) {
			for (int forward = -8; forward <= 8; forward++) {
				boolean pier = StrongholdShell.isPier(forward);
				for (int up = pier ? 0 : LEVEL - 3; up < LEVEL - 1; up++) {
					if (pier) {
						plan.build(side * EDGE, up, forward, up % 8 == 0 ? Part.PIER : Part.BAND);
					} else if (Math.abs(forward) % 5 != 0 && up == LEVEL - 3) {
						int towards = Integer.signum(forward) * (Math.abs(forward) % 5 == 1 ? 1 : -1);
						plan.corbel(side * EDGE, up, forward, plan.ahead(towards), Part.PIER);
					} else if (up == LEVEL - 2) {
						plan.build(side * EDGE, up, forward, Part.PIER);
					}
				}
			}
			for (int forward : new int[] {-7, 3, 8}) {
				plan.prop(side * 3, 9, forward, StrongholdProps.banner(plan.side(-side)));
			}
			firePit(plan, side * 6);
			StrongholdProps.chandelier(plan, 0, 12, side * 6);
		}
	}

	/** The floor above came down in one piece. Its rubble makes a slope up to what's left of it. */
	static void fallenHall(Blueprint plan) {
		Kind kind = Kind.FALLEN_HALL;
		for (int right = 1 - kind.width(); right < kind.width(); right++) {
			for (int forward = 1 - kind.length(); forward < kind.length(); forward++) {
				BlockPos foot = plan.at(right, 0, forward);
				int out = Math.abs(right), wall = Math.min(kind.width() - out, kind.length() - Math.abs(forward));
				float ragged = plan.blocks.patch(foot, 2.5F, 98);
				boolean top = forward >= 9 && out <= 3;
				if (top || wall <= 3 + ragged * 2.4 && !(forward > 5 && out <= 3)) {
					plan.build(right, LEVEL - 1, forward, wall == 1 ? Part.LANE : Part.FLOOR);
					if (top || wall <= 2 + ragged * 2) {
						plan.build(right, LEVEL - 2, forward, Part.CEILING);
					}
				}
				double height = Math.min(forward + 7, LEVEL - 2) - Math.max(0, out - 2) / 0.45 + (out > 1 ? ragged * 2 - 1 : 0);
				if (forward > 8 && out <= 1) {
					height = LEVEL - 2;
				}
				if (out > 4 && forward < 3) {
					continue;
				}
				int solid = forward <= 8 && out <= 1 ? forward + 7 : (int) Math.round(height);
				for (int up = 0; up < Math.min(solid, LEVEL - 1); up++) {
					BlockPos pos = plan.at(right, up, forward);
					if (plan.isOpen(pos)) {
						plan.put(pos, plan.blocks.rubble(pos), Part.ROUGH);
					}
				}
			}
		}
		// What's left of the beams that held it.
		for (int side : new int[] {-1, 1}) {
			for (int forward : new int[] {-7, -2, 3}) {
				int length = 3 + (int) (plan.random(side, 0, forward, 99) * 3);
				for (int i = 1; i <= length; i++) {
					plan.build(side * (kind.width() - i), LEVEL - 3, forward, Part.PIER);
				}
			}
		}
		for (int i = 0; i < 4; i++) {
			plan.prop(-5 + i, 0, -8, Blocks.DEEPSLATE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, plan.side(1).getAxis()));
		}
	}

	/**
	 * A floor all round the walls, one floor up, with a railing on its edge. The left side has a hole for the stairs.
	 *
	 * @param end  where it starts at the front and back
	 * @param from where the hole is
	 */
	private static void gallery(Blueprint plan, Kind kind, int end, int from, int to) {
		for (int right = 1 - kind.width(); right < kind.width(); right++) {
			for (int forward = 1 - kind.length(); forward < kind.length(); forward++) {
				int out = Math.abs(right), along = Math.abs(forward);
				boolean hole = right <= -EDGE - 1 && forward >= from && forward <= to;
				if (hole || out < EDGE && along < end) {
					continue;
				}
				boolean edge = out == EDGE && along <= end || along == end && out <= EDGE;
				plan.build(right, LEVEL - 1, forward, edge ? Part.LANE : Part.FLOOR);
				boolean beam = !edge && (along < end ? StrongholdShell.isPier(forward) : out < EDGE && StrongholdShell.isPier(right));
				if (beam) {
					plan.build(right, LEVEL - 2, forward, Part.PIER);
				}
				// Also across the far end of the hole, where you'd walk into it.
				boolean brink = right <= -EDGE - 1 && forward == to + 1;
				if ((edge || brink) && plan.random(right, 1, forward, 100) < 0.9F) {
					plan.prop(right, LEVEL, forward, Blocks.COBBLED_DEEPSLATE_WALL);
				}
			}
		}
	}

	/** One step, with a block under it. */
	private static void flight(Blueprint plan, int right, int up, int forward, Direction towards) {
		plan.step(right, up, forward, towards);
		for (int above = up + 1; above <= up + 3; above++) {
			plan.open(right, above, forward);
		}
		for (int below = up - 1; below >= (up <= 3 ? 0 : up - 1); below--) {
			plan.build(right, below, forward, Part.PIER);
		}
	}

	private static void firePit(Blueprint plan, int forward) {
		for (int right = -1; right <= 1; right++) {
			for (int along = -1; along <= 1; along++) {
				boolean middle = right == 0 && along == 0;
				plan.prop(right, 0, forward + along, middle ? Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)
					: StrongholdBlocks.state(right != 0 && along != 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE_SLAB));
			}
		}
	}
}
