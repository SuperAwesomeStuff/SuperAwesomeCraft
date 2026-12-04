package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.enchanting.ModEnchantments;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Grapple in a real game (docs/season-1/getting-around/README.md#grapple-fishing-rod-enchantment): a real player casts
 * a Grapple rod with the real use key at the face of a ten-block wall, the hook sticks, and using the rod again pulls
 * them up and onto the top. Then the same rod cast into water fishes as normal. Runs in singleplayer and on a dedicated
 * server. Run with {@code ./gradlew runClientGametest}.
 */
public class GrappleClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	/** The wall's near face is at x 10; its top is at Y + WALL. */
	private static final int WALL = 10;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			grapple(context, singleplayer.getServer(), "singleplayer");
		}
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			grapple(context, server, "server");
		}
	}

	private static void grapple(ClientGameTestContext context, TestServerContext server, String where) {
		server.runCommand("time set noon");
		server.runCommand("gamerule advance_time false");
		server.runCommand("weather clear");
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int x = -16; x <= 20; x++) {
				for (int z = -6; z <= 6; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState());
					for (int y = Y; y < Y + WALL + 6; y++) {
						boolean wall = x >= 10 && x <= 16;
						level.setBlockAndUpdate(new BlockPos(x, y, z), wall && y < Y + WALL ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
					}
				}
			}
			// A pond behind the player for the fishing check.
			for (int x = -14; x <= -3; x++) {
				for (int z = -4; z <= 4; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.WATER.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 2, z), Blocks.WATER.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 3, z), Blocks.STONE.defaultBlockState());
				}
			}
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			ItemStack rod = new ItemStack(Items.FISHING_ROD);
			rod.enchant(s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.GRAPPLE), 1);
			player.getInventory().clearContent();
			player.getInventory().setItem(0, rod);
			player.getInventory().setSelectedSlot(0);
			player.connection.teleport(0.5, Y, 0.5, -90, 0);
		});
		context.waitTicks(20);
		// Aim at the wall's face, just under its top.
		double eye = 1.62, dx = 9.5, dy = WALL - 0.5 - eye;
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, dx));
		context.runOnClient(client -> {
			client.player.setYRot(-90);
			client.player.setXRot(pitch);
		});
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(20);
		double[] hook = server.computeOnServer(s -> {
			FishingHook h = s.getPlayerList().getPlayers().getFirst().fishing;
			return h == null ? null : new double[] {h.getX(), h.getY()};
		});
		check(hook != null, where, "the hook should still be out");
		check(Math.abs(hook[0] - 10) < 0.6 && hook[1] > Y + WALL - 2.5, where, "the hook should stick to the wall near the top, at " + hook[0] + ", " + hook[1]);
		context.takeScreenshot(where + "-grapple-stuck");

		context.getInput().pressKey(options -> options.keyUse);
		for (int i = 0; i < 50; i++) {
			context.waitTick();
			if (i == 9) {
				context.takeScreenshot(where + "-grapple-flying");
			}
		}
		double[] at = server.computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			return new double[] {p.getX(), p.getY()};
		});
		check(at[1] >= Y + WALL - 0.01 && at[0] > 10, where, "the pull should land the player on top of the wall, at " + at[0] + ", " + at[1]);
		check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().fishing == null), where, "the hook should be reeled in");
		context.takeScreenshot(where + "-grapple-on-top");

		// Cast into water: it fishes like a normal rod.
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(-1.5, Y, 0.5, 90, 40));
		context.waitTicks(10);
		context.runOnClient(client -> {
			client.player.setYRot(90);
			client.player.setXRot(40);
		});
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(40);
		boolean bobbing = server.computeOnServer(s -> {
			FishingHook h = s.getPlayerList().getPlayers().getFirst().fishing;
			return h != null && h.level().getFluidState(h.blockPosition()).is(net.minecraft.tags.FluidTags.WATER);
		});
		check(bobbing, where, "cast into water, the hook should bob like a normal bobber");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
	}

	private static void check(boolean condition, String where, String message) {
		if (!condition) {
			throw new AssertionError(where + ": " + message);
		}
	}
}
