package com.superawesomestuff.craft.oresurvey;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Generates a square of real chunks, counts the ore in it, writes what it found as JSON and stops the server. Only
 * {@code tools/ores/measure.py} runs it, with these system properties: {@code sac.survey.out}, {@code sac.survey.dimension}
 * ({@code nether} or {@code overworld}), {@code sac.survey.chunks} (the square's side) and {@code sac.survey.at} (its corner, in chunks).
 */
public class OreSurvey implements ModInitializer {
	/** Chunks are asked for in squares of 17. Asking for all of them at once would hold every half-made one in memory. */
	private static final int BATCH_RADIUS = 8;

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			int code = 0;
			try {
				survey(server);
			} catch (Throwable failed) {
				failed.printStackTrace();
				code = 1;
			}
			// Nothing here is worth saving, and saving takes longer than the survey.
			Runtime.getRuntime().halt(code);
		});
	}

	private static void survey(MinecraftServer server) throws IOException {
		boolean nether = System.getProperty("sac.survey.dimension").equals("nether");
		int size = Integer.getInteger("sac.survey.chunks");
		int corner = Integer.getInteger("sac.survey.at");
		ServerLevel level = server.getLevel(nether ? Level.NETHER : Level.OVERWORLD);
		long start = System.nanoTime();
		generate(server, level, corner, size);
		double seconds = (System.nanoTime() - start) / 1e9;

		SuperAwesomeCraft.LOGGER.info("Generated {} chunks in {} s", size * size, (int) seconds);
		OreGrid grid = OreGrid.read(level, corner, size);
		List<OreGrid.Vein> veins = grid.veins();
		JsonObject out = new JsonObject();
		out.addProperty("seed", level.getSeed());
		out.addProperty("chunks", size * size);
		out.addProperty("generation_seconds", seconds);
		out.add("area", grid.area());
		out.add("ores", OreCounts.count(veins));
		out.addProperty("bottom", grid.minY);
		out.add("heights", OreCounts.byHeight(grid));
		out.addProperty("in_structures", grid.oresInStructures(level));
		out.add("tunnels", OreCounts.tunnels(grid, nether ? new int[] {15, 45, 70} : new int[] {-59, -16, 0, 16, 45}, null));
		if (nether) {
			JsonObject inBiomes = new JsonObject();
			grid.area().keySet().forEach(biome -> inBiomes.add(biome, OreCounts.tunnels(grid, new int[] {15, 45, 70}, biome)));
			out.add("biome_tunnels", inBiomes);
			out.add("from_ground", new Ground(grid).distances());
			out.add("walks", new Explorer(grid, veins, new Random(level.getSeed())).walkEveryBiome());
		}
		SuperAwesomeCraft.LOGGER.info("Counted them in {} s", (int) ((System.nanoTime() - start) / 1e9 - seconds));
		Files.writeString(Path.of(System.getProperty("sac.survey.out")), new GsonBuilder().create().toJson(out));
	}

	private static void generate(MinecraftServer server, ServerLevel level, int corner, int size) {
		int side = BATCH_RADIUS * 2 + 1;
		for (int x = corner; x < corner + size; x += side) {
			List<CompletableFuture<?>> row = new ArrayList<>();
			for (int z = corner; z < corner + size; z += side) {
				row.add(level.getChunkSource().addTicketAndLoadWithRadius(TicketType.PLAYER_LOADING, new ChunkPos(x + BATCH_RADIUS, z + BATCH_RADIUS), BATCH_RADIUS));
				if (row.size() == 2) {
					finish(server, row);
				}
			}
			finish(server, row);
		}
	}

	private static void finish(MinecraftServer server, List<CompletableFuture<?>> batch) {
		CompletableFuture<Void> all = CompletableFuture.allOf(batch.toArray(CompletableFuture[]::new));
		server.managedBlock(all::isDone);
		all.join();
		batch.clear();
	}
}
