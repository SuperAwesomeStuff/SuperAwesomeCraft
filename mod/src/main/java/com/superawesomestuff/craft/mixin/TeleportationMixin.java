package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.teleport.Teleportation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Potion of Teleportation only finishes while something is still selected (docs/season-1/teleportation/README.md): if the
 * selection is lost mid-drink, drinking stops and the potion isn't used.
 */
@Mixin(LivingEntity.class)
public abstract class TeleportationMixin {
	@Shadow
	protected ItemStack useItem;

	@Shadow
	public abstract void stopUsingItem();

	@Inject(method = "completeUsingItem", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$needsTarget(CallbackInfo ci) {
		if ((Object) this instanceof Player player && Teleportation.isPotion(this.useItem) && !Teleportation.canDrink(player)) {
			this.stopUsingItem();
			ci.cancel();
		}
	}
}
