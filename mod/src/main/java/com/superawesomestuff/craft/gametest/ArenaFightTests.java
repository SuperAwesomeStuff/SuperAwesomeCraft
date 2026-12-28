package com.superawesomestuff.craft.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.stronghold.Arenas;
import com.superawesomestuff.craft.stronghold.Ground.Circle;
import com.superawesomestuff.craft.stronghold.Ground;
import com.superawesomestuff.craft.stronghold.HexCircle;
import com.superawesomestuff.craft.stronghold.HordeFight.Phase;
import com.superawesomestuff.craft.stronghold.HordeFight;
import com.superawesomestuff.craft.stronghold.HordeMobs;
import com.superawesomestuff.craft.stronghold.HordePiglin;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Cast;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import com.superawesomestuff.craft.stronghold.RaisedPiglin;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Run with {@code ./gradlew runGametest}. Covers the fight in the Nether (docs/season-1/nether-stronghold.md). Each test has
 * a place of its own far away, because the horde goes after every player in the whole arena.
 */
public class ArenaFightTests {
	private static final int HALF = 24;
	private static final Ground GROUND = new Ground(List.of(new Circle(new BlockPos(0, 0, 0), 3, new BlockPos(0, 0, 0)),
		new Circle(new BlockPos(14, 0, 0), 3, new BlockPos(14, 0, 0))), new BlockPos(0, 8, 0), new BlockPos(0, 6, -10), List.of(new BlockPos(0, 0, 20)), List.of(new BlockPos(20, 0, 15)), at -> at.getZ() > -10);

	/** A floor of glass, which has to survive everything he does. */
	static BlockPos floor(ServerLevel level, int place) {
		BlockPos middle = new BlockPos(20000 + place * 1000, 150, 20000);
		List<ChunkPos> chunks = ChunkPos.rangeClosed(ChunkPos.containing(middle), 2).toList();
		ArenaGallery.preload(level, chunks);
		chunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true));
		BlockPos.betweenClosed(middle.offset(-HALF, -1, -HALF), middle.offset(HALF, -1, HALF)).forEach(pos -> level.setBlock(pos, Blocks.GLASS.defaultBlockState(), Block.UPDATE_CLIENTS));
		return middle;
	}

	/** Like the game's own mock player, but in survival. Theirs is always in creative, and the fight leaves those alone. */
	public static ServerPlayer player(ServerLevel level, Vec3 at) {
		return player(level, at, UUID.randomUUID());
	}

	/** Someone in particular, to have them come back. */
	static ServerPlayer player(ServerLevel level, Vec3 at, UUID id) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(id, "arena-player"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		go(player, level, at);
		return player;
	}

	private static Vec3 at(BlockPos middle, double x, double z) {
		return Vec3.atBottomCenterOf(middle).add(x, 0, z);
	}

	static List<Entity> around(ServerLevel level, BlockPos middle) {
		return level.getEntitiesOfClass(Entity.class, new AABB(middle).inflate(60), e -> e instanceof Mob);
	}

	@GameTest(maxTicks = 1800)
	public void theWholeFight(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 0);
		HordeFight fight = new HordeFight(middle, GROUND);
		ServerPlayer player = player(level, at(middle, 0, -15));
		var golden = new ItemStack(Items.GOLDEN_HELMET);
		var hit = level.damageSources().playerAttack(player);
		int[] step = {0}, since = {0};
		boolean[] hurt = {false};
		Set<Cast> casts = EnumSet.noneOf(Cast.class);
		helper.onEachTick(() -> {
			if (step[0] > 0) {
				player.setHealth(20);
			}
			fight.tick(level);
			PiglinNecromancer boss = fight.boss();
			if (boss != null) {
				casts.add(boss.cast());
			}
			since[0]++;
			switch (step[0]) {
				// He and his worshippers are there, but nothing happens until someone steps into the yard. They wear gold from then on, and the horde has to go for them anyway.
				case 0 -> {
					hurt[0] |= player.getHealth() < 20;
					if (since[0] == 150) {
						helper.assertTrue(fight.phase() == Phase.WAITING && !hurt[0] && casts.equals(Set.of(Cast.NONE)), "quiet at first");
						helper.assertTrue(fight.worshippers().size() == 4 && around(level, middle).size() == 5, "only he and his worshippers, not " + around(level, middle));
						helper.assertTrue(boss.position().closerThan(Vec3.atBottomCenterOf(middle.offset(GROUND.waits())), 6), "he waits where they can see him, not at " + boss.position());
						helper.assertFalse(boss.hurtServer(level, hit, 50), "his shield is up already");
						player.setItemSlot(EquipmentSlot.HEAD, golden);
						go(player, level, at(middle, 0, -6));
						next(step, since);
					}
				}
				case 1, 4, 6 -> {
					int wave = step[0] == 1 ? 1 : step[0] == 4 ? 2 : 3;
					if (fight.phase() == Phase.SHIELDED && since[0] > 200 && fight.horde().stream().anyMatch(mob -> mob.getTarget() == player)) {
						helper.assertTrue(fight.wave() == wave, "wave " + wave + ", not " + fight.wave());
						helper.assertTrue(fight.worshippers().size() == 2 + wave * 2, "worshippers in wave " + wave + ": " + fight.worshippers().size());
						float before = boss.getHealth();
						helper.assertFalse(boss.hurtServer(level, hit, 50), "the shield stops a hit");
						helper.assertTrue(boss.getHealth() == before && boss.getY() > middle.getY() + 3, "unhurt, and in the air at " + boss.getY());
						fight.worshippers().forEach(mob -> mob.hurtServer(level, hit, 100));
						next(step, since);
					}
				}
				case 2, 5 -> {
					int wave = step[0] == 2 ? 1 : 2;
					if (since[0] == 40) {
						helper.assertTrue(fight.phase() == Phase.EXPOSED && boss.onGround(), "down on the ground");
						helper.assertTrue(boss.hurtServer(level, hit, 1000), "a hit lands now");
						helper.assertTrue(Math.abs(fight.health() - (3 - wave) / 3F) < 0.01, "one hit takes one third at most, " + fight.health());
					} else if (since[0] == 45) {
						helper.assertTrue(fight.phase() == Phase.WITHDRAWN && !boss.hurtServer(level, hit, 50), "out of reach until the next wave");
						fight.horde().forEach(mob -> mob.hurtServer(level, hit, 1000));
						next(step, since);
					}
				}
				// It stops when they leave, and goes on where it was.
				case 3 -> {
					if (fight.phase() == Phase.SHIELDED && fight.wave() == 2) {
						go(player, level, at(middle, 0, 400));
						player.setNoGravity(true);
						next(step, since);
						step[0] = 31;
					}
				}
				case 31 -> {
					if (since[0] == 5) {
						helper.assertTrue(fight.phase() == Phase.WAITING && around(level, middle).isEmpty(), "gone when nobody is there");
						helper.assertTrue(fight.wave() == 2 && Math.abs(fight.health() - 2 / 3F) < 0.01, "it remembers wave " + fight.wave() + " and " + fight.health());
						go(player, level, at(middle, 0, -6));
						next(step, since);
						step[0] = 4;
					}
				}
				case 7 -> {
					if (since[0] == 40) {
						boss.hurtServer(level, hit, 1000);
					} else if (since[0] == 45) {
						helper.assertTrue(fight.phase() == Phase.WON, "won, not " + fight.phase());
					} else if (since[0] == 80) {
						helper.assertTrue(around(level, middle).equals(List.of(boss)), "the horde fell with him");
					} else if (since[0] == 80 + PiglinNecromancer.DEATH) {
						helper.assertTrue(around(level, middle).isEmpty() && fight.boss() == null, "he went too");
						helper.assertTrue(whole(level, middle), "nothing broke the floor");
						SuperAwesomeCraft.LOGGER.info("Casts seen in the fight: {}", casts);
						helper.assertTrue(casts.size() >= 2, "he attacked, " + casts);
						leave(player);
						helper.succeed();
					}
				}
				default -> {
				}
			}
		});
	}

	/** Shooting a worshipper from up on the platform starts it too, and it's all gone again if they leave first. */
	@GameTest(maxTicks = 200)
	public void aShotFromAboveStartsIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 5);
		HordeFight fight = new HordeFight(middle, GROUND);
		ServerPlayer player = player(level, at(middle, 0, -15));
		int[] since = {0};
		helper.onEachTick(() -> {
			fight.tick(level);
			switch (since[0]++) {
				case 10 -> go(player, level, at(middle, 0, 400));
				case 15 -> {
					helper.assertTrue(around(level, middle).isEmpty() && fight.boss() == null, "gone when nobody is there");
					go(player, level, at(middle, 0, -15));
				}
				case 30 -> {
					helper.assertTrue(fight.phase() == Phase.WAITING && fight.worshippers().size() == 4, "back again");
					fight.worshippers().getFirst().hurtServer(level, level.damageSources().playerAttack(player), 1);
				}
				case 33 -> {
					helper.assertTrue(fight.phase() == Phase.SHIELDED && fight.worshippers().size() == 4, "the fight is on, with the same worshippers");
					helper.assertTrue(fight.boss().position().closerThan(Vec3.atBottomCenterOf(middle.offset(GROUND.seat())), 6), "he took his seat");
					leave(player);
					helper.succeed();
				}
				default -> {
				}
			}
		});
	}

	private static boolean whole(ServerLevel level, BlockPos middle) {
		return BlockPos.betweenClosedStream(middle.offset(-HALF, -1, -HALF), middle.offset(HALF, -1, HALF)).allMatch(pos -> level.getBlockState(pos).is(Blocks.GLASS));
	}

	/** Places a block the way a player does: with the item, on top of what's under it. */
	static void place(ServerPlayer player, BlockPos at, Item item) {
		ServerLevel level = player.level();
		BlockPos under = at.below();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(under).add(0, 0.5, 0), Direction.UP, under, false));
		if (!level.getBlockState(at).is(Block.byItem(item))) {
			throw new AssertionError("Couldn't place " + item + " at " + at);
		}
	}

	static void go(ServerPlayer player, ServerLevel level, Vec3 at) {
		player.teleportTo(level, at.x, at.y, at.z, Set.of(), 0, 0, true);
	}

	private static void next(int[] step, int[] since) {
		step[0]++;
		since[0] = 0;
	}

	public static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	/**
	 * The hex and the beam hurt whoever stands still, and miss whoever moves on in time. The hex also breaks what players built, wherever
	 * they are, but not the arena itself or a barrel.
	 */
	@GameTest(maxTicks = 1200)
	public void hisAttacksLand(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 1);
		HordeFight fight = new HordeFight(middle, new Ground(GROUND.circles(), GROUND.seat(), GROUND.waits(), GROUND.entrances(), List.of(), at -> true));
		ServerPlayer player = player(level, at(middle, 0, -8));
		// Enough to live through a hex that does too much.
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
		var hit = level.damageSources().playerAttack(player);
		record Try(Cast cast, boolean moves) {
		}
		List<Try> tries = List.of(new Try(Cast.HEX, false), new Try(Cast.HEX, true), new Try(Cast.BEAM, false), new Try(Cast.BEAM, true));
		BlockPos wall = middle.offset(-9, 0, 9), barrel = wall.above(2);
		int[] step = {-1}, since = {0};
		float[] lost = {0};
		// In an arena, so that it counts what players place. The arena ticks it.
		Arenas.get(level).add(new Arenas.Arena(middle, 1, fight));
		helper.onEachTick(() -> {
			since[0]++;
			PiglinNecromancer boss = fight.boss();
			fight.horde().forEach(Entity::discard);
			if (boss == null || step[0] == tries.size()) {
				return;
			}
			if (step[0] == -1) {
				fight.worshippers().forEach(mob -> mob.hurtServer(level, hit, 100));
				if (fight.phase() == Phase.EXPOSED && boss.stance() == PiglinNecromancer.Stance.FIGHTING) {
					place(player, wall, Items.COBBLESTONE);
					place(player, wall.above(), Items.OBSIDIAN);
					place(player, barrel, Items.BARREL);
					step[0] = 0;
					since[0] = 0;
				}
				return;
			}
			Try now = tries.get(step[0]);
			String what = now + " (" + step[0] + ")";
			// He has to have looked round first.
			int start = step[0] == 0 ? 90 : 25;
			if (since[0] < start) {
				boss.test(Cast.NONE, player);
				if (since[0] == start - 10) {
					go(player, level, at(middle, 0, -8));
				}
				player.setHealth(40);
				lost[0] = 0;
				return;
			}
			lost[0] = Math.max(lost[0], 40 - player.getHealth());
			player.setHealth(40);
			if (since[0] == start) {
				boss.test(now.cast, player);
			}
			// The hex lands where they are once he has cast it, and the beam where they were when he started.
			if (now.moves && since[0] == start + now.cast.windUp / 2 && now.cast == Cast.BEAM || now.moves && since[0] == start + now.cast.windUp + 6 && now.cast == Cast.HEX) {
				go(player, level, player.position().add(player.getX() > boss.getX() ? 7 : -7, 0, 0));
			} else if (now.moves && now.cast == Cast.BEAM && since[0] > start + now.cast.windUp / 2) {
				// The beam comes after them, so they have to keep walking.
				player.setPos(player.position().add(player.getX() > boss.getX() ? 0.2 : -0.2, 0, 0));
			}
			if (since[0] == start + now.cast.windUp + HexCircle.FUSE + 15) {
				// His piglins hit players harder than vanilla's would, but he doesn't.
				helper.assertValueEqual(lost[0], now.moves ? 0F : now.cast == Cast.HEX ? 14F : 3F, "damage from " + what);
				if (step[0] == 0) {
					helper.assertTrue(level.getBlockState(wall).isAir() && level.getBlockState(wall.above()).isAir(), "the hex goes for what they built");
					helper.assertTrue(level.getBlockState(barrel).is(Blocks.BARREL), "a barrel stays");
				}
				step[0]++;
				since[0] = 0;
				if (step[0] == tries.size()) {
					helper.assertTrue(whole(level, middle), "the floor is still whole");
					leave(player);
					helper.succeed();
				}
			}
		});
	}

	/** Whoever aims at any part of his body hits it, from his shoulders to the top of his hood, but not the air beside or above him. */
	@GameTest
	public void hisHitboxFitsHisBody(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		PiglinNecromancer boss = new PiglinNecromancer(HordeMobs.NECROMANCER, level);
		boss.setNoAi(true);
		boss.snapTo(helper.absoluteVec(new Vec3(3.5, 1, 4.5)));
		level.addFreshEntity(boss);
		ServerPlayer player = player(level, helper.absoluteVec(new Vec3(3.5, 1, 1.5)));
		record Aim(String at, double side, double up, boolean hits) {
		}
		for (Aim aim : List.of(new Aim("his chest", 0, 1.5, true), new Aim("his left shoulder", 0.6, 1.8, true), new Aim("his right shoulder", -0.6, 1.8, true),
			new Aim("the top of his hood", 0, 2.8, true), new Aim("the air beside him", 1, 1.8, false), new Aim("the air above him", 0, 3.4, false))) {
			player.lookAt(EntityAnchorArgument.Anchor.EYES, boss.position().add(aim.side, aim.up, 0));
			HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, boss::equals, 6);
			helper.assertValueEqual(hit.getType() == HitResult.Type.ENTITY, aim.hits, "hits when aimed at " + aim.at);
		}
		leave(player);
		boss.discard();
		helper.succeed();
	}

	/**
	 * In the last wave he fires three beams in a row. The first goes where they are, and the rest ahead of whoever keeps running.
	 * Each then drags after them, so it reaches somebody who only just stepped aside.
	 */
	@GameTest(maxTicks = 900)
	public void hisBeamsLeadAndFollow(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 3);
		HordeFight fight = new HordeFight(middle, new Ground(GROUND.circles(), GROUND.seat(), GROUND.waits(), GROUND.entrances(), List.of(), at -> true));
		fight.reset(3);
		ServerPlayer player = player(level, at(middle, -10, -12));
		var hit = level.damageSources().playerAttack(player);
		int[] since = {-1}, shot = {-1};
		double[] x = {0};
		boolean[] hurt = {false};
		List<Double> ahead = new ArrayList<>();
		helper.onEachTick(() -> {
			fight.tick(level);
			PiglinNecromancer boss = fight.boss();
			fight.horde().forEach(Entity::discard);
			hurt[0] |= player.getHealth() < 20;
			player.setHealth(20);
			if (boss == null) {
				return;
			}
			if (since[0] < 0) {
				fight.worshippers().forEach(mob -> mob.hurtServer(level, hit, 100));
				boss.test(Cast.NONE, player);
				if (fight.phase() == Phase.EXPOSED && boss.stance() == PiglinNecromancer.Stance.FIGHTING) {
					since[0] = 0;
					x[0] = -10;
				}
				return;
			}
			int now = since[0]++;
			if (now < 200) {
				// Running past him in a straight line, a little faster than walking.
				if (now == 20) {
					boss.test(Cast.BEAM, player);
				}
				x[0] += 0.13;
				player.setPos(at(middle, x[0], -12));
				if (boss.cast() == Cast.BEAM && boss.shot() != shot[0]) {
					shot[0] = boss.shot();
					Vec3 from = boss.getEyePosition(), way = boss.beamEnds().getFirst().subtract(from);
					ahead.add(from.x + way.x * (player.getZ() - from.z) / way.z - player.getX());
				}
			} else if (now == 200) {
				helper.assertTrue(ahead.size() == 3, "three beams, not " + ahead);
				helper.assertTrue(Math.abs(ahead.get(0)) < 1 && ahead.get(1) > 1.5 && ahead.get(2) > 1.5, "the first at them and the others ahead of them: " + ahead);
				go(player, level, at(middle, boss.getX() - middle.getX(), -12));
			} else if (now < 260) {
				boss.test(Cast.NONE, player);
			} else if (now == 260) {
				boss.test(Cast.BEAM, player);
			} else if (now == 285) {
				hurt[0] = false;
				go(player, level, player.position().add(4, 0, 0));
			} else if (now == 260 + Cast.BEAM.windUp + 3) {
				helper.assertFalse(hurt[0], "four blocks is far enough at first");
			} else if (now == 260 + Cast.BEAM.windUp + Cast.BEAM.lasts) {
				helper.assertTrue(hurt[0], "it reached them in the end");
				helper.assertTrue(whole(level, middle), "the floor is still whole");
				leave(player);
				helper.succeed();
			}
		});
	}

	/**
	 * He dies in the middle of one last hex that grows and grows. It hurts whoever stays more than anything else he does, and breaks
	 * what players built, but someone who starts running a second after he casts it gets away. His beams only go up. Starting the
	 * fight over stops all of it.
	 */
	@GameTest(maxTicks = 700)
	public void hisDeathIsOneLastHex(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 4);
		HordeFight fight = new HordeFight(middle, new Ground(GROUND.circles(), GROUND.seat(), GROUND.waits(), GROUND.entrances(), List.of(), at -> true));
		fight.reset(3);
		// Somewhere to run to.
		BlockPos.betweenClosed(middle.offset(-44, -1, -1), middle.offset(-HALF - 1, -1, 1)).forEach(pos -> level.setBlock(pos, Blocks.GLASS.defaultBlockState(), Block.UPDATE_CLIENTS));
		ServerPlayer stays = player(level, at(middle, 3, 0)), runs = player(level, at(middle, -3, 0));
		for (ServerPlayer player : List.of(stays, runs)) {
			player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
		}
		var hit = level.damageSources().playerAttack(stays);
		BlockPos wall = middle.offset(0, 0, 12);
		int[] since = {-1};
		Set<Double> beams = new HashSet<>();
		Arenas.get(level).add(new Arenas.Arena(middle, 1, fight));
		helper.onEachTick(() -> {
			PiglinNecromancer boss = fight.boss();
			fight.horde().forEach(Entity::discard);
			if (since[0] < 0) {
				stays.setHealth(100);
				runs.setHealth(100);
				if (boss == null) {
					return;
				}
				boss.test(Cast.NONE, stays);
				fight.worshippers().forEach(mob -> mob.hurtServer(level, hit, 100));
				// He comes down in the middle, and has looked round for what they built by then.
				if (fight.phase() == Phase.EXPOSED && boss.stance() == PiglinNecromancer.Stance.FIGHTING) {
					place(stays, wall, Items.COBBLESTONE);
					go(stays, level, at(middle, 3, 0));
					go(runs, level, at(middle, -3, 0));
					boss.hurtServer(level, hit, 1000);
					since[0] = 0;
				}
				return;
			}
			int now = ++since[0], blast = PiglinNecromancer.LAST_HEX + HexCircle.LAST_FUSE;
			if (now < 400) {
				if (boss != null) {
					boss.skyBeams(0).forEach(beam -> {
						helper.assertTrue(beam.to().y > beam.from().y + 3, "a beam that goes up, not from " + beam.from() + " to " + beam.to());
						beams.add(now - (double) beam.ticks());
					});
				}
				if (now > PiglinNecromancer.LAST_HEX + 20 && runs.getX() > middle.getX() - 42) {
					runs.setPos(runs.position().add(-0.28, 0, 0));
				}
				if (now == blast - 5) {
					helper.assertTrue(fight.phase() == Phase.WON, "won already");
					helper.assertTrue(stays.getHealth() == 100 && runs.getHealth() == 100, "nothing hurts anyone until it goes off");
					helper.assertTrue(level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(10)).size() == 1, "one hex");
				} else if (now == blast + 5) {
					float lost = 100 - stays.getHealth();
					SuperAwesomeCraft.LOGGER.info("His last hex took {} health, after {} beams", lost, beams.size());
					// Tests run on Easy, where any other hex takes 8.
					helper.assertTrue(lost > 10, "it only took " + lost);
					helper.assertTrue(runs.getHealth() == 100, "whoever ran in time is fine");
					helper.assertTrue(beams.size() > 10, "only " + beams.size() + " beams");
					helper.assertTrue(level.getBlockState(wall).isAir(), "it breaks what they built");
					List<BlockPos> holes = BlockPos.betweenClosedStream(middle.offset(-HALF, -1, -HALF), middle.offset(HALF, -1, HALF)).filter(pos -> !level.getBlockState(pos).is(Blocks.GLASS)).map(BlockPos::immutable).toList();
					helper.assertTrue(holes.isEmpty(), "it breaks nothing else, but there's " + (holes.isEmpty() ? "" : level.getBlockState(holes.getFirst()) + " at " + holes.getFirst().subtract(middle)) + " and " + holes.size() + " in all");
				} else if (now == blast + 30) {
					helper.assertTrue(fight.boss() == null && level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(10)).isEmpty(), "all gone");
					fight.reset(3);
					// Winning built a way home here, which would be in the way of his beams.
					BlockPos.betweenClosed(middle.offset(-5, 1, -3), middle.offset(5, 24, 7)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
				} else if (now == blast + 60) {
					boss.kill(level);
				} else if (now == blast + 60 + PiglinNecromancer.LAST_HEX + 10) {
					helper.assertTrue(level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(20)).size() == 1, "he casts it from his seat too");
					fight.reset(1);
				} else if (now == blast + 60 + PiglinNecromancer.LAST_HEX + 13) {
					helper.assertTrue(level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(20)).isEmpty() && !boss.isDeadOrDying() && fight.wave() == 1, "starting over stops it");
					leave(stays);
					leave(runs);
					helper.succeed();
				}
			}
		});
	}

	/**
	 * Someone who goes home while he casts at them is left alone, and the hex goes for whoever is still there. If he and the last player
	 * die at once, that still counts as a win. Nothing carries him off.
	 */
	@GameTest(maxTicks = 300)
	public void heLetsGoOfWhoeverLeaves(GameTestHelper helper) {
		ServerLevel level = helper.getLevel(), nether = level.getServer().getLevel(Level.NETHER);
		BlockPos middle = floor(level, 6);
		HordeFight fight = new HordeFight(middle, new Ground(GROUND.circles(), GROUND.seat(), GROUND.waits(), GROUND.entrances(), List.of(), at -> true));
		ServerPlayer leaves = player(level, at(middle, 6, 0)), stays = player(level, at(middle, -6, 0));
		// Far from the fight, and nowhere anyone has been.
		Vec3 home = at(middle, 500, 3000);
		int[] now = {0};
		helper.onEachTick(() -> {
			stays.setHealth(20);
			fight.tick(level);
			PiglinNecromancer boss = fight.boss();
			fight.horde().forEach(Entity::discard);
			switch (++now[0]) {
				case 10 -> {
					Boat boat = new Boat(EntityTypes.OAK_BOAT, level, () -> Items.OAK_BOAT);
					boat.snapTo(boss.position());
					level.addFreshEntity(boat);
					helper.assertFalse(boss.startRiding(boat), "he doesn't ride in boats");
					helper.assertFalse(boss.canUsePortal(true), "he doesn't go through portals");
					boat.discard();
					boss.test(Cast.HEX, leaves);
				}
				case 15 -> go(leaves, nether, home);
				case 28 -> go(leaves, level, at(middle, 6, 0));
				case 29 -> {
					// This time they leave between the fight's tick and his. The dead get up near someone, but not near them.
					go(leaves, nether, home);
					for (int i = 0; i < 20; i++) {
						boss.test(Cast.RAISE, stays);
					}
				}
				case 30 -> {
					List<HexCircle> hexes = level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(20));
					helper.assertTrue(hexes.size() == 1 && hexes.getFirst().position().closerThan(stays.position(), 3), "his hex goes for whoever is still there, not " + hexes);
					helper.assertFalse(level.hasChunk(Mth.floor(home.x) >> 4, Mth.floor(home.z) >> 4), "he looked for them at home");
					helper.assertTrue(fight.skipToLastHit(level), "someone is there");
				}
				case 60 -> {
					boss.hurtServer(level, level.damageSources().playerAttack(stays), 1);
					stays.setHealth(0);
				}
				case 62 -> {
					helper.assertTrue(fight.phase() == Phase.WON && fight.fought().contains(stays.getUUID()), "he died, so it's won, not " + fight.phase());
					fight.reset(1);
					leave(leaves);
					leave(stays);
					helper.succeed();
				}
				default -> {
				}
			}
		});
	}

	/** The ones on the towers shoot at the portal, however far that is. No hit knocks them off, but they join the rest once their floor is gone. */
	@GameTest(maxTicks = 800)
	public void theWatchShootsFromFarAway(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = floor(level, 2);
		BlockPos post = new BlockPos(20, 6, 15);
		level.setBlock(middle.offset(post).below(), Blocks.GLASS.defaultBlockState(), Block.UPDATE_CLIENTS);
		HordeFight fight = new HordeFight(middle, new Ground(GROUND.circles(), GROUND.seat(), GROUND.waits(), GROUND.entrances(), List.of(post), at -> true));
		ServerPlayer player = player(level, at(middle, -8, -8));
		boolean[] shot = {false};
		int[] since = {0};
		helper.onEachTick(() -> {
			player.setHealth(20);
			player.setDeltaMovement(Vec3.ZERO);
			fight.tick(level);
			fight.horde().stream().filter(mob -> mob instanceof HordePiglin piglin && piglin.getMainHandItem().is(Items.GOLDEN_SWORD)).forEach(Entity::discard);
			if (fight.boss() != null) {
				fight.boss().test(Cast.NONE, player);
			}
			if (!shot[0]) {
				helper.assertTrue(fight.watch().size() == 1 || fight.boss() == null, "one on the only tower, not " + fight.watch().size());
				shot[0] = player.getLastDamageSource() != null && player.getLastDamageSource().getDirectEntity() instanceof AbstractArrow;
			} else if (since[0]++ == 0) {
				HordePiglin piglin = fight.watch().getFirst();
				piglin.hurtServer(level, level.damageSources().playerAttack(player), 1);
				level.explode(null, piglin.getX() + 1.5, piglin.getY(), piglin.getZ(), 1, Level.ExplosionInteraction.NONE);
				piglin.push(3, 0.5, 0);
			} else if (since[0] == 10) {
				HordePiglin piglin = fight.watch().getFirst();
				helper.assertTrue(piglin.position().closerThan(Vec3.atBottomCenterOf(middle.offset(post)), 0.6), "still on its tower, not at " + piglin.position());
				level.setBlock(middle.offset(post).below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			} else if (since[0] == 20) {
				helper.assertTrue(fight.watch().isEmpty() && !fight.horde().isEmpty(), "it joined the others");
				leave(player);
				helper.succeed();
			}
		});
	}

	/**
	 * In the real arena: the signs beside the portal work, the horde can walk to you from every stair, the towers look down on the
	 * portal but not into the yard, and the chests have loot.
	 */
	@GameTest(maxTicks = 2400)
	public void theIslandCanBePlayed(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		BlockPos middle = ArenaGallery.middle(0);
		ArenaGallery.build(nether, 0);
		ArenaGallery.build(nether, 1);
		ServerPlayer player = player(nether, Vec3.atBottomCenterOf(middle.offset(Island.ARRIVAL)));
		click(nether, player, middle.offset(Island.ARRIVAL).offset(2, 0, 2));
		helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD) && player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "the iron sign gives iron");

		click(nether, player, middle.offset(Island.ARRIVAL).offset(-4, 0, 2));
		helper.assertTrue(Arenas.get(nether).at(Vec3.atCenterOf(middle)).orElseThrow().fight().wave() == 3, "a sign skips to wave 3");

		int visible = 0, spots = 0, inYard = 0, yard = 0, his = 0;
		Vec3 seat = Vec3.atBottomCenterOf(middle.offset(Island.GROUND.seat()));
		for (int x = -30; x <= 30; x += 2) {
			for (int z = -30; z <= 30; z += 2) {
				double out = Math.hypot(x, z);
				boolean onPortal = out < 8;
				if (!onPortal && (out < 13 || out > 30)) {
					continue;
				}
				Vec3 at = HordeFight.stand(nether, Vec3.atBottomCenterOf(middle.offset(x, onPortal ? 8 : 0, z)));
				boolean seen = Island.GROUND.posts().stream().anyMatch(post -> {
					Vec3 eye = Vec3.atBottomCenterOf(middle.offset(post)).add(0, 1.79, 0);
					return nether.clip(new ClipContext(eye, at.add(0, 1.62, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
				});
				spots += onPortal ? 1 : 0;
				visible += onPortal && seen ? 1 : 0;
				yard += onPortal ? 0 : 1;
				inYard += !onPortal && seen ? 1 : 0;
				player.setPos(at);
				Vec3 eye = PiglinNecromancer.lean(nether, seat, player).add(0, 2, 0);
				his += !onPortal && nether.clip(new ClipContext(eye, player.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS ? 1 : 0;
			}
		}
		SuperAwesomeCraft.LOGGER.info("Arena towers see {} of {} spots by the portal and {} of {} in the yard", visible, spots, inYard, yard);
		helper.assertTrue(visible > spots * 0.7 && inYard < yard * 0.1, "the towers see " + visible + " of " + spots + " spots by the portal and " + inYard + " of " + yard + " in the yard");

		SuperAwesomeCraft.LOGGER.info("He sees {} of {} spots in the yard from his seat", his, yard);
		helper.assertTrue(his > yard * 0.7, "from his seat he sees only " + his + " of " + yard + " spots in the yard");

		List<BlockPos> targets = new ArrayList<>(List.of(Island.ARRIVAL));
		Island.GROUND.circles().forEach(circle -> targets.add(circle.landing()));
		StringBuilder stuck = new StringBuilder();
		for (BlockPos entrance : Island.GROUND.entrances()) {
			for (BlockPos target : targets) {
				Mob piglin = HordeMobs.PIGLIN.create(nether, EntitySpawnReason.COMMAND);
				Vec3 at = HordeFight.stand(nether, Vec3.atBottomCenterOf(middle.offset(entrance)));
				// Far off, it only plans most of the way, and the rest once it is closer.
				BlockPos end = null;
				for (int plan = 0; plan < 4 && (end == null || end.distManhattan(middle.offset(target)) > 3); plan++) {
					piglin.snapTo(at);
					piglin.setOnGround(true);
					Path path = piglin.getNavigation().createPath(middle.offset(target), 1);
					if (path == null) {
						break;
					}
					end = path.getEndNode().asBlockPos();
					at = Vec3.atBottomCenterOf(end);
				}
				if (end == null || end.distManhattan(middle.offset(target)) > 3) {
					stuck.append("\nfrom ").append(entrance).append(" to ").append(target).append(", stopped at ").append(end == null ? null : end.subtract(middle));
				}
			}
		}
		helper.assertTrue(stuck.isEmpty(), "piglins can't get" + stuck);

		// Nothing of the arena may be lost or changed on the way into the world. Signs stand where it has nothing.
		long seed = Arenas.get(nether).at(Vec3.atCenterOf(middle)).orElseThrow().seed();
		List<String> differ = BlockPos.betweenClosedStream(middle.offset(-60, -12, -60), middle.offset(60, 40, 60)).filter(pos -> {
			Block old = Island.blockAt(seed, pos.subtract(middle));
			return old != null && !nether.getBlockState(pos).is(old) && !nether.getBlockState(pos).hasBlockEntity();
		}).map(pos -> pos.subtract(middle) + " is " + nether.getBlockState(pos)).toList();
		helper.assertTrue(differ.isEmpty(), differ.size() + " blocks differ: " + differ.stream().limit(5).toList());

		long loot = BlockPos.betweenClosedStream(middle.offset(-34, -10, -34), middle.offset(34, 2, 34))
			.filter(pos -> nether.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null).count();
		helper.assertTrue(loot >= 11, "only " + loot + " chests with loot");

		go(player, nether, Vec3.atBottomCenterOf(middle.offset(Island.ARRIVAL)));
		click(nether, player, middle.offset(Island.ARRIVAL).offset(-2, 0, 2));
		helper.assertTrue(player.blockPosition().getX() != middle.getX() && Arenas.get(nether).all().stream().anyMatch(arena -> player.distanceToSqr(arena.arrival()) < 1), "the next sign goes to another arena, not " + player.position());
		leave(player);
		helper.succeed();
	}

	/** None of the Nether's own monsters appear in or around the arena, and as many as ever do further out. */
	@GameTest(maxTicks = 600)
	public void onlyTheHordeIsInTheArena(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		BlockPos middle = new BlockPos(-3000, Island.FLOOR, 0), outside = middle.offset(300, 0, 0);
		Arenas.get(nether).add(middle, 1);
		List<BlockPos> places = List.of(middle, outside);
		ServerPlayer[] players = new ServerPlayer[2];
		for (int i = 0; i < 2; i++) {
			BlockPos at = places.get(i);
			ArenaGallery.preload(nether, ChunkPos.rangeClosed(ChunkPos.containing(at), 3).toList());
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					nether.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
				}
			}
			BlockPos.betweenClosed(at.offset(-30, -1, -30), at.offset(30, 20, 30)).forEach(pos ->
				nether.setBlock(pos, (pos.getY() < at.getY() ? Blocks.NETHERRACK : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS));
			players[i] = player(nether, Vec3.atBottomCenterOf(at.offset(0, 0, 60)));
			// The fight leaves creative players alone, but monsters appear round them as they do round anyone.
			players[i].setGameMode(GameType.CREATIVE);
			players[i].setNoGravity(true);
		}
		helper.runAfterDelay(100, () -> {
			int[] appeared = new int[2];
			for (int i = 0; i < 2; i++) {
				BlockPos from = places.get(i);
				for (int tries = 0; tries < 600; tries++) {
					BlockPos at = from.offset(nether.getRandom().nextInt(50) - 25, 0, nether.getRandom().nextInt(50) - 25);
					NaturalSpawner.spawnCategoryForPosition(MobCategory.MONSTER, nether, at);
				}
				List<Mob> mobs = nether.getEntitiesOfClass(Mob.class, new AABB(from).inflate(60), mob -> mob.getType().getCategory() == MobCategory.MONSTER
					&& !(mob instanceof PiglinNecromancer) && !(mob instanceof RaisedPiglin));
				appeared[i] = mobs.size();
				mobs.forEach(Entity::discard);
				leave(players[i]);
			}
			SuperAwesomeCraft.LOGGER.info("Arena spawns: {} inside, {} outside", appeared[0], appeared[1]);
			helper.assertTrue(appeared[0] == 0 && appeared[1] > 0, "monsters that appeared by themselves: " + appeared[0] + " inside, " + appeared[1] + " outside");
			helper.succeed();
		});
	}

	/** Saving and loading keeps the arena, the wave and his health. */
	@GameTest
	public void aSavedFightGoesOn(GameTestHelper helper) {
		JsonElement saved = JsonParser.parseString("[{\"middle\": [800, 44, 0], \"seed\": 7, \"wave\": 2, \"health\": 0.5, \"won\": false}]");
		Arenas arenas = Arenas.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
		HordeFight fight = arenas.at(new Vec3(810, 45, 5)).orElseThrow().fight();
		helper.assertTrue(fight.wave() == 2 && fight.health() == 0.5F && fight.phase() == Phase.WAITING, "wave 2 at half health");
		helper.assertTrue(Arenas.CODEC.encodeStart(JsonOps.INSTANCE, arenas).getOrThrow().equals(saved), "saved the same way again");
		helper.succeed();
	}

	private static void click(ServerLevel level, ServerPlayer player, BlockPos sign) {
		((SignBlockEntity) level.getBlockEntity(sign)).executeClickCommandsIfPresent(level, player, sign, SignTextSlot.FRONT);
	}
}
