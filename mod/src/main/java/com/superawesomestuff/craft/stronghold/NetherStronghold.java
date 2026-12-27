package com.superawesomestuff.craft.stronghold;

import com.mojang.serialization.MapCodec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The Nether Stronghold: a fort built to stop what came through a Nether portal, then sealed by the people who lost it
 * (docs/season-1/nether-stronghold.md). It's built in code, as vanilla's Stronghold is, so every one has a portal room
 * and every wall can depend on how close it is to the portal. Nothing in it is unbreakable.
 */
public class NetherStronghold extends Structure {
	public static final MapCodec<NetherStronghold> CODEC = simpleCodec(NetherStronghold::new);
	public static final StructureType<NetherStronghold> TYPE =
		Registry.register(BuiltInRegistries.STRUCTURE_TYPE, SuperAwesomeCraft.id("nether_stronghold"), () -> CODEC);
	public static final ResourceKey<Structure> KEY = ResourceKey.create(Registries.STRUCTURE, SuperAwesomeCraft.id("nether_stronghold"));
	public static final ResourceKey<StructureSet> SET = ResourceKey.create(Registries.STRUCTURE_SET, SuperAwesomeCraft.id("nether_strongholds"));

	public NetherStronghold(StructureSettings settings) {
		super(settings);
	}

	/** Registers everything before the first world loads. */
	public static void init() {
		Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, SuperAwesomeCraft.id("stronghold_rings"), StrongholdRings.RINGS_CODEC);
		StrongholdItems.init();
		NetherArena.init();
		StrongholdVisits.init();
		SuperAwesomeCraft.LOGGER.debug("Registered {} and {}", TYPE, StrongholdPiece.TYPE);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
		StrongholdLayout layout = StrongholdLayout.create(x, z, context.heightAccessor().getMinY(), context.random(),
			(gx, gz) -> context.chunkGenerator().getFirstOccupiedHeight(gx, gz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()));
		long seed = context.random().nextLong();
		return Optional.of(new GenerationStub(new BlockPos(x, layout.entrance().getY(), z),
			builder -> StrongholdPiece.of(layout, seed).forEach(builder::addPiece)));
	}

	@Override
	public StructureType<?> type() {
		return TYPE;
	}
}
