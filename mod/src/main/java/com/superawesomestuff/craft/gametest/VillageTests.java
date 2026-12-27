package com.superawesomestuff.craft.gametest;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.ClearVillageBellRecipe;
import com.superawesomestuff.craft.village.LevelUps;
import com.superawesomestuff.craft.village.MarkedBells;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.Stewards;
import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageComponents;
import com.superawesomestuff.craft.village.VillageData;
import com.superawesomestuff.craft.village.VillageMark;
import com.superawesomestuff.craft.village.VillageMembers;
import com.superawesomestuff.craft.village.VillageTrades;
import com.superawesomestuff.craft.village.Villages;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.raid.Raid;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Run with {@code ./gradlew runGametest}. Covers docs/season-1/villages/README.md: craftable bells, the Steward, marking
 * a bell, membership and the nearest-bell rule, extra and refused bells, moving a Village, the marked bell item,
 * the Steward's screen, the playtest log and clearing a Village.
 *
 * <p>Villages reach 32 blocks and more, so tests that make Villages would see each other's if they ran side by side.
 * This is one test that runs its steps in order instead.
 */
public class VillageTests {
	/** Places a bell carrying {@code mark}, the way placing a marked bell item does. */
	private static void placeMarkedBell(ServerLevel level, BlockPos pos, VillageMark mark) {
		level.setBlockAndUpdate(pos, Blocks.BELL.defaultBlockState());
		ItemStack item = new ItemStack(Items.BELL);
		item.set(VillageComponents.VILLAGE, mark);
		BlockEntity bell = level.getBlockEntity(pos);
		bell.applyComponentsFromItemStack(item);
		bell.setChanged();
	}

	private static Villager villagerWith(GameTestHelper helper, BlockPos at, GlobalPos home, GlobalPos job) {
		Villager villager = helper.spawn(EntityTypes.VILLAGER, at);
		villager.setVillagerData(villager.getVillagerData().withProfession(helper.getLevel().registryAccess(), VillagerProfession.TOOLSMITH));
		villager.getBrain().setMemory(MemoryModuleType.HOME, home);
		villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, job);
		villager.setNoAi(true);
		return villager;
	}

	@GameTest(maxTicks = 600)
	public void villageLifecycle(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		VillageData data = VillageData.get(level.getServer());
		List<JsonObject> log = new CopyOnWriteArrayList<>();
		Consumer<JsonObject> listener = log::add;
		PlaytestLog.addListener(listener);

		// Bells are craftable.
		var recipe = level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace("bell")));
		helper.assertTrue(recipe.isPresent(), "a bell recipe exists");
		CraftingRecipe bellRecipe = (CraftingRecipe) recipe.get().value();
		ItemStack gold = new ItemStack(Items.GOLD_INGOT);
		CraftingInput bellGrid = CraftingInput.of(3, 3, List.of(
			ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
			gold, gold, gold,
			gold, ItemStack.EMPTY, gold));
		helper.assertTrue(bellRecipe.matches(bellGrid, level), "5 Gold Ingots and a Stick match");
		helper.assertTrue(bellRecipe.assemble(bellGrid).is(Items.BELL), "and make a bell");

		BlockPos bell = new BlockPos(1, 1, 1);
		helper.setBlock(bell, Blocks.BELL);
		BlockPos bellAbs = helper.absolutePos(bell);
		BlockPos farAbs = bellAbs.offset(80, 0, 0);
		level.setChunkForced(farAbs.getX() >> 4, farAbs.getZ() >> 4, true);
		Villager steward = helper.spawn(EntityTypes.VILLAGER, new BlockPos(2, 1, 2));
		AtomicReference<Village> villageA = new AtomicReference<>();
		AtomicReference<Village> villageB = new AtomicReference<>();
		List<Villager> workers = new java.util.ArrayList<>();

		helper.startSequence()
			// An unemployed adult near a bell with no Steward takes it, and a new Village starts.
			.thenWaitUntil(() -> {
				helper.assertTrue(Stewards.isSteward(steward), "the Villager becomes a Steward");
				helper.assertValueEqual(Stewards.bellOf(steward).orElse(null), bellAbs, "his job site is the bell");
			})
			.thenExecute(() -> {
				VillageMark mark = Villages.markAt(level, bellAbs);
				helper.assertTrue(mark != null, "the bell is marked");
				Village village = data.get(mark.id());
				helper.assertTrue(village != null, "the Village has a record");
				helper.assertValueEqual(village.level, 1, "a new Village starts at level 1");
				villageA.set(village);

				// The Steward belongs (his job site is the bell), but with no bed he doesn't count for Prosperity.
				var census = VillageMembers.census(level, village);
				helper.assertTrue(census.members().contains(steward), "the Steward is a member");
				helper.assertValueEqual(census.withBedAndJob(), 0, "no one has a bed and a job yet");

				// A Villager with a bed and a job linked to the bell counts.
				Villager smith = villagerWith(helper, new BlockPos(3, 1, 3),
					GlobalPos.of(level.dimension(), bellAbs.offset(10, 0, 0)), GlobalPos.of(level.dimension(), bellAbs.offset(20, 0, 0)));
				census = VillageMembers.census(level, village);
				helper.assertValueEqual(census.withBedAndJob(), 1, "Villagers with a bed and a job");
				smith.discard();

				// The Steward's screen shows the Village and the next level's needs.
				StewardScreenSync.Payload screen = StewardScreenSync.build(level, steward);
				helper.assertValueEqual(screen.name(), village.name, "screen: Village name");
				helper.assertValueEqual(screen.level(), 1, "screen: level");
				helper.assertValueEqual(screen.needVillagers(), 5, "screen: level 2 needs 5 Villagers with a bed and a job");
				helper.assertValueEqual(screen.needQuests(), 5, "screen: and 5 quests");
				helper.assertValueEqual(screen.raidOmen(), 1, "screen: and a Raid Omen I raid");

				// An unmarked bell inside the Village is just another Steward bell.
				int before = data.all().size();
				BlockPos extra = bellAbs.offset(0, 0, 6);
				level.setBlockAndUpdate(extra, Blocks.BELL.defaultBlockState());
				helper.assertValueEqual(Villages.claim(level, extra), Villages.Claim.EXTRA_BELL, "an unmarked bell inside the Village");
				helper.assertValueEqual(data.all().size(), before, "doesn't start a Village");
				helper.assertTrue(Villages.markAt(level, extra) == null, "and isn't marked");
				level.removeBlock(extra, false);

				// An unmarked bell far away starts a second Village.
				level.setBlockAndUpdate(farAbs, Blocks.BELL.defaultBlockState());
				helper.assertValueEqual(Villages.claim(level, farAbs), Villages.Claim.NEW_VILLAGE, "a bell 80 blocks away");
				villageB.set(data.get(Villages.markAt(level, farAbs).id()));
				helper.assertTrue(villageB.get() != null && villageB.get() != village, "is a second Village");

				// A marked bell can't be used inside another Village.
				BlockPos intruder = bellAbs.offset(0, 0, 8);
				placeMarkedBell(level, intruder, villageB.get().mark());
				helper.assertValueEqual(Villages.check(level, intruder), Villages.Claim.REFUSED, "Village B's bell inside Village A");
				level.removeBlock(intruder, false);
				helper.assertValueEqual(villageB.get().bell.pos(), farAbs, "a refused bell doesn't move its Village");

				// A Villager both Villages reach belongs to the nearest bell (his job site is 25 blocks from B, 55 from A).
				Villager both = villagerWith(helper, new BlockPos(4, 1, 1),
					GlobalPos.of(level.dimension(), bellAbs.offset(30, 0, 0)), GlobalPos.of(level.dimension(), bellAbs.offset(55, 0, 0)));
				helper.assertTrue(VillageMembers.reach(level, village).members().contains(both), "Village A reaches him");
				helper.assertTrue(VillageMembers.reach(level, villageB.get()).members().contains(both), "Village B reaches him");
				helper.assertFalse(VillageMembers.members(level, village).contains(both), "but he isn't A's");
				helper.assertTrue(VillageMembers.members(level, villageB.get()).contains(both), "he's B's");
				helper.assertTrue(VillageMembers.villageOf(level, both) == villageB.get(), "villageOf agrees");
				both.discard();
			})
			// Villagers trade at their Village's level, with fixed prices and no trading XP.
			.thenExecute(() -> {
				Village village = villageA.get();
				Villager smith = villagerWith(helper, new BlockPos(3, 1, 3),
					GlobalPos.of(level.dimension(), bellAbs.offset(10, 0, 0)), GlobalPos.of(level.dimension(), bellAbs.offset(20, 0, 0)));
				VillageTrades.sync(level, smith);
				int levelOneOffers = smith.getOffers().size();
				helper.assertTrue(levelOneOffers > 0, "a level 1 Village's Toolsmith has trades");
				helper.assertValueEqual(VillageTrades.displayLevel(smith), 1, "and shows level 1");

				village.level = 4;
				VillageMembers.clearCache();
				VillageTrades.sync(level, smith);
				helper.assertTrue(smith.getOffers().size() > levelOneOffers, "at Village level 4 he offers more");
				helper.assertValueEqual(VillageTrades.displayLevel(smith), 4, "and shows level 4");
				helper.assertValueEqual(smith.getVillagerData().level(), 1, "his own level stays vanilla's");

				// No trading XP levels.
				MerchantOffer first = smith.getOffers().getFirst();
				smith.setVillagerXp(10_000);
				smith.notifyTrade(first);
				helper.assertValueEqual(smith.getVillagerData().level(), 1, "trading never levels him up");

				// Fixed prices: gossip (including curing) doesn't change them, nor does demand.
				Player buyer = helper.makeMockPlayer(GameType.SURVIVAL);
				// The dearest offer, so a discount would show (a 1-Emerald price can't go lower).
				MerchantOffer dearest = smith.getOffers().stream().max(java.util.Comparator.comparingInt(o -> o.getBaseCostA().getCount())).orElseThrow();
				int base = dearest.getBaseCostA().getCount();
				helper.assertTrue(base >= 4, "an offer dear enough to show a discount");
				smith.getGossips().add(buyer.getUUID(), GossipType.MAJOR_POSITIVE, 20);
				smith.mobInteract(buyer, InteractionHand.MAIN_HAND);
				helper.assertTrue(smith.getTradingPlayer() == buyer, "trading started, so vanilla's price update ran");
				helper.assertTrue(smith.getPlayerReputation(buyer) > 0, "the buyer has good gossip");
				// Checked while trading: vanilla clears special prices when trading stops.
				helper.assertValueEqual(dearest.getCostA().getCount(), base, "no discount from gossip or curing");
				smith.setTradingPlayer(null);
				for (int i = 0; i < dearest.getMaxUses(); i++) {
					dearest.increaseUses();
				}
				dearest.updateDemand();
				helper.assertValueEqual(dearest.getDemand(), 0, "demand never builds up");
				helper.assertValueEqual(dearest.getCostA().getCount(), base, "so heavy trading doesn't raise the price");

				// Standing discounts: a Hero of this Village pays 30% less for what Villagers sell.
				MerchantOffer sold = smith.getOffers().stream().filter(o -> o.getBaseCostA().is(Items.EMERALD))
					.max(java.util.Comparator.comparingInt(o -> o.getBaseCostA().getCount())).orElseThrow();
				int full = sold.getBaseCostA().getCount();
				helper.assertTrue(full >= 3, "an Emerald offer dear enough to discount (" + full + ")");
				village.questStanding.put(buyer.getUUID(), 150);
				smith.mobInteract(buyer, InteractionHand.MAIN_HAND);
				helper.assertValueEqual(sold.getCostA().getCount(), Math.max(1, full - Math.round(full * 0.3F)), "a Hero gets 30% off");
				smith.setTradingPlayer(null);
				village.questStanding.remove(buyer.getUUID());

				// Hero of the Village works as in vanilla: 30% off at level I, 6.25% more per level (55% at V).
				buyer.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 1200, 4));
				smith.mobInteract(buyer, InteractionHand.MAIN_HAND);
				helper.assertValueEqual(sold.getCostA().getCount(), Math.max(1, full + (int) Math.round(full * -0.55)), "Hero of the Village V: 55% off");
				smith.setTradingPlayer(null);
				buyer.removeEffect(MobEffects.HERO_OF_THE_VILLAGE);

				// Back to level 1: the higher trades go.
				village.level = 1;
				VillageMembers.clearCache();
				VillageTrades.sync(level, smith);
				helper.assertValueEqual(VillageTrades.displayLevel(smith), 1, "a level 1 Village again");
				helper.assertTrue(smith.getOffers().size() <= levelOneOffers, "only level 1 trades are left");
				smith.discard();
			})
			// Levelling up: requirements, then a vanilla raid at Raid Omen N-1.
			.thenExecute(() -> {
				Village village = villageA.get();
				var professions = List.of(VillagerProfession.TOOLSMITH, VillagerProfession.ARMORER, VillagerProfession.FARMER,
					VillagerProfession.TOOLSMITH, VillagerProfession.ARMORER);
				for (int i = 0; i < professions.size(); i++) {
					Villager worker = villagerWith(helper, new BlockPos(2 + i, 1, 4),
						GlobalPos.of(level.dimension(), bellAbs.offset(3 + i, 0, 6)), GlobalPos.of(level.dimension(), bellAbs.offset(3 + i, 0, 8)));
					worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(), professions.get(i)));
					workers.add(worker);
				}
				var census = VillageMembers.census(level, village);
				helper.assertValueEqual(census.withBedAndJob(), 5, "5 Villagers with a bed and a job");
				helper.assertFalse(LevelUps.ready(village, census), "not ready without 5 quests");
				ServerPlayer starter = helper.makeMockServerPlayerInLevel();
				helper.assertValueEqual(LevelUps.start(level, village, starter), LevelUps.Start.NOT_READY, "can't start yet");
				village.questsAtLevel = 5;
				helper.assertTrue(LevelUps.ready(village, VillageMembers.census(level, village)), "ready with 5 quests");
				helper.assertValueEqual(StewardScreenSync.build(level, steward).ready(), true, "the Steward's screen offers the level-up");

				helper.assertValueEqual(LevelUps.start(level, village, starter), LevelUps.Start.STARTED, "the level-up starts");
				var raid = LevelUps.raidOf(level, village);
				helper.assertTrue(raid != null, "a vanilla raid begins");
				helper.assertValueEqual(raid.getRaidOmenLevel(), 1, "at Raid Omen I for level 2");
				helper.assertTrue(LevelUps.waves(raid) <= 3, "the first level-up raid has at most 3 waves, got " + LevelUps.waves(raid));
				helper.assertValueEqual(LevelUps.start(level, village, starter), LevelUps.Start.RAID_UNDER_WAY, "only one at a time");
				helper.assertTrue(StewardScreenSync.build(level, steward).raidActive(), "the screen shows the raid");
				// Losing (or the raid stopping) keeps everything.
				raid.stop();
			})
			.thenWaitUntil(() -> helper.assertValueEqual(villageA.get().raidId, 0, "the lost raid is noticed"))
			.thenExecute(() -> {
				Village village = villageA.get();
				helper.assertValueEqual(village.level, 1, "a lost raid doesn't level up");
				helper.assertValueEqual(village.questsAtLevel, 5, "and keeps the quests counted");

				// Winning: the next level, quests reset, Heroes get raid standing, new quests unlock.
				UUID hero = UUID.randomUUID();
				LevelUps.win(level.getServer(), village, Set.of(hero));
				helper.assertValueEqual(village.level, 2, "a won raid levels up");
				helper.assertValueEqual(village.questsAtLevel, 0, "quests count again from zero");
				helper.assertValueEqual(village.raidStanding.get(hero), LevelUps.raidStandingPerLevel() * 2, "Heroes get raid standing");
				helper.assertFalse(village.quests.isEmpty(), "the board refreshes for the new level");
				helper.assertValueEqual(StewardScreenSync.build(level, steward).needVillagers(), 10, "level 3 needs 10 Villagers");

				// Workers in a level 2 Village trade at level 2.
				Villager worker = workers.getFirst();
				VillageMembers.clearCache();
				VillageTrades.sync(level, worker);
				helper.assertValueEqual(VillageTrades.displayLevel(worker), 2, "Villagers trade at the new level");
				workers.forEach(Villager::discard);
				village.level = 1;
				village.quests.clear();
			})
			// Breaking the bell keeps the mark on the item, and the item can't be lost.
			.thenExecute(() -> level.destroyBlock(bellAbs, true))
			.thenWaitUntil(() -> helper.assertTrue(
				helper.getEntities(EntityTypes.ITEM).stream().anyMatch(i -> i.getItem().is(Items.BELL)), "the bell dropped"))
			.thenExecute(() -> {
				Village village = villageA.get();
				ItemEntity dropped = helper.getEntities(EntityTypes.ITEM).stream().filter(i -> i.getItem().is(Items.BELL)).findFirst().orElseThrow();
				ItemStack stack = dropped.getItem();
				helper.assertTrue(MarkedBells.isMarked(stack), "the dropped bell keeps its mark");
				helper.assertValueEqual(stack.get(VillageComponents.VILLAGE).id(), village.id, "it carries the same Village");
				helper.assertTrue(stack.has(DataComponents.DAMAGE_RESISTANT), "it's protected");
				helper.assertFalse(stack.canBeHurtBy(level.damageSources().inFire()), "fire can't hurt it");
				helper.assertFalse(stack.canBeHurtBy(level.damageSources().lava()), "lava can't hurt it");
				helper.assertFalse(stack.canBeHurtBy(level.damageSources().cactus()), "cactus can't hurt it");
				helper.assertFalse(stack.canBeHurtBy(level.damageSources().explosion(null, null)), "explosions can't hurt it");
				helper.assertValueEqual(dropped.getAge(), -32768, "it never despawns");

				// Out of the world, it comes back to where its Village was last claimed.
				dropped.setPos(dropped.getX(), level.getMinY() - 70, dropped.getZ());
				helper.assertTrue(MarkedBells.rescueFromVoid(dropped), "a marked bell is rescued from the void");
				helper.assertTrue(dropped.isAlive(), "and still exists");
				helper.assertTrue(dropped.blockPosition().closerThan(bellAbs, 3), "next to where the bell was");

				// Placing it somewhere new and having it claimed moves the Village.
				BlockPos moved = bellAbs.offset(0, 0, 4);
				placeMarkedBell(level, moved, stack.get(VillageComponents.VILLAGE));
				dropped.discard();
				helper.assertValueEqual(Villages.claim(level, moved), Villages.Claim.CONTINUED, "the marked bell placed elsewhere");
				helper.assertValueEqual(village.bell.pos(), moved, "the Village moves with it");
				helper.assertValueEqual(data.all().stream().filter(v -> v.id.equals(village.id)).count(), 1L, "and isn't copied");
				level.destroyBlock(moved, false);

				// Clearing it with Paper deletes the Village when the result is taken.
				CraftingInput input = CraftingInput.of(2, 1, List.of(stack.copy(), new ItemStack(Items.PAPER)));
				helper.assertTrue(ClearVillageBellRecipe.INSTANCE.matches(input, level), "a marked bell and Paper match");
				helper.assertFalse(ClearVillageBellRecipe.INSTANCE.matches(CraftingInput.of(1, 1, List.of(stack.copy())), level),
					"a bell alone doesn't");
				helper.assertFalse(ClearVillageBellRecipe.INSTANCE.matches(
					CraftingInput.of(2, 1, List.of(new ItemStack(Items.BELL), new ItemStack(Items.PAPER))), level), "an unmarked bell and Paper don't");
				ItemStack result = ClearVillageBellRecipe.INSTANCE.assemble(input);
				helper.assertFalse(MarkedBells.isMarked(result), "the result is an ordinary bell");
				helper.assertTrue(data.get(village.id) != null, "the Village survives until the result is taken");
				Player player = helper.makeMockPlayer(GameType.SURVIVAL);
				result.onCraftedBy(player, 1);
				helper.assertTrue(data.get(village.id) == null, "taking it deletes the Village");
				helper.assertFalse(result.has(VillageComponents.CLEARS_VILLAGE), "and leaves a plain bell");

				// The playtest log saw it all.
				PlaytestLog.removeListener(listener);
				for (String type : List.of("steward_assigned", "village_created", "village_moved", "village_cleared")) {
					helper.assertTrue(log.stream().anyMatch(line -> type.equals(line.get("type").getAsString())
						&& line.has("village") && line.get("village").getAsString().equals(village.id.toString())), "logged " + type);
				}

				// Clean up so nothing leaks into other tests.
				data.remove(villageB.get().id);
				level.removeBlock(farAbs, false);
				level.setChunkForced(farAbs.getX() >> 4, farAbs.getZ() >> 4, false);
				steward.discard();
			})
			.thenSucceed();
	}

	@GameTest
	public void levelUpRaidsAreShorterAtFirst(GameTestHelper helper) {
		BlockPos center = helper.absolutePos(new BlockPos(1, 1, 1));
		record Case(int level, Difficulty difficulty, int omen, int waves, String why) {
		}
		for (Case c : List.of(
			new Case(2, Difficulty.NORMAL, 1, 3, "level 2 on Normal: 3 waves, not 5"),
			new Case(2, Difficulty.HARD, 1, 3, "level 2 on Hard: 3, not 7"),
			new Case(2, Difficulty.EASY, 1, 3, "level 2 on Easy: vanilla's 3"),
			new Case(3, Difficulty.NORMAL, 2, 5, "level 3 on Normal: 5, counting the bonus wave, not 6"),
			new Case(3, Difficulty.HARD, 2, 5, "level 3 on Hard: 5, not 8"),
			new Case(3, Difficulty.EASY, 2, 4, "level 3 on Easy: vanilla's 4 is already fewer"),
			new Case(4, Difficulty.NORMAL, 3, 6, "level 4: vanilla's raid"),
			new Case(5, Difficulty.HARD, 4, 8, "level 5: vanilla's raid"))) {
			Raid raid = new Raid(center, c.difficulty());
			raid.setRaidOmenLevel(c.omen());
			LevelUps.shorten(raid, c.level());
			helper.assertValueEqual(LevelUps.waves(raid), c.waves(), c.why());
		}
		helper.succeed();
	}

	/** A Villager who has only picked out a workstation takes a free bell instead, while its Village has no Steward. */
	// Villagers look 16 blocks round for a bell, so no other test may have one that close.
	@GameTest(padding = 32)
	public void aFreeBellComesBeforeAWorkstation(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.BELL);
		helper.setBlock(new BlockPos(6, 1, 6), Blocks.COMPOSTER);
		BlockPos composter = helper.absolutePos(new BlockPos(6, 1, 6));
		Villager first = helper.spawn(EntityTypes.VILLAGER, new BlockPos(3, 1, 3));
		first.setNoAi(true);
		first.getBrain().setMemory(MemoryModuleType.POTENTIAL_JOB_SITE, GlobalPos.of(level.dimension(), composter));
		helper.assertTrue(Stewards.tryTakeBell(level, first), "he takes the bell instead of the composter");
		helper.assertTrue(Stewards.isSteward(first), "and becomes the Steward");
		helper.assertTrue(first.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE).isEmpty(), "letting go of the composter");

		Villager second = helper.spawn(EntityTypes.VILLAGER, new BlockPos(4, 1, 3));
		second.setNoAi(true);
		second.getBrain().setMemory(MemoryModuleType.POTENTIAL_JOB_SITE, GlobalPos.of(level.dimension(), composter));
		helper.assertFalse(Stewards.tryTakeBell(level, second), "the Village has its Steward: the next one keeps his workstation");
		helper.assertTrue(second.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE).isPresent(), "still heading for it");

		VillageMark mark = Villages.markAt(level, helper.absolutePos(new BlockPos(1, 1, 1)));
		if (mark != null) {
			VillageData.get(level.getServer()).remove(mark.id());
		}
		helper.succeed();
	}
}
