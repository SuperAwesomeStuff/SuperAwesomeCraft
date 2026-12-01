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
		helper.assertFalse(defaults.builder.enabled, "the Builder is off by default for now");
		helper.assertValueEqual(defaults.quests.templates.size(), QuestTemplates.defaults().size(), "every quest is listed");
		VillageConfig.Settings back = VillageConfig.fromJson(VillageConfig.toJson(defaults));
		helper.assertValueEqual(VillageConfig.toJson(back), VillageConfig.toJson(defaults), "the defaults survive a round trip");
		helper.assertTrue(VillageConfig.toJson(defaults).contains("\"reroll_fee\": 2"), "keys are snake_case, like enchanting.json");

		// A file with just one setting keeps every default for the rest.
		VillageConfig.Settings partial = VillageConfig.fromJson("{\"builder\": {\"enabled\": true}}");
		helper.assertTrue(partial.builder.enabled, "the setting given");
		helper.assertValueEqual(partial.builder.workRange, 48, "the rest of its section");
		helper.assertValueEqual(partial.quests.rerollFee, 2, "other sections");
		helper.assertValueEqual(partial.prosperity.levels.size(), 4, "the level table");
		helper.assertValueEqual(partial.quests.templates.size(), QuestTemplates.defaults().size(), "and every quest");

		// Nonsense is refused, so a typo keeps the previous settings instead of breaking Villages.
		for (String broken : new String[] {
			"{\"prosperity\": {\"levels\": []}}",
			"{\"quests\": {\"offers\": 0}}",
			"{\"standing\": {\"bands\": {\"friend\": {\"from\": 1, \"percent_off\": 5}}}}",
			"{\"builder\": {\"seconds_per_block\": 0}}"}) {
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

	/** The test server loads its data with the default file, where the Builder is off. */
	@GameTest
	public void withTheBuilderOffHisBenchHasNoRecipeAndIsNoJobSite(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var recipe = ResourceKey.create(Registries.RECIPE, SuperAwesomeCraft.id("builders_bench"));
		helper.assertTrue(server.getRecipeManager().byKey(recipe).isEmpty(), "no Builder's Bench recipe");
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
