package com.superawesomestuff.craft.durability;

import com.superawesomestuff.craft.stronghold.StrongholdItems;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Durability follows the recipe (docs/season-1/enchanting/README.md#durability). Each item counts some pieces of its repair
 * material, usually as many as its recipe takes, and one piece repairs that share of it, so a full repair costs what the
 * recipe did. Tools and armour of a tier also get their durability from it: pieces times what one piece is worth.
 */
public final class RecipeDurability {
	private static final Map<String, Integer> TOOL_PIECES = Map.of(
		"pickaxe", 3, "axe", 3, "sword", 2, "hoe", 2, "shovel", 1, "spear", 1);
	private static final Map<String, Integer> ARMOUR_PIECES = Map.of(
		"helmet", 5, "chestplate", 8, "leggings", 7, "boots", 4);

	// What one piece is worth is vanilla's average per piece over the tier: a tier's six tools take 12 pieces, and an armour
	// set takes 24.
	private static final Map<String, Integer> TOOL_WORTH = Map.of(
		"wooden", 30, "stone", 66, "copper", 95, "iron", 125, "golden", 16, "diamond", 781, "netherite", 1016);
	private static final Map<String, Integer> ARMOUR_WORTH = Map.of(
		"leather", 11, "copper", 25, "chainmail", 34, "iron", 34, "golden", 16, "diamond", 76, "netherite", 85);

	/** Pieces in items outside the tiers, which keep vanilla's durability. Soul Flint and Steel is in {@link #pieces}. */
	private static final Map<Item, Integer> OTHER_PIECES = Map.ofEntries(
		Map.entry(Items.BOW, 3),
		Map.entry(Items.CROSSBOW, 2),
		Map.entry(Items.FISHING_ROD, 2),
		Map.entry(Items.SHEARS, 2),
		Map.entry(Items.TURTLE_HELMET, 5),
		Map.entry(Items.WOLF_ARMOR, 6),
		Map.entry(Items.SHIELD, 1),
		Map.entry(Items.FLINT_AND_STEEL, 1),
		Map.entry(Items.BRUSH, 1),
		Map.entry(Items.MACE, 1),
		Map.entry(Items.CARROT_ON_A_STICK, 1),
		Map.entry(Items.WARPED_FUNGUS_ON_A_STICK, 1));

	/** What anything unlisted counts, like the Trident and the Elytra, which have no recipe. */
	private static final int UNLISTED_PIECES = 2;

	private static final Map<Item, Integer> TIER_PIECES = new HashMap<>();
	private static final Map<Item, Integer> TIER_DURABILITY = new HashMap<>();

	static {
		addTiers(TOOL_PIECES, TOOL_WORTH);
		addTiers(ARMOUR_PIECES, ARMOUR_WORTH);
	}

	private RecipeDurability() {
	}

	private static void addTiers(Map<String, Integer> shapes, Map<String, Integer> tiers) {
		tiers.forEach((tier, worth) -> shapes.forEach((shape, pieces) -> {
			Identifier id = Identifier.withDefaultNamespace(tier + "_" + shape);
			Item item = BuiltInRegistries.ITEM.getOptional(id).orElseThrow(() -> new IllegalStateException("There's no item " + id));
			TIER_PIECES.put(item, pieces);
			TIER_DURABILITY.put(item, pieces * worth);
		}));
	}

	public static void init() {
		DefaultItemComponentEvents.MODIFY.register(context -> TIER_DURABILITY.forEach((item, durability) ->
			context.modify(item, builder -> builder.set(DataComponents.MAX_DAMAGE, durability))));
	}

	/** How many pieces of its repair material fully repair {@code item}. */
	public static int pieces(Item item) {
		// Not in a map: naming it while the mod starts would register the stronghold's blocks and items early.
		if (item == StrongholdItems.SOUL_FLINT_AND_STEEL) {
			return 1;
		}
		Integer pieces = TIER_PIECES.get(item);
		return pieces != null ? pieces : OTHER_PIECES.getOrDefault(item, UNLISTED_PIECES);
	}
}
