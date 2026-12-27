package com.superawesomestuff.craft.oresurvey;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Totals: every vein in the square, and what straight tunnels through it would find. */
final class OreCounts {
	/** Straight tunnels are this many blocks apart, further than nearly every vein is wide. */
	private static final int TUNNEL_SPACING = 12;

	private OreCounts() {
	}

	/** For each biome and ore, a list of [blocks, open blocks] for every vein. */
	static JsonObject count(List<OreGrid.Vein> veins) {
		Map<String, Map<String, JsonArray>> found = new TreeMap<>();
		for (OreGrid.Vein vein : veins) {
			JsonArray size = new JsonArray();
			size.add(vein.blocks().size());
			size.add(vein.open().size());
			found.computeIfAbsent(vein.biome(), biome -> new TreeMap<>())
				.computeIfAbsent(OreGrid.ORES.get(vein.ore()).name(), ore -> new JsonArray()).add(size);
		}
		JsonObject out = new JsonObject();
		found.forEach((biome, ores) -> {
			JsonObject here = new JsonObject();
			ores.forEach(here::add);
			out.add(biome, here);
		});
		return out;
	}

	/** For each biome and ore, how many blocks are at each height, from the bottom up. "open" is the air itself. */
	static JsonObject byHeight(OreGrid grid) {
		Map<String, Map<String, long[]>> found = new TreeMap<>();
		grid.openByHeight().forEach((biome, open) -> found.computeIfAbsent(biome, key -> new TreeMap<>()).put("open", open));
		for (OreGrid.Vein vein : grid.veins()) {
			long[] heights = found.computeIfAbsent(vein.biome(), biome -> new TreeMap<>())
				.computeIfAbsent(OreGrid.ORES.get(vein.ore()).name(), ore -> new long[grid.height]);
			vein.blocks().forEach(at -> heights[grid.y(at)]++);
		}
		return new Gson().toJsonTree(found).getAsJsonObject();
	}

	/**
	 * Strip mining: tunnels one wide and two high across the whole square, taking all of every vein that shows in the tunnel's
	 * walls, floor and ceiling. Gives the blocks dug through rock, and the veins and ore of each kind.
	 *
	 * @param biome only count the parts of the tunnels in this one, or null for all of them
	 */
	static JsonObject tunnels(OreGrid grid, int[] heights, String biome) {
		JsonObject out = new JsonObject();
		List<OreGrid.Vein> veins = grid.veins();
		for (int height : heights) {
			int feet = height - grid.minY;
			long length = 0;
			int[] ore = new int[OreGrid.ORES.size()];
			int[] count = new int[OreGrid.ORES.size()];
			for (int z = TUNNEL_SPACING / 2; z < grid.width; z += TUNNEL_SPACING) {
				IntOpenHashSet seen = new IntOpenHashSet();
				for (int x = 0; x < grid.width; x++) {
					if (grid.at(x, feet, z) == OreGrid.OPEN || biome != null && !grid.biome(x, z).equals(biome)) {
						continue;
					}
					length++;
					for (int[] side : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {2, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}}) {
						int vein = grid.veinAt(x, feet + side[0], z + side[1]);
						if (vein >= 0 && seen.add(vein)) {
							ore[veins.get(vein).ore()] += veins.get(vein).blocks().size();
							count[veins.get(vein).ore()]++;
						}
					}
				}
			}
			JsonObject here = new JsonObject();
			here.addProperty("length", length);
			for (int kind = 0; kind < ore.length; kind++) {
				JsonArray both = new JsonArray();
				both.add(count[kind]);
				both.add(ore[kind]);
				here.add(OreGrid.ORES.get(kind).name(), both);
			}
			out.add(Integer.toString(height), here);
		}
		return out;
	}
}
