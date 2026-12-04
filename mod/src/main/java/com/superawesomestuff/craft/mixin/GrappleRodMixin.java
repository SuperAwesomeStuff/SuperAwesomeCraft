package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.GrappleRope;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a Grapple rope holds, using the rod winches in (on the client, see GrappleRopeClient) instead of reeling the hook
 * back. Jumping lets go (docs/season-1/getting-around/README.md#grapple-fishing-rod-enchantment).
 */
@Mixin(FishingRodItem.class)
public abstract class GrappleRodMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$winch(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (GrappleRope.holding(player.fishing) != null) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
