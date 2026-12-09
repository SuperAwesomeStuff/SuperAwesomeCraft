package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.superawesomestuff.craft.cart.Carts;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.MinecartItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Placing a new-physics cart by hand won't put it inside another cart, as in vanilla's experiment; classic carts still
 * stack like vanilla's (docs/season-1/getting-around/README.md#minecarts).
 */
@Mixin(MinecartItem.class)
public abstract class MinecartItemMixin {
	@ModifyExpressionValue(method = "useOn",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/minecart/AbstractMinecart;useExperimentalMovement(Lnet/minecraft/world/level/Level;)Z"))
	private boolean superawesomecraft$perType(boolean original, @Local AbstractMinecart cart) {
		return Carts.newPhysics(cart);
	}
}
