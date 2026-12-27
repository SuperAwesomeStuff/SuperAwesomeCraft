package com.superawesomestuff.craft.fastgametest.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(FlatLevelSource.class)
class FlatLevelSourceMixin {
	@Unique
	private LevelChunkSection[] first;

	/** Every chunk of the tests' flat world is the same 68 layers, and the game places them block by block. This copies the first chunk. */
	@WrapMethod(method = "buildTerrain")
	private CompletableFuture<ChunkAccess> copied(ChunkAccess chunk, Blender blender, RandomState random, StructureManager structures, WorldGenRegion region,
		Set<Holder<Biome>> biomes, Operation<CompletableFuture<ChunkAccess>> original) {
		LevelChunkSection[] sections = chunk.getSections();
		if (this.first == null) {
			return original.call(chunk, blender, random, structures, region, biomes).thenApply(built -> {
				this.first = Arrays.stream(sections).map(LevelChunkSection::copy).toArray(LevelChunkSection[]::new);
				return built;
			});
		}
		Arrays.setAll(sections, i -> this.first[i].copy());
		return CompletableFuture.completedFuture(chunk);
	}
}
