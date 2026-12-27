package com.superawesomestuff.craft.fastgametest.mixin;

import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
class ChunkGeneratorMixin {
	/** Looks for structures up to 8 chunks away, which {@link ChunkStepBuilderMixin} no longer loads. In a world that has structures, this would crash. */
	@Inject(method = "createReferences", at = @At("HEAD"), cancellable = true)
	private void thereAreNone(WorldGenLevel level, StructureManager structures, ChunkAccess chunk, CallbackInfo info) {
		if (!level.getServer().getWorldGenSettings().options().generateStructures()) {
			info.cancel();
		}
	}
}
