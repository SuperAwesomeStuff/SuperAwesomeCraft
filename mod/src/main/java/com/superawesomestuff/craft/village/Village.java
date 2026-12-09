package com.superawesomestuff.craft.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.village.quest.Quest;
import com.superawesomestuff.craft.village.trade.Market;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;

/**
 * One Village's record. It belongs to the Village's marked bell: {@link #bell} is where that bell was last claimed by a
 * Steward, which is where the Village is. See docs/season-1/villages/README.md.
 */
public final class Village {
	private static final Codec<Map<UUID, Integer>> PLAYER_INTS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT);

	/** The first 16 fields (a record codec's most); {@link #CODEC} adds the rest. */
	private static final com.mojang.serialization.MapCodec<Village> BASE = RecordCodecBuilder.mapCodec(i -> i.group(
		UUIDUtil.CODEC.fieldOf("id").forGetter(v -> v.id),
		Codec.STRING.fieldOf("name").forGetter(v -> v.name),
		GlobalPos.CODEC.fieldOf("bell").forGetter(v -> v.bell),
		Codec.INT.optionalFieldOf("level", 1).forGetter(v -> v.level),
		Codec.INT.optionalFieldOf("quests_at_level", 0).forGetter(v -> v.questsAtLevel),
		Codec.INT.optionalFieldOf("dimension_quests_at_level", 0).forGetter(v -> v.dimensionQuestsAtLevel),
		Quest.CODEC.listOf().optionalFieldOf("quests", List.of()).forGetter(v -> v.quests),
		Codec.LONG.optionalFieldOf("next_refresh", 0L).forGetter(v -> v.nextRefresh),
		Codec.INT.optionalFieldOf("next_quest_id", 1).forGetter(v -> v.nextQuestId),
		PLAYER_INTS.optionalFieldOf("owed_emeralds", Map.of()).forGetter(v -> v.owedEmeralds),
		PLAYER_INTS.optionalFieldOf("quest_standing", Map.of()).forGetter(v -> v.questStanding),
		Codec.INT.optionalFieldOf("raid_id", 0).forGetter(v -> v.raidId),
		PLAYER_INTS.optionalFieldOf("raid_standing", Map.of()).forGetter(v -> v.raidStanding),
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, Standing.Presence.CODEC).optionalFieldOf("presence", Map.of()).forGetter(v -> v.presence),
		Market.Sales.CODEC.optionalFieldOf("market", Market.Sales.empty()).forGetter(v -> v.market),
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).optionalFieldOf("visits", Map.of()).forGetter(v -> v.visits)
	).apply(i, Village::new));
	public static final Codec<Village> CODEC = Codec.mapPair(BASE, Codec.STRING.listOf().optionalFieldOf("recent_quests", List.of()))
		.xmap(pair -> {
			pair.getFirst().recentQuests.addAll(pair.getSecond());
			return pair.getFirst();
		}, (Village village) -> com.mojang.datafixers.util.Pair.of(village, List.copyOf(village.recentQuests)))
		.codec();

	public final UUID id;
	public String name;
	public GlobalPos bell;
	/** Prosperity, 1 to {@link Prosperity#MAX_LEVEL}. */
	public int level;
	/** Quests completed since the Village reached its current level. */
	public int questsAtLevel;
	/** Of those, quests from the dimension the next level needs (Nether for level 4, End for level 5). */
	public int dimensionQuestsAtLevel;
	/** The board: fresh offers and quests in progress. */
	public final List<Quest> quests;
	/** When the board next refreshes, in real time (milliseconds since 1970). 0 means it hasn't been filled yet. */
	public long nextRefresh;
	public int nextQuestId;
	/** Completion bonuses waiting for players who were offline, paid when they next visit a Steward. */
	public final Map<UUID, Integer> owedEmeralds;
	/** Standing earned from quests (permanent), per player. */
	public final Map<UUID, Integer> questStanding;
	/** The level-up raid under way (vanilla's raid id), or 0. */
	public int raidId;
	/** Standing earned by helping win level-up raids (permanent), per player. */
	public final Map<UUID, Integer> raidStanding;
	/** Standing from being here (capped daily, fading), per player. */
	public final Map<UUID, Standing.Presence> presence;
	/** What the Village has bought today, for daily demand. */
	public Market.Sales market;
	/** When each player was last here (within 64 blocks of the bell, or at a Steward), in real time. Remote quest progress only counts for Villages visited recently. */
	public final Map<UUID, Long> visits;
	/** The quest kinds finished most recently, oldest first, which the board holds back for a while (0.9.0). */
	public final List<String> recentQuests = new ArrayList<>();

	public Village(UUID id, String name, GlobalPos bell, int level, int questsAtLevel) {
		this(id, name, bell, level, questsAtLevel, 0, List.of(), 0L, 1, Map.of(), Map.of(), 0, Map.of(), Map.of(), Market.Sales.empty(), Map.of());
	}

	private Village(UUID id, String name, GlobalPos bell, int level, int questsAtLevel, int dimensionQuestsAtLevel, List<Quest> quests,
		long nextRefresh, int nextQuestId, Map<UUID, Integer> owedEmeralds, Map<UUID, Integer> questStanding, int raidId,
		Map<UUID, Integer> raidStanding, Map<UUID, Standing.Presence> presence, Market.Sales market, Map<UUID, Long> visits) {
		this.id = id;
		this.name = name;
		this.bell = bell;
		this.level = level;
		this.questsAtLevel = questsAtLevel;
		this.dimensionQuestsAtLevel = dimensionQuestsAtLevel;
		this.quests = new ArrayList<>(quests);
		this.nextRefresh = nextRefresh;
		this.nextQuestId = nextQuestId;
		this.owedEmeralds = new HashMap<>(owedEmeralds);
		this.questStanding = new HashMap<>(questStanding);
		this.raidId = raidId;
		this.raidStanding = new HashMap<>(raidStanding);
		this.presence = new HashMap<>(presence);
		this.market = market;
		this.visits = new HashMap<>(visits);
	}

	public VillageMark mark() {
		return new VillageMark(this.id, this.name);
	}

	public BlockPos bellPos() {
		return this.bell.pos();
	}
}
