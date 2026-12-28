package com.superawesomestuff.craft.fasttest.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$CompileTask")
class CompileTaskMixin {
	@Shadow
	@Final
	private long startTimeNs;

	/** Sections with nothing to draw share one mesh that has no start time, and {@link RenderSectionMixin} compares those. */
	@ModifyExpressionValue(method = "doTask", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/chunk/CompiledSectionMesh;EMPTY:Lnet/minecraft/client/renderer/chunk/SectionMesh;"))
	private SectionMesh withStartTime(SectionMesh empty) {
		long startTime = this.startTimeNs;
		return new SectionMesh() {
			@Override
			public boolean facesCanSeeEachother(Direction direction1, Direction direction2) {
				return empty.facesCanSeeEachother(direction1, direction2);
			}

			@Override
			public long getCompileTaskStartTime() {
				return startTime;
			}
		};
	}
}
