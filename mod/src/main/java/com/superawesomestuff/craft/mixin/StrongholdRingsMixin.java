package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.stronghold.StrongholdRings;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nether Strongholds use their own ring distances ({@link StrongholdRings}). Vanilla's rings are untouched. */
@Mixin(ChunkGeneratorStructureState.class)
public abstract class StrongholdRingsMixin {
	@Shadow
	@Final
	private RandomState randomState;
	@Shadow
	@Final
	private BiomeSource biomeSource;
	@Shadow
	@Final
	private long concentricRingsSeed;

	@Inject(method = "generateRingPositions", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$ownRings(Holder<StructureSet> set, ConcentricRingsStructurePlacement placement,
		CallbackInfoReturnable<CompletableFuture<List<ChunkPos>>> info) {
		if (placement instanceof StrongholdRings rings) {
			info.setReturnValue(CompletableFuture.supplyAsync(() -> rings.positions(concentricRingsSeed, biomeSource, randomState),
				Util.backgroundExecutor().forName("netherStrongholdRings")));
		}
	}
}
