package com.superawesomestuff.craft.village.quest;

import com.superawesomestuff.craft.village.quest.QuestTemplate.Category;
import com.superawesomestuff.craft.village.quest.QuestTemplate.Kind;
import com.superawesomestuff.craft.village.quest.QuestTemplate.Place;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The first-pass quest list (docs/season-1/villages/README.md#quests). Quests unlock with Prosperity: overworld basics at
 * level 1, structures and outposts at 2, the Nether at 3 (level 4 needs Nether quests), getting to the End at 4 (level 5
 * needs End quests) and the End itself at 5. Gathering quests never ask for ores. Amounts and pay are a first pass to
 * tune in the playtest.
 */
public final class QuestTemplates {
	private static final Map<String, QuestTemplate> ALL = new LinkedHashMap<>();

	static {
		// Level 1: overworld basics.
		hand("apples", Category.GATHERING, "minecraft:apple", 16, 6, 1, null, "Bring %1$s Apples");
		hand("flint", Category.GATHERING, "minecraft:flint", 16, 4, 1, null, "Bring %1$s Flint");
		hand("wheat", Category.GATHERING, "minecraft:wheat", 32, 4, 1, null, "Bring %1$s Wheat");
		hand("wool", Category.GATHERING, "#minecraft:wool", 16, 5, 1, null, "Bring %1$s wool");
		hand("bones", Category.GATHERING, "minecraft:bone", 16, 5, 1, null, "Bring %1$s Bones");
		hand("string", Category.GATHERING, "minecraft:string", 16, 5, 1, null, "Bring %1$s String");
		hand("carrots", Category.GATHERING, "minecraft:carrot", 32, 4, 1, null, "Bring %1$s Carrots");
		hand("bread", Category.CRAFTING, "minecraft:bread", 16, 5, 1, null, "Bake %1$s Bread");
		hand("cooked_beef", Category.CRAFTING, "minecraft:cooked_beef", 16, 6, 1, null, "Cook %1$s Steak");
		hand("baked_potatoes", Category.CRAFTING, "minecraft:baked_potato", 32, 5, 1, null, "Bake %1$s Potatoes");
		hand("lanterns", Category.CRAFTING, "minecraft:lantern", 4, 5, 1, null, "Make %1$s Lanterns");
		hand("torches", Category.CRAFTING, "minecraft:torch", 64, 3, 1, null, "Make %1$s Torches");
		kill("zombies", "minecraft:zombie", 10, 6, 1, null, Place.VILLAGE, "Kill %1$s Zombies near the Village");
		kill("skeletons", "minecraft:skeleton", 8, 6, 1, null, Place.VILLAGE, "Kill %1$s Skeletons near the Village");
		kill("spiders", "minecraft:spider", 6, 5, 1, null, Place.VILLAGE, "Kill %1$s Spiders near the Village");
		biome("desert", "minecraft:desert", 5, 1, null, "Visit a desert");
		biome("badlands", "#minecraft:is_badlands", 10, 1, null, "Visit the badlands");
		biome("jungle", "#minecraft:is_jungle", 8, 1, null, "Visit a jungle");
		biome("swamp", "minecraft:swamp", 5, 1, null, "Visit a swamp");
		biome("savanna", "#minecraft:is_savanna", 5, 1, null, "Visit a savanna");
		biome("snowy_plains", "minecraft:snowy_plains", 5, 1, null, "Visit the snowy plains");
		biome("mushroom_fields", "minecraft:mushroom_fields", 12, 1, null, "Visit a mushroom island");
		breed("cows", "minecraft:cow", 5, 5, 1, "Breed %1$s Cows");
		breed("sheep", "minecraft:sheep", 5, 5, 1, "Breed %1$s Sheep");
		breed("pigs", "minecraft:pig", 4, 4, 1, "Breed %1$s Pigs");
		breed("chickens", "minecraft:chicken", 4, 3, 1, "Breed %1$s Chickens");

		// Level 2: structures, outposts and iron-age crafting.
		hand("clay", Category.GATHERING, "minecraft:clay_ball", 32, 5, 2, null, "Bring %1$s Clay");
		hand("cactus", Category.GATHERING, "minecraft:cactus", 32, 4, 2, null, "Bring %1$s Cactus");
		hand("leather", Category.GATHERING, "minecraft:leather", 16, 6, 2, null, "Bring %1$s Leather");
		hand("sugar_cane", Category.GATHERING, "minecraft:sugar_cane", 32, 4, 2, null, "Bring %1$s Sugar Cane");
		hand("gunpowder", Category.GATHERING, "minecraft:gunpowder", 16, 7, 2, null, "Bring %1$s Gunpowder");
		hand("honey", Category.GATHERING, "minecraft:honey_bottle", 8, 7, 2, null, "Bring %1$s Honey Bottles");
		hand("pumpkin_pie", Category.CRAFTING, "minecraft:pumpkin_pie", 8, 6, 2, null, "Bake %1$s Pumpkin Pies");
		hand("cookies", Category.CRAFTING, "minecraft:cookie", 32, 5, 2, null, "Bake %1$s Cookies");
		hand("cake", Category.CRAFTING, "minecraft:cake", 3, 7, 2, null, "Bake %1$s Cakes");
		hand("bookshelves", Category.CRAFTING, "minecraft:bookshelf", 6, 8, 2, null, "Make %1$s Bookshelves");
		kill("outpost_pillagers", "minecraft:pillager", 15, 12, 2, null, Place.OUTPOST, "Kill %1$s Pillagers near the outpost at %2$s");
		kill("witches", "minecraft:witch", 3, 8, 2, null, Place.ANYWHERE, "Kill %1$s Witches");
		structure("shipwreck", "#minecraft:shipwreck", 8, 2, null, "Visit a shipwreck");
		structure("ocean_ruin", "#minecraft:ocean_ruin", 8, 2, null, "Visit an ocean ruin");
		structure("ruined_portal", "#minecraft:ruined_portal", 6, 2, null, "Visit a ruined portal");
		structure("mineshaft", "#minecraft:mineshaft", 8, 2, null, "Visit a mineshaft");
		structure("desert_pyramid", "minecraft:desert_pyramid", 10, 2, null, "Visit a desert pyramid");
		structure("jungle_temple", "minecraft:jungle_pyramid", 12, 2, null, "Visit a jungle temple");
		structure("igloo", "minecraft:igloo", 8, 2, null, "Visit an igloo");
		structure("trail_ruins", "minecraft:trail_ruins", 10, 2, null, "Visit trail ruins");
		breed("horses", "minecraft:horse", 3, 8, 2, "Breed %1$s Horses");
		breed("rabbits", "minecraft:rabbit", 4, 5, 2, "Breed %1$s Rabbits");
		breed("goats", "minecraft:goat", 3, 6, 2, "Breed %1$s Goats");

		// Level 3: the Nether (level 4 needs these), and the bigger overworld structures.
		hand("brewed_potions", Category.CRAFTING, "potion:brewed", 4, 10, 3, "nether", "Brew %1$s potions");
		hand("ghast_tears", Category.GATHERING, "minecraft:ghast_tear", 4, 8, 3, "nether", "Bring %1$s Ghast Tears");
		hand("shroomlights", Category.GATHERING, "minecraft:shroomlight", 16, 6, 3, "nether", "Bring %1$s Shroomlights");
		hand("nether_wart", Category.GATHERING, "minecraft:nether_wart", 16, 6, 3, "nether", "Bring %1$s Nether Wart");
		hand("weeping_vines", Category.GATHERING, "minecraft:weeping_vines", 16, 6, 3, "nether", "Bring %1$s Weeping Vines");
		hand("twisting_vines", Category.GATHERING, "minecraft:twisting_vines", 16, 6, 3, "nether", "Bring %1$s Twisting Vines");
		hand("magma_cream", Category.GATHERING, "minecraft:magma_cream", 8, 8, 3, "nether", "Bring %1$s Magma Cream");
		kill("blazes", "minecraft:blaze", 10, 12, 3, "nether", Place.ANYWHERE, "Kill %1$s Blazes");
		kill("ghasts", "minecraft:ghast", 4, 12, 3, "nether", Place.ANYWHERE, "Kill %1$s Ghasts");
		kill("wither_skeletons", "minecraft:wither_skeleton", 8, 14, 3, "nether", Place.ANYWHERE, "Kill %1$s Wither Skeletons");
		structure("fortress", "minecraft:fortress", 12, 3, "nether", "Visit a Nether fortress");
		structure("bastion", "minecraft:bastion_remnant", 15, 3, "nether", "Visit a bastion remnant");
		biome("soul_sand_valley", "minecraft:soul_sand_valley", 8, 3, "nether", "Visit a soul sand valley");
		biome("basalt_deltas", "minecraft:basalt_deltas", 8, 3, "nether", "Visit the basalt deltas");
		biome("warped_forest", "minecraft:warped_forest", 8, 3, "nether", "Visit a warped forest");
		kill("outpost_pillagers_big", "minecraft:pillager", 25, 18, 3, null, Place.OUTPOST, "Kill %1$s Pillagers near the outpost at %2$s");
		structure("mansion", "minecraft:mansion", 20, 3, null, "Visit a woodland mansion");
		structure("monument", "minecraft:monument", 15, 3, null, "Visit an ocean monument");
		structure("trial_chambers", "minecraft:trial_chambers", 12, 3, null, "Visit trial chambers");

		// Level 4: getting to the End (level 5 needs these).
		hand("ender_pearls", Category.GATHERING, "minecraft:ender_pearl", 16, 10, 4, "end", "Bring %1$s Ender Pearls");
		hand("blaze_powder", Category.CRAFTING, "minecraft:blaze_powder", 16, 8, 4, "end", "Make %1$s Blaze Powder");
		hand("eyes_of_ender", Category.CRAFTING, "minecraft:ender_eye", 12, 15, 4, "end", "Make %1$s Eyes of Ender");
		kill("endermen", "minecraft:enderman", 15, 12, 4, "end", Place.ANYWHERE, "Kill %1$s Endermen");
		structure("stronghold", "minecraft:stronghold", 15, 4, "end", "Find a stronghold");

		// Level 5: the End itself.
		hand("chorus_fruit", Category.GATHERING, "minecraft:chorus_fruit", 64, 10, 5, null, "Bring %1$s Chorus Fruit");
		hand("chorus_flowers", Category.GATHERING, "minecraft:chorus_flower", 8, 10, 5, null, "Bring %1$s Chorus Flowers");
		kill("shulkers", "minecraft:shulker", 10, 15, 5, null, Place.ANYWHERE, "Kill %1$s Shulkers");
		structure("end_city", "minecraft:end_city", 20, 5, null, "Visit an End city");
	}

	private QuestTemplates() {
	}

	private static void add(QuestTemplate template) {
		ALL.put(template.id(), template);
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

	private static void structure(String id, String structure, int emeralds, int level, @Nullable String dimension, String title) {
		add(new QuestTemplate(id, Category.EXPLORATION, Kind.VISIT_STRUCTURE, structure, 1, emeralds, level, dimension, Place.ANYWHERE, title));
	}

	private static void biome(String id, String biome, int emeralds, int level, @Nullable String dimension, String title) {
		add(new QuestTemplate(id, Category.EXPLORATION, Kind.VISIT_BIOME, biome, 1, emeralds, level, dimension, Place.ANYWHERE, title));
	}

	public static @Nullable QuestTemplate get(String id) {
		return ALL.get(id);
	}

	public static List<QuestTemplate> all() {
		return Collections.unmodifiableList(new ArrayList<>(ALL.values()));
	}

	/** The quests a Village at {@code level} can be offered. */
	public static List<QuestTemplate> unlocked(int level) {
		List<QuestTemplate> list = new ArrayList<>();
		for (QuestTemplate template : ALL.values()) {
			if (template.minLevel() <= level) {
				list.add(template);
			}
		}
		return list;
	}
}
