package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.stronghold.Ground;
import com.superawesomestuff.craft.stronghold.HexCircle;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers the arena in the Nether (docs/season-1/nether-stronghold.md). */
public class ArenaTests {
	/** Nothing here may open the Nether or be worth taking the place apart for. */
	private static final Set<Block> BANNED = Set.of(Blocks.SOUL_SOIL, Blocks.OBSIDIAN, Blocks.GOLD_BLOCK, Blocks.GLOWSTONE, Blocks.ANCIENT_DEBRIS);

	@GameTest(maxTicks = 1200)
	public void theIslandHoldsTogether(GameTestHelper helper) {
		Aside.run(helper, () -> theIslandHoldsTogetherAside(helper));
	}

	private static void theIslandHoldsTogetherAside(GameTestHelper helper) {
		for (int seed = 1; seed <= 4; seed++) {
			Map<BlockPos, BlockState> blocks = new HashMap<>();
			Map<BlockPos, Kind> chests = Island.place(seed, blocks::put);
			String where = "seed " + seed + ": ";
			helper.assertTrue(blocks.values().stream().filter(state -> state.is(Blocks.CRYING_OBSIDIAN)).count() == 30, where + "a whole portal frame");
			blocks.forEach((pos, state) -> {
				if (BANNED.contains(state.getBlock())) {
					helper.fail(where + state + " at " + pos);
				}
			});
			Set<BlockPos> walked = walk(blocks, Island.ARRIVAL);
			long yard = walked.stream().filter(pos -> pos.getY() >= 0 && pos.getY() < 3).count(), under = walked.stream().filter(pos -> pos.getY() < -5).count();
			SuperAwesomeCraft.LOGGER.info("Arena with seed {}: {} blocks of yard, {} under it, {} chests", seed, yard, under, chests.size());
			helper.assertTrue(holds(blocks, Island.ARRIVAL.below()) && free(blocks, Island.ARRIVAL), where + "a floor where you arrive");
			for (Ground.Circle circle : Island.GROUND.circles()) {
				helper.assertTrue(close(walked, circle.landing()), where + "a way to where he lands, " + circle.landing());
				int r = circle.radius();
				long spots = IntStream.range(0, 16).mapToObj(i -> circle.middle().offset((int) Math.round(Math.cos(i * Math.PI / 8) * r), 0, (int) Math.round(Math.sin(i * Math.PI / 8) * r)))
					.filter(walked::contains).count();
				helper.assertTrue(spots >= 10, where + "only " + spots + " of 16 spots round the circle at " + circle.middle() + " can be walked to");
			}
			Stream.concat(Island.GROUND.entrances().stream(), Island.GROUND.posts().stream())
				.forEach(at -> helper.assertTrue(close(walked, at), where + "a way to " + at));
			helper.assertTrue(yard > 1500 && under > 700, where + "only " + yard + " blocks of yard and " + under + " under it");
			// Every chest can be opened, and there's more to find than one kind of loot.
			chests.forEach((at, kind) -> {
				helper.assertTrue(blocks.get(at).is(Blocks.CHEST) && !blocks.get(at.above()).isSolidRender(), where + "a chest that opens at " + at);
				helper.assertTrue(BlockPos.betweenClosedStream(at.offset(-2, -2, -2), at.offset(2, 1, 2)).anyMatch(walked::contains), where + "a way to the " + kind + " chest at " + at);
			});
			helper.assertTrue(chests.size() >= 11 && Set.copyOf(chests.values()).size() >= 7, where + "chests " + chests);
			// No way off it on foot. A drop of three doesn't reach the lake.
			helper.assertTrue(walked.stream().noneMatch(pos -> Math.hypot(pos.getX(), pos.getZ()) > 46), where + "nothing leads off the island");
		}
	}

	/**
	 * His last hex covers most of the island. Wherever in the yard he dies, someone right under him who starts running a second after
	 * he casts it can still get out: round the yard, up to the portal or down to the rooms.
	 */
	@GameTest(maxTicks = 1200)
	public void hisLastHexCanBeOutrun(GameTestHelper helper) {
		Aside.run(helper, () -> hisLastHexCanBeOutrunAside(helper));
	}

	private static void hisLastHexCanBeOutrunAside(GameTestHelper helper) {
		// Sprinting on the flat, in blocks a tick.
		double sprint = 0.28, reach = sprint * (HexCircle.LAST_FUSE - 20);
		Map<BlockPos, BlockState> blocks = new HashMap<>();
		Island.place(1, blocks::put);
		List<BlockPos> yard = walk(blocks, Island.ARRIVAL).stream().filter(pos -> pos.getY() == 0 && pos.getX() % 4 == 0 && pos.getZ() % 4 == 0).toList();
		Map<BlockPos, Double> runs = new HashMap<>();
		yard.forEach(from -> runs.put(from, wayOut(blocks, from)));
		List<Double> sorted = runs.values().stream().sorted().toList();
		BlockPos worst = Collections.max(runs.entrySet(), Map.Entry.comparingByValue()).getKey();
		SuperAwesomeCraft.LOGGER.info("Way out of his last hex from {} spots: {} blocks at most, from {}, {} in the middle, and {} can be sprinted", yard.size(), runs.get(worst), worst, sorted.get(sorted.size() / 2), reach);
		helper.assertTrue(yard.size() > 80 && runs.get(worst) <= reach, "from " + worst + " it's " + runs.get(worst) + " blocks, and only " + reach + " can be run in time");
	}

	private record Step(BlockPos to, double far) {
	}

	/** How far you have to run from here to get out of a full-grown last hex with its middle here. */
	private static double wayOut(Map<BlockPos, BlockState> blocks, BlockPos from) {
		Map<BlockPos, Double> far = new HashMap<>(Map.of(from, 0.0));
		PriorityQueue<Step> next = new PriorityQueue<>(Comparator.comparingDouble(Step::far));
		next.add(new Step(from, 0));
		while (!next.isEmpty()) {
			Step step = next.poll();
			BlockPos at = step.to;
			if (step.far > far.get(at)) {
				continue;
			}
			if (!HexCircle.reaches(Vec3.atLowerCornerOf(at.subtract(from)), HexCircle.LAST_RADIUS)) {
				return step.far;
			}
			for (Direction way : Direction.Plane.HORIZONTAL) {
				step(blocks, at, way).ifPresent(to -> {
					offer(far, next, new Step(to, step.far + 1));
					// Diagonally too, where nothing is in the way on either side.
					Direction side = way.getClockWise();
					step(blocks, at, side).filter(other -> other.getY() == to.getY()).flatMap(other -> step(blocks, to, side)).ifPresent(corner -> offer(far, next, new Step(corner, step.far + 1.42)));
				});
			}
		}
		return Double.MAX_VALUE;
	}

	private static boolean close(Set<BlockPos> walked, BlockPos to) {
		return BlockPos.betweenClosedStream(to.offset(-2, -3, -2), to.offset(2, 2, 2)).anyMatch(walked::contains);
	}

	/** Everywhere you can get to on foot from here, stepping up at most one block and dropping at most three. */
	private static Set<BlockPos> walk(Map<BlockPos, BlockState> blocks, BlockPos from) {
		Set<BlockPos> seen = new HashSet<>(Set.of(from));
		Deque<BlockPos> next = new ArrayDeque<>(seen);
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			for (Direction way : Direction.Plane.HORIZONTAL) {
				step(blocks, at, way).filter(seen::add).ifPresent(next::add);
			}
		}
		return seen;
	}

	/** Where one step this way takes you. */
	private static Optional<BlockPos> step(Map<BlockPos, BlockState> blocks, BlockPos at, Direction way) {
		return IntStream.rangeClosed(-1, 3).mapToObj(down -> at.relative(way).below(down))
			.filter(to -> free(blocks, to) && free(blocks, to.above()) && (to.getY() <= at.getY() || free(blocks, at.above(2))) && holds(blocks, to.below())).findFirst();
	}

	private static void offer(Map<BlockPos, Double> far, PriorityQueue<Step> next, Step step) {
		if (step.far < far.getOrDefault(step.to, Double.MAX_VALUE)) {
			far.put(step.to, step.far);
			next.add(step);
		}
	}

	private static boolean free(Map<BlockPos, BlockState> blocks, BlockPos pos) {
		BlockState state = blocks.get(pos);
		return state != null && state.getFluidState().isEmpty() && state.getCollisionShape(EmptyBlockGetter.INSTANCE, pos).isEmpty();
	}

	private static boolean holds(Map<BlockPos, BlockState> blocks, BlockPos pos) {
		BlockState state = blocks.get(pos);
		return state != null && !state.getCollisionShape(EmptyBlockGetter.INSTANCE, pos).isEmpty();
	}
}
