package com.superawesomestuff.craft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A click that reeled the hook in (or let go of the rope) is spent: held a moment too long, it mustn't start charging the
 * next cast. So until the use key comes up, holding it doesn't use anything again. A new press still does.
 */
@Mixin(Minecraft.class)
public abstract class FishingRodRecastMixin {
	@Shadow
	@Final
	public Options options;
	@Shadow
	private int rightClickDelay;

	@Unique
	private boolean superawesomecraft$spent;

	@WrapOperation(method = "startUseItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult superawesomecraft$noticeReelIn(MultiPlayerGameMode gameMode, Player player, InteractionHand hand, Operation<InteractionResult> use) {
		if (player.fishing != null && player.getItemInHand(hand).getItem() instanceof FishingRodItem) {
			this.superawesomecraft$spent = true;
			if (this.options.toggleUse().get() && this.options.keyUse.isDown()) {
				// The click switched use on. Switch it back off, or the next one switches it off instead of charging.
				this.options.keyUse.setDown(true);
			}
		}
		return use.call(gameMode, player, hand);
	}

	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void superawesomecraft$waitForRelease(CallbackInfo ci) {
		if (!this.options.keyUse.isDown()) {
			this.superawesomecraft$spent = false;
		} else if (this.superawesomecraft$spent) {
			// Vanilla only repeats a held use once this has counted down to 0.
			this.rightClickDelay = 2;
		}
	}
}
