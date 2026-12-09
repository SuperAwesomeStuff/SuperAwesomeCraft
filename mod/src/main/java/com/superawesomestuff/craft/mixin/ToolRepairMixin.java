package com.superawesomestuff.craft.mixin;

import com.mojang.datafixers.util.Pair;
import com.superawesomestuff.craft.durability.ToolRepair;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla's two-tools repair keeps the enchanted tool's enchantments (see {@link ToolRepair}). */
@Mixin(RepairItemRecipe.class)
public abstract class ToolRepairMixin {
	@Shadow
	private static @Nullable Pair<ItemStack, ItemStack> getItemsToCombine(CraftingInput input) {
		throw new AssertionError();
	}

	@Inject(method = "canCombine", at = @At("RETURN"), cancellable = true)
	private static void superawesomecraft$notTwoEnchanted(ItemStack first, ItemStack second, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && !ToolRepair.allowed(first, second)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "assemble", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$keepEnchantments(CraftingInput input, CallbackInfoReturnable<ItemStack> cir) {
		Pair<ItemStack, ItemStack> pair = getItemsToCombine(input);
		if (pair != null) {
			ItemStack kept = ToolRepair.combine(pair.getFirst(), pair.getSecond());
			if (kept != null) {
				cir.setReturnValue(kept);
			}
		}
	}
}
