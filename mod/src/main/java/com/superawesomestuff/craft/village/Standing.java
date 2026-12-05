package com.superawesomestuff.craft.village;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import org.jspecify.annotations.Nullable;

/**
 * Standing: each player's score with a Village (docs/season-1/villages/README.md#standing-and-discounts). Quest and raid
 * standing is permanent. Standing from being in the Village and fighting off mobs near it is capped each day and fades
 * slowly back down, so lasting standing comes from deeds. Standing moves players up visible discount bands.
 */
public final class Standing {
	/** The most standing being here (time and kills together) can give in one day. */
	public static int dailyCap() {
		return VillageConfig.get().standing.dailyCap;
	}
	/** How close to a Village's bell counts as being in it. */
	public static final int RADIUS = 64;
	/** Minutes in a Village for one point. */

	private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;

	/**
	 * First-pass bands to tune in the playtest. Hero is reachable in a few days; Champion and Legend reward a long stay,
	 * mostly in level 4 and 5 Villages where quests pay more.
	 */
	public enum Band {
		NEWCOMER, FRIEND, TRUSTED, HERO, CHAMPION, LEGEND;

		/** The standing this band starts at (config). */
		public int from() {
			return this == NEWCOMER ? 0 : setting().from;
		}

		/** This band's discount, in percent (config). */
		public int percentOff() {
			return this == NEWCOMER ? 0 : setting().percentOff;
		}

		private VillageConfig.Band setting() {
			return VillageConfig.get().standing.bands.get(this.name().toLowerCase());
		}

		public static Band of(int standing) {
			Band band = NEWCOMER;
			for (Band b : values()) {
				if (standing >= b.from()) {
					band = b;
				}
			}
			return band;
		}

		public @Nullable Band next() {
			return this.ordinal() + 1 < values().length ? values()[this.ordinal() + 1] : null;
		}
	}

	/** Standing from being here. {@code points} fades by one a day since {@code day}, the last day anything was gained. */
	public record Presence(int points, int today, long day, int minutes) {
		public static final Codec<Presence> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("points").forGetter(Presence::points),
			Codec.INT.fieldOf("today").forGetter(Presence::today),
			Codec.LONG.fieldOf("day").forGetter(Presence::day),
			Codec.INT.optionalFieldOf("minutes", 0).forGetter(Presence::minutes)
		).apply(i, Presence::new));
		public static final Presence NONE = new Presence(0, 0, 0, 0);

		public int effective(long today) {
			return Math.max(0, this.points - (int) Math.max(0, today - this.day));
		}

		public int gainedToday(long today) {
			return this.day == today ? this.today : 0;
		}
	}

	private Standing() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					Village village = villageAround(player);
					if (village != null) {
						QuestBoard.markVisit(village, player.getUUID());
					}
				}
			}
			if (server.getTickCount() % 1200 == 0) {
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					Village village = villageAround(player);
					if (village != null) {
						tickMinute(server, village, player);
					}
				}
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Enemy && source.getEntity() instanceof ServerPlayer player) {
				Village village = villageAround(player);
				if (village != null && village.bellPos().closerThan(entity.blockPosition(), RADIUS)) {
					gainPresence(player.level().getServer(), village, player, 1, "kill");
				}
			}
		});
	}

	public static long today() {
		return Math.floorDiv(QuestBoard.clock.getAsLong(), DAY_MILLIS);
	}

	/** The Village whose bell is nearest {@code player}, within {@link #RADIUS}. */
	public static @Nullable Village villageAround(ServerPlayer player) {
		ServerLevel level = player.level();
		Village best = null;
		double bestDistance = (double) RADIUS * RADIUS;
		for (Village village : VillageData.get(level.getServer()).all()) {
			if (!village.bell.dimension().equals(level.dimension())) {
				continue;
			}
			double distance = village.bellPos().distSqr(player.blockPosition());
			if (distance <= bestDistance) {
				best = village;
				bestDistance = distance;
			}
		}
		return best;
	}

	private static void tickMinute(MinecraftServer server, Village village, ServerPlayer player) {
		Presence presence = village.presence.getOrDefault(player.getUUID(), Presence.NONE);
		int minutes = presence.minutes() + 1;
		if (minutes >= Math.max(1, VillageConfig.get().standing.minutesPerPoint)) {
			village.presence.put(player.getUUID(), new Presence(presence.points(), presence.today(), presence.day(), 0));
			gainPresence(server, village, player, 1, "time");
		} else {
			village.presence.put(player.getUUID(), new Presence(presence.points(), presence.today(), presence.day(), minutes));
			VillageData.get(server).changed();
		}
	}

	/** Adds standing from being here, up to the daily cap. Returns how much was added. */
	public static int gainPresence(MinecraftServer server, Village village, ServerPlayer player, int amount, String source) {
		UUID id = player.getUUID();
		int before = total(village, id);
		long today = today();
		Presence presence = village.presence.getOrDefault(id, Presence.NONE);
		int gainedToday = presence.gainedToday(today);
		int added = Math.min(amount, dailyCap() - gainedToday);
		if (added <= 0) {
			return 0;
		}
		village.presence.put(id, new Presence(presence.effective(today) + added, gainedToday + added, today, presence.minutes()));
		VillageData.get(server).changed();
		JsonObject data = new JsonObject();
		data.addProperty("village", village.id.toString());
		data.addProperty("source", source);
		data.addProperty("amount", added);
		PlaytestLog.event(player, "standing_gained", data);
		checkBand(server, village, id, before);
		return added;
	}

	public static int quests(Village village, UUID id) {
		return village.questStanding.getOrDefault(id, 0);
	}

	public static int raids(Village village, UUID id) {
		return village.raidStanding.getOrDefault(id, 0);
	}

	public static int presence(Village village, UUID id) {
		return village.presence.getOrDefault(id, Presence.NONE).effective(today());
	}

	public static int presenceToday(Village village, UUID id) {
		return village.presence.getOrDefault(id, Presence.NONE).gainedToday(today());
	}

	public static int total(Village village, UUID id) {
		return quests(village, id) + raids(village, id) + presence(village, id);
	}

	public static Band band(Village village, UUID id) {
		return Band.of(total(village, id));
	}

	/** Called after any standing gain: tells the player, and logs it, when they reach a new band. */
	public static void checkBand(MinecraftServer server, Village village, UUID id, int before) {
		Band old = Band.of(before);
		Band now = band(village, id);
		if (now.ordinal() <= old.ordinal()) {
			return;
		}
		ServerPlayer player = server.getPlayerList().getPlayer(id);
		if (player != null) {
			player.sendSystemMessage(Component.translatable("superawesomecraft.standing.band_reached", village.name,
				Component.translatable("superawesomecraft.standing.band." + now.name().toLowerCase()), now.percentOff()));
			JsonObject data = new JsonObject();
			data.addProperty("village", village.id.toString());
			data.addProperty("band", now.name().toLowerCase());
			PlaytestLog.event(player, "band_reached", data);
		}
	}
}
