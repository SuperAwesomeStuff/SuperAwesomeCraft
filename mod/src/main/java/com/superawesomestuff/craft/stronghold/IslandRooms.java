package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The floor under the {@link Island}'s yard, as round as the yard is. A crypt sits under the portal, a vaulted gallery runs round
 * it, and eight wedges open off that, one for each thing the builders did on this side. The wall of one of them has come down,
 * and that's where the horde got in. Three stairs lead up: one winds round the pier under the portal, and there's one in the halls
 * at the north and south edge of the yard.
 */
final class IslandRooms {
	/** Where a player's feet go. */
	static final int FLOOR = -9;
	/** The foot of each stair, where the horde comes from. */
	static final List<BlockPos> WAYS_UP = List.of(new BlockPos(0, FLOOR, 27), new BlockPos(0, FLOOR, -27), new BlockPos(7, FLOOR, 0));
	/** Where each ring ends, counted from the middle. A wall two blocks thick stands between them. */
	private static final double CRYPT = 9.3, GALLERY_IN = 11.4, GALLERY = 15.4, ROOMS_IN = 17, ROOMS = 28.4, HALLS = 30.4;

	/** The wedges, an eighth of the circle each, clockwise from the east. The towers stand on the walls between them. */
	private enum Wedge {
		/** The hearth is cut through to the lake. */
		FORGE,
		BREACH,
		SOUTH_HALL,
		GARDEN,
		/** What they caught, and what's left of the biggest. */
		PENS,
		/** They planned it all round a model of this place. */
		MAPS,
		NORTH_HALL,
		VAULT;

		boolean isHall() {
			return this == SOUTH_HALL || this == NORTH_HALL;
		}

		/** The way out from the middle. */
		private double angle() {
			return this.ordinal() * Math.PI / 4;
		}

		/** @param along,across counted from the middle, outwards and to the right of that */
		BlockPos at(double along, double across) {
			double cos = Math.cos(this.angle()), sin = Math.sin(this.angle());
			return new BlockPos((int) Math.round(along * cos - across * sin), FLOOR, (int) Math.round(along * sin + across * cos));
		}

		/** The nearest direction to the way back to the middle. */
		Direction inward() {
			return Direction.getApproximateNearest(-Math.cos(this.angle() + 0.01), 0, -Math.sin(this.angle() + 0.01));
		}
	}

	/**
	 * A spot as its wedge sees it.
	 *
	 * @param out from the middle
	 * @param edge to the wall beside it
	 */
	private record Spot(Wedge wedge, double out, double along, double across, double edge) {
		static Spot of(int x, int z) {
			double out = Math.hypot(x, z), angle = Math.atan2(z, x);
			int turn = (int) Math.round(angle / (Math.PI / 4));
			double off = angle - turn * Math.PI / 4;
			return new Spot(Wedge.values()[Math.floorMod(turn, 8)], out, out * Math.cos(off), out * Math.sin(off), out * Math.sin(Math.PI / 8 - Math.abs(off)));
		}

		double from(double along, double across) {
			return Math.hypot(this.along - along, this.across - across);
		}

		boolean isDoor(int up) {
			return Math.abs(this.across) <= (up < 3 ? 1.5 : 0.6) && up < 4;
		}

		boolean isRoom() {
			return this.out > ROOMS_IN && this.out <= (this.wedge.isHall() ? HALLS : ROOMS) && this.edge > 1;
		}
	}

	private IslandRooms() {
	}

	static void draw(ArenaModel m) {
		ArenaModel.box(-31, FLOOR - 2, -31, 31, -3, 31, (x, y, z) -> {
			Spot spot = Spot.of(x, z);
			if (spot.out <= CRYPT) {
				return;
			}
			int up = y - FLOOR;
			if (spot.out <= GALLERY_IN) {
				// The crypt opens towards every second wedge.
				passage(m, x, y, z, spot.wedge.ordinal() % 2 == 1 && spot.isDoor(up));
			} else if (spot.out <= GALLERY) {
				gallery(m, x, y, z, Math.abs(spot.out - (GALLERY_IN + GALLERY) / 2));
			} else if (spot.out <= ROOMS_IN) {
				passage(m, x, y, z, spot.isDoor(up));
			} else if (spot.isRoom()) {
				room(m, x, y, z, spot);
			}
		});
		crypt(m);
		forge(m);
		breach(m);
		halls(m);
		garden(m);
		pens(m);
		maps(m);
		vault(m);
	}

	private static void passage(ArenaModel m, int x, int y, int z, boolean open) {
		if (open && y >= FLOOR) {
			m.open(x, y, z);
		} else {
			m.build(x, y, z, open || y == FLOOR - 1 ? Part.LANE : Part.PIER);
		}
	}

	/** @param off how far this is from its middle line */
	private static void gallery(ArenaModel m, int x, int y, int z, double off) {
		int up = y - FLOOR;
		boolean rib = Island.rib(x, z, 16, 1.5, 0.5);
		int high = (off < 0.8 ? 6 : off < 1.5 ? 5 : 4) - (rib ? 1 : 0);
		if (up < 0) {
			m.build(x, y, z, off < 0.8 ? Part.LANE : Part.FLOOR);
		} else if (up < high && !(rib && off > 1.5)) {
			m.open(x, y, z);
		} else {
			m.build(x, y, z, rib ? Part.RIB : up < 4 ? Part.WALL : Part.CEILING);
		}
	}

	/** The bare room: its floor, its ceiling and whatever holds that up. */
	private static void room(ArenaModel m, int x, int y, int z, Spot spot) {
		int up = y - FLOOR;
		// In the halls, each beam is one block wide and lies on a row of columns.
		double thick = spot.wedge.isHall() ? 0.1 : 0.6, first = spot.wedge.isHall() ? 20 : 20.5;
		boolean beam = Math.abs(spot.along - first) < thick || Math.abs(spot.along - first - 4) < thick;
		double side = Math.abs(spot.across);
		int high = switch (spot.wedge) {
			case FORGE -> beam ? 6 : 7;
			case BREACH -> 6;
			case SOUTH_HALL, NORTH_HALL -> side < 2.5 ? beam ? 6 : 7 : side < 5.5 ? beam || Math.abs(side - 4) < 0.1 ? 5 : 6 : 5;
			case GARDEN -> beam ? 4 : 5;
			case PENS -> spot.edge < 2 ? 5 : beam ? 6 : 7;
			case MAPS -> 7 - (int) Math.clamp(spot.from(22.7, 0) / 2 - 1, 0, 3);
			case VAULT -> beam || Math.abs(side - 3.5) < 0.6 ? 4 : 5;
		};
		// Three rooms have a part one step down.
		boolean sunk = switch (spot.wedge) {
			case PENS -> spot.along > 19.5 && spot.along < 26.5 && spot.edge > 2.4;
			case MAPS -> spot.from(22.7, 0) < 4.4;
			case VAULT -> spot.from(23, 0) < 4.6;
			default -> false;
		};
		int low = sunk ? -1 : 0;
		if (up < low) {
			m.build(x, y, z, sunk ? Part.LANE : spot.edge < 2 || spot.out < ROOMS_IN + 1 || spot.out > ROOMS - 1 ? Part.BAND : Part.FLOOR);
		} else if (up < high && !(beam && spot.edge < 1.9 && spot.wedge != Wedge.BREACH)) {
			m.open(x, y, z);
		} else {
			m.build(x, y, z, beam ? up < high ? Part.PIER : Part.RIB : Part.CEILING);
		}
	}

	// ---- Putting things in them

	private static void put(ArenaModel m, Wedge wedge, double along, double across, int up, BlockState state) {
		BlockPos at = wedge.at(along, across);
		m.prop(at.getX(), FLOOR + up, at.getZ(), state);
	}

	private static void put(ArenaModel m, Wedge wedge, double along, double across, int up, Block block) {
		put(m, wedge, along, across, up, block.defaultBlockState());
	}

	private static void chest(ArenaModel m, Wedge wedge, double along, double across, int up, Kind loot) {
		BlockPos at = wedge.at(along, across);
		m.chest(at.getX(), FLOOR + up, at.getZ(), wedge.inward(), loot);
	}

	private static void chain(ArenaModel m, Wedge wedge, double along, double across, int length) {
		BlockPos at = wedge.at(along, across);
		int top = -2;
		while (!m.isOpen(at.getX(), top, at.getZ())) {
			top--;
		}
		for (int i = 0; i < length; i++) {
			m.prop(at.getX(), top - i, at.getZ(), Blocks.IRON_CHAIN);
		}
	}

	private interface Fill {
		/** @param up from the floor */
		void at(int x, int up, int z, Spot spot);
	}

	/** Every spot of one room, from {@code from} blocks above its floor to {@code to}. */
	private static void each(Wedge wedge, int from, int to, Fill fill) {
		ArenaModel.box(-31, from, -31, 31, to, 31, (x, up, z) -> {
			Spot spot = Spot.of(x, z);
			if (spot.wedge == wedge && spot.isRoom()) {
				fill.at(x, up, z, spot);
			}
		});
	}

	/** Lava straight from the lake, behind bars, with a hood over it. */
	private static void forge(ArenaModel m) {
		Wedge forge = Wedge.FORGE;
		each(forge, 0, 6, (x, up, z, spot) -> {
			double side = Math.abs(spot.across);
			if (spot.along < 25.5 || side > (up > 3 ? 2.5 : 3.5) || m.isBuilt(x, FLOOR + up, z)) {
				return;
			}
			boolean mouth = side < 2.5 && up < 3;
			if (!mouth) {
				m.build(x, FLOOR + up, z, up == 3 ? Part.BAND : Part.PIER);
			} else if (spot.along < 26.5) {
				if (up == 0) {
					m.build(x, FLOOR, z, Part.BAND);
				} else {
					m.prop(x, FLOOR + up, z, Blocks.IRON_BARS);
				}
			} else if (up == 0) {
				m.prop(x, FLOOR, z, Blocks.LAVA);
			}
		});
		for (int side : new int[] {-1, 1}) {
			put(m, forge, 26, side * 5, 0, StrongholdProps.facing(Blocks.BLAST_FURNACE, Direction.WEST));
			put(m, forge, 26, side * 5, 1, Blocks.POLISHED_DEEPSLATE);
			put(m, forge, 22, side * 3, 0, side < 0 ? Blocks.DAMAGED_ANVIL : Blocks.SMITHING_TABLE);
			chain(m, forge, 22, side * 5, side < 0 ? 4 : 2);
			chain(m, forge, 18, side * 3, side < 0 ? 1 : 3);
		}
		put(m, forge, 22, -5, 0, Blocks.CAULDRON);
		put(m, forge, 22, 5, 0, StrongholdProps.facing(Blocks.GRINDSTONE, Direction.WEST));
		chest(m, forge, 26, 7, 0, Kind.FORGE);
	}

	/** Two rows of columns, down to the stairs. Each stands under the point where two beams cross. */
	private static void halls(ArenaModel m) {
		for (Wedge hall : List.of(Wedge.SOUTH_HALL, Wedge.NORTH_HALL)) {
			for (int along : new int[] {20, 24}) {
				for (int side : new int[] {-1, 1}) {
					BlockPos at = hall.at(along, side * 4);
					for (int up = 0; up < 5; up++) {
						for (Direction way : Direction.values()) {
							// Thicker at both ends.
							if (way.getAxis() == Direction.Axis.Y || up == 0 || up == 4) {
								BlockPos part = way.getAxis() == Direction.Axis.Y ? at : at.relative(way);
								if (m.isOpen(part.getX(), FLOOR + up, part.getZ())) {
									m.build(part.getX(), FLOOR + up, part.getZ(), up == 0 || up == 4 ? Part.BAND : Part.PIER);
								}
							}
						}
					}
				}
			}
		}
		// Whoever was off watch sat at the foot of the south stair.
		Wedge south = Wedge.SOUTH_HALL, north = Wedge.NORTH_HALL;
		put(m, south, 25, 8, 0, StrongholdProps.facing(Blocks.SMOKER, Direction.EAST));
		put(m, south, 26, 8, 0, Blocks.BARREL);
		put(m, south, 26, 8, 1, Blocks.DECORATED_POT);
		put(m, south, 22, 7, 0, Blocks.CRAFTING_TABLE);
		chest(m, south, 28, 6, 0, Kind.ARMOURY);
		put(m, north, 28, 8, 0, Blocks.TARGET);
		put(m, north, 28, 8, 1, Blocks.TARGET);
		put(m, north, 25, 8, 0, Blocks.FLETCHING_TABLE);
	}

	/** They tried to live off what grows here. One bed is still going. */
	private static void garden(ArenaModel m) {
		Wedge garden = Wedge.GARDEN;
		each(garden, 0, 0, (x, up, z, spot) -> {
			double off = Math.min(Math.abs(spot.out - 21), Math.abs(spot.out - 25.5));
			if (Math.abs(spot.across) < 2 || spot.edge < 2.2 || off > 1.5) {
				return;
			}
			if (off > 0.8 || Math.abs(spot.across) < 2.8) {
				m.prop(x, FLOOR, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
			} else {
				m.prop(x, FLOOR, z, Blocks.SOUL_SAND);
				float r = m.random(x, 0, z, 241);
				if (r < (spot.across > 0 ? 0.85F : 0.3F)) {
					m.prop(x, FLOOR + 1, z, Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, (int) (r * 40) % 4));
				}
			}
		});
		put(m, garden, 23, 0, 4, Blocks.SHROOMLIGHT);
		put(m, garden, 18.5, 4, 0, Blocks.COMPOSTER);
		put(m, garden, 27, 1, 0, Blocks.BONE_BLOCK);
		chest(m, garden, 27, 0, 0, Kind.KITCHEN);
	}

	/** A beast nobody has seen alive lies in the pit it was kept in. */
	private static void pens(ArenaModel m) {
		Wedge pens = Wedge.PENS;
		for (int across = -6; across <= 5; across++) {
			put(m, pens, 23, across, across == 5 ? 2 : 3, bone(Direction.Axis.Z));
			if (across % 2 == 0 && across < 5) {
				for (int side : new int[] {-1, 1}) {
					// One side of its ribs is broken where they dragged something out.
					boolean broken = side > 0 && across == 0;
					put(m, pens, 23 + side, across, 3, bone(Direction.Axis.X));
					put(m, pens, 23 + side * 2, across, 3, bone(Direction.Axis.X));
					for (int up = broken ? -2 : 2; up >= -1; up--) {
						put(m, pens, 23 + side * 2, across, up, bone(Direction.Axis.Y));
					}
				}
			}
		}
		put(m, pens, 23, 5, 3, bone(Direction.Axis.Z));
		// Its skull, on the floor at the end of its neck.
		for (int across = 5; across <= 7; across++) {
			for (int along = 22; along <= 24; along++) {
				for (int up = -1; up <= 1; up++) {
					boolean eye = across == 6 && up == 0 && along != 23;
					if (!(across == 7 && up == 1)) {
						put(m, pens, along, across, up, eye ? Blocks.BLACKSTONE.defaultBlockState() : bone(Direction.Axis.Z));
					}
				}
			}
		}
		each(pens, 0, 2, (x, up, z, spot) -> {
			if (Math.abs(spot.along - 19) < 0.1 && Math.abs(spot.across) > 1.5 && m.isOpen(x, FLOOR + up, z)) {
				m.prop(x, FLOOR + up, z, Blocks.IRON_BARS);
			}
		});
		chain(m, pens, 22, -4, 2);
		chain(m, pens, 25, 3, 2);
		put(m, pens, 27, 3, 0, Blocks.HAY_BLOCK);
		put(m, pens, 27, 4, 0, Blocks.HAY_BLOCK);
		put(m, pens, 27, 3, 1, Blocks.HAY_BLOCK);
		chest(m, pens, 27, -4, 0, Kind.STOREROOM);
	}

	private static BlockState bone(Direction.Axis axis) {
		return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
	}

	/** This place in small, on a round table, with books all along the outer wall. */
	private static void maps(ArenaModel m) {
		Wedge maps = Wedge.MAPS;
		each(maps, -1, 2, (x, up, z, spot) -> {
			double off = spot.from(22.7, 0);
			if (up <= 0 && off < 2.7) {
				m.prop(x, FLOOR + up, z, up < 0 ? Blocks.POLISHED_DEEPSLATE : off > 1.8 ? Blocks.POLISHED_BLACKSTONE : off > 0.8 ? Blocks.DYED_TERRACOTTA.orange() : Blocks.CHISELED_STONE_BRICKS);
			} else if (up >= 0 && spot.out > ROOMS - 1 && spot.edge > 2 && Math.abs(spot.across) > 1.6 && m.isOpen(x, FLOOR + up, z)
				&& m.patch(x, up, z, 3, 242) < 0.72F) {
				m.prop(x, FLOOR + up, z, m.random(x, up, z, 243) < 0.75F ? Blocks.BOOKSHELF : Blocks.CHISELED_BOOKSHELF);
			}
		});
		put(m, maps, 22.7, 0, 1, Blocks.DYED_CANDLE.purple().defaultBlockState().setValue(CandleBlock.LIT, true));
		chest(m, maps, 27.3, 0, 0, Kind.LIBRARY);
		put(m, maps, 18.4, 4, 0, StrongholdProps.facing(Blocks.LECTERN, Direction.NORTH));
		put(m, maps, 18.4, -4, 0, Blocks.POLISHED_DEEPSLATE);
		put(m, maps, 18.4, -4, 1, StrongholdProps.candles(3, true));
	}

	/** A cage from floor to ceiling. Somebody got in, but not for everything. */
	private static void vault(ArenaModel m) {
		Wedge vault = Wedge.VAULT;
		each(vault, -1, 4, (x, up, z, spot) -> {
			double off = spot.from(23, 0);
			boolean gap = spot.along < 21.5 && Math.abs(spot.across) < 1.6;
			if (off > 2.8 && off < 3.7 && m.isOpen(x, FLOOR + up, z)) {
				if (up >= 3) {
					m.build(x, FLOOR + up, z, Part.BAND);
				} else if (!gap) {
					m.prop(x, FLOOR + up, z, Blocks.IRON_BARS);
				}
			} else if (up == -1 && off < 1.5) {
				m.prop(x, FLOOR + up, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
			}
		});
		chest(m, vault, 23, 0, 0, Kind.TREASURY);
		for (int side : new int[] {-1, 1}) {
			for (double[] at : new double[][] {{19, 4.5}, {26, 7}}) {
				put(m, vault, at[0], side * at[1], 0, Blocks.CHISELED_POLISHED_BLACKSTONE);
				if (side > 0 || at[0] > 20) {
					put(m, vault, at[0], side * at[1], 1, side > 0 && at[0] > 20 ? Blocks.GILDED_BLACKSTONE : Blocks.DECORATED_POT);
				}
			}
		}
		chest(m, vault, 27, 3, 0, Kind.TREASURY);
	}

	/** The wall fell to the lake, and the horde camped in the hole. */
	private static void breach(ArenaModel m) {
		Wedge breach = Wedge.BREACH;
		ArenaModel.box(8, FLOOR - 1, 8, 34, -3, 34, (x, y, z) -> {
			Spot spot = Spot.of(x, z);
			int up = y - FLOOR;
			if (spot.wedge != breach || spot.out < ROOMS_IN || spot.out > ROOMS && !m.isBuilt(x, y, z)) {
				return;
			}
			// A cave that starts as wide as the room and narrows to the hole.
			double wide = Math.min(spot.edge - 1, 8.5 - Math.max(0, spot.out - 22) * 0.33) + (m.patch(x, y, z, 4, 231) - 0.5) * 3 - Math.max(0, up - 2) * 0.9;
			boolean cave = up >= 0 && up < 6 && (spot.out < ROOMS ? Math.abs(spot.across) < wide + 1.5 : Math.abs(spot.across) < wide) || up >= 0 && up < 4 && Math.abs(spot.across) < 1.6;
			if (cave) {
				m.open(x, y, z);
			} else if (up >= 0 || m.patch(x, 0, z, 5, 232) > 0.4F) {
				m.rock(x, y, z);
			}
		});
		put(m, breach, 22, 0, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
		put(m, breach, 21, 3, 0, Blocks.CARPET.brown());
		put(m, breach, 24, 3, 0, Blocks.CARPET.red());
		put(m, breach, 23, -3, 0, Blocks.CARPET.brown());
		put(m, breach, 19, -3, 0, Blocks.BONE_BLOCK);
		chest(m, breach, 19, 3, 0, Kind.BARRACKS);
	}

	/** Round, under the portal. The builders buried their first dead here, and he has already had them all up again. */
	private static void crypt(ArenaModel m) {
		int r = Mth.floor(CRYPT);
		ArenaModel.box(-r, FLOOR - 2, -r, r, -2, r, (x, y, z) -> {
			double out = Math.hypot(x, z);
			if (out > CRYPT) {
				return;
			}
			boolean beam = Island.rib(x, z, 8, 1.8, 0.5);
			int ceiling = beam ? out > 7 ? -5 : -4 : -3;
			Spot spot = Spot.of(x, z);
			boolean grave = spot.wedge.ordinal() % 2 == 0 && Math.abs(Math.abs(spot.across) - 2) < 0.1 && spot.along > 4.5 && spot.along < 7.5;
			if (y == FLOOR - 2) {
				m.build(x, y, z, Part.FLOOR);
				if (grave) {
					m.prop(x, y, z, Blocks.SOUL_SAND);
				}
			} else if (y == FLOOR - 1 && !grave) {
				m.build(x, y, z, Math.abs(out - 8.4) < 0.6 ? Part.LANE : Part.FLOOR);
			} else if (y < ceiling && !(beam && out > CRYPT - 0.9)) {
				m.open(x, y, z);
			} else {
				m.build(x, y, z, beam ? Part.RIB : Part.CEILING);
			}
		});
		for (int turn = 0; turn < 4; turn++) {
			Wedge side = Wedge.values()[turn * 2];
			// A niche full of whoever didn't get a grave.
			for (int across = -1; across <= 1; across++) {
				put(m, side, 10, across, 0, bone(across == 0 ? Direction.Axis.Y : Direction.Axis.X));
				for (int up = 1; up < 3; up++) {
					BlockPos at = side.at(10, across);
					m.open(at.getX(), FLOOR + up, at.getZ());
				}
				if ((across + turn) % 2 == 0) {
					put(m, side, 10, across, 1, Blocks.SKELETON_SKULL);
				}
			}
			// The lids, pushed off beside the graves.
			put(m, side, 6, 3, 0, Blocks.POLISHED_DEEPSLATE_SLAB);
			put(m, side, 7, turn % 2 == 0 ? 3 : -3, 0, Blocks.POLISHED_DEEPSLATE_SLAB);
			put(m, side, 8, 2, 0, Blocks.CHISELED_DEEPSLATE);
			put(m, side, 8, -2, 0, Blocks.CHISELED_DEEPSLATE);
			put(m, side, 8, turn % 2 == 0 ? 2 : -2, 1, StrongholdProps.candles(2, turn == 1));
		}
		chest(m, Wedge.PENS, 8, 0, 0, Kind.CRYPT);
	}

	// ---- Stairs

	/** Cut through the yard, so they come after it. */
	static void stairs(ArenaModel m) {
		winding(m);
		for (int side : new int[] {-1, 1}) {
			// Along the outer wall of its hall.
			m.flight(side * 2, FLOOR, side * 28, side < 0 ? Direction.WEST : Direction.EAST, 2, -FLOOR);
		}
	}

	/** Two blocks wide, three quarters of the way round the pier that carries the portal. */
	private static void winding(ArenaModel m) {
		m.build(-1, FLOOR, -1, 1, Island.DRUM_HEIGHT - 2, 1, Part.PIER);
		int rise = 0;
		Direction wall = Direction.EAST;
		for (int turn = 0; turn < 3; turn++) {
			Direction way = wall.getClockWise();
			for (int along = -1; along <= (turn < 2 ? 3 : 1); along++) {
				boolean corner = along > 1;
				if (!corner) {
					rise++;
				}
				for (int out = 2; out <= 3; out++) {
					BlockPos at = new BlockPos(0, FLOOR + rise - 1, 0).relative(wall, out).relative(way, along);
					int x = at.getX(), y = at.getY(), z = at.getZ();
					m.build(x, Math.max(FLOOR - 1, rise > 3 ? y - 2 : FLOOR - 1), z, x, y - 1, z, Part.WALL);
					if (corner) {
						m.build(x, y, z, Part.FLOOR);
					} else {
						m.stair(x, y, z, way, Part.FLOOR);
					}
					m.open(x, y + 1, z, x, y + 4, z);
				}
			}
			wall = way;
		}
	}
}
