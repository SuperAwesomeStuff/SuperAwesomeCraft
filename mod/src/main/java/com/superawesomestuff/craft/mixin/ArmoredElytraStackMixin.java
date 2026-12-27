package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An armored Elytra re-works its armour and enchantments whenever the wings' wear changes (so broken wings switch off only
 * the Elytra's own enchantments) and whenever one is loaded, so one from an old world has its chestplate's armour as it
 * is today. Its durability bar shows whichever half is more worn.
 */
@Mixin(ItemStack.class)
public abstract class ArmoredElytraStackMixin {
	/** The constructor that reads a saved or received stack. */
	@Inject(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V", at = @At("TAIL"))
	private void superawesomecraft$refreshLoaded(Holder<Item> item, int count, DataComponentPatch components, CallbackInfo ci) {
		ItemStack self = (ItemStack) (Object) this;
		if (ArmoredElytra.isArmored(self)) {
			ArmoredElytra.refresh(self);
		}
	}

	@Inject(method = "setDamageValue", at = @At("TAIL"))
	private void superawesomecraft$refresh(int value, CallbackInfo ci) {
		ItemStack self = (ItemStack) (Object) this;
		if (ArmoredElytra.isArmored(self)) {
			ArmoredElytra.refresh(self);
		}
	}

	@Inject(method = "isBarVisible", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$barVisible(CallbackInfoReturnable<Boolean> cir) {
		ItemStack self = (ItemStack) (Object) this;
		if (ArmoredElytra.isArmored(self)) {
			cir.setReturnValue(ArmoredElytra.worstWear(self) > 0);
		}
	}

	@Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$barWidth(CallbackInfoReturnable<Integer> cir) {
		ItemStack self = (ItemStack) (Object) this;
		if (ArmoredElytra.isArmored(self)) {
			cir.setReturnValue(Math.clamp(Math.round(13.0F - ArmoredElytra.worstWear(self) * 13.0F), 0, 13));
		}
	}

	@Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$barColor(CallbackInfoReturnable<Integer> cir) {
		ItemStack self = (ItemStack) (Object) this;
		if (ArmoredElytra.isArmored(self)) {
			cir.setReturnValue(Mth.hsvToRgb(Math.max(0.0F, 1.0F - ArmoredElytra.worstWear(self)) / 3.0F, 1.0F, 1.0F));
		}
	}
}
