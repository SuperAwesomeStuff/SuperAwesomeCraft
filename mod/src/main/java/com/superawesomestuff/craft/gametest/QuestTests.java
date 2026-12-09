package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageData;
import com.superawesomestuff.craft.village.quest.Quest;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import com.superawesomestuff.craft.village.quest.QuestTemplate;
import com.superawesomestuff.craft.village.quest.QuestTemplates;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

/**
 * Run with {@code ./gradlew runGametest}. Covers docs/season-1/villages/README.md#quests: the board, hand-ins, pay and
 * the completion bonus, new quests replacing finished ones, the in-progress limit, rerolling, amounts growing with the
 * Village's level, kills, breeding, visits, and quests counting toward levels.
 *
 * <p>The Village here has a record but no bell in the world, so it never reaches any Villager and can't disturb the
 * Village tests.
 */
public class QuestTests {
	private static Village village(GameTestHelper helper, int level) {
		ServerLevel world = helper.getLevel();
		Village village = new Village(UUID.randomUUID(), "Testford", GlobalPos.of(world.dimension(), helper.absolutePos(new BlockPos(1, 1, 1))), level, 0);
		VillageData.get(world.getServer()).add(village);
		return village;
	}

	private static Quest quest(Village village, String template) {
		QuestTemplate t = QuestTemplates.get(template);
		GlobalPos location = t.place() == QuestTemplate.Place.VILLAGE ? village.bell : null;
		Quest quest = new Quest(village.nextQuestId++, template, t.amount(), 0, location, new HashMap<>(), new HashMap<>());
		village.quests.add(quest);
		return quest;
	}

	private static int emeralds(ServerPlayer player) {
		int count = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(Items.EMERALD)) {
				count += stack.getCount();
			}
		}
		return count;
	}

	@GameTest
	public void boardOffersSixQuestsCoveringFourCategories(GameTestHelper helper) {
		Village village = village(helper, 1);
		long before = System.currentTimeMillis();
		QuestBoard.refresh(helper.getLevel(), village);
		helper.assertValueEqual(village.quests.size(), QuestBoard.offers(), "fresh offers");
		Set<QuestTemplate.Category> categories = new HashSet<>();
		Set<String> templates = new HashSet<>();
		for (Quest quest : village.quests) {
			QuestTemplate template = quest.template();
			categories.add(template.category());
			helper.assertTrue(templates.add(template.id()), "no quest twice");
			helper.assertValueEqual(template.minLevel(), 1, "a level 1 Village only gets level 1 quests: " + template.id());
			helper.assertFalse(quest.started(), "offers start untouched");
		}
		helper.assertTrue(categories.size() >= QuestBoard.minCategories(), "at least 4 categories, got " + categories);
		helper.assertTrue(village.nextRefresh >= before + QuestBoard.refreshMillis(), "the next refresh is an hour away");

		// A grown Village's board asks for more of the lower quests.
		Village grown = village(helper, 4);
		QuestBoard.refresh(helper.getLevel(), grown);
		for (Quest quest : grown.quests) {
			helper.assertValueEqual(quest.amount, quest.template().amountAt(4), "scaled to the Village's level: " + quest.template);
		}
		VillageData.get(helper.getLevel().getServer()).remove(grown.id);

		// Untouched quests rotate out at the refresh; started ones stay.
		Quest kept = village.quests.getFirst();
		kept.progress = 1;
		QuestBoard.refresh(helper.getLevel(), village);
		helper.assertTrue(village.quests.contains(kept), "a started quest stays");
		helper.assertValueEqual(village.quests.size(), QuestBoard.offers() + 1, "plus six fresh offers");

		// A level 3 Village always gets a Nether quest, since level 4 needs them.
		Village nether = village(helper, 3);
		for (int i = 0; i < 5; i++) {
			QuestBoard.refresh(helper.getLevel(), nether);
			helper.assertTrue(nether.quests.stream().anyMatch(q -> "nether".equals(q.template().dimension())), "a Nether quest on the board");
		}
		VillageData.get(helper.getLevel().getServer()).remove(village.id);
		VillageData.get(helper.getLevel().getServer()).remove(nether.id);
		helper.succeed();
	}

	/** At most two of a category, and one or two Nether or End quests once they're unlocked. */
	private static void assertMix(GameTestHelper helper, Village village, String when) {
		java.util.Map<QuestTemplate.Category, Integer> perCategory = new java.util.HashMap<>();
		int dimension = 0;
		for (Quest quest : village.quests) {
			perCategory.merge(quest.template().category(), 1, Integer::sum);
			if (quest.template().dimension() != null) {
				dimension++;
			}
		}
		for (var entry : perCategory.entrySet()) {
			helper.assertTrue(entry.getValue() <= QuestBoard.maxPerCategory(), when + ": at most 2 " + entry.getKey() + ", got " + entry.getValue());
		}
		helper.assertTrue(dimension <= QuestBoard.maxDimension(), when + ": at most 2 Nether or End quests, got " + dimension);
		if (village.level >= 3) {
			helper.assertTrue(dimension >= 1, when + ": at least one Nether or End quest");
		} else {
			helper.assertValueEqual(dimension, 0, when + ": none before level 3");
		}
		if (village.level == 4) {
			helper.assertTrue(village.quests.stream().anyMatch(q -> "end".equals(q.template().dimension())), when + ": an End quest, since level 5 needs them");
		}
	}

	@GameTest
	public void theBoardKeepsItsMix(GameTestHelper helper) {
		for (int level = 1; level <= 5; level++) {
			Village village = village(helper, level);
			for (int i = 0; i < 20; i++) {
				QuestBoard.refresh(helper.getLevel(), village);
				helper.assertValueEqual(village.quests.size(), QuestBoard.offers(), "level " + level + ": a full board");
				assertMix(helper, village, "level " + level + " refresh");
			}
			// Replacements (finished or rerolled quests) keep the mix too, whichever quest goes.
			for (int i = 0; i < 30; i++) {
				int index = helper.getLevel().getRandom().nextInt(village.quests.size());
				Quest gone = village.quests.remove(index);
				Quest fresh = QuestBoard.freshQuest(helper.getLevel(), village, Set.of(gone.template));
				helper.assertTrue(fresh != null, "level " + level + ": there's always a replacement");
				village.quests.add(index, fresh);
				assertMix(helper, village, "level " + level + " replacement");
			}
			VillageData.get(helper.getLevel().getServer()).remove(village.id);
		}
		helper.succeed();
	}

	@GameTest
	public void handInPaysAsYouGoAndTheBonusAtTheEnd(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Village village = village(helper, 1);
		Quest wheat = quest(village, "wheat");
		ServerPlayer alice = helper.makeMockServerPlayerInLevel();
		alice.getInventory().add(new ItemStack(Items.WHEAT, 16));
		alice.getInventory().add(new ItemStack(Items.DIRT, 10));

		helper.assertValueEqual(QuestBoard.handInAvailable(alice, wheat), 16, "Alice can hand in 16 Wheat");
		helper.assertValueEqual(QuestBoard.handIn(level, village, wheat, alice), 16, "hands in 16");
		helper.assertValueEqual(wheat.progress, 16, "progress");
		helper.assertValueEqual(emeralds(alice), 1, "contribution pay: half the pool for half the work (2 * 16/32)");
		helper.assertTrue(alice.getInventory().countItem(Items.DIRT) == 10, "other items are left alone");

		alice.getInventory().add(new ItemStack(Items.WHEAT, 20));
		helper.assertValueEqual(QuestBoard.handIn(level, village, wheat, alice), 16, "only what's still needed is taken");
		helper.assertValueEqual(alice.getInventory().countItem(Items.WHEAT), 4, "the rest stays in the inventory");
		helper.assertFalse(village.quests.contains(wheat), "a finished quest leaves the board");
		helper.assertValueEqual(village.quests.size(), 1, "and a new quest takes its place straight away");
		helper.assertFalse(village.quests.getFirst().template.equals("wheat"), "a different one");
		helper.assertFalse(village.quests.getFirst().started(), "untouched");
		helper.assertValueEqual(village.questsAtLevel, 1, "the finished quest counts toward the next level");
		helper.assertValueEqual(emeralds(alice), 4, "all 4 Emeralds: 2 as she contributed, 2 as the bonus");
		helper.assertValueEqual(village.questStanding.get(alice.getUUID()), 4, "standing from quests equals the Emeralds earned");

		// Splitting: two players, half each.
		Quest carrots = quest(village, "carrots");
		ServerPlayer carol = helper.makeMockServerPlayerInLevel();
		UUID dave = UUID.randomUUID();
		carol.getInventory().add(new ItemStack(Items.CARROT, 16));
		QuestBoard.handIn(level, village, carrots, carol);
		carrots.contributions.put(dave, 16);
		carrots.progress += 15;
		carol.getInventory().add(new ItemStack(Items.CARROT, 1));
		QuestBoard.handIn(level, village, carrots, carol);
		int carolTotal = emeralds(carol);
		int daveOwed = village.owedEmeralds.getOrDefault(dave, 0);
		helper.assertTrue(carolTotal > 0 && daveOwed > 0, "both are paid");
		helper.assertTrue(carolTotal + daveOwed <= 4, "never more than the quest's Emeralds");

		// Owed bonuses are paid at the next Steward visit.
		ServerPlayer erin = helper.makeMockServerPlayerInLevel();
		village.owedEmeralds.put(erin.getUUID(), 5);
		helper.assertValueEqual(QuestBoard.collectOwed(level.getServer(), village, erin), 5, "owed Emeralds are collected");
		helper.assertValueEqual(emeralds(erin), 5, "into the inventory");
		helper.assertFalse(village.owedEmeralds.containsKey(erin.getUUID()), "and cleared");

		VillageData.get(level.getServer()).remove(village.id);
		helper.succeed();
	}

	@GameTest
	public void onlySixInProgressAndRerollingSwapsAQuest(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Village village = village(helper, 1);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		String[] ids = {"apples", "flint", "feathers", "wool", "bones", "string"};
		Quest first = null;
		for (String id : ids) {
			Quest quest = quest(village, id);
			quest.progress = 1;
			if (first == null) {
				first = quest;
			}
		}
		Quest seventh = quest(village, "carrots");
		player.getInventory().add(new ItemStack(Items.CARROT, 5));
		helper.assertFalse(QuestBoard.canContribute(village, seventh), "a seventh quest can't start");
		helper.assertValueEqual(QuestBoard.handIn(level, village, seventh, player), 0, "so nothing is handed in");
		helper.assertTrue(QuestBoard.canContribute(village, first), "started quests still take contributions");

		// Rerolling costs Emeralds, swaps the quest in place, and frees its slot.
		helper.assertValueEqual(QuestBoard.reroll(level, village, first, player), QuestBoard.Reroll.NOT_ENOUGH_EMERALDS, "no Emeralds, no reroll");
		helper.assertTrue(village.quests.contains(first), "so it stays");
		player.getInventory().add(new ItemStack(Items.EMERALD, QuestBoard.rerollFee() + 1));
		helper.assertValueEqual(QuestBoard.reroll(level, village, first, player), QuestBoard.Reroll.REROLLED, "rerolled");
		helper.assertFalse(village.quests.contains(first), "the old quest leaves the board");
		Quest swapped = village.quests.getFirst();
		helper.assertFalse(swapped.template.equals("apples") || swapped.started(), "a different, untouched quest takes its place");
		helper.assertValueEqual(QuestBoard.countEmeralds(player), 1, "the fee is taken");
		helper.assertValueEqual(village.questsAtLevel, 0, "a rerolled quest doesn't count toward the level");
		helper.assertValueEqual(QuestBoard.handIn(level, village, seventh, player), 5, "now the seventh can start");

		// Offers can be rerolled too: quests done in one go (a visit) never sit in progress to be dropped.
		player.getInventory().add(new ItemStack(Items.EMERALD, QuestBoard.rerollFee()));
		int size = village.quests.size();
		helper.assertValueEqual(QuestBoard.reroll(level, village, swapped, player), QuestBoard.Reroll.REROLLED, "an untouched offer can be rerolled");
		helper.assertValueEqual(village.quests.size(), size, "the board keeps its size");

		// A quest whose kind was retired (it asked for something a Villager now sells) leaves the board.
		Quest retired = new Quest(village.nextQuestId++, "logs", 64, 20, null, new HashMap<>(), new HashMap<>());
		village.quests.add(retired);
		int before = QuestBoard.inProgress(village);
		helper.assertTrue(QuestBoard.removeRetired(village), "a retired quest is dropped");
		helper.assertFalse(village.quests.contains(retired), "it's gone from the board");
		helper.assertValueEqual(QuestBoard.inProgress(village), before, "and never held an in-progress slot");
		VillageData.get(level.getServer()).remove(village.id);
		helper.succeed();
	}

	@GameTest
	public void killsBreedingAndVisitsCount(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Village village = village(helper, 3);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();

		// Zombie, skeleton and spider kills count anywhere (for a Village visited lately).
		Quest zombies = quest(village, "zombies");
		QuestBoard.markVisit(village, player.getUUID());
		Zombie near = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 2));
		QuestBoard.onKill(level, near, player);
		helper.assertValueEqual(zombies.progress, 1, "a zombie killed near the Village");
		Zombie far = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 2));
		far.setPos(far.getX() + 500, far.getY(), far.getZ());
		QuestBoard.onKill(level, far, player);
		helper.assertValueEqual(zombies.progress, 2, "and one killed 500 blocks away");
		Quest blazes = quest(village, "blazes");
		QuestBoard.onKill(level, near, player);
		helper.assertValueEqual(blazes.progress, 0, "a zombie isn't a blaze");

		// Hunting at night: any monster on the surface, only at night (a skeleton, which no other quest here wants).
		Quest hunt = quest(village, "night_hunt");
		var skeleton = helper.spawn(EntityTypes.SKELETON, new BlockPos(2, 1, 2));
		var wasNight = QuestBoard.isNight;
		try {
			QuestBoard.isNight = l -> false;
			QuestBoard.onKill(level, skeleton, player);
			helper.assertValueEqual(hunt.progress, 0, "not by day");
			QuestBoard.isNight = l -> true;
			QuestBoard.onKill(level, skeleton, player);
			helper.assertValueEqual(hunt.progress, level.canSeeSky(skeleton.blockPosition().above()) ? 1 : 0,
				"a monster under the open sky at night (and not under a roof)");
			skeleton.discard();
		} finally {
			QuestBoard.isNight = wasNight;
		}
		near.discard();
		far.discard();

		// Breeding counts only for Villages the player has been to lately.
		village.visits.remove(player.getUUID());
		Quest cows = quest(village, "cows");
		var calf = helper.spawn(EntityTypes.COW, new BlockPos(3, 1, 3));
		QuestBoard.onBreed(level, calf, player);
		helper.assertValueEqual(cows.progress, 0, "not visited yet: a calf doesn't count");
		QuestBoard.markVisit(village, player.getUUID());
		QuestBoard.onBreed(level, calf, player);
		helper.assertValueEqual(cows.progress, 1, "a calf bred");
		calf.discard();

		// Visits: biomes and structures, by tag or id.
		var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
		QuestTemplate desert = QuestTemplates.get("desert");
		helper.assertTrue(desert.matchesBiome(biomes.getOrThrow(Biomes.DESERT)), "the desert counts as a desert");
		helper.assertFalse(desert.matchesBiome(biomes.getOrThrow(Biomes.PLAINS)), "the plains don't");
		helper.assertTrue(QuestTemplates.get("badlands").matchesBiome(biomes.getOrThrow(Biomes.ERODED_BADLANDS)), "eroded badlands are badlands (by tag)");
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		helper.assertTrue(QuestTemplates.get("shipwreck").matchesStructure(structures.getOrThrow(BuiltinStructures.SHIPWRECK_BEACHED)), "a beached shipwreck is a shipwreck");
		helper.assertTrue(QuestTemplates.get("fortress").matchesStructure(structures.getOrThrow(BuiltinStructures.FORTRESS)), "a fortress");
		helper.assertFalse(QuestTemplates.get("fortress").matchesStructure(structures.getOrThrow(BuiltinStructures.STRONGHOLD)), "a stronghold isn't a fortress");

		// Brewing: any brewed potion, but not water or the base potions.
		QuestTemplate brew = QuestTemplates.get("brewed_potions");
		helper.assertTrue(brew.matchesItem(PotionContents.createItemStack(Items.POTION, Potions.HEALING)), "a Potion of Healing");
		helper.assertTrue(brew.matchesItem(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.SWIFTNESS)), "a splash potion");
		helper.assertFalse(brew.matchesItem(PotionContents.createItemStack(Items.POTION, Potions.WATER)), "not a water bottle");
		helper.assertFalse(brew.matchesItem(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)), "not an Awkward Potion");

		// Nether quests count toward the Nether level.
		int questsBefore = village.questsAtLevel;
		Quest nether = quest(village, "ghast_tears");
		player.getInventory().add(new ItemStack(Items.GHAST_TEAR, 4));
		QuestBoard.handIn(level, village, nether, player);
		helper.assertValueEqual(village.dimensionQuestsAtLevel, 1, "a Nether quest counts for level 4");
		Quest overworld = quest(village, "apples");
		player.getInventory().add(new ItemStack(Items.APPLE, 16));
		QuestBoard.handIn(level, village, overworld, player);
		helper.assertValueEqual(village.dimensionQuestsAtLevel, 1, "an overworld quest doesn't");
		helper.assertValueEqual(village.questsAtLevel - questsBefore, 2, "but both count as quests");

		VillageData.get(level.getServer()).remove(village.id);
		helper.succeed();
	}

	@GameTest
	public void everyTemplateIsValid(GameTestHelper helper) {
		Set<QuestTemplate.Category> level1 = new HashSet<>();
		for (QuestTemplate template : QuestTemplates.all()) {
			helper.assertTrue(template.amount() > 0 && template.emeralds() >= 2, "amount and pay: " + template.id());
			switch (template.kind()) {
				case HAND_IN -> helper.assertFalse(template.icon().isEmpty(), "hand-in item exists: " + template.id());
				case KILL, BREED -> helper.assertTrue(template.entityType() != null || template.target().equals(QuestTemplate.ANY_MONSTER),
					"entity exists: " + template.id());
				case STAT -> helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.CUSTOM_STAT.containsKey(net.minecraft.resources.Identifier.parse(template.target())),
					"stat exists: " + template.id());
				default -> {
				}
			}
			if (template.minLevel() == 1) {
				level1.add(template.category());
			}
			helper.assertFalse(template.target().contains("_ore") || template.target().contains("raw_"), "never asks for ores: " + template.id());
		}
		helper.assertValueEqual(level1.size(), QuestTemplate.Category.values().length, "level 1 has every category");

		// Lower quests ask for more (and pay more) as the Village grows: half again per level above their own.
		QuestTemplate wheat = QuestTemplates.get("wheat");
		helper.assertValueEqual(wheat.amountAt(2), 32, "at its own level, the base amount");
		helper.assertValueEqual(wheat.amountAt(3), 48, "one level up: half again");
		helper.assertValueEqual(wheat.amountAt(5), 80, "three levels up: two and a half times");
		helper.assertValueEqual(wheat.emeraldsFor(80), 10, "pay grows with it");
		helper.assertValueEqual(QuestTemplates.get("desert").amountAt(5), 1, "a visit is always one visit");
		helper.assertValueEqual(QuestTemplates.get("desert").emeraldsFor(1), 4, "and pays the same");
		helper.succeed();
	}

	@GameTest
	public void remoteProgressCountsOnceForTheNearestVisitedVillage(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Village near = village(helper, 3);
		Village far = new Village(UUID.randomUUID(), "Farford", GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(1, 1, 1)).offset(400, 0, 0)), 3, 0);
		Village unvisited = new Village(UUID.randomUUID(), "Nevervale", GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(1, 1, 1)).offset(-5, 0, 0)), 3, 0);
		VillageData.get(level.getServer()).add(far);
		VillageData.get(level.getServer()).add(unvisited);
		Quest nearCows = quest(near, "cows");
		Quest farCows = quest(far, "cows");
		Quest unvisitedCows = quest(unvisited, "cows");
		QuestBoard.markVisit(near, player.getUUID());
		QuestBoard.markVisit(far, player.getUUID());

		var calf = helper.spawn(EntityTypes.COW, new BlockPos(3, 1, 3));
		QuestBoard.onBreed(level, calf, player);
		helper.assertValueEqual(nearCows.progress, 1, "the nearest visited Village gets the calf");
		helper.assertValueEqual(farCows.progress, 0, "the farther one doesn't");
		helper.assertValueEqual(unvisitedCows.progress, 0, "and one never visited doesn't either, even though it's closest");
		near.quests.remove(nearCows);
		QuestBoard.onBreed(level, calf, player);
		helper.assertValueEqual(farCows.progress, 1, "with no matching quest nearby, the next nearest visited Village gets it");
		calf.discard();

		// Visits: one trip into a place counts for one Village; leaving and coming back is another trip.
		Quest nearDesert = quest(near, "desert");
		Quest farDesert = quest(far, "desert");
		BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
		QuestBoard.countTrips(player, level, at, java.util.Set.of("desert"));
		QuestBoard.countTrips(player, level, at, java.util.Set.of("desert"));
		helper.assertValueEqual(nearDesert.progress, 1, "the first trip counts for the nearest Village");
		helper.assertValueEqual(farDesert.progress, 0, "staying in the desert doesn't count again");
		QuestBoard.countTrips(player, level, at, java.util.Set.of());
		QuestBoard.countTrips(player, level, at, java.util.Set.of("desert"));
		helper.assertValueEqual(farDesert.progress, 1, "a second trip counts for the next Village");

		// A visit wears off after a week.
		long now = System.currentTimeMillis();
		near.visits.put(player.getUUID(), now - QuestBoard.RECENT_MILLIS - 1000);
		helper.assertFalse(QuestBoard.visitedRecently(near, player.getUUID()), "a visit over a week ago doesn't count");

		VillageData.get(level.getServer()).remove(near.id);
		VillageData.get(level.getServer()).remove(far.id);
		VillageData.get(level.getServer()).remove(unvisited.id);
		helper.succeed();
	}

	@GameTest
	public void statQuestsTameAndCureCount(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Village village = village(helper, 3);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		QuestBoard.markVisit(village, player.getUUID());
		Quest fish = quest(village, "catch_fish");
		player.awardStat(net.minecraft.stats.Stats.FISH_CAUGHT);
		helper.assertValueEqual(fish.progress, 1, "a fish caught");
		Quest ride = quest(village, "ride_horse");
		player.awardStat(net.minecraft.stats.Stats.HORSE_ONE_CM, 150);
		helper.assertValueEqual(ride.progress, 1, "150 cm on a horse is one block");
		player.awardStat(net.minecraft.stats.Stats.HORSE_ONE_CM, 50);
		helper.assertValueEqual(ride.progress, 2, "the leftover 50 cm and 50 more make another");
		player.awardStat(net.minecraft.stats.Stats.WALK_ONE_CM, 10_000);
		helper.assertValueEqual(ride.progress, 2, "walking doesn't count");
		Quest tame = quest(village, "tame");
		QuestBoard.onDeed(player, player.blockPosition(), QuestTemplate.Kind.TAME);
		helper.assertValueEqual(village.quests.contains(tame) ? tame.progress : 1, 1, "taming an animal finishes it");
		VillageData.get(level.getServer()).remove(village.id);
		helper.succeed();
	}

	@GameTest
	public void finishedQuestsWaitTheirTurn(GameTestHelper helper) {
		Village village = village(helper, 1);
		for (int i = 0; i < QuestBoard.RECENT_MEMORY + 3; i++) {
			QuestBoard.remember(village, "q" + i);
		}
		helper.assertValueEqual(village.recentQuests.size(), QuestBoard.RECENT_MEMORY, "only the last few are remembered");
		helper.assertTrue(village.recentQuests.contains("q" + (QuestBoard.RECENT_MEMORY + 2)) && !village.recentQuests.contains("q0"), "the newest, not the oldest");
		village.recentQuests.clear();
		QuestBoard.remember(village, "bones");
		QuestBoard.remember(village, "beds");
		for (int i = 0; i < 20; i++) {
			QuestBoard.refresh(helper.getLevel(), village);
			helper.assertTrue(village.quests.stream().noneMatch(q -> q.template.equals("bones") || q.template.equals("beds")),
				"a quest just finished isn't offered again straight away");
		}
		// Saved and loaded with the Village.
		var saved = Village.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, village).getOrThrow();
		Village loaded = Village.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, saved).getOrThrow();
		helper.assertValueEqual(loaded.recentQuests, List.of("bones", "beds"), "the memory is saved");
		VillageData.get(helper.getLevel().getServer()).remove(village.id);
		helper.succeed();
	}

	@GameTest
	public void visitQuestsPointTheWayAndComeWithAMap(GameTestHelper helper) {
		helper.assertValueEqual(QuestBoard.direction(0, -100), "north", "north is -Z");
		helper.assertValueEqual(QuestBoard.direction(100, -100), "north_east", "north-east");
		helper.assertValueEqual(QuestBoard.direction(0, 100), "south", "south");
		helper.assertValueEqual(QuestBoard.direction(-100, 0), "west", "west");
		ServerLevel level = helper.getLevel();
		Village village = village(helper, 2);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos target = village.bellPos().offset(500, 0, -500);
		Quest wreck = new Quest(village.nextQuestId++, "shipwreck", 1, 0, GlobalPos.of(level.dimension(), target), new HashMap<>(), new HashMap<>());
		village.quests.add(wreck);
		var lead = QuestBoard.lead(village, wreck);
		helper.assertTrue(lead != null && lead.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
			&& t.getArgs()[0].equals(700), "about 700 blocks: " + lead);
		helper.assertTrue(QuestBoard.giveMap(level, wreck, player), "a free map to a visit quest's place");
		helper.assertValueEqual(player.getInventory().countItem(Items.FILLED_MAP), 1, "an explorer map in the inventory");
		helper.assertFalse(QuestBoard.campMap(wreck), "a plain map for a shipwreck");
		Quest camp = new Quest(village.nextQuestId++, "abandoned_camp", 1, 0, GlobalPos.of(level.dimension(), target), new HashMap<>(), new HashMap<>());
		village.quests.add(camp);
		helper.assertTrue(QuestBoard.campMap(camp) && QuestBoard.giveMap(level, camp, player), "the camp quest's map");
		helper.assertValueEqual(player.getInventory().countItem(Items.ABANDONED_CAMP_MAP), 1, "is a vanilla Abandoned Camp Map");
		Quest bones = quest(village, "bones");
		helper.assertFalse(QuestBoard.mappable(bones), "hand-ins have no map");
		VillageData.get(level.getServer()).remove(village.id);
		helper.succeed();
	}
}
