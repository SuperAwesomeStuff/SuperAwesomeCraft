package com.superawesomestuff.craft.client.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

/**
 * The locator bar shows players' faces (see {@code LocatorBarHeadsMixin}). A second player joins and stands ahead of the
 * real one; the client should know them and track their waypoint, and the screenshot shows the face on the bar. Run with
 * {@code ./gradlew runClientGametest}.
 */
public class LocatorBarClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			var server = singleplayer.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode survival @a");
			UUID friend = UUID.nameUUIDFromBytes("locator-friend".getBytes());
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.connection.teleport(0.5, 120, 0.5, 0, 0);
				player.getAbilities().flying = true;
				player.getAbilities().mayfly = true;
				player.onUpdateAbilities();
				CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(friend, "Friend"), false);
				ServerPlayer other = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
				Connection connection = new Connection(PacketFlow.SERVERBOUND);
				new EmbeddedChannel(connection);
				s.getPlayerList().placeNewPlayer(connection, other, cookie);
				other.teleportTo(10.5, 120, 60.5);
				other.getAbilities().flying = true;
				other.onUpdateAbilities();
				// A real player ticks through their connection; this one has none, and the locator bar skips anything that hasn't ticked.
				other.baseTick();
				s.overworld().getWaypointManager().updateWaypoint(other);
			});
			context.waitTicks(60);
			boolean known = context.computeOnClient(client -> client.getConnection().getPlayerInfo(friend) != null);
			if (!known) {
				throw new AssertionError("the client should know the second player");
			}
			boolean[] tracked = {false};
			context.runOnClient(client -> client.player.connection.getWaypointManager().forEachWaypoint(client.player,
				waypoint -> tracked[0] |= waypoint.id().left().map(friend::equals).orElse(false)));
			if (!tracked[0]) {
				throw new AssertionError("the locator bar should track the second player");
			}
			context.takeScreenshot("locator-bar-face");
		}
	}
}
