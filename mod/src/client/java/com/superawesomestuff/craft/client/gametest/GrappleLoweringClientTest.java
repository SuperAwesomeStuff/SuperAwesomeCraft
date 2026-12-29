package com.superawesomestuff.craft.client.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Sweeps lowering with sneak onto rough ground, swinging this way and that. Sneaking close over an edge is where the
 * server used to refuse moves.
 */
public class GrappleLoweringClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	private static final int CEILING = 9;
	private static final int CASTS = 36;

	@Override
	public void runTest(ClientGameTestContext context) {
		List<Function<Options, KeyMapping>> ways = List.of(options -> options.keyUp, options -> options.keyLeft, options -> options.keyDown, options -> options.keyRight);
		context.getInput().resizeWindow(1280, 720);
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			server.runCommand("gamemode survival @a");
			Random random = new Random(87);
			server.runOnServer(s -> {
				for (BlockPos pos : BlockPos.betweenClosed(-14, Y - 1, -14, 14, Y + CEILING, 14)) {
					Block block = pos.getY() < Y || pos.getY() == Y + CEILING ? Blocks.STONE : Blocks.AIR;
					s.overworld().setBlockAndUpdate(pos, block.defaultBlockState());
				}
				for (int i = 0; i < 70; i++) {
					int x = random.nextInt(24) - 12;
					int z = random.nextInt(24) - 12;
					int top = Y + random.nextInt(2);
					for (BlockPos pos : BlockPos.betweenClosed(x, Y, z, x + random.nextInt(2), top, z + random.nextInt(2))) {
						if (Math.abs(pos.getX()) > 1 || Math.abs(pos.getZ()) > 1) {
							s.overworld().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
						}
					}
				}
			});
			List<String> failed = new ArrayList<>();
			int lowered = 0;
			for (int cast = 0; cast < CASTS; cast++) {
				if (cast % 12 == 0) {
					GrappleClimbs.giveRod(server);
				}
				float yaw = random.nextInt(360) - 180;
				float pitch = -45 - random.nextInt(30);
				server.runOnServer(s -> GrappleClimbs.player(s).connection.teleport(0.5, Y, 0.5, yaw, pitch));
				context.waitTicks(5);
				context.runOnClient(client -> {
					client.player.setYRot(yaw);
					client.player.setXRot(pitch);
				});
				context.waitTicks(2);
				context.getInput().holdKeyFor(options -> options.keyUse, 15);
				for (int i = 0; i < 30 && GrappleClimbs.hook(server) == null; i++) {
					context.waitTick();
				}
				if (GrappleClimbs.hook(server) == null) {
					continue;
				}
				lowered++;
				int putBack = GrappleClimbs.timesPutBack(server);
				// Up off the ground, then down again, with the keys swinging them about. A tap of jump in between stands them up.
				context.getInput().holdKeyFor(options -> options.keyJump, 12);
				for (int down = 0; down < 2; down++) {
					context.getInput().holdKey(options -> options.keyShift);
					for (int i = 0; i < 3; i++) {
						Function<Options, KeyMapping> way = ways.get(random.nextInt(4));
						context.getInput().holdKeyFor(way::apply, 8);
					}
					context.getInput().releaseKey(options -> options.keyShift);
					context.getInput().holdKeyFor(options -> options.keyJump, 5);
				}
				putBack = GrappleClimbs.timesPutBack(server) - putBack;
				if (putBack > 0) {
					failed.add("cast " + cast + " at " + yaw + ", " + pitch + ": " + putBack);
				}
				context.getInput().pressKey(options -> options.keyUse);
				context.waitTicks(3);
			}
			if (lowered < CASTS / 2) {
				throw new AssertionError("Only " + lowered + " casts stuck");
			}
			if (!failed.isEmpty()) {
				throw new AssertionError("The server put them back while they lowered themselves, in " + failed.size() + " of " + lowered + " casts:\n" + String.join("\n", failed));
			}
		}
	}
}
