package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.enchanting.ModEnchantments;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sweeps Grapple casts onto clifftops, from different spots and directions, with the hook well back from the edge.
 * Holding jump once has to get the player up to the ground the hook is on every time, without the server refusing a move.
 */
final class GrappleClimbs {
	private static final int Y = 100;
	/** Where the cliff's face is. */
	private static final int FACE = 10;

	/** A cliff to climb. One press of jump has to get them {@code higher} than the ground the hook is on. */
	record Cliff(String name, double higher, Shape shape) {
		Cliff(String name, Shape shape) {
			this(name, 0, shape);
		}
	}

	/** What's at {@code x} blocks past the cliff's face, {@code y} blocks up and {@code z} along it. */
	interface Shape {
		Block at(int x, int y, int z);
	}

	private GrappleClimbs() {
	}

	static void sweep(ClientGameTestContext context, List<Cliff> cliffs) {
		sweep(context, cliffs, server -> { });
	}

	/** Runs {@code more} on the same server first. */
	static void sweep(ClientGameTestContext context, List<Cliff> cliffs, Consumer<TestServerContext> more) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			more.accept(server);
			List<String> failed = new ArrayList<>();
			for (Cliff cliff : cliffs) {
				build(server, cliff);
				giveRod(server);
				for (float yaw : new float[] {-90, -60}) {
					// At 1.2 the line goes over one block of the edge, and the body is partly in front of the next.
					for (double z : new double[] {0.5, 1.2}) {
						climb(context, server, cliff, yaw, z, false, failed);
						if (yaw == -90) {
							climb(context, server, cliff, yaw, z, true, failed);
						}
					}
				}
			}
			if (!failed.isEmpty()) {
				throw new AssertionError(failed.size() + " casts didn't get up the cliff:\n" + String.join("\n", failed));
			}
		}
	}

	/** A new one for each cliff, before the old one wears out. */
	static void giveRod(TestServerContext server) {
		server.runOnServer(s -> {
			ItemStack rod = new ItemStack(Items.FISHING_ROD);
			rod.enchant(s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.GRAPPLE), 1);
			player(s).getInventory().clearContent();
			player(s).getInventory().setItem(0, rod);
		});
	}

	private static void climb(ClientGameTestContext context, TestServerContext server, Cliff cliff, float yaw, double z, boolean forward, List<String> failed) {
		String cast = String.format(Locale.ROOT, "%s from z %.1f at %.0f%s", cliff.name(), z, yaw, forward ? ", pushing forward" : "");
		Vec3 hook = cast(context, server, z, yaw, -60);
		if (hook == null || hook.x < FACE + 3) {
			failed.add(cast + ": the hook is at " + hook);
			return;
		}
		// The ground the hook is on. Half a block lower will do, for an edge of slabs.
		double ground = Math.floor(hook.y) + cliff.higher() - 0.51;
		int putBack = timesPutBack(server);
		context.getInput().holdKey(options -> options.keyJump);
		if (forward) {
			context.getInput().holdKey(options -> options.keyUp);
		}
		double jolt = 0;
		Vec3 last = context.computeOnClient(client -> client.player.position());
		for (int i = 0; i < 150 && !up(context, ground); i++) {
			context.waitTick();
			Vec3 now = context.computeOnClient(client -> client.player.position());
			jolt = Math.max(jolt, now.distanceTo(last));
			last = now;
		}
		context.getInput().releaseKey(options -> options.keyJump);
		if (forward) {
			context.getInput().releaseKey(options -> options.keyUp);
		}
		context.waitTicks(15);
		putBack = timesPutBack(server) - putBack;
		if (!up(context, ground) || jolt > 1.5 || putBack > 0) {
			failed.add(String.format(Locale.ROOT, "%s: at %s, %.2f blocks in one tick, put back %d times, hook %s", cast, last, jolt, putBack, hook));
		}
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
	}

	/** A full cast from {@code z} along the cliff, 5.5 blocks from its face. Returns the hook, or null if it isn't stuck. */
	static Vec3 cast(ClientGameTestContext context, TestServerContext server, double z, float yaw, float pitch) {
		server.runOnServer(s -> player(s).connection.teleport(4.5, Y, z, yaw, pitch));
		context.waitTicks(5);
		context.runOnClient(client -> {
			client.player.setYRot(yaw);
			client.player.setXRot(pitch);
		});
		context.waitTicks(2);
		context.getInput().holdKeyFor(options -> options.keyUse, 25);
		for (int i = 0; i < 60 && hook(server) == null; i++) {
			context.waitTick();
		}
		context.waitTicks(3);
		return hook(server);
	}

	/** Whether they stand up there, or on a block jutting out at that height. Asks the client, which moves the player. */
	private static boolean up(ClientGameTestContext context, double ground) {
		return context.computeOnClient(client -> client.player.onGround() && client.player.getY() > ground && client.player.getX() > FACE - 1.3);
	}

	/** How often the server has set their position, as it does when it refuses a move. */
	static int timesPutBack(TestServerContext server) {
		return server.computeOnServer(s -> {
			try {
				Field teleports = ServerGamePacketListenerImpl.class.getDeclaredField("awaitingTeleport");
				teleports.setAccessible(true);
				return teleports.getInt(player(s).connection);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	static Vec3 hook(TestServerContext server) {
		return server.computeOnServer(s -> {
			GrappleRope rope = GrappleRope.holding(player(s).fishing);
			return rope == null ? null : rope.superawesomecraft$anchor();
		});
	}

	static void build(TestServerContext server, Cliff cliff) {
		server.runOnServer(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(-2, Y - 1, -4, 40, Y + 12, 34)) {
				BlockState state = (pos.getY() < Y ? Blocks.STONE : cliff.shape().at(pos.getX() - FACE, pos.getY() - Y, pos.getZ())).defaultBlockState();
				s.overworld().setBlockAndUpdate(pos, state);
			}
		});
	}

	static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
