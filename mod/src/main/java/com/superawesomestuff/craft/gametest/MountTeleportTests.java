package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.mount.MountTeleport;
import com.superawesomestuff.craft.teleport.Teleportation;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Run with {@code ./gradlew runGametest}. Covers mounts coming along on an Ender Pearl or a Potion of Teleportation
 * (docs/season-1/getting-around/README.md#horses-donkeys-and-mules).
 */
public class MountTeleportTests {
	private static final Vec3 START = new Vec3(1.5, 1, 1.5);
	private static final Vec3 THERE = new Vec3(5.5, 1, 5.5);

	private static ServerPlayer survivor(GameTestHelper helper, String name, Vec3 at) {
		var server = helper.getLevel().getServer();
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
			new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 spot = helper.absoluteVec(at);
		player.snapTo(spot.x, spot.y, spot.z);
		return player;
	}

	private static void leave(GameTestHelper helper, ServerPlayer... players) {
		for (ServerPlayer player : players) {
			Entity vehicle = player.getVehicle();
			player.stopRiding();
			if (vehicle != null) {
				vehicle.discard();
			}
			Teleportation.select(player, null);
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}

	private static <T extends Entity> T vehicle(GameTestHelper helper, EntityType<T> type, ServerPlayer... riders) {
		T vehicle = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Vec3 spot = helper.absoluteVec(START);
		vehicle.snapTo(spot.x, spot.y, spot.z);
		if (vehicle instanceof AbstractHorse horse) {
			// A wild one throws its rider off now and then.
			horse.setTamed(true);
		}
		helper.getLevel().addFreshEntity(vehicle);
		for (ServerPlayer rider : riders) {
			helper.assertTrue(rider.startRiding(vehicle, true, false), "the rider should get on");
		}
		return vehicle;
	}

	private static void floor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	private static void drinkTo(ServerPlayer player, ServerPlayer friend) {
		Teleportation.select(player, new Teleportation.Selection(false, friend.getUUID()));
		Teleportation.teleport(player);
	}

	/** Everything the mount and its riders take up. */
	private static AABB bounds(Entity mount) {
		return mount.getSelfAndPassengers().map(Entity::getBoundingBox).reduce(AABB::minmax).orElseThrow();
	}

	@GameTest
	public void anEnderPearlBringsTheMount(GameTestHelper helper) {
		floor(helper);
		ServerPlayer rider = survivor(helper, "mount-pearl", START);
		var horse = vehicle(helper, EntityTypes.HORSE, rider);
		horse.setYRot(30);
		rider.setYRot(75);
		float health = horse.getHealth();
		// Until their client says it's ready, nothing hurts a player.
		rider.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		rider.setPortalCooldown(100);
		ThrownEnderpearl pearl = new ThrownEnderpearl(helper.getLevel(), rider, new ItemStack(Items.ENDER_PEARL));
		Vec3 over = helper.absoluteVec(THERE.add(0, 2, 0));
		pearl.snapTo(over.x, over.y, over.z);
		pearl.setDeltaMovement(0, -0.5, 0);
		helper.getLevel().addFreshEntity(pearl);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(pearl.isRemoved(), "the pearl hasn't landed yet"))
			.thenExecute(() -> {
				Vec3 there = helper.absoluteVec(THERE);
				helper.assertTrue(rider.getVehicle() == horse, "the rider should still be on the horse");
				helper.assertTrue(Math.hypot(horse.getX() - there.x, horse.getZ() - there.z) < 0.01, "the horse should be where the pearl landed");
				helper.assertTrue(Math.hypot(rider.getX() - there.x, rider.getZ() - there.z) < 1, "and so should the rider");
				helper.assertTrue(rider.getHealth() == rider.getMaxHealth() - 5, "a pearl still hurts the thrower");
				helper.assertTrue(horse.getHealth() == health, "but not the horse");
				helper.assertTrue(horse.isOnPortalCooldown(), "if the thrower can't enter a portal yet, neither can the horse");
				leave(helper, rider);
			}).thenSucceed();
	}

	@GameTest
	public void thePotionBringsTheMountToAFriend(GameTestHelper helper) {
		floor(helper);
		ServerPlayer rider = survivor(helper, "mount-friend-a", START);
		ServerPlayer friend = survivor(helper, "mount-friend-b", THERE);
		var horse = vehicle(helper, EntityTypes.HORSE, rider);
		horse.setYRot(30);
		rider.setYRot(75);
		drinkTo(rider, friend);
		helper.assertTrue(rider.getVehicle() == horse, "the rider should still be on the horse");
		helper.assertTrue(horse.position().distanceTo(friend.position()) < 0.01, "the horse should be where the friend is");
		helper.assertTrue(Math.abs(rider.getYRot() - 75) < 0.01, "the rider should still look the same way, not " + rider.getYRot());
		leave(helper, rider, friend);
		helper.succeed();
	}

	@GameTest
	public void thePotionBringsTheMountHomeFromTheNether(GameTestHelper helper) {
		ServerPlayer rider = survivor(helper, "mount-home", START);
		var horse = vehicle(helper, EntityTypes.HORSE, rider);
		horse.setHealth(7);
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		horse.teleport(new TeleportTransition(nether, new Vec3(0.5, 100, 0.5), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
		helper.assertTrue(rider.level() == nether && rider.isPassenger(), "the test should start on a horse in the Nether");
		Entity before = rider.getVehicle();
		Teleportation.select(rider, Teleportation.Selection.HOME);
		Teleportation.teleport(rider);
		helper.assertTrue(rider.level() == helper.getLevel(), "the rider should be home");
		helper.assertTrue(rider.getVehicle() instanceof Horse now && now.level() == helper.getLevel()
			&& now.getHealth() == 7, "on the same horse, not " + rider.getVehicle());
		helper.assertTrue(before.isRemoved(), "which shouldn't also be left in the Nether");
		leave(helper, rider);
		helper.succeed();
	}

	@GameTest
	public void aMountThatDoesntFitStaysBehind(GameTestHelper helper) {
		floor(helper);
		for (BlockPos pos : BlockPos.betweenClosed(3, 3, 3, 7, 3, 7)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		ServerPlayer rider = survivor(helper, "mount-low-a", START);
		ServerPlayer friend = survivor(helper, "mount-low-b", THERE);
		var horse = vehicle(helper, EntityTypes.HORSE, rider);
		drinkTo(rider, friend);
		helper.assertFalse(rider.isPassenger(), "under a ceiling 2 blocks up, the rider should arrive on foot");
		helper.assertTrue(rider.position().distanceTo(friend.position()) < 0.01, "where the friend is");
		helper.assertTrue(horse.position().distanceTo(helper.absoluteVec(START)) < 0.01, "and the horse should stay where it was");
		horse.discard();
		leave(helper, rider, friend);
		helper.succeed();
	}

	@GameTest
	public void onlyTheFrontRiderBringsTheMount(GameTestHelper helper) {
		floor(helper);
		ServerPlayer front = survivor(helper, "mount-front", START);
		ServerPlayer back = survivor(helper, "mount-back", START);
		ServerPlayer friend = survivor(helper, "mount-camel", THERE);
		var camel = vehicle(helper, EntityTypes.CAMEL, front, back);
		drinkTo(back, friend);
		helper.assertTrue(back.position().distanceTo(friend.position()) < 0.01 && !back.isPassenger(), "whoever sits behind should go alone");
		helper.assertTrue(front.getVehicle() == camel && camel.position().distanceTo(helper.absoluteVec(START)) < 0.01, "without taking the camel");
		back.startRiding(camel, true, false);
		drinkTo(front, friend);
		helper.assertTrue(camel.position().distanceTo(friend.position()) < 0.01, "the front rider should bring the camel");
		helper.assertTrue(camel.getPassengers().equals(List.of(front, back)), "with both of them on it");
		leave(helper, front, back, friend);
		helper.succeed();
	}

	@GameTest
	public void boatsStayBehind(GameTestHelper helper) {
		floor(helper);
		ServerPlayer rider = survivor(helper, "mount-boat-a", START);
		ServerPlayer friend = survivor(helper, "mount-boat-b", THERE);
		var boat = vehicle(helper, EntityTypes.OAK_BOAT, rider);
		drinkTo(rider, friend);
		helper.assertTrue(!rider.isPassenger() && rider.position().distanceTo(friend.position()) < 0.01, "the rider should go alone");
		helper.assertTrue(boat.position().distanceTo(helper.absoluteVec(START)) < 0.01, "and leave the boat");
		boat.discard();
		leave(helper, rider, friend);
		helper.succeed();
	}

	/** Somewhere nobody has been: the mount has to be there with its rider, and stay there. */
	@GameTest(maxTicks = 200)
	public void theMountArrivesInChunksThatWerentLoaded(GameTestHelper helper) {
		ServerPlayer rider = survivor(helper, "mount-far", START);
		var horse = vehicle(helper, EntityTypes.HORSE, rider);
		horse.setNoGravity(true);
		Vec3 underground = new Vec3(-20_000, helper.getLevel().getMinY() + 1, 0);
		helper.assertFalse(MountTeleport.teleport(rider, new TeleportTransition(helper.getLevel(), underground, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING)),
			"the ground there should stop the horse, even before its chunk is loaded");
		Vec3 far = helper.absoluteVec(START).add(20_000, 100, 0);
		helper.assertTrue(MountTeleport.teleport(rider, new TeleportTransition(helper.getLevel(), far, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING)),
			"the horse should go");
		helper.startSequence().thenIdle(20).thenExecute(() -> {
			helper.assertTrue(!horse.isRemoved() && helper.getLevel().getEntity(horse.getUUID()) == horse, "the horse should still be in the world");
			helper.assertTrue(rider.getVehicle() == horse && horse.position().distanceTo(far) < 1, "with its rider, where they went");
			leave(helper, rider);
		}).thenSucceed();
	}

	/**
	 * 300 random rooms around where the player would arrive, each with walls, slabs and open floor next to them, a ceiling 2 to
	 * 4 blocks up that may be thin, and open air above it. They arrive on the floor or, as a pearl can, anywhere up to the
	 * ceiling. The mount and its riders are never in a block or above the ceiling, always cover the arrival point (or are a
	 * step above it), and only stay behind when no place would do.
	 */
	@GameTest
	public void mountsNeverArriveInsideBlocks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(7);
		ServerPlayer rider = survivor(helper, "mount-sweep", START);
		List<EntityType<? extends LivingEntity>> mounts = List.of(EntityTypes.HORSE, EntityTypes.CAMEL, EntityTypes.PIG);
		List<BlockState> ceilings = List.of(Blocks.STONE.defaultBlockState(), Blocks.STONE_SLAB.defaultBlockState(),
			Blocks.OAK_TRAPDOOR.defaultBlockState(), Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
		BlockPos middle = new BlockPos(4, 1, 4);
		Vec3 park = helper.absoluteVec(new Vec3(4, 30, 4));
		int came = 0;
		int stayed = 0;
		for (int i = 0; i < 300; i++) {
			int ceiling = 2 + random.nextInt(3);
			BlockState roof = ceilings.get(random.nextInt(ceilings.size()));
			for (BlockPos pos : BlockPos.betweenClosed(1, 0, 1, 7, 9, 7)) {
				boolean inside = Math.abs(pos.getX() - 4) < 3 && Math.abs(pos.getZ() - 4) < 3 && pos.getY() > 0;
				put(helper, pos, !inside ? Blocks.STONE.defaultBlockState() : pos.getY() == ceiling + 1 ? roof : Blocks.AIR.defaultBlockState());
			}
			for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 6, 1, 6)) {
				int kind = pos.equals(middle) ? 0 : random.nextInt(5);
				for (int y = 0; y < ceiling && kind == 1; y++) {
					put(helper, pos.above(y), Blocks.STONE.defaultBlockState());
				}
				if (kind == 2) {
					put(helper, pos, Blocks.STONE_SLAB.defaultBlockState());
				}
			}
			LivingEntity mount = mounts.get(i % mounts.size()).create(level, EntitySpawnReason.COMMAND);
			mount.snapTo(park.x, park.y, park.z);
			level.addFreshEntity(mount);
			rider.startRiding(mount, true, false);
			AABB shape = bounds(mount).move(mount.position().reverse());
			double up = random.nextBoolean() ? 0 : random.nextDouble() * (ceiling - 0.01);
			Vec3 to = helper.absoluteVec(new Vec3(4.3 + random.nextDouble() * 0.4, 1 + up, 4.3 + random.nextDouble() * 0.4));
			double floor = helper.absoluteVec(new Vec3(4, 1, 4)).y;
			String room = "room " + i + " (" + mount.getPlainTextName() + ", " + roof + " " + ceiling + " up, arriving " + up + " up)";
			if (MountTeleport.teleport(rider, new TeleportTransition(level, to, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING))) {
				came++;
				helper.assertTrue(rider.getVehicle() == mount, room + ": the rider should still be on it");
				helper.assertTrue(level.noBlockCollision(mount, bounds(mount).deflate(1e-4)), room + ": arrived inside a block at " + mount.position().subtract(to));
				helper.assertTrue(mount.getBoundingBox().setMaxY(bounds(mount).maxY).inflate(1e-4).expandTowards(0, -mount.maxUpStep(), 0).contains(to),
					room + ": arrived too far away, at " + mount.position().subtract(to));
				helper.assertTrue(mount.getY() < floor + ceiling, room + ": went through the ceiling, " + (mount.getY() - floor) + " up");
			} else {
				stayed++;
				helper.assertTrue(rider.getVehicle() == mount && mount.position().equals(park), room + ": nobody should have moved");
				double half = mount.getBbWidth() / 2;
				for (double x = -half; x <= half; x += half / 5) {
					for (double z = -half; z <= half; z += half / 5) {
						for (double y = 0; y < ceiling && y <= up + mount.maxUpStep(); y += 0.5) {
							helper.assertFalse(y + shape.maxY >= up
								&& level.noBlockCollision(mount, shape.move(to.x + x, floor + y, to.z + z)), room + ": it fits " + x + ", " + z + " away, " + y + " up");
						}
					}
				}
			}
			rider.stopRiding();
			mount.discard();
		}
		helper.assertTrue(came > 40 && stayed > 40, "both should happen often, not " + came + " and " + stayed);
		leave(helper, rider);
		helper.succeed();
	}

	private static void put(GameTestHelper helper, BlockPos pos, BlockState state) {
		helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
	}
}
