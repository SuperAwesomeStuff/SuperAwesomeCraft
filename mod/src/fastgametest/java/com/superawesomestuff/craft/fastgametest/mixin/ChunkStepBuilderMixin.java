package com.superawesomestuff.craft.fastgametest.mixin;

import net.minecraft.world.level.chunk.status.ChunkStep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChunkStep.Builder.class)
class ChunkStepBuilderMixin {
	/**
	 * A chunk waits for every chunk up to 8 away to say which structures start there, so a test's small place took hundreds of them. The
	 * tests' worlds have no structures (see {@link ChunkGeneratorMixin}), and nothing else looks further than the next chunk.
	 */
	@ModifyVariable(method = "addRequirement", at = @At("HEAD"), argsOnly = true)
	private int onlyTheNextChunk(int radius) {
		return Math.min(radius, 1);
	}
}
