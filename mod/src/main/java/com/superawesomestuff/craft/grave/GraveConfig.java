package com.superawesomestuff.craft.grave;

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
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/**
 * The graves' settings (docs/season-1/graves/README.md#settings), like {@code villages.json}. The live settings come
 * from {@code config/superawesomecraft/graves.json}, written with these defaults the first time the game starts. The
 * server reads it on start and on {@code /reload}; a broken file keeps the previous settings. Fields missing from the
 * file keep their defaults.
 */
public final class GraveConfig {
	public static final String FILE_NAME = "graves.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
		.setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
	private static final String README = "Grave settings. Edit, then run /reload or restart; delete this file to get the defaults back. "
		+ "enabled: whether dying leaves a grave (off: items drop as in vanilla). owner_only: only the owner can open or mine a "
		+ "grave (creative players always can). restore_slots: sneak-right-click puts items back in the slots they came from "
		+ "(off: anywhere). location_in_chat: tell the owner where their grave is when they die. search_distance: how far "
		+ "from the death spot to look for room. protect_void_deaths and protect_lava_deaths: leave a grave for these deaths.";
	public static final int VERSION = 1;

	public static final class Settings {
		public String _readme = README;
		public int version = VERSION;
		public boolean enabled = true;
		public boolean ownerOnly = true;
		public boolean restoreSlots = true;
		public boolean locationInChat = true;
		public int searchDistance = 8;
		public boolean protectVoidDeaths = true;
		public boolean protectLavaDeaths = true;
	}

	private static volatile Settings current = new Settings();
	private static @Nullable FileTime loadedAt;

	private GraveConfig() {
	}

	public static void init() {
		load();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> reloadIfChanged());
		ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resources) -> load());
	}

	public static Settings get() {
		return current;
	}

	/** Swaps in new settings (tests use this). */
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
				SuperAwesomeCraft.LOGGER.info("Wrote default grave settings to {}", file);
			}
			Settings settings = fromJson(Files.readString(file, StandardCharsets.UTF_8));
			loadedAt = Files.getLastModifiedTime(file);
			install(settings);
		} catch (IOException | RuntimeException e) {
			SuperAwesomeCraft.LOGGER.error("Couldn't read {}; keeping the previous grave settings", file, e);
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
		if (settings.searchDistance < 0 || settings.searchDistance > 32) {
			throw new IllegalArgumentException("search_distance must be 0 to 32");
		}
		settings._readme = README;
		return settings;
	}
}
