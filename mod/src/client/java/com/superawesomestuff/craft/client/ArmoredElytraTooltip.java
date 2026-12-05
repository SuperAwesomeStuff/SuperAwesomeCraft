package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** An armored Elytra's tooltip names its chestplate, shows each half's durability, and says how to split it. */
public final class ArmoredElytraTooltip {
	private ArmoredElytraTooltip() {
	}

	public static void add(ItemStack stack, List<Component> lines) {
		if (!ArmoredElytra.isArmored(stack)) {
			return;
		}
		ItemStack chest = ArmoredElytra.chestplate(stack);
		int at = Math.min(1, lines.size());
		lines.add(at++, Component.translatable("superawesomecraft.armored_elytra.with", chest.getHoverName()).withStyle(ChatFormatting.GOLD));
		lines.add(at++, half("superawesomecraft.armored_elytra.wings", stack));
		lines.add(at++, half("superawesomecraft.armored_elytra.chestplate", chest));
		lines.add(at, Component.translatable("superawesomecraft.armored_elytra.split").withStyle(ChatFormatting.DARK_GRAY));
	}

	private static Component half(String key, ItemStack stack) {
		int left = stack.getMaxDamage() - stack.getDamageValue();
		boolean broken = stack.isBroken() || (ArmoredElytra.isArmored(stack) && !ArmoredElytra.wingsWork(stack));
		return Component.translatable(key, left, stack.getMaxDamage()).withStyle(broken ? ChatFormatting.RED : ChatFormatting.GRAY);
	}
}
