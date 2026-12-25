package com.superawesomestuff.craft.stronghold;

import static com.superawesomestuff.craft.stronghold.StrongholdProps.stair;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Room;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What each room of a Nether Stronghold is (docs/design-map.md#the-nether-stronghold). {@link StrongholdShell} builds the
 * walls. This adds the one thing each room is about, and says how much of it has fallen in.
 *
 * <p>A door can be in the middle of any side, so every room keeps the way from each side to the middle clear.
 */
final class StrongholdRooms {
	private static final BlockState NOTHING = null;
	/** How high the stairs from the surface end, over the floor of the first room. */
	static final int PLATFORM = 2;

	private StrongholdRooms() {
	}

	static Blueprint room(Blueprint plan, Room room) {
		Kind kind = room.kind();
		plan.kind = kind;
		StrongholdShell.room(plan, kind);
		room.doors().forEach(side -> StrongholdShell.doorway(plan, kind, side, 0));
		room.upper().forEach(side -> StrongholdShell.doorway(plan, kind, side, StrongholdPlanner.LEVEL));
		StrongholdShell.lamps(plan, kind);
		switch (kind) {
			case ENTRANCE -> entrance(plan);
			case WARNING_HALL -> warningHall(plan);
			case GUARD_HALL -> guardHall(plan);
			case MUSTER_HALL -> musterHall(plan);
			case ARMOURY -> armoury(plan);
			case BARRACKS -> barracks(plan);
			case MESS_HALL -> messHall(plan);
			case KITCHEN -> kitchen(plan);
			case LIBRARY -> library(plan);
			case SHRINE -> shrine(plan);
			case CELLS -> cells(plan);
			case CRYPT -> crypt(plan);
			case LABORATORY -> laboratory(plan);
			case FORGE -> forge(plan);
			case CISTERN -> cistern(plan);
			case STOREROOM -> storeroom(plan);
			case TREASURY -> treasury(plan);
			case FUNGUS_GARDEN -> fungusGarden(plan);
			case CHASM -> chasm(plan);
			case STAIRWELL -> StrongholdTallRooms.stairwell(plan);
			case GALLERY_HALL -> StrongholdTallRooms.galleryHall(plan);
			case FALLEN_HALL -> StrongholdTallRooms.fallenHall(plan);
			case LAST_STAND -> lastStand(plan);
			case PORTAL_ROOM -> StrongholdPortal.portalRoom(plan);
		}
		StrongholdProps.support(plan);
		StrongholdAging.grow(plan);
		return plan;
	}

	// ---- Defences

	/** The stairs come down onto a platform in the middle, with steps down to the floor on every side. */
	private static void entrance(Blueprint plan) {
		for (int right = -6; right <= 6; right++) {
			for (int forward = -6; forward <= 6; forward++) {
				int out = Math.max(Math.abs(right), Math.abs(forward));
				for (int up = 0; up < Math.min(PLATFORM, 7 - out); up++) {
					if (up == 6 - out) {
						plan.step(right, up, forward, Math.abs(right) == out ? plan.side(-right) : plan.ahead(-forward));
					} else {
						plan.build(right, up, forward, up == PLATFORM - 1 && out == 4 ? Part.LANE : Part.FLOOR);
					}
				}
			}
		}
		for (int side : new int[] {-1, 1}) {
			StrongholdProps.bay(plan, side * 8, -5, stair(Blocks.SPRUCE_STAIRS, plan.side(side)), stair(Blocks.SPRUCE_STAIRS, plan.side(side)), NOTHING);
			StrongholdProps.bay(plan, side * 8, 5, StrongholdBlocks.state(Blocks.DECORATED_POT), NOTHING, StrongholdBlocks.state(Blocks.TARGET));
		}
		StrongholdAging.collapse(plan, 8, 8, 4);
	}

	private static final String[] FACE = {
		"...#######...",
		"..#########..",
		".###X###X###.",
		".##XX###XX##.",
		".#XXX###XXX#.",
		".#XX#####XX#.",
		".####MMM####.",
		"..##MMMMM##..",
		"..##MMMMM##..",
		"...#MMMMM#...",
		"...##MMM##...",
	};

	/** A long hall with a screaming face at the end. Its mouth is the way on. It needs no language. */
	private static void warningHall(Blueprint plan) {
		int end = Kind.WARNING_HALL.length();
		for (int row = 0; row < FACE.length; row++) {
			int up = FACE.length - 1 - row;
			for (int column = 0; column < FACE[row].length(); column++) {
				int right = column - 6;
				switch (FACE[row].charAt(column)) {
					case '#' -> plan.put(plan.at(right, up, end), StrongholdBlocks.state(Blocks.CALCITE), Part.PROP);
					case 'X' -> {
						plan.open(right, up, end);
						plan.prop(right, up, end + 1, Blocks.POLISHED_BLACKSTONE);
					}
					case 'M' -> {
						if (Math.abs(right) <= 1 && up < StrongholdShell.DOOR_HEIGHT) {
							plan.open(right, up, end);
						} else {
							plan.put(plan.at(right, up, end), StrongholdBlocks.state(Blocks.POLISHED_BLACKSTONE), Part.PROP);
						}
					}
					default -> { }
				}
			}
		}
		plan.prop(-3, 5, end, Blocks.SOUL_LANTERN);
		plan.prop(3, 5, end, Blocks.SOUL_LANTERN);
		// A stone in every niche, like a row of graves, on a bank down each side.
		for (int side : new int[] {-1, 1}) {
			StrongholdFloors.raise(plan, side * 6, side * 8, -13, 12, 1);
			StrongholdFloors.steps(plan, side * 5, side * 5, -12, 12, 0, plan.side(side));
			for (int forward : new int[] {-10, -5, 0, 5, 10}) {
				plan.stand(side * 8, forward, Blocks.POLISHED_DEEPSLATE);
				plan.stand(side * 8, forward, Blocks.CHISELED_DEEPSLATE);
				plan.stand(side * 8, forward, Blocks.POLISHED_DEEPSLATE_SLAB);
			}
		}
	}

	/**
	 * A trap. The way through is a sunken cross between four platforms, and guards behind the parapets could shoot down into it
	 * from every side.
	 */
	private static void guardHall(Blueprint plan) {
		for (int side : new int[] {-1, 1}) {
			for (int end : new int[] {-1, 1}) {
				StrongholdFloors.raise(plan, side * 3, side * 8, end * 3, end * 8, 2);
				for (int out = 3; out <= 7; out++) {
					// Low where an archer stood, and high between.
					parapet(plan, side * out, end * 3, out % 2 == 1);
					parapet(plan, side * 3, end * out, out % 2 == 1);
				}
				// Two steps up the outer end of the cross, with a gap in the parapet.
				for (int out = 5; out <= 6; out++) {
					plan.step(side * out, 0, end * 2, plan.ahead(end));
					plan.step(side * out, 1, end * 3, plan.ahead(end));
					plan.open(side * out, 2, end * 3);
				}
				StrongholdProps.bay(plan, side * 8, end * 5, StrongholdBlocks.state(side == end ? Blocks.FLETCHING_TABLE : Blocks.TARGET), NOTHING, NOTHING);
			}
		}
		plan.stand(6, 7, Blocks.CAULDRON);
		plan.stand(-6, -7, Blocks.TARGET);
	}

	private static void parapet(Blueprint plan, int right, int forward, boolean high) {
		if (high) {
			plan.stand(right, forward, Blocks.POLISHED_DEEPSLATE);
		} else {
			plan.stand(right, forward, Blocks.POLISHED_DEEPSLATE_SLAB);
		}
	}

	/** Two rows of columns, dummies to practise on behind them, and a stage at the far end to give orders from. */
	private static void musterHall(Blueprint plan) {
		Kind kind = Kind.MUSTER_HALL;
		StrongholdProps.columns(plan, kind, 4);
		StrongholdFloors.raise(plan, -7, 7, 10, 13, 2);
		StrongholdFloors.steps(plan, -7, 7, 8, 8, 0, plan.ahead(1));
		StrongholdFloors.raise(plan, -7, 7, 9, 9, 1);
		StrongholdFloors.steps(plan, -7, 7, 9, 9, 1, plan.ahead(1));
		plan.stand(3, 11, Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, plan.ahead(1)));
		for (int side : new int[] {-1, 1}) {
			StrongholdFloors.raise(plan, side * 6, side * 8, -12, 7, 1);
			for (int forward : new int[] {-7, 3, 8}) {
				plan.prop(side * 3, 4, forward, StrongholdProps.banner(plan.side(-side)));
			}
			for (int forward : new int[] {-10, -5, 5}) {
				if (plan.random(side, 0, forward, 76) < 0.75F) {
					StrongholdProps.dummy(plan, side * 7, forward);
				}
			}
			StrongholdProps.bay(plan, side * 8, -5, StrongholdBlocks.state(Blocks.TARGET), NOTHING, StrongholdBlocks.state(Blocks.TARGET));
			StrongholdProps.bay(plan, side * 8, 5, StrongholdBlocks.state(Blocks.GRINDSTONE), StrongholdProps.topSlab(Blocks.SPRUCE_SLAB), StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
		}
		StrongholdAging.collapse(plan, -8, -13, 6);
	}

	/** Wide and shallow. Each niche on the far wall had one job: the bench, the racks and the finished work. */
	private static void armoury(Blueprint plan) {
		plan.prop(-6, 0, 3, Blocks.SMITHING_TABLE);
		plan.prop(-5, 0, 3, Blocks.DAMAGED_ANVIL);
		plan.prop(-4, 0, 3, Blocks.GRINDSTONE);
		for (int right = -1; right <= 1; right++) {
			StrongholdProps.shelf(plan, right, 0, 3, plan.ahead(1));
		}
		plan.prop(4, 0, 3, Blocks.TARGET);
		plan.chest(5, 0, 3, plan.ahead(-1));
		plan.prop(6, 0, 3, Blocks.FLETCHING_TABLE);
		// Racks along the near wall, and the last of the spears.
		for (int side : new int[] {-1, 1}) {
			for (int along = 4; along <= 6; along++) {
				plan.prop(side * along, 0, -3, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
				if (plan.random(side * along, 1, -3, 77) < 0.6F) {
					plan.prop(side * along, 1, -3, Blocks.SPRUCE_FENCE);
				}
			}
			plan.prop(side * 3, 2, -2, StrongholdProps.banner(plan.ahead(1)));
		}
	}

	// ---- Quarters

	/** Long and narrow, with a pair of bunks in each niche. */
	private static void barracks(Blueprint plan) {
		for (int side : new int[] {-3, 3}) {
			for (int bay : new int[] {-5, 0, 5}) {
				if (plan.isDoorway(side, 0, bay)) {
					continue;
				}
				for (int along = -1; along <= 1; along++) {
					plan.prop(side, 0, bay + along, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
					plan.prop(side, 2, bay + along, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
				}
				plan.prop(side, 1, bay + 1, plan.random(side, 1, bay, 60) < 0.5F ? Blocks.CARPET.red() : Blocks.CARPET.gray());
			}
		}
		if (plan.random(2, 0, 7, 78) < 0.5F) {
			plan.chest(2, 0, 7, plan.ahead(-1));
		}
		plan.prop(-2, 0, 7, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
		plan.prop(-2, 1, 7, StrongholdProps.candles(2, false));
	}

	/** Long tables, and one across the far end for the officers, a step up between two hearths. One table was thrown over. */
	private static void messHall(Blueprint plan) {
		StrongholdProps.columns(plan, Kind.MESS_HALL, 5);
		StrongholdFloors.raise(plan, -7, 7, 8, 13, 1);
		StrongholdFloors.steps(plan, -7, 7, 7, 7, 0, plan.ahead(1));
		for (int side : new int[] {-1, 1}) {
			for (int right = 2; right <= 6; right++) {
				plan.stand(side * right, 10, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
				if (right % 2 == 0 && plan.random(side * right, 0, 11, 53) < 0.8F) {
					plan.stand(side * right, 11, stair(Blocks.SPRUCE_STAIRS, plan.ahead(1)));
				}
			}
			plan.stand(side * 3, 10, StrongholdProps.candles(3, false));
			for (int forward : new int[] {-10, -5, 5}) {
				StrongholdProps.bay(plan, side * 8, forward, plan.random(side, 0, forward, 79) < 0.5F ? StrongholdBlocks.state(Blocks.DECORATED_POT) : NOTHING, NOTHING,
					plan.random(side, 1, forward, 79) < 0.4F ? StrongholdBlocks.state(Blocks.SPRUCE_PLANKS) : NOTHING);
			}
		}
		StrongholdProps.table(plan, -3, -10, -3);
		StrongholdProps.table(plan, -3, 2, 5);
		StrongholdProps.table(plan, 3, 2, 5);
		for (int forward = -9; forward <= -3; forward++) {
			if (forward != -6) {
				plan.prop(4, 0, forward, Blocks.SPRUCE_PLANKS);
			}
		}
		plan.prop(2, 0, -5, stair(Blocks.SPRUCE_STAIRS, plan.ahead(1)));
		for (int side : new int[] {-1, 1}) {
			hearth(plan, side * 5, 13);
			StrongholdProps.chandelier(plan, side * 2, 5, 6 * side);
		}
	}

	/** In a niche of the far wall. */
	private static void hearth(Blueprint plan, int right, int forward) {
		int floor = plan.ground(right, forward);
		plan.prop(right, floor, forward, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		for (int side : new int[] {-1, 1}) {
			for (int up = floor; up < 3; up++) {
				plan.prop(right + side, up, forward, Blocks.BRICKS);
			}
		}
		plan.prop(right, 3, forward, Blocks.BRICKS);
		plan.prop(right, 2, forward, Blocks.IRON_CHAIN);
	}

	private static void kitchen(Blueprint plan) {
		plan.prop(-6, 0, 3, StrongholdProps.facing(Blocks.SMOKER, plan.ahead(-1)));
		plan.prop(-5, 0, 3, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		plan.prop(-4, 0, 3, StrongholdProps.facing(Blocks.FURNACE, plan.ahead(-1)));
		for (int up = 1; up < 3; up++) {
			plan.prop(-6, up, 3, Blocks.BRICKS);
			plan.prop(-4, up, 3, Blocks.BRICKS);
		}
		for (int right = -1; right <= 1; right++) {
			StrongholdProps.shelf(plan, right, 0, 3, plan.ahead(1));
		}
		plan.prop(4, 0, 3, Blocks.CAULDRON);
		plan.chest(5, 0, 3, plan.ahead(-1));
		plan.prop(6, 0, 3, Blocks.HAY_BLOCK);
		for (int right : new int[] {-4, 4}) {
			plan.prop(right, 0, 0, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
			plan.prop(right + 1, 0, 0, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
			plan.prop(right, 4, 0, Blocks.IRON_CHAIN);
		}
		plan.prop(-4, 1, 0, Blocks.DECORATED_POT);
		StrongholdProps.goods(plan, 7, -3, 2);
		plan.prop(-6, 0, -3, Blocks.COMPOSTER);
		plan.prop(-5, 0, -3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
		plan.prop(-4, 0, -3, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
	}

	/** Two storeys of shelves round a sunken floor to read in, with a gallery halfway up. Most of the books are gone. */
	private static void library(Blueprint plan) {
		int half = Kind.LIBRARY.width(), gallery = 4;
		for (int right = 1 - half; right < half; right++) {
			for (int forward = 1 - half; forward < half; forward++) {
				int out = Math.max(Math.abs(right), Math.abs(forward));
				if (out >= 6) {
					plan.put(plan.at(right, gallery, forward), StrongholdProps.topSlab(Blocks.SPRUCE_SLAB), Part.PROP);
				}
				if (out == 6) {
					plan.prop(right, gallery + 1, forward, Blocks.SPRUCE_FENCE);
				}
			}
		}
		StrongholdFloors.sink(plan, 5, 5);
		for (int right = -2; right <= 2; right++) {
			for (int forward = -2; forward <= 2; forward++) {
				plan.stand(right, forward, Blocks.CARPET.red());
			}
		}
		for (int along = -6; along <= 6; along++) {
			if (StrongholdShell.isPier(along)) {
				// Half columns in front of the piers, or the full shelves would make one flat wall.
				for (int up = 0; up < Kind.LIBRARY.spring(); up++) {
					for (int side : new int[] {-1, 1}) {
						plan.build(side * (half - 1), up, along, up == gallery ? Part.BAND : Part.PIER);
						plan.build(along, up, side * (half - 1), up == gallery ? Part.BAND : Part.PIER);
					}
				}
				continue;
			}
			for (int up = 0; up < 8; up++) {
				if (up == gallery) {
					continue;
				}
				for (int side : new int[] {-1, 1}) {
					book(plan, side * half, up, along, plan.side(-side));
					book(plan, along, up, side * half, plan.ahead(-side));
				}
			}
		}
		for (int up = 0; up <= gallery; up++) {
			plan.put(plan.at(7, up, -7), StrongholdProps.ladder(plan.side(-1)), Part.PROP);
		}
		for (int side : new int[] {-1, 1}) {
			plan.prop(side * 3, -1, 3, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
			plan.prop(side * 4, -1, 3, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
			plan.prop(side * 4, 0, 3, StrongholdProps.candles(3, false));
			plan.prop(side * 3, -1, 2, stair(Blocks.SPRUCE_STAIRS, plan.ahead(-1)));
		}
		plan.prop(-3, -1, -3, StrongholdProps.facing(Blocks.LECTERN, plan.ahead(1)));
		plan.prop(3, -1, -3, Blocks.CARTOGRAPHY_TABLE);
		StrongholdProps.chandelier(plan, 0, 7, 0);
		plan.chest(-7, gallery + 1, 7, plan.side(1));
	}

	private static void book(Blueprint plan, int right, int up, int forward, Direction front) {
		BlockPos pos = plan.at(right, up, forward);
		float r = plan.blocks.patch(pos, 2, 61);
		if (r < 0.5F) {
			plan.prop(right, up, forward, Blocks.BOOKSHELF);
		} else if (r < 0.72F) {
			plan.prop(right, up, forward, StrongholdProps.facing(Blocks.CHISELED_BOOKSHELF, front));
		} else if (r > 0.86F) {
			plan.prop(right, up, forward, Blocks.COBWEB);
		}
	}

	/** Somebody they looked up to, with benches facing it. The statue has lost its head, and it has rolled into a corner. */
	private static void shrine(Blueprint plan) {
		StrongholdFloors.rim(plan, Kind.SHRINE, 7);
		for (int side : new int[] {-1, 1}) {
			for (int right = 3; right <= 5; right++) {
				for (int forward : new int[] {-5, 5}) {
					if (plan.random(side * right, 0, forward, 78) < 0.85F && !(side > 0 && forward < 0)) {
						plan.prop(side * right, 0, forward, stair(Blocks.SPRUCE_STAIRS, plan.ahead(forward)));
					}
				}
			}
		}
		for (int right = -2; right <= 2; right++) {
			for (int forward = -2; forward <= 2; forward++) {
				boolean edge = Math.max(Math.abs(right), Math.abs(forward)) == 2;
				plan.build(right, 0, forward, edge ? Part.BAND : Part.FLOOR);
				if (!edge) {
					plan.build(right, 1, forward, Part.BAND);
				}
			}
		}
		for (int side : new int[] {-1, 1}) {
			plan.prop(side, 2, 0, Blocks.CHISELED_STONE_BRICKS);
			plan.prop(side, 3, 0, Blocks.POLISHED_ANDESITE);
			plan.prop(side * 2, 6, 0, stair(Blocks.POLISHED_ANDESITE_STAIRS, plan.side(-side)));
			plan.prop(side * 2, 5, 0, Blocks.STONE_BRICK_WALL);
			plan.prop(side * 2, 4, -1, StrongholdProps.topSlab(Blocks.POLISHED_ANDESITE_SLAB));
		}
		for (int right = -1; right <= 1; right++) {
			for (int up = 4; up <= 6; up++) {
				plan.prop(right, up, 0, Blocks.POLISHED_ANDESITE);
			}
		}
		// A sword held point down.
		for (int up = 2; up <= 4; up++) {
			plan.prop(0, up, -1, up == 4 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE_WALL);
		}
		plan.prop(0, 7, 0, Blocks.COBBLESTONE_SLAB);
		plan.prop(5, 0, -5, Blocks.CHISELED_STONE_BRICKS);
		plan.prop(4, 0, -5, Blocks.COBBLESTONE_SLAB);
		for (int[] spot : new int[][] {{-3, -2}, {-3, 2}, {3, 2}, {2, -3}, {-2, -3}, {2, 3}}) {
			float r = plan.random(spot[0], 0, spot[1], 62);
			plan.prop(spot[0], 0, spot[1], StrongholdProps.candles(r > 0.8F ? 1 : 1 + (int) (r * 3.9F), r > 0.8F));
		}
		for (int side : new int[] {-1, 1}) {
			for (int end : new int[] {-5, 5}) {
				StrongholdProps.bay(plan, side * 8, end, NOTHING, StrongholdBlocks.state(Blocks.DECORATED_POT), NOTHING);
			}
		}
	}

	// ---- Works

	/** Cells behind bars on both sides of a sunken corridor. Some still have someone in them. */
	private static void cells(Blueprint plan) {
		Kind kind = Kind.CELLS;
		StrongholdFloors.sink(plan, 2, 7);
		for (int side : new int[] {-1, 1}) {
			for (int forward = -kind.length(); forward <= kind.length(); forward++) {
				if (Math.abs(forward) <= 1) {
					continue;
				}
				boolean pier = StrongholdShell.isPier(forward);
				for (int up = 0; up < kind.height(); up++) {
					if (pier) {
						for (int right = 3; right < kind.width(); right++) {
							plan.build(side * right, up, forward, right > 3 ? Part.WALL : up == 0 || up == 3 ? Part.BAND : Part.PIER);
						}
					} else if (up >= 3) {
						plan.build(side * 3, up, forward, up == 3 ? Part.BAND : Part.WALL);
					} else {
						plan.prop(side * 3, up, forward, Blocks.IRON_BARS);
					}
				}
			}
			for (int end : new int[] {-1, 1}) {
				plan.prop(side * 7, 0, end * 6, Blocks.HAY_BLOCK);
				if (plan.random(side * 5, 0, end * 5, 42) < 0.7F) {
					plan.piglin(side * 5, 0, end * 5);
				} else {
					// This one got out.
					plan.open(side * 3, 0, end * 5);
					plan.open(side * 3, 1, end * 5);
				}
			}
		}
	}

	/** One great tomb in the middle, and rows of coffins round it on banks, more of them than they had planned for. */
	private static void crypt(Blueprint plan) {
		StrongholdFloors.corners(plan, Kind.CRYPT, 3);
		for (int right = -1; right <= 1; right++) {
			for (int forward = -2; forward <= 2; forward++) {
				boolean side = Math.abs(right) == 1 || Math.abs(forward) == 2;
				plan.prop(right, 0, forward, side ? Math.abs(right) + Math.abs(forward) == 3 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE : Blocks.CAVE_AIR);
				// The lid was pushed off to one side.
				if (forward < 0 || right > 0) {
					plan.prop(right, 1, forward, Blocks.POLISHED_DEEPSLATE_SLAB);
				}
			}
		}
		plan.chest(0, 0, 1, plan.ahead(-1));
		plan.prop(0, 0, 0, Blocks.BONE_BLOCK);
		for (int right : new int[] {-5, -3, 3, 5}) {
			for (int forward : new int[] {-5, 5}) {
				StrongholdProps.coffin(plan, right, forward, plan.random(right, 0, forward, 65) < 0.3F);
			}
		}
		for (int side : new int[] {-1, 1}) {
			for (int bay : new int[] {-5, 0, 5}) {
				for (int along = -1; along <= 1; along++) {
					plan.prop(side * 8, 1, bay + along, StrongholdProps.topSlab(Blocks.STONE_BRICK_SLAB));
				}
				if (bay == 0) {
					plan.prop(side * 8, 0, bay, Blocks.BONE_BLOCK);
				}
				plan.prop(side * 8, 2, bay, plan.random(side, 2, bay, 66) < 0.5F ? Blocks.SKELETON_SKULL.defaultBlockState() : StrongholdProps.candles(2, false));
			}
		}
		plan.prop(-7, 5, 7, Blocks.COBWEB);
		plan.prop(-6, 5, 7, Blocks.COBWEB);
	}

	/** They kept a piece of the Nether behind glass, to learn how it grows. It got out. */
	private static void laboratory(Blueprint plan) {
		StrongholdFloors.corners(plan, Kind.LABORATORY, 5);
		for (int right = -2; right <= 2; right++) {
			for (int forward = -2; forward <= 2; forward++) {
				boolean edge = Math.abs(right) == 2 || Math.abs(forward) == 2;
				boolean corner = Math.abs(right) == 2 && Math.abs(forward) == 2;
				plan.prop(right, 0, forward, edge ? Blocks.POLISHED_DEEPSLATE : Blocks.CRIMSON_NYLIUM);
				for (int up = 1; up <= 3; up++) {
					// The side towards the door is smashed.
					boolean broken = forward == -2 && plan.random(right, up, forward, 67) < 0.75F;
					if (corner) {
						plan.prop(right, up, forward, Blocks.POLISHED_DEEPSLATE_WALL);
					} else if (edge && !broken) {
						plan.prop(right, up, forward, Blocks.GLASS);
					}
				}
				plan.prop(right, 4, forward, edge ? Blocks.POLISHED_DEEPSLATE_SLAB : Blocks.GLASS);
			}
		}
		plan.prop(0, 1, 0, Blocks.CRIMSON_STEM);
		plan.prop(0, 2, 0, Blocks.CRIMSON_STEM);
		plan.prop(0, 3, 0, Blocks.NETHER_WART_BLOCK);
		plan.prop(-1, 3, 0, Blocks.NETHER_WART_BLOCK);
		plan.prop(1, 3, 0, Blocks.NETHER_WART_BLOCK);
		plan.prop(1, 1, 1, Blocks.CRIMSON_FUNGUS);
		plan.prop(-1, 1, -1, Blocks.CRIMSON_ROOTS);
		plan.prop(-1, 0, -3, Blocks.NETHERRACK);
		for (int side : new int[] {-1, 1}) {
			StrongholdProps.bay(plan, side * 8, -5, StrongholdBlocks.state(Blocks.CAULDRON), StrongholdProps.topSlab(Blocks.SPRUCE_SLAB), StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
			plan.stand(side * 8, -5, Blocks.DECORATED_POT);
			StrongholdProps.bay(plan, side * 8, 5, StrongholdProps.facing(Blocks.CHISELED_BOOKSHELF, plan.side(-side)), StrongholdBlocks.state(Blocks.BOOKSHELF), StrongholdProps.facing(Blocks.LECTERN, plan.side(-side)));
			for (int end : new int[] {-1, 1}) {
				plan.stand(side * 5, end * 8, Blocks.TINTED_GLASS);
				plan.stand(side * 5, end * 8, Blocks.TINTED_GLASS);
			}
		}
		plan.chest(6, 1, 6, plan.side(-1));
	}

	/** A great hearth under a hood on a step, with everything a smith needs within reach. */
	private static void forge(Blueprint plan) {
		StrongholdFloors.raise(plan, -4, 4, -4, 4, 1);
		StrongholdFloors.ring(plan, 5, 5, 0, -1);
		for (int right = -2; right <= 2; right++) {
			for (int forward = -2; forward <= 2; forward++) {
				int out = Math.max(Math.abs(right), Math.abs(forward));
				plan.prop(right, 1, forward, out == 2 ? Blocks.BRICKS : Blocks.MAGMA_BLOCK);
				if (out == 2) {
					plan.prop(right, 5, forward, StrongholdProps.upsideDown(stair(Blocks.BRICK_STAIRS, Math.abs(right) == 2 ? plan.side(-right) : plan.ahead(-forward))));
				} else {
					for (int up = 6; up < Kind.FORGE.height(); up++) {
						if (out == 1 && plan.isOpen(plan.at(right, up, forward))) {
							plan.prop(right, up, forward, Blocks.BRICKS);
						}
					}
				}
				if (Math.abs(right) == 2 && Math.abs(forward) == 2) {
					for (int up = 2; up < 5; up++) {
						plan.prop(right, up, forward, Blocks.BRICK_WALL);
					}
				}
			}
		}
		plan.stand(4, -3, Blocks.CHIPPED_ANVIL);
		plan.stand(-4, 3, Blocks.DAMAGED_ANVIL);
		plan.stand(-4, -3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 1));
		plan.chest(7, 0, -7, plan.side(-1));
		for (int side : new int[] {-1, 1}) {
			StrongholdProps.bay(plan, side * 8, -5, StrongholdBlocks.state(Blocks.GRINDSTONE), StrongholdBlocks.state(Blocks.SMITHING_TABLE), NOTHING);
			StrongholdProps.bay(plan, side * 8, 5, StrongholdProps.facing(Blocks.BLAST_FURNACE, plan.side(-side)), NOTHING, StrongholdProps.facing(Blocks.BLAST_FURNACE, plan.side(-side)));
			plan.prop(side * 5, 4, 0, Blocks.IRON_CHAIN);
		}
		StrongholdProps.goods(plan, 7, 7, 3);
	}

	/** A tank with columns standing in it, and paths across. */
	private static void cistern(Blueprint plan) {
		Kind kind = Kind.CISTERN;
		for (int right = -6; right <= 6; right++) {
			for (int forward = -11; forward <= 11; forward++) {
				boolean path = Math.abs(right) <= 1 || Math.abs(forward) <= 1;
				plan.build(right, -3, forward, Part.FLOOR);
				if (path) {
					plan.build(right, -1, forward, Part.LANE);
				} else {
					plan.prop(right, -2, forward, Blocks.WATER);
					plan.prop(right, -1, forward, Blocks.WATER);
				}
			}
		}
		StrongholdProps.columns(plan, kind, 3);
		for (int right = -4; right <= 4; right++) {
			for (int forward = -10; forward <= 10; forward++) {
				if (Math.abs(right) >= 3 && StrongholdShell.isPier(forward)) {
					plan.build(right, -1, forward, Part.PIER);
					plan.build(right, -2, forward, Part.PIER);
				}
			}
		}
		StrongholdProps.bay(plan, -8, 5, StrongholdBlocks.state(Blocks.CAULDRON), NOTHING, StrongholdBlocks.state(Blocks.DECORATED_POT));
	}

	/** A cellar. What's left is piled in the corners, up on a step to keep it dry. */
	private static void storeroom(Blueprint plan) {
		StrongholdFloors.corners(plan, Kind.STOREROOM, 4);
		StrongholdProps.columns(plan, Kind.STOREROOM, 2);
		StrongholdProps.goods(plan, 7, -7, 3);
		StrongholdProps.goods(plan, -7, -7, 4);
		StrongholdProps.goods(plan, 7, 7, 3);
		for (int side : new int[] {-1, 1}) {
			for (int along = -1; along <= 1; along++) {
				StrongholdProps.shelf(plan, side * 8, 1, along, plan.side(side));
			}
			plan.prop(side * 8, 0, 0, Blocks.BARREL);
		}
		plan.prop(7, 4, -7, Blocks.COBWEB);
		plan.chest(5, 1, 8, plan.ahead(-1));
		StrongholdAging.collapse(plan, -8, 8, 5);
	}

	/** Small and square, with the gold on a step behind bars somebody has already bent. */
	private static void treasury(Blueprint plan) {
		plan.prop(-1, 0, 3, Blocks.CHISELED_DEEPSLATE);
		plan.prop(-1, 1, 3, Blocks.DECORATED_POT);
		plan.prop(0, 0, 3, Blocks.POLISHED_DEEPSLATE);
		plan.chest(0, 1, 3, plan.ahead(-1));
		plan.prop(1, 0, 3, Blocks.CHISELED_DEEPSLATE);
		plan.prop(1, 1, 3, StrongholdProps.candles(1, true));
		StrongholdFloors.steps(plan, -1, 1, 2, 2, 0, plan.ahead(1));
		for (int right = -Kind.TREASURY.width(); right <= Kind.TREASURY.width(); right++) {
			for (int up = 0; up < Kind.TREASURY.height(); up++) {
				if (Math.abs(right) >= 2 || up >= 2) {
					plan.bars(right, up, 1);
				}
			}
		}
		plan.prop(-2, 0, 2, Blocks.DECORATED_POT);
	}

	// ---- The breach

	/** The Nether has a room of its own here. */
	private static void fungusGarden(Blueprint plan) {
		plan.leastGrowth = 0.85F;
		StrongholdFloors.mounds(plan, Kind.FUNGUS_GARDEN);
		StrongholdAging.collapse(plan, 13, -8, 6);
		for (int[] tree : new int[][] {{-9, -4, 7}, {-5, 5, 9}, {5, 4, 6}, {8, -4, 8}, {10, 5, 5}}) {
			StrongholdProps.fungus(plan, tree[0], tree[1], tree[2] + (int) (plan.random(tree[0], 0, tree[1], 68) * 2));
		}
		plan.piglin(4, 0, -4);
	}

	/** The floor fell into the lava below. A bridge down the middle is all that held. */
	private static void chasm(Blueprint plan) {
		int bottom = -2 - Kind.CHASM.depth();
		for (int right = -7; right <= 7; right++) {
			for (int forward = -12; forward <= 12; forward++) {
				double ragged = plan.blocks.patch(plan.at(right, 0, forward), 3, 69) * 4;
				boolean ledge = Math.abs(right) + ragged > 8.4 || Math.abs(forward) + ragged > 13;
				boolean bridge = Math.abs(right) <= 1 || Math.abs(forward) <= 1;
				if (ledge) {
					continue;
				}
				for (int up = bottom + 1; up < 0; up++) {
					BlockPos pos = plan.at(right, up, forward);
					if (bridge && up == -1) {
						continue;
					}
					if (bridge && up == -2) {
						if (Math.abs(right) == 1 || Math.abs(forward) == 1) {
							plan.corbel(right, up, forward, Math.abs(right) == 1 ? plan.side(-right) : plan.ahead(-forward), Part.PIER);
						}
					} else if (up <= bottom + 2) {
						plan.put(pos, StrongholdBlocks.state(Blocks.LAVA), Part.PROP);
					} else {
						plan.clear(pos);
					}
				}
			}
		}
		int w = Kind.CHASM.width() + 1, l = Kind.CHASM.length() + 1;
		for (int right = -w; right <= w; right++) {
			for (int forward = -l; forward <= l; forward++) {
				for (int up = bottom; up < -2; up++) {
					BlockPos pos = plan.at(right, up, forward);
					if (plan.isBuilt(pos)) {
						plan.put(pos, plan.blocks.rock(pos), Part.ROUGH);
					}
				}
			}
		}
		plan.piglin(7, 0, 7);
	}

	/** The last people here built a wall across the room with a step to shoot from, and faced the portal. */
	private static void lastStand(Blueprint plan) {
		StrongholdFloors.raise(plan, -8, 8, 2, 2, 1);
		for (int right = -8; right <= 8; right++) {
			if (Math.abs(right) <= 1) {
				continue;
			}
			// Something came through here.
			boolean broken = plan.blocks.patch(plan.at(right, 0, 3), 3, 43) < 0.38F;
			int height = broken ? 1 : right % 2 == 0 ? 3 : 2;
			for (int up = 0; up < height; up++) {
				if (plan.isOpen(plan.at(right, up, 3))) {
					plan.build(right, up, 3, up == 0 ? Part.BAND : Part.ROUGH);
				}
			}
			if (broken) {
				for (int forward = 4; forward <= 5; forward++) {
					if (plan.random(right, 0, forward, 44) < 0.6F && plan.isOpen(plan.at(right, 0, forward))) {
						plan.put(plan.at(right, 0, forward), plan.blocks.rubble(plan.at(right, 0, forward)), Part.ROUGH);
					}
				}
			}
		}
		plan.prop(3, 0, -5, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		plan.prop(4, 0, -7, Blocks.SKELETON_SKULL);
		plan.prop(-3, 0, -3, Blocks.SKELETON_SKULL);
		plan.stand(5, 2, Blocks.SKELETON_SKULL);
		plan.prop(-6, 0, -5, Blocks.HAY_BLOCK);
		plan.prop(-6, 0, -4, Blocks.CARPET.gray());
		plan.piglin(3, 0, 6);
		plan.piglin(-4, 0, 6);
		StrongholdAging.collapse(plan, 8, 8, 5);
		StrongholdAging.collapse(plan, -8, -8, 4);
	}
}
