package com.superawesomestuff.craft.stronghold;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;

/**
 * Places Nether Strongholds in rings around 0, 0 (docs/design-map.md#the-nether-stronghold). Vanilla's rings all follow one
 * formula, so they can't sit in the gaps between vanilla's own Strongholds. Here each ring has its own distances. Extending
 * vanilla's class is what makes {@code /locate} and everything else that searches for structures find them.
 */
public class StrongholdRings extends ConcentricRingsStructurePlacement {
	/**
	 * One ring.
	 *
	 * @param min  the nearest it can be to 0, 0, in blocks
	 * @param max  the furthest, in blocks
	 * @param turn how far to turn from vanilla's first Stronghold, in full circles. 0 lines up with it
	 */
	public record Ring(int min, int max, int count, float turn) {
		static final Codec<Ring> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.intRange(0, 100_000).fieldOf("min").forGetter(Ring::min),
			Codec.intRange(0, 100_000).fieldOf("max").forGetter(Ring::max),
			Codec.intRange(1, 64).fieldOf("count").forGetter(Ring::count),
			Codec.floatRange(0, 1).fieldOf("turn").forGetter(Ring::turn)
		).apply(i, Ring::new));
	}

	public static final MapCodec<StrongholdRings> RINGS_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Ring.CODEC.listOf().fieldOf("rings").forGetter(r -> r.rings),
		RegistryCodecs.holderSet(Registries.BIOME).fieldOf("preferred_biomes").forGetter(ConcentricRingsStructurePlacement::preferredBiomes)
	).apply(i, StrongholdRings::new));

	/** How far to look for a preferred biome around a spot, as vanilla does. */
	private static final int BIOME_SEARCH = 112;
	/** How many spots to try before giving up on a preferred biome. */
	private static final int TRIES = 40;
	/** Preferred land has to reach this far on every side, so that the warnings on the surface don't end up in the sea. */
	private static final int LAND = 48;
	/** A ring nearer than this has no vanilla Stronghold around, so its forts may be in any direction. */
	private static final int CLOSE = 1000;

	private final List<Ring> rings;

	public StrongholdRings(List<Ring> rings, HolderSet<Biome> preferredBiomes) {
		super(0, 0, rings.stream().mapToInt(Ring::count).sum(), preferredBiomes);
		this.rings = rings;
	}

	public List<Ring> rings() {
		return rings;
	}

	/** Every Nether Stronghold in a world, nearest ring first. */
	public List<ChunkPos> positions(long seed, BiomeSource biomes, RandomState randomState) {
		RandomSource random = RandomSource.create();
		random.setSeed(seed);
		// Vanilla's first draw from the same seed, so this is the direction of its first Stronghold.
		double first = random.nextDouble() * Math.PI * 2;
		List<ChunkPos> positions = new ArrayList<>();
		for (Ring ring : rings) {
			for (int k = 0; k < ring.count; k++) {
				double angle = first + (ring.turn + (double) k / ring.count) * Math.PI * 2;
				positions.add(position(ring, angle, random, biomes, randomState));
			}
		}
		return positions;
	}

	private ChunkPos position(Ring ring, double angle, RandomSource random, BiomeSource biomes, RandomState randomState) {
		ChunkPos fallback = null;
		boolean onLand = false;
		for (int attempt = 0; attempt < TRIES; attempt++) {
			double distance = ring.min + random.nextDouble() * (ring.max - ring.min);
			// Look further round each time. In the outer rings that's never far enough to get close to one of vanilla's.
			double turned = angle + (random.nextDouble() - 0.5) * attempt / TRIES * (ring.max < CLOSE ? Math.PI * 2 : 0.5);
			int x = (int) Math.round(Math.cos(turned) * distance);
			int z = (int) Math.round(Math.sin(turned) * distance);
			if (fallback == null) {
				fallback = chunk(x, z);
			}
			var found = biomes.findBiomeHorizontal(x, 0, z, BIOME_SEARCH, preferredBiomes()::contains, random.fork(), randomState);
			if (found != null) {
				BlockPos spot = found.getFirst();
				if (Direction.Plane.HORIZONTAL.stream().allMatch(side -> isLand(spot.relative(side, LAND), biomes, randomState)
					&& isLand(spot.relative(side, LAND).relative(side.getClockWise(), LAND), biomes, randomState))) {
					return chunk(spot.getX(), spot.getZ());
				}
				if (!onLand) {
					fallback = chunk(spot.getX(), spot.getZ());
					onLand = true;
				}
			}
		}
		return fallback;
	}

	private boolean isLand(BlockPos pos, BiomeSource biomes, RandomState randomState) {
		return biomes.findBiomeHorizontal(pos.getX(), 0, pos.getZ(), 0, preferredBiomes()::contains, RandomSource.create(0), randomState) != null;
	}

	private static ChunkPos chunk(int x, int z) {
		return new ChunkPos(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
	}

	@Override
	@SuppressWarnings({"unchecked", "rawtypes"})
	public MapCodec<ConcentricRingsStructurePlacement> codec() {
		return (MapCodec) RINGS_CODEC;
	}
}
