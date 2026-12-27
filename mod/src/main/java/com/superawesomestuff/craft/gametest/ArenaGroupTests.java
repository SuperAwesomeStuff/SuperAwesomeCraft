package com.superawesomestuff.craft.gametest;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.stronghold.Arenas;
import com.superawesomestuff.craft.stronghold.Ground.Circle;
import com.superawesomestuff.craft.stronghold.Ground;
import com.superawesomestuff.craft.stronghold.HexCircle;
import com.superawesomestuff.craft.stronghold.HordeFight.Phase;
import com.superawesomestuff.craft.stronghold.HordeFight;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Cast;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers how the fight in the Nether changes with the number of players (docs/season-1/nether-stronghold.md). */
public class ArenaGroupTests {
	private static final Ground GROUND = new Ground(List.of(circle(14, 0), circle(-14, 0), circle(0, 14), circle(0, -14)), new BlockPos(0, 8, 0), new BlockPos(0, 8, 0),
		List.of(new BlockPos(0, 0, 20)), List.of(), at -> true);
	/** Far enough apart for a hex each, and all in his sight. */
	private static final int[][] SPOTS = {{-10, -10}, {0, -10}, {10, -10}, {-10, 0}, {10, 0}, {-10, 10}, {0, 10}, {10, 10}, {20, 5}, {-20, 5}};

	private static Circle circle(int x, int z) {
		return new Circle(new BlockPos(x, 0, z), 3, new BlockPos(x, 0, z));
	}

	/** A fight on a floor of glass, with players who don't die by themselves, and nobody but him attacking them. */
	private static final class Stage {
		private final GameTestHelper helper;
		private final ServerLevel level;
		private final BlockPos middle;
		private final HordeFight fight;
		private final List<ServerPlayer> players = new ArrayList<>();
		/** He does nothing by himself while this is on. */
		private boolean idle = true;

		Stage(GameTestHelper helper, int place, int count, int wave) {
			this.helper = helper;
			this.level = helper.getLevel();
			this.middle = ArenaFightTests.floor(this.level, place);
			this.fight = new HordeFight(this.middle, GROUND, () -> at -> at.getY() == -1 ? Blocks.GLASS : Blocks.AIR);
			for (int i = 0; i < count; i++) {
				ServerPlayer player = ArenaFightTests.player(this.level, this.at(SPOTS[i][0], SPOTS[i][1]));
				player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
				player.setHealth(1000);
				this.players.add(player);
			}
			helper.assertTrue(this.fight.skipTo(this.level, wave), "someone is there");
			helper.onEachTick(() -> {
				this.fight.tick(this.level);
				this.fight.horde().forEach(Entity::discard);
				if (this.idle && this.boss() != null) {
					this.boss().test(Cast.NONE, this.players.getFirst());
				}
			});
		}

		PiglinNecromancer boss() {
			return this.fight.boss();
		}

		Vec3 at(double x, double z) {
			return Vec3.atBottomCenterOf(this.middle).add(x, 0, z);
		}

		void put(int player, double x, double z) {
			go(this.players.get(player), this.at(x, z));
		}

		void cast(Cast cast) {
			this.idle = false;
			this.boss().test(cast, this.players.getFirst());
		}

		void kill(int player) {
			this.players.get(player).setHealth(0);
		}

		List<HexCircle> hexes() {
			return this.level.getEntitiesOfClass(HexCircle.class, new AABB(this.middle).inflate(60), hex -> hex.tickCount < 5);
		}

		/** The players who a beam goes through, one for each beam. */
		Set<Integer> aimedAt() {
			Set<Integer> hit = new HashSet<>();
			Vec3 from = this.boss().getEyePosition();
			for (Vec3 end : this.boss().beamEnds()) {
				for (int i = 0; i < this.players.size(); i++) {
					if (this.players.get(i).isAlive() && this.players.get(i).getBoundingBox().inflate(0.2).clip(from, from.add(end.subtract(from).scale(1.1))).isPresent()) {
						hit.add(i);
					}
				}
			}
			return hit;
		}

		/** Keeps these players out of his sight. They're still in the fight. */
		void hide(int... players) {
			BlockPos box = this.middle.offset(18, 0, 18);
			BlockPos.betweenClosed(box.offset(-2, 0, -2), box.offset(2, 3, 2)).forEach(pos -> {
				boolean inside = Math.abs(pos.getX() - box.getX()) < 2 && Math.abs(pos.getZ() - box.getZ()) < 2 && pos.getY() < box.getY() + 3;
				// Whatever stores something counts as part of the world, so no hex goes for it.
				this.level.setBlock(pos, (inside ? Blocks.AIR : Blocks.BARREL).defaultBlockState(), Block.UPDATE_CLIENTS);
			});
			for (int player : players) {
				this.put(player, 18, 18);
			}
		}

		/** Whether wave 2 just began, for this many players. */
		void isFor(int players, int worshippers) {
			float health = this.boss().getMaxHealth();
			this.helper.assertTrue(this.fight.phase() == Phase.SHIELDED && this.fight.wave() == 2 && health == 125 + 75 * players && this.fight.worshippers().size() == worshippers,
				"expected wave 2 for " + players + ", not " + this.fight.phase() + " in wave " + this.fight.wave() + " with " + health + " health and " + this.fight.worshippers().size() + " worshippers");
		}

		void done() {
			this.players.forEach(ArenaFightTests::leave);
			this.fight.reset(1);
			this.helper.succeed();
		}
	}

	/** Fewer than eight share the first two circles, and more fill all four. Opposite circles look the same, and he comes down in one that had some. */
	@GameTest(maxTicks = 400)
	public void worshippersFillTheCircles(GameTestHelper helper) {
		int[][] totals = {{4, 6, 8}, {6, 8, 10}, {6, 8, 10}, {8, 10, 12}, {8, 10, 12}, {10, 12, 14}, {10, 12, 14}, {12, 14, 16}, {12, 14, 16}, {14, 16, 16}};
		Stage stage = new Stage(helper, 20, 1, 1);
		HordeFight fight = stage.fight;
		for (int players = 1; players <= totals.length; players++) {
			for (int wave = 1; wave <= HordeFight.WAVES; wave++) {
				fight.actAs(players);
				fight.skipTo(stage.level, wave);
				String what = players + " players in wave " + wave + ": ";
				int all = totals[players - 1][wave - 1], stairs = all < 8 ? 0 : all / 4, sides = all / 2 - stairs;
				List<List<Vec3>> rings = new ArrayList<>();
				for (Circle circle : GROUND.circles()) {
					Vec3 at = stage.at(circle.middle().getX(), circle.middle().getZ());
					rings.add(fight.worshippers().stream().map(mob -> mob.position().subtract(stage.at(0, 0))).filter(mob -> mob.add(stage.at(0, 0)).closerThan(at, 3.1)).toList());
				}
				int[] each = rings.stream().mapToInt(List::size).toArray();
				helper.assertTrue(fight.worshippers().size() == all && Arrays.equals(each, new int[] {sides, sides, stairs, stairs}), what + Arrays.toString(each) + " of " + fight.worshippers().size());
				helper.assertTrue(rings.get(0).stream().allMatch(mob -> rings.get(1).stream().anyMatch(other -> other.closerThan(mob.multiply(-1, 1, 1), 0.1))), what + "east and west mirror each other");
				helper.assertTrue(rings.get(2).stream().allMatch(mob -> rings.get(3).stream().anyMatch(other -> other.closerThan(mob.multiply(1, 1, -1), 0.1))), what + "south and north mirror each other");
			}
		}
		fight.actAs(1);
		for (int i = 0; i < HordeFight.WAVES; i++) {
			int wave = i + 1;
			BlockPos circle = GROUND.circles().get(i).landing();
			helper.runAfterDelay(1 + i * 60, () -> {
				fight.skipTo(stage.level, wave);
				helper.assertTrue(fight.worshippers().stream().anyMatch(mob -> mob.position().closerThan(stage.at(circle.getX(), circle.getZ()), 3.1)), "worshippers where he comes down in wave " + wave);
				fight.worshippers().forEach(mob -> mob.kill(stage.level));
			});
			helper.runAfterDelay(1 + i * 60 + 40, () -> helper.assertTrue(stage.boss().position().closerThan(stage.at(circle.getX(), circle.getZ()), 2),
				"he comes down in " + circle + " in wave " + wave + ", not at " + stage.boss().position().subtract(stage.at(0, 0))));
		}
		helper.runAfterDelay(190, stage::done);
	}

	/** One hex for every two players who are alive, in any wave, and one for several who stand together. */
	@GameTest(maxTicks = 900)
	public void hexesGoByWhoIsAlive(GameTestHelper helper) {
		Stage stage = new Stage(helper, 21, 10, 1);
		Set<Vec3> hit = new HashSet<>();
		int each = Cast.HEX.windUp + 3;
		for (int i = 0; i < 10; i++) {
			int alive = 10 - i;
			helper.runAfterDelay(5 + i * 70, () -> stage.cast(Cast.HEX));
			helper.runAfterDelay(5 + i * 70 + each, () -> {
				stage.idle = true;
				List<HexCircle> hexes = stage.hexes();
				helper.assertTrue(hexes.size() == (alive + 1) / 2, hexes.size() + " hexes for " + alive + " players");
				helper.assertTrue(hexes.stream().allMatch(hex -> stage.players.stream().anyMatch(player -> player.isAlive() && player.position().closerThan(hex.position(), 1))), "each under someone");
				hexes.forEach(hex -> hit.add(hex.position()));
				stage.kill(alive - 1);
				if (alive == 1) {
					helper.assertTrue(hit.size() > 5, "it isn't always the same players, but only " + hit.size() + " got any");
					stage.done();
				}
			});
		}
	}

	@GameTest(maxTicks = 300)
	public void playersWhoStandTogetherShareAHex(GameTestHelper helper) {
		Stage stage = new Stage(helper, 22, 6, 3);
		for (int i = 0; i < 5; i++) {
			stage.put(i, -10 + i, -10);
		}
		helper.runAfterDelay(5, () -> stage.cast(Cast.HEX));
		helper.runAfterDelay(5 + Cast.HEX.windUp + 3, () -> {
			helper.assertTrue(stage.hexes().size() == 2, "one for the five and one for the other, not " + stage.hexes().size());
			// He can't see the last one now, so nobody else gets one.
			stage.idle = true;
			stage.hide(5);
		});
		helper.runAfterDelay(80, () -> stage.cast(Cast.HEX));
		helper.runAfterDelay(80 + Cast.HEX.windUp + 3, () -> {
			helper.assertTrue(stage.hexes().size() == 1, "none for someone he can't see, not " + stage.hexes().size());
			stage.done();
		});
	}

	/** One, two or three beams, each at someone else who he can see. */
	@GameTest(maxTicks = 900)
	public void eachBeamHasATargetOfItsOwn(GameTestHelper helper) {
		Stage stage = new Stage(helper, 23, 8, 1);
		int[] beams = {1, 1, 1, 2, 2, 2, 3, 3};
		for (int i = 0; i < 8; i++) {
			int alive = 8 - i;
			helper.runAfterDelay(5 + i * 20, () -> stage.cast(Cast.BEAM));
			helper.runAfterDelay(7 + i * 20, () -> {
				int fired = stage.boss().beamEnds().size();
				helper.assertTrue(fired == beams[alive - 1], fired + " beams for " + alive + " players");
				helper.assertTrue(stage.aimedAt().size() == fired && stage.aimedAt().contains(0), "each at someone else, not at " + stage.aimedAt());
				stage.idle = true;
				if (alive > 1) {
					stage.kill(alive - 1);
				} else {
					stage.done();
				}
			});
		}
	}

	/** Players he can't see get no beam, but they count. */
	@GameTest(maxTicks = 300)
	public void hiddenPlayersGetNoBeam(GameTestHelper helper) {
		Stage stage = new Stage(helper, 24, 7, 1);
		stage.hide(2, 3, 4, 5, 6);
		helper.runAfterDelay(5, () -> stage.cast(Cast.BEAM));
		helper.runAfterDelay(7, () -> {
			helper.assertTrue(stage.boss().beamEnds().size() == 2 && stage.aimedAt().equals(Set.of(0, 1)), "two for the two he sees, not at " + stage.aimedAt());
			stage.done();
		});
	}

	/** Two players on one spot get a beam each, and that takes no more from them than the one beam they get once there are fewer players. */
	@GameTest(maxTicks = 400)
	public void twoBeamsHurtNoMoreThanOne(GameTestHelper helper) {
		Stage stage = new Stage(helper, 25, 4, 1);
		stage.hide(2, 3);
		ServerPlayer player = stage.players.getFirst();
		boolean[] still = {true};
		helper.onEachTick(() -> {
			if (still[0]) {
				// The shove would carry them out of it.
				stage.players.subList(0, 2).forEach(one -> one.setPos(stage.at(8, -8)));
			}
		});
		int length = Cast.BEAM.windUp + Cast.BEAM.lasts;
		float[] lost = {0};
		// Nothing hurts a player in the first three seconds after they join.
		helper.runAfterDelay(70, () -> stage.cast(Cast.BEAM));
		helper.runAfterDelay(75, () -> helper.assertTrue(stage.boss().beamEnds().size() == 2, "two beams"));
		helper.runAfterDelay(70 + length + 5, () -> {
			lost[0] = 1000 - player.getHealth();
			stage.idle = true;
			stage.kill(2);
			stage.kill(3);
			player.setHealth(1000);
		});
		helper.runAfterDelay(170, () -> {
			player.setHealth(1000);
			stage.cast(Cast.BEAM);
		});
		helper.runAfterDelay(175, () -> helper.assertTrue(stage.boss().beamEnds().size() == 1, "one beam"));
		helper.runAfterDelay(170 + length + 5, () -> {
			float one = 1000 - player.getHealth();
			helper.assertTrue(one >= 12 && lost[0] == one, "two beams took " + lost[0] + " and one took " + one);
			still[0] = false;
			stage.done();
		});
	}

	/**
	 * A beam whose target dies finishes that shot. The next one goes for someone else who has none, as long as there are enough players
	 * left for that many beams.
	 */
	@GameTest(maxTicks = 500)
	public void aBeamMovesOnWhenItsTargetDies(GameTestHelper helper) {
		Stage stage = new Stage(helper, 26, 6, 3);
		stage.hide(3, 4, 5);
		int first = Cast.BEAM.windUp + Cast.BEAM.lasts, next = PiglinNecromancer.QUICK + Cast.BEAM.lasts;
		int[] second = {-1};
		helper.runAfterDelay(5, () -> stage.cast(Cast.BEAM));
		helper.runAfterDelay(10, () -> {
			Set<Integer> aimed = stage.aimedAt();
			helper.assertTrue(aimed.size() == 2 && aimed.contains(0), "two beams, not at " + aimed);
			second[0] = aimed.contains(1) ? 1 : 2;
			stage.kill(second[0]);
		});
		helper.runAfterDelay(5 + first - 5, () -> helper.assertTrue(stage.boss().beamEnds().size() == 2 && stage.boss().shot() == 0, "it burns on"));
		helper.runAfterDelay(5 + first + 5, () -> {
			helper.assertTrue(stage.boss().shot() == 1 && stage.aimedAt().equals(Set.of(0, 3 - second[0])), "it moves on, not at " + stage.aimedAt());
			// Three are left, so it's down to one beam.
			stage.kill(0);
			stage.kill(3);
		});
		helper.runAfterDelay(5 + first + next + 8, () -> {
			helper.assertTrue(stage.boss().shot() == 2 && stage.boss().beamEnds().size() == 1 && stage.aimedAt().equals(Set.of(3 - second[0])), "one beam, at the last one he sees, not at " + stage.aimedAt());
			stage.done();
		});
	}

	/** He keeps an eye on everyone, so a beam that moves on to someone who runs is aimed ahead of them too. */
	@GameTest(maxTicks = 300)
	public void aBeamThatMovesOnLeadsARunner(GameTestHelper helper) {
		Stage stage = new Stage(helper, 31, 5, 2);
		stage.hide(3, 4);
		stage.put(0, 0, 14);
		stage.put(1, 12, -8);
		stage.put(2, -12, -8);
		int[] runner = {-1};
		double[] z = {-8};
		helper.runAfterDelay(5, () -> stage.cast(Cast.BEAM));
		helper.runAfterDelay(10, () -> {
			Set<Integer> aimed = stage.aimedAt();
			helper.assertTrue(aimed.size() == 2 && aimed.contains(0), "two beams, not at " + aimed);
			runner[0] = aimed.contains(1) ? 2 : 1;
			stage.kill(3 - runner[0]);
		});
		helper.onEachTick(() -> {
			if (runner[0] > 0) {
				stage.put(runner[0], runner[0] == 1 ? 12 : -12, z[0] += 0.15);
			}
		});
		helper.runAfterDelay(5 + Cast.BEAM.windUp + Cast.BEAM.lasts + 5, () -> {
			helper.assertTrue(stage.boss().shot() == 1 && stage.boss().beamEnds().size() == 2, "the second shot has two beams");
			Vec3 from = stage.boss().getEyePosition(), way = stage.boss().beamEnds().getLast().subtract(from), at = stage.players.get(runner[0]).position();
			double ahead = from.z + way.z * (at.x - from.x) / way.x - at.z;
			helper.assertTrue(ahead > 1.2 && ahead < 4, "it's aimed ahead of the runner, not by " + ahead);
			stage.done();
		});
	}

	/** A beam drags towards the closest player, but leaves whoever has a beam of their own to that one. */
	@GameTest(maxTicks = 300)
	public void beamsDoNotGangUp(GameTestHelper helper) {
		Stage stage = new Stage(helper, 27, 5, 1);
		stage.hide(3, 4);
		// The first two stand close together, and the third is out of sight until the beams are aimed.
		stage.put(0, -12, 3);
		stage.put(1, -12, -3);
		stage.put(2, 18, 18);
		helper.runAfterDelay(5, () -> stage.cast(Cast.BEAM));
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(stage.aimedAt().equals(Set.of(0, 1)), "one each, not at " + stage.aimedAt());
			// Now the first is closer to the second one's beam than the second is themselves.
			stage.put(1, -12, -12);
		});
		double[] z = {0};
		helper.runAfterDelay(5 + Cast.BEAM.windUp, () -> z[0] = stage.boss().beamEnds().getLast().z);
		helper.runAfterDelay(5 + Cast.BEAM.windUp + 20, () -> {
			double moved = stage.boss().beamEnds().getLast().z - z[0];
			helper.assertTrue(moved < -1, "the second beam drags after its own target, not towards the first, but moved " + moved);
			stage.done();
		});
	}

	/**
	 * A world whose arena is older than the circles at the foot of the stairs keeps its floor there. He doesn't take it for something players
	 * built, but still breaks what they put on it. Nothing else in the arena differs.
	 */
	@GameTest(maxTicks = 600)
	public void anOlderArenaKeepsItsFloor(GameTestHelper helper) {
		for (long seed : new long[] {3, 71}) {
			Ground.Original original = Island.original(seed);
			int[] blocks = {0, 0, 0};
			Island.placeFirst(seed, (pos, state) -> {
				blocks[0]++;
				if (state.is(original.at(pos))) {
					return;
				}
				blocks[1]++;
				boolean inCircle = Island.GROUND.circles().subList(2, 4).stream().anyMatch(circle -> pos.getY() >= -1 && pos.getY() <= 4
					&& Math.hypot(pos.getX() - circle.middle().getX(), pos.getZ() - circle.middle().getZ()) < circle.radius() + 0.6);
				helper.assertTrue(inCircle, "the new circles changed " + state + " at " + pos + " to " + original.at(pos));
				helper.assertTrue(state.is(original.before(pos)), "it should know that " + state + " was at " + pos + ", not " + original.before(pos));
			});
			Island.place(seed, (pos, state) -> blocks[2]++);
			helper.assertTrue(blocks[1] > 40 && blocks[0] == blocks[2], blocks[1] + " blocks differ, and there were " + blocks[0] + " and are " + blocks[2]);
		}
		ServerLevel level = helper.getLevel();
		BlockPos middle = ArenaFightTests.floor(level, 28);
		Island.placeFirst(3, (pos, state) -> {
			if (Math.hypot(pos.getX(), pos.getZ()) < 34 && pos.getY() >= -12) {
				level.setBlock(middle.offset(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		});
		BlockPos circle = middle.offset(0, 0, 23);
		List<Block> before = floorOf(level, circle);
		HordeFight fight = new HordeFight(middle, Island.GROUND, () -> Island.original(3));
		ServerPlayer player = ArenaFightTests.player(level, Vec3.atBottomCenterOf(circle));
		boolean[] idle = {true}, over = {false};
		helper.onEachTick(() -> {
			if (over[0]) {
				return;
			}
			player.setHealth(20);
			fight.tick(level);
			fight.horde().forEach(Entity::discard);
			fight.watch().forEach(Entity::discard);
			if (idle[0]) {
				fight.boss().test(Cast.NONE, player);
			}
		});
		// By now he has looked everywhere.
		helper.runAfterDelay(150, () -> {
			idle[0] = false;
			fight.boss().test(Cast.HEX, player);
		});
		helper.runAfterDelay(150 + Cast.HEX.windUp + 3, () -> {
			int hexes = level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(60)).size();
			helper.assertTrue(hexes == 1, "nothing to aim at but the player, not " + hexes + " hexes");
			idle[0] = true;
			level.setBlock(circle.offset(1, 0, 1), Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_ALL);
		});
		helper.runAfterDelay(150 + Cast.HEX.windUp + HexCircle.FUSE + 10, () -> {
			helper.assertTrue(floorOf(level, circle).equals(before), "the old floor is still there");
			helper.assertTrue(level.getBlockState(circle.offset(1, 0, 1)).isAir(), "what they put on it is gone");
			over[0] = true;
			ArenaFightTests.leave(player);
			fight.reset(1);
			helper.succeed();
		});
	}

	private static List<Block> floorOf(ServerLevel level, BlockPos circle) {
		return BlockPos.betweenClosedStream(circle.offset(-4, -1, -4), circle.offset(4, -1, 4)).map(pos -> level.getBlockState(pos).getBlock()).toList();
	}

	/** {@code /arena players} changes everything that depends on how many there are, until it's turned off or the fight starts over. */
	@GameTest(maxTicks = 300)
	public void theCommandMakesUpPlayers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ArenaFightTests.floor(level, 29);
		Arenas.get(level).add(middle, 1);
		ServerPlayer player = ArenaFightTests.player(level, Vec3.atBottomCenterOf(middle.offset(15, 0, 10)));
		HordeFight fight = Arenas.get(level).at(Vec3.atCenterOf(middle)).orElseThrow().fight();
		Consumer<String> run = command -> level.getServer().getCommands().performPrefixedCommand(
			level.getServer().createCommandSourceStack().withLevel(level).withPosition(Vec3.atCenterOf(middle)), command);
		helper.onEachTick(() -> {
			player.setHealth(20);
			fight.horde().forEach(Entity::discard);
		});
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(fight.phase() == Phase.SHIELDED && !fight.isTested() && fight.boss().getMaxHealth() == 200, "an ordinary fight for one");
			run.accept("arena players 10");
			run.accept("arena wave 2");
			helper.assertTrue(fight.worshippers().size() == 16 && fight.boss().getMaxHealth() == 875 && fight.isTested(), fight.worshippers().size() + " worshippers and " + fight.boss().getMaxHealth() + " health");
			fight.boss().test(Cast.BEAM, player);
			helper.assertTrue(fight.boss().beamEnds().size() == 3, fight.boss().beamEnds().size() + " beams");
			run.accept("arena players off");
			fight.boss().test(Cast.BEAM, player);
			helper.assertTrue(fight.boss().beamEnds().size() == 1 && fight.boss().getMaxHealth() == 875, "one beam again, but his health doesn't drop during a fight");
			run.accept("arena players 10");
			run.accept("arena reset");
		});
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(fight.worshippers().size() == 4 && fight.boss().getMaxHealth() == 200 && fight.wave() == 1, "reset turns it off");
			helper.assertTrue(fight.isTested(), "still a test, as far as the playtest log goes");
			ArenaFightTests.leave(player);
			fight.reset(1);
			helper.succeed();
		});
	}

	/**
	 * A try that starts in the yard itself is for whoever is there now, not for the group of the last one. It goes on from the same wave
	 * and the same part of his health, and {@code /arena players} still counts.
	 */
	@GameTest(maxTicks = 300)
	public void theNextTryIsForWhoeverComesBack(GameTestHelper helper) {
		Stage stage = new Stage(helper, 32, 3, 2);
		Runnable everyoneLeaves = () -> {
			stage.players.forEach(ArenaFightTests::leave);
			stage.players.clear();
		};
		// Wrapped each time it is used, because the helper runs the same Runnable only once.
		Runnable oneComesBack = () -> stage.players.add(ArenaFightTests.player(stage.level, stage.at(10, 10)));
		helper.runAfterDelay(5, () -> {
			stage.isFor(3, 8);
			stage.boss().setHealth(stage.boss().getMaxHealth() / 2);
			everyoneLeaves.run();
		});
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(stage.fight.phase() == Phase.WAITING && stage.boss() == null, "the try is over");
			oneComesBack.run();
		});
		helper.runAfterDelay(15, () -> {
			stage.isFor(1, 6);
			stage.fight.actAs(4);
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(stage.boss().getMaxHealth() == 425, "it grows for made-up players, but he has " + stage.boss().getMaxHealth() + " health");
			everyoneLeaves.run();
		});
		helper.runAfterDelay(25, () -> oneComesBack.run());
		helper.runAfterDelay(30, () -> {
			stage.isFor(4, 10);
			stage.fight.actAs(0);
			everyoneLeaves.run();
		});
		helper.runAfterDelay(35, () -> oneComesBack.run());
		helper.runAfterDelay(40, () -> {
			stage.isFor(1, 6);
			helper.assertTrue(Math.abs(stage.fight.health() - 0.5) < 0.001, "he has as much of his health left as when the first try ended, not " + stage.fight.health());
			stage.done();
		});
	}

	/** Each try is logged from its start to its end, with both counts, and says so once a command touched it. */
	@GameTest(maxTicks = 300)
	public void everyTryIsLogged(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ArenaFightTests.floor(level, 30);
		// Up on the portal, you're not in the yard yet.
		HordeFight fight = new HordeFight(middle, new Ground(GROUND.circles(), GROUND.seat(), GROUND.waits(), GROUND.entrances(), List.of(), at -> at.getZ() > -10), () -> at -> null);
		Vec3 portal = Vec3.atBottomCenterOf(middle.offset(0, 0, -20)), yard = Vec3.atBottomCenterOf(middle.offset(10, 0, 10));
		List<ServerPlayer> players = List.of(ArenaFightTests.player(level, Vec3.atBottomCenterOf(middle.offset(10, 0, 10))), ArenaFightTests.player(level, Vec3.atBottomCenterOf(middle.offset(-10, 0, 10))));
		List<JsonObject> events = new ArrayList<>();
		Consumer<JsonObject> listener = events::add;
		boolean[] on = {true};
		helper.onEachTick(() -> {
			// Only what this fight logs, and none of the ones that run beside it.
			PlaytestLog.addListener(listener);
			try {
				if (on[0]) {
					fight.tick(level);
				}
			} finally {
				PlaytestLog.removeListener(listener);
			}
			fight.horde().forEach(Entity::discard);
		});
		helper.runAfterDelay(5, () -> {
			logged(helper, events, "necromancer_fight_started", 2, 2, 1);
			logged(helper, events, "necromancer_wave_started", 2, 2, 1);
			players.getLast().setHealth(0);
		});
		helper.runAfterDelay(8, () -> players.getFirst().setHealth(0));
		helper.runAfterDelay(12, () -> {
			JsonObject end = logged(helper, events, "necromancer_fight_stopped", 0, 2, 1);
			helper.assertTrue(end.get("how").getAsString().equals("died") && end.get("phase").getAsString().equals("shielded"), "how it ended: " + end);
			helper.assertTrue(events.isEmpty(), "nothing else: " + events);
			ArenaFightTests.leave(players.getLast());
			players.getFirst().setHealth(20);
			go(players.getFirst(), portal);
		});
		helper.runAfterDelay(14, () -> go(players.getFirst(), yard));
		helper.runAfterDelay(16, () -> {
			logged(helper, events, "necromancer_fight_started", 1, 1, 1);
			logged(helper, events, "necromancer_wave_started", 1, 1, 1);
			go(players.getFirst(), Vec3.atBottomCenterOf(middle.offset(0, 0, 400)));
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(logged(helper, events, "necromancer_fight_stopped", 0, 1, 1).get("how").getAsString().equals("left"), "they left");
			go(players.getFirst(), yard);
		});
		helper.runAfterDelay(25, () -> {
			events.clear();
			fight.boss().kill(level);
		});
		helper.runAfterDelay(30, () -> {
			JsonObject won = logged(helper, events, "necromancer_fight_won", 1, 1, 1);
			helper.assertTrue(won.get("health").getAsDouble() == 0 && !won.has("test"), "a real win: " + won);
			fight.actAs(3);
			fight.reset(1);
		});
		helper.runAfterDelay(35, () -> {
			helper.assertTrue(logged(helper, events, "necromancer_fight_started", 1, 3, 1).get("test").getAsBoolean(), "marked as a test");
			on[0] = false;
			ArenaFightTests.leave(players.getFirst());
			fight.reset(1);
			helper.succeed();
		});
	}

	private static void go(ServerPlayer player, Vec3 at) {
		player.teleportTo(player.level(), at.x, at.y, at.z, Set.of(), 0, 0, true);
	}

	/** Takes the next event off the list, and checks what every one of them has. */
	private static JsonObject logged(GameTestHelper helper, List<JsonObject> events, String type, int players, int scaledFor, int wave) {
		helper.assertTrue(!events.isEmpty(), "no " + type);
		JsonObject event = events.removeFirst();
		helper.assertTrue(event.get("type").getAsString().equals(type) && event.get("players").getAsInt() == players && event.get("scaled_for").getAsInt() == scaledFor && event.get("wave").getAsInt() == wave,
			"expected " + type + " with " + players + " of " + scaledFor + " in wave " + wave + ", not " + event);
		return event;
	}
}
