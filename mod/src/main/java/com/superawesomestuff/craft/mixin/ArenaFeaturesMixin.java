package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.superawesomestuff.craft.stronghold.NetherArena;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Nothing of the Nether's own grows over the arena ({@link NetherArena#clears}). */
@Mixin(ChunkGenerator.class)
public abstract class ArenaFeaturesMixin {
	@WrapOperation(method = "applyBiomeDecoration", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/levelgen/placement/FeaturePlacer;placeWithBiomeCheck(Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z"))
	private boolean superawesomecraft$keepTheArenaClear(FeaturePlacer placer, PlacedFeature feature, RandomSource random, BlockPos origin, Operation<Boolean> place,
		@Local(argsOnly = true) ChunkAccess chunk) {
		return !NetherArena.clears(chunk) && place.call(placer, feature, random, origin);
	}
}
