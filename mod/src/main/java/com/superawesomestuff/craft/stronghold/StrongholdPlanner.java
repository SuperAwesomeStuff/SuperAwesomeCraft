package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.StrongholdLayout.Barrier;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Passage;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Room;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Spread;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Stair;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Style;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Wing;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/**
 * Plans the inside: floors on a grid of five-block cells, the same five blocks as the bays in {@link StrongholdShell}.
 * Each floor grows room by room. A new room goes a few cells from a door of one that's already there, so hallways stay short
 * however far the fort sprawls. A few extra ones make loops (docs/research/sprawling-layouts.md). {@link StrongholdHeights}
 * then moves things up and down a little, so that no floor is flat.
 *
 * <p>The stairs lead to the face, and the last stand is the only way to the portal.
 */
final class StrongholdPlanner {
	private static final int CELL = 5;
	/** From one floor to the next, before {@link StrongholdHeights} moves them. */
	static final int LEVEL = 16;
	/** Cells that a flight of stairs takes up. */
	static final int STAIR_CELLS = 4;
	/** Structures can't reach further than 8 chunks from their start. */
	private static final int EDGE = 21;
	/** Cells in a row before a passage would rather turn. */
	private static final int LONG = 4;
	private static final int ANY_COST = 1000;
	/** How many of each hallway that needs a long stretch a fort may have. */
	private static final int MOST_LONG = 2;

	record Cell(int x, int z, int level) {
		Cell step(Direction direction, int cells) {
			return new Cell(x + direction.getStepX() * cells, z + direction.getStepZ() * cells, level);
		}

		Cell down() {
			return new Cell(x, z, level + 1);
		}
	}

	/** A room that has a place but doesn't know all its doors yet. */
	static final class Site {
		final Kind kind;
		final Cell at;
		Direction inward;
		final Set<Direction> doors = EnumSet.noneOf(Direction.class);
		/** The upper floor of a room that {@link Kind#spans spans} two. It has doors of its own. */
		final Site top;

		Site(Kind kind, Cell at, Direction inward) {
			this(kind, at, inward, kind.spans() ? new Site(kind, new Cell(at.x, at.z, at.level - 1), inward, null) : null);
		}

		private Site(Kind kind, Cell at, Direction inward, Site top) {
			this.kind = kind;
			this.at = at;
			this.inward = inward;
			this.top = top;
		}

		/** Cells from the middle to the edge on one side. The last three blocks are left free, for the doorway. */
		int cells(Direction side) {
			return ((side.getAxis() == inward.getAxis() ? kind.length() : kind.width()) + 2) / CELL;
		}

		Cell doorstep(Direction side) {
			return at.step(side, cells(side) + 1);
		}

		/** The sides that may have a door to the rest of the fort. The planner adds the fixed ones itself. */
		Set<Direction> sides() {
			return switch (kind) {
				case ENTRANCE, PORTAL_ROOM -> EnumSet.noneOf(Direction.class);
				case WARNING_HALL -> EnumSet.of(inward);
				case LAST_STAND -> without(inward);
				case TREASURY, KITCHEN, ARMOURY -> EnumSet.of(inward.getOpposite(), inward.getClockWise(), inward.getCounterClockWise());
				// The way up is in front of these.
				case GALLERY_HALL -> top == null ? without(inward.getCounterClockWise()) : without(null);
				case FALLEN_HALL -> top == null ? without(null) : without(inward);
				default -> without(null);
			};
		}

		private static Set<Direction> without(Direction blocked) {
			Set<Direction> sides = EnumSet.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
			sides.remove(blocked);
			return sides;
		}

		/** Tall rooms take up the floors above as well. */
		int floors() {
			return kind.floors();
		}

		int away(Site other) {
			return Math.abs(at.x - other.at.x) + Math.abs(at.z - other.at.z);
		}
	}

	private static final int ATTEMPTS = 400;

	private final BlockPos origin;
	private final RandomSource random;
	private final List<Site> sites = new ArrayList<>();
	/** Cells no passage may use: rooms and stairs. */
	private final Set<Cell> blocked = new HashSet<>();
	private final Map<Cell, Set<Direction>> passages = new LinkedHashMap<>();
	private final Map<Cell, Direction> stairs = new LinkedHashMap<>();
	/** What you can walk between: sites and passage cells. */
	private final Map<Object, Set<Object>> links = new LinkedHashMap<>();
	private Map<Cell, Barrier> barriers = Map.of();
	private StrongholdHeights heights;

	private StrongholdPlanner(BlockPos origin, RandomSource random) {
		this.origin = origin;
		this.random = random;
	}

	/** Tries again from scratch when something doesn't fit. */
	static StrongholdPlanner plan(BlockPos origin, RandomSource random) {
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			StrongholdPlanner planner = new StrongholdPlanner(origin, random);
			if (planner.build()) {
				return planner;
			}
		}
		throw new IllegalStateException("No layout fits");
	}

	private boolean build() {
		Direction in = randomSide(), last = randomSide();
		Site entrance = new Site(Kind.ENTRANCE, new Cell(0, 0, 0), in);
		Site warning = new Site(Kind.WARNING_HALL, new Cell(0, 0, 0).step(in, 7), in);
		if (!place(entrance, 0) || !place(warning, 0) || !connect(entrance, EnumSet.of(in), warning, EnumSet.of(in.getOpposite()), ANY_COST)) {
			return false;
		}
		seal();
		int bottom = Wing.values().length - 1;
		Cell heart = new Cell(random.nextInt(9) - 4, random.nextInt(9) - 4, bottom).step(last, 4);
		if (!portal(heart, last) || !furnish()) {
			return false;
		}
		for (int level = 0; level <= bottom; level++) {
			loops(level);
		}
		faceTheDoor();
		List<Object> route = route(entrance, sites.stream().filter(s -> s.kind == Kind.PORTAL_ROOM).findFirst().orElseThrow());
		if (route.isEmpty()) {
			return false;
		}
		barriers = barriers(route);
		if (barriers.size() < 4) {
			return false;
		}
		heights = new StrongholdHeights(this::isFlat, links, entrance, random);
		return true;
	}

	/** Two of the three ways down go through a room as tall as both floors. Every way down also has ordinary stairs, or none of its own. */
	private boolean furnish() {
		List<Kind> tall = pick(2, Kind.STAIRWELL, Kind.GALLERY_HALL, Kind.FALLEN_HALL);
		if (!growAll(0, List.of(Kind.MUSTER_HALL, Kind.GUARD_HALL, Kind.ARMOURY), pick(3, Kind.BARRACKS, Kind.TREASURY, Kind.STOREROOM, Kind.GUARD_HALL))) {
			return false;
		}
		// The first room on a floor hangs off the floor above.
		if (!grow(tall.contains(Kind.STAIRWELL) ? Kind.STAIRWELL : Kind.SHRINE, 1, 0)
			|| !growAll(1, List.of(Kind.MESS_HALL, Kind.KITCHEN, Kind.BARRACKS), pick(4, Kind.LIBRARY, Kind.SHRINE, Kind.BARRACKS, Kind.BARRACKS, Kind.STOREROOM))) {
			return false;
		}
		if (!grow(tall.contains(Kind.GALLERY_HALL) ? Kind.GALLERY_HALL : Kind.CRYPT, 2, 1)
			|| !growAll(2, List.of(Kind.CELLS, Kind.FORGE), pick(4, Kind.CRYPT, Kind.LABORATORY, Kind.CISTERN, Kind.STOREROOM, Kind.TREASURY))) {
			return false;
		}
		// The lowest floor grows from the last stand instead, and has to find its way up.
		if (!growAll(3, List.of(Kind.CHASM, Kind.FUNGUS_GARDEN, Kind.CRYPT), pick(1, Kind.TREASURY, Kind.LABORATORY))) {
			return false;
		}
		boolean fallen = tall.contains(Kind.FALLEN_HALL);
		if (fallen && (!grow(Kind.FALLEN_HALL, 3, 3) || !joinUp(sites.getLast().top))) {
			return false;
		}
		flight(0);
		flight(1);
		return flight(2) || fallen;
	}

	private Direction randomSide() {
		return Direction.from2DDataValue(random.nextInt(4));
	}

	/** The portal, with the last stand in front of its only door. */
	private boolean portal(Cell at, Direction inward) {
		Site portal = new Site(Kind.PORTAL_ROOM, at, inward);
		Site stand = new Site(Kind.LAST_STAND, at, inward);
		stand = new Site(Kind.LAST_STAND, at.step(inward, -portal.cells(inward) - stand.cells(inward) - 2), inward);
		if (!place(stand, 0) || !place(portal, 0) || !connect(stand, EnumSet.of(inward), portal, EnumSet.of(inward.getOpposite()), ANY_COST)) {
			return false;
		}
		seal();
		return true;
	}

	/** Stops later passages joining the ones made so far. They'd be a way round something nobody should miss. */
	private void seal() {
		blocked.addAll(passages.keySet());
	}

	private List<Kind> pick(int count, Kind... from) {
		List<Kind> kinds = new ArrayList<>(List.of(from));
		while (kinds.size() > count) {
			kinds.remove(random.nextInt(kinds.size()));
		}
		return kinds;
	}

	// ---- Rooms

	/** Puts a room in the plan if there's space for it, with {@code margin} cells to spare all round. */
	private boolean place(Site site, int margin) {
		boolean fits = footprint(site, 0).stream().noneMatch(c -> !free(c) || passages.containsKey(c))
			&& footprint(site, margin).stream().noneMatch(blocked::contains);
		if (fits) {
			sites.add(site);
			blocked.addAll(footprint(site, 0));
			if (site.top != null) {
				link(site, site.top);
			}
		}
		return fits;
	}

	private List<Cell> footprint(Site site, int margin) {
		List<Cell> cells = new ArrayList<>();
		int x = site.cells(Direction.EAST) + margin, z = site.cells(Direction.SOUTH) + margin;
		for (int dx = -x; dx <= x; dx++) {
			for (int dz = -z; dz <= z; dz++) {
				for (int up = 0; up < site.floors(); up++) {
					cells.add(new Cell(site.at.x + dx, site.at.z + dz, site.at.level - up));
				}
			}
		}
		return cells;
	}

	private boolean growAll(int level, List<Kind> always, List<Kind> extra) {
		return Stream.concat(always.stream(), extra.stream()).allMatch(kind -> grow(kind, level, level));
	}

	/**
	 * Adds a room to {@code level}, by a door of a room on {@code from}: the same floor, or the one above. The kitchen goes by
	 * the mess hall.
	 */
	private boolean grow(Kind kind, int level, int from) {
		List<Site> hosts = on(from).stream().filter(s -> kind != Kind.KITCHEN || s.kind == Kind.MESS_HALL).toList();
		for (int attempt = 0; attempt < 150; attempt++) {
			Site host = hosts.get(random.nextInt(hosts.size()));
			Set<Direction> sides = sidesOf(host);
			sides.removeAll(host.doors);
			// Three doors are plenty, and they spread the fort out.
			if (sides.isEmpty() || host.doors.size() >= 3) {
				continue;
			}
			Direction out = List.copyOf(sides).get(random.nextInt(sides.size())), inward = randomSide();
			boolean stairs = level > from && !kind.spans();
			int gap = stairs ? STAIR_CELLS + 2 + random.nextInt(2) : 1 + random.nextInt(4);
			int shift = stairs || gap < 3 ? 0 : random.nextInt(5) - 2;
			Cell door = host.doorstep(out);
			int half = new Site(kind, door, inward).cells(out);
			Cell at = door.step(out, gap + half).step(out.getClockWise(), shift);
			Site site = new Site(kind, new Cell(at.x, at.z, level), inward);
			Site entry = level > from && kind.spans() ? site.top : site;
			if (!entry.sides().contains(out.getOpposite()) || !place(site, 1)) {
				continue;
			}
			if (connect(host, EnumSet.of(out), entry, EnumSet.of(out.getOpposite()), 16)) {
				return true;
			}
			sites.removeLast();
			footprint(site, 0).forEach(blocked::remove);
			if (site.top != null) {
				links.remove(site);
				links.remove(site.top);
			}
		}
		return false;
	}

	/** Turns rooms round so that you come in at the back, and see what the room is about at the front. */
	private void faceTheDoor() {
		for (Site site : sites) {
			if (site.kind != Kind.WARNING_HALL && site.top == null && site.sides().contains(site.inward) && site.doors.contains(site.inward) && !site.doors.contains(site.inward.getOpposite())) {
				site.inward = site.inward.getOpposite();
			}
		}
	}

	// ---- Passages

	/** Everything with doors on a floor that a passage can join. */
	private List<Site> on(int level) {
		return sites.stream().flatMap(s -> s.top == null ? Stream.of(s) : Stream.of(s, s.top)).filter(s -> s.at.level == level && !sidesOf(s).isEmpty()).toList();
	}

	/** Adds the shortcuts that save the longest walks. */
	private void loops(int level) {
		List<Site> rooms = on(level);
		for (int loop = 0; loop < 4; loop++) {
			Site[] best = null;
			double bestScore = 1.5;
			for (Site a : rooms) {
				Map<Object, Integer> walk = distances(a);
				for (Site b : rooms) {
					// A passage is only worth digging if the way round is much longer than the way across.
					double score = a == b || a.away(b) > 16 ? 0 : walk.getOrDefault(b, 0) / (double) Math.max(6, a.away(b));
					if (score > bestScore) {
						best = new Site[] {a, b};
						bestScore = score;
					}
				}
			}
			if (best == null) {
				return;
			}
			connect(best[0], unused(best[0]), best[1], unused(best[1]), 20);
		}
	}

	/** Joins the upper doors of a tall room to the nearest rooms on that floor. */
	private boolean joinUp(Site top) {
		return on(top.at.level).stream().filter(s -> s != top).sorted(Comparator.comparingInt(top::away)).limit(4)
			.anyMatch(s -> connect(s, sidesOf(s), top, sidesOf(top), 22));
	}

	/** Stairs from one floor to the next, wherever two rooms are close enough. */
	private boolean flight(int level) {
		record Pair(Site above, Site below) {
		}
		return on(level).stream().flatMap(a -> on(level + 1).stream().filter(b -> b.top != a).map(b -> new Pair(a, b)))
			.sorted(Comparator.comparingInt(pair -> Math.abs(pair.above.away(pair.below) - 11))).limit(8)
			.anyMatch(pair -> connect(pair.above, sidesOf(pair.above), pair.below, sidesOf(pair.below), 22));
	}

	/** The sides that lead somewhere a passage can go. A door into a sealed passage doesn't. */
	private Set<Direction> sidesOf(Site site) {
		Set<Direction> sides = EnumSet.copyOf(site.sides());
		sides.removeIf(side -> !free(site.doorstep(side)));
		return sides;
	}

	private Set<Direction> unused(Site site) {
		Set<Direction> sides = sidesOf(site);
		sides.removeAll(site.doors);
		return sides.isEmpty() ? sidesOf(site) : sides;
	}

	/** One spot on the way, and how it was reached. */
	private record Step(Cell cell, Direction heading, int run, double cost, double guess, Step before) {
	}

	/**
	 * Finds the cheapest passage between two rooms and digs it, unless even that costs more than {@code most}. A cell costs about
	 * 1. It likes straight lines, but not long ones, and existing passages and doors, and keeps away from passages it doesn't
	 * join. Rooms on different floors get one flight of stairs for each floor between them.
	 */
	private boolean connect(Site from, Set<Direction> fromSides, Site to, Set<Direction> toSides, double most) {
		PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingDouble(Step::guess));
		Map<Cell, Map<Direction, Double>> seen = new HashMap<>();
		for (Direction side : fromSides) {
			Cell cell = from.doorstep(side);
			if (free(cell)) {
				open.add(new Step(cell, side, 1, from.doors.contains(side) ? 0 : 3, 0, null));
			}
		}
		while (!open.isEmpty()) {
			Step step = open.poll();
			if (step.cost > most) {
				return false;
			}
			if (seen.computeIfAbsent(step.cell, c -> new HashMap<>()).getOrDefault(step.heading, Double.MAX_VALUE) <= step.cost) {
				continue;
			}
			seen.get(step.cell).put(step.heading, step.cost);
			for (Direction side : toSides) {
				if (to.doorstep(side).equals(step.cell)) {
					if (crossesItself(step)) {
						return false;
					}
					dig(from, step, to, side);
					return true;
				}
			}
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				if (direction == step.heading.getOpposite()) {
					continue;
				}
				Cell next = step.cell.step(direction, 1);
				if (free(next)) {
					double cost = passages.containsKey(next) ? 0.5 : 1;
					if (!passages.containsKey(next)) {
						for (Direction beside : Direction.Plane.HORIZONTAL) {
							cost += passages.containsKey(next.step(beside, 1)) && !next.step(beside, 1).equals(step.cell) ? 4 : 0;
						}
					}
					boolean straight = direction == step.heading;
					int run = straight ? step.run + 1 : 1;
					add(open, step, next, direction, run, cost + (straight ? 0 : 1.2) + (run > LONG ? 3 : 0), to);
				}
			}
			if (step.cell.level < to.at.level && stairFits(step.cell, step.heading)) {
				add(open, step, step.cell.step(step.heading, STAIR_CELLS + 1).down(), step.heading, 1, 5, to);
			}
		}
		return false;
	}

	private static void add(PriorityQueue<Step> open, Step before, Cell cell, Direction heading, int run, double cost, Site to) {
		double total = before.cost + cost;
		double left = (Math.abs(cell.x - to.at.x) + Math.abs(cell.z - to.at.z)) * 0.5;
		open.add(new Step(cell, heading, run, total, total + left, before));
	}

	private boolean free(Cell cell) {
		return Math.abs(cell.x) <= EDGE && Math.abs(cell.z) <= EDGE && !blocked.contains(cell);
	}

	private boolean stairFits(Cell cell, Direction down) {
		if (stairs.containsKey(cell) || !free(cell.step(down, STAIR_CELLS + 1).down())) {
			return false;
		}
		for (int i = 1; i <= STAIR_CELLS; i++) {
			Cell body = cell.step(down, i);
			if (!free(body) || !free(body.down()) || passages.containsKey(body) || passages.containsKey(body.down())) {
				return false;
			}
		}
		return true;
	}

	/** Whether a new passage runs through its own stairs. */
	private static boolean crossesItself(Step end) {
		Set<Cell> walked = new HashSet<>();
		Set<Cell> steps = new HashSet<>();
		for (Step step = end; step != null; step = step.before) {
			walked.add(step.cell);
			if (step.before != null && step.before.cell.level != step.cell.level) {
				for (int i = 1; i <= STAIR_CELLS; i++) {
					Cell body = step.before.cell.step(step.heading, i);
					if (!steps.add(body) || !steps.add(body.down())) {
						return true;
					}
				}
			}
		}
		return walked.stream().anyMatch(steps::contains);
	}

	private void open(Cell cell, Direction side) {
		passages.computeIfAbsent(cell, c -> EnumSet.noneOf(Direction.class)).add(side);
	}

	private void dig(Site from, Step end, Site to, Direction toSide) {
		open(end.cell, toSide.getOpposite());
		to.doors.add(toSide);
		link(end.cell, to);
		Step step = end;
		for (; step.before != null; step = step.before) {
			Cell cell = step.cell, before = step.before.cell;
			open(cell, step.heading.getOpposite());
			open(before, step.heading);
			link(cell, before);
			if (cell.level != before.level) {
				stairs.put(before, step.heading);
				for (int i = 1; i <= STAIR_CELLS; i++) {
					blocked.add(before.step(step.heading, i));
					blocked.add(before.step(step.heading, i).down());
				}
			}
		}
		// The first step heads straight out of the door it came from.
		open(step.cell, step.heading.getOpposite());
		from.doors.add(step.heading);
		link(step.cell, from);
	}

	private void link(Object a, Object b) {
		links.computeIfAbsent(a, k -> new LinkedHashSet<>()).add(b);
		links.computeIfAbsent(b, k -> new LinkedHashSet<>()).add(a);
	}

	// ---- The way to the portal

	private Map<Object, Integer> distances(Object from) {
		Map<Object, Integer> distances = new HashMap<>(Map.of(from, 0));
		ArrayDeque<Object> queue = new ArrayDeque<>(List.of(from));
		while (!queue.isEmpty()) {
			Object at = queue.poll();
			for (Object next : links.getOrDefault(at, Set.of())) {
				if (distances.putIfAbsent(next, distances.get(at) + 1) == null) {
					queue.add(next);
				}
			}
		}
		return distances;
	}

	/** The shortest walk, or nothing if there isn't one or if any room can't be reached. */
	private List<Object> route(Site from, Site to) {
		Map<Object, Integer> left = distances(to);
		if (!left.keySet().containsAll(sites)) {
			return List.of();
		}
		List<Object> route = new ArrayList<>(List.of(from));
		while (route.getLast() != to) {
			route.add(links.get(route.getLast()).stream().min(Comparator.comparingInt(left::get)).orElseThrow());
		}
		return route;
	}

	/** Five barriers, spread along the shortest walk. A longer way round misses some of them. */
	private Map<Cell, Barrier> barriers(List<Object> route) {
		List<Cell> straight = new ArrayList<>();
		for (Object at : route) {
			if (at instanceof Cell cell && !isFlat(cell)) {
				straight.add(cell);
			}
		}
		Map<Cell, Barrier> barriers = new HashMap<>();
		for (int i = 0; i < 5 && !straight.isEmpty(); i++) {
			Cell cell = straight.get(i * (straight.size() - 1) / 4);
			float close = spread().at(position(cell));
			barriers.putIfAbsent(cell, close < 0.3F ? Barrier.GATE : close < 0.62F ? Barrier.WALL : Barrier.HEAP);
		}
		return barriers;
	}

	private static boolean isStraight(Collection<Direction> open) {
		return open.size() == 2 && open.stream().map(Direction::getAxis).distinct().count() == 1;
	}

	/** Whether something has to be level: rooms, corners, crossings, barriers and both ends of a flight of stairs. */
	private boolean isFlat(Object at) {
		return !(at instanceof Cell cell) || !isStraight(passages.get(cell)) || barriers.containsKey(cell) || links.get(cell).stream()
			.anyMatch(next -> next instanceof Cell other && other.level != cell.level);
	}

	// ---- The result

	private BlockPos position(Cell cell) {
		return origin.offset(cell.x * CELL, -cell.level * LEVEL, cell.z * CELL);
	}

	private Wing wing(Cell cell) {
		return Wing.at(cell.level);
	}

	List<Room> rooms() {
		return sites.stream().map(s -> new Room(s.kind, position(s.at).above(heights.of(s)), s.inward, s.doors, s.top == null ? Set.of() : s.top.doors, wing(s.at))).toList();
	}

	List<Passage> passages() {
		List<Passage> out = new ArrayList<>();
		passages.forEach((cell, open) -> {
			if (isFlat(cell)) {
				out.add(new Passage(position(cell).above(heights.of(cell)), open, tight(cell), barriers.getOrDefault(cell, Barrier.NONE), wing(cell), Style.ARCHES,
					open.iterator().next(), 0, 0, 0));
			}
		});
		Map<Wing, Map<Style, Integer>> floors = new EnumMap<>(Wing.class);
		for (StrongholdHeights.Stretch stretch : heights.stretches()) {
			List<Cell> cells = stretch.between();
			int level = cells.getFirst().level;
			List<Style> styles = Wing.at(level).styles();
			Map<Style, Integer> made = floors.computeIfAbsent(Wing.at(level), wing -> new EnumMap<>(Style.class));
			int height = heights.of(stretch.from());
			int[] climbs = stretch.climbs(heights.of(stretch.to()) - height);
			boolean isLong = Arrays.stream(climbs).filter(climb -> climb == 0).count() >= 2;
			// Whatever this floor has least of so far, but twice as many plain ones. The ones that need a long stretch go first when there is one.
			Style style = styles.stream().filter(s -> !s.needsLength() || isLong && made.getOrDefault(s, 0) < MOST_LONG)
				.min(Comparator.comparingInt((Style s) -> made.getOrDefault(s, 0) * (s == Style.ARCHES ? 1 : 2) - (s.needsLength() ? 1 : 0))).orElseThrow();
			made.merge(style, 1, Integer::sum);
			for (int i = 0; i < climbs.length; i++) {
				Cell cell = cells.get(i);
				out.add(new Passage(position(cell).above(height), passages.get(cell), tight(cell), Barrier.NONE, wing(cell), style, ahead(stretch), climbs[i], i, climbs.length));
				height += climbs[i];
			}
		}
		return out;
	}

	private static Direction ahead(StrongholdHeights.Stretch stretch) {
		Cell first = stretch.between().getFirst();
		Object to = stretch.between().size() > 1 ? stretch.between().get(1) : stretch.to();
		if (to instanceof Cell next) {
			return towards(first, next);
		}
		// A door is on the far side of its doorstep.
		if (stretch.from() instanceof Cell before) {
			return towards(before, first);
		}
		Site room = (Site) to;
		return room.doors.stream().filter(side -> room.doorstep(side).equals(first)).findFirst().orElseThrow().getOpposite();
	}

	private static Direction towards(Cell from, Cell to) {
		return Direction.Plane.HORIZONTAL.stream().filter(d -> from.step(d, 1).equals(to)).findFirst().orElseThrow();
	}

	private Set<Direction> tight(Cell cell) {
		Set<Direction> tight = EnumSet.noneOf(Direction.class);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (!passages.get(cell).contains(side) && passages.containsKey(cell.step(side, 1))) {
				tight.add(side);
			}
		}
		return tight;
	}

	List<Stair> stairs() {
		List<Stair> out = new ArrayList<>();
		stairs.forEach((cell, down) -> {
			int from = heights.of(cell), to = heights.of(cell.step(down, STAIR_CELLS + 1).down());
			out.add(new Stair(position(cell).above(from).relative(down, CELL / 2 + 1), down, LEVEL + from - to, wing(cell)));
		});
		return out;
	}

	Spread spread() {
		Site portal = sites.stream().filter(s -> s.kind == Kind.PORTAL_ROOM).findFirst().orElseThrow();
		BlockPos source = position(portal.at);
		return new Spread(source, (float) Math.hypot(Math.hypot(origin.getX() - source.getX(), origin.getZ() - source.getZ()), (origin.getY() - source.getY()) * 2.5));
	}
}
