package com.superawesomestuff.craft.gametest;

import static com.superawesomestuff.craft.gametest.ArenaFightTests.floor;
import static com.superawesomestuff.craft.gametest.ArenaFightTests.go;
import static com.superawesomestuff.craft.gametest.ArenaFightTests.leave;
import static com.superawesomestuff.craft.gametest.ArenaFightTests.place;
import static com.superawesomestuff.craft.gametest.ArenaFightTests.player;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.stronghold.ArenaPortal;
import com.superawesomestuff.craft.stronghold.Arenas;
import com.superawesomestuff.craft.stronghold.Ground.Circle;
import com.superawesomestuff.craft.stronghold.Ground;
import com.superawesomestuff.craft.stronghold.HexCircle;
import com.superawesomestuff.craft.stronghold.HordeFight.Phase;
import com.superawesomestuff.craft.stronghold.HordeFight;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Cast;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import com.superawesomestuff.craft.stronghold.StrongholdItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Run with {@code ./gradlew runGametest}. Covers what's left of the fight once he has been beaten
 * (docs/season-1/nether-stronghold.md): bringing him back with soul lanterns, what his hexes may break, and who is owed what.
 */
public class NecromancerRitualTests {
	private static final Ground GROUND = new Ground(List.of(circle(14, 0), circle(-14, 0), circle(0, 14), circle(0, -14)), new BlockPos(0, 8, 0), new BlockPos(0, 8, 0),
		List.of(new BlockPos(0, 0, 20)), List.of(), at -> true);
	/** From the moment the last lantern stands until the fight is on, with some to spare. */
	private static final int RITUAL = HexCircle.LAST_FUSE + 30;

	private static Circle circle(int x, int z) {
		return new Circle(new BlockPos(x, 0, z), 3, new BlockPos(x, 0, z));
	}

	/** An arena on a floor of glass. It ticks with the game, and he does nothing by himself unless told to. */
	private static final class Stage {
		private final GameTestHelper helper;
		private final ServerLevel level;
		private final BlockPos middle;
		private final List<ServerPlayer> players = new ArrayList<>();
		private boolean idle = true;

		Stage(GameTestHelper helper, int place, HordeFight fight) {
			this.helper = helper;
			this.level = helper.getLevel();
			this.middle = floor(this.level, place);
			Arenas.get(this.level).add(new Arenas.Arena(this.middle, 1, fight));
			helper.onEachTick(() -> {
				this.players.forEach(player -> {
					if (player.isAlive()) {
						player.setHealth(player.getMaxHealth());
					}
				});
				this.fight().horde().forEach(Entity::discard);
				PiglinNecromancer boss = this.fight().boss();
				if (this.idle && boss != null && !boss.isDeadOrDying() && !this.players.isEmpty()) {
					boss.test(Cast.NONE, this.players.getFirst());
				}
			});
		}

		static HordeFight fresh(ServerLevel level, int place) {
			return new HordeFight(floor(level, place), GROUND);
		}

		HordeFight fight() {
			return Arenas.get(this.level).at(Vec3.atCenterOf(this.middle)).orElseThrow().fight();
		}

		ServerPlayer join(double x, double z) {
			ServerPlayer player = player(this.level, this.at(x, 0, z));
			player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			this.players.add(player);
			return player;
		}

		Vec3 at(double x, double y, double z) {
			return Vec3.atBottomCenterOf(this.middle).add(x, y, z);
		}

		void lanterns() {
			this.fight();
			GROUND.circles().forEach(circle -> this.level.setBlock(this.middle.offset(circle.middle()), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_ALL));
		}

		boolean is(BlockPos at, Block block) {
			return this.level.getBlockState(this.middle.offset(at)).is(block);
		}

		void cast(ServerPlayer at) {
			this.idle = false;
			this.fight().boss().test(Cast.HEX, at);
		}

		void done() {
			this.players.forEach(player -> {
				if (!player.hasDisconnected()) {
					leave(player);
				}
			});
			this.fight().reset(1);
			this.helper.succeed();
		}
	}

	/** Long enough for a hex he has just started to go off. */
	private static final int HEX = Cast.HEX.windUp + HexCircle.FUSE + 10;

	/** Waits until the fight is in this phase with him there, or gone once it's won. */
	private static Runnable until(Stage stage, Phase phase) {
		return () -> stage.helper.assertTrue(stage.fight().phase() == phase && (phase != Phase.WON || stage.fight().boss() == null),
			"waiting for " + phase + ", it's " + stage.fight().phase() + " with " + stage.fight().boss());
	}

	/** His hexes, the last one included, break what was placed while he was there, and nothing from before, even right beside it. */
	@GameTest(maxTicks = 1500)
	public void onlyWhatWasPlacedWhileHeWasThereBreaks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Won already, so that there's a time before the ritual.
		HordeFight won = new HordeFight(floor(level, 40), GROUND, 3, 0, true, List.of(), false, true, List.of(), List.of());
		Stage stage = new Stage(helper, 40, won);
		ServerPlayer player = stage.join(3, -2);
		BlockPos before = new BlockPos(6, 0, 0), during = new BlockPos(6, 0, 1), far = new BlockPos(-8, 0, -8), slab = new BlockPos(5, 0, -1);
		helper.startSequence()
			.thenExecute(() -> {
				place(player, stage.middle.offset(before), Items.COBBLESTONE);
				place(player, stage.middle.offset(slab), Items.STONE_SLAB);
				stage.lanterns();
			})
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenIdle(5)
			.thenExecute(() -> {
				place(player, stage.middle.offset(during), Items.COBBLESTONE);
				place(player, stage.middle.offset(far), Items.COBBLESTONE);
				add(player, stage.middle.offset(slab), Items.STONE_SLAB);
				helper.assertTrue(level.getBlockState(stage.middle.offset(slab)).getValue(SlabBlock.TYPE) == SlabType.DOUBLE, "two slabs in one");
				go(player, level, stage.at(5, 0, 1));
				stage.cast(player);
			})
			.thenIdle(Cast.HEX.windUp + 3)
			.thenExecute(() -> stage.idle = true)
			.thenIdle(HEX)
			.thenExecute(() -> {
				helper.assertTrue(stage.is(during, Blocks.AIR), "the hex breaks what was placed during the fight");
				helper.assertTrue(stage.is(before, Blocks.COBBLESTONE), "but not what was there before");
				helper.assertTrue(stage.is(slab, Blocks.STONE_SLAB), "nor an old slab that someone added to");
				helper.assertTrue(stage.is(far, Blocks.COBBLESTONE), "nor what's outside it");
				stage.fight().boss().kill(level);
			})
			.thenWaitUntil(until(stage, Phase.WON))
			.thenExecute(() -> {
				helper.assertTrue(stage.is(far, Blocks.AIR), "his last hex breaks what was placed during the fight");
				helper.assertTrue(stage.is(before, Blocks.COBBLESTONE), "and still not what was there before");
				stage.done();
			});
	}

	/** Clicks the top of a block with an item that adds to it. */
	private static void add(ServerPlayer player, BlockPos at, Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
	}

	/** What was placed in one fight and still stood at its end is safe in the next, where it's in reach of a hex. */
	@GameTest(maxTicks = 1800)
	public void whatStoodWhenHeWentStaysSafe(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Stage stage = new Stage(helper, 41, Stage.fresh(level, 41));
		ServerPlayer player = stage.join(3, -2);
		// A ledge too high for the hex under him as he dies, and clear of the way home.
		BlockPos.betweenClosed(stage.middle.offset(8, 7, 5), stage.middle.offset(10, 7, 7)).forEach(pos -> level.setBlock(pos, Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL));
		BlockPos old = new BlockPos(9, 8, 6), fresh = new BlockPos(8, 8, 6);
		helper.startSequence()
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenIdle(5)
			.thenExecute(() -> {
				place(player, stage.middle.offset(old), Items.COBBLESTONE);
				stage.fight().boss().kill(level);
			})
			.thenWaitUntil(until(stage, Phase.WON))
			.thenExecute(() -> {
				helper.assertTrue(stage.is(old, Blocks.COBBLESTONE), "it outlived the first fight");
				stage.lanterns();
			})
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenIdle(5)
			.thenExecute(() -> {
				place(player, stage.middle.offset(fresh), Items.COBBLESTONE);
				go(player, level, stage.at(8, 8, 5));
				stage.cast(player);
			})
			.thenIdle(HEX)
			.thenExecute(() -> {
				helper.assertTrue(stage.is(fresh, Blocks.AIR), "the hex reaches up there");
				helper.assertTrue(stage.is(old, Blocks.COBBLESTONE), "what stood when he went is safe for good");
				stage.done();
			});
	}

	/** A wipe doesn't make what players placed safe, and neither does saving and loading. */
	@GameTest(maxTicks = 1200)
	public void placedBlocksStayBreakableAfterAWipeAndASave(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 42);
		// A saved arena comes back with the real island's circles, which reach further than the floor.
		BlockPos.betweenClosed(middle.offset(-30, -1, -30), middle.offset(30, -1, 30)).forEach(pos -> level.setBlock(pos, Blocks.GLASS.defaultBlockState(), Block.UPDATE_CLIENTS));
		Stage stage = new Stage(helper, 42, new HordeFight(middle, Island.GROUND));
		ServerPlayer first = stage.join(8, 8);
		BlockPos one = new BlockPos(6, 0, 0), two = new BlockPos(-6, 0, 0);
		ServerPlayer[] now = {first};
		Consumer<Vec3> comeBack = at -> {
			stage.players.clear();
			now[0] = stage.join(at.x, at.z);
		};
		helper.startSequence()
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenIdle(5)
			.thenExecute(() -> {
				place(first, middle.offset(one), Items.COBBLESTONE);
				place(first, middle.offset(two), Items.COBBLESTONE);
				first.setHealth(0);
			})
			.thenWaitUntil(until(stage, Phase.WAITING))
			.thenExecute(() -> {
				leave(first);
				comeBack.accept(new Vec3(8, 0, 1));
			})
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenExecute(() -> stage.cast(now[0]))
			.thenIdle(Cast.HEX.windUp + 3)
			.thenExecute(() -> stage.idle = true)
			.thenIdle(HEX)
			.thenExecute(() -> {
				helper.assertTrue(stage.is(one, Blocks.AIR), "after a wipe it can still be broken");
				helper.assertTrue(stage.is(two, Blocks.COBBLESTONE), "this one was out of reach");
				leave(now[0]);
				stage.players.clear();
			})
			.thenWaitUntil(until(stage, Phase.WAITING))
			.thenExecute(() -> {
				Arenas arenas = Arenas.get(level);
				JsonElement saved = Arenas.CODEC.encodeStart(JsonOps.INSTANCE, arenas).getOrThrow();
				Arenas loaded = Arenas.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
				arenas.add(loaded.at(Vec3.atCenterOf(middle)).orElseThrow());
				comeBack.accept(new Vec3(-8, 0, 1));
			})
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenExecute(() -> stage.cast(now[0]))
			.thenIdle(HEX)
			.thenExecute(() -> {
				helper.assertTrue(stage.is(two, Blocks.AIR), "after saving and loading it can still be broken");
				stage.done();
			});
	}

	/**
	 * Whoever wasn't there when prizes went out gets theirs as soon as they're back, also in the middle of another fight, and only
	 * once. A fight they weren't in neither takes it from them nor gives them more.
	 */
	@GameTest(maxTicks = 1800)
	public void prizesWaitForWhoeverWasAway(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Stage stage = new Stage(helper, 43, Stage.fresh(level, 43));
		ServerPlayer stays = stage.join(3, -2), soon = stage.join(-3, -2), late = stage.join(3, 3);
		ServerPlayer[] back = new ServerPlayer[2];
		// Out of the arena, so that they're in no fight from there.
		Vec3 outside = stage.at(0, 0, 500);
		helper.startSequence()
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenIdle(5)
			.thenExecute(() -> {
				leave(soon);
				leave(late);
				stage.players.removeAll(List.of(soon, late));
				stage.fight().boss().kill(level);
			})
			.thenWaitUntil(until(stage, Phase.WON))
			.thenIdle(25)
			.thenExecute(() -> {
				prizes(helper, stays, 1);
				stage.lanterns();
			})
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenIdle(5)
			.thenExecute(() -> {
				back[0] = player(level, outside, soon.getUUID());
				back[0].setNoGravity(true);
			})
			.thenIdle(25)
			.thenExecute(() -> {
				prizes(helper, back[0], 1);
				stage.fight().boss().kill(level);
			})
			.thenWaitUntil(until(stage, Phase.WON))
			.thenExecute(() -> {
				back[1] = player(level, outside, late.getUUID());
				back[1].setNoGravity(true);
			})
			.thenIdle(45)
			.thenExecute(() -> {
				prizes(helper, stays, 2);
				prizes(helper, back[0], 1);
				prizes(helper, back[1], 1);
				leave(back[0]);
				leave(back[1]);
				stage.done();
			});
	}

	private static void prizes(GameTestHelper helper, ServerPlayer player, int sets) {
		for (Item prize : List.of(StrongholdItems.HEAD_ITEM, StrongholdItems.SOUL_FLINT_AND_STEEL)) {
			int has = player.getInventory().countItem(prize);
			helper.assertTrue(has == sets, "expected " + sets + " of " + prize + ", not " + has);
		}
	}

	/**
	 * Four soul lanterns bring him back once he has been beaten, after a wait that stops if anything changes. Three don't, and
	 * neither do four before the first win or in Peaceful.
	 */
	@GameTest(maxTicks = 2000)
	public void fourLanternsBringHimBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 44);
		// Behind z = -10 you're not in the yard yet.
		HordeFight fight = new HordeFight(middle, new Ground(GROUND.circles(), GROUND.seat(), GROUND.waits(), GROUND.entrances(), List.of(), at -> at.getZ() > -10));
		ServerPlayer player = player(level, Vec3.atBottomCenterOf(middle.offset(0, 0, -20)));
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		player.setHealth(1000);
		List<BlockPos> lanterns = GROUND.circles().stream().map(circle -> middle.offset(circle.middle())).toList();
		Consumer<BlockPos> light = at -> level.setBlock(at, Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
		List<JsonObject> events = new ArrayList<>();
		Consumer<JsonObject> listener = events::add;
		boolean[] peaceful = {false};
		helper.onEachTick(() -> {
			Difficulty difficulty = level.getDifficulty();
			// Only for this fight's tick. Other tests run beside this one.
			if (peaceful[0]) {
				level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
			}
			PlaytestLog.addListener(listener);
			try {
				fight.tick(level);
			} finally {
				PlaytestLog.removeListener(listener);
				if (peaceful[0]) {
					level.getServer().setDifficulty(difficulty, true);
				}
			}
			fight.horde().forEach(Entity::discard);
			if (fight.boss() != null && !fight.boss().isDeadOrDying()) {
				fight.boss().test(Cast.NONE, player);
			}
		});
		Consumer<Phase> is = phase -> helper.assertTrue(fight.phase() == phase, "expected " + phase + ", not " + fight.phase());
		Runnable returning = () -> is.accept(Phase.RETURNING);
		helper.startSequence()
			.thenExecute(() -> lanterns.forEach(light))
			.thenIdle(30)
			.thenExecute(() -> {
				is.accept(Phase.WAITING);
				go(player, level, Vec3.atBottomCenterOf(middle.offset(3, 0, -2)));
			})
			.thenIdle(30)
			.thenExecute(() -> {
				is.accept(Phase.SHIELDED);
				lanterns.forEach(at -> level.removeBlock(at, false));
				fight.boss().kill(level);
			})
			.thenWaitUntil(() -> helper.assertTrue(fight.phase() == Phase.WON && fight.boss() == null, "waiting for him to go"))
			.thenIdle(5)
			.thenExecute(() -> {
				List<ItemEntity> left = dropped(level, middle);
				helper.assertTrue(left.size() == 1 && left.getFirst().getItem().getCount() == 1, "one soul lantern where he was, not " + left);
				left.forEach(Entity::discard);
				lanterns.subList(0, 3).forEach(light);
			})
			.thenIdle(30)
			.thenExecute(() -> {
				is.accept(Phase.WON);
				light.accept(lanterns.getLast());
			})
			.thenWaitUntil(returning)
			.thenIdle(80)
			.thenExecute(() -> {
				is.accept(Phase.RETURNING);
				helper.assertTrue(circles(level, middle) == 1, "one circle closes in");
				level.removeBlock(lanterns.getFirst(), false);
			})
			.thenIdle(3)
			.thenExecute(() -> {
				is.accept(Phase.WON);
				helper.assertTrue(circles(level, middle) == 0, "the circle is gone");
				helper.assertTrue(lanterns.subList(1, 4).stream().allMatch(at -> level.getBlockState(at).is(Blocks.SOUL_LANTERN)), "the other three stay");
				light.accept(lanterns.getFirst());
			})
			.thenWaitUntil(returning)
			.thenExecute(() -> go(player, level, Vec3.atBottomCenterOf(middle.offset(0, 0, 400))))
			.thenIdle(3)
			.thenExecute(() -> {
				is.accept(Phase.WON);
				go(player, level, Vec3.atBottomCenterOf(middle.offset(3, 0, -2)));
			})
			.thenWaitUntil(returning)
			.thenExecute(() -> peaceful[0] = true)
			.thenIdle(30)
			.thenExecute(() -> {
				is.accept(Phase.WON);
				helper.assertTrue(circles(level, middle) == 0, "no circle in peaceful");
				peaceful[0] = false;
				player.setHealth(1000);
				events.clear();
			})
			.thenWaitUntil(returning)
			.thenIdle(HexCircle.LAST_FUSE - 10)
			.thenExecute(() -> {
				is.accept(Phase.RETURNING);
				helper.assertTrue(player.getHealth() == 1000 && lanterns.stream().allMatch(at -> level.getBlockState(at).is(Blocks.SOUL_LANTERN)), "nothing happens until the end");
			})
			.thenIdle(15)
			.thenExecute(() -> {
				is.accept(Phase.SHIELDED);
				helper.assertTrue(fight.wave() == 1 && fight.health() == 1 && fight.boss().getMaxHealth() == 200, "a new fight from the start, not wave " + fight.wave() + " at " + fight.health());
				helper.assertTrue(lanterns.stream().allMatch(at -> level.getBlockState(at).isAir()), "the lanterns burned out");
				helper.assertTrue(dropped(level, middle).isEmpty(), "and left nothing");
				helper.assertFalse(fight.isTested(), "no command touched this one");
				JsonObject summoned = events.stream().filter(e -> e.get("type").getAsString().equals("necromancer_summoned")).findFirst().orElseThrow();
				helper.assertTrue(summoned.get("players").getAsInt() == 1 && summoned.get("scaled_for").getAsInt() == 1, "who summoned him: " + summoned);
				helper.assertTrue(events.stream().allMatch(e -> e.has("again")), "all of it is marked as a repeat: " + events);
				leave(player);
				fight.reset(1);
				helper.succeed();
			});
	}

	private static List<ItemEntity> dropped(ServerLevel level, BlockPos middle) {
		return level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(20), item -> item.getItem().is(Items.SOUL_LANTERN));
	}

	private static int circles(ServerLevel level, BlockPos middle) {
		return level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(5)).size();
	}

	/**
	 * The way home stays open all through a repeat fight: the arena mends its portal, and arriving doesn't shut it. A command that
	 * starts the fight over still does.
	 */
	@GameTest(maxTicks = 1500)
	public void theWayHomeStaysOpenInARepeatFight(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		ArenaGallery.build(nether, 0);
		arrivingLeavesItOpen(helper, nether);
		ArenaGallery.build(nether, 3);
		BlockPos middle = ArenaGallery.middle(3), inside = middle.offset(0, 12, 0);
		ChunkPos.rangeClosed(ChunkPos.containing(middle), 3).forEach(chunk -> nether.setChunkForced(chunk.x(), chunk.z(), true));
		ServerPlayer player = player(nether, Vec3.atBottomCenterOf(middle.offset(Island.ARRIVAL)));
		HordeFight fight = Arenas.get(nether).at(Vec3.atCenterOf(middle)).orElseThrow().fight();
		boolean[] open = {false}, casts = {false};
		BlockPos stand = middle.offset(Island.ARRIVAL), floor = stand.offset(1, -1, 0);
		Block own = nether.getBlockState(floor).getBlock();
		helper.onEachTick(() -> {
			player.setHealth(20);
			fight.horde().forEach(Entity::discard);
			if (!casts[0] && fight.boss() != null && !fight.boss().isDeadOrDying()) {
				fight.boss().test(Cast.NONE, player);
			}
			if (open[0]) {
				helper.assertTrue(nether.getBlockState(inside).is(StrongholdItems.PORTAL), "the way home shut while the fight was " + fight.phase());
			}
		});
		helper.startSequence()
			.thenExecute(() -> helper.assertTrue(fight.skipTo(nether, 1), "someone is there"))
			.thenIdle(5)
			.thenExecute(() -> fight.boss().kill(nether))
			.thenWaitUntil(() -> helper.assertTrue(nether.getBlockState(inside).is(StrongholdItems.PORTAL), "waiting for the portal"))
			.thenExecute(() -> {
				open[0] = true;
				Island.GROUND.circles().forEach(circle -> nether.setBlock(middle.offset(circle.middle()), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_ALL));
			})
			.thenWaitUntil(() -> helper.assertTrue(fight.phase() == Phase.SHIELDED, "waiting for him, not " + fight.phase()))
			.thenIdle(30)
			.thenExecute(() -> {
				open[0] = false;
				nether.setBlock(floor, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				place(player, floor, Items.COBBLESTONE);
				nether.setBlock(inside, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			})
			.thenIdle(25)
			.thenExecute(() -> {
				helper.assertTrue(fight.phase() == Phase.SHIELDED && nether.getBlockState(inside).is(StrongholdItems.PORTAL), "it's mended in the middle of the fight");
				helper.assertTrue(nether.getBlockState(floor).is(own), "and so is the floor by it");
				go(player, nether, Vec3.atBottomCenterOf(stand));
				casts[0] = true;
				fight.boss().test(Cast.HEX, player);
			})
			.thenIdle(HEX)
			.thenExecute(() -> {
				helper.assertTrue(nether.getBlockState(floor).is(own), "his hex leaves a mended floor alone");
				nether.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS), "arena wave 2");
				helper.assertTrue(nether.getBlockState(inside).isAir() && !fight.isBeaten(), "a command shuts it");
				leave(player);
				fight.reset(1);
				helper.succeed();
			});
	}

	/** All within one tick, so that the tests that use this arena don't notice. */
	private static void arrivingLeavesItOpen(GameTestHelper helper, ServerLevel nether) {
		Arenas arenas = Arenas.get(nether);
		Arenas.Arena usual = arenas.at(Vec3.atCenterOf(ArenaPortal.ARENA)).orElseThrow();
		HordeFight repeat = new HordeFight(ArenaPortal.ARENA, Island.GROUND, 1, 1, false, List.of(), false, true, List.of(), List.of());
		arenas.add(new Arenas.Arena(ArenaPortal.ARENA, usual.seed(), repeat));
		ArenaPortal.arrive(nether);
		boolean open = nether.getBlockState(ArenaPortal.ARENA.offset(0, 12, 0)).is(StrongholdItems.PORTAL);
		arenas.add(usual);
		ArenaPortal.arrive(nether);
		helper.assertTrue(open, "arriving during a repeat fight keeps the way home open");
		helper.assertFalse(nether.getBlockState(ArenaPortal.ARENA.offset(0, 12, 0)).is(StrongholdItems.PORTAL), "and shut in a fight that was never won");
	}

	/** He's there for whoever is in creative too, and leaves them alone. Walking into the yard only starts the fight for the others, and only their deaths end a try. */
	@GameTest(maxTicks = 1200)
	public void heStaysForWhoeverIsInCreative(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Stage stage = new Stage(helper, 49, Stage.fresh(level, 49));
		stage.idle = false;
		ServerPlayer player = stage.join(3, -2);
		player.setGameMode(GameType.CREATIVE);
		PiglinNecromancer[] him = {null};
		boolean[] attacked = {false}, watching = {false};
		helper.onEachTick(() -> attacked[0] |= watching[0] && stage.fight().boss() != null && stage.fight().boss().cast() != Cast.NONE);
		helper.startSequence()
			.thenIdle(30)
			.thenExecute(() -> {
				helper.assertTrue(stage.fight().phase() == Phase.WAITING && stage.fight().boss() != null, "he waits for them, but the fight doesn't start");
				helper.assertTrue(stage.fight().worshippers().size() == 4 && stage.fight().boss().getMaxHealth() == 200, "as for one player");
				player.setGameMode(GameType.SURVIVAL);
			})
			.thenWaitUntil(until(stage, Phase.SHIELDED))
			.thenExecute(() -> {
				him[0] = stage.fight().boss();
				player.setGameMode(GameType.CREATIVE);
			})
			// Whatever he had begun may still land.
			.thenIdle(120)
			.thenExecute(() -> watching[0] = true)
			.thenIdle(200)
			.thenExecute(() -> {
				helper.assertTrue(stage.fight().boss() == him[0] && !him[0].isRemoved() && stage.fight().phase() == Phase.SHIELDED, "he's still there, in " + stage.fight().phase());
				helper.assertFalse(attacked[0], "he attacks nobody");
				watching[0] = false;
				player.setGameMode(GameType.SURVIVAL);
			})
			.thenIdle(5)
			.thenExecute(() -> {
				helper.assertTrue(stage.fight().boss() == him[0] && stage.fight().phase() == Phase.SHIELDED, "and it goes on where it was");
				stage.join(4, 4).setGameMode(GameType.CREATIVE);
				player.kill(level);
			})
			.thenIdle(5)
			.thenExecute(() -> {
				helper.assertTrue(stage.fight().phase() == Phase.WAITING && stage.fight().boss() != null && stage.fight().boss() != him[0], "a try still ends when everyone who fights is dead");
				helper.assertFalse(stage.fight().isTested(), "that was a real one");
				stage.fight().worshippers().getFirst().hurtServer(level, level.damageSources().generic(), 1);
			})
			.thenIdle(3)
			.thenExecute(() -> {
				helper.assertTrue(stage.fight().phase() == Phase.SHIELDED && stage.fight().isTested(), "one that starts with only creative there is a test");
				stage.done();
			});
	}

	/** Only what's placed while he's there counts, and he isn't there yet. */
	@GameTest(maxTicks = 100)
	public void whatWasBuiltBeforeHeAppearsIsSafe(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 50);
		HordeFight fight = new HordeFight(middle, GROUND);
		Arenas.Arena arena = new Arenas.Arena(middle, 1, fight);
		Arenas.get(level).add(arena);
		ServerPlayer player = player(level, Vec3.atBottomCenterOf(middle.offset(0, 0, -200)));
		place(player, middle.offset(4, 0, 0), Items.COBBLESTONE);
		JsonElement saved = Arenas.CODEC.encodeStart(JsonOps.INSTANCE, Arenas.get(level)).getOrThrow();
		boolean noted = saved.getAsJsonArray().asList().stream().map(JsonElement::getAsJsonObject)
			.anyMatch(one -> one.getAsJsonArray("middle").get(0).getAsInt() == middle.getX() && one.has("placed"));
		helper.assertFalse(noted, "it isn't one of the blocks he can break");
		leave(player);
		helper.succeed();
	}

	/** An arena where he's been beaten costs nothing while nobody is there. */
	@GameTest(maxTicks = 100)
	public void aBeatenArenaStaysUnloaded(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(60000, 150, 60000);
		HordeFight won = new HordeFight(middle, GROUND, 3, 0, true, List.of(), false, true, List.of(), List.of());
		helper.onEachTick(() -> {
			won.tick(level);
			// Right away, because the game drops a chunk again a moment after something looked at it.
			GROUND.circles().forEach(circle -> helper.assertFalse(level.isLoaded(middle.offset(circle.middle())), "looking for lanterns loaded " + circle));
		});
		helper.runAfterDelay(40, helper::succeed);
	}

	/** A save from before he could be fought again: a won fight is a beaten one, and whoever it lists is still owed their prizes. */
	@GameTest(maxTicks = 100)
	public void anOldWonSaveOwesItsPrizes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 45);
		JsonElement saved = JsonParser.parseString("[{\"middle\": [" + middle.getX() + ", " + middle.getY() + ", " + middle.getZ()
			+ "], \"seed\": 7, \"wave\": 3, \"health\": 0.0, \"won\": true, \"fought\": [[1, 2, 3, 4]]}]");
		Arenas.Arena arena = Arenas.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().at(Vec3.atCenterOf(middle)).orElseThrow();
		HordeFight fight = arena.fight();
		UUID winner = new UUID(1L << 32 | 2, 3L << 32 | 4);
		helper.assertTrue(fight.isBeaten() && fight.isOver(), "beaten and gone");
		helper.assertTrue(fight.fought().isEmpty() && fight.owed().stream().map(HordeFight.Owed::player).toList().equals(List.of(winner)), "owed, not " + fight.owed());
		Arenas.get(level).add(arena);
		ServerPlayer player = player(level, Vec3.atBottomCenterOf(middle), winner);
		helper.runAfterDelay(25, () -> {
			prizes(helper, player, 1);
			helper.assertTrue(fight.owed().isEmpty(), "only once");
			leave(player);
			helper.succeed();
		});
	}
}
