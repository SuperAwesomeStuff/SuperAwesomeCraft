package com.superawesomestuff.craft.fasttest.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SectionRenderDispatcher.RenderSection.class)
class RenderSectionMixin {
	@Shadow
	@Final
	public AtomicReference<SectionMesh> sectionMesh;

	/** Chunks fade in when they're first drawn, which can be in the screenshot itself. */
	@ModifyReturnValue(method = "getVisibility", at = @At("RETURN"))
	private float alreadyFadedIn(float visibility) {
		return 1;
	}

	/**
	 * When a section changes twice in a row, the older mesh can be ready last. Vanilla then shows that one, and the section
	 * stays out of date until it changes again. The mesh returned here is the one that's thrown away.
	 */
	@WrapMethod(method = "setSectionMesh")
	private SectionMesh keepNewest(SectionMesh mesh, Operation<SectionMesh> original) {
		// The render thread and the threads that compile sections both get here.
		synchronized (this.sectionMesh) {
			boolean older = mesh.getCompileTaskStartTime() < this.sectionMesh.get().getCompileTaskStartTime();
			return older ? mesh : original.call(mesh);
		}
	}
}
