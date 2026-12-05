package com.superawesomestuff.craft.village.quest;

import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.Prosperity;
import com.superawesomestuff.craft.village.Standing;
import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageConfig;
import com.superawesomestuff.craft.village.VillageData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jspecify.annotations.Nullable;

/**
 * A Village's quest board (docs/season-1/villages/README.md#quests). Quests belong to the Village: anyone can work on
 * any quest with no setup. Six fresh offers every real hour covering at least four categories, at most two of one
 * category and one or two Nether or End quests once they're unlocked, and a new quest whenever one finishes; at most six in progress; quests never expire, but anyone can pay a small fee to swap any
 * quest for a new one. Half a quest's Emeralds are paid as people contribute, half as
 * a completion bonus split by contribution. Standing from quests equals the Emeralds earned from them.
 */
public final class QuestBoard {
	/** Fresh offers at each refresh (config). */
	public static int offers() {
		return VillageConfig.get().quests.offers;
	}

	/** How many quests can be in progress at once (config). */
	public static int maxInProgress() {
		return VillageConfig.get().quests.maxInProgress;
	}

	/** How many categories each refresh covers, at least (config). */
	public static int minCategories() {
		return VillageConfig.get().quests.minCategories;
	}
	public static final int VILLAGE_RADIUS = 64;
	public static final int OUTPOST_RADIUS = 48;
	/** Real time between refreshes (config). */
	public static long refreshMillis() {
		return VillageConfig.get().quests.refreshMinutes * 60L * 1000L;
	}
	/** What swapping a quest for a new one costs, in Emeralds (config). */
	public static int rerollFee() {
		return VillageConfig.get().quests.rerollFee;
	}
	/** How far (in chunks) to look for a pillager outpost to name in a kill quest. */
	private static final int OUTPOST_SEARCH_CHUNKS = 32;
	private static final int VISIT_CHECK_TICKS = 40;

	/** Real time, swappable for tests. */
	public static LongSupplier clock = System::currentTimeMillis;

	private QuestBoard() {
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (source.getEntity() instanceof ServerPlayer player && entity.level() instanceof ServerLevel level) {
				onKill(level, entity, player);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % VISIT_CHECK_TICKS == 0) {
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					checkVisits(player);
				}
			}
		});
	}

	// The board

	public static int inProgress(Village village) {
		int count = 0;
		for (Quest quest : village.quests) {
			if (quest.started() && quest.template() != null) {
				count++;
			}
		}
		return count;
	}

	/** A quest can take contributions if it's already started, or if fewer than {@link #maxInProgress} are. */
	public static boolean canContribute(Village village, Quest quest) {
		return village.quests.contains(quest) && (quest.started() || inProgress(village) < maxInProgress());
	}

	public static @Nullable Quest find(Village village, int id) {
		for (Quest quest : village.quests) {
			if (quest.id == id) {
				return quest;
			}
		}
		return null;
	}

	/** Refreshes the board if its hour is up (or it's never been filled), and drops quests that no longer exist. */
	public static void refreshIfDue(ServerLevel level, Village village) {
		if (removeRetired(village)) {
			VillageData.get(level.getServer()).changed();
		}
		if (clock.getAsLong() >= village.nextRefresh) {
			refresh(level, village);
		}
	}

	/**
	 * Drops quests whose kind was retired from the quest list (for example ones that asked for something a Villager
	 * now sells). Their contributors keep what they were already paid. Returns true if any were dropped.
	 */
	public static boolean removeRetired(Village village) {
		return village.quests.removeIf(quest -> quest.template() == null);
	}

	/** The most quests of one category the board shows at once (config). */
	public static int maxPerCategory() {
		return VillageConfig.get().quests.maxPerCategory;
	}

	/** The most Nether and End quests the board shows at once (config). */
	public static int maxDimension() {
		return VillageConfig.get().quests.maxDimension;
	}

	/** The templates of the quests on {@code village}'s board. */
	private static List<QuestTemplate> board(Village village) {
		List<QuestTemplate> board = new ArrayList<>();
		for (Quest quest : village.quests) {
			if (quest.template() != null) {
				board.add(quest.template());
			}
		}
		return board;
	}

	/**
	 * Whether {@code template} can join {@code board} and keep the mix: at most {@link #maxPerCategory} of one category
	 * and at most {@link #maxDimension} Nether or End quests.
	 */
	public static boolean fits(QuestTemplate template, List<QuestTemplate> board) {
		if (board.stream().filter(t -> t.category() == template.category()).count() >= maxPerCategory()) {
			return false;
		}
		return template.dimension() == null || board.stream().filter(t -> t.dimension() != null).count() < maxDimension();
	}

	/** The dimension the next level needs quests from, or null. */
	private static @Nullable String wantedDimension(Village village) {
		Prosperity.Requirement next = Prosperity.next(village.level);
		return next == null ? null : next.dimension();
	}

	/**
	 * Whether the board is missing a Nether or End quest it should have: one from the dimension the next level needs,
	 * or any at all.
	 */
	private static boolean missingDimension(Village village, List<QuestTemplate> board) {
		String wanted = wantedDimension(village);
		return wanted != null ? board.stream().noneMatch(t -> wanted.equals(t.dimension())) : board.stream().noneMatch(t -> t.dimension() != null);
	}

	/**
	 * Puts Nether and End quests first in {@code pool} when the board is missing one, the next level's own dimension
	 * before the other, so the board always shows at least one once they're unlocked.
	 */
	private static void dimensionFirst(Village village, List<QuestTemplate> pool, List<QuestTemplate> board) {
		if (!missingDimension(village, board)) {
			return;
		}
		String wanted = wantedDimension(village);
		pool.sort(java.util.Comparator.comparingInt(t -> t.dimension() == null ? 2 : t.dimension().equals(wanted) ? 0 : 1));
	}

	/**
	 * Untouched offers rotate out and fresh ones come in: {@link #offers} of them, covering at least
	 * {@link #minCategories} categories, none weighted, with at most {@link #maxPerCategory} of one category. Once
	 * Nether or End quests are unlocked the board has at least one and at most {@link #maxDimension}; a Village working
	 * toward the Nether or End level gets one from that dimension.
	 */
	public static void refresh(ServerLevel level, Village village) {
		removeRetired(village);
		village.quests.removeIf(quest -> !quest.started());
		RandomSource random = level.getRandom();
		List<QuestTemplate> pool = pool(village, Set.of());
		Collections.shuffle(pool, new java.util.Random(random.nextLong()));
		List<QuestTemplate> board = board(village);
		dimensionFirst(village, pool, board);

		List<QuestTemplate> picked = new ArrayList<>();
		java.util.function.Predicate<QuestTemplate> fitsNow = t -> !picked.contains(t) && fits(t, concat(board, picked));
		if (missingDimension(village, board)) {
			pool.stream().filter(t -> t.dimension() != null).filter(fitsNow).findFirst().ifPresent(picked::add);
		}
		// One of each category first, so the board covers at least minCategories().
		List<QuestTemplate.Category> categories = new ArrayList<>(List.of(QuestTemplate.Category.values()));
		Collections.shuffle(categories, new java.util.Random(random.nextLong()));
		for (QuestTemplate.Category category : categories) {
			if (concat(board, picked).stream().anyMatch(t -> t.category() == category)) {
				continue;
			}
			pool.stream().filter(t -> t.category() == category).filter(fitsNow).findFirst().ifPresent(picked::add);
		}
		for (QuestTemplate template : pool) {
			if (picked.size() >= offers() + 2) {
				break;
			}
			if (fitsNow.test(template)) {
				picked.add(template);
			}
		}

		int added = 0;
		for (QuestTemplate template : picked) {
			if (added >= offers()) {
				break;
			}
			Quest quest = create(level, village, template);
			if (quest != null) {
				village.quests.add(quest);
				added++;
			}
		}
		village.nextRefresh = clock.getAsLong() + refreshMillis();
		VillageData.get(level.getServer()).changed();
	}

	private static List<QuestTemplate> concat(List<QuestTemplate> a, List<QuestTemplate> b) {
		List<QuestTemplate> all = new ArrayList<>(a);
		all.addAll(b);
		return all;
	}

	/** The quests the Village could be offered now: unlocked, not already on the board and not in {@code exclude}. */
	private static List<QuestTemplate> pool(Village village, Set<String> exclude) {
		List<QuestTemplate> pool = new ArrayList<>(QuestTemplates.unlocked(village.level));
		Set<String> onBoard = new HashSet<>(exclude);
		for (Quest quest : village.quests) {
			onBoard.add(quest.template);
		}
		pool.removeIf(t -> onBoard.contains(t.id()));
		return pool;
	}

	/** A new quest from {@code template}, or null if it needs an outpost and none is free. */
	private static @Nullable Quest create(ServerLevel level, Village village, QuestTemplate template) {
		GlobalPos location = null;
		if (template.place() == QuestTemplate.Place.OUTPOST) {
			location = freeOutpost(level, village);
			if (location == null) {
				return null;
			}
		} else if (template.place() == QuestTemplate.Place.VILLAGE) {
			location = village.bell;
		}
		return new Quest(village.nextQuestId++, template.id(), template.amountAt(village.level), 0, location, new java.util.HashMap<>(), new java.util.HashMap<>());
	}

	/**
	 * One fresh quest, for a slot that just opened (a quest finished or was rerolled), keeping the board's mix (see
	 * {@link #fits}). If the board has no Nether or End quest and they're unlocked, it's one of those, from the next
	 * level's dimension if it needs one. Null if no unlocked quest fits.
	 */
	public static @Nullable Quest freshQuest(ServerLevel level, Village village, Set<String> exclude) {
		List<QuestTemplate> board = board(village);
		List<QuestTemplate> pool = pool(village, exclude);
		pool.removeIf(t -> !fits(t, board));
		Collections.shuffle(pool, new java.util.Random(level.getRandom().nextLong()));
		dimensionFirst(village, pool, board);
		for (QuestTemplate template : pool) {
			Quest quest = create(level, village, template);
			if (quest != null) {
				return quest;
			}
		}
		return null;
	}

	public enum Reroll {
		REROLLED, NOT_ENOUGH_EMERALDS, NOTHING_NEW
	}

	/**
	 * Swaps any quest on the board, offered or in progress, for a fresh one, for {@link #rerollFee} Emeralds. Pay
	 * already given for contributions is kept; the completion bonus is lost. The new quest takes the old one's place.
	 */
	public static Reroll reroll(ServerLevel level, Village village, Quest quest, ServerPlayer player) {
		int index = village.quests.indexOf(quest);
		if (index < 0) {
			return Reroll.NOTHING_NEW;
		}
		int fee = rerollFee();
		if (countEmeralds(player) < fee) {
			return Reroll.NOT_ENOUGH_EMERALDS;
		}
		village.quests.remove(index);
		Quest fresh = freshQuest(level, village, Set.of(quest.template));
		if (fresh == null) {
			village.quests.add(index, quest);
			return Reroll.NOTHING_NEW;
		}
		village.quests.add(index, fresh);
		takeEmeralds(player, fee);
		JsonObject data = new JsonObject();
		data.addProperty("village", village.id.toString());
		data.addProperty("quest", quest.template);
		data.addProperty("new_quest", fresh.template);
		data.addProperty("progress", quest.progress);
		data.addProperty("amount", quest.amount);
		data.addProperty("fee", fee);
		PlaytestLog.event(player, "quest_rerolled", data);
		VillageData.get(level.getServer()).changed();
		return Reroll.REROLLED;
	}

	public static int countEmeralds(ServerPlayer player) {
		return player.getInventory().countItem(Items.EMERALD);
	}

	private static void takeEmeralds(ServerPlayer player, int count) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize() && count > 0; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(Items.EMERALD)) {
				int take = Math.min(count, stack.getCount());
				stack.shrink(take);
				count -= take;
			}
		}
		inventory.setChanged();
	}

	/** The nearest pillager outpost to the Village that no quest (on any board) names yet, or null. */
	private static @Nullable GlobalPos freeOutpost(ServerLevel villageLevel, Village village) {
		ServerLevel level = villageLevel.getServer().getLevel(village.bell.dimension());
		if (level == null || level.dimension() != Level.OVERWORLD) {
			return null;
		}
		Holder<Structure> outpost = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.PILLAGER_OUTPOST);
		Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
			.findNearestMapStructure(level, HolderSet.direct(outpost), village.bellPos(), OUTPOST_SEARCH_CHUNKS, false);
		if (found == null) {
			return null;
		}
		GlobalPos pos = GlobalPos.of(level.dimension(), found.getFirst());
		for (Village other : VillageData.get(level.getServer()).all()) {
			for (Quest quest : other.quests) {
				if (pos.equals(quest.location)) {
					return null;
				}
			}
		}
		return pos;
	}

	// Contributing

	/**
	 * Adds {@code units} of {@code player}'s work to a quest, pays their share of the contribution pool, and completes
	 * the quest if that finishes it. Returns how much was accepted.
	 */
	public static int contribute(ServerLevel level, Village village, Quest quest, ServerPlayer player, int units) {
		QuestTemplate template = quest.template();
		if (template == null || !canContribute(village, quest)) {
			return 0;
		}
		int accepted = Math.min(units, quest.remaining());
		if (accepted <= 0) {
			return 0;
		}
		UUID id = player.getUUID();
		quest.progress += accepted;
		int total = quest.contributions.merge(id, accepted, Integer::sum);
		int pool = contributionPool(quest);
		int earned = pool * total / quest.amount - quest.paid.getOrDefault(id, 0);
		if (earned > 0) {
			int before = Standing.total(village, id);
			quest.paid.merge(id, earned, Integer::sum);
			giveEmeralds(player, earned);
			village.questStanding.merge(id, earned, Integer::sum);
			Standing.checkBand(level.getServer(), village, id, before);
		}
		// Progress goes to chat: every hand-in, but kills, breeding and visits only each quarter of the way, so chat
		// isn't flooded. Finishing has its own message.
		int before = quest.progress - accepted;
		boolean quarter = before * 4 / quest.amount != quest.progress * 4 / quest.amount;
		if (quest.progress < quest.amount && (template.kind() == QuestTemplate.Kind.HAND_IN || quarter)) {
			player.sendSystemMessage(Component.translatable("superawesomecraft.quest.progress", village.name, title(template, quest), quest.progress, quest.amount));
		}

		JsonObject data = new JsonObject();
		data.addProperty("village", village.id.toString());
		data.addProperty("quest", template.id());
		data.addProperty("category", template.category().name().toLowerCase());
		data.addProperty("amount", accepted);
		data.addProperty("emeralds", Math.max(0, earned));
		PlaytestLog.event(player, "quest_contribution", data);

		if (quest.progress >= quest.amount) {
			complete(level.getServer(), village, quest);
		}
		VillageData.get(level.getServer()).changed();
		return accepted;
	}

	/**
	 * The contribution pay {@code id} would get now for handing in {@code units} more (no more than the quest still
	 * needs). The completion bonus comes on top when the quest finishes.
	 */
	public static int payFor(Quest quest, UUID id, int units) {
		if (quest.amount <= 0) {
			return 0;
		}
		int total = quest.contributions.getOrDefault(id, 0) + Math.max(0, Math.min(units, quest.remaining()));
		return Math.max(0, contributionPool(quest) * total / quest.amount - quest.paid.getOrDefault(id, 0));
	}

	public static int contributionPool(Quest quest) {
		return quest.emeralds() / 2;
	}

	public static int bonusPool(Quest quest) {
		return quest.emeralds() - contributionPool(quest);
	}

	private static void complete(MinecraftServer server, Village village, Quest quest) {
		QuestTemplate template = quest.template();
		int index = village.quests.indexOf(quest);
		village.quests.remove(quest);
		// A finished quest makes way for a new one straight away, so a busy server never runs out.
		ServerLevel level = server.getLevel(village.bell.dimension());
		Quest fresh = level == null ? null : freshQuest(level, village, Set.of(quest.template));
		if (fresh != null) {
			village.quests.add(Math.max(0, Math.min(index, village.quests.size())), fresh);
		}
		village.questsAtLevel++;
		Prosperity.Requirement next = Prosperity.next(village.level);
		if (next != null && next.dimension() != null && next.dimension().equals(template.dimension())) {
			village.dimensionQuestsAtLevel++;
		}
		int bonus = bonusPool(quest);
		UUID top = null;
		int given = 0;
		JsonObject split = new JsonObject();
		for (Map.Entry<UUID, Integer> entry : quest.contributions.entrySet()) {
			int share = bonus * entry.getValue() / quest.amount;
			given += share;
			if (top == null || entry.getValue() > quest.contributions.get(top)) {
				top = entry.getKey();
			}
			pay(server, village, entry.getKey(), share, template, quest, split);
		}
		if (top != null && bonus - given > 0) {
			pay(server, village, top, bonus - given, template, quest, split);
		}
		JsonObject data = new JsonObject();
		data.addProperty("village", village.id.toString());
		data.addProperty("quest", template.id());
		data.addProperty("category", template.category().name().toLowerCase());
		data.addProperty("bonus", bonus);
		data.add("split", split);
		PlaytestLog.worldEvent("quest_completed", data);
	}

	private static void pay(MinecraftServer server, Village village, UUID id, int emeralds, QuestTemplate template, Quest quest, JsonObject split) {
		if (emeralds <= 0) {
			return;
		}
		split.addProperty(id.toString(), (split.has(id.toString()) ? split.get(id.toString()).getAsInt() : 0) + emeralds);
		int before = Standing.total(village, id);
		village.questStanding.merge(id, emeralds, Integer::sum);
		Standing.checkBand(server, village, id, before);
		ServerPlayer player = server.getPlayerList().getPlayer(id);
		if (player != null) {
			giveEmeralds(player, emeralds);
			player.sendSystemMessage(Component.translatable("superawesomecraft.quest.completed", village.name, title(template, quest), emeralds));
		} else {
			village.owedEmeralds.merge(id, emeralds, Integer::sum);
		}
	}

	/** Pays any completion bonuses that came in while {@code player} was offline. */
	public static int collectOwed(MinecraftServer server, Village village, ServerPlayer player) {
		Integer owed = village.owedEmeralds.remove(player.getUUID());
		if (owed == null || owed <= 0) {
			return 0;
		}
		giveEmeralds(player, owed);
		player.sendSystemMessage(Component.translatable("superawesomecraft.quest.owed", village.name, owed));
		VillageData.get(server).changed();
		return owed;
	}

	/** Hands in matching items from {@code player}'s inventory, up to what the quest still needs. Returns the count. */
	public static int handIn(ServerLevel level, Village village, Quest quest, ServerPlayer player) {
		QuestTemplate template = quest.template();
		if (template == null || template.kind() != QuestTemplate.Kind.HAND_IN || !canContribute(village, quest)) {
			return 0;
		}
		int wanted = quest.remaining();
		int taken = 0;
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize() && taken < wanted; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (template.matchesItem(stack)) {
				int take = Math.min(stack.getCount(), wanted - taken);
				stack.shrink(take);
				taken += take;
			}
		}
		if (taken > 0) {
			inventory.setChanged();
			contribute(level, village, quest, player, taken);
		}
		return taken;
	}

	/** How many items in {@code player}'s inventory a hand-in quest would take. */
	public static int handInAvailable(ServerPlayer player, Quest quest) {
		QuestTemplate template = quest.template();
		if (template == null || template.kind() != QuestTemplate.Kind.HAND_IN) {
			return 0;
		}
		int count = 0;
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (template.matchesItem(stack)) {
				count += stack.getCount();
			}
		}
		return Math.min(count, quest.remaining());
	}

	public static void giveEmeralds(ServerPlayer player, int count) {
		while (count > 0) {
			int stack = Math.min(count, 64);
			ItemStack emeralds = new ItemStack(Items.EMERALD, stack);
			if (!player.getInventory().add(emeralds)) {
				player.spawnAtLocation(player.level(), emeralds);
			}
			count -= stack;
		}
	}

	public static Component title(QuestTemplate template, Quest quest) {
		String place = quest.location == null ? "" : quest.location.pos().getX() + ", " + quest.location.pos().getZ();
		return Component.translatableWithFallback(template.titleKey(), template.title(), quest.amount, place);
	}

	// Kills, breeding and visits, wherever they happen

	/** How long a visit to a Village keeps its board open to a player's remote progress. */
	public static final long RECENT_MILLIS = 7L * 24 * 60 * 60 * 1000;
	/** Places each player is standing in that have already counted for a visit quest this trip, by template id. */
	private static final Map<UUID, java.util.Set<String>> COUNTED_THIS_TRIP = new java.util.concurrent.ConcurrentHashMap<>();

	/** Records that {@code player} is at {@code village} now. */
	public static void markVisit(Village village, UUID player) {
		village.visits.put(player, clock.getAsLong());
	}

	/** Whether {@code player} has been to {@code village} in the last {@link #RECENT_MILLIS}. */
	public static boolean visitedRecently(Village village, UUID player) {
		Long last = village.visits.get(player);
		return last != null && clock.getAsLong() - last <= RECENT_MILLIS;
	}

	private record Match(Village village, Quest quest) {
	}

	/**
	 * The one quest a remote kill, breed or visit counts for: among Villages the player visited recently, the nearest one
	 * (to where it happened, other dimensions last) with a quest that matches and can take it. So one event pays once.
	 */
	private static @Nullable Match nearest(ServerLevel level, BlockPos at, ServerPlayer player, java.util.function.Predicate<Quest> matches) {
		Match best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Village village : VillageData.get(level.getServer()).all()) {
			if (!visitedRecently(village, player.getUUID())) {
				continue;
			}
			double distance = village.bell.dimension().equals(level.dimension()) ? village.bellPos().distSqr(at) : Double.MAX_VALUE / 2;
			if (distance >= bestDistance) {
				continue;
			}
			for (Quest quest : village.quests) {
				if (matches.test(quest) && canContribute(village, quest) && quest.remaining() > 0) {
					best = new Match(village, quest);
					bestDistance = distance;
					break;
				}
			}
		}
		return best;
	}

	public static void onKill(ServerLevel level, Entity killed, ServerPlayer player) {
		// Kills near a Village or an outpost are tied to that place, so they can only count there.
		for (Village village : VillageData.get(level.getServer()).all()) {
			for (Quest quest : List.copyOf(village.quests)) {
				QuestTemplate template = quest.template();
				if (template == null || template.kind() != QuestTemplate.Kind.KILL || template.place() == QuestTemplate.Place.ANYWHERE
					|| !template.matchesEntity(killed)) {
					continue;
				}
				if (inPlace(template, quest, level, killed.blockPosition())) {
					contribute(level, village, quest, player, 1);
				}
			}
		}
		// A kill anywhere counts once, for the nearest recently visited Village that wants it.
		Match match = nearest(level, killed.blockPosition(), player, quest -> {
			QuestTemplate template = quest.template();
			return template != null && template.kind() == QuestTemplate.Kind.KILL && template.place() == QuestTemplate.Place.ANYWHERE
				&& template.matchesEntity(killed);
		});
		if (match != null) {
			contribute(level, match.village(), match.quest(), player, 1);
		}
	}

	private static boolean inPlace(QuestTemplate template, Quest quest, ServerLevel level, BlockPos pos) {
		return switch (template.place()) {
			case ANYWHERE -> true;
			case VILLAGE -> quest.location != null && quest.location.dimension().equals(level.dimension())
				&& quest.location.pos().closerThan(pos, VILLAGE_RADIUS);
			case OUTPOST -> quest.location != null && quest.location.dimension().equals(level.dimension())
				&& quest.location.pos().closerThan(pos, OUTPOST_RADIUS);
		};
	}

	/** A bred animal counts once, for the nearest recently visited Village that wants it. */
	public static void onBreed(ServerLevel level, Entity child, ServerPlayer player) {
		Match match = nearest(level, child.blockPosition(), player, quest -> {
			QuestTemplate template = quest.template();
			return template != null && template.kind() == QuestTemplate.Kind.BREED && template.matchesEntity(child);
		});
		if (match != null) {
			contribute(level, match.village(), match.quest(), player, 1);
		}
	}

	/**
	 * Visit quests complete when a player stands inside the structure or biome. Each player counts once per quest, and each
	 * trip into a place counts for one Village: the nearest recently visited one with that quest. Leaving and coming back
	 * is a new trip.
	 */
	public static void checkVisits(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition();
		EnumSet<QuestTemplate.Kind> kinds = EnumSet.of(QuestTemplate.Kind.VISIT_STRUCTURE, QuestTemplate.Kind.VISIT_BIOME);
		java.util.Map<String, QuestTemplate> here = new java.util.HashMap<>();
		for (Village village : VillageData.get(level.getServer()).all()) {
			for (Quest quest : village.quests) {
				QuestTemplate template = quest.template();
				if (template == null || !kinds.contains(template.kind()) || here.containsKey(template.id())) {
					continue;
				}
				boolean there = template.kind() == QuestTemplate.Kind.VISIT_BIOME
					? template.matchesBiome(level.getBiome(pos))
					: level.structureManager().getStructureWithPieceAt(pos, template::matchesStructure).isValid();
				if (there) {
					here.put(template.id(), template);
				}
			}
		}
		countTrips(player, level, pos, here.keySet());
	}

	/**
	 * Counts the visit quests for the places {@code player} is in now ({@code here}, by template id): each place once per
	 * trip, for the nearest recently visited Village with that quest. Places they've left are forgotten, so coming back
	 * is a new trip.
	 */
	public static void countTrips(ServerPlayer player, ServerLevel level, BlockPos pos, java.util.Set<String> here) {
		java.util.Set<String> counted = COUNTED_THIS_TRIP.computeIfAbsent(player.getUUID(), id -> java.util.concurrent.ConcurrentHashMap.newKeySet());
		counted.retainAll(here);
		for (String templateId : here) {
			if (counted.contains(templateId)) {
				continue;
			}
			Match match = nearest(level, pos, player, quest -> templateId.equals(quest.template)
				&& !quest.contributions.containsKey(player.getUUID()));
			if (match != null) {
				contribute(level, match.village(), match.quest(), player, 1);
				counted.add(templateId);
			}
		}
	}
}
