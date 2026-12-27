package com.superawesomestuff.craft.armour;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

/**
 * Each piece of Netherite armour players wear gives {@link #EXTRA_ARMOUR} more armour point than vanilla
 * (docs/season-1/nether.md#netherite-armour). It's the items' default, so pieces in old worlds have it too.
 */
public final class NetheriteArmour {
	public static final int EXTRA_ARMOUR = 1;
	private static final Map<ArmorType, Item> PIECES = Map.of(
		ArmorType.HELMET, Items.NETHERITE_HELMET,
		ArmorType.CHESTPLATE, Items.NETHERITE_CHESTPLATE,
		ArmorType.LEGGINGS, Items.NETHERITE_LEGGINGS,
		ArmorType.BOOTS, Items.NETHERITE_BOOTS);

	private NetheriteArmour() {
	}

	public static void init() {
		ArmorMaterial vanilla = ArmorMaterials.NETHERITE;
		Map<ArmorType, Integer> defense = new EnumMap<>(vanilla.defense());
		PIECES.keySet().forEach(type -> defense.merge(type, EXTRA_ARMOUR, Integer::sum));
		ArmorMaterial stronger = new ArmorMaterial(vanilla.durability(), defense, vanilla.enchantmentValue(), vanilla.equipSound(),
			vanilla.toughness(), vanilla.knockbackResistance(), vanilla.repairIngredient(), vanilla.assetId());
		DefaultItemComponentEvents.MODIFY.register(context -> PIECES.forEach((type, item) ->
			context.modify(item, builder -> builder.set(DataComponents.ATTRIBUTE_MODIFIERS, stronger.createAttributes(type)))));
	}
}
