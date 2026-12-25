package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.stronghold.Arenas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Nether's own piglins and monsters don't appear in or around the arena, where they'd get mixed up with the horde. */
@Mixin(NaturalSpawner.class)
public abstract class ArenaSpawnMixin {
	@Inject(method = "mobsAt", at = @At("HEAD"), cancellable = true)
	private static void superawesomecraft$onlyTheHorde(ServerLevel level, StructureManager structures, ChunkGenerator generator, MobCategory category,
		BlockPos pos, CallbackInfoReturnable<WeightedList<MobSpawnSettings.SpawnerData>> info) {
		if (category == MobCategory.MONSTER && Arenas.isQuiet(level, pos)) {
			info.setReturnValue(WeightedList.of());
		}
	}
}
