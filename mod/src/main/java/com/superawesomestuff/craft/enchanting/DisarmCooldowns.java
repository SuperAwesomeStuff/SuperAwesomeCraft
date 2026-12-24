package com.superawesomestuff.craft.enchanting;

import net.minecraft.world.item.ItemStack;

/**
 * Added to a player's item cooldowns by {@code ItemCooldownsMixin}: which of them came from a Bulwark disarm. Like any
 * cooldown, a disarm covers every item of the weapon's type, and no other type.
 */
public interface DisarmCooldowns {
	void superawesomecraft$disarm(ItemStack weapon, int ticks);

	boolean superawesomecraft$isDisarmed(ItemStack weapon);
}
