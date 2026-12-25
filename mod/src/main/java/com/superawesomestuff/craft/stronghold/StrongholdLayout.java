package com.superawesomestuff.craft.stronghold;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/**
 * Where everything in one Nether Stronghold goes, before any block is placed. {@link StrongholdPlanner} makes the rooms and
 * the passages between them.
 *
 * @param entrance the ground over the stairs down
 * @param spread   how far the Nether has got
 */
public record StrongholdLayout(BlockPos entrance, List<Room> rooms, List<Passage> passages, List<Stair> stairs, List<Spike> spikes, Spread spread) {
	/** The first floor is this far under the ground at the entrance, or further if the land around it falls away. */
	private static final int FIRST_FLOOR = 34;
	/** And this far under the lowest ground within reach, so that no room sticks out of a hillside. */
	private static final int COVER = 20;
	private static final int REACH = 96, STEP = 16;

	/** One floor of the fort, from the top. Each has a look and rooms of its own. */
	public enum Wing {
		DEFENCES(Style.ARCHES, Style.LOOPHOLES, Style.BAFFLES),
		QUARTERS(Style.ARCHES, Style.GABLE, Style.VAULT),
		WORKS(Style.ARCHES, Style.DRIFT, Style.CULVERT),
		BREACH(Style.ARCHES, Style.CLEFT);

		private final List<Style> styles;

		Wing(Style... styles) {
			this.styles = List.of(styles);
		}

		/** The kinds of hallway it has. */
		public List<Style> styles() {
			return styles;
		}

		static Wing at(int level) {
			return values()[level];
		}
	}

	/** What a room is. */
	public enum Kind {
		ENTRANCE(8, 8, 6, 8, Ceiling.BEAMS),
		WARNING_HALL(8, 13, 6, 11, Ceiling.VAULT),
		LAST_STAND(8, 8, 6, 10, Ceiling.VAULT),
		PORTAL_ROOM(13, 13, 10, 19, Ceiling.CLOISTER),

		GUARD_HALL(8, 8, 5, 8, Ceiling.BEAMS),
		MUSTER_HALL(8, 13, 6, 11, Ceiling.VAULT),
		ARMOURY(8, 3, 4, 5, Ceiling.BEAMS),

		BARRACKS(3, 8, 4, 5, Ceiling.BEAMS),
		MESS_HALL(8, 13, 5, 8, Ceiling.BEAMS),
		KITCHEN(8, 3, 4, 5, Ceiling.BEAMS),
		LIBRARY(8, 8, 9, 13, Ceiling.CLOISTER),
		SHRINE(8, 8, 6, 12, Ceiling.CLOISTER),

		CELLS(8, 8, 4, 5, Ceiling.BEAMS),
		CRYPT(8, 8, 4, 7, Ceiling.VAULT),
		LABORATORY(8, 8, 5, 7, Ceiling.BEAMS),
		FORGE(8, 8, 5, 8, Ceiling.VAULT),
		CISTERN(8, 13, 5, 8, Ceiling.VAULT),
		STOREROOM(8, 8, 4, 7, Ceiling.VAULT),
		TREASURY(3, 3, 4, 6, Ceiling.CLOISTER),

		FUNGUS_GARDEN(13, 8, 6, 12, Ceiling.VAULT),
		CHASM(8, 13, 6, 11, Ceiling.VAULT),
		/** These three take up two floors, with doors on both. This one has stairs that wind up round the walls to a gallery. */
		STAIRWELL(8, 8, 6, 23, Ceiling.BEAMS),
		/** A hall with a gallery round it, one floor up. */
		GALLERY_HALL(8, 13, 6, 25, Ceiling.VAULT),
		/** The floor above fell in, and its rubble is the way up. */
		FALLEN_HALL(8, 13, 6, 25, Ceiling.VAULT);

		/** What's overhead. Beams and ribs always line up with the piers on the walls. */
		public enum Ceiling {
			/** Flat, with beams across. */
			BEAMS,
			/** A barrel vault that runs from back to front. */
			VAULT,
			/** A vault that rises from all four walls. */
			CLOISTER
		}

		private final int width, length, spring, height;
		private final Ceiling ceiling;

		/** Width and length must be 5n + 3, so that a pier lands in each corner (see {@link StrongholdShell#isPier}). */
		Kind(int width, int length, int spring, int height, Ceiling ceiling) {
			this.width = width;
			this.length = length;
			this.spring = spring;
			this.height = height;
			this.ceiling = ceiling;
		}

		/** Blocks from the middle to the piers, from side to side. */
		public int width() {
			return width;
		}

		/** Blocks from the middle to the piers, from back to front. */
		public int length() {
			return length;
		}

		/** Where the wall ends and the ceiling starts. The niches between the piers are this high. */
		public int spring() {
			return spring;
		}

		public int height() {
			return height;
		}

		/** Where the ceiling starts to close in. A room with two floors has a second row of niches first. */
		int eaves() {
			return spans() ? StrongholdPlanner.LEVEL + spring : spring;
		}

		Ceiling ceiling() {
			return ceiling;
		}

		/** Blocks dug out under the floor. */
		int depth() {
			return switch (this) {
				case CHASM -> 11;
				case CISTERN, CELLS, LIBRARY -> 1;
				default -> 0;
			};
		}

		/** Whether it has doors on the floor above as well. */
		public boolean spans() {
			return this == STAIRWELL || this == GALLERY_HALL || this == FALLEN_HALL;
		}

		/** Floors of the fort that it takes up. One floor has room for a ceiling 9 up. */
		int floors() {
			return 1 + Math.ceilDiv(Math.max(0, height - 9), StrongholdPlanner.LEVEL);
		}
	}

	/**
	 * @param center the middle of the floor, where a player's feet go
	 * @param inward from back to front. What the room is about goes at the front, and there's a door at the back
	 * @param doors  the sides with a door, always in the middle
	 * @param upper  the sides with a door one floor up. Only for rooms that {@link Kind#spans span} two floors
	 */
	public record Room(Kind kind, BlockPos center, Direction inward, Set<Direction> doors, Set<Direction> upper, Wing wing) {
		/** Blocks from the middle to the piers on one side. */
		public int reach(Direction side) {
			return side.getAxis() == inward.getAxis() ? kind.length() : kind.width();
		}
	}

	/** What the builders left in the way. */
	public enum Barrier {
		NONE,
		/** Planned: a portcullis. */
		GATE,
		/** Filled in with rough stone. */
		WALL,
		/** Thrown together while running. */
		HEAP
	}

	/** The shape of a hallway. {@link StrongholdHallways} draws them. */
	public enum Style {
		/** Two-block arches with a niche between each two. */
		ARCHES,
		/** Low and rough, held up by timber props. */
		DRIFT,
		/** High and wide, under a pitched timber roof. */
		GABLE,
		/** A round cellar vault with stone ribs. */
		VAULT,
		/** Two paths beside a channel of water. */
		CULVERT,
		/** A firing step along one side, under a row of slits. */
		LOOPHOLES,
		/** A crack in the rock, tall and crooked, with a walkway laid through it. */
		CLEFT,
		/** Half walls from both sides, so you have to weave and can't see far. */
		BAFFLES;

		/** Whether it only shows what it is over two level cells or more. */
		boolean needsLength() {
			return this == CULVERT || this == BAFFLES;
		}
	}

	/**
	 * Five blocks of passage, open towards the sides in {@code open}.
	 *
	 * @param center the middle, at the height where the passage starts
	 * @param tight  sides where another passage runs right behind the wall, so there's no room to widen it
	 * @param ahead  from the start to the end of the straight stretch it's part of
	 * @param climb  how much higher its far end is, up to 3 either way
	 * @param index  where it is in that stretch, from 0
	 * @param count  how many the stretch has. 0 for corners and crossings
	 */
	public record Passage(BlockPos center, Set<Direction> open, Set<Direction> tight, Barrier barrier, Wing wing, Style style, Direction ahead, int climb,
		int index, int count) {
	}

	/** Steps down to the next floor. {@code top} is the first block of them, on the upper floor, and {@code drop} how far down they go. */
	public record Stair(BlockPos top, Direction down, int drop, Wing wing) {
	}

	/** A straight cone on the surface, from {@code root}, which is buried, to a point at {@code tip}. {@code radius} is how thick it is at the root. */
	public record Spike(BlockPos root, BlockPos tip, float radius) {
	}

	/** Nether growth comes from the portal, and gets through rock as easily as it gets down a passage. */
	public record Spread(BlockPos source, float reach) {
		/** 1 at the portal, down to 0 at the far end. */
		public float at(BlockPos pos) {
			double away = Math.hypot(Math.hypot(pos.getX() - source.getX(), pos.getZ() - source.getZ()), (pos.getY() - source.getY()) * 2.5);
			return (float) Math.clamp(1 - away / reach, 0, 1);
		}
	}

	/** The height of the highest solid block in a column. */
	@FunctionalInterface
	public interface Ground {
		int at(int x, int z);
	}

	public static StrongholdLayout create(int x, int z, int minY, RandomSource random, Ground ground) {
		int surface = ground.at(x, z);
		int lowest = surface;
		for (int dx = -REACH; dx <= REACH; dx += STEP) {
			for (int dz = -REACH; dz <= REACH; dz += STEP) {
				lowest = Math.min(lowest, ground.at(x + dx, z + dz));
			}
		}
		int floor = Math.max(Math.min(surface - FIRST_FLOOR, lowest - COVER), minY + 16 + StrongholdPlanner.LEVEL * (Wing.values().length - 1));
		StrongholdPlanner plan = StrongholdPlanner.plan(new BlockPos(x, floor, z), random);
		return new StrongholdLayout(new BlockPos(x, surface, z), plan.rooms(), plan.passages(), plan.stairs(),
			StrongholdWarnings.create(x, z, random, ground), plan.spread());
	}
}
