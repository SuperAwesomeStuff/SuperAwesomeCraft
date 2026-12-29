package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.client.GrappleLineState;
import java.util.List;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(FishingHookRenderState.class)
public abstract class GrappleLineStateMixin implements GrappleLineState {
	@Unique
	private @Nullable List<Vec3> superawesomecraft$line;

	@Override
	public @Nullable List<Vec3> superawesomecraft$line() {
		return superawesomecraft$line;
	}

	@Override
	public void superawesomecraft$setLine(@Nullable List<Vec3> line) {
		superawesomecraft$line = line;
	}
}
