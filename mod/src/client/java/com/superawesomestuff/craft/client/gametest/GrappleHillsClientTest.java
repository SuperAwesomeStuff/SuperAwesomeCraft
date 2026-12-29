package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.gametest.GrappleClimbs.Cliff;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Sweeps climbs up cliffs with ground that goes on rising behind the edge, and with edges that aren't straight. See {@link GrappleClimbs}. */
public class GrappleHillsClientTest implements FabricClientGameTest {
	private static final int HEIGHT = 4;

	@Override
	public void runTest(ClientGameTestContext context) {
		GrappleClimbs.sweep(context, List.of(
			rising(3, 7), rising(2, 8),
			new Cliff("gaps in the edge", (x, y, z) -> x >= (z % 3 == 2 ? 1 : 0) && y < HEIGHT ? Blocks.STONE : Blocks.AIR),
			new Cliff("blocks jutting out", (x, y, z) -> (x >= 0 || x == -1 && y == HEIGHT - 1 && z % 3 == 0) && y < HEIGHT ? Blocks.STONE : Blocks.AIR)),
			server -> alongAWall(context, server));
	}

	/** Reeled in along a wall 3 high at their side, to a tall one across its end: they mustn't hop onto the first. */
	private static void alongAWall(ClientGameTestContext context, TestServerContext server) {
		GrappleClimbs.build(server, new Cliff("a street", (x, y, z) -> x >= 8 && y < 10 || z < 0 && y < 3 ? Blocks.STONE : Blocks.AIR));
		GrappleClimbs.giveRod(server);
		Vec3 hook = GrappleClimbs.cast(context, server, 0.31, -90.5F, -22);
		context.getInput().holdKeyFor(options -> options.keyJump, 60);
		Vec3 end = context.computeOnClient(client -> client.player.position());
		if (hook == null || hook.x < 17 || end.x < hook.x - 2) {
			throw new AssertionError("Holding jump beside a wall should reel them in to the hook at " + hook + ", not leave them at " + end);
		}
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
	}

	/** Ground that rises a block at {@code first} blocks from the edge, and again at {@code second}. */
	private static Cliff rising(int first, int second) {
		return new Cliff("rises " + first + " and " + second + " blocks in", (x, y, z) -> x >= 0 && y < HEIGHT + (x >= first ? 1 : 0) + (x >= second ? 1 : 0) ? Blocks.STONE : Blocks.AIR);
	}
}
