package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.StrongholdPlanner.Cell;
import com.superawesomestuff.craft.stronghold.StrongholdPlanner.Site;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.util.RandomSource;

/**
 * Moves the rooms and corners of a plan up or down by a block or two, so that hallways have a few steps in them. Whatever sits
 * right next to each other moves together, and the straight stretches between make up the difference.
 */
final class StrongholdHeights {
	/** The most a room moves, either way. A floor of the fort has just enough room for it. */
	private static final int MOST = 2;
	/** Steps in one cell of passage. The rest of it is level, so that it meets what's next to it. */
	private static final int CLIMB = 3;
	/** What one flight of stairs can go down. */
	private static final int SHORTEST_FLIGHT = 12, LONGEST_FLIGHT = StrongholdShell.STAIR_LENGTH - 2;

	/** Straight passage from one level thing to the next. */
	record Stretch(Object from, List<Cell> between, Object to) {
		/** Puts all the steps at the start, so that the rest is one level piece. */
		int[] climbs(int total) {
			int[] climbs = new int[between.size()];
			int left = total;
			for (int i = 0; i < climbs.length; i++) {
				climbs[i] = Math.clamp(left, -CLIMB, CLIMB);
				left -= climbs[i];
			}
			return climbs;
		}
	}

	/** How much higher {@code b} may be than {@code a}. */
	private record Limit(int a, int b, int least, int most) {
	}

	private final Map<Object, Integer> groups = new HashMap<>();
	private final List<Stretch> stretches = new ArrayList<>();
	private final int[] heights;

	StrongholdHeights(Predicate<Object> isFlat, Map<Object, Set<Object>> links, Object fixed, RandomSource random) {
		List<Object> flat = links.keySet().stream().filter(isFlat).toList();
		int count = 0;
		for (Object start : flat) {
			if (groups.putIfAbsent(start, count) != null) {
				continue;
			}
			ArrayDeque<Object> queue = new ArrayDeque<>(List.of(start));
			while (!queue.isEmpty()) {
				Object at = queue.poll();
				for (Object next : links.get(at)) {
					if (isFlat.test(next) && !isFlight(at, next) && groups.putIfAbsent(next, count) == null) {
						queue.add(next);
					}
				}
			}
			count++;
		}
		List<Limit> limits = new ArrayList<>();
		for (Object from : flat) {
			for (Object next : links.get(from)) {
				if (isFlight(from, next)) {
					if (((Cell) from).level() < ((Cell) next).level()) {
						limits.add(new Limit(groups.get(from), groups.get(next), StrongholdPlanner.LEVEL - LONGEST_FLIGHT, StrongholdPlanner.LEVEL - SHORTEST_FLIGHT));
					}
				} else if (!isFlat.test(next)) {
					follow(isFlat, links, from, (Cell) next);
				}
			}
		}
		for (Stretch stretch : stretches) {
			int most = stretch.between.size() * CLIMB;
			limits.add(new Limit(groups.get(stretch.from), groups.get(stretch.to), -most, most));
		}
		int[] lowest = new int[count];
		Arrays.fill(lowest, -MOST);
		groups.forEach((at, group) -> {
			// Nothing may dig into the floor below.
			if (at instanceof Site site && site.kind.depth() > 0) {
				lowest[group] = 0;
			}
		});
		heights = new int[count];
		for (int i = 0; i < count * 30; i++) {
			int group = random.nextInt(count), before = heights[group];
			if (group == groups.get(fixed)) {
				continue;
			}
			heights[group] = lowest[group] + random.nextInt(MOST - lowest[group] + 1);
			if (limits.stream().anyMatch(l -> heights[l.b] - heights[l.a] < l.least || heights[l.b] - heights[l.a] > l.most)) {
				heights[group] = before;
			}
		}
	}

	private static boolean isFlight(Object a, Object b) {
		return a instanceof Cell one && b instanceof Cell other && one.level() != other.level();
	}

	/** Every stretch gets found from both ends. The first one counts. */
	private void follow(Predicate<Object> isFlat, Map<Object, Set<Object>> links, Object from, Cell first) {
		if (stretches.stream().anyMatch(s -> s.between.contains(first))) {
			return;
		}
		List<Cell> between = new ArrayList<>();
		Object before = from, at = first;
		while (!isFlat.test(at)) {
			between.add((Cell) at);
			Object came = before;
			before = at;
			at = links.get(at).stream().filter(next -> next != came && !next.equals(came)).findFirst().orElseThrow();
		}
		stretches.add(new Stretch(from, between, at));
	}

	/** How far up something level has moved. */
	int of(Object flat) {
		return heights[groups.get(flat)];
	}

	List<Stretch> stretches() {
		return stretches;
	}
}
