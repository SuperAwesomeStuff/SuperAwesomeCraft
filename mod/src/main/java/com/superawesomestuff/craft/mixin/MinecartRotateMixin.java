package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.cart.Carts;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** "Rotate with Minecarts" follows the cart's physics, not the world's feature flag. See {@link MinecartPhysicsMixin}. */
@Mixin(Minecart.class)
public abstract class MinecartRotateMixin {
	@Redirect(method = "positionRider",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/minecart/Minecart;useExperimentalMovement(Lnet/minecraft/world/level/Level;)Z"))
	private boolean superawesomecraft$perCart(Level level) {
		return Carts.newPhysics((Minecart) (Object) this);
	}
}
