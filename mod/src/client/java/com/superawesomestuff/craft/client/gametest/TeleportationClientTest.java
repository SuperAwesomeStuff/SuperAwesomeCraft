package com.superawesomestuff.craft.client.gametest;

import com.mojang.authlib.GameProfile;
import com.superawesomestuff.craft.client.TeleportationClient;
import com.superawesomestuff.craft.teleport.Teleportation;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.phys.Vec3;

/**
 * The Potion of Teleportation in a real game (docs/season-1/teleportation/README.md): a friend stands 40 blocks away. Holding
 * the potion and looking away, nothing is selected and it won't drink. Looking at the friend's head selects them, and holding
 * use drinks it and arrives next to them. Looking straight down selects home, and drinking goes back to spawn. Run with
 * {@code ./gradlew runClientGametest}.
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
			context.waitTicks(40);

			// Looking up at the sky: nothing selected, and the potion won't drink.
			context.runOnClient(client -> {
				client.player.setYRot(90);
				client.player.setXRot(-60);
			});
			context.waitTicks(3);
			check(context.computeOnClient(client -> TeleportationClient.selected() == null), "looking at the sky selects nothing");
			context.getInput().holdKeyFor(options -> options.keyUse, 45);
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
			context.takeScreenshot("teleport-friend-selected");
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
			context.takeScreenshot("teleport-home-selected");
			context.getInput().holdKeyFor(options -> options.keyUse, 45);
			context.waitTicks(10);
			Vec3 now = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());
			check(Math.hypot(now.x - start.x, now.z - start.z) < 24, "drinking while looking down goes home, at " + now);
			check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().getItem(0).getCount()) == 1,
				"two potions used");
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
