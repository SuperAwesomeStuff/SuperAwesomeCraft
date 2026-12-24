package com.superawesomestuff.craft.client.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.beacon.BeaconPower;
import com.superawesomestuff.craft.beacon.PowerBeacon;
import com.superawesomestuff.craft.beacon.PowerBeaconMenu;
import com.superawesomestuff.craft.client.PowerBeaconScreen;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The power beacon in a real game (docs/season-1/beacons/README.md). A real player opens a beacon on a netherite and iron
 * pyramid (313 power), left-clicks Haste three times and Speed once with the real mouse, gets Haste III and Speed I from it,
 * finds Night Vision can't be afforded, then right-clicks Speed off. Runs in singleplayer and on a dedicated server. Run
 * with {@code ./gradlew runClientGametest}.
 */
public class BeaconClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	private static final BlockPos BEACON = new BlockPos(0, Y, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			beacon(context, singleplayer.getServer(), "singleplayer");
		}
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			beacon(context, server, "server");
		}
	}

	private static void beacon(ClientGameTestContext context, TestServerContext server, String where) {
		server.runCommand("time set noon");
		server.runCommand("gamerule advance_time false");
		server.runCommand("weather clear");
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int x = -8; x <= 8; x++) {
				for (int z = -8; z <= 8; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 3, z), Blocks.STONE.defaultBlockState());
					for (int y = Y - 2; y < Y + 40; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
			layer(level, 1, Blocks.NETHERITE_BLOCK);
			layer(level, 2, Blocks.IRON_BLOCK);
			level.setBlockAndUpdate(BEACON, Blocks.BEACON.defaultBlockState());
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().clearContent();
			player.removeAllEffects();
			player.connection.teleport(0.5, Y, 3.5, 180, 20);
		});
		// The beam and the pyramid are checked every 4 seconds.
		context.waitTicks(100);
		String state = server.computeOnServer(s -> {
			PowerBeacon b = beacon(s.overworld());
			return b.superawesomecraft$power() + " power, " + b.superawesomecraft$layers() + " layers, surface at "
				+ s.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, 0, 0) + ", beam "
				+ ((net.minecraft.world.level.block.entity.BeaconBlockEntity) b).getBeamSections().size();
		});
		check(state.startsWith((9 * 32 + 25) + " power"), where, "the pyramid should give 313 power: " + state);

		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			s.overworld().getBlockState(BEACON).useWithoutItem(s.overworld(), player,
				new BlockHitResult(Vec3.atCenterOf(BEACON), net.minecraft.core.Direction.SOUTH, BEACON, false));
		});
		context.waitForScreen(PowerBeaconScreen.class);
		context.waitTicks(5);
		context.takeScreenshot(where + "-beacon-empty");

		int haste = BeaconPower.index(MobEffects.HASTE);
		int speed = BeaconPower.index(MobEffects.SPEED);
		int nightVision = BeaconPower.index(MobEffects.NIGHT_VISION);
		for (int i = 0; i < 3; i++) {
			click(context, haste, InputConstants.MOUSE_BUTTON_LEFT);
		}
		click(context, speed, InputConstants.MOUSE_BUTTON_LEFT);
		click(context, nightVision, InputConstants.MOUSE_BUTTON_LEFT);
		check(server.computeOnServer(s -> beacon(s.overworld()).superawesomecraft$steps()).equals(List.of(haste, haste, haste, speed)), where,
			"three Haste clicks and a Speed click should set Haste III and Speed I, with no power left for Night Vision");
		check(context.computeOnClient(client -> ((PowerBeaconScreen) client.gui.screen()).getMenu().range()) == 33, where,
			"the screen should show 13 power left over: 33 blocks");
		hover(context, haste);
		context.takeScreenshot(where + "-beacon-set");

		// The effects arrive on the next 4-second pulse.
		context.waitTicks(100);
		MobEffectInstance[] effects = server.computeOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			return new MobEffectInstance[] {player.getEffect(MobEffects.HASTE), player.getEffect(MobEffects.SPEED)};
		});
		check(effects[0] != null && effects[0].getAmplifier() == 2, where, "the player should have Haste III, has " + effects[0]);
		check(effects[1] != null && effects[1].getAmplifier() == 0, where, "the player should have Speed I, has " + effects[1]);

		click(context, speed, InputConstants.MOUSE_BUTTON_RIGHT);
		check(server.computeOnServer(s -> beacon(s.overworld()).superawesomecraft$steps()).equals(List.of(haste, haste, haste)), where,
			"right-clicking Speed should take it off");
		check(context.computeOnClient(client -> ((PowerBeaconScreen) client.gui.screen()).getMenu().range()) == 133, where,
			"with Speed off, 113 power is left over: 133 blocks");
		hover(context, nightVision);
		context.takeScreenshot(where + "-beacon-can-add");
		// A big beacon that lost blocks, as the server would describe it: levels past X, and too little power for them.
		context.runOnClient(client -> {
			PowerBeaconMenu menu = ((PowerBeaconScreen) client.gui.screen()).getMenu();
			menu.setData(5 + speed, 14);
			menu.setData(5 + BeaconPower.EFFECTS.size() + speed, 9);
		});
		hover(context, speed);
		context.takeScreenshot(where + "-beacon-short-of-power");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(5);
	}

	private static void layer(ServerLevel level, int step, Block block) {
		for (int x = -step; x <= step; x++) {
			for (int z = -step; z <= step; z++) {
				level.setBlockAndUpdate(BEACON.offset(x, -step, z), block.defaultBlockState());
			}
		}
	}

	private static PowerBeacon beacon(ServerLevel level) {
		return (PowerBeacon) level.getBlockEntity(BEACON);
	}

	private static double[] tile(ClientGameTestContext context, int effect) {
		return context.computeOnClient(client -> {
			int[] at = ((PowerBeaconScreen) client.gui.screen()).effectCenter(effect);
			return new double[] {
				(double) at[0] * client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth(),
				(double) at[1] * client.getWindow().getScreenHeight() / client.getWindow().getGuiScaledHeight()};
		});
	}

	private static void hover(ClientGameTestContext context, int effect) {
		double[] at = tile(context, effect);
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
	}

	private static void click(ClientGameTestContext context, int effect, int button) {
		hover(context, effect);
		context.getInput().pressMouse(button);
		context.waitTicks(4);
	}

	private static void check(boolean condition, String where, String message) {
		if (!condition) {
			throw new AssertionError(where + ": " + message);
		}
	}
}
