package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Raised and sunken parts of a room, so that no floor is one flat sheet. Doorways always stay at the height of the door, and
 * nothing here is more than one block up from what's next to it unless the room adds steps of its own.
 */
final class StrongholdFloors {
	private StrongholdFloors() {
	}

	/** Lifts part of the floor, up to the walls and into the niches. The corners can be given in any order. */
	static void raise(Blueprint plan, int right, int toRight, int forward, int toForward, int height) {
		int left = Math.min(right, toRight), far = Math.max(right, toRight), back = Math.min(forward, toForward), front = Math.max(forward, toForward);
		for (int x = left; x <= far; x++) {
			for (int z = back; z <= front; z++) {
				if (plan.isDoorway(x, 0, z)) {
					continue;
				}
				boolean edge = x == left || x == far || z == back || z == front;
				for (int up = 0; up < height; up++) {
					if (plan.isOpen(plan.at(x, up, z))) {
						plan.build(x, up, z, edge && up == height - 1 ? Part.LANE : Part.FLOOR);
					}
				}
			}
		}
	}

	/** One row of steps that go up towards {@code towards}, wherever the floor is open. */
	static void steps(Blueprint plan, int right, int toRight, int forward, int toForward, int up, Direction towards) {
		for (int x = Math.min(right, toRight); x <= Math.max(right, toRight); x++) {
			for (int z = Math.min(forward, toForward); z <= Math.max(forward, toForward); z++) {
				if (!plan.isDoorway(x, up, z) && plan.isOpen(plan.at(x, up, z))) {
					plan.step(x, up, z, towards);
				}
			}
		}
	}

	/** Steps on all four sides of a rectangle round the middle. {@code way} is 1 if they go up outwards, and -1 if they go up to the middle. */
	static void ring(Blueprint plan, int right, int forward, int up, int way) {
		for (int side : new int[] {-1, 1}) {
			steps(plan, 1 - right, right - 1, side * forward, side * forward, up, plan.ahead(side * way));
			steps(plan, side * right, side * right, -forward, forward, up, plan.side(side * way));
		}
	}

	/** Lifts everything from {@code from} out to the walls by one, with steps up to it. */
	static void rim(Blueprint plan, Kind kind, int from) {
		int w = kind.width(), l = kind.length();
		for (int side : new int[] {-1, 1}) {
			raise(plan, side * from, side * w, -l, l, 1);
			raise(plan, 1 - from, from - 1, side * from, side * l, 1);
		}
		ring(plan, from - 1, from - 1, 0, 1);
	}

	/** Lifts the four corners by one, with steps up to each from the way between the side doors. */
	static void corners(Blueprint plan, Kind kind, int from) {
		for (int side : new int[] {-1, 1}) {
			for (int end : new int[] {-1, 1}) {
				raise(plan, side * from, side * kind.width(), end * from, end * kind.length(), 1);
				steps(plan, side * from, side * 6, end * (from - 1), end * (from - 1), 0, plan.ahead(end));
			}
		}
	}

	/** Digs the middle out by one, with steps down all round. The room's {@link Kind#depth} has to leave space for it. */
	static void sink(Blueprint plan, int right, int forward) {
		for (int x = -right; x <= right; x++) {
			for (int z = -forward; z <= forward; z++) {
				plan.open(x, -1, z);
			}
		}
		ring(plan, right, forward, -1, 1);
	}

	/** Soft ground up to three high, level with the floor on the ways between doors. */
	static void mounds(Blueprint plan, Kind kind) {
		for (int right = -kind.width(); right <= kind.width(); right++) {
			for (int forward = -kind.length(); forward <= kind.length(); forward++) {
				BlockPos foot = plan.at(right, 0, forward);
				int off = Math.min(Math.abs(right), Math.abs(forward)) - 1;
				int height = (int) Math.min(off * 0.8, plan.blocks.patch(foot, 5, 45) * 5 - 0.8);
				for (int up = 0; up < height; up++) {
					if (plan.isOpen(foot.above(up)) && !plan.isDoorway(right, up, forward)) {
						plan.put(foot.above(up), plan.blocks.growth(foot.above(up), up == height - 1), Part.ROUGH);
					}
				}
			}
		}
	}
}
