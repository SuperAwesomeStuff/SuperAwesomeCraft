package com.superawesomestuff.craft.oresurvey;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * Someone on foot in the Nether who looks around as they go. They walk in a straight line over whatever is there, bridging lava,
 * and turn when a wall stops them. A vein is found when they get a clear view of one of its open blocks within {@link #SIGHT}.
 */
final class Explorer {
	/** Blocks to walk in each biome, in walks of up to LENGTH. Turning back at the edge of a small biome would cover the same ground again, so a walk ends there. */
	private static final int TOTAL = 40000;
	private static final int LENGTH = 1000;
	/** Fog hides everything past 96 blocks, and one block is a few pixels wide well before that. */
	private static final double[] SIGHT = {24, 32, 48};
	private static final int LOOK_EVERY = 4;
	/** Higher steps than this are walls. They'd have to dig or pillar up. */
	private static final int CLIMB = 4;
	private static final int DROP = 12;
	private static final int REGION = 48;
	/** Quartz isn't one of ours, and there's so much of it that looking for it takes most of the time. */
	private static final List<String> LOOKS_FOR = List.of("coal", "iron", "copper", "redstone", "lapis", "diamond", "gold");

	private final OreGrid grid;
	private final List<OreGrid.Vein> veins;
	private final Random random;
	private final Map<Long, IntArrayList> nearby = new HashMap<>();

	Explorer(OreGrid grid, List<OreGrid.Vein> veins, Random random) {
		this.grid = grid;
		this.veins = veins;
		this.random = random;
		for (int id = 0; id < veins.size(); id++) {
			OreGrid.Vein vein = veins.get(id);
			if (!vein.open().isEmpty() && LOOKS_FOR.contains(OreGrid.ORES.get(vein.ore()).name())) {
				int at = vein.open().getInt(0);
				nearby.computeIfAbsent(region(grid.x(at) / REGION, grid.z(at) / REGION), key -> new IntArrayList()).add(id);
			}
		}
	}

	private static long region(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** For each biome: the distance walked, and for each range of sight and ore the veins found and the ore in them. */
	JsonObject walkEveryBiome() {
		Map<String, Tally> tallies = new TreeMap<>();
		for (int cell = 0; cell < grid.width / 4 * (grid.width / 4); cell++) {
			tallies.computeIfAbsent(grid.biome(cell / (grid.width / 4) * 4, cell % (grid.width / 4) * 4), Tally::new);
		}
		JsonObject out = new JsonObject();
		tallies.forEach((biome, tally) -> {
			for (int tries = 0; tries < TOTAL && tally.walked < TOTAL; tries++) {
				int x = random.nextInt(grid.width), z = random.nextInt(grid.width);
				int y = floor(x, 32 + random.nextInt(70), z, 0, 80);
				if (y >= 0 && grid.biome(x, z).equals(biome)) {
					walk(x, y, z, tally);
				}
			}
			out.add(biome, tally.json());
		});
		return out;
	}

	private void walk(int startX, int startY, int startZ, Tally tally) {
		IntOpenHashSet[] seen = new IntOpenHashSet[SIGHT.length];
		for (int i = 0; i < seen.length; i++) {
			seen[i] = new IntOpenHashSet();
		}
		double x = startX + 0.5, z = startZ + 0.5;
		int y = startY;
		double turn = random.nextDouble() * Math.TAU;
		int stuck = 0;
		for (int step = 0; step < LENGTH && stuck < 16; ) {
			double nextX = x + Math.cos(turn), nextZ = z + Math.sin(turn);
			int blockX = (int) Math.floor(nextX), blockZ = (int) Math.floor(nextZ);
			if (!grid.inside(blockX, y, blockZ) || !grid.biome(blockX, blockZ).equals(tally.biome)) {
				return;
			}
			int nextY = floor(blockX, y, blockZ, CLIMB, DROP);
			if (nextY < 0) {
				turn += Math.PI / 4 + random.nextDouble() * Math.PI / 2;
				stuck++;
				continue;
			}
			stuck = 0;
			x = nextX;
			z = nextZ;
			y = nextY;
			tally.walked++;
			if (step++ % LOOK_EVERY == 0) {
				look(x, y + 1.62, z, seen, tally);
			}
		}
	}

	/** Where they'd stand in this column, or -1: the nearest spot with room for them on solid ground or lava. */
	private int floor(int x, int y, int z, int up, int down) {
		for (int off = 0; off <= Math.max(up, down); off++) {
			if (off <= up && stands(x, y + off, z)) {
				return y + off;
			}
			if (off <= down && stands(x, y - off, z)) {
				return y - off;
			}
		}
		return -1;
	}

	private boolean stands(int x, int y, int z) {
		return grid.at(x, y, z) == OreGrid.OPEN && grid.at(x, y + 1, z) == OreGrid.OPEN && grid.at(x, y - 1, z) != OreGrid.OPEN;
	}

	private void look(double x, double y, double z, IntOpenHashSet[] seen, Tally tally) {
		double furthest = SIGHT[SIGHT.length - 1];
		int regionX = (int) x / REGION, regionZ = (int) z / REGION;
		int around = (int) Math.ceil(furthest / REGION);
		for (int rx = regionX - around; rx <= regionX + around; rx++) {
			for (int rz = regionZ - around; rz <= regionZ + around; rz++) {
				for (int id : nearby.getOrDefault(region(rx, rz), new IntArrayList())) {
					if (seen[0].contains(id)) {
						continue;
					}
					OreGrid.Vein vein = veins.get(id);
					double distance = nearestInView(vein, x, y, z, furthest);
					for (int i = 0; i < SIGHT.length; i++) {
						if (distance <= SIGHT[i] && seen[i].add(id)) {
							tally.found[i][vein.ore()]++;
							tally.ore[i][vein.ore()] += vein.blocks().size();
						}
					}
				}
			}
		}
	}

	private double nearestInView(OreGrid.Vein vein, double x, double y, double z, double furthest) {
		double nearest = Double.MAX_VALUE;
		for (int at : vein.open()) {
			double distance = Math.sqrt(square(grid.x(at) + 0.5 - x) + square(grid.y(at) + 0.5 - y) + square(grid.z(at) + 0.5 - z));
			if (distance <= furthest && distance < nearest && clear(x, y, z, at, distance)) {
				nearest = distance;
			}
		}
		return nearest;
	}

	private static double square(double value) {
		return value * value;
	}

	private boolean clear(double x, double y, double z, int target, double distance) {
		double toX = (grid.x(target) + 0.5 - x) / distance, toY = (grid.y(target) + 0.5 - y) / distance, toZ = (grid.z(target) + 0.5 - z) / distance;
		for (double along = 0.25; along < distance; along += 0.25) {
			int atX = (int) Math.floor(x + toX * along), atY = (int) Math.floor(y + toY * along), atZ = (int) Math.floor(z + toZ * along);
			if (grid.inside(atX, atY, atZ) && grid.index(atX, atY, atZ) == target) {
				return true;
			}
			if (grid.at(atX, atY, atZ) != OreGrid.OPEN) {
				return false;
			}
		}
		return true;
	}

	private static final class Tally {
		private final String biome;
		private long walked;
		private final int[][] found = new int[SIGHT.length][OreGrid.ORES.size()];
		private final int[][] ore = new int[SIGHT.length][OreGrid.ORES.size()];

		private Tally(String biome) {
			this.biome = biome;
		}

		private JsonObject json() {
			JsonObject out = new JsonObject();
			out.addProperty("walked", walked);
			for (int i = 0; i < SIGHT.length; i++) {
				JsonObject here = new JsonObject();
				for (String name : LOOKS_FOR) {
					int kind = OreGrid.ORES.stream().map(OreGrid.Ore::name).toList().indexOf(name);
					JsonArray both = new JsonArray();
					both.add(found[i][kind]);
					both.add(ore[i][kind]);
					here.add(name, both);
				}
				out.add(Integer.toString((int) SIGHT[i]), here);
			}
			return out;
		}
	}
}
