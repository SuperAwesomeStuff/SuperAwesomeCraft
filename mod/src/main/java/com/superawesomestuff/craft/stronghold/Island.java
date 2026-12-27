package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.Ground.Circle;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Wing;
import java.lang.ref.SoftReference;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The arena at 0, 0 in the Nether (docs/season-1/nether-stronghold.md): the fort's other half, where the builders lost. A
 * round bastion alone in a lake of lava. You arrive at the portal, up on a drum in the middle. The rooms are under the yard
 * ({@link IslandRooms}), and that's where the horde comes from. Towers on the edge look down on the portal, but not into the yard.
 */
public final class Island {
	/** Where its floor has to be, for the lake to be as high as the Nether's. */
	public static final int FLOOR = ArenaModel.FLOOR;
	/** Where you arrive. */
	public static final BlockPos ARRIVAL = new BlockPos(0, 8, 5);
	static final int WALL = 33, DRUM = 11, DRUM_HEIGHT = 8;
	private static final int TOWER_TOP = 11;

	/** @param front the side its door is on */
	private record Tower(int x, int z, Direction front, boolean broken) {
	}

	private static final List<Tower> TOWERS = List.of(new Tower(-12, 29, Direction.NORTH, false), new Tower(12, -29, Direction.SOUTH, false),
		new Tower(29, -12, Direction.WEST, false), new Tower(-29, 12, Direction.EAST, false), new Tower(29, 12, Direction.WEST, true),
		new Tower(-29, -12, Direction.EAST, true));

	/** East and west. The arena had only these at first. */
	private static final List<Circle> FIRST_CIRCLES = List.of(Circle.at(21, 0, 0), Circle.at(-21, 0, 0));
	/** At the foot of the stairs, south and north. */
	private static final List<Circle> STAIR_CIRCLES = List.of(Circle.at(0, 0, 23), Circle.at(0, 0, -23));

	public static final Ground GROUND = new Ground(Stream.concat(FIRST_CIRCLES.stream(), STAIR_CIRCLES.stream()).toList(), new BlockPos(0, 20, 0), new BlockPos(0, 14, 20), IslandRooms.WAYS_UP,
		TOWERS.stream().filter(tower -> !tower.broken).map(tower -> new BlockPos(tower.x, TOWER_TOP, tower.z).relative(tower.front)).toList(),
		at -> at.getY() < DRUM_HEIGHT - 1 || Math.hypot(at.getX(), at.getZ()) > DRUM + 2);

	private Island() {
	}

	/** Everything in it, still to be placed. The same seed always gives the same island. {@code stairCircles} is false for the arena as it was at first. */
	private static ArenaModel draw(long seed, boolean stairCircles) {
		ArenaModel m = new ArenaModel(seed, StrongholdPalette.of(Wing.BREACH));
		m.lake((x, z) -> {
			double out = Math.hypot(x, z);
			if (out < WALL + 9) {
				// The rock it stands on, which shows here and there round its foot.
				return (int) Math.min(ArenaModel.LAVA + 3, ArenaModel.LAVA + 6 - (out - WALL) * 0.9 - m.patch(x, 0, z, 7, 205) * 9);
			}
			float rock = m.patch(x, 0, z, 7, 206);
			return rock > 0.8F ? ArenaModel.LAVA + (int) ((rock - 0.8F) * 22) : ArenaModel.LAVA - 4;
		});
		bastion(m);
		IslandRooms.draw(m);
		yard(m);
		drum(m);
		IslandRooms.stairs(m);
		m.rails(0, WALL);
		colonnade(m);
		TOWERS.forEach(tower -> tower(m, tower));

		m.snap(8, 8, 7, 17, -0.5, -0.5);
		m.fallen(new Vec3(-14, 1, -7), new Vec3(-17, 1, -15), 2, 0, Part.PIER);
		m.bite(18, 1, 28, 5, 1);
		m.bite(-32, 1, -3, 4, 1);
		m.bite(-21, 1, -26, 5, 1);
		spikes(m);
		m.grow((x, y, z) -> {
			double fromBreach = 1.05 - Math.sqrt(Math.pow(x - 25, 2) + Math.pow(z - 25, 2) + y * y * 0.3) / 24;
			return (float) Math.max(y >= -2 ? Math.hypot(x, z) / 56 - 0.1 : Math.hypot(x, z) < 12 ? 0.66 : 0, fromBreach);
		});
		FIRST_CIRCLES.forEach(m::circle);
		if (stairCircles) {
			STAIR_CIRCLES.forEach(m::newCircle);
		}
		m.settle();
		return m;
	}

	private record Drawn(long seed, ArenaModel model) {
	}

	private static volatile SoftReference<Drawn> drawn = new SoftReference<>(null);

	/** Drawing it takes a while, and every chunk it's in needs it. Nothing changes it once it's drawn. */
	static ArenaModel model(long seed) {
		Drawn last = drawn.get();
		if (last == null || last.seed != seed) {
			synchronized (Island.class) {
				last = drawn.get();
				if (last == null || last.seed != seed) {
					last = new Drawn(seed, draw(seed, true));
					drawn = new SoftReference<>(last);
				}
			}
		}
		return last.model;
	}

	/** Gives every block of it, counted from the middle, and returns its chests with the kind of room whose loot they hold. */
	public static Map<BlockPos, Kind> place(long seed, BiConsumer<BlockPos, BlockState> place) {
		ArenaModel model = model(seed);
		model.forEach(place);
		return Map.copyOf(model.chests);
	}

	/** For tests: the arena as it was before it had circles at the foot of the stairs. */
	public static void placeFirst(long seed, BiConsumer<BlockPos, BlockState> place) {
		draw(seed, false).forEach(place);
	}

	/** What it was made of when it was new. */
	public static Ground.Original original(long seed) {
		ArenaModel model = model(seed);
		return new Ground.Original() {
			@Override
			public @Nullable Block at(BlockPos at) {
				BlockState state = model.get(at.getX(), at.getY(), at.getZ());
				return state == null ? null : state.getBlock();
			}

			@Override
			public @Nullable Block before(BlockPos at) {
				return model.before.get(at);
			}
		};
	}

	// ---- Parts of it

	/** The builders' warnings stand all round it in the lake, and smaller ones at the foot of the wall. */
	private static void spikes(ArenaModel m) {
		int bursts = 20, small = 22;
		for (int i = 0; i < bursts; i++) {
			double angle = (i + m.random(i, 0, 0, 340) * 0.6) * Math.PI * 2 / bursts, out = 48 + m.random(i, 0, 0, 341) * (ArenaModel.LAKE - 60);
			m.burst((int) (Math.cos(angle) * out), ArenaModel.LAVA - 4, (int) (Math.sin(angle) * out), 15 + m.random(i, 0, 0, 342) * 14, 350 + i * 4);
		}
		for (int i = 0; i < small; i++) {
			double angle = (i + m.random(i, 1, 0, 340) * 0.7) * Math.PI * 2 / small, out = WALL + 7 + m.random(i, 1, 0, 341) * 4;
			m.spike((int) (Math.cos(angle) * out), ArenaModel.LAVA - 3, (int) (Math.sin(angle) * out), angle, 25 + m.random(i, 1, 0, 342) * 25, 8 + m.random(i, 1, 0, 343) * 7);
		}
	}

	/** Solid from the lake up to the yard. The rooms are cut out of it. */
	private static void bastion(ArenaModel m) {
		int reach = WALL + 6;
		ArenaModel.box(-reach, ArenaModel.LAVA - 6, -reach, reach, -1, reach, (x, y, z) -> {
			double out = Math.hypot(x, z);
			// The foot spreads out, as a sea wall's does.
			if (out <= WALL + 0.4 + Math.max(0, -y - 9) * 0.5) {
				boolean face = out > WALL - 2;
				m.build(x, y, z, y == -2 || y == -9 ? Part.BAND : face && rib(x, z, 24, 2.6, 0) ? Part.PIER : Part.WALL);
			}
		});
	}

	private static void yard(ArenaModel m) {
		ArenaModel.box(-WALL, -1, -WALL, WALL, 1, WALL, (x, y, z) -> {
			double out = Math.hypot(x, z);
			if (y == -1 && out <= WALL + 0.4) {
				boolean ring = Math.abs(out - 15) < 1 || Math.abs(out - 27) < 0.8;
				m.build(x, y, z, out > WALL - 2 ? Part.BAND : ring || out > 15 && out < 27 && rib(x, z, 12, 1.4, 0.5) ? Part.LANE : Part.FLOOR);
			} else if (out <= WALL + 0.4 && out > WALL - 1.2 && (y == 0 || rib(x, z, 40, 3, 0))) {
				m.build(x, y, z, y == 0 ? Part.WALL : Part.BAND);
			}
		});
	}

	/**
	 * What the portal stands on, with a room in it, and the ribs of a dome on four piers over it. The necromancer floats inside the
	 * dome, so it has to stay open towards the yard.
	 */
	private static void drum(ArenaModel m) {
		// Just enough to meet both edges of the stairs.
		double r = DRUM + 0.45;
		ArenaModel.box(-DRUM, 0, -DRUM, DRUM, 33, DRUM, (x, y, z) -> {
			double out = Math.hypot(x, z);
			if (y < DRUM_HEIGHT && out <= r) {
				boolean beam = rib(x, z, 8, 1.8, 0.5);
				int ceiling = beam ? out > 7.4 ? 4 : 5 : 6;
				if (out < 8.6 && y < ceiling) {
					m.open(x, y, z);
				} else {
					m.build(x, y, z, y == 7 ? out > r - 1 ? Part.BAND : Part.FLOOR : out < 8.6 ? beam ? Part.RIB : Part.CEILING
						: y == 0 || y == 6 ? Part.BAND : rib(x, z, 16, 1.8, 0) ? Part.PIER : Part.WALL);
				}
			} else if (y >= DRUM_HEIGHT && y <= 15 && out <= r && out > r - 3 && rib(x, z, 4, 2.8, 0.5)) {
				m.build(x, y, z, y == DRUM_HEIGHT || y == 15 ? Part.BAND : Part.PIER);
			} else if (y > 15 && out > 1.5 && Math.abs(Math.hypot(out + 4, (y - 15) * 0.9) - 14.2) < 1.5) {
				// They curve in to a point, with a ring to tie them together. Only one panel is left between them.
				boolean ring = y == 21 || y == 22;
				if (ring || rib(x, z, 4, 2.6, 0.5)) {
					m.build(x, y, z, ring ? Part.BAND : Part.RIB);
				} else if (x < 0 && z < 0 && y > 22) {
					m.build(x, y, z, Part.WALL);
				}
			}
		});
		for (int side : new int[] {-1, 1}) {
			// A door towards each circle.
			ArenaModel.box(side * 8, 0, -2, side * DRUM, 4, 2, (x, y, z) -> {
				if (Math.abs(z) == 2 || y == 4) {
					m.build(x, y, z, Part.PIER);
				} else if (y == 3 && z != 0) {
					m.corbel(x, y, z, z < 0 ? Direction.NORTH : Direction.SOUTH, Part.PIER);
				} else {
					m.open(x, y, z);
				}
			});
			m.flight(0, 0, side * (DRUM + DRUM_HEIGHT), side < 0 ? Direction.SOUTH : Direction.NORTH, 3, DRUM_HEIGHT);
		}
		m.portal(0, DRUM_HEIGHT, 0);
		lastStand(m);
	}

	/** The last of the builders held the room under the portal. */
	private static void lastStand(ArenaModel m) {
		for (int side : new int[] {-1, 1}) {
			Direction out = side < 0 ? Direction.WEST : Direction.EAST;
			// A table each, one of them for the wounded.
			int z = side * 7;
			m.prop(-1, 0, z, StrongholdProps.upsideDown(StrongholdProps.stair(Blocks.SPRUCE_STAIRS, Direction.WEST)));
			m.prop(0, 0, z, StrongholdProps.topSlab(Blocks.SPRUCE_SLAB));
			m.prop(1, 0, z, StrongholdProps.upsideDown(StrongholdProps.stair(Blocks.SPRUCE_STAIRS, Direction.EAST)));
			m.prop(side, 1, z, StrongholdProps.candles(2, false));
			m.prop(-side, 1, z, side < 0 ? Blocks.CARPET.red() : Blocks.CARPET.gray());
			m.prop(side * 4, 0, side * 6, Blocks.BONE_BLOCK);
			m.prop(side * 4, 1, side * 6, side < 0 ? Blocks.SKELETON_SKULL.defaultBlockState() : StrongholdProps.candles(3, true));
			m.prop(side * -4, 0, side * 6, side < 0 ? Blocks.BARREL : Blocks.FLETCHING_TABLE);
			m.prop(side * 5, 0, side * -5, StrongholdProps.facing(Blocks.GRINDSTONE, out));
		}
		m.chest(5, 0, 5, Direction.WEST, Kind.PORTAL_ROOM);
	}

	/** Pairs of piers round the yard, some still joined by an arch. They're the only cover there. */
	private static void colonnade(ArenaModel m) {
		for (int corner = 0; corner < 4; corner++) {
			boolean whole = corner % 2 == 1;
			Vec3 from = round(corner * 90 + 30, 23), to = round(corner * 90 + 60, 23);
			pier(m, from, whole ? 8 : 5);
			pier(m, to, whole ? 8 : 3);
			if (whole) {
				Vec3 way = to.subtract(from);
				ArenaModel.box(-24, 4, -24, 24, 9, 24, (x, y, z) -> {
					Vec3 at = new Vec3(x, 0, z).subtract(from);
					double along = at.dot(way) / way.lengthSqr();
					boolean under = y < 4 + 3.6 * Math.sqrt(Math.max(0, 1 - Math.pow(along * 2 - 1, 2)));
					if (along > 0 && along < 1 && at.distanceTo(way.scale(along)) < 1.1 && !under) {
						m.build(x, y, z, y == 9 ? Part.BAND : Part.RIB);
					}
				});
			}
		}
	}

	private static Vec3 round(double degrees, double out) {
		double angle = Math.toRadians(degrees);
		return new Vec3(Math.round(Math.cos(angle) * out), 0, Math.round(Math.sin(angle) * out));
	}

	private static void pier(ArenaModel m, Vec3 at, int height) {
		ArenaModel.box(-2, 0, -2, 2, height, 2, (x, y, z) -> {
			boolean wide = y == 0 || height > 6 && y >= height;
			if (Math.abs(x) + Math.abs(z) <= (wide ? 3 : 2) && (y < height || height > 6)) {
				m.build((int) at.x + x, y, (int) at.z + z, wide ? Part.BAND : Part.PIER);
			}
		});
	}

	/**
	 * Round, with steps up the inside of its wall. The ledge round the top is high enough to hide the yard from whoever stands
	 * there, but not the portal.
	 */
	private static void tower(ArenaModel m, Tower tower) {
		Direction front = tower.front, side = front.getClockWise();
		ArenaModel.box(-6, ArenaModel.LAVA - 6, -6, 6, TOWER_TOP + 1, 6, (x, y, z) -> {
			double out = Math.hypot(x, z);
			int ahead = x * front.getStepX() + z * front.getStepZ();
			boolean inside = Math.max(Math.abs(x), Math.abs(z)) <= 2;
			boolean ledge = out > 3.9 && out <= 4.95;
			int px = tower.x + x, pz = tower.z + z;
			if (y >= 0 && y < TOWER_TOP - 1 && inside) {
				m.open(px, y, pz);
			} else if (y == TOWER_TOP - 1 && out <= 4.95) {
				m.build(px, y, pz, ledge ? Part.BAND : Part.FLOOR);
			} else if (y == TOWER_TOP && ledge || y == TOWER_TOP + 1 && ledge && ahead < 0 && rib(x, z, 8, 2.2, 0)) {
				m.build(px, y, pz, Part.WALL);
			} else if (y == TOWER_TOP - 2 && ledge || y < TOWER_TOP - 1 && out <= 4.6 + Math.max(0, -y - 9) * 0.4) {
				m.build(px, y, pz, y == -1 && inside ? Part.FLOOR : y == TOWER_TOP - 2 || y == 0 ? Part.BAND : rib(x, z, 8, 1.8, 0) ? Part.PIER : Part.WALL);
			}
		});
		BlockPos foot = new BlockPos(tower.x, 0, tower.z);
		for (int out = 3; out <= 5; out++) {
			BlockPos door = foot.relative(front, out);
			m.open(door.getX(), 0, door.getZ(), door.getX(), 2, door.getZ());
		}
		// Once round, starting beside the door and ending over it. The corners are flat.
		int rise = 0;
		Direction wall = front, way = side;
		for (int along = 1; rise < TOWER_TOP; along++) {
			BlockPos at = foot.relative(wall, 2).relative(way, along);
			boolean corner = along == 2;
			if (!corner) {
				rise++;
			}
			for (int y = Math.max(rise > 4 ? rise - 3 : 0, 0); y < rise - 1; y++) {
				m.build(at.getX(), y, at.getZ(), Part.WALL);
			}
			m.open(at.getX(), rise, at.getZ(), at.getX(), Math.max(rise, Math.min(rise + 2, TOWER_TOP - 1)), at.getZ());
			if (corner) {
				m.build(at.getX(), rise - 1, at.getZ(), Part.FLOOR);
				wall = way;
				way = way.getClockWise();
				along = -2;
			} else {
				m.stair(at.getX(), rise - 1, at.getZ(), way, Part.FLOOR);
			}
		}
		BlockPos back = foot.relative(front, -1);
		m.chest(back.getX(), 0, back.getZ(), front, tower.x < 0 ? Kind.BARRACKS : Kind.ARMOURY);
		if (tower.broken) {
			m.snap(tower.x, tower.z, 6, 5, Math.signum(tower.x) * -0.5, Math.signum(tower.z) * 0.3);
		}
	}

	/** Whether this is on one of {@code count} ribs round the middle, each {@code wide} blocks wide. {@code turn} is a part of the way to the next. */
	static boolean rib(int x, int z, int count, double wide, double turn) {
		double at = Math.atan2(z, x) / (Math.PI * 2) * count + count + turn;
		return Math.abs(at + 0.5 - Math.floor(at + 0.5) - 0.5) * Math.PI * 2 * Math.hypot(x, z) / count < wide / 2;
	}
}
