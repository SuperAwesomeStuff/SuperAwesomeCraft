package com.superawesomestuff.craft.oresurvey;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;

/** How far each of the Nether's veins is from ground that someone can walk around on, so how much they have to build to reach it. */
final class Ground {
	/** Smaller patches of ground are ledges and islands. */
	private static final int PATCH = 200;
	private static final int FURTHEST = 24;
	private static final double EYES = 1.62;

	private record Offset(int x, int y, int z, double distance) {
	}

	private final OreGrid grid;
	private final BitSet walkable = new BitSet();
	/** From a block to where someone could stand, nearest first. */
	private final List<Offset> around = new ArrayList<>();

	Ground(OreGrid grid) {
		this.grid = grid;
		BitSet seen = new BitSet();
		for (int x = 0; x < grid.width; x++) {
			for (int z = 0; z < grid.width; z++) {
				for (int y = 1; y < grid.height; y++) {
					if (stands(x, y, z) && !seen.get(grid.index(x, y, z))) {
						IntArrayList patch = patch(grid.index(x, y, z), seen);
						if (patch.size() >= PATCH) {
							patch.forEach(walkable::set);
						}
					}
				}
			}
		}
		for (int x = -FURTHEST; x <= FURTHEST; x++) {
			for (int y = -FURTHEST; y <= FURTHEST; y++) {
				for (int z = -FURTHEST; z <= FURTHEST; z++) {
					double distance = Math.sqrt(x * x + (y + EYES - 0.5) * (y + EYES - 0.5) + z * z);
					if (distance <= FURTHEST) {
						around.add(new Offset(x, y, z, distance));
					}
				}
			}
		}
		around.sort(Comparator.comparingDouble(Offset::distance));
	}

	/** Lava isn't ground. */
	private boolean stands(int x, int y, int z) {
		return grid.at(x, y, z) == OreGrid.OPEN && grid.at(x, y + 1, z) == OreGrid.OPEN && grid.at(x, y - 1, z) != OreGrid.OPEN && grid.at(x, y - 1, z) != OreGrid.FLUID;
	}

	/** Everywhere they can get to from here without building, going up or down 1 block at a time. */
	private IntArrayList patch(int start, BitSet seen) {
		IntArrayList patch = new IntArrayList();
		patch.add(start);
		seen.set(start);
		for (int next = 0; next < patch.size(); next++) {
			int x = grid.x(patch.getInt(next)), y = grid.y(patch.getInt(next)), z = grid.z(patch.getInt(next));
			for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				for (int up = -1; up <= 1; up++) {
					if (grid.inside(x + side[0], y + up, z + side[1]) && stands(x + side[0], y + up, z + side[1])) {
						int beside = grid.index(x + side[0], y + up, z + side[1]);
						if (!seen.get(beside)) {
							seen.set(beside);
							patch.add(beside);
						}
					}
				}
			}
		}
		return patch;
	}

	/** For each ore, the distance from each vein's nearest showing block to the eyes of someone on the ground, up to FURTHEST. */
	JsonObject distances() {
		JsonObject out = new JsonObject();
		for (OreGrid.Vein vein : grid.veins()) {
			String ore = OreGrid.ORES.get(vein.ore()).name();
			if (vein.open().isEmpty() || ore.equals("quartz") || ore.equals("gold")) {
				continue;
			}
			double nearest = FURTHEST;
			for (int at : vein.open()) {
				nearest = Math.min(nearest, distance(grid.x(at), grid.y(at), grid.z(at), nearest));
			}
			if (!out.has(ore)) {
				out.add(ore, new JsonArray());
			}
			out.getAsJsonArray(ore).add(Math.round(nearest * 10) / 10.0);
		}
		return out;
	}

	private double distance(int x, int y, int z, double limit) {
		for (Offset to : around) {
			if (to.distance() >= limit) {
				break;
			}
			if (grid.inside(x + to.x(), y + to.y(), z + to.z()) && walkable.get(grid.index(x + to.x(), y + to.y(), z + to.z()))) {
				return to.distance();
			}
		}
		return limit;
	}
}
