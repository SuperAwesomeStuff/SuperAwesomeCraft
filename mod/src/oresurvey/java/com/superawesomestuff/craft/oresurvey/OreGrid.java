package com.superawesomestuff.craft.oresurvey;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.ore.NetherOres;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Every block of the surveyed square, boiled down to what matters here: open, solid, fluid or an ore. */
final class OreGrid {
	/** An ore and the blocks that count as it. */
	record Ore(String name, List<Block> blocks) {
	}

	/** Blocks of one ore that touch, corners included. {@code open} holds the ones with a side you could see. */
	record Vein(int ore, String biome, IntArrayList blocks, IntArrayList open) {
	}

	static final List<Ore> ORES = List.of(
		new Ore("coal", List.of(Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, NetherOres.COAL)),
		new Ore("iron", List.of(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK, NetherOres.IRON)),
		new Ore("copper", List.of(Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.RAW_COPPER_BLOCK, NetherOres.COPPER)),
		new Ore("redstone", List.of(Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, NetherOres.REDSTONE)),
		new Ore("lapis", List.of(Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE, NetherOres.LAPIS)),
		new Ore("diamond", List.of(Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, NetherOres.DIAMOND)),
		new Ore("gold", List.of(Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE)),
		new Ore("quartz", List.of(Blocks.NETHER_QUARTZ_ORE)),
		new Ore("debris", List.of(Blocks.ANCIENT_DEBRIS)));

	static final byte OPEN = 0, SOLID = 1, FLUID = 2;
	private static final byte FIRST_ORE = 3;

	final int minX, minY, minZ, width, height;
	private final byte[] blocks;
	private final String[] biomes;
	/** Which vein each ore block is in, filled by {@link #veins}. */
	private final Int2IntOpenHashMap veinAt = new Int2IntOpenHashMap();
	private List<Vein> veins;

	private OreGrid(int minX, int minY, int minZ, int width, int height) {
		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.width = width;
		this.height = height;
		blocks = new byte[Math.multiplyExact(width * width, height)];
		biomes = new String[(width / 4) * (width / 4)];
		veinAt.defaultReturnValue(-1);
	}

	static OreGrid read(ServerLevel level, int corner, int size) {
		boolean nether = level.dimension() == ServerLevel.NETHER;
		// Above 128 the Nether is empty.
		int height = nether ? 128 : level.getHeight();
		OreGrid grid = new OreGrid(corner * 16, level.getMinY(), corner * 16, size * 16, height);
		byte[] kinds = new byte[Block.BLOCK_STATE_REGISTRY.size()];
		for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
			kinds[Block.getId(state)] = kind(state);
		}
		for (int cx = 0; cx < size; cx++) {
			for (int cz = 0; cz < size; cz++) {
				LevelChunk chunk = level.getChunk(corner + cx, corner + cz);
				for (int y = 0; y < height; y++) {
					var section = chunk.getSection(chunk.getSectionIndex(y + grid.minY));
					if (section.hasOnlyAir()) {
						continue;
					}
					for (int x = 0; x < 16; x++) {
						for (int z = 0; z < 16; z++) {
							grid.blocks[grid.index(cx * 16 + x, y, cz * 16 + z)] = kinds[Block.getId(section.getBlockState(x, y & 15, z))];
						}
					}
				}
				for (int qx = 0; qx < 4; qx++) {
					for (int qz = 0; qz < 4; qz++) {
						String biome = nether ? level.getBiome(chunk.getPos().getBlockAt(qx * 4 + 2, 64, qz * 4 + 2)).unwrapKey().orElseThrow().identifier().getPath()
							: "overworld";
						grid.biomes[(cx * 4 + qx) * (grid.width / 4) + cz * 4 + qz] = biome;
					}
				}
			}
		}
		return grid;
	}

	private static byte kind(BlockState state) {
		for (int ore = 0; ore < ORES.size(); ore++) {
			if (ORES.get(ore).blocks().contains(state.getBlock())) {
				return (byte) (FIRST_ORE + ore);
			}
		}
		return !state.getFluidState().isEmpty() ? FLUID : state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() ? OPEN : SOLID;
	}

	/** Positions inside the grid start at 0. */
	int index(int x, int y, int z) {
		return (x * width + z) * height + y;
	}

	int x(int index) {
		return index / height / width;
	}

	int y(int index) {
		return index % height;
	}

	int z(int index) {
		return index / height % width;
	}

	boolean inside(int x, int y, int z) {
		return x >= 0 && z >= 0 && y >= 0 && x < width && z < width && y < height;
	}

	/** Outside counts as solid. */
	byte at(int x, int y, int z) {
		return inside(x, y, z) ? blocks[index(x, y, z)] : SOLID;
	}

	String biome(int x, int z) {
		return biomes[(x / 4) * (width / 4) + z / 4];
	}

	/** Chunks' worth of ground in each biome. */
	JsonObject area() {
		Map<String, Integer> quarters = new TreeMap<>();
		for (String biome : biomes) {
			quarters.merge(biome, 1, Integer::sum);
		}
		JsonObject out = new JsonObject();
		quarters.forEach((biome, count) -> out.addProperty(biome, count / 16.0));
		return out;
	}

	/** For each biome, how many blocks are open at each height, from the bottom up. */
	Map<String, long[]> openByHeight() {
		Map<String, long[]> out = new TreeMap<>();
		for (int index = 0; index < blocks.length; index++) {
			if (blocks[index] == OPEN) {
				out.computeIfAbsent(biome(x(index), z(index)), biome -> new long[height])[y(index)]++;
			}
		}
		return out;
	}

	List<Vein> veins() {
		if (veins != null) {
			return veins;
		}
		veins = new ArrayList<>();
		for (int index = 0; index < blocks.length; index++) {
			if (blocks[index] >= FIRST_ORE && !veinAt.containsKey(index)) {
				veins.add(vein(index, veins.size()));
			}
		}
		return veins;
	}

	private Vein vein(int start, int id) {
		byte kind = blocks[start];
		Vein vein = new Vein(kind - FIRST_ORE, biome(x(start), z(start)), new IntArrayList(), new IntArrayList());
		vein.blocks().add(start);
		veinAt.put(start, id);
		for (int next = 0; next < vein.blocks().size(); next++) {
			int at = vein.blocks().getInt(next);
			int x = x(at), y = y(at), z = z(at);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (inside(x + dx, y + dy, z + dz) && at(x + dx, y + dy, z + dz) == kind) {
							int beside = index(x + dx, y + dy, z + dz);
							if (veinAt.putIfAbsent(beside, id) == -1) {
								vein.blocks().add(beside);
							}
						}
					}
				}
			}
			if (isOpen(x, y, z)) {
				vein.open().add(at);
			}
		}
		return vein;
	}

	private boolean isOpen(int x, int y, int z) {
		for (Direction side : Direction.values()) {
			if (at(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ()) == OPEN) {
				return true;
			}
		}
		return false;
	}

	/** The vein at a position, or -1. */
	int veinAt(int x, int y, int z) {
		return inside(x, y, z) ? veinAt.get(index(x, y, z)) : -1;
	}

	/** How many of our ores are inside a structure's pieces. It should always be 0. */
	int oresInStructures(ServerLevel level) {
		int found = 0;
		for (Vein vein : veins()) {
			for (int at : vein.blocks()) {
				BlockPos pos = new BlockPos(minX + x(at), minY + y(at), minZ + z(at));
				if (NetherOres.ALL.contains(level.getBlockState(pos).getBlock()) && level.structureManager().getStructureWithPieceAt(pos, structure -> true) != null) {
					found++;
				}
			}
		}
		return found;
	}
}
