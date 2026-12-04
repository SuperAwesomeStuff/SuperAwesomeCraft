package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.cart.Carts;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Placing a new-physics cart by hand won't put it inside another cart, as in vanilla's experiment; classic carts still
 * stack like vanilla's (docs/season-1/getting-around/README.md#minecarts).
 */
@Mixin(MinecartItem.class)
public abstract class MinecartItemMixin {
	@Shadow
	@Final
	private EntityType<? extends AbstractMinecart> type;

	@Redirect(method = "useOn",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/minecart/AbstractMinecart;useExperimentalMovement(Lnet/minecraft/world/level/Level;)Z"))
	private boolean superawesomecraft$perType(Level level) {
		return Carts.newPhysics(type);
	}
}
