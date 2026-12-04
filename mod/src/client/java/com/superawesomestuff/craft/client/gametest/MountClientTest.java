package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.mount.MountStats;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;

/**
 * Horses in a real game (docs/season-1/getting-around/README.md#horses-donkeys-and-mules): a real player rides a horse
 * with the real forward key straight through a wall of leaves, with the horse's top speed showing above the bar. Runs
 * in singleplayer and on a dedicated server. Screenshots go to build/clientgametest/screenshots. Run with
 * {@code ./gradlew runClientGametest}.
 */
public class MountClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	/** The horse's speed attribute: 12.95 blocks a second. */
	private static final double SPEED = 0.3;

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
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int x = -4; x <= 44; x++) {
				for (int z = -6; z <= 6; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.GRASS_BLOCK.defaultBlockState());
					for (int y = Y; y < Y + 8; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
			// A wall of leaves, three thick and five high, across the path.
			for (int x = 15; x <= 17; x++) {
				for (int z = -6; z <= 6; z++) {
					for (int y = Y; y < Y + 5; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
					}
				}
			}
			Horse horse = EntityTypes.HORSE.create(level, EntitySpawnReason.COMMAND);
			horse.setTamed(true);
			horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED);
			horse.snapTo(2.5, Y, 0.5, -90, 0);
			level.addFreshEntity(horse);
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.connection.teleport(2.5, Y, 0.5, -90, 0);
			player.startRiding(horse);
		});
		context.waitTicks(20);
		context.runOnClient(client -> {
			client.player.setYRot(-90);
			client.player.setXRot(10);
		});
		check(context.computeOnClient(client -> client.player.getVehicle() instanceof AbstractHorse), where, "the player should be riding the horse");
		double shown = context.computeOnClient(client -> MountStats.blocksPerSecond((AbstractHorse) client.player.getVehicle()));
		check(Math.abs(shown - SPEED * MountStats.BLOCKS_PER_SECOND) < 0.05, where, "the readout should show 13.0, shows " + shown);
		context.takeScreenshot(where + "-horse-speed");

		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(16);
		context.takeScreenshot(where + "-horse-in-leaves");
		context.waitTicks(30);
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(10);
		double x = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getVehicle().getX());
		check(x > 18, where, "the ridden horse should be through the leaves, at x " + x);
		context.takeScreenshot(where + "-horse-through");

		// Off the horse, the leaves are solid again: walking into them stops the player.
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.stopRiding();
			player.connection.teleport(12.5, Y, 0.5, -90, 0);
		});
		context.waitTicks(10);
		context.runOnClient(client -> client.player.setYRot(-90));
		context.getInput().holdKeyFor(options -> options.keyUp, 40);
		double walked = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getX());
		check(walked < 15, where, "a player on foot should be stopped by the leaves, at x " + walked);
	}

	private static void check(boolean condition, String where, String message) {
		if (!condition) {
			throw new AssertionError(where + ": " + message);
		}
	}
}
