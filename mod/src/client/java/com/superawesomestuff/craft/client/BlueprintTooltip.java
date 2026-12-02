package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.build.Blueprints;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A blueprint's tooltip says what's on it and what to do next (docs/season-1/villages/README.md#the-builder). */
final class BlueprintTooltip {
	private BlueprintTooltip() {
	}

	static void add(ItemStack stack, List<Component> lines) {
		if (!stack.is(Blueprints.BLUEPRINT)) {
			return;
		}
		Blueprints.Data data = Blueprints.data(stack);
		int at = Math.min(lines.size(), 1);
		List<Component> add = new java.util.ArrayList<>();
		if (data.blank()) {
			if (data.cornerA().isPresent() && data.cornerB().isPresent()) {
				var a = data.cornerA().get().pos();
				var b = data.cornerB().get().pos();
				add.add(Component.translatable("superawesomecraft.blueprint.tip.box", Math.abs(a.getX() - b.getX()) + 1, Math.abs(a.getY() - b.getY()) + 1,
					Math.abs(a.getZ() - b.getZ()) + 1).withStyle(ChatFormatting.AQUA));
				add.add(Component.translatable("superawesomecraft.blueprint.tip.lock").withStyle(ChatFormatting.GRAY));
			} else if (data.cornerA().isPresent()) {
				var a = data.cornerA().get().pos();
				add.add(Component.translatable("superawesomecraft.blueprint.tip.corner", a.getX(), a.getY(), a.getZ()).withStyle(ChatFormatting.AQUA));
				add.add(Component.translatable("superawesomecraft.blueprint.tip.second").withStyle(ChatFormatting.GRAY));
			} else {
				add.add(Component.translatable("superawesomecraft.blueprint.tip.blank").withStyle(ChatFormatting.GRAY));
				add.add(Component.translatable("superawesomecraft.blueprint.tip.copy").withStyle(ChatFormatting.GRAY));
			}
		} else if (data.origin().isPresent()) {
			var o = data.origin().get().pos();
			add.add(Component.translatable("superawesomecraft.blueprint.tip.placed", o.getX(), o.getY(), o.getZ()).withStyle(ChatFormatting.AQUA));
			add.add(Component.translatable("superawesomecraft.blueprint.tip.give").withStyle(ChatFormatting.GRAY));
			add.add(Component.translatable("superawesomecraft.blueprint.tip.unplace").withStyle(ChatFormatting.GRAY));
		} else {
			add.add(Component.translatable("superawesomecraft.blueprint.tip.place").withStyle(ChatFormatting.GRAY));
		}
		if (!data.blank()) {
			add.add(Component.translatable("superawesomecraft.blueprint.tip.clear").withStyle(ChatFormatting.DARK_GRAY));
		}
		lines.addAll(at, add);
	}
}
