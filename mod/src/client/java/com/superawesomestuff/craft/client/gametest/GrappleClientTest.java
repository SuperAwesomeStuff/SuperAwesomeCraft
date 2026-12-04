package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.enchanting.GrappleRope;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Grapple in a real game (docs/season-1/getting-around/README.md#grapple-fishing-rod-enchantment). A real player casts a
 * Grapple rod with the real use key, as far as a normal fishing rod casts, at a four-block wall. The hook sticks and holds
 * still, holding use winches them up, the rope holds them past the server's floating limit, and a jump close to the hook
 * hops them over the edge onto the top. A jump while standing just lets go. Then they hook a low roof, swing under it,
 * and find the rod won't cast again until they've landed; and the same rod cast into water fishes as normal. Runs in singleplayer and on a dedicated server. Run with
 * {@code ./gradlew runClientGametest}.
 */
public class GrappleClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	/** The wall's near face is at x 10; its top is at Y + WALL. */
	private static final int WALL = 4;
	/** The roof's underside is at Y + ROOF. */
	private static final int ROOF = 5;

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
			for (int x = -16; x <= 44; x++) {
				for (int z = -6; z <= 6; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState());
					for (int y = Y; y < Y + 10; y++) {
						boolean wall = x >= 10 && x <= 16;
						level.setBlockAndUpdate(new BlockPos(x, y, z), wall && y < Y + WALL ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
					}
				}
			}
			// A low roof to swing from, from x 22 on.
			for (int x = 22; x <= 44; x++) {
				for (int z = -6; z <= 6; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y + ROOF, z), Blocks.NETHERRACK.defaultBlockState());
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
		});

		// The wall: cast from 2.5 blocks back, near its top.
		stand(context, server, new Vec3(7.5, Y, 0.5), -90, -47);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(25);
		Vec3 anchor = anchor(server);
		check(anchor != null, where, "the hook should stick to the wall");
		check(Math.abs(anchor.x - 10) < 0.2 || anchor.y > Y + WALL - 0.2, where, "the hook should be on the wall, at " + anchor);
		// It holds still on the client too.
		double drift = 0;
		for (int i = 0; i < 20; i++) {
			context.waitTick();
			Vec3 seen = context.computeOnClient(client -> client.player.fishing == null ? Vec3.ZERO : client.player.fishing.position());
			drift = Math.max(drift, seen.distanceTo(anchor));
		}
		check(drift < 0.05, where, "the stuck hook should hold still, drifted " + drift);
		context.takeScreenshot(where + "-grapple-stuck");

		// Hold use: the winch hauls the player up.
		double startY = playerY(server);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(40);
		context.getInput().releaseKey(options -> options.keyUse);
		double winched = playerY(server);
		double reeled = new Vec3(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getX()), winched + 1.2, 0.5).distanceTo(anchor);
		check(winched > startY + 0.8 && reeled < 2.2, where, "holding use should winch the player up to the hook at " + anchor + ", from " + startY + " to " + winched);
		// The rope holds them there past the server's 80-tick floating limit, without a kick.
		context.waitTicks(100);
		double hanging = playerY(server);
		check(Math.abs(hanging - winched) < 1 && !onGround(server), where, "the rope should hold the player up, at " + hanging);
		context.takeScreenshot(where + "-grapple-hanging");
		// Jump close to the hook: hop up over the edge and onto the wall.
		context.getInput().holdKeyFor(options -> options.keyJump, 3);
		context.waitTicks(30);
		check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().fishing == null), where, "jumping should let go of the rope");
		Vec3 landed = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());
		check(landed.y >= Y + WALL - 0.01 && landed.x > 10, where, "the hop should land the player on top of the wall, at " + landed);
		context.takeScreenshot(where + "-grapple-hopped");

		// Standing on the ground, a jump just lets go: no hop.
		stand(context, server, new Vec3(7.5, Y, 0.5), -90, -20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(25);
		check(anchor(server) != null, where, "the hook should stick again");
		context.getInput().holdKeyFor(options -> options.keyJump, 3);
		double top = 0;
		for (int i = 0; i < 20; i++) {
			context.waitTick();
			top = Math.max(top, playerY(server));
		}
		check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().fishing == null), where, "a jump on the ground should let go");
		check(top < Y + 1.4, where, "a jump on the ground should be a normal jump, rose to " + top);

		// Under the roof: hook it ahead, winch off the ground, and swing under and past the hook.
		stand(context, server, new Vec3(24.5, Y, 0.5), -90, -60);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(25);
		Vec3 roofHook = anchor(server);
		check(roofHook != null && Math.abs(roofHook.y - (Y + ROOF)) < 0.2, where, "the hook should stick to the roof, at " + roofHook);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(12);
		context.getInput().releaseKey(options -> options.keyUse);
		double furthest = 0;
		for (int i = 0; i < 40; i++) {
			context.waitTick();
			furthest = Math.max(furthest, server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getX()));
			if (i == 8) {
				context.takeScreenshot(where + "-grapple-swinging");
			}
		}
		check(furthest > roofHook.x + 0.3, where, "the player should swing past under the hook at x " + roofHook.x + ", got to " + furthest);
		// Winch up off the ground, let go, and try to cast again before landing: no hook in mid-air.
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(20);
		context.getInput().releaseKey(options -> options.keyUse);
		context.getInput().holdKeyFor(options -> options.keyJump, 2);
		check(!onGround(server), where, "the player should still be in the air after letting go");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
		check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().fishing == null), where, "a Grapple rod shouldn't cast in mid-air");
		context.waitTicks(30);
		// Back on the ground it casts again.
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(25);
		check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().fishing != null), where, "on the ground the rod should cast");
		context.getInput().holdKeyFor(options -> options.keyJump, 3);
		context.waitTicks(20);

		// Cast into water: it fishes like a normal rod.
		stand(context, server, new Vec3(-1.5, Y, 0.5), 90, 20);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(40);
		boolean bobbing = server.computeOnServer(s -> {
			FishingHook h = s.getPlayerList().getPlayers().getFirst().fishing;
			return h != null && GrappleRope.holding(h) == null && h.level().getFluidState(h.blockPosition()).is(FluidTags.WATER);
		});
		check(bobbing, where, "cast into water, the hook should bob like a normal bobber");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
	}

	/** Puts the player on the ground at {@code at}, facing {@code yaw}, looking {@code pitch}. */
	private static void stand(ClientGameTestContext context, TestServerContext server, Vec3 at, float yaw, float pitch) {
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.setHealth(player.getMaxHealth());
			player.connection.teleport(at.x, at.y, at.z, yaw, pitch);
		});
		context.waitTicks(15);
		context.runOnClient(client -> {
			client.player.setYRot(yaw);
			client.player.setXRot(pitch);
		});
		context.waitTicks(3);
	}

	/** Where the player's hook is stuck, or null if it isn't. */
	private static Vec3 anchor(TestServerContext server) {
		return server.computeOnServer(s -> {
			GrappleRope rope = GrappleRope.holding(s.getPlayerList().getPlayers().getFirst().fishing);
			return rope == null ? null : rope.superawesomecraft$anchor();
		});
	}

	private static double playerY(TestServerContext server) {
		return server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getY());
	}

	private static boolean onGround(TestServerContext server) {
		return server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().onGround());
	}

	private static void check(boolean condition, String where, String message) {
		if (!condition) {
			throw new AssertionError(where + ": " + message);
		}
	}
}
