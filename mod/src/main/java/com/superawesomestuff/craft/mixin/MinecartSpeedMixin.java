package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.cart.CartConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * New-physics carts take their speed limit from {@code minecarts.json} instead of the experiment's game rule, which
 * doesn't exist without the experiment (docs/season-1/getting-around/README.md#minecarts). Half speed in water, as in
 * vanilla.
 */
@Mixin(NewMinecartBehavior.class)
public abstract class MinecartSpeedMixin extends MinecartBehavior {
	protected MinecartSpeedMixin(AbstractMinecart minecart) {
		super(minecart);
	}

	@Inject(method = "getMaxSpeed", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$configuredSpeed(ServerLevel level, CallbackInfoReturnable<Double> cir) {
		cir.setReturnValue(CartConfig.get().maxSpeed * (this.minecart.isInWater() ? 0.5 : 1.0) / 20.0);
	}
}
