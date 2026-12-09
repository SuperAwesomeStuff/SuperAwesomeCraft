package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.village.LevelUps;
import com.superawesomestuff.craft.village.Prosperity;
import com.superawesomestuff.craft.village.Standing;
import com.superawesomestuff.craft.village.VillageConfig;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import com.superawesomestuff.craft.village.quest.QuestTemplates;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.village.Engineers;
import com.superawesomestuff.craft.village.build.Builders;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Run with {@code ./gradlew runGametest}. Covers {@code config/superawesomecraft/villages.json}: the defaults match the
 * design, a partial or older file keeps the defaults for what it leaves out, nonsense is refused, and edits reach the
 * game.
 */
public class VillageConfigTests {
	@GameTest
	public void defaultsRoundTripAndPartialFilesKeepTheRest(GameTestHelper helper) {
		VillageConfig.Settings defaults = VillageConfig.defaults();
		helper.assertTrue(defaults.builder.enabled, "the Builder is on by default again, with blueprints");
		helper.assertValueEqual(defaults.quests.templates.size(), QuestTemplates.defaults().size(), "every quest is listed");
		VillageConfig.Settings back = VillageConfig.fromJson(VillageConfig.toJson(defaults));
		helper.assertValueEqual(VillageConfig.toJson(back), VillageConfig.toJson(defaults), "the defaults survive a round trip");
		helper.assertTrue(VillageConfig.toJson(defaults).contains("\"reroll_fee\": 2"), "keys are snake_case, like enchanting.json");

		// A file with just one setting keeps every default for the rest.
		VillageConfig.Settings partial = VillageConfig.fromJson("{\"builder\": {\"enabled\": true}}");
		helper.assertTrue(partial.builder.enabled, "the setting given");
		helper.assertValueEqual(partial.builder.workRange, 6, "the rest of its section");
		helper.assertValueEqual(partial.quests.rerollFee, 2, "other sections");
		helper.assertValueEqual(partial.prosperity.levels.size(), 4, "the level table");
		helper.assertValueEqual(partial.quests.templates.size(), QuestTemplates.defaults().size(), "and every quest");

		helper.assertValueEqual(defaults.prosperity.levels.get(2).quests, 25, "level 4 needs 25 quests");
		helper.assertValueEqual(defaults.prosperity.levels.get(3).quests, 35, "level 5 needs 35 quests");
		helper.assertValueEqual(defaults.prosperity.levels.get(3).dimensionQuests, 6, "6 of them End quests");
		helper.assertValueEqual(defaults.trades.marketDayMinutes, 25, "the Market's day is a Minecraft day, with the longer daytime");

		// Nonsense is refused, so a typo keeps the previous settings instead of breaking Villages.
		for (String broken : new String[] {
			"{\"prosperity\": {\"levels\": []}}",
			"{\"quests\": {\"offers\": 0}}",
			"{\"standing\": {\"bands\": {\"friend\": {\"from\": 0, \"percent_off\": 5}}}}",
			"{\"standing\": {\"bands\": {\"legend\": {\"from\": 100, \"percent_off\": 50}}}}",
			"{\"builder\": {\"seconds_per_block\": 0}}",
			"{\"quests\": {\"max_per_category\": 0}}",
			"{\"trades\": {\"market_day_minutes\": 0}}"}) {
			boolean refused = false;
			try {
				VillageConfig.fromJson(broken);
			} catch (RuntimeException e) {
				refused = true;
			}
			helper.assertTrue(refused, "refused: " + broken);
		}
		helper.succeed();
	}

	/** A file written by 0.2.14 had no version and the old level numbers; they move to the new defaults, edits stay. */
	@GameTest
	public void olderFilesPickUpTheNewDefaults(GameTestHelper helper) {
		VillageConfig.Settings old = VillageConfig.defaults();
		old.prosperity.levels.get(2).quests = 30;
		old.prosperity.levels.get(3).quests = 50;
		old.prosperity.levels.get(3).dimensionQuests = 8;
		old.prosperity.levels.get(1).quests = 12;
		old.builder.enabled = false;
		old.builder.workRange = 48;
		old.standing.bands.remove("champion");
		old.standing.bands.remove("legend");
		old.trades.marketDayMinutes = 20;
		String json = VillageConfig.toJson(old).replaceFirst("\"version\": [0-9]+,", "");
		helper.assertFalse(json.contains("\"version\""), "an old file has no version");
		VillageConfig.Settings read = VillageConfig.fromJson(json);
		helper.assertValueEqual(read.version, 1, "read as version 1");
		helper.assertTrue(VillageConfig.migrate(read), "it's brought up to date");
		helper.assertValueEqual(read.prosperity.levels.get(2).quests, 25, "level 4's old default moves");
		helper.assertValueEqual(read.prosperity.levels.get(3).quests, 35, "level 5's too");
		helper.assertValueEqual(read.prosperity.levels.get(3).dimensionQuests, 6, "and its End quests");
		helper.assertValueEqual(read.prosperity.levels.get(1).quests, 12, "a server's own choice stays");
		helper.assertValueEqual(read.standing.bands.get("legend").percentOff, 50, "bands added later are filled in");
		helper.assertTrue(read.builder.enabled, "the Builder comes back on");
		helper.assertValueEqual(read.builder.workRange, 6, "and works within 6 blocks of the building's edge");
		helper.assertValueEqual(read.trades.marketDayMinutes, 25, "the Market's day follows the longer daytime");
		helper.assertValueEqual(read.version, VillageConfig.VERSION, "now current");
		helper.assertFalse(VillageConfig.migrate(read), "and only once");

		VillageConfig.Settings custom = VillageConfig.fromJson(VillageConfig.toJson(old).replaceFirst("\"version\": [0-9]+,", "").replace("\"quests\": 50", "\"quests\": 60"));
		VillageConfig.migrate(custom);
		helper.assertValueEqual(custom.prosperity.levels.get(3).quests, 60, "a changed level 5 count stays");
		helper.succeed();
	}

	@GameTest
	public void editsReachTheGame(GameTestHelper helper) {
		VillageConfig.Settings before = VillageConfig.get();
		VillageConfig.Settings edited = VillageConfig.fromJson(VillageConfig.toJson(before));
		edited.quests.rerollFee = 5;
		edited.prosperity.levels.get(0).villagers = 3;
		edited.prosperity.levels.get(0).maxWaves = 0;
		edited.standing.bands.get("hero").percentOff = 40;
		edited.quests.templates.get("apples").amount = 20;
		edited.quests.templates.get("flint").enabled = false;
		VillageConfig.install(edited);
		try {
			helper.assertValueEqual(QuestBoard.rerollFee(), 5, "the reroll fee");
			helper.assertValueEqual(Prosperity.next(1).villagers(), 3, "level 2's Villagers");
			helper.assertValueEqual(LevelUps.maxWaves(2), Integer.MAX_VALUE, "max_waves 0 means vanilla's raid");
			helper.assertValueEqual(Standing.Band.HERO.percentOff(), 40, "a band's discount");
			helper.assertValueEqual(QuestTemplates.get("apples").amount(), 20, "a quest's amount");
			helper.assertTrue(QuestTemplates.get("flint") == null, "a disabled quest isn't offered");
			helper.assertValueEqual(QuestTemplates.get("desert").amountAt(5), 1, "visits stay one visit");
		} finally {
			VillageConfig.install(before);
		}
		helper.assertValueEqual(QuestTemplates.get("apples").amount(), 6, "back to the built-in list");
		helper.succeed();
	}

	/** The test server loads its data with the default file, where the Builder is on. */
	@GameTest
	public void theBuildersRecipesLoadAndTurningHimOffTakesHisJobSite(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		for (String id : new String[] {"builders_bench", "blueprint", "blueprint_clear"}) {
			var recipe = ResourceKey.create(Registries.RECIPE, SuperAwesomeCraft.id(id));
			helper.assertTrue(server.getRecipeManager().byKey(recipe).isPresent(), "the " + id + " recipe loads while he's on");
		}
		var pois = helper.getLevel().registryAccess().lookupOrThrow(Registries.POINT_OF_INTEREST_TYPE);
		var jobless = helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION).getOrThrow(VillagerProfession.NONE).value();
		boolean was = VillageConfig.get().builder.enabled;
		VillageConfig.get().builder.enabled = false;
		try {
			helper.assertFalse(jobless.acquirableJobSite().test(pois.getOrThrow(Builders.POI)), "jobless Villagers don't look for his bench");
			helper.assertTrue(jobless.acquirableJobSite().test(pois.getOrThrow(Engineers.POI)), "the Engineer's Crafter is still a job site");
			VillageConfig.get().builder.enabled = true;
			helper.assertTrue(jobless.acquirableJobSite().test(pois.getOrThrow(Builders.POI)), "and his bench is again once he's on");
		} finally {
			VillageConfig.get().builder.enabled = was;
		}
		helper.succeed();
	}
}
