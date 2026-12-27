package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.ore.NetherOres;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The Nether's ores (docs/season-1/nether.md): each one beside the rocks it generates in, and the best view of a vein in each
 * biome of an ordinary generated world.
 */
public class NetherOresClientTest implements FabricClientGameTest {
	private static final int CHUNKS_AROUND = 4;
	/** What only each ore has, in the shade of a wall. Netherrack is always much redder than it is green or blue. */
	private static final Map<Block, Pixels.Colour> COLOURS = Map.of(
		NetherOres.COAL, (r, g, b) -> r > 4 && Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 14,
		NetherOres.IRON, (r, g, b) -> r > 110 && g > r * 0.7 && b > r * 0.5 && b < g * 0.95,
		NetherOres.COPPER, (r, g, b) -> g > 70 && g > r * 1.4 && b > r && b < g * 0.95,
		NetherOres.REDSTONE, (r, g, b) -> r > 130 && g < r * 0.25 && b < r * 0.25,
		NetherOres.LAPIS, (r, g, b) -> b > 110 && b > r * 2 && b > g * 1.5,
		NetherOres.DIAMOND, (r, g, b) -> g > 110 && b > 110 && r < g * 0.6);

	private record View(String name, Vec3 from, Vec3 at) {
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed("1")).create()) {
			for (String command : List.of("gamemode spectator @a", "gamerule spawn_monsters false", "effect give @a night_vision infinite 0 true",
				"execute in minecraft:the_nether run tp @a 0 150 0")) {
				game.getServer().runCommand(command);
			}
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			BlockPos wall = new BlockPos(0, 150, 20);
			game.getServer().runOnServer(server -> showcase(server.getLevel(Level.NETHER), wall));
			look(context, game, new View("ores", Vec3.atCenterOf(wall).add(0, -1.6, -8), Vec3.atCenterOf(wall)));
			Pixels ores = Pixels.shoot(context, "nether-ores");
			for (int i = 0; i < NetherOres.ALL.size(); i++) {
				// The row in netherrack. A block is about 70 pixels wide there, and the ores are 133 apart.
				int left = 270 + 133 * i;
				Block ore = NetherOres.ALL.get(i);
				ores.shows(ore.getName().getString(), 150, left, 620, left + 80, 695, COLOURS.get(ore));
			}

			for (ResourceKey<Biome> biome : List.of(Biomes.BASALT_DELTAS, Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST, Biomes.SOUL_SAND_VALLEY, Biomes.NETHER_WASTES)) {
				for (View view : game.getServer().computeOnServer(server -> bestViews(server.getLevel(Level.NETHER), biome))) {
					look(context, game, view);
					context.takeScreenshot("nether-vein-" + view.name());
				}
			}
		}
	}

	/** Every ore in a row of its own, each surrounded by one of the three rocks. */
	private static void showcase(ServerLevel level, BlockPos middle) {
		List<Block> rocks = List.of(Blocks.NETHERRACK, Blocks.BLACKSTONE, Blocks.BASALT);
		for (int x = -7; x <= 7; x++) {
			for (int y = -4; y <= 4; y++) {
				level.setBlockAndUpdate(middle.offset(x, y, 0), rocks.get((y + 4) / 3).defaultBlockState());
			}
		}
		for (int row = 0; row < 3; row++) {
			for (int i = 0; i < NetherOres.ALL.size(); i++) {
				level.setBlockAndUpdate(middle.offset(5 - i * 2, row * 3 - 3, 0), NetherOres.ALL.get(i).defaultBlockState());
			}
		}
	}

	/** The two veins near a biome's middle that show best, each from the spot where most of it can be seen. */
	private static List<View> bestViews(ServerLevel level, ResourceKey<Biome> biome) {
		var found = level.findClosestBiome3d(holder -> holder.is(biome), new BlockPos(800, 64, 800), 2000, 32, 64);
		if (found == null) {
			throw new AssertionError("No " + biome.identifier() + " anywhere near");
		}
		ChunkPos middle = ChunkPos.containing(found.getFirst());
		Set<BlockPos> ores = new HashSet<>();
		for (int x = -CHUNKS_AROUND; x <= CHUNKS_AROUND; x++) {
			for (int z = -CHUNKS_AROUND; z <= CHUNKS_AROUND; z++) {
				level.getChunk(middle.x() + x, middle.z() + z).findBlocks(state -> NetherOres.ALL.contains(state.getBlock()), (pos, state) -> ores.add(pos.immutable()));
			}
		}
		RandomSource random = RandomSource.create(1);
		record Seen(View view, double part) {
		}
		List<Seen> views = new ArrayList<>();
		while (!ores.isEmpty()) {
			List<BlockPos> vein = take(level, ores, ores.iterator().next());
			Vec3 at = Vec3.atCenterOf(vein.get(vein.size() / 2));
			Seen best = null;
			for (int tries = 0; tries < 150; tries++) {
				Vec3 from = at.add(random.nextGaussian() * 7, random.nextDouble() * -8 + 2, random.nextGaussian() * 7);
				if (from.distanceTo(at) < 7 || !level.isEmptyBlock(BlockPos.containing(from))) {
					continue;
				}
				double part = vein.stream().filter(pos -> sees(level, from, pos)).count() / Math.sqrt(vein.size());
				if (best == null || part > best.part()) {
					String ore = level.getBlockState(vein.getFirst()).getBlock().getDescriptionId().replaceAll(".*nether_|_ore", "");
					best = new Seen(new View(biome.identifier().getPath().replace('_', '-') + "-" + ore, from, at), part);
				}
			}
			if (best != null) {
				views.add(best);
			}
		}
		if (views.isEmpty()) {
			throw new AssertionError("No vein to see in " + biome.identifier());
		}
		views.sort(Comparator.comparingDouble(Seen::part).reversed());
		List<View> picked = new ArrayList<>();
		for (Seen seen : views) {
			if (picked.size() < 2 && picked.stream().noneMatch(view -> view.name().equals(seen.view().name()))) {
				picked.add(seen.view());
			}
		}
		return picked;
	}

	private static List<BlockPos> take(ServerLevel level, Set<BlockPos> ores, BlockPos start) {
		List<BlockPos> vein = new ArrayList<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(start));
		ores.remove(start);
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			vein.add(pos);
			for (BlockPos beside : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
				BlockPos next = beside.immutable();
				if (level.getBlockState(next).is(level.getBlockState(start).getBlock()) && ores.remove(next)) {
					queue.add(next);
				}
			}
		}
		return vein;
	}

	private static boolean sees(ServerLevel level, Vec3 from, BlockPos pos) {
		BlockHitResult hit = level.clip(new ClipContext(from, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
		return hit.getBlockPos().equals(pos);
	}

	private static void look(ClientGameTestContext context, TestSingleplayerContext game, View view) {
		game.getServer().runCommand("execute in minecraft:the_nether run tp @a %.3f %.3f %.3f facing %.3f %.3f %.3f".formatted(
			view.from().x, view.from().y, view.from().z, view.at().x, view.at().y, view.at().z));
		context.waitTicks(10);
		game.getConnection().waitForChunksRender();
		context.waitTicks(5);
		context.runOnClient(client -> client.gui.toastManager().clear());
	}
}
