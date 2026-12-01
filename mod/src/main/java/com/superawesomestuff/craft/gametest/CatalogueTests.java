package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.village.Engineers;
import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageData;
import com.superawesomestuff.craft.village.VillageTrades;
import com.superawesomestuff.craft.village.quest.QuestTemplate;
import com.superawesomestuff.craft.village.quest.QuestTemplates;
import com.superawesomestuff.craft.village.trade.Catalogue;
import com.superawesomestuff.craft.village.trade.Market;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;

/**
 * Run with {@code ./gradlew runGametest}. Covers docs/season-1/villages/README.md#trades: the fixed catalogues and the
 * rules they keep, the Engineer, Villagers getting catalogue offers, and buy trades' daily demand.
 */
public class CatalogueTests {
	private static final Set<String> NEVER_SOLD = Set.of("blaze_rod", "wither_skeleton_skull", "shulker_shell", "ancient_debris", "elytra",
		"dragon_breath", "dragon_egg", "chorus_fruit", "chorus_flower", "diamond", "emerald", "iron_ingot", "gold_ingot", "copper_ingot",
		"netherite_ingot", "netherite_scrap", "nether_star", "totem_of_undying", "heavy_core", "trial_key", "ominous_trial_key");
	/** Farmed and hunted goods: the only things Villagers buy. */
	private static final Set<String> BUYABLE = Set.of("wheat", "carrot", "potato", "beetroot", "pumpkin", "melon_slice", "nether_wart",
		"chorus_fruit", "beef", "porkchop", "mutton", "chicken", "rabbit", "cod", "salmon", "pufferfish", "tropical_fish", "white_wool",
		"rotten_flesh", "bone", "string", "spider_eye", "gunpowder");

	private static String path(String id) {
		return Identifier.parse(id).getPath();
	}

	@GameTest
	public void catalogueKeepsItsRules(GameTestHelper helper) {
		var level = helper.getLevel();
		Set<String> sold = new HashSet<>();
		Set<String> bought = new HashSet<>();
		for (var profession : Catalogue.all().entrySet()) {
			String name = profession.getKey().identifier().getPath();
			List<Catalogue.Entry> entries = profession.getValue();
			helper.assertTrue(entries.size() <= 25, name + " has at most 25 trades (" + entries.size() + ")");
			for (Catalogue.Entry entry : entries) {
				helper.assertTrue(entry.level() >= 1 && entry.level() <= 5, name + ": level 1 to 5");
				for (String type : entry.bonusTypes()) {
					helper.assertTrue(Catalogue.isType(type), name + ": biome type exists: " + type);
				}
				if (entry.vanillaTrade() != null) {
					helper.assertTrue(level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE)
						.get(ResourceKey.create(Registries.VILLAGER_TRADE, Identifier.parse(entry.vanillaTrade()))).isPresent(), "vanilla trade exists: " + entry.vanillaTrade());
					continue;
				}
				if (entry.book() != null) {
					helper.assertTrue(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
						.get(ResourceKey.create(Registries.ENCHANTMENT, Identifier.parse(entry.book()))).isPresent(), "enchantment exists: " + entry.book());
					continue;
				}
				var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.item()));
				helper.assertFalse(item == Items.AIR, name + ": item exists: " + entry.item());
				String path = path(entry.item());
				helper.assertFalse(path.contains("_ore") || path.startsWith("raw_") || path.startsWith("netherite"), "no ores or Netherite: " + path);
				if (entry.sell()) {
					helper.assertFalse(NEVER_SOLD.contains(path), "never sold: " + path);
					helper.assertTrue(entry.emeralds() >= 1 && entry.emeralds() <= 64 && entry.count() >= 1, "a sane price: " + path);
					sold.add(entry.item());
				} else {
					helper.assertTrue(BUYABLE.contains(path), "Villagers only buy farmed and hunted goods: " + path);
					helper.assertTrue(entry.dailyDemand() > 0, "a daily demand: " + path);
					bought.add(entry.item());
				}
				if (path.startsWith("diamond_")) {
					helper.assertValueEqual(entry.level(), 4, "diamond gear from level 4: " + path);
				}
				if (Set.of("netherrack", "nether_bricks", "basalt", "blackstone", "soul_sand", "quartz", "glowstone", "crimson_stem", "warped_stem").contains(path)) {
					helper.assertValueEqual(entry.level(), 4, "Nether blocks at level 4: " + path);
				}
				if (Set.of("end_stone", "end_stone_bricks", "purpur_block").contains(path)) {
					helper.assertValueEqual(entry.level(), 5, "End blocks at level 5: " + path);
				}
			}
		}
		for (String item : bought) {
			helper.assertFalse(sold.contains(item), "nothing is both bought and sold: " + item);
		}
		// Quests never ask for anything a Villager sells, so quests (and their standing) can't be bought.
		for (QuestTemplate template : QuestTemplates.all()) {
			if (template.kind() != QuestTemplate.Kind.HAND_IN || template.target().startsWith("potion:")) {
				continue;
			}
			for (String item : sold) {
				ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)));
				helper.assertFalse(template.matchesItem(stack), "quest " + template.id() + " asks for " + item + ", which a Villager sells");
			}
		}
		helper.assertTrue(Catalogue.has(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.LIBRARIAN)), "Librarians have a catalogue");
		helper.succeed();
	}

	@GameTest
	public void villagersGetFixedCatalogueOffers(GameTestHelper helper) {
		var level = helper.getLevel();

		// The Engineer's job block is the Crafter.
		helper.assertTrue(BuiltInRegistries.VILLAGER_PROFESSION.containsKey(Engineers.KEY), "the Engineer exists");
		helper.assertTrue(PoiTypes.forState(Blocks.CRAFTER.defaultBlockState()).map(p -> p.is(Engineers.POI)).orElse(false), "the Crafter is his job site");

		// Two Toolsmiths offer exactly the same level 1 trades: the catalogue's.
		Villager a = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
		Villager b = helper.spawn(EntityTypes.VILLAGER, new BlockPos(2, 1, 1));
		for (Villager v : List.of(a, b)) {
			v.setNoAi(true);
			v.setVillagerData(v.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.TOOLSMITH));
		}
		long levelOne = Catalogue.entries(VillagerProfession.TOOLSMITH).stream().filter(e -> e.level() == 1).count();
		helper.assertValueEqual((long) a.getOffers().size(), levelOne, "a new Toolsmith offers the catalogue's level 1 trades");
		for (int i = 0; i < a.getOffers().size(); i++) {
			helper.assertTrue(ItemStack.isSameItemSameComponents(a.getOffers().get(i).getResult(), b.getOffers().get(i).getResult()), "the same trades");
			helper.assertValueEqual(a.getOffers().get(i).getBaseCostA().getCount(), b.getOffers().get(i).getBaseCostA().getCount(), "at the same price");
		}

		// Level 4 adds unenchanted diamond gear.
		List<MerchantOffer> upTo4 = new ArrayList<>();
		for (int tradeLevel = 1; tradeLevel <= 4; tradeLevel++) {
			Catalogue.addOffers(level, a, tradeLevel, upTo4);
		}
		helper.assertTrue(upTo4.stream().anyMatch(o -> o.getResult().is(Items.DIAMOND_PICKAXE)), "a diamond pickaxe at level 4");
		helper.assertTrue(upTo4.stream().noneMatch(o -> o.getResult().isEnchanted()), "nothing enchanted");

		// Villagers with offers from before the catalogue rebuild them.
		a.setAttached(VillageTrades.CATALOGUE_VERSION, 0);
		a.getOffers().clear();
		a.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.STONE_AXE), 12, 0, 0.2F));
		VillageTrades.sync(level, a);
		helper.assertValueEqual((long) a.getOffers().size(), levelOne, "an old Villager's offers become the catalogue's");
		helper.assertTrue(a.getOffers().stream().noneMatch(o -> o.getResult().is(Items.STONE_AXE)), "the old trade is gone");

		// Librarians sell Convenience books only.
		Villager librarian = helper.spawn(EntityTypes.VILLAGER, new BlockPos(3, 1, 1));
		librarian.setNoAi(true);
		librarian.setVillagerData(librarian.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.LIBRARIAN));
		helper.assertTrue(librarian.getOffers().stream().anyMatch(o -> o.getResult().is(Items.ENCHANTED_BOOK)), "Librarians sell books");

		a.discard();
		b.discard();
		librarian.discard();
		helper.succeed();
	}

	@GameTest
	public void buyTradesHaveADailyDemand(GameTestHelper helper) {
		var level = helper.getLevel();
		Village village = new Village(UUID.randomUUID(), "Marketby", GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(1, 1, 1))), 1, 0);
		VillageData.get(level.getServer()).add(village);
		var player = helper.makeMockServerPlayerInLevel();
		MerchantOffer wheat = new MerchantOffer(new ItemCost(Items.WHEAT, 16), new ItemStack(Items.EMERALD, 1), 100000, 0, 0.0F);
		helper.assertTrue(Market.isBuy(wheat), "selling wheat is a buy trade");
		helper.assertValueEqual(Catalogue.dailyDemand(Items.WHEAT), 64, "the Village wants 64 wheat a day");
		helper.assertValueEqual(Market.surcharge(village, wheat), 0, "full price at first");
		for (int i = 0; i < 3; i++) {
			Market.recordSale(level.getServer(), village, wheat, player);
		}
		helper.assertValueEqual(Market.left(village, Items.WHEAT), 16, "16 more wanted today");
		helper.assertValueEqual(Market.surcharge(village, wheat), 0, "still full price");
		Market.recordSale(level.getServer(), village, wheat, player);
		helper.assertValueEqual(Market.left(village, Items.WHEAT), 0, "demand met");
		helper.assertValueEqual(Market.surcharge(village, wheat), 48, "now a full stack for the same Emerald");
		MerchantOffer carrots = new MerchantOffer(new ItemCost(Items.CARROT, 16), new ItemStack(Items.EMERALD, 1), 100000, 0, 0.0F);
		helper.assertValueEqual(Market.surcharge(village, carrots), 0, "other items still pay full price");
		MerchantOffer pickaxe = new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.IRON_PICKAXE), 100000, 0, 0.0F);
		helper.assertValueEqual(Market.surcharge(village, pickaxe), 0, "what Villagers sell isn't affected");

		// A new day: demand resets.
		village.market = new Market.Sales(village.market.day() - 1, village.market.sold());
		helper.assertValueEqual(Market.left(village, Items.WHEAT), 64, "yesterday's sales don't count");
		VillageData.get(level.getServer()).remove(village.id);

		// A Market day is one Minecraft day of play: 24,000 ticks.
		var ticks = Market.ticks;
		try {
			Market.ticks = () -> 24_000L * 7 + 23_990L;
			helper.assertValueEqual(Market.today(), 7L, "day 7");
			helper.assertValueEqual(Market.secondsToNextDay(), 1L, "half a second (rounded up) to go");
			Market.ticks = () -> 24_000L * 8;
			helper.assertValueEqual(Market.today(), 8L, "the next day 20 minutes after the last");
			helper.assertValueEqual(Market.secondsToNextDay(), 1200L, "20 minutes to go");
		} finally {
			Market.ticks = ticks;
		}
		helper.succeed();
	}
}
