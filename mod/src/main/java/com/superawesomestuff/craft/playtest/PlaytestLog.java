package com.superawesomestuff.craft.playtest;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Records how people play during a playtest, for the measures in docs/season-1/enchanting/README.md#playtest-measures
 * and the playtest dashboard. Vanilla already keeps stats and advancements per player; this adds what it can't see:
 * what gets enchanted, removed, upgraded and repaired, when gear hits 0, where people die, which ability enchantments
 * get used, what players did and where, and a regular snapshot of each player's gear and position.
 *
 * <p>Each event is one JSON line in {@code <world>/superawesomecraft/playtest/<date>.jsonl}, with the time, the player
 * and a {@code type}. Systems record through {@link #event} for one-off actions and {@link #count} for frequent ones,
 * which are summed and written by {@link Activity} with what the vanilla stats rose by. See {@link PlaytestConfig} for
 * turning it off.
 */
public final class PlaytestLog {
	private static final List<Consumer<JsonObject>> LISTENERS = new CopyOnWriteArrayList<>();
	private static final Activity ACTIVITY = new Activity();
	private static final TickTimes TICK_TIMES = new TickTimes();
	private static @Nullable JsonLinesWriter writer;
	private static PlaytestConfig config = PlaytestConfig.DEFAULTS;

	private PlaytestLog() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(PlaytestLog::start);
		// Stopped, not stopping: players are disconnected in between, and their leave events should be written.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> stop());
		ServerTickEvents.END_SERVER_TICK.register(PlaytestLog::tick);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
			if (success) {
				recordServer(server, "server_reloaded");
			}
		});
		ServerPlayerEvents.JOIN.register(player -> {
			ACTIVITY.join(player);
			event(player, "join", Snapshots.where(player));
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			event(player, "leave", Snapshots.where(player));
			writeCounts(player, player.level());
			ACTIVITY.forget(player.getUUID());
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> {
			writeCounts(player, from);
			JsonObject data = Snapshots.where(player);
			data.addProperty("from", from.dimension().identifier().toString());
			event(player, "change_dimension", data);
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				writeCounts(player, player.level());
				JsonObject data = Snapshots.where(player);
				data.addProperty("cause", source.typeHolder().unwrapKey().map(key -> key.identifier().toString()).orElse("unknown"));
				if (source.getEntity() != null) {
					data.addProperty("killer", BuiltInRegistries.ENTITY_TYPE.getKey(source.getEntity().getType()).toString());
				}
				event(player, "death", data);
			}
			if (source.getEntity() instanceof ServerPlayer killer) {
				countMonsterKill(killer, entity);
			}
		});
		NoteCommand.init();
	}

	// Recording

	/**
	 * Records one event for {@code player}. {@code data} holds the event's own fields; the time, player and type are added.
	 * Does nothing on the client.
	 */
	public static void event(Player player, String type, JsonObject data) {
		if (player.level().isClientSide()) {
			return;
		}
		JsonObject line = new JsonObject();
		line.addProperty("t", System.currentTimeMillis());
		line.addProperty("type", type);
		line.addProperty("player", player.getUUID().toString());
		line.addProperty("name", player.getPlainTextName());
		if (player instanceof ServerPlayer serverPlayer) {
			// Vanilla's own clock: it stops while singleplayer is paused, and needs no leave event after a crash.
			line.addProperty("played", serverPlayer.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)));
		}
		write(line, data);
	}

	/** Records one event that no player caused, such as a Villager taking a job. Call it on the server only. */
	public static void worldEvent(String type, JsonObject data) {
		JsonObject line = new JsonObject();
		line.addProperty("t", System.currentTimeMillis());
		line.addProperty("type", type);
		write(line, data);
	}

	private static void write(JsonObject line, JsonObject data) {
		for (var entry : data.entrySet()) {
			line.add(entry.getKey(), entry.getValue());
		}
		for (Consumer<JsonObject> listener : LISTENERS) {
			listener.accept(line);
		}
		JsonLinesWriter current = writer;
		if (current != null) {
			current.write(line);
		}
	}

	/** Adds {@code amount} to one of {@code player}'s counters, written with what they did next. Does nothing on the client. */
	public static void count(Player player, String key, int amount) {
		if (player.level().isClientSide() || amount == 0) {
			return;
		}
		ACTIVITY.count(player.getUUID(), key, amount);
	}

	/** An item as the log writes it: id, enchantments, slots, upgrades and damage. */
	public static JsonObject item(ItemStack stack) {
		return Snapshots.item(stack);
	}

	/** Records the versions, rules and settings {@code server} is running, as the world event {@code type}. */
	public static void recordServer(MinecraftServer server, String type) {
		worldEvent(type, ServerSettings.describe(server));
	}

	/** Whether events are being written to disk. */
	static boolean saving() {
		return writer != null;
	}

	/** Sends every event to {@code listener} too, whether or not the file log is on. For tests. */
	public static void addListener(Consumer<JsonObject> listener) {
		LISTENERS.add(listener);
	}

	public static void removeListener(Consumer<JsonObject> listener) {
		LISTENERS.remove(listener);
	}

	// Lifecycle

	private static void start(MinecraftServer server) {
		config = PlaytestConfig.load();
		if (config.enabled() && (server.isDedicatedServer() || config.singleplayer())) {
			writer = new JsonLinesWriter(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
				.resolve(SuperAwesomeCraft.MOD_ID).resolve("playtest").normalize());
			SuperAwesomeCraft.LOGGER.info("Playtest log on: writing to {}", writer.directory());
		}
		// Tweaks sets its world defaults on this same event, and is registered first.
		recordServer(server, "server_started");
	}

	private static void stop() {
		JsonLinesWriter current = writer;
		writer = null;
		if (current != null) {
			current.close();
		}
		ACTIVITY.clear();
		TICK_TIMES.clear();
	}

	private static void tick(MinecraftServer server) {
		int tick = server.getTickCount();
		if (tick % 20 == 0) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				String ride = rideKind(player.getVehicle());
				if (ride != null) {
					count(player, "ride_seconds_" + ride, 1);
				}
				ACTIVITY.watchIdle(player, tick);
			}
		}
		if (tick % TickTimes.WINDOW_TICKS == 0) {
			TICK_TIMES.sample(server);
		}
		int every = Math.max(1, config.snapshotMinutes()) * 60 * 20;
		if (tick % every != 0) {
			return;
		}
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		for (ServerPlayer player : players) {
			JsonObject data = Snapshots.snapshot(player);
			ACTIVITY.drainInto(player, data);
			event(player, "snapshot", data);
		}
		JsonObject performance = TICK_TIMES.drain(players.size());
		if (performance != null && !players.isEmpty()) {
			worldEvent("server_performance", performance);
		}
	}

	/** What a player is riding, for the {@code ride_seconds_*} counters, or null if nothing. */
	public static @org.jspecify.annotations.Nullable String rideKind(net.minecraft.world.entity.@org.jspecify.annotations.Nullable Entity vehicle) {
		if (vehicle == null) {
			return null;
		}
		if (com.superawesomestuff.craft.mount.MountStats.applies(vehicle)) {
			return "horse";
		}
		if (vehicle instanceof net.minecraft.world.entity.vehicle.minecart.AbstractMinecart) {
			return "minecart";
		}
		if (vehicle instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat) {
			return "boat";
		}
		return "other";
	}

	/** Writes what {@code player} did in {@code level} since the last write, if anything. */
	private static void writeCounts(ServerPlayer player, ServerLevel level) {
		JsonObject activity = new JsonObject();
		ACTIVITY.drainInto(player, activity);
		if (!activity.isEmpty()) {
			activity.addProperty("dim", level.dimension().identifier().toString());
			event(player, "counts", activity);
		}
	}

	private static void countMonsterKill(ServerPlayer killer, LivingEntity victim) {
		if (!(victim instanceof Enemy) || !(victim.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
			return;
		}
		// Leaves don't count as a roof: under a tree is still the surface. Nor does the block its feet are in, such as a path.
		boolean covered = victim.getBlockY() + 1 < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, victim.getBlockX(), victim.getBlockZ());
		count(killer, covered ? "monster_kills_covered"
			: QuestBoard.night(level) ? "monster_kills_surface_night" : "monster_kills_surface_day", 1);
	}
}
