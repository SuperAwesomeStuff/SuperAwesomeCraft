package com.superawesomestuff.craft.playtest;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.mixin.StatsCounterAccessor;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Input;

/**
 * What each player has done since it was last written: the mod's counters, and how far their vanilla stats have risen.
 * Every write empties it, so writing on leave, death and each dimension change puts every line in one dimension.
 */
final class Activity {
	private static final int IDLE_AFTER_TICKS = 60 * 20;
	/** Clocks that run whatever the player does. */
	private static final Set<Identifier> CLOCKS = Set.of(Stats.TIME_SINCE_DEATH, Stats.TIME_SINCE_REST, Stats.TOTAL_WORLD_TIME);

	private final Map<UUID, Map<String, Integer>> counts = new ConcurrentHashMap<>();
	private final Map<UUID, Object2IntMap<Stat<?>>> baselines = new ConcurrentHashMap<>();
	private final Map<UUID, LastSeen> lastSeen = new ConcurrentHashMap<>();

	/** A player's last sign of life, and the server tick it was first seen. */
	private record LastSeen(long actionTime, float yaw, float pitch, int since) {
		boolean unchanged(LastSeen now) {
			return this.actionTime == now.actionTime && this.yaw == now.yaw && this.pitch == now.pitch;
		}
	}

	void count(UUID player, String key, int amount) {
		this.counts.computeIfAbsent(player, id -> new ConcurrentHashMap<>()).merge(key, amount, Integer::sum);
	}

	/** Stats rise from here: what a player did before joining is already written, or wasn't played with the log. */
	void join(ServerPlayer player) {
		this.baselines.put(player.getUUID(), stats(player));
		this.lastSeen.remove(player.getUUID());
	}

	/** Called once a second. Holding a key sends nothing new, so moving and turning the view also count as being there. */
	void watchIdle(ServerPlayer player, int tick) {
		LastSeen now = new LastSeen(player.getLastActionTime(), player.getYRot(), player.getXRot(), tick);
		LastSeen before = this.lastSeen.get(player.getUUID());
		if (before == null || !before.unchanged(now) || isMoving(player.getLastClientInput())) {
			this.lastSeen.put(player.getUUID(), now);
		} else if (tick - before.since >= IDLE_AFTER_TICKS) {
			count(player.getUUID(), "idle_seconds", 1);
		}
	}

	/** Whether a movement key is held. Sneak and sprint can be toggles, which stay on while the player is away. */
	private static boolean isMoving(Input keys) {
		return keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump();
	}

	/** Adds {@code counts} and {@code stats} to {@code data}, leaving out whichever is empty, and starts again from zero. */
	void drainInto(ServerPlayer player, JsonObject data) {
		Map<String, Integer> counted = this.counts.remove(player.getUUID());
		if (counted != null) {
			data.add("counts", Snapshots.counts(counted));
		}
		Object2IntMap<Stat<?>> now = stats(player);
		Object2IntMap<Stat<?>> before = this.baselines.put(player.getUUID(), now);
		if (before == null) {
			return;
		}
		Map<String, Map<String, Integer>> risen = new TreeMap<>();
		for (var entry : now.object2IntEntrySet()) {
			Stat<?> stat = entry.getKey();
			int rise = entry.getIntValue() - before.getInt(stat);
			if (rise > 0 && !CLOCKS.contains(stat.getValue())) {
				risen.computeIfAbsent(BuiltInRegistries.STAT_TYPE.getKey(stat.getType()).toString(), type -> new TreeMap<>())
					.put(id(stat), rise);
			}
		}
		if (!risen.isEmpty()) {
			JsonObject stats = new JsonObject();
			risen.forEach((type, values) -> stats.add(type, Snapshots.counts(values)));
			data.add("stats", stats);
		}
	}

	void forget(UUID player) {
		this.counts.remove(player);
		this.baselines.remove(player);
		this.lastSeen.remove(player);
	}

	void clear() {
		this.counts.clear();
		this.baselines.clear();
		this.lastSeen.clear();
	}

	private static Object2IntMap<Stat<?>> stats(ServerPlayer player) {
		return new Object2IntOpenHashMap<>(((StatsCounterAccessor) player.getStats()).superawesomecraft$stats());
	}

	private static <T> String id(Stat<T> stat) {
		return String.valueOf(stat.getType().getRegistry().getKey(stat.getValue()));
	}
}
