package com.superawesomestuff.craft.client.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Takes the wiki's pictures of screens and the locator bar. */
public class WikiScreensClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		WikiScenes.play(context, scenes -> {
			scenes.screens();
			scenes.locatorBar();
		});
	}
}
