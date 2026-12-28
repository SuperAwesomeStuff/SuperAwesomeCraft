package com.superawesomestuff.craft.client.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Takes the wiki's pictures of sets in the Nether. */
public class WikiNetherClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		WikiScenes.play(context, WikiScenes::nether);
	}
}
