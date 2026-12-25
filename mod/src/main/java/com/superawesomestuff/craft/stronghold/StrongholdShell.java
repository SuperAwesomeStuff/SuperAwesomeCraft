package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind.Ceiling;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;

/**
 * Walls, floors and ceilings. Everything sits on one rhythm, five blocks long: a niche three wide, then a pier two wide.
 * Doors, lamps, beams and ribs use it too, so they always line up. Trial Chambers are built the same way
 * (docs/research/minecraft-building.md#what-vanilla-does).
 */
final class StrongholdShell {
	static final int DOOR_HEIGHT = 4;
	/** Between the arches. */
	static final int PASSAGE_HEIGHT = 5;
	/** How far a doorway reaches past the piers. The planner leaves this much round every room. */
	static final int DOORWAY = 4;
	static final int STAIR_LENGTH = StrongholdPlanner.STAIR_CELLS * 5;

	/** From one row of niches to the next, in a tall room. Two of them are one floor. */
	private static final int STOREY = StrongholdPlanner.LEVEL / 2;

	private StrongholdShell() {
	}

	/** Whether a wall has a pier this far from its middle. The middle is always a niche, because that's where doors go. */
	static boolean isPier(int along) {
		int step = Math.abs(along) % 5;
		return step == 2 || step == 3;
	}

	/** Whether the wall has a niche at this height. Rooms with two floors have three rows of them. */
	private static boolean isNiche(Kind kind, int up) {
		return kind.spans() ? up < kind.eaves() && up % STOREY < kind.spring() : up < kind.spring();
	}

	private static boolean isBand(Kind kind, int up) {
		int row = kind.spans() ? up % STOREY : up;
		return up <= kind.eaves() && (row == 0 || row == kind.spring());
	}

	/** The lowest solid block over a spot, not counting ribs. */
	static int ceiling(Kind kind, int right, int forward) {
		if (Math.abs(right) >= kind.width() || Math.abs(forward) >= kind.length()) {
			return kind.eaves();
		}
		return switch (kind.ceiling()) {
			case BEAMS -> kind.height();
			case VAULT -> arch(kind, right, kind.width());
			case CLOISTER -> Math.min(arch(kind, right, kind.width()), arch(kind, forward, kind.length()));
		};
	}

	private static int arch(Kind kind, int out, int reach) {
		double part = (double) out / reach;
		return kind.eaves() + (int) Math.round((kind.height() - kind.eaves()) * Math.sqrt(1 - part * part));
	}

	private static boolean isRib(Kind kind, int right, int forward) {
		boolean acrossRoom = kind.ceiling() != Ceiling.CLOISTER || Math.abs(right) >= Math.abs(forward);
		return isPier(acrossRoom ? forward : right);
	}

	static void room(Blueprint plan, Kind kind) {
		int w = kind.width(), l = kind.length();
		for (int right = -w - 1; right <= w + 1; right++) {
			for (int forward = -l - 1; forward <= l + 1; forward++) {
				boolean outer = Math.abs(right) > w || Math.abs(forward) > l;
				boolean pierLine = Math.abs(right) == w || Math.abs(forward) == l;
				// As deep as the lowest part of the room everywhere, so that it's flat underneath.
				for (int up = -2 - kind.depth(); up <= kind.height() + 1; up++) {
					if (up < 0) {
						boolean lane = Math.max(Math.abs(right) - w, Math.abs(forward) - l) == -1;
						plan.build(right, up, forward, up == -1 && lane ? Part.LANE : Part.FLOOR);
					} else if (outer) {
						plan.build(right, up, forward, isBand(kind, up) ? Part.BAND : Part.WALL);
					} else if (pierLine) {
						pierLine(plan, kind, right, up, forward);
					} else {
						overhead(plan, kind, right, up, forward);
					}
				}
			}
		}
	}

	/** The front of a wall: piers, with an arched niche between each two. */
	private static void pierLine(Blueprint plan, Kind kind, int right, int up, int forward) {
		boolean sideWall = Math.abs(right) == kind.width();
		int along = sideWall ? forward : right;
		if (isPier(along)) {
			plan.build(right, up, forward, isBand(kind, up) ? Part.BAND : kind.spans() && up / STOREY == 1 ? Part.WALL : Part.PIER);
		} else if (!isNiche(kind, up)) {
			plan.build(right, up, forward, isBand(kind, up) ? Part.BAND : Part.WALL);
		} else if (!isNiche(kind, up + 1) && Math.abs(along) % 5 != 0) {
			// The pier it leans on is further out on one side of the niche, and further in on the other.
			int out = Integer.signum(along) * (Math.abs(along) % 5 == 1 ? 1 : -1);
			plan.corbel(right, up, forward, sideWall ? plan.ahead(out) : plan.side(out), Part.PIER);
		} else {
			plan.open(right, up, forward);
		}
	}

	private static void overhead(Blueprint plan, Kind kind, int right, int up, int forward) {
		boolean rib = isRib(kind, right, forward);
		int solid = ceiling(kind, right, forward) - (rib ? 1 : 0);
		if (up >= solid) {
			plan.build(right, up, forward, rib ? Part.RIB : Part.CEILING);
			return;
		}
		// Where the ceiling steps down, a stair rounds off the corner.
		int out = Integer.signum(right), ahead = Integer.signum(forward);
		if (up == solid - 1 && out != 0 && ceiling(kind, right + out, forward) < solid) {
			plan.corbel(right, up, forward, plan.side(out), rib ? Part.RIB : Part.CEILING);
		} else if (up == solid - 1 && ahead != 0 && ceiling(kind, right, forward + ahead) < solid) {
			plan.corbel(right, up, forward, plan.ahead(ahead), rib ? Part.RIB : Part.CEILING);
		} else {
			plan.open(right, up, forward);
		}
	}

	/** Lamps hung in the top of every niche except the middle ones, where the doors are, and in a row down the middle of the ceiling. */
	static void lamps(Blueprint plan, Kind kind) {
		lamps(plan, kind, kind.spring() - 1);
		if (kind.spans()) {
			lamps(plan, kind, kind.eaves() - 1);
		}
	}

	private static void lamps(Blueprint plan, Kind kind, int up) {
		int w = kind.width(), l = kind.length();
		for (int along = 5; along < Math.max(w, l); along += 5) {
			for (int side : new int[] {-1, 1}) {
				for (int end : new int[] {-1, 1}) {
					if (along < l) {
						lamp(plan, end * w, up, side * along);
					}
					if (along < w) {
						lamp(plan, side * along, up, end * l);
					}
				}
				if (along < l && kind.ceiling() != Ceiling.CLOISTER && up == kind.eaves() - 1) {
					ceilingLamp(plan, kind, side * along);
				}
			}
		}
	}

	private static void ceilingLamp(Blueprint plan, Kind kind, int forward) {
		int hang = Math.max(kind.eaves(), kind.height() - 3);
		if (!plan.isOpen(plan.at(0, hang, forward))) {
			return;
		}
		for (int up = hang + 1; plan.isOpen(plan.at(0, up, forward)); up++) {
			plan.prop(0, up, forward, Blocks.IRON_CHAIN);
		}
		lamp(plan, 0, hang, forward);
	}

	/** Where a lamp was. Hardly any still burn, because one lights a whole room and monsters only come where it's dark. Of most of the rest there's nothing left. */
	static void lamp(Blueprint plan, int right, int up, int forward) {
		float r = plan.random(right, up, forward, 40);
		if (r > 0.4F || !plan.isOpen(plan.at(right, up, forward))) {
			return;
		}
		boolean burns = r < 0.02F * (1 - plan.closeness(plan.at(right, up, forward)));
		plan.prop(right, up, forward, burns ? Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true) : Blocks.IRON_CHAIN.defaultBlockState());
	}

	/**
	 * Cuts a door in the middle of one side, and the short passage out to the edge of the room's space.
	 *
	 * @param floor how far up the door is. Only rooms with two floors have any that aren't at 0
	 */
	static void doorway(Blueprint plan, Kind kind, Direction side, int floor) {
		boolean ahead = side.getAxis() == plan.inward.getAxis();
		int way = side == plan.inward || side == plan.inward.getClockWise() ? 1 : -1;
		int reach = ahead ? kind.length() : kind.width();
		for (int out = reach - 2; out <= reach + DOORWAY; out++) {
			for (int across = -2; across <= 2; across++) {
				for (int up = -2; up <= DOOR_HEIGHT + 1; up++) {
					int right = ahead ? across : out * way, forward = ahead ? out * way : across;
					int height = floor + up;
					boolean inside = Math.abs(across) <= 1 && up >= 0 && up < DOOR_HEIGHT;
					if (inside) {
						plan.keepClear(plan.at(right, height, forward));
					}
					if (out <= reach) {
						continue;
					}
					if (inside && up == DOOR_HEIGHT - 1 && across != 0 && out != reach + 2) {
						plan.corbel(right, height, forward, ahead ? plan.side(across) : plan.ahead(across), Part.PIER);
					} else if (inside) {
						plan.open(right, height, forward);
					} else if (out > reach + 1) {
						plan.build(right, height, forward, up < 0 ? Part.FLOOR : up == 0 ? Part.BAND : Part.PIER);
					} else if (up >= 0) {
						plan.build(right, height, forward, up == 0 ? Part.BAND : Part.PIER);
					}
				}
			}
		}
	}
}
