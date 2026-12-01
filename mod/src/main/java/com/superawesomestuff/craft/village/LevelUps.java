package com.superawesomestuff.craft.village;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.mixin.RaidAccessor;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.raid.Raid;
import org.jspecify.annotations.Nullable;

/**
 * Levelling a Village up (docs/season-1/villages/README.md#prosperity): once a level's requirements are met, any player
 * can start the level-up at a Steward. Raiders notice the Village prospering and a vanilla raid begins, at Raid Omen
 * N−1 for level N. The first two level-ups are shorter: at most {@link #maxWaves} waves, counting the bonus wave, or
 * vanilla's own count if the difficulty makes that fewer. Everything else is vanilla. Win and the Village reaches the
 * next level; lose and nothing is lost, so try again.
 */
public final class LevelUps {
	/** Raid standing per Hero of the Village, times the level reached (config). */
	public static int raidStandingPerLevel() {
		return VillageConfig.get().prosperity.raidStandingPerLevel;
	}
	private static final int CHECK_TICKS = 10;
	private static final int ANNOUNCE_RADIUS = 160;

	public enum Start {
		STARTED, NOT_READY, MAX_LEVEL, RAID_UNDER_WAY, NO_RAIDS_HERE
	}

	private LevelUps() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % CHECK_TICKS == 0) {
				for (Village village : VillageData.get(server).all()) {
					if (village.raidId > 0) {
						check(server, village);
					}
				}
			}
		});
	}

	/** Whether {@code village} meets everything the next level needs except the raid. */
	public static boolean ready(Village village, VillageMembers.Census census) {
		Prosperity.Requirement next = Prosperity.next(village.level);
		return next != null
			&& census.withBedAndJob() >= next.villagers()
			&& village.questsAtLevel >= next.quests()
			&& village.dimensionQuestsAtLevel >= next.dimensionQuests();
	}

	/** Starts the level-up raid if the Village is ready. */
	public static Start start(ServerLevel level, Village village, ServerPlayer player) {
		Prosperity.Requirement next = Prosperity.next(village.level);
		if (next == null) {
			return Start.MAX_LEVEL;
		}
		if (village.raidId > 0 || level.getRaidAt(village.bellPos()) != null) {
			return Start.RAID_UNDER_WAY;
		}
		if (!ready(village, VillageMembers.census(level, village))) {
			return Start.NOT_READY;
		}
		Raid raid = level.getRaids().createOrExtendRaid(player, village.bellPos());
		if (raid == null) {
			return Start.NO_RAIDS_HERE;
		}
		raid.setRaidOmenLevel(next.raidOmen());
		shorten(raid, next.level());
		village.raidId = level.getRaids().getId(raid).orElse(0);
		VillageData.get(level.getServer()).changed();
		announce(level.getServer(), village, Component.translatable("superawesomecraft.village.raid_started", village.name, next.level()));
		JsonObject data = Villages.describe(village);
		data.addProperty("to_level", next.level());
		data.addProperty("raid_omen", next.raidOmen());
		data.addProperty("waves", waves(raid));
		PlaytestLog.event(player, "level_up_started", data);
		return Start.STARTED;
	}

	/** The most waves the raid to reach {@code level} has, counting the bonus wave (config: 3 for level 2, 5 for level 3), or {@link Integer#MAX_VALUE} for vanilla's. */
	public static int maxWaves(int level) {
		Prosperity.Requirement requirement = Prosperity.next(level - 1);
		return requirement == null ? Integer.MAX_VALUE : requirement.maxWaves();
	}

	/** How many waves vanilla would give {@code raid}: its groups, plus the bonus wave above Raid Omen I. */
	public static int waves(Raid raid) {
		return ((RaidAccessor) raid).superawesomecraft$numGroups() + (raid.getRaidOmenLevel() > 1 ? 1 : 0);
	}

	/** Cuts a new level-up raid down to {@link #maxWaves}, keeping the bonus wave if it has one. Never adds waves. */
	public static void shorten(Raid raid, int level) {
		int extra = waves(raid) - maxWaves(level);
		if (extra > 0) {
			RaidAccessor accessor = (RaidAccessor) raid;
			accessor.superawesomecraft$setNumGroups(accessor.superawesomecraft$numGroups() - extra);
		}
	}

	private static void check(MinecraftServer server, Village village) {
		ServerLevel level = server.getLevel(village.bell.dimension());
		if (level == null) {
			return;
		}
		Raid raid = level.getRaids().get(village.raidId);
		if (raid == null) {
			lose(server, village);
		} else if (raid.isVictory()) {
			win(server, village, ((RaidAccessor) raid).superawesomecraft$heroes());
		} else if (raid.isLoss() || raid.isStopped()) {
			lose(server, village);
		}
	}

	/** The level-up raid was won: the Village reaches the next level. */
	public static void win(MinecraftServer server, Village village, Set<UUID> heroes) {
		village.raidId = 0;
		if (village.level >= Prosperity.MAX_LEVEL) {
			return;
		}
		village.level++;
		village.questsAtLevel = 0;
		village.dimensionQuestsAtLevel = 0;
		for (UUID hero : heroes) {
			int before = Standing.total(village, hero);
			village.raidStanding.merge(hero, raidStandingPerLevel() * village.level, Integer::sum);
			Standing.checkBand(server, village, hero, before);
		}
		VillageMembers.clearCache();
		ServerLevel level = server.getLevel(village.bell.dimension());
		if (level != null) {
			// New quests unlock at the new level: untouched offers make way for them.
			QuestBoard.refresh(level, village);
		}
		VillageData.get(server).changed();
		announce(server, village, Component.translatable("superawesomecraft.village.level_up", village.name, village.level));
		announce(server, village, Component.translatable("superawesomecraft.village.level_up_trades", newTrades(village.level)));
		JsonObject data = Villages.describe(village);
		data.addProperty("heroes", heroes.size());
		PlaytestLog.worldEvent("raid_won", data);
	}

	/** How many trades Villagers gain at {@code level}, across every profession. */
	public static int newTrades(int level) {
		int count = 0;
		for (var entries : com.superawesomestuff.craft.village.trade.Catalogue.all().values()) {
			count += (int) entries.stream().filter(e -> e.level() == level).count();
		}
		return count;
	}

	/** The level-up raid was lost (or stopped): nothing is lost, and the Village can try again. */
	public static void lose(MinecraftServer server, Village village) {
		village.raidId = 0;
		VillageData.get(server).changed();
		announce(server, village, Component.translatable("superawesomecraft.village.raid_lost", village.name));
		PlaytestLog.worldEvent("raid_lost", Villages.describe(village));
	}

	private static void announce(MinecraftServer server, Village village, Component message) {
		ServerLevel level = server.getLevel(village.bell.dimension());
		if (level == null) {
			return;
		}
		for (ServerPlayer player : level.getPlayers(p -> p.blockPosition().closerThan(village.bellPos(), ANNOUNCE_RADIUS))) {
			player.sendSystemMessage(message);
		}
	}

	public static @Nullable Raid raidOf(ServerLevel level, Village village) {
		return village.raidId > 0 ? level.getRaids().get(village.raidId) : null;
	}
}
