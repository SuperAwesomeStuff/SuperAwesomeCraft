package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.mount.MountTeleport;
import com.superawesomestuff.craft.teleport.Teleportation;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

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

	/**
	 * An empty patch of flat ground of its own, far from the other tests, for buildings that a mount doesn't fit in. The
	 * block just above the ground.
	 */
	private static BlockPos site(GameTestHelper helper, int number) {
		BlockPos pos = helper.absolutePos(BlockPos.ZERO).offset(-3000, 0, 1000 * number);
		return helper.getLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, helper.getLevel().getChunk(pos).getPos().getBlockAt(8, 0, 8));
	}

	private static void fill(GameTestHelper helper, BlockPos site, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
		for (BlockPos pos : BlockPos.betweenClosed(site.offset(x0, y0, z0), site.offset(x1, y1, z1))) {
			helper.getLevel().setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
		}
	}

	private static void fillIn(ServerLevel level, BlockPos site, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(site.offset(x0, y0, z0), site.offset(x1, y1, z1))) {
			level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private static void fill(GameTestHelper helper, BlockPos site, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		fill(helper, site, x0, y0, z0, x1, y1, z1, block.defaultBlockState());
	}

	private static void door(GameTestHelper helper, BlockPos site, int x, int y, int z, Block block) {
		door(helper, site, x, y, z, block, Direction.EAST);
	}

	private static void door(GameTestHelper helper, BlockPos site, int x, int y, int z, Block block, Direction facing) {
		BlockState door = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
		fill(helper, site, x, y, z, x, y, z, door);
		fill(helper, site, x, y + 1, z, x, y + 1, z, door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
	}

	/**
	 * Teleports a player on a horse to block {@code x, y, z} of the site, where the horse has no room, and returns where they
	 * went as seen from the site, or null if they stayed.
	 */
	private static @Nullable Vec3 arrive(GameTestHelper helper, BlockPos site, int x, int y, int z, @Nullable Vec3 horseAt) {
		return arrive(helper, helper.getLevel(), site, new Vec3(x + 0.5, y, z + 0.5), horseAt);
	}

	private static @Nullable Vec3 arrive(GameTestHelper helper, ServerLevel level, BlockPos site, Vec3 at, @Nullable Vec3 horseAt) {
		return arrive(helper, EntityTypes.HORSE, level, site, at, horseAt);
	}

	private static @Nullable Vec3 arrive(GameTestHelper helper, EntityType<?> type, ServerLevel level, BlockPos site, Vec3 at, @Nullable Vec3 horseAt) {
		ServerPlayer rider = survivor(helper, "mount-near", START);
		Entity horse = vehicle(helper, type, rider);
		if (horseAt != null) {
			horse.snapTo(Vec3.atLowerCornerOf(site).add(horseAt));
			horse.positionRider(rider);
		}
		Vec3 start = horse.position();
		Vec3 to = Vec3.atLowerCornerOf(site).add(at);
		boolean came = MountTeleport.teleport(rider, new TeleportTransition(level, to, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
		helper.assertTrue(rider.isPassenger(), "the rider should never lose the horse");
		horse = rider.getVehicle();
		helper.assertTrue(level.noBlockCollision(null, bounds(horse).deflate(1e-4)), "they arrived inside a block");
		helper.assertTrue(came != horse.position().equals(start), "it should say whether they went");
		Vec3 went = came ? horse.position().subtract(Vec3.atLowerCornerOf(site)) : null;
		horse.discard();
		leave(helper, rider);
		return went;
	}

	/** A bedroom upstairs, two blocks high: down the ladder, through the hall and out of the front door. */
	@GameTest
	public void aMountThatDoesntFitInTheHouseArrivesOutside(GameTestHelper helper) {
		for (Block door : List.of(Blocks.OAK_DOOR, Blocks.IRON_DOOR)) {
			BlockPos site = site(helper, door == Blocks.OAK_DOOR ? 1 : 2);
			fill(helper, site, -4, 0, -4, 4, 6, 4, Blocks.STONE);
			fill(helper, site, -3, 0, -3, 3, 1, 3, Blocks.AIR);
			fill(helper, site, 0, 3, 0, 1, 4, 1, Blocks.AIR);
			fill(helper, site, 1, 0, 1, 1, 2, 1, Blocks.LADDER);
			fill(helper, site, 1, 2, 1, 1, 2, 1, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
			// Rooms with more space to stand than the hall, but no way in, and a way out one block high.
			fill(helper, site, -3, 0, -3, 3, 1, -2, Blocks.STONE);
			fill(helper, site, 0, 0, -4, 0, 0, -1, Blocks.AIR);
			door(helper, site, -4, 0, 2, door);
			Vec3 went = arrive(helper, site, 0, 3, 0, null);
			helper.assertTrue(went != null && went.y == 0 && went.x < -4 && went.distanceTo(new Vec3(-4.5, 0, 2.5)) < 3,
				"the horse should be on the ground by the " + door + ", not at " + went);
		}
		helper.succeed();
	}

	/** Two blocks by three with a bed, three high. A horse fits on the bed, but couldn't turn round or leave. */
	@GameTest
	public void aMountDoesntArriveInACrampedBedroom(GameTestHelper helper) {
		BlockPos site = site(helper, 5);
		fill(helper, site, -2, 0, -2, 7, 3, 3, Blocks.STONE);
		fill(helper, site, 0, 0, 0, 1, 2, 2, Blocks.AIR);
		fill(helper, site, 0, 0, 2, 0, 0, 2, Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		fill(helper, site, 1, 0, 2, 1, 0, 2, Blocks.BED.red().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
			.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
		Vec3 to = Vec3.atBottomCenterOf(site.offset(0, 0, 1));
		ServerPlayer rider = survivor(helper, "mount-sealed", START);
		Horse horse = vehicle(helper, EntityTypes.HORSE, rider);
		MountTeleport.teleport(rider, new TeleportTransition(helper.getLevel(), to, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
		helper.assertTrue(rider.getVehicle() == horse && horse.position().distanceTo(to) < 1.5, "with no way out, it's still better than leaving the horse behind");
		leave(helper, rider);

		fill(helper, site, 3, 0, -1, 6, 1, -1, Blocks.AIR);
		fill(helper, site, 3, 0, 0, 3, 1, 1, Blocks.AIR);
		door(helper, site, 2, 0, 1, Blocks.OAK_DOOR);
		door(helper, site, 7, 0, -1, Blocks.OAK_DOOR);
		Vec3 went = arrive(helper, site, 0, 0, 1, null);
		helper.assertTrue(went != null && went.y == 0 && went.x > 8 && went.distanceTo(new Vec3(8, 0, -0.5)) < 3, "they should arrive by the front door, not at " + went);

		went = arrive(helper, helper.getLevel(), site, new Vec3(0.5, 0, 1.5), new Vec3(5.5, 4, 1.5));
		helper.assertTrue(went != null && went.distanceTo(new Vec3(0.5, 0, 1.5)) < 1.5, "a pearl shouldn't take anyone further from where it landed, to " + went);
		helper.succeed();
	}

	@GameTest
	public void aMountArrivesIndoorsIfItCanWalkAround(GameTestHelper helper) {
		for (int size : new int[] {4, 5}) {
			BlockPos site = site(helper, size + 2);
			fill(helper, site, -1, 0, -1, size, 3, size, Blocks.STONE);
			fill(helper, site, 0, 0, 0, size - 1, 2, size - 1, Blocks.AIR);
			door(helper, site, -1, 0, 1, Blocks.OAK_DOOR);
			Vec3 to = Vec3.atBottomCenterOf(site.offset(2, 0, 2));
			ServerPlayer rider = survivor(helper, "mount-hall", START);
			Horse horse = vehicle(helper, EntityTypes.HORSE, rider);
			MountTeleport.teleport(rider, new TeleportTransition(helper.getLevel(), to, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
			helper.assertTrue(rider.getVehicle() == horse, "the rider should still be on the horse");
			helper.assertTrue((horse.position().distanceTo(to) < 0.01) == (size == 5), "a room of " + size + " by " + size + " should " + (size == 5 ? "do" : "be too small"));
			leave(helper, rider);
		}
		helper.succeed();
	}

	/** Tunnels in solid stone, with no way to the surface. */
	@GameTest
	public void underTheGroundAMountGoesToTheNearestCave(GameTestHelper helper) {
		BlockPos site = site(helper, 3);
		fill(helper, site, -10, 0, -7, 14, 7, 7, Blocks.STONE);
		fill(helper, site, 0, 1, 0, 12, 2, 0, Blocks.AIR);
		// A cave with a floor of magma, and a safe one behind it. One on the other side isn't joined up.
		fill(helper, site, 2, 1, -2, 6, 4, 2, Blocks.AIR);
		fill(helper, site, 2, 0, -2, 6, 0, 2, Blocks.MAGMA_BLOCK);
		fill(helper, site, 8, 1, -2, 12, 4, 2, Blocks.AIR);
		fill(helper, site, -6, 1, -2, -2, 4, 2, Blocks.AIR);
		Vec3 went = arrive(helper, site, 0, 1, 0, null);
		helper.assertTrue(went != null && went.y == 1 && went.x > 8, "the horse should be in the safe cave the player can walk to, not at " + went);

		fill(helper, site, 1, 1, 0, 1, 2, 0, Blocks.STONE);
		went = arrive(helper, site, 0, 1, 0, null);
		helper.assertTrue(went != null && went.y == 8, "with the way blocked, it should be on the surface above, not at " + went);
		helper.succeed();
	}

	/** On top of a fence with a low beam over it, and in a gap one block high: neither is a place to stand. */
	@GameTest
	public void aMountStaysInTheRoomWhenItsRiderLandsInAnOddSpot(GameTestHelper helper) {
		BlockPos site = site(helper, 8);
		fill(helper, site, -1, 0, -1, 11, 5, 7, Blocks.STONE);
		fill(helper, site, 0, 0, 0, 10, 4, 6, Blocks.AIR);
		fill(helper, site, 5, 0, 3, 5, 0, 3, Blocks.OAK_FENCE);
		fill(helper, site, 5, 3, 3, 5, 3, 3, Blocks.STONE);
		fill(helper, site, 0, 1, 0, 0, 1, 6, Blocks.STONE);
		for (Vec3 at : List.of(new Vec3(5.5, 1.5, 3.5), new Vec3(0.5, 0, 3.5))) {
			Vec3 went = arrive(helper, helper.getLevel(), site, at, null);
			helper.assertTrue(went != null && went.y == 0 && went.x > 0 && went.x < 11 && went.z > 0 && went.z < 7,
				"from " + at + ", the horse should be in the same room, not at " + went);
		}
		helper.succeed();
	}

	/**
	 * Going out through an iron door is fine, but a pearl shouldn't get anyone into a vault: from in front of its door, from the
	 * near side of the door's own block, up a step, or down through a trapdoor. Doors can be on either side of their block.
	 */
	@GameTest
	public void aMountDoesntGetItsRiderIntoAVault(GameTestHelper helper) {
		BlockPos site = site(helper, 9);
		for (int step = 0; step <= 1; step++) {
			for (Direction facing : List.of(Direction.EAST, Direction.WEST)) {
				fill(helper, site, -3, 0, -4, 9, 7, 4, Blocks.STONE);
				fill(helper, site, 0, 1, 0, 1, 3, 0, Blocks.AIR);
				fill(helper, site, 3, 1 + step, -3, 8, 5, 3, Blocks.AIR);
				door(helper, site, 2, 1 + step, 0, Blocks.IRON_DOOR, facing);
				List<Vec3> spots = facing == Direction.WEST ? List.of(new Vec3(1.5, 1, 0.5), new Vec3(2.2, 1.2 + step, 0.5)) : List.of(new Vec3(1.5, 1, 0.5));
				for (Vec3 at : spots) {
					Vec3 went = arrive(helper, helper.getLevel(), site, at, null);
					helper.assertTrue(went != null && (went.y == 0 || went.y == 8), "from " + at + " by a door facing " + facing + ", it should be on the surface, not at " + went);
				}
				door(helper, site, 2, 1 + step, 0, Blocks.OAK_DOOR, facing);
				Vec3 went = arrive(helper, site, 1, 1, 0, null);
				helper.assertTrue(went != null && went.y == 1 + step && went.x > 3, "anyone can open an oak door, but it went to " + went);
			}
		}
		for (Block trapdoor : List.of(Blocks.IRON_TRAPDOOR, Blocks.OAK_TRAPDOOR)) {
			for (Half half : Half.values()) {
				fill(helper, site, -3, 0, -4, 9, 8, 4, Blocks.STONE);
				fill(helper, site, 0, 6, 0, 2, 7, 0, Blocks.AIR);
				fill(helper, site, 1, 1, -3, 7, 4, 3, Blocks.AIR);
				fill(helper, site, 1, 1, 0, 1, 4, 0, Blocks.LADDER);
				fill(helper, site, 1, 5, 0, 1, 5, 0, trapdoor.defaultBlockState().setValue(BlockStateProperties.HALF, half));
				Vec3 went = arrive(helper, helper.getLevel(), site, new Vec3(1.5, half == Half.TOP ? 6 : 5.1875, 0.5), null);
				helper.assertTrue(went != null && (went.y == 1) == (trapdoor == Blocks.OAK_TRAPDOOR), "through the " + half + " " + trapdoor + " it went to " + went);
			}
		}
		helper.succeed();
	}

	/**
	 * 50 random vaults, sealed but for an iron door in the wall or an iron trapdoor at the end of a ladder, above or below. The
	 * player arrives at random points outside: in the tunnel or shaft, in a niche beside it, or in the near side of the door's
	 * own block. They never get in, but they do through the same opening made of oak.
	 */
	@GameTest
	public void noVaultLetsAMountIn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(11);
		BlockPos site = site(helper, 13);
		Vec3 corner = Vec3.atLowerCornerOf(site);
		ServerPlayer rider = survivor(helper, "mount-vault", START);
		Horse horse = vehicle(helper, EntityTypes.HORSE, rider);
		AABB vault = new AABB(4, 8, -3, 11, 13, 4);
		int entered = 0;
		for (int i = 0; i < 50; i++) {
			fill(helper, site, -4, 0, -5, 13, 20, 5, Blocks.STONE);
			fill(helper, site, 4, 8, -3, 10, 12, 3, Blocks.AIR);
			boolean oak = i % 5 == 0;
			int kind = random.nextInt(3);
			Direction facing = Direction.from2DDataValue(random.nextInt(4));
			BlockPos opening;
			AABB outside;
			if (kind == 0) {
				int step = random.nextInt(3) - 1;
				int height = random.nextInt(3) + 1;
				opening = new BlockPos(3, 8, 0);
				facing = random.nextBoolean() ? Direction.EAST : Direction.WEST;
				fill(helper, site, -2, 8 - step, 0, 2, 7 - step + height, 0, Blocks.AIR);
				door(helper, site, 3, 8, 0, oak ? Blocks.OAK_DOOR : Blocks.IRON_DOOR, facing);
				outside = facing == Direction.WEST && random.nextBoolean() ? new AABB(3, 8, 0, 3.8, 10, 1) : new AABB(-2, 8 - step, 0, 3, 8 - step + height, 1);
			} else {
				boolean below = kind == 1;
				opening = new BlockPos(6, below ? 7 : 13, 0);
				int length = 1 + random.nextInt(5);
				int y0 = below ? 7 - length : 14;
				int y1 = below ? 6 : 13 + length;
				fill(helper, site, 6, y0, 0, 6, y1, 0, random.nextInt(4) == 0 ? Blocks.AIR : Blocks.LADDER);
				fill(helper, site, 6, 8, 0, 6, below ? 8 : 12, 0, below ? Blocks.AIR : Blocks.LADDER);
				Half half = random.nextBoolean() ? Half.TOP : Half.BOTTOM;
				fill(helper, site, 6, opening.getY(), 0, 6, opening.getY(), 0, (oak ? Blocks.OAK_TRAPDOOR : Blocks.IRON_TRAPDOOR).defaultBlockState()
					.setValue(BlockStateProperties.HALF, half).setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
				double near = below ? half == Half.TOP ? 7.8 : 7 : half == Half.TOP ? 14 : 13.19;
				outside = below ? new AABB(6, y0, 0, 7, near, 1) : new AABB(6, near, 0, 7, y1 + 1, 1);
			}
			if (random.nextBoolean()) {
				// Beside the opening, level with it or one off.
				int y = opening.getY() + random.nextInt(3) - 1;
				int x = opening.getX() - (kind == 0 ? 1 : 0);
				int near = kind == 0 ? y : kind == 1 ? Math.min(y, 6) : Math.max(y, 14);
				fill(helper, site, x, near, 1, x, near + (kind == 1 ? 0 : 1), 1, Blocks.AIR);
			}
			for (int point = 0; point < 4; point++) {
				Vec3 at = new Vec3(outside.minX + 0.2 + random.nextDouble() * (outside.getXsize() - 0.4),
					outside.minY + random.nextDouble() * (outside.getYsize() - 0.05), 0.2 + random.nextDouble() * 0.6);
				Vec3 start = helper.absoluteVec(START);
				horse.snapTo(start.x, start.y, start.z);
				horse.positionRider(rider);
				helper.assertTrue(MountTeleport.teleport(rider, new TeleportTransition(level, corner.add(at), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING)), "the horse should always come");
				Vec3 went = horse.position().subtract(corner);
				if (oak) {
					entered += vault.contains(went) ? 1 : 0;
				} else {
					helper.assertFalse(vault.contains(went), "vault " + i + ": from " + at + " by " + level.getBlockState(site.offset(opening)) + " at " + opening.toShortString() + " they got in, to " + went);
				}
			}
		}
		helper.assertTrue(entered > 10, "most vaults with an oak opening should let them in, not " + entered);
		leave(helper, rider);
		helper.succeed();
	}

	@GameTest
	public void aMountArrivesInWaterItCanStandIn(GameTestHelper helper) {
		BlockPos site = site(helper, 11);
		fill(helper, site, -2, 0, -12, 24, 5, 12, Blocks.STONE);
		fill(helper, site, 0, 5, -10, 22, 5, 10, Blocks.WATER);
		Vec3 went = arrive(helper, helper.getLevel(), site, new Vec3(9.5, 5, 0.5), null);
		helper.assertTrue(went != null && went.distanceTo(new Vec3(9.5, 5, 0.5)) < 0.01, "in shallow water it should be where the rider meant to go, not at " + went);

		fill(helper, site, 0, 1, -10, 22, 5, 10, Blocks.WATER);
		went = arrive(helper, helper.getLevel(), site, new Vec3(5.5, 1, 0.5), null);
		helper.assertTrue(went != null && went.y == 6, "in deep water its rider would come off, so it should be on the shore, not at " + went);
		for (EntityType<?> type : List.of(EntityTypes.SKELETON_HORSE, EntityTypes.CAMEL_HUSK)) {
			went = arrive(helper, type, helper.getLevel(), site, new Vec3(5.5, 1, 0.5), null);
			helper.assertTrue(went != null && went.distanceTo(new Vec3(5.5, 1, 0.5)) < 0.01, "nobody comes off a " + type + " under water, so it should be where the rider meant to go, not at " + went);
		}
		helper.succeed();
	}

	@GameTest
	public void aNautilusOnlyGoesToWater(GameTestHelper helper) {
		BlockPos site = site(helper, 12);
		fill(helper, site, -2, 0, -6, 24, 5, 6, Blocks.STONE);
		fill(helper, site, 0, 1, -4, 12, 5, 4, Blocks.WATER);
		Vec3 inside = new Vec3(9.5, 1, 0.5);
		Vec3 went = arrive(helper, EntityTypes.NAUTILUS, helper.getLevel(), site, inside, new Vec3(2.5, 1, 0.5));
		helper.assertTrue(went != null && went.distanceTo(inside) < 0.01, "it should be where the rider meant to go, not at " + went);
		went = arrive(helper, EntityTypes.NAUTILUS, helper.getLevel(), site, new Vec3(15.5, 6, 0.5), null);
		helper.assertTrue(went != null && went.y < 6 && went.x > 10 && went.x < 13, "it should be in the water by the shore, not at " + went);
		fill(helper, site, 0, 1, -4, 12, 5, 4, Blocks.STONE);
		went = arrive(helper, EntityTypes.NAUTILUS, helper.getLevel(), site, new Vec3(15.5, 6, 0.5), null);
		helper.assertTrue(went == null, "it would dry out on land, but it went to " + went);
		fill(helper, site, 5, 2, -1, 9, 4, 1, Blocks.WATER);
		went = arrive(helper, EntityTypes.NAUTILUS, helper.getLevel(), site, new Vec3(15.5, 6, 0.5), null);
		helper.assertTrue(went != null && went.y >= 2 && went.y < 5 && went.x > 5 && went.x < 10, "any water nearby will do, even with no way to it, not " + went);
		helper.succeed();
	}

	@GameTest
	public void aMountStaysInsideTheWorldBorder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int border = (int) level.getWorldBorder().getMaxX();
		BlockPos site = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level.getChunk(new BlockPos(border - 1, 0, 0)).getPos().getBlockAt(8, 0, 8))
			.atY(helper.absolutePos(BlockPos.ZERO).getY() + 20);
		site = new BlockPos(border, site.getY(), site.getZ());
		fill(helper, site, -9, -1, -9, 8, -1, 9, Blocks.STONE);
		fill(helper, site, -4, 0, -2, -1, 2, 2, Blocks.STONE);
		fill(helper, site, -3, 0, 0, -2, 1, 0, Blocks.AIR);
		door(helper, site, -1, 0, 0, Blocks.OAK_DOOR);
		Vec3 went = arrive(helper, site, -3, 0, 0, null);
		helper.assertTrue(went != null && went.y == 0 && went.x < -0.6, "the horse should be on this side of the border, not at " + went);

		// Swimming in the last block of a sea.
		fill(helper, site, -20, -1, -20, 8, 6, 20, Blocks.WATER);
		went = arrive(helper, site, -1, 0, 0, null);
		helper.assertTrue(went != null && went.y >= 5 && went.y < 7 && went.x < -0.6 && went.x > -2, "it should float up on this side of the border, not be at " + went);
		went = arrive(helper, EntityTypes.HAPPY_GHAST, level, site, new Vec3(-0.5, 0, 0.5), null);
		helper.assertTrue(went != null && went.y > 0 && went.y < 8 && went.x == -2, "a Happy Ghast should come up just inside the border, not at " + went);
		fill(helper, site, -20, -1, -20, 8, 6, 20, Blocks.AIR);
		helper.succeed();
	}

	/** There's no surface to go to, and the horse would be left in another dimension. */
	@GameTest
	public void inTheNetherAMountGoesToTheNearestCave(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		BlockPos site = new BlockPos(0, 100, 400);
		for (BlockPos pos : BlockPos.betweenClosed(site.offset(-9, -7, -9), site.offset(9, 9, 9))) {
			int x = pos.getX() - site.getX();
			int y = pos.getY() - site.getY();
			int z = pos.getZ() - site.getZ();
			boolean room = x == 0 && z == 0 && (y == 0 || y == 1);
			boolean pocket = Math.abs(x + 3) < 2 && Math.abs(z) < 2 && y >= 0 && y < 4;
			boolean cave = x > 2 && x < 8 && Math.abs(z) < 3 && y >= 0 && y < 4;
			nether.setBlock(pos, (room || pocket || cave ? Blocks.AIR : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		Vec3 went = arrive(helper, nether, site, new Vec3(0.5, 0, 0.5), null);
		helper.assertTrue(went != null && went.y == 0 && went.x > 3 && went.x < 8, "the horse should be in the cave with space, not at " + went);
		helper.succeed();
	}

	/** The widest mount there is, in a hall full of odds and ends. Looking for room mustn't stop the server. */
	@GameTest
	public void aHappyGhastInAClutteredHallIsQuick(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(3);
		BlockPos site = site(helper, 10);
		fill(helper, site, -19, -1, -19, 19, 12, 19, Blocks.STONE);
		fill(helper, site, -18, 0, -18, 18, 11, 18, Blocks.AIR);
		for (BlockPos pos : BlockPos.betweenClosed(site.offset(-8, 0, -8), site.offset(8, 11, 8))) {
			if ((pos.getX() != site.getX() || pos.getZ() != site.getZ()) && random.nextInt(12) == 0) {
				level.setBlock(pos, (random.nextBoolean() ? Blocks.OAK_FENCE : Blocks.OAK_STAIRS).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
		ServerPlayer rider = survivor(helper, "mount-ghast", START);
		var ghast = vehicle(helper, EntityTypes.HAPPY_GHAST, rider);
		long start = System.nanoTime();
		MountTeleport.teleport(rider, new TeleportTransition(level, Vec3.atBottomCenterOf(site), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
		long millis = (System.nanoTime() - start) / 1_000_000;
		helper.assertTrue(rider.getVehicle() == ghast && level.noBlockCollision(null, bounds(ghast).deflate(1e-4)), "they should arrive together, clear of blocks");
		helper.assertTrue(millis < 1000, "it took " + millis + " ms");
		leave(helper, rider);
		helper.succeed();
	}

	/** With no place to stand within 16 blocks, it's straight up. The mount never stays behind. */
	@GameTest
	public void aMountComesEvenIfThereIsNowhereToStand(GameTestHelper helper) {
		BlockPos site = site(helper, 4);
		fill(helper, site, -3, 0, -3, 3, 2, 3, Blocks.STONE);
		fill(helper, site, 0, 0, 0, 0, 1, 0, Blocks.AIR);
		Vec3 went = arrive(helper, site, 0, 0, 0, new Vec3(1, 2.9, 1));
		helper.assertTrue(went != null && went.y == 3, "they should go together, even if the horse was as close as it gets, not to " + went);

		// A hut on an island in a sea, with a wall around the edge of its roof.
		fill(helper, site, -3, 1, -3, 3, 2, 3, Blocks.AIR);
		fill(helper, site, -20, 0, -20, 20, 0, 20, Blocks.WATER);
		fill(helper, site, -1, 0, -1, 1, 2, 1, Blocks.STONE);
		fill(helper, site, -1, 3, -1, 1, 3, 1, Blocks.STONE_BRICK_WALL);
		fill(helper, site, 0, 0, 0, 0, 1, 0, Blocks.AIR);
		went = arrive(helper, site, 0, 0, 0, null);
		helper.assertTrue(went != null && went.y == 5 && went.x == 0.5 && went.z == 0.5, "it should be right above the hut, not at " + went);

		// The same hut under water, and someone who swims beside it.
		fill(helper, site, -20, 0, -20, 20, 8, 20, Blocks.WATER);
		fill(helper, site, -1, 0, -1, 1, 2, 1, Blocks.STONE);
		fill(helper, site, 0, 0, 0, 0, 1, 0, Blocks.AIR);
		for (int x : new int[] {0, 4}) {
			went = arrive(helper, site, x, 0, 0, null);
			helper.assertTrue(went != null && went.y >= 7 && went.y <= 8 && went.x == x + 0.5, "it should float right above, not be at " + went);
		}

		// Things in the way at the surface that are too narrow to stand on.
		fill(helper, site, -20, 0, -20, 20, 8, 20, Blocks.WATER);
		fill(helper, site, 2, 8, -20, 2, 8, 20, Blocks.OAK_PLANKS);
		fill(helper, site, -3, 9, 0, -3, 9, 0, Blocks.LILY_PAD);
		for (int x : new int[] {2, 3, -3, -4}) {
			went = arrive(helper, site, x, 0, 0, null);
			helper.assertTrue(went != null && went.y >= 7 && Math.abs(went.x - x - 0.5) <= 0.5, "from " + x + " it should be at the surface, with the rider's head out of the water, not at " + went);
		}
		fill(helper, site, -3, 9, 0, -3, 9, 0, Blocks.AIR);

		fill(helper, site, -20, 0, -20, 20, 8, 20, Blocks.LAVA);
		fill(helper, site, -1, 0, -1, 1, 2, 1, Blocks.STONE);
		fill(helper, site, 0, 0, 0, 0, 1, 0, Blocks.AIR);
		went = arrive(helper, site, 0, 0, 0, null);
		helper.assertTrue(went != null && went.y == 9 && went.x == 0.5, "it should be over the lava, not at " + went);
		fill(helper, site, -20, 0, -20, 20, 8, 20, Blocks.AIR);
		helper.succeed();
	}

	/**
	 * Solid for more than 16 blocks around: straight up under the roof, then straight down, and only then on the roof, unless
	 * that's where the player meant to go.
	 */
	@GameTest
	public void inTheNetherAMountOnlyGoesOnTheRoofIfItMust(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		BlockPos site = new BlockPos(0, 64, 800);
		int down = nether.getMinY() - site.getY();
		int up = down + nether.dimensionType().logicalHeight() - 1;
		BlockState stone = Blocks.STONE.defaultBlockState();
		for (BlockPos pos : BlockPos.betweenClosed(site.offset(-19, -19, -19), site.offset(19, 19, 19))) {
			nether.setBlock(pos, stone, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		fillIn(nether, site, -3, down, -3, 3, up, 3, Blocks.STONE);
		fillIn(nether, site, 0, 0, 0, 0, 1, 0, Blocks.AIR);
		fillIn(nether, site, -2, 25, -2, 2, 29, 2, Blocks.AIR);
		fillIn(nether, site, -2, -30, -2, 2, -26, 2, Blocks.AIR);
		for (int y : new int[] {25, -30, up + 1}) {
			Vec3 went = arrive(helper, nether, site, new Vec3(0.5, 0, 0.5), null);
			helper.assertTrue(went != null && went.y == y && Math.abs(went.x - 0.5) <= 0.5, "it should be " + y + " up, not at " + went);
			fillIn(nether, site, -2, y, -2, 2, Math.min(y + 4, up), 2, Blocks.STONE);
		}

		// From a closed room on top of the roof, which is solid enough around it, it's still straight up.
		fillIn(nether, site, -19, up - 17, -19, 19, up + 4, 19, Blocks.STONE);
		fillIn(nether, site, -19, up + 5, -19, 19, up + 22, 19, Blocks.AIR);
		fillIn(nether, site, 0, up + 1, 0, 0, up + 2, 0, Blocks.AIR);
		fillIn(nether, site, -2, -30, -2, 2, -26, 2, Blocks.AIR);
		Vec3 went = arrive(helper, nether, site, new Vec3(0.5, up + 1, 0.5), null);
		helper.assertTrue(went != null && went.y == up + 5, "it should be on top of the room, not at " + went);
		fillIn(nether, site, -19, up + 1, -19, 19, up + 4, 19, Blocks.AIR);
		helper.succeed();
	}

	/** Water under a slab floor, a hall with an oak door and an iron one, and a fence in a small room. */
	@GameTest
	public void theWalkGoesWhereAPlayerCould(GameTestHelper helper) {
		BlockPos site = site(helper, 14);
		fill(helper, site, -2, 0, -3, 8, 8, 3, Blocks.STONE);
		fill(helper, site, 0, 2, 0, 6, 2, 0, Blocks.WATER);
		fill(helper, site, 0, 3, -2, 6, 6, 2, Blocks.AIR);
		fill(helper, site, 0, 3, -2, 6, 3, 2, Blocks.STONE_SLAB);
		Vec3 went = arrive(helper, EntityTypes.PIG, helper.getLevel(), site, new Vec3(3.5, 2, 0.5), null);
		helper.assertTrue(went != null && (went.y == 0 || went.y == 9), "the slabs are in the way, but it went to " + went);

		site = site(helper, 15);
		fill(helper, site, -4, 0, -5, 14, 8, 8, Blocks.STONE);
		fill(helper, site, 0, 1, 0, 0, 2, 2, Blocks.AIR);
		fill(helper, site, 2, 1, 0, 2, 2, 5, Blocks.AIR);
		fill(helper, site, 3, 1, 5, 4, 2, 5, Blocks.AIR);
		fill(helper, site, 5, 1, 0, 11, 4, 6, Blocks.AIR);
		door(helper, site, 1, 1, 0, Blocks.OAK_DOOR);
		door(helper, site, 1, 1, 2, Blocks.IRON_DOOR, Direction.WEST);
		went = arrive(helper, site, 0, 1, 2, null);
		helper.assertTrue(went != null && went.y == 1 && went.x > 5, "through the oak door there's a way to the big room, but it went to " + went);

		site = site(helper, 16);
		fill(helper, site, -1, 0, -1, 3, 6, 3, Blocks.STONE);
		fill(helper, site, 0, 0, 0, 2, 5, 2, Blocks.AIR);
		fill(helper, site, 1, 0, 1, 1, 0, 1, Blocks.OAK_FENCE);
		door(helper, site, -1, 0, 1, Blocks.OAK_DOOR);
		went = arrive(helper, helper.getLevel(), site, new Vec3(1.5, 1.5, 1.5), null);
		helper.assertTrue(went != null && went.y == 0 && went.x < -1, "the room is as small from the fence as from the floor, but it went to " + went);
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
		MountTeleport.teleport(rider, new TeleportTransition(helper.getLevel(), underground, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
		helper.assertTrue(rider.getVehicle() == horse && horse.getY() > underground.y + 1,
			"the ground there should stop the horse, even before its chunk is loaded");
		Vec3 far = helper.absoluteVec(START).add(20_000, 100, 0);
		MountTeleport.teleport(rider, new TeleportTransition(helper.getLevel(), far, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
		helper.startSequence().thenIdle(20).thenExecute(() -> {
			helper.assertTrue(!horse.isRemoved() && helper.getLevel().getEntity(horse.getUUID()) == horse, "the horse should still be in the world");
			helper.assertTrue(rider.getVehicle() == horse && horse.position().distanceTo(far) < 1, "with its rider, where they went");
			leave(helper, rider);
		}).thenSucceed();
	}

	/**
	 * 300 random rooms around where the player would arrive, each with walls, slabs and open floor next to them, a ceiling 2 to
	 * 4 blocks up that may be thin, and open air above it. They arrive on the floor or, as a pearl can, anywhere up to the
	 * ceiling. The rooms have no way out, so the mount and its rider cover the arrival point (or are a step above it), and only
	 * go elsewhere when they don't fit there. They're never in a block or above the ceiling.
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
		int here = 0;
		int away = 0;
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
			helper.assertTrue(MountTeleport.teleport(rider, new TeleportTransition(level, to, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING)), room + ": they should go");
			helper.assertTrue(rider.getVehicle() == mount, room + ": the rider should still be on it");
			helper.assertTrue(level.noBlockCollision(mount, bounds(mount).deflate(1e-4)), room + ": arrived inside a block at " + mount.position().subtract(to));
			if (mount.getY() < floor + ceiling && mount.getBoundingBox().setMaxY(bounds(mount).maxY).inflate(1e-4).expandTowards(0, -mount.maxUpStep(), 0).contains(to)) {
				here++;
			} else {
				away++;
				double half = mount.getBbWidth() / 2;
				for (double x = -half; x <= half; x += half / 5) {
					for (double z = -half; z <= half; z += half / 5) {
						for (double y = 0; y < ceiling && y <= up + mount.maxUpStep(); y += 0.5) {
							helper.assertFalse(y + shape.maxY >= up && level.noBlockCollision(mount, shape.move(to.x + x, floor + y, to.z + z)),
								room + ": it fits " + x + ", " + z + " away, " + y + " up, but went to " + mount.position().subtract(to));
						}
					}
				}
			}
			rider.stopRiding();
			mount.discard();
		}
		helper.assertTrue(here > 40 && away > 40, "both should happen often, not " + here + " and " + away);
		leave(helper, rider);
		helper.succeed();
	}

	private static void put(GameTestHelper helper, BlockPos pos, BlockState state) {
		helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
	}
}
