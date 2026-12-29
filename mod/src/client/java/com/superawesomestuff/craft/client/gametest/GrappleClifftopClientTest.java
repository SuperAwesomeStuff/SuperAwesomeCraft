package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.gametest.GrappleClimbs.Cliff;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Sweeps climbs over all kinds of edges on a flat clifftop. See {@link GrappleClimbs}. */
public class GrappleClifftopClientTest implements FabricClientGameTest {
	private static final int HEIGHT = 6;

	@Override
	public void runTest(ClientGameTestContext context) {
		GrappleClimbs.sweep(context, List.of(
			edge("a flat edge", Blocks.STONE, Blocks.AIR),
			new Cliff("an uneven edge", (x, y, z) -> x >= 0 && y < HEIGHT + (x == 0 && z % 3 == 0 ? 1 : 0) ? Blocks.STONE : Blocks.AIR),
			edge("slabs", Blocks.STONE_SLAB, Blocks.AIR),
			edge("stairs", Blocks.STONE_STAIRS, Blocks.AIR),
			edge("a fence in the edge", Blocks.OAK_FENCE, Blocks.AIR),
			new Cliff("a fence on the edge", 1.5, edge("", Blocks.STONE, Blocks.OAK_FENCE).shape())));
	}

	/** Stone, with the top row of the edge made of {@code top} and {@code above} on it. */
	private static Cliff edge(String name, Block top, Block above) {
		return new Cliff(name, (x, y, z) -> x < 0 || y > HEIGHT ? Blocks.AIR
			: x > 0 || y < HEIGHT - 1 ? y < HEIGHT ? Blocks.STONE : Blocks.AIR
			: y == HEIGHT - 1 ? top : above);
	}
}
