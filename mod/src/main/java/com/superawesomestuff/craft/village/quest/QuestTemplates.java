package com.superawesomestuff.craft.village.quest;

import com.superawesomestuff.craft.village.quest.QuestTemplate.Category;
import com.superawesomestuff.craft.village.quest.QuestTemplate.Kind;
import com.superawesomestuff.craft.village.quest.QuestTemplate.Place;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.superawesomestuff.craft.village.Prosperity;
import com.superawesomestuff.craft.village.VillageConfig;
import org.jspecify.annotations.Nullable;

/**
 * The first-pass quest list (docs/season-1/villages/README.md#quests). Each level's quests match where players are by
 * then:
 * <ol>
 * <li>passing through: things you could do in your first hours, or while exploring, with what's around a village;</li>
 * <li>settling in: some mining, a small base and farm, a trip to a nearby structure;</li>
 * <li>the Nether: getting ready for it and starting to explore it (level 4 needs these);</li>
 * <li>getting ready for the End: Blaze Rods, Ender Pearls, finding a stronghold (level 5 needs these);</li>
 * <li>after the dragon: the End's outer islands.</li>
 * </ol>
 * Lower quests keep appearing at higher levels, asking for more as the Village grows ({@link QuestTemplate#amountAt}).
 * Gathering quests never ask for ores, and no quest asks for anything a Villager sells. Amounts and pay are a first
 * pass to tune in the playtest.
 */
public final class QuestTemplates {
	/** The built-in list, in the order written below. */
	private static final Map<String, QuestTemplate> DEFAULTS = new LinkedHashMap<>();
	/** The live list: the built-in one with the config's amounts, pay and levels, minus disabled quests. */
	private static volatile Map<String, QuestTemplate> live = DEFAULTS;

	static {
		// Level 1: passing through.
		hand("apples", Category.GATHERING, "minecraft:apple", 6, 3, 1, null, "Bring Apples");
		hand("flint", Category.GATHERING, "minecraft:flint", 8, 3, 1, null, "Bring Flint");
		hand("wool", Category.GATHERING, "#minecraft:wool", 8, 3, 1, null, "Bring wool");
		hand("bones", Category.GATHERING, "minecraft:bone", 8, 3, 1, null, "Bring Bones");
		hand("string", Category.GATHERING, "minecraft:string", 8, 3, 1, null, "Bring String");
		hand("feathers", Category.GATHERING, "minecraft:feather", 8, 3, 1, null, "Bring Feathers");
		hand("rotten_flesh", Category.GATHERING, "minecraft:rotten_flesh", 16, 2, 1, null, "Bring Rotten Flesh");
		hand("torches", Category.CRAFTING, "minecraft:torch", 32, 2, 1, null, "Make Torches");
		hand("bread", Category.CRAFTING, "minecraft:bread", 6, 3, 1, null, "Bake Bread");
		hand("cooked_beef", Category.CRAFTING, "minecraft:cooked_beef", 6, 3, 1, null, "Cook Steak");
		hand("beds", Category.CRAFTING, "#minecraft:beds", 2, 3, 1, null, "Make Beds");
		// Counted anywhere since 0.9.0: lit, guarded Villages hardly ever see mobs up close (playtest, December 2026).
		kill("zombies", "minecraft:zombie", 5, 3, 1, null, Place.ANYWHERE, "Kill Zombies");
		kill("skeletons", "minecraft:skeleton", 4, 3, 1, null, Place.ANYWHERE, "Kill Skeletons");
		kill("spiders", "minecraft:spider", 4, 3, 1, null, Place.ANYWHERE, "Kill Spiders");
		hand("composters", Category.CRAFTING, "minecraft:composter", 2, 3, 1, null, "Make Composters");
		stat("catch_fish", Category.GATHERING, "minecraft:fish_caught", 5, 4, 1, null, "Catch fish");
		tame("tame", 4, 1, "Tame an animal");
		structure("abandoned_camp", "#minecraft:abandoned_camp", 4, 1, null, "Visit an abandoned camp");
		biome("forest", "#minecraft:is_forest", 3, 1, null, "Visit a forest");
		biome("taiga", "#minecraft:is_taiga", 3, 1, null, "Visit a taiga");
		biome("river", "#minecraft:is_river", 3, 1, null, "Visit a river");
		biome("beach", "#minecraft:is_beach", 3, 1, null, "Visit a beach");
		biome("desert", "minecraft:desert", 4, 1, null, "Visit a desert");
		biome("savanna", "#minecraft:is_savanna", 4, 1, null, "Visit a savanna");
		biome("swamp", "minecraft:swamp", 4, 1, null, "Visit a swamp");
		biome("snowy_plains", "minecraft:snowy_plains", 4, 1, null, "Visit the snowy plains");
		breed("cows", "minecraft:cow", 2, 2, 1, "Breed Cows");
		breed("sheep", "minecraft:sheep", 2, 2, 1, "Breed Sheep");
		breed("pigs", "minecraft:pig", 2, 2, 1, "Breed Pigs");
		breed("chickens", "minecraft:chicken", 2, 2, 1, "Breed Chickens");

		// Level 2: settling in.
		hand("wheat", Category.GATHERING, "minecraft:wheat", 32, 4, 2, null, "Bring Wheat");
		hand("carrots", Category.GATHERING, "minecraft:carrot", 32, 4, 2, null, "Bring Carrots");
		hand("sugar_cane", Category.GATHERING, "minecraft:sugar_cane", 24, 4, 2, null, "Bring Sugar Cane");
		hand("cactus", Category.GATHERING, "minecraft:cactus", 16, 3, 2, null, "Bring Cactus");
		hand("clay", Category.GATHERING, "minecraft:clay_ball", 16, 4, 2, null, "Bring Clay");
		hand("leather", Category.GATHERING, "minecraft:leather", 8, 5, 2, null, "Bring Leather");
		hand("gunpowder", Category.GATHERING, "minecraft:gunpowder", 8, 5, 2, null, "Bring Gunpowder");
		hand("honey", Category.GATHERING, "minecraft:honey_bottle", 4, 5, 2, null, "Bring Honey Bottles");
		hand("baked_potatoes", Category.CRAFTING, "minecraft:baked_potato", 16, 4, 2, null, "Bake Potatoes");
		hand("pumpkin_pie", Category.CRAFTING, "minecraft:pumpkin_pie", 6, 5, 2, null, "Bake Pumpkin Pies");
		hand("cookies", Category.CRAFTING, "minecraft:cookie", 16, 4, 2, null, "Bake Cookies");
		hand("cake", Category.CRAFTING, "minecraft:cake", 2, 5, 2, null, "Bake Cakes");
		hand("bookshelves", Category.CRAFTING, "minecraft:bookshelf", 3, 5, 2, null, "Make Bookshelves");
		hand("lanterns", Category.CRAFTING, "minecraft:lantern", 4, 5, 2, null, "Make Lanterns");
		kill("outpost_pillagers", "minecraft:pillager", 10, 10, 2, null, Place.OUTPOST, "Kill Pillagers at %2$s");
		kill("creepers", "minecraft:creeper", 5, 5, 2, null, Place.ANYWHERE, "Kill Creepers");
		kill("witches", "minecraft:witch", 2, 6, 2, null, Place.ANYWHERE, "Kill Witches");
		structure("shipwreck", "#minecraft:shipwreck", 6, 2, null, "Visit a shipwreck");
		structure("ocean_ruin", "#minecraft:ocean_ruin", 6, 2, null, "Visit an ocean ruin");
		structure("ruined_portal", "#minecraft:ruined_portal", 5, 2, null, "Visit a ruined portal");
		structure("mineshaft", "#minecraft:mineshaft", 6, 2, null, "Visit a mineshaft");
		structure("desert_pyramid", "minecraft:desert_pyramid", 8, 2, null, "Visit a desert pyramid");
		structure("jungle_temple", "minecraft:jungle_pyramid", 10, 2, null, "Visit a jungle temple");
		structure("igloo", "minecraft:igloo", 8, 2, null, "Visit an igloo");
		structure("trail_ruins", "minecraft:trail_ruins", 8, 2, null, "Visit trail ruins");
		biome("jungle", "#minecraft:is_jungle", 6, 2, null, "Visit a jungle");
		biome("badlands", "#minecraft:is_badlands", 8, 2, null, "Visit the badlands");
		biome("mushroom_fields", "minecraft:mushroom_fields", 10, 2, null, "Visit a mushroom island");
		breed("horses", "minecraft:horse", 2, 6, 2, "Breed Horses");
		breed("rabbits", "minecraft:rabbit", 3, 5, 2, "Breed Rabbits");
		breed("goats", "minecraft:goat", 2, 5, 2, "Breed Goats");
		kill("night_hunt", QuestTemplate.ANY_MONSTER, 12, 6, 2, null, Place.SURFACE_AT_NIGHT, "Hunt monsters at night");
		kill("squid", "minecraft:squid", 5, 5, 2, null, Place.ANYWHERE, "Kill Squid");
		cure("cure_zombie_villager", 8, 2, "Cure a Zombie Villager");
		stat("ride_horse", Category.ANIMALS, "minecraft:horse_one_cm", 500, 4, 2, null, "Ride a horse");
		hand("pottery_sherds", Category.GATHERING, "#minecraft:decorated_pot_sherds", 2, 6, 2, null, "Bring Pottery Sherds");
		hand("goat_horn", Category.GATHERING, "minecraft:goat_horn", 1, 6, 2, null, "Bring a Goat Horn");
		hand("honeycomb", Category.GATHERING, "minecraft:honeycomb", 6, 5, 2, null, "Bring Honeycomb");
		hand("copper_chests", Category.CRAFTING, "minecraft:copper_chest", 2, 4, 2, null, "Make Copper Chests");

		// Level 3: the Nether (level 4 needs these), and the bigger overworld structures.
		hand("nether_wart", Category.GATHERING, "minecraft:nether_wart", 16, 6, 3, "nether", "Bring Nether Wart");
		hand("shroomlights", Category.GATHERING, "minecraft:shroomlight", 8, 6, 3, "nether", "Bring Shroomlights");
		hand("weeping_vines", Category.GATHERING, "minecraft:weeping_vines", 16, 6, 3, "nether", "Bring Weeping Vines");
		hand("twisting_vines", Category.GATHERING, "minecraft:twisting_vines", 16, 6, 3, "nether", "Bring Twisting Vines");
		hand("magma_cream", Category.GATHERING, "minecraft:magma_cream", 6, 7, 3, "nether", "Bring Magma Cream");
		hand("ghast_tears", Category.GATHERING, "minecraft:ghast_tear", 3, 8, 3, "nether", "Bring Ghast Tears");
		hand("brewed_potions", Category.CRAFTING, "potion:brewed", 4, 10, 3, "nether", "Brew potions");
		kill("ghasts", "minecraft:ghast", 3, 10, 3, "nether", Place.ANYWHERE, "Kill Ghasts");
		kill("wither_skeletons", "minecraft:wither_skeleton", 5, 12, 3, "nether", Place.ANYWHERE, "Kill Wither Skeletons");
		structure("fortress", "minecraft:fortress", 12, 3, "nether", "Visit a Nether fortress");
		structure("bastion", "minecraft:bastion_remnant", 15, 3, "nether", "Visit a bastion remnant");
		biome("crimson_forest", "minecraft:crimson_forest", 8, 3, "nether", "Visit a crimson forest");
		biome("warped_forest", "minecraft:warped_forest", 8, 3, "nether", "Visit a warped forest");
		biome("soul_sand_valley", "minecraft:soul_sand_valley", 8, 3, "nether", "Visit a soul sand valley");
		biome("basalt_deltas", "minecraft:basalt_deltas", 8, 3, "nether", "Visit the basalt deltas");
		kill("outpost_pillagers_big", "minecraft:pillager", 20, 16, 3, null, Place.OUTPOST, "Kill Pillagers at %2$s");
		structure("mansion", "minecraft:mansion", 20, 3, null, "Visit a woodland mansion");
		structure("monument", "minecraft:monument", 15, 3, null, "Visit an ocean monument");
		structure("trial_chambers", "minecraft:trial_chambers", 12, 3, null, "Visit trial chambers");
		hand("trial_keys", Category.GATHERING, "minecraft:trial_key", 3, 8, 3, null, "Bring Trial Keys");
		hand("breeze_rods", Category.GATHERING, "minecraft:breeze_rod", 4, 8, 3, null, "Bring Breeze Rods");
		hand("echo_shards", Category.GATHERING, "minecraft:echo_shard", 2, 10, 3, null, "Bring Echo Shards");
		hand("turtle_scutes", Category.GATHERING, "minecraft:turtle_scute", 2, 6, 3, null, "Bring Turtle Scutes");
		hand("heart_of_the_sea", Category.GATHERING, "minecraft:heart_of_the_sea", 1, 10, 3, null, "Bring a Heart of the Sea");
		hand("soul_lanterns", Category.CRAFTING, "minecraft:soul_lantern", 4, 6, 3, "nether", "Make Soul Lanterns");
		hand("gilded_blackstone", Category.GATHERING, "minecraft:gilded_blackstone", 2, 8, 3, "nether", "Bring Gilded Blackstone");
		kill("hoglins", "minecraft:hoglin", 5, 8, 3, "nether", Place.ANYWHERE, "Kill Hoglins");
		kill("magma_cubes", "minecraft:magma_cube", 5, 8, 3, "nether", Place.ANYWHERE, "Kill Magma Cubes");
		stat("ride_strider", Category.ANIMALS, "minecraft:strider_one_cm", 100, 6, 3, "nether", "Ride a Strider");
		structure("nether_fossil", "minecraft:nether_fossil", 6, 3, "nether", "Visit a Nether fossil");

		// Level 4: getting ready for the End (level 5 needs these).
		kill("blazes", "minecraft:blaze", 8, 10, 4, "end", Place.ANYWHERE, "Kill Blazes");
		hand("blaze_powder", Category.CRAFTING, "minecraft:blaze_powder", 12, 8, 4, "end", "Make Blaze Powder");
		hand("ender_pearls", Category.GATHERING, "minecraft:ender_pearl", 12, 10, 4, "end", "Bring Ender Pearls");
		hand("eyes_of_ender", Category.CRAFTING, "minecraft:ender_eye", 12, 15, 4, "end", "Make Eyes of Ender");
		kill("endermen", "minecraft:enderman", 10, 10, 4, "end", Place.ANYWHERE, "Kill Endermen");
		structure("stronghold", "minecraft:stronghold", 15, 4, "end", "Find a stronghold");

		// Level 5: after the dragon, the End's outer islands.
		hand("chorus_fruit", Category.GATHERING, "minecraft:chorus_fruit", 32, 8, 5, null, "Bring Chorus Fruit");
		hand("chorus_flowers", Category.GATHERING, "minecraft:chorus_flower", 6, 10, 5, null, "Bring Chorus Flowers");
		hand("popped_chorus_fruit", Category.CRAFTING, "minecraft:popped_chorus_fruit", 16, 8, 5, null, "Make Popped Chorus Fruit");
		kill("shulkers", "minecraft:shulker", 6, 12, 5, null, Place.ANYWHERE, "Kill Shulkers");
		hand("shulker_shells", Category.GATHERING, "minecraft:shulker_shell", 4, 12, 5, null, "Bring Shulker Shells");
		hand("dragon_breath", Category.GATHERING, "minecraft:dragon_breath", 3, 12, 5, null, "Bring Dragon's Breath");
		structure("end_city", "minecraft:end_city", 20, 5, null, "Visit an End city");
		biome("end_highlands", "minecraft:end_highlands", 12, 5, null, "Visit the End's outer islands");
	}

	private QuestTemplates() {
	}

	private static void add(QuestTemplate template) {
		DEFAULTS.put(template.id(), template);
	}

	private static void hand(String id, Category category, String item, int amount, int emeralds, int level, @Nullable String dimension, String title) {
		add(new QuestTemplate(id, category, Kind.HAND_IN, item, amount, emeralds, level, dimension, Place.ANYWHERE, title));
	}

	private static void kill(String id, String entity, int amount, int emeralds, int level, @Nullable String dimension, Place place, String title) {
		add(new QuestTemplate(id, Category.COMBAT, Kind.KILL, entity, amount, emeralds, level, dimension, place, title));
	}

	private static void breed(String id, String entity, int amount, int emeralds, int level, String title) {
		add(new QuestTemplate(id, Category.ANIMALS, Kind.BREED, entity, amount, emeralds, level, null, Place.ANYWHERE, title));
	}

	private static void stat(String id, Category category, String stat, int amount, int emeralds, int level, @Nullable String dimension, String title) {
		add(new QuestTemplate(id, category, Kind.STAT, stat, amount, emeralds, level, dimension, Place.ANYWHERE, title));
	}

	private static void tame(String id, int emeralds, int level, String title) {
		add(new QuestTemplate(id, Category.ANIMALS, Kind.TAME, "any", 1, emeralds, level, null, Place.ANYWHERE, title));
	}

	private static void cure(String id, int emeralds, int level, String title) {
		add(new QuestTemplate(id, Category.COMBAT, Kind.CURE, "zombie_villager", 1, emeralds, level, null, Place.ANYWHERE, title));
	}

	private static void structure(String id, String structure, int emeralds, int level, @Nullable String dimension, String title) {
		add(new QuestTemplate(id, Category.EXPLORATION, Kind.VISIT_STRUCTURE, structure, 1, emeralds, level, dimension, Place.ANYWHERE, title));
	}

	private static void biome(String id, String biome, int emeralds, int level, @Nullable String dimension, String title) {
		add(new QuestTemplate(id, Category.EXPLORATION, Kind.VISIT_BIOME, biome, 1, emeralds, level, dimension, Place.ANYWHERE, title));
	}

	/** The built-in quests, ignoring the config. */
	public static List<QuestTemplate> defaults() {
		return List.copyOf(DEFAULTS.values());
	}

	/**
	 * Rebuilds the live list from the config (docs: {@code villages.json}, {@code quests.templates}). Quests the config
	 * doesn't mention keep their built-in numbers; visits always ask for one visit; nonsense values are ignored.
	 */
	public static void applyOverrides(Map<String, VillageConfig.QuestOverride> overrides) {
		Map<String, QuestTemplate> next = new LinkedHashMap<>();
		for (QuestTemplate template : DEFAULTS.values()) {
			VillageConfig.QuestOverride override = overrides.get(template.id());
			if (override == null) {
				next.put(template.id(), template);
				continue;
			}
			if (!override.enabled) {
				continue;
			}
			int amount = template.amount() <= 1 || override.amount < 1 ? template.amount() : override.amount;
			int emeralds = override.emeralds < 0 ? template.emeralds() : override.emeralds;
			int minLevel = override.minLevel < 1 || override.minLevel > Prosperity.MAX_LEVEL ? template.minLevel() : override.minLevel;
			next.put(template.id(), new QuestTemplate(template.id(), template.category(), template.kind(), template.target(), amount, emeralds,
				minLevel, template.dimension(), template.place(), template.title()));
		}
		live = next;
		QuestBoard.refreshCountedStats();
	}

	public static @Nullable QuestTemplate get(String id) {
		return live.get(id);
	}

	public static List<QuestTemplate> all() {
		return Collections.unmodifiableList(new ArrayList<>(live.values()));
	}

	/** The quests a Village at {@code level} can be offered. */
	public static List<QuestTemplate> unlocked(int level) {
		List<QuestTemplate> list = new ArrayList<>();
		for (QuestTemplate template : live.values()) {
			if (template.minLevel() <= level) {
				list.add(template);
			}
		}
		return list;
	}
}
