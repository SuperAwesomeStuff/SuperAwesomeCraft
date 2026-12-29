package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.gametest.GrappleClimbs.Cliff;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.block.Blocks;

/** Sweeps climbs up cliffs with ground that goes on rising behind the edge, and with edges that aren't straight. See {@link GrappleClimbs}. */
public class GrappleHillsClientTest implements FabricClientGameTest {
	private static final int HEIGHT = 4;

	@Override
	public void runTest(ClientGameTestContext context) {
		GrappleClimbs.sweep(context, List.of(
			rising(3, 7), rising(2, 5), rising(1, 2), rising(2, 8),
			new Cliff("gaps in the edge", (x, y, z) -> x >= (z % 3 == 2 ? 1 : 0) && y < HEIGHT ? Blocks.STONE : Blocks.AIR),
			new Cliff("blocks jutting out", (x, y, z) -> (x >= 0 || x == -1 && y == HEIGHT - 1 && z % 3 == 0) && y < HEIGHT ? Blocks.STONE : Blocks.AIR)));
	}

	/** Ground that rises a block at {@code first} blocks from the edge, and again at {@code second}. */
	private static Cliff rising(int first, int second) {
		return new Cliff("rises " + first + " and " + second + " blocks in", (x, y, z) -> x >= 0 && y < HEIGHT + (x >= first ? 1 : 0) + (x >= second ? 1 : 0) ? Blocks.STONE : Blocks.AIR);
	}
}
