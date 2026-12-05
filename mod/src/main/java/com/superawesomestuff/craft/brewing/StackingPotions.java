package com.superawesomestuff.craft.brewing;

import java.util.List;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Identical potions stack (docs/season-1/brewing/README.md): potions, splash potions and lingering potions stack to
 * {@link #STACK}, like honey bottles. The brewing stand is unchanged: its bottle slots still take one potion each, and
 * hoppers still can't add a second.
 */
public final class StackingPotions {
	public static final int STACK = 16;
	public static final List<Item> POTIONS = List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);

	private StackingPotions() {
	}

	public static void init() {
		DefaultItemComponentEvents.MODIFY.register(context -> POTIONS.forEach(item ->
			context.modify(item, builder -> builder.set(DataComponents.MAX_STACK_SIZE, STACK))));
	}
}
