package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.cart.Carts;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

/**
 * Minecarts in a real game (docs/season-1/getting-around/README.md#minecarts): a real player rides a normal minecart
 * and then a copper classic minecart down the same powered track. The normal cart, on the experimental physics, goes
 * far past vanilla's 8 blocks a second; the classic cart keeps it. Both carts are photographed side by side. Runs in
 * singleplayer and on a dedicated server, as the playtest does. Run with {@code ./gradlew runClientGametest}.
 */
public class CartClientTest implements FabricClientGameTest {
	private static final int Y = 150;
	private static final int LENGTH = 160;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			ride(context, singleplayer.getServer(), "singleplayer");
		}
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			ride(context, server, "server");
		}
	}

	private static void ride(ClientGameTestContext context, TestServerContext server, String where) {
		server.runCommand("time set noon");
		server.runCommand("gamerule advance_time false");
		server.runCommand("weather clear");
		server.runCommand("gamemode creative @a");
		// Two parallel tracks running east: powered rails on redstone blocks all the way, for the normal cart at z 0 and
		// the classic cart at z 3.
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int x = -4; x <= LENGTH + 4; x++) {
				for (int z = -3; z <= 6; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState());
					for (int y = Y; y < Y + 4; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
				for (int z : new int[] {0, 3}) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.REDSTONE_BLOCK.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y, z), Blocks.POWERED_RAIL.defaultBlockState()
						.setValue(PoweredRailBlock.SHAPE, RailShape.EAST_WEST).setValue(PoweredRailBlock.POWERED, true));
				}
			}
			// Stop blocks at the far end.
			level.setBlockAndUpdate(new BlockPos(LENGTH + 4, Y, 0), Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(new BlockPos(LENGTH + 4, Y, 3), Blocks.STONE.defaultBlockState());
		});
		context.waitTicks(10);

		// Both carts side by side for a photo.
		java.util.UUID normal = spawn(server, EntityTypes.MINECART, 3);
		java.util.UUID classic = spawn(server, Carts.CLASSIC_MINECART, 3 + 3);
		check(server.computeOnServer(s -> ((AbstractMinecart) s.overworld().getEntity(normal)).getBehavior() instanceof NewMinecartBehavior), where,
			"a normal minecart should use the new physics");
		check(server.computeOnServer(s -> ((AbstractMinecart) s.overworld().getEntity(classic)).getBehavior() instanceof OldMinecartBehavior), where,
			"a classic minecart should keep the old physics");
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.connection.teleport(0.5, Y + 2.2, -2.5, -35, 35);
		});
		context.waitTicks(30);
		context.takeScreenshot(where + "-carts-side-by-side");

		double fast = run(context, server, normal, where + "-cart-normal");
		double slow = run(context, server, classic, where + "-cart-classic");
		check(fast > 12, where, "the normal cart should go well past 8 blocks a second, went " + fast);
		check(slow <= 8.2, where, "the classic cart should keep vanilla's 8 blocks a second, went " + slow);
		System.out.printf("[CartClientTest] %s: normal cart %.1f blocks/s, classic cart %.1f blocks/s%n", where, fast, slow);
	}

	/** Spawns a cart at the start of the track on row {@code z}, returning its UUID (ids change when a chunk reloads). */
	private static java.util.UUID spawn(TestServerContext server, EntityType<? extends AbstractMinecart> type, int z) {
		int row = z > 3 ? 3 : 0;
		return server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			AbstractMinecart cart = type.create(level, EntitySpawnReason.COMMAND);
			cart.snapTo(1.5, Y + 0.0625, row + 0.5, -90, 0);
			level.addFreshEntity(cart);
			return cart.getUUID();
		});
	}

	/** Puts the player in the cart, lets the powered track carry it, and returns its top speed in blocks a second. */
	private static double run(ClientGameTestContext context, TestServerContext server, java.util.UUID id, String shot) {
		// Back to the start first, so the cart's chunk is loaded.
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().connection.teleport(1.5, Y + 2, -2.5, -90, 10));
		context.waitTicks(40);
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
			AbstractMinecart cart = (AbstractMinecart) s.overworld().getEntity(id);
			player.connection.teleport(cart.getX(), cart.getY(), cart.getZ(), -90, 10);
			player.startRiding(cart);
			cart.setDeltaMovement(new Vec3(0.1, 0, 0));
		});
		// Speed over 10 server ticks at a time: the client and server ticks don't line up one to one.
		double top = 0;
		double[] last = sample(server, id);
		for (int tick = 0; tick < 120; tick++) {
			context.waitTick();
			double[] now = sample(server, id);
			if (now[1] - last[1] >= 10) {
				top = Math.max(top, Math.abs(now[0] - last[0]) / (now[1] - last[1]) * 20);
				last = now;
			}
			if (tick == 50) {
				context.takeScreenshot(shot);
			}
			if (now[0] > LENGTH - 2) {
				break;
			}
		}
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().stopRiding());
		context.waitTicks(5);
		return top;
	}

	/** The cart's x and the server's tick count. */
	private static double[] sample(TestServerContext server, java.util.UUID id) {
		return server.computeOnServer(s -> new double[] {s.overworld().getEntity(id).getX(), s.getTickCount()});
	}

	private static void check(boolean condition, String where, String message) {
		if (!condition) {
			throw new AssertionError(where + ": " + message);
		}
	}
}
