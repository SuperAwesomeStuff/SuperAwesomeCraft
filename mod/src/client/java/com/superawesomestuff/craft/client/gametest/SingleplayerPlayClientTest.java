package com.superawesomestuff.craft.client.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** The same as {@link ServerPlayClientTest}, in a singleplayer world. Run with {@code ./gradlew runClientGametest}. */
public class SingleplayerPlayClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			BeaconPlay.play(context, singleplayer.getServer(), "singleplayer");
			MountPlay.play(context, singleplayer.getServer(), "singleplayer");
			CartPlay.play(context, singleplayer.getServer(), "singleplayer");
		}
	}
}
