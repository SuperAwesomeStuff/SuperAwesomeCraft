package com.superawesomestuff.craft.daynight;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.jspecify.annotations.Nullable;

/**
 * A longer day (docs/season-1/day-and-night.md): the Overworld's daytime runs slower than vanilla's by
 * {@link Settings#dayLength}, so with the default 1.5 the day lasts 15 minutes instead of 10 and the night stays 10
 * (Terraria's 15 and 9, near enough). Since sleep no longer skips the night, the extra daylight is time to build and
 * explore. Done with vanilla's own clock rate, which reaches clients too, so the sun moves smoothly. Daytime is the
 * clock's first half (sunrise to sunset, 0 to 12,000 ticks of the 24,000).
 */
public final class DayNight {
	public static final String FILE_NAME = "day-and-night.json";
	/** Ticks in a whole day, and the first tick of the night. */
	public static final long DAY_TICKS = 24_000L, SUNSET = 12_000L;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
		.setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
	private static final String README = "Day and night settings. Edit, then run /reload or restart; delete this file to get the defaults back. "
		+ "day_length: how many times longer daytime lasts than vanilla's 10 minutes, 1 to 4 (1 is vanilla, 1.5 makes it 15). "
		+ "The night is never changed. Whether sleeping skips the night is the vanilla players_sleeping_percentage game rule "
		+ "(this mod sets it to 101, so it doesn't, once per world).";
	public static final int VERSION = 1;

	public static final class Settings {
		public String _readme = README;
		public int version = VERSION;
		public double dayLength = 1.5;
	}

	private static volatile Settings current = new Settings();
	private static @Nullable FileTime loadedAt;

	private DayNight() {
	}

	public static void init() {
		load();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> reloadIfChanged());
		ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resources) -> load());
		ServerTickEvents.END_SERVER_TICK.register(DayNight::tick);
	}

	/** The clock rate for the Overworld at {@code timeOfDay}: slower by day, vanilla by night. */
	public static float rateAt(long timeOfDay) {
		return Math.floorMod(timeOfDay, DAY_TICKS) < SUNSET ? (float) (1.0 / current.dayLength) : 1.0F;
	}

	/** Keeps the Overworld clock's rate matched to day or night. Changes it only at sunrise and sunset. */
	public static void tick(MinecraftServer server) {
		ServerClockManager clocks = server.clockManager();
		Holder<WorldClock> overworld = server.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
		ServerClockManager.ServerClockInstance clock = clocks.getInstance(overworld);
		float rate = rateAt(clock.totalTicks());
		if (Math.abs(clock.rate() - rate) > 1e-6F) {
			clocks.setRate(overworld, rate);
		}
	}

	public static Settings get() {
		return current;
	}

	public static void install(Settings settings) {
		current = settings;
	}

	public static Path configFile() {
		return FabricLoader.getInstance().getConfigDir().resolve(SuperAwesomeCraft.MOD_ID).resolve(FILE_NAME);
	}

	public static synchronized void load() {
		Path file = configFile();
		try {
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, toJson(new Settings()), StandardCharsets.UTF_8);
				SuperAwesomeCraft.LOGGER.info("Wrote default day and night settings to {}", file);
			}
			install(fromJson(Files.readString(file, StandardCharsets.UTF_8)));
			loadedAt = Files.getLastModifiedTime(file);
		} catch (IOException | RuntimeException e) {
			SuperAwesomeCraft.LOGGER.error("Couldn't read {}; keeping the previous day and night settings", file, e);
		}
	}

	public static synchronized void reloadIfChanged() {
		try {
			Path file = configFile();
			if (Files.notExists(file) || !Files.getLastModifiedTime(file).equals(loadedAt)) {
				load();
			}
		} catch (IOException e) {
			SuperAwesomeCraft.LOGGER.error("Couldn't check {}", configFile(), e);
		}
	}

	public static String toJson(Settings settings) {
		return GSON.toJson(settings);
	}

	/** Reads settings, filling anything missing with defaults. Throws if they make no sense. */
	public static Settings fromJson(String json) {
		Settings settings = GSON.fromJson(json, Settings.class);
		if (settings == null) {
			throw new IllegalArgumentException("empty file");
		}
		if (!(settings.dayLength >= 1 && settings.dayLength <= 4)) {
			throw new IllegalArgumentException("day_length must be 1 to 4");
		}
		settings._readme = README;
		return settings;
	}
}
