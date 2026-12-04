package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.cart.Carts;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** New-physics carts collide the experiment's way. See {@link MinecartPhysicsMixin}. */
@Mixin(CollisionContext.class)
public interface MinecartCollisionMixin {
	@Inject(method = "of(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/shapes/CollisionContext;", at = @At("HEAD"), cancellable = true)
	private static void superawesomecraft$perCart(Entity entity, CallbackInfoReturnable<CollisionContext> cir) {
		if (entity instanceof AbstractMinecart minecart && Carts.newPhysics(minecart)) {
			cir.setReturnValue(MinecartCollisionContextAccessor.superawesomecraft$create(minecart, false));
		}
	}
}
