package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.teleport.Teleportation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Potion of Teleportation can only be started with a player's head or the home symbol selected. */
@Mixin(Item.class)
public abstract class TeleportationUseMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$needsTarget(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (Teleportation.isPotion(player.getItemInHand(hand)) && !Teleportation.canDrink(player)) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
