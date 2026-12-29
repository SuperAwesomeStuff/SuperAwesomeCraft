package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.gametest.GrappleClimbs.Cliff;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Sweeps climbs over all kinds of edges on a flat clifftop. {@link GrappleClientTest} has the plain one. See {@link GrappleClimbs}. */
public class GrappleClifftopClientTest implements FabricClientGameTest {
	private static final int HEIGHT = 6;

	@Override
	public void runTest(ClientGameTestContext context) {
		GrappleClimbs.sweep(context, List.of(
			new Cliff("an uneven edge", (x, y, z) -> x >= 0 && y < HEIGHT + (x == 0 && z % 3 == 0 ? 1 : 0) ? Blocks.STONE : Blocks.AIR),
			edge("stairs", Blocks.STONE_STAIRS, Blocks.AIR),
			edge("a fence in the edge", Blocks.OAK_FENCE, Blocks.AIR),
			edge("flower pots on the edge", Blocks.STONE, Blocks.FLOWER_POT),
			new Cliff("a wall on the edge", 1.5, edge("", Blocks.STONE, Blocks.COBBLESTONE_WALL).shape()),
			// At -60 the line bends round its end. That's no top edge to hop over.
			new Cliff("the end of a wall on the edge", (x, y, z) -> x < 0 ? Blocks.AIR : y < 5 ? Blocks.STONE : x == 0 && y == 5 && z >= 4 ? Blocks.COBBLESTONE_WALL : Blocks.AIR),
			new Cliff("a fence on the edge", 1.5, edge("", Blocks.STONE, Blocks.OAK_FENCE).shape())));
	}

	/** Stone, with the top row of the edge made of {@code top} and {@code above} on it. */
	private static Cliff edge(String name, Block top, Block above) {
		return new Cliff(name, (x, y, z) -> x < 0 || y > HEIGHT ? Blocks.AIR
			: x > 0 || y < HEIGHT - 1 ? y < HEIGHT ? Blocks.STONE : Blocks.AIR
			: y == HEIGHT - 1 ? top : above);
	}
}
