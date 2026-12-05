package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The wings of an armored Elytra draw as the Elytra half alone, so the chestplate's enchantments don't make them shimmer. */
@Mixin(WingsLayer.class)
public abstract class ArmoredElytraWingsMixin {
	@ModifyVariable(method = "submit", at = @At("STORE"), ordinal = 0)
	private ItemStack superawesomecraft$wings(ItemStack stack) {
		return ArmoredElytra.isArmored(stack) ? ArmoredElytra.elytraHalf(stack) : stack;
	}
}
