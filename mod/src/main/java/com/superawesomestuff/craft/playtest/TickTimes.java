package com.superawesomestuff.craft.playtest;

import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;

/** How long ticks took since the last {@code server_performance} event, in windows of 100 ticks. */
final class TickTimes {
	/** The server's average covers this many ticks, so sampling this often neither overlaps nor skips any. */
	static final int WINDOW_TICKS = 100;
	private static final double SLOW_MS = 50;

	private double total, worst;
	private int windows, slow;

	void sample(MinecraftServer server) {
		double ms = server.getAverageTickTimeNanos() / 1_000_000.0;
		this.total += ms;
		this.worst = Math.max(this.worst, ms);
		this.windows++;
		if (ms > SLOW_MS) {
			this.slow++;
		}
	}

	/** The windows since the last call, or null if there were none. */
	@org.jspecify.annotations.Nullable JsonObject drain(int players) {
		if (this.windows == 0) {
			return null;
		}
		JsonObject data = new JsonObject();
		data.addProperty("players", players);
		data.addProperty("ms_average", round(this.total / this.windows));
		data.addProperty("ms_worst", round(this.worst));
		data.addProperty("slow_windows", this.slow);
		data.addProperty("windows", this.windows);
		clear();
		return data;
	}

	void clear() {
		this.total = 0;
		this.worst = 0;
		this.windows = 0;
		this.slow = 0;
	}

	private static double round(double ms) {
		return Math.round(ms * 100) / 100.0;
	}
}
