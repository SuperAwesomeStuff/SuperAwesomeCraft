package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.enchanting.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sweeps Grapple casts onto clifftops with all kinds of edges, from different spots and directions, with the hook well
 * back from the edge. Holding jump has to get the player up every time. A fence in the edge takes a second press, and one
 * on top of it stops them on the ledge in front.
 */
public class GrappleClifftopClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	private static final int HEIGHT = 6;
	/** Where the cliff's face is. */
	private static final int FACE = 10;

	/** What the top row of the cliff's edge is made of, or has on it. {@code z} is the way along it. */
	private enum Edge {
		FLAT(1), UNEVEN(1), SLAB(1), STAIRS(1), FENCE(2), RAIL(1);

		/** How many presses of jump it may take. */
		final int presses;

		Edge(int presses) {
			this.presses = presses;
		}

		BlockState at(int z, int y) {
			boolean top = y == HEIGHT - 1;
			boolean above = y == HEIGHT;
			return (switch (this) {
				case UNEVEN -> top || above && z % 3 == 0 ? Blocks.STONE : Blocks.AIR;
				case SLAB -> top ? Blocks.STONE_SLAB : Blocks.AIR;
				case STAIRS -> top ? Blocks.STONE_STAIRS : Blocks.AIR;
				case FENCE -> top ? Blocks.OAK_FENCE : Blocks.AIR;
				case RAIL -> top ? Blocks.STONE : above ? Blocks.OAK_FENCE : Blocks.AIR;
				case FLAT -> top ? Blocks.STONE : Blocks.AIR;
			}).defaultBlockState();
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			List<String> failed = new ArrayList<>();
			for (Edge edge : Edge.values()) {
				build(server, edge);
				giveRod(server);
				for (float yaw : new float[] {-90, -60}) {
					// At 1.2 the line goes over one block of the edge, and the body is partly in front of the next.
					for (double z : new double[] {0.5, 1.2}) {
						for (boolean forward : new boolean[] {false, true}) {
							climb(context, server, edge, yaw, z, forward, failed);
						}
					}
				}
			}
			if (!failed.isEmpty()) {
				throw new AssertionError(failed.size() + " casts didn't get up the cliff:\n" + String.join("\n", failed));
			}
		}
	}

	/** A new one for each edge, before the old one wears out. */
	private static void giveRod(TestServerContext server) {
		server.runOnServer(s -> {
			ItemStack rod = new ItemStack(Items.FISHING_ROD);
			rod.enchant(s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.GRAPPLE), 1);
			player(s).getInventory().clearContent();
			player(s).getInventory().setItem(0, rod);
		});
	}

	private static void climb(ClientGameTestContext context, TestServerContext server, Edge edge, float yaw, double z, boolean forward, List<String> failed) {
		String cast = String.format(Locale.ROOT, "%s from z %.1f at %.0f%s", edge, z, yaw, forward ? ", pushing forward" : "");
		server.runOnServer(s -> player(s).connection.teleport(4.5, Y, z, yaw, -60));
		context.waitTicks(5);
		context.runOnClient(client -> {
			client.player.setYRot(yaw);
			client.player.setXRot(-60);
		});
		context.waitTicks(2);
		context.getInput().holdKeyFor(options -> options.keyUse, 25);
		for (int i = 0; i < 60 && hook(server) == null; i++) {
			context.waitTick();
		}
		context.waitTicks(3);
		Vec3 hook = hook(server);
		if (hook == null || hook.x < FACE + 3 || hook.y < Y + HEIGHT) {
			failed.add(cast + ": the hook is at " + hook);
			return;
		}
		if (forward) {
			context.getInput().holdKey(options -> options.keyUp);
		}
		double jolt = 0;
		Vec3 last = context.computeOnClient(client -> client.player.position());
		for (int press = 0; press < edge.presses && !up(context); press++) {
			context.getInput().holdKey(options -> options.keyJump);
			for (int i = 0; i < 80 / edge.presses + 20 && !up(context); i++) {
				context.waitTick();
				Vec3 now = context.computeOnClient(client -> client.player.position());
				jolt = Math.max(jolt, now.distanceTo(last));
				last = now;
			}
			context.getInput().releaseKey(options -> options.keyJump);
			context.waitTicks(10);
			last = context.computeOnClient(client -> client.player.position());
		}
		if (forward) {
			context.getInput().releaseKey(options -> options.keyUp);
		}
		context.waitTicks(5);
		if (!up(context) || jolt > 1.5) {
			failed.add(String.format(Locale.ROOT, "%s: at %s, %.2f blocks in one tick", cast, server.computeOnServer(s -> player(s).position()), jolt));
		}
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
	}

	/** Asks the client, which moves the player. */
	private static boolean up(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.player.onGround() && client.player.getY() > Y + HEIGHT - 0.51 && client.player.getX() > FACE - 0.3);
	}

	private static Vec3 hook(TestServerContext server) {
		return server.computeOnServer(s -> {
			GrappleRope rope = GrappleRope.holding(player(s).fishing);
			return rope == null ? null : rope.superawesomecraft$anchor();
		});
	}

	private static void build(TestServerContext server, Edge edge) {
		server.runOnServer(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(-2, Y - 1, -4, 40, Y + HEIGHT + 2, 34)) {
				int y = pos.getY() - Y;
				BlockState state = y < 0 || pos.getX() >= FACE && y < HEIGHT ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
				if (pos.getX() == FACE && y >= HEIGHT - 1) {
					state = edge.at(pos.getZ(), y);
				}
				s.overworld().setBlockAndUpdate(pos, state);
			}
		});
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
