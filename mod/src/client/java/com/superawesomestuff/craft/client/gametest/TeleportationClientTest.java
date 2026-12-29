package com.superawesomestuff.craft.client.gametest;

import com.mojang.authlib.GameProfile;
import com.superawesomestuff.craft.client.TeleportationClient;
import com.superawesomestuff.craft.teleport.Teleportation;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/**
 * The Potion of Teleportation in a real game (docs/season-1/teleportation/README.md): a friend stands 40 blocks away. Holding
 * the potion and looking away, nothing is selected and it won't drink. Looking at the friend's head selects them, and holding
 * use drinks it and arrives next to them. Looking straight down selects home, and drinking goes back to spawn, on foot and
 * then on a horse, which an Ender Pearl brings along too, and which arrives outside if home is cramped. The locator bar
 * also shows the friend's face (see {@code LocatorBarHeadsMixin}). Run with {@code ./gradlew runClientGametest}.
 */
public class TeleportationClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			var server = singleplayer.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode survival @a");
			UUID friend = UUID.nameUUIDFromBytes("teleport-friend".getBytes());
			Vec3 start = server.computeOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getInventory().setItem(0, Teleportation.potion(3));
				player.getInventory().setSelectedSlot(0);
				CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(friend, "Friend"), false);
				ServerPlayer other = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
				Connection connection = new Connection(PacketFlow.SERVERBOUND);
				new EmbeddedChannel(connection);
				s.getPlayerList().placeNewPlayer(connection, other, cookie);
				other.teleportTo(player.getX() + 40, player.getY(), player.getZ());
				other.baseTick();
				s.overworld().getWaypointManager().updateWaypoint(other);
				return player.position();
			});
			context.waitFor(client -> {
				boolean[] tracked = {false};
				client.player.connection.getWaypointManager().forEachWaypoint(client.player,
					waypoint -> tracked[0] |= waypoint.id().left().map(friend::equals).orElse(false));
				return tracked[0];
			});

			// Looking up at the sky: nothing selected, and the potion won't drink.
			context.runOnClient(client -> {
				client.player.setYRot(90);
				client.player.setXRot(-60);
			});
			context.waitTicks(3);
			check(context.computeOnClient(client -> TeleportationClient.selected() == null), "looking at the sky selects nothing");
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(5);
			check(context.computeOnClient(client -> !client.player.isUsingItem()), "with nothing selected the player shouldn't start to drink");
			context.waitTicks(40);
			context.getInput().releaseKey(options -> options.keyUse);
			context.waitTicks(5);
			check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().getItem(0).getCount()) == 3,
				"with nothing selected the potion isn't drunk");

			// Facing the friend (east, yaw -90): their head is selected.
			context.runOnClient(client -> {
				client.player.setYRot(-90);
				client.player.setXRot(0);
			});
			context.waitTicks(3);
			check(context.computeOnClient(client -> TeleportationClient.selected() != null && friend.equals(TeleportationClient.selected().player())),
				"looking at the friend selects their head");
			// The friend's skin goes by their name, so it's the same every time.
			Pixels.shoot(context, "teleport-friend-selected")
				.shows("the friend's face on the locator bar", 50, 620, 630, 660, 646, Pixels.exactly(0xAA7259))
				.shows("the friend's head", 100, 610, 330, 670, 392, Pixels.exactly(0xAA7D6D));
			context.getInput().holdKeyFor(options -> options.keyUse, 45);
			context.waitTicks(10);
			double gap = server.computeOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				return player.position().distanceTo(s.getPlayerList().getPlayer(friend).position());
			});
			check(gap < 2, "drinking takes you to the friend, still " + gap + " away");

			// Straight down: home, back to spawn.
			context.runOnClient(client -> client.player.setXRot(90));
			context.waitTicks(3);
			check(context.computeOnClient(client -> TeleportationClient.selected() != null && TeleportationClient.selected().player() == null),
				"looking down selects home");
			Pixels.shoot(context, "teleport-home-selected").shows("the way home", 200, 600, 300, 680, 400, Pixels.exactly(0xF2EBE8));
			context.getInput().holdKeyFor(options -> options.keyUse, 45);
			context.waitTicks(10);
			Vec3 now = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());
			check(Math.hypot(now.x - start.x, now.z - start.z) < 24, "drinking while looking down goes home, at " + now);
			check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().getItem(0).getCount()) == 1,
				"two potions used");

			// Home again on a horse, from 2,000 blocks away: the client is still riding it, and still steers it.
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.teleportTo(s.overworld(), start.x + 2000, start.y + 1, start.z, Set.of(), 0, 0, true);
				Horse horse = EntityTypes.HORSE.create(s.overworld(), EntitySpawnReason.COMMAND);
				horse.setTamed(true);
				horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
				horse.snapTo(player.position());
				s.overworld().addFreshEntity(horse);
				player.startRiding(horse);
			});
			context.waitTicks(20);
			check(context.computeOnClient(client -> client.player.getVehicle() instanceof Horse), "the player should be on the horse");
			context.runOnClient(client -> client.player.setXRot(90));
			context.waitTicks(3);
			context.getInput().holdKeyFor(options -> options.keyUse, 45);
			context.waitTicks(20);
			Vec3 home = server.computeOnServer(s -> {
				Entity horse = s.getPlayerList().getPlayers().getFirst().getVehicle();
				return horse == null ? null : horse.position();
			});
			check(home != null && Math.hypot(home.x - start.x, home.z - start.z) < 24, "drinking should bring the horse home, at " + home);
			Vec3 seen = context.computeOnClient(client -> client.player.getVehicle() instanceof Horse horse ? horse.position() : null);
			check(seen != null && seen.distanceTo(home) < 1, "the client should be riding it there too, not at " + seen);
			context.takeScreenshot("teleport-home-on-a-horse");

			// An Ender Pearl thrown from the saddle takes the horse too, and it walks on from there.
			server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, new ItemStack(Items.ENDER_PEARL)));
			context.runOnClient(client -> {
				client.player.setYRot(-90);
				client.player.setXRot(0);
			});
			context.waitTicks(3);
			context.getInput().holdKeyFor(options -> options.keyUse, 1);
			context.waitTicks(60);
			Vec3 thrown = server.computeOnServer(s -> {
				Entity horse = s.getPlayerList().getPlayers().getFirst().getVehicle();
				return horse == null ? null : horse.position();
			});
			check(thrown != null && thrown.x - home.x > 10, "the pearl should take the horse along, from " + home + " to " + thrown);
			context.getInput().holdKeyFor(options -> options.keyUp, 20);
			context.waitTicks(5);
			Vec3 ridden = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getVehicle().position());
			Vec3 riddenSeen = context.computeOnClient(client -> client.player.getVehicle() instanceof Horse horse ? horse.position() : null);
			check(ridden.x - thrown.x > 2, "the horse should walk on when steered, from " + thrown + " to " + ridden);
			check(riddenSeen != null && riddenSeen.distanceTo(ridden) < 1, "the client should see it at " + ridden + ", not at " + riddenSeen);

			// Home is a cell under a roof now, with a doorway. They arrive outside it, still riding.
			Vec3 cell = server.computeOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				BlockPos at = BlockPos.containing(start).offset(0, 0, 40);
				for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 3, 1))) {
					boolean air = pos.getX() == at.getX() && pos.getZ() >= at.getZ() && pos.getY() < at.getY() + 3;
					s.overworld().setBlockAndUpdate(pos, air ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
				}
				player.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, at, 0, 0), true), false);
				Teleportation.select(player, Teleportation.Selection.HOME);
				Teleportation.teleport(player);
				return Vec3.atBottomCenterOf(at);
			});
			context.waitTicks(20);
			Vec3 outside = server.computeOnServer(s -> {
				Entity horse = s.getPlayerList().getPlayers().getFirst().getVehicle();
				return horse == null ? null : horse.position();
			});
			check(outside != null && outside.z - cell.z > 1.5 && outside.distanceTo(cell) < 5, "they should arrive in front of the cell at " + cell + ", not at " + outside);
			Vec3 outsideSeen = context.computeOnClient(client -> client.player.getVehicle() instanceof Horse horse ? horse.position() : null);
			check(outsideSeen != null && outsideSeen.distanceTo(outside) < 1, "the client should see it at " + outside + ", not at " + outsideSeen);
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
