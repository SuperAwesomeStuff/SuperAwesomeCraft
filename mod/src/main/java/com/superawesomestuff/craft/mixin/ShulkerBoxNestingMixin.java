package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps hoppers, droppers and crafters from putting a crate in a Shulker box. Vanilla only stops Shulker boxes here. */
@Mixin(ShulkerBoxBlockEntity.class)
public abstract class ShulkerBoxNestingMixin {
	@ModifyReturnValue(method = "canPlaceItemThroughFace", at = @At("RETURN"))
	private boolean superawesomecraft$noCrates(boolean allowed, int slot, ItemStack stack, @Nullable Direction direction) {
		return allowed && stack.getItem().canFitInsideContainerItems();
	}
}
