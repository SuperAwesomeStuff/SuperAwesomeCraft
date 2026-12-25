package com.superawesomestuff.craft.stronghold;

import com.mojang.serialization.MapCodec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Generates the {@link Island} at 0, 0 in the Nether. The world's own seed draws it. */
public class NetherArena extends Structure {
	public static final MapCodec<NetherArena> CODEC = simpleCodec(NetherArena::new);
	public static final StructureType<NetherArena> TYPE =
		Registry.register(BuiltInRegistries.STRUCTURE_TYPE, SuperAwesomeCraft.id("nether_arena"), () -> CODEC);

	public NetherArena(StructureSettings settings) {
		super(settings);
	}

	static void init() {
		SuperAwesomeCraft.LOGGER.debug("Registered {} and {}", TYPE, ArenaPiece.TYPE);
		// A structure can't tell anyone that it's there, because it's built on another thread. The chunk it starts in can.
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
			for (Map.Entry<Structure, StructureStart> start : chunk.getAllStarts().entrySet()) {
				if (start.getKey() instanceof NetherArena && start.getValue().getPieces().getFirst() instanceof ArenaPiece piece) {
					Arenas.get(level).found(piece.middle(), piece.seed());
				}
			}
		});
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		BlockPos middle = middle(context.chunkPos());
		return Optional.of(new GenerationStub(middle, builder -> builder.addPiece(new ArenaPiece(middle, context.seed()))));
	}

	private static BlockPos middle(ChunkPos start) {
		return new BlockPos(start.getMinBlockX(), Island.FLOOR, start.getMinBlockZ());
	}

	/**
	 * Whether the lake reaches this chunk. The Nether's own fungi and glowstone don't grow there: they can reach into a chunk that
	 * the arena is already in, and would hang in the air over the yard.
	 */
	public static boolean clears(ChunkAccess chunk) {
		for (Map.Entry<Structure, LongSet> in : chunk.getAllReferences().entrySet()) {
			if (in.getKey() instanceof NetherArena) {
				for (long start : in.getValue()) {
					BlockPos middle = middle(ChunkPos.unpack(start));
					ChunkPos at = chunk.getPos();
					double x = Math.clamp(middle.getX(), at.getMinBlockX(), at.getMaxBlockX()) - middle.getX();
					double z = Math.clamp(middle.getZ(), at.getMinBlockZ(), at.getMaxBlockZ()) - middle.getZ();
					if (Math.hypot(x, z) < ArenaModel.LAKE) {
						return true;
					}
				}
			}
		}
		return false;
	}

	@Override
	public StructureType<?> type() {
		return TYPE;
	}
}
