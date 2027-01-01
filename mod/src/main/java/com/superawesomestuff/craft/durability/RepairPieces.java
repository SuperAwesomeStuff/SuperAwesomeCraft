package com.superawesomestuff.craft.durability;

import com.superawesomestuff.craft.stronghold.StrongholdItems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * How many pieces of its repair material fully repair an item: as many as its recipe takes
 * (docs/season-1/enchanting/README.md#durability). Netherite gear counts the Diamonds in the diamond item it's made from.
 */
public final class RepairPieces {
	private static final Map<String, Integer> TOOLS = Map.of(
		"pickaxe", 3, "axe", 3, "sword", 2, "hoe", 2, "shovel", 1, "spear", 1);
	private static final Map<String, Integer> ARMOUR = Map.of(
		"helmet", 5, "chestplate", 8, "leggings", 7, "boots", 4);

	/** What anything unlisted takes, like the Trident and the Elytra, which have no recipe. */
	private static final int UNLISTED = 2;

	private static final Map<Item, Integer> PIECES = new HashMap<>(Map.ofEntries(
		Map.entry(Items.BOW, 3),
		Map.entry(Items.CROSSBOW, 2),
		Map.entry(Items.FISHING_ROD, 2),
		Map.entry(Items.SHEARS, 2),
		Map.entry(Items.TURTLE_HELMET, 5),
		Map.entry(Items.WOLF_ARMOR, 6),
		Map.entry(Items.SHIELD, 1),
		Map.entry(Items.FLINT_AND_STEEL, 1),
		Map.entry(StrongholdItems.SOUL_FLINT_AND_STEEL, 1),
		Map.entry(Items.BRUSH, 1),
		Map.entry(Items.MACE, 1),
		Map.entry(Items.CARROT_ON_A_STICK, 1),
		Map.entry(Items.WARPED_FUNGUS_ON_A_STICK, 1)));

	static {
		addTiers(List.of("wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"), TOOLS);
		addTiers(List.of("leather", "copper", "chainmail", "iron", "golden", "diamond", "netherite"), ARMOUR);
	}

	private RepairPieces() {
	}

	private static void addTiers(List<String> tiers, Map<String, Integer> shapes) {
		tiers.forEach(tier -> shapes.forEach((shape, pieces) -> {
			Identifier id = Identifier.withDefaultNamespace(tier + "_" + shape);
			PIECES.put(BuiltInRegistries.ITEM.getOptional(id).orElseThrow(() -> new IllegalStateException("There's no item " + id)), pieces);
		}));
	}

	public static int of(Item item) {
		return PIECES.getOrDefault(item, UNLISTED);
	}
}
