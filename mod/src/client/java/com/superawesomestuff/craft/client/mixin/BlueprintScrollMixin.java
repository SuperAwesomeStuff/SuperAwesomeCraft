package com.superawesomestuff.craft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.client.BlueprintScroll;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sneak-scrolling with a custom blueprint's box grows or shrinks it instead of changing the hotbar slot ({@link BlueprintScroll}). */
@Mixin(MouseHandler.class)
public abstract class BlueprintScrollMixin {
	@WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/ScrollWheelHandler;getNextScrollWheelSelection(DII)I"))
	private int superawesomecraft$blueprintScroll(double wheel, int current, int size, Operation<Integer> original) {
		return BlueprintScroll.scrolled((int) Math.signum(wheel)) ? current : original.call(wheel, current, size);
	}
}
