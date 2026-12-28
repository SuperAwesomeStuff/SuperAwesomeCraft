package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.fishing.RodCast;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The hook's flight: every bobber flies the arc of {@link RodCast} until it touches water or hooks something, and is
 * vanilla's from then on.
 */
@Mixin(FishingHook.class)
public abstract class GrappleHookMixin extends Projectile {
	@Shadow
	private @Nullable Entity hookedIn;

	/** Touched water or hooked an entity: it's vanilla's bobber from now on. */
	@Unique
	private boolean superawesomecraft$fishing;

	protected GrappleHookMixin(EntityType<? extends Projectile> type, Level level) {
		super(type, level);
	}

	@Inject(method = "getDefaultGravity", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$castGravity(CallbackInfoReturnable<Double> cir) {
		if (!superawesomecraft$fishing) {
			cir.setReturnValue(RodCast.GRAVITY);
		}
	}

	@ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
	private double superawesomecraft$castDrag(double vanilla) {
		return superawesomecraft$fishing ? vanilla : 1.0;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void superawesomecraft$noticeFishing(CallbackInfo ci) {
		if (hookedIn != null || this.level().getFluidState(this.blockPosition()).is(FluidTags.WATER)) {
			superawesomecraft$fishing = true;
		}
	}
}
