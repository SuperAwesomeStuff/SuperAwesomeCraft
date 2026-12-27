package com.superawesomestuff.craft.fastgametest.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Util;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FlatLevelSource.class)
class FlatLevelSourceMixin {
	/**
	 * The game generates chunks one after another, and only hands the terrain of ordinary worlds to other threads. The tests'
	 * flat world has 68 layers, and most of a run went to waiting for them. This hands them over in the same way.
	 */
	@WrapMethod(method = "buildTerrain")
	private CompletableFuture<ChunkAccess> onOtherThreads(ChunkAccess chunk, Blender blender, RandomState random, StructureManager structures, WorldGenRegion region,
		Set<Holder<Biome>> biomes, Operation<CompletableFuture<ChunkAccess>> original) {
		return CompletableFuture.supplyAsync(() -> original.call(chunk, blender, random, structures, region, biomes), Util.backgroundExecutor()).thenCompose(done -> done);
	}
}
