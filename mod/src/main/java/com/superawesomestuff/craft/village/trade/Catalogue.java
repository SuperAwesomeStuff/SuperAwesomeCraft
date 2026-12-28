package com.superawesomestuff.craft.village.trade;

import com.superawesomestuff.craft.village.Engineers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/**
 * The fixed trade catalogues (docs/season-1/villages/README.md#trades). Every Villager of a profession at a level
 * offers the same trades at the same prices, unlocked level by level with the Village, matched to where players are:
 * level 1 is passing through (bulk blocks, copper gear, food, a bucket); level 2 a first base (iron gear, base blocks,
 * saplings, first redstone, colours); level 3 the first Nether trips and enchanting (Obsidian, gold armour, an Anvil,
 * cave and farm blocks); level 4 the Nether done and the End ahead (Nether blocks, diamond gear, Ender Chests, Golden
 * Apples, Blue Ice); level 5 late-game mega projects (End blocks, froglights, Sponges, Firework Rockets, trims). There's
 * no cap on menu length.
 *
 * <p>Rules the catalogue keeps (checked by tests): nothing on the never-sold list or any ore, ingot or Diamond is sold;
 * buy trades take only farmed and hunted goods; no item is both bought and sold; and no quest asks for an item a
 * Villager sells, so quests can't be bought. Prices follow the Super Awesome Villagers ladder: stackables cost 1
 * Emerald and the quantity carries the value (16, 8, 4, 2, 1 per Emerald). First-pass numbers to tune in the playtest.
 */
public final class Catalogue {
	/** Bump when the catalogue changes, so existing Villagers rebuild their offers. */
	public static final int VERSION = 4;
	private static final int UNLIMITED = 100_000;

	/** One trade. {@code sell}: the player pays Emeralds for {@code count} items. Otherwise the Villager buys them. */
	public record Entry(int level, String item, int count, int emeralds, boolean sell, int dailyDemand, Set<String> bonusTypes,
		@Nullable String vanillaTrade, @Nullable String book) {
	}

	private static final Map<ResourceKey<VillagerProfession>, List<Entry>> CATALOGUE = new LinkedHashMap<>();
	private static final Map<String, Integer> DEMAND = new HashMap<>();
	private static ResourceKey<VillagerProfession> current;

	/** Dye colours by the level their dye unlocks; concrete, stained glass and coloured terracotta follow, from level 2. */
	private static final List<List<String>> COLOURS = List.of(
		List.of("white", "black", "brown", "gray", "light_gray"),
		List.of("red", "yellow", "blue", "green"),
		List.of("orange", "lime", "light_blue", "cyan"),
		List.of("purple", "magenta", "pink"));

	static {
		// Level 1 is for passing through, 2 for a first base, 3 for the first Nether trips, 4 for getting ready for the
		// End, 5 for late-game mega projects (docs/season-1/villages/README.md#trades).
		profession(VillagerProfession.MASON);
		sell(1, "cobblestone", 16, 1); sell(1, "stone", 16, 1); sell(1, "dirt", 16, 1); sell(1, "gravel", 16, 1);
		sell(1, "andesite", 16, 1); sell(1, "diorite", 16, 1); sell(1, "granite", 16, 1); sell(1, "cobbled_deepslate", 16, 1);
		// Pure decoration (no recipe turns it back into shards), wanted early (playtest, December 2026).
		sell(1, "amethyst_block", 2, 1);
		sell(1, "sandstone", 8, 1, "desert");
		sell(2, "stone_bricks", 8, 1); sell(2, "deepslate", 16, 1); sell(2, "tuff", 16, 1); sell(2, "bricks", 8, 1);
		sell(2, "terracotta", 8, 1, "desert", "savanna"); sell(2, "mossy_cobblestone", 8, 1); sell(2, "mossy_stone_bricks", 8, 1);
		sell(2, "polished_andesite", 16, 1); sell(2, "polished_diorite", 16, 1); sell(2, "polished_granite", 16, 1);
		sell(2, "red_sandstone", 8, 1, "savanna"); sell(2, "smooth_sandstone", 8, 1, "desert"); sell(2, "grass_block", 8, 1, "plains");
		sell(2, "mud", 8, 1, "swamp");
		for (int tier = 0; tier < COLOURS.size(); tier++) {
			for (String colour : COLOURS.get(tier)) {
				sell(Math.max(2, tier + 1), colour + "_terracotta", 8, 1);
			}
		}
		sell(3, "mud_bricks", 8, 1, "swamp"); sell(3, "prismarine", 4, 1); sell(3, "obsidian", 2, 1); sell(3, "smooth_stone", 8, 1);
		sell(3, "packed_mud", 8, 1, "swamp"); sell(3, "deepslate_bricks", 8, 1); sell(3, "deepslate_tiles", 8, 1); sell(3, "polished_deepslate", 8, 1);
		sell(3, "tuff_bricks", 8, 1); sell(3, "polished_tuff", 8, 1); sell(3, "cracked_stone_bricks", 8, 1); sell(3, "chiseled_stone_bricks", 8, 1);
		sell(3, "calcite", 8, 1); sell(3, "dripstone_block", 8, 1);
		// 26.4's calcite set.
		sell(3, "calcite_pillar", 8, 1); sell(3, "polished_calcite", 8, 1); sell(3, "polished_calcite_bricks", 8, 1);
		sell(4, "netherrack", 16, 1); sell(4, "nether_bricks", 8, 1); sell(4, "basalt", 16, 1); sell(4, "blackstone", 16, 1);
		sell(4, "soul_sand", 8, 1); sell(4, "soul_soil", 8, 1); sell(4, "polished_blackstone_bricks", 8, 1); sell(4, "smooth_basalt", 8, 1);
		sell(4, "red_nether_bricks", 8, 1); sell(4, "quartz_block", 2, 1); sell(4, "quartz_bricks", 2, 1); sell(4, "smooth_quartz", 2, 1);
		sell(4, "prismarine_bricks", 4, 1); sell(4, "dark_prismarine", 2, 1);
		sell(5, "end_stone", 16, 1); sell(5, "end_stone_bricks", 8, 1); sell(5, "purpur_block", 8, 1); sell(5, "purpur_pillar", 8, 1);
		sell(5, "sculk", 8, 1);

		profession(VillagerProfession.CARTOGRAPHER);
		sell(1, "sand", 8, 1, "desert"); sell(1, "red_sand", 8, 1, "savanna"); sell(1, "glass", 8, 1); sell(1, "map", 1, 1);
		sell(1, "compass", 1, 2);
		sell(2, "glass_pane", 16, 1); sell(2, "tinted_glass", 2, 1); sell(2, "clock", 1, 2);
		vanilla(2, "cartographer/2/emerald_and_compass_explorer_jungle_map");
		vanilla(2, "cartographer/2/emerald_and_compass_explorer_swamp_map");
		sell(3, "spyglass", 1, 2); sell(3, "ice", 8, 1, "snow"); sell(3, "packed_ice", 4, 1, "snow"); sell(3, "item_frame", 4, 1);
		// 26.4's ice and snow building blocks.
		sell(3, "packed_ice_bricks", 4, 1, "snow"); sell(3, "chiseled_packed_ice", 4, 1, "snow"); sell(3, "snow_bricks", 8, 1, "snow");
		vanilla(3, "cartographer/3/emerald_and_compass_ocean_monument_map");
		vanilla(3, "cartographer/3/emerald_and_compass_buried_trial_chambers_map");
		sell(4, "blue_ice", 1, 2, "snow"); sell(4, "sea_lantern", 2, 1); sell(4, "glow_item_frame", 2, 1);
		// 26.4's Ice Cave decorations: Ice Crystals glow, Brittle Ice cracks underfoot.
		sell(4, "ice_crystal", 4, 1); sell(4, "icicle", 8, 1); sell(4, "brittle_ice", 4, 1, "snow");
		sell(5, "end_rod", 4, 1); sell(5, "ochre_froglight", 4, 1); sell(5, "verdant_froglight", 4, 1); sell(5, "pearlescent_froglight", 4, 1);
		vanilla(5, "cartographer/5/emerald_and_compass_woodland_mansion_map");

		profession(VillagerProfession.FLETCHER);
		sell(1, "oak_log", 16, 1, "plains"); sell(1, "birch_log", 16, 1); sell(1, "spruce_log", 16, 1, "taiga", "snow");
		sell(1, "arrow", 16, 1); sell(1, "bow", 1, 1); sell(1, "ladder", 8, 1);
		sell(2, "jungle_log", 16, 1, "jungle"); sell(2, "acacia_log", 16, 1, "savanna"); sell(2, "dark_oak_log", 16, 1);
		sell(2, "cherry_log", 16, 1); sell(2, "mangrove_log", 16, 1, "swamp"); sell(2, "pale_oak_log", 16, 1);
		sell(2, "crossbow", 1, 2); sell(2, "bamboo_block", 8, 1, "jungle"); sell(2, "bamboo", 16, 1, "jungle");
		sell(3, "scaffolding", 16, 1);
		sell(4, "crimson_stem", 16, 1); sell(4, "warped_stem", 16, 1); sell(4, "spectral_arrow", 8, 1);
		sell(5, "firework_rocket", 16, 1);

		profession(VillagerProfession.SHEPHERD);
		buy(1, "white_wool", 16, 1, 64);
		for (int tier = 0; tier < COLOURS.size(); tier++) {
			for (String colour : COLOURS.get(tier)) {
				sell(tier + 1, colour + "_dye", 8, 1);
			}
		}
		for (int tier = 0; tier < COLOURS.size(); tier++) {
			for (String colour : COLOURS.get(tier)) {
				sell(Math.max(2, tier + 1), colour + "_concrete", 8, 1);
				sell(Math.max(2, tier + 1), colour + "_stained_glass", 8, 1);
			}
		}
		sell(2, "painting", 2, 1);
		sell(3, "candle", 4, 1);

		profession(VillagerProfession.LEATHERWORKER);
		sell(1, "leather_helmet", 1, 1); sell(1, "leather_boots", 1, 1); sell(1, "leather_chestplate", 1, 2); sell(1, "leather_leggings", 1, 2);
		sell(2, "saddle", 1, 6); sell(2, "bundle", 1, 2);
		sell(3, "leather_horse_armor", 1, 4); sell(3, "armadillo_scute", 2, 1);
		sell(4, "iron_horse_armor", 1, 4); sell(4, "golden_horse_armor", 1, 6); sell(4, "diamond_horse_armor", 1, 10);
		sell(4, "white_harness", 1, 4); sell(4, "dried_ghast", 1, 8);

		profession(VillagerProfession.ARMORER);
		sell(1, "copper_helmet", 1, 1); sell(1, "copper_chestplate", 1, 2); sell(1, "copper_leggings", 1, 2); sell(1, "copper_boots", 1, 1);
		sell(1, "shield", 1, 1);
		sell(2, "iron_helmet", 1, 2); sell(2, "iron_chestplate", 1, 3); sell(2, "iron_leggings", 1, 3); sell(2, "iron_boots", 1, 2);
		sell(2, "chainmail_helmet", 1, 1); sell(2, "chainmail_chestplate", 1, 2); sell(2, "chainmail_leggings", 1, 2); sell(2, "chainmail_boots", 1, 1);
		// Gold armour keeps piglins calm on the first Nether trips.
		sell(3, "golden_helmet", 1, 4); sell(3, "golden_chestplate", 1, 5); sell(3, "golden_leggings", 1, 5); sell(3, "golden_boots", 1, 3);
		sell(4, "diamond_helmet", 1, 25); sell(4, "diamond_chestplate", 1, 40); sell(4, "diamond_leggings", 1, 35); sell(4, "diamond_boots", 1, 20);
		for (String trim : List.of("coast", "dune", "wild", "sentry", "tide", "vex")) {
			sell(5, trim + "_armor_trim_smithing_template", 1, 8);
		}

		profession(VillagerProfession.TOOLSMITH);
		sell(1, "copper_pickaxe", 1, 1); sell(1, "copper_axe", 1, 1); sell(1, "copper_shovel", 1, 1); sell(1, "copper_hoe", 1, 1);
		sell(1, "shears", 1, 1); sell(1, "flint_and_steel", 1, 1); sell(1, "bucket", 1, 1);
		sell(2, "iron_pickaxe", 1, 1); sell(2, "iron_axe", 1, 1); sell(2, "iron_shovel", 1, 1); sell(2, "iron_hoe", 1, 1); sell(2, "brush", 1, 1);
		// Enchanting starts around level 3, and with it combining books.
		sell(3, "anvil", 1, 10); sell(3, "grindstone", 1, 1); sell(3, "smithing_table", 1, 1);
		sell(4, "diamond_pickaxe", 1, 16); sell(4, "diamond_axe", 1, 16); sell(4, "diamond_shovel", 1, 6); sell(4, "diamond_hoe", 1, 11);

		profession(VillagerProfession.WEAPONSMITH);
		sell(1, "copper_sword", 1, 1); sell(1, "copper_spear", 1, 1);
		sell(2, "iron_sword", 1, 1); sell(2, "iron_spear", 1, 1);
		sell(4, "diamond_sword", 1, 11); sell(4, "diamond_spear", 1, 12);

		profession(VillagerProfession.CLERIC);
		buy(1, "rotten_flesh", 32, 1, 64); buy(1, "bone", 16, 1, 64); buy(1, "string", 16, 1, 64);
		sell(1, "redstone", 16, 1); sell(1, "lapis_lazuli", 8, 1); sell(1, "glass_bottle", 8, 1);
		buy(2, "spider_eye", 8, 1, 32); buy(2, "gunpowder", 8, 1, 32);
		// Frostbites' Ice Balls brew 26.4's Freezing potions.
		buy(3, "ice_ball", 8, 1, 32);
		sell(2, "amethyst_shard", 8, 1); sell(2, "fermented_spider_eye", 2, 1); sell(2, "slime_ball", 4, 1); sell(2, "ink_sac", 8, 1);
		sell(3, "glistering_melon_slice", 2, 1); sell(3, "rabbit_foot", 1, 2); sell(3, "phantom_membrane", 1, 2); sell(3, "golden_carrot", 4, 1);
		sell(3, "glow_ink_sac", 4, 1);
		sell(4, "quartz", 8, 1); sell(4, "glowstone", 4, 1); sell(4, "crying_obsidian", 2, 1); sell(4, "magma_block", 4, 1);
		sell(4, "golden_apple", 1, 4); sell(4, "ender_chest", 1, 6); sell(4, "respawn_anchor", 1, 6);
		sell(5, "end_crystal", 1, 4);

		profession(Engineers.KEY);
		sell(1, "lever", 8, 1); sell(1, "stone_button", 8, 1); sell(1, "redstone_torch", 8, 1); sell(1, "rail", 8, 1);
		sell(1, "stone_pressure_plate", 4, 1);
		sell(2, "repeater", 2, 1); sell(2, "comparator", 1, 1); sell(2, "piston", 1, 1); sell(2, "observer", 1, 1); sell(2, "hopper", 1, 2);
		sell(2, "dispenser", 1, 1); sell(2, "dropper", 2, 1); sell(2, "minecart", 1, 2); sell(2, "powered_rail", 2, 1);
		sell(2, "detector_rail", 2, 1); sell(2, "activator_rail", 2, 1);
		sell(3, "sticky_piston", 1, 2); sell(3, "redstone_lamp", 1, 1); sell(3, "daylight_detector", 1, 1); sell(3, "target", 1, 1);
		sell(3, "note_block", 4, 1); sell(3, "tripwire_hook", 4, 1); sell(3, "redstone_block", 2, 1); sell(3, "lightning_rod", 2, 1);
		sell(4, "slime_block", 1, 3); sell(4, "crafter", 1, 3); sell(4, "tnt", 1, 2);
		sell(5, "sculk_sensor", 1, 2);

		profession(VillagerProfession.FARMER);
		buy(1, "wheat", 16, 1, 64); buy(1, "carrot", 16, 1, 64); buy(1, "potato", 16, 1, 64); buy(1, "beetroot", 8, 1, 32);
		sell(1, "wheat_seeds", 16, 1); sell(1, "beetroot_seeds", 16, 1); sell(1, "bone_meal", 16, 1);
		sell(1, "oak_sapling", 4, 1, "plains"); sell(1, "birch_sapling", 4, 1); sell(1, "spruce_sapling", 4, 1, "taiga", "snow");
		buy(2, "pumpkin", 4, 1, 16); buy(2, "melon_slice", 32, 1, 64);
		sell(2, "pumpkin_seeds", 8, 1); sell(2, "melon_seeds", 8, 1); sell(2, "sweet_berries", 8, 1, "taiga");
		sell(2, "jungle_sapling", 4, 1, "jungle"); sell(2, "acacia_sapling", 4, 1, "savanna"); sell(2, "dark_oak_sapling", 4, 1);
		sell(2, "cherry_sapling", 4, 1); sell(2, "mangrove_propagule", 4, 1, "swamp"); sell(2, "pale_oak_sapling", 4, 1);
		sell(2, "brown_mushroom", 8, 1); sell(2, "red_mushroom", 8, 1); sell(2, "pink_petals", 8, 1);
		sell(3, "moss_block", 8, 1); sell(3, "glow_berries", 8, 1); sell(3, "cocoa_beans", 8, 1, "jungle"); sell(3, "azalea", 4, 1);
		sell(3, "flowering_azalea", 4, 1); sell(3, "big_dripleaf", 4, 1); sell(3, "podzol", 8, 1, "taiga"); sell(3, "mycelium", 8, 1);
		sell(3, "rooted_dirt", 8, 1); sell(3, "jack_o_lantern", 4, 1);
		buy(4, "nether_wart", 16, 1, 64); sell(4, "crimson_fungus", 4, 1); sell(4, "warped_fungus", 4, 1);
		buy(5, "chorus_fruit", 16, 1, 64); sell(5, "torchflower_seeds", 4, 1); sell(5, "pitcher_pod", 2, 1); sell(5, "spore_blossom", 1, 2);
		sell(5, "sniffer_egg", 1, 8);

		profession(VillagerProfession.BUTCHER);
		buy(1, "beef", 4, 1, 32); buy(1, "porkchop", 4, 1, 32); buy(1, "mutton", 4, 1, 32); buy(1, "chicken", 6, 1, 32);
		// Food for anyone passing through: bread and steak are quests, so the Butcher cooks pork, mutton and chicken.
		sell(1, "lead", 1, 1); sell(1, "cooked_porkchop", 6, 1); sell(1, "cooked_mutton", 6, 1); sell(1, "cooked_chicken", 6, 1);
		buy(2, "rabbit", 2, 1, 16);
		sell(2, "dried_kelp_block", 8, 1);
		sell(3, "cooked_rabbit", 4, 1); sell(3, "rabbit_stew", 1, 1);

		profession(VillagerProfession.FISHERMAN);
		buy(1, "cod", 16, 1, 64); buy(1, "salmon", 16, 1, 64);
		sell(1, "fishing_rod", 1, 1); sell(1, "oak_boat", 1, 1); sell(1, "campfire", 1, 1); sell(1, "cooked_cod", 6, 1);
		buy(2, "pufferfish", 8, 1, 16); buy(2, "tropical_fish", 8, 1, 16);
		sell(2, "kelp", 16, 1); sell(2, "cooked_salmon", 6, 1);
		sell(3, "prismarine_shard", 8, 1); sell(3, "lily_pad", 8, 1, "swamp");
		sell(4, "sea_pickle", 4, 1); sell(4, "nautilus_shell", 1, 4);
		for (String coral : List.of("tube", "brain", "bubble", "fire", "horn")) {
			sell(4, coral + "_coral_block", 4, 1);
		}
		sell(5, "sponge", 1, 4); sell(5, "turtle_egg", 1, 2);

		profession(VillagerProfession.LIBRARIAN);
		sell(1, "paper", 16, 1); sell(1, "book", 1, 1); sell(3, "name_tag", 1, 4); sell(3, "lectern", 1, 2); sell(3, "chiseled_bookshelf", 1, 1);
		book(1, "minecraft:efficiency", 2); book(1, "minecraft:unbreaking", 4); book(1, "minecraft:lure", 2); book(1, "minecraft:feather_falling", 4);
		book(2, "minecraft:silk_touch", 6); book(2, "minecraft:respiration", 4); book(2, "minecraft:aqua_affinity", 4);
		book(2, "minecraft:depth_strider", 4); book(2, "superawesomecraft:step_assist", 4); book(2, "superawesomecraft:magnetism", 4); book(2, "superawesomecraft:grapple", 4);
		book(3, "minecraft:frost_walker", 6); book(3, "minecraft:soul_speed", 4); book(3, "superawesomecraft:harvesting", 4);
		book(3, "superawesomecraft:felling", 6); book(3, "superawesomecraft:excavating", 6); book(3, "superawesomecraft:smelting", 6);
		book(3, "superawesomecraft:reach", 6);
		book(4, "minecraft:swift_sneak", 6); book(4, "minecraft:loyalty", 8); book(4, "minecraft:riptide", 6);
		book(4, "superawesomecraft:beheading", 6);
	}

	private Catalogue() {
	}

	private static void profession(ResourceKey<VillagerProfession> profession) {
		current = profession;
		CATALOGUE.put(profession, new ArrayList<>());
	}

	private static void sell(int level, String item, int count, int emeralds, String... bonusTypes) {
		CATALOGUE.get(current).add(new Entry(level, id(item), count, emeralds, true, 0, Set.of(bonusTypes), null, null));
	}

	private static void buy(int level, String item, int count, int emeralds, int dailyDemand) {
		CATALOGUE.get(current).add(new Entry(level, id(item), count, emeralds, false, dailyDemand, Set.of(), null, null));
		DEMAND.put(id(item), dailyDemand);
	}

	private static void vanilla(int level, String trade) {
		CATALOGUE.get(current).add(new Entry(level, "", 0, 0, true, 0, Set.of(), "minecraft:" + trade, null));
	}

	private static void book(int level, String enchantment, int emeralds) {
		CATALOGUE.get(current).add(new Entry(level, "minecraft:enchanted_book", 1, emeralds, true, 0, Set.of(), null, enchantment));
	}

	private static String id(String item) {
		return item.contains(":") ? item : "minecraft:" + item;
	}

	public static boolean has(Holder<VillagerProfession> profession) {
		return profession.unwrapKey().map(CATALOGUE::containsKey).orElse(false);
	}

	public static Map<ResourceKey<VillagerProfession>, List<Entry>> all() {
		return CATALOGUE;
	}

	public static List<Entry> entries(ResourceKey<VillagerProfession> profession) {
		return CATALOGUE.getOrDefault(profession, List.of());
	}

	/** How many of {@code item} a Village buys at full price each day, or 0 if no Villager buys it. */
	public static int dailyDemand(Item item) {
		return DEMAND.getOrDefault(BuiltInRegistries.ITEM.getKey(item).toString(), 0);
	}

	public static Map<String, Integer> demands() {
		return DEMAND;
	}

	/** Adds {@code villager}'s offers for one level to {@code offers}. */
	public static void addOffers(ServerLevel level, Villager villager, int tradeLevel, List<MerchantOffer> offers) {
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		ResourceKey<VillagerProfession> key = profession.unwrapKey().orElse(null);
		String type = villager.getVillagerData().type().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		for (Entry entry : entries(key)) {
			if (entry.level() != tradeLevel) {
				continue;
			}
			MerchantOffer offer = offer(level, villager, entry, type);
			if (offer != null) {
				offers.add(offer);
			}
		}
	}

	private static @Nullable MerchantOffer offer(ServerLevel level, Villager villager, Entry entry, String type) {
		if (entry.vanillaTrade() != null) {
			return vanillaOffer(level, villager, entry.vanillaTrade());
		}
		if (entry.book() != null) {
			var enchantment = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.get(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(entry.book())));
			if (enchantment.isEmpty()) {
				return null;
			}
			ItemStack book = EnchantmentHelper.createBook(new EnchantmentInstance((Holder<Enchantment>) enchantment.get(), 1));
			return new MerchantOffer(new ItemCost(Items.EMERALD, entry.emeralds()), book, UNLIMITED, 0, 0.0F);
		}
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.item()));
		if (entry.sell()) {
			int count = entry.count();
			if (entry.bonusTypes().contains(type)) {
				// Slight biome variety: a Village of the right biome gets half again as many per Emerald.
				count = Math.min(item.getDefaultMaxStackSize(), count + count / 2);
			}
			return new MerchantOffer(new ItemCost(Items.EMERALD, entry.emeralds()), new ItemStack(item, count), UNLIMITED, 0, 0.0F);
		}
		return new MerchantOffer(new ItemCost(item, entry.count()), new ItemStack(Items.EMERALD, entry.emeralds()), UNLIMITED, 0, 0.0F);
	}

	/**
	 * How many items a sell offer gives before any discount or surcharge: the catalogue's count, with the biome bonus.
	 * -1 if the offer isn't one of {@code villager}'s catalogue sell trades.
	 */
	public static int baseCount(Villager villager, MerchantOffer offer) {
		ResourceKey<VillagerProfession> key = villager.getVillagerData().profession().unwrapKey().orElse(null);
		String type = villager.getVillagerData().type().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		String item = BuiltInRegistries.ITEM.getKey(offer.getResult().getItem()).toString();
		for (Entry entry : entries(key)) {
			if (entry.sell() && entry.vanillaTrade() == null && entry.book() == null && entry.item().equals(item)) {
				int count = entry.count();
				if (entry.bonusTypes().contains(type)) {
					count = Math.min(offer.getResult().getMaxStackSize(), count + count / 2);
				}
				return count;
			}
		}
		return -1;
	}

	/** A vanilla trade (the Cartographer's explorer maps), made the way vanilla makes it. Null if it doesn't apply. */
	private static @Nullable MerchantOffer vanillaOffer(ServerLevel level, Villager villager, String id) {
		var trade = level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE).get(ResourceKey.create(Registries.VILLAGER_TRADE, Identifier.parse(id)));
		if (trade.isEmpty()) {
			return null;
		}
		LootContext context = new LootContext.Builder(new LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, villager.position())
			.withParameter(LootContextParams.THIS_ENTITY, villager)
			.withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
			.create(LootContextParamSets.VILLAGER_TRADE)).create(java.util.Optional.empty());
		return ((VillagerTrade) trade.get().value()).getOffer(context);
	}

	/** Whether {@code type} is a vanilla Villager biome type, for tests. */
	public static boolean isType(String type) {
		return BuiltInRegistries.VILLAGER_TYPE.containsKey(ResourceKey.create(Registries.VILLAGER_TYPE, Identifier.withDefaultNamespace(type)));
	}

	static {
		// Keep VillagerType referenced so the bonus type names stay in sync with vanilla's.
		VillagerType.class.getName();
	}
}
