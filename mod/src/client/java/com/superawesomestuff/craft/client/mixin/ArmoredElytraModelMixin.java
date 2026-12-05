package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A worn armored Elytra draws its chestplate on the body, as in the Armored Elytra mod (MIT); the wings draw as normal. */
@Mixin(HumanoidArmorLayer.class)
public abstract class ArmoredElytraModelMixin {
	@ModifyVariable(method = "renderArmorPiece", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private ItemStack superawesomecraft$chestplate(ItemStack stack) {
		return ArmoredElytra.isArmored(stack) ? ArmoredElytra.chestplate(stack) : stack;
	}
}
