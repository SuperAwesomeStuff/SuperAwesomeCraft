package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.cart.Carts;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Every minecart but the classic ones uses the experimental minecart physics, chosen per cart instead of by the world's
 * feature flag (docs/season-1/getting-around/README.md#minecarts). Runs on both sides, so the client builds the same
 * behaviour and accepts the along-track movement packets.
 */
@Mixin(AbstractMinecart.class)
public abstract class MinecartPhysicsMixin {
	@Redirect(
		method = {
			"<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
			"getCurrentBlockPosOrRailBelow",
			"createInterpolationHandler",
			"move",
			"applyEffectsFromBlocks()V",
			"pushOtherMinecart"
		},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/minecart/AbstractMinecart;useExperimentalMovement(Lnet/minecraft/world/level/Level;)Z"),
		require = 7
	)
	private boolean superawesomecraft$perCart(Level level) {
		return Carts.newPhysics((AbstractMinecart) (Object) this);
	}
}
