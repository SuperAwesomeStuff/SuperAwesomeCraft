package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Passage;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Room;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Stair;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Wing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Stone pillars that hold the fort up where it hangs in a cave, as mineshafts have wooden ones. In solid rock they place nothing. */
final class StrongholdSupports {
	/** The longest a pillar gets. Any further down and there isn't one. */
	private static final int LONGEST = 48;
	private static final int BETWEEN_BANDS = 6;
	/** How far it reaches into the floor above, where caves may have taken some of it. The thinnest floors are this thick. */
	private static final int INTO_FLOOR = 2;

	private StrongholdSupports() {
	}

	/** Under every other cell of a hallway, every corner and crossing, the corners and middle of every room, and twice along a flight of stairs. */
	static List<BlockPos> under(StrongholdLayout layout) {
		List<BlockPos> tops = new ArrayList<>();
		for (Room room : layout.rooms()) {
			BlockPos floor = room.center().below(3 + room.kind().depth());
			int x = room.reach(Direction.EAST) - 1, z = room.reach(Direction.SOUTH) - 1;
			for (int right : new int[] {-x, 0, x}) {
				for (int forward : new int[] {-z, 0, z}) {
					// Small rooms don't need any between the corners.
					if ((right == 0) == (forward == 0) || right == 0 && x > 10 || forward == 0 && z > 10) {
						tops.add(floor.offset(right, 0, forward));
					}
				}
			}
		}
		for (Passage passage : layout.passages()) {
			if (passage.count() == 0 || passage.climb() == 0 && passage.index() % 2 == 0) {
				tops.add(passage.center().below(1 + (passage.count() == 0 ? 2 : StrongholdHallways.depth(passage))));
			}
		}
		for (Stair stair : layout.stairs()) {
			for (int along : new int[] {5, 14}) {
				// Starts inside the flight, which is drawn over it.
				tops.add(stair.top().relative(stair.down(), along).below(along + 1));
			}
		}
		return tops;
	}

	static BoundingBox box(BlockPos top) {
		return new BoundingBox(top.getX() - 2, top.getY() - LONGEST, top.getZ() - 2, top.getX() + 2, top.getY() + INTO_FLOOR, top.getZ() + 2);
	}

	/** Three blocks square, wider at the top, with a heap of rubble round the foot. Each column finds the ground by itself. The floor above is drawn over the top of it. */
	static void draw(StrongholdCanvas canvas, BlockPos top) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				BlockPos start = top.offset(x, 0, z);
				int length = canvas.gapBelow(start, LONGEST);
				if (length == 0) {
					continue;
				}
				for (int up = 1; up <= INTO_FLOOR; up++) {
					if (canvas.isAir(start.above(up))) {
						canvas.set(start.above(up), canvas.blocks.planned(start.above(up), Part.PIER, StrongholdPalette.of(Wing.DEFENCES)));
					}
				}
				int out = Math.max(Math.abs(x), Math.abs(z));
				if (out < 2) {
					for (int down = 0; down < length; down++) {
						canvas.set(start.below(down), canvas.blocks.planned(start.below(down), down % BETWEEN_BANDS == 1 ? Part.BAND : Part.PIER, StrongholdPalette.of(Wing.DEFENCES)));
					}
				} else if (Math.abs(x) != Math.abs(z)) {
					Direction in = Math.abs(x) == 2 ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
					canvas.set(start, StrongholdProps.upsideDown(StrongholdProps.stair(Blocks.DEEPSLATE_BRICK_STAIRS, in)));
					BlockPos foot = start.below(length - 1);
					if (length > 4 && canvas.blocks.random(foot, 110) < 0.6F) {
						canvas.set(foot, canvas.blocks.rubble(foot));
					}
				}
			}
		}
	}
}
