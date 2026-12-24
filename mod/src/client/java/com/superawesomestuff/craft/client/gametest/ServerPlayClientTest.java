package com.superawesomestuff.craft.client.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;

/**
 * Beacons, horses and minecarts, one after the other on one dedicated server: opening a world takes longer than most of
 * them. Each builds its own place and clears what it needs. Run with {@code ./gradlew runClientGametest}.
 */
public class ServerPlayClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			BeaconPlay.play(context, server, "server");
			MountPlay.play(context, server, "server");
			CartPlay.play(context, server, "server");
		}
	}
}
