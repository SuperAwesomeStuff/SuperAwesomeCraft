package com.superawesomestuff.craft.durability;

import com.superawesomestuff.craft.enchanting.ModComponents;
import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;

/**
 * Two of the same tool in the crafting grid (vanilla's repair recipe), when one is enchanted: the enchanted one keeps its
 * enchantments and slot upgrades and gets the other's durability, with vanilla's 5% bonus. Vanilla would strip every
 * enchantment but curses. Two enchanted tools don't combine at all, so nobody loses enchantments by accident; moving
 * them is the anvil's job. Applied to vanilla's recipe by {@code ToolRepairMixin}.
 */
public final class ToolRepair {
	private ToolRepair() {
	}

	/** Whether combining would lose something: an enchantment other than a curse, or a slot upgrade. */
	public static boolean hasKeepsakes(ItemStack stack) {
		if (stack.getOrDefault(ModComponents.SLOT_UPGRADES, 0) != 0) {
			return true;
		}
		for (Holder<Enchantment> enchantment : EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet()) {
			if (!enchantment.is(EnchantmentTags.CURSE)) {
				return true;
			}
		}
		return false;
	}

	/** Whether vanilla's recipe may combine these two: not when both carry enchantments or upgrades. */
	public static boolean allowed(ItemStack first, ItemStack second) {
		return !(hasKeepsakes(first) && hasKeepsakes(second));
	}

	/**
	 * The enchanted tool, repaired with the plain one's durability, or null when neither is enchanted (vanilla's result
	 * stands).
	 */
	public static @Nullable ItemStack combine(ItemStack first, ItemStack second) {
		ItemStack kept = hasKeepsakes(first) ? first : hasKeepsakes(second) ? second : null;
		if (kept == null) {
			return null;
		}
		ItemStack other = kept == first ? second : first;
		int durability = kept.getMaxDamage();
		int remaining = (kept.getMaxDamage() - kept.getDamageValue()) + (other.getMaxDamage() - other.getDamageValue()) + durability * 5 / 100;
		ItemStack result = kept.copy();
		result.setDamageValue(Math.max(durability - remaining, 0));
		return result;
	}
}
