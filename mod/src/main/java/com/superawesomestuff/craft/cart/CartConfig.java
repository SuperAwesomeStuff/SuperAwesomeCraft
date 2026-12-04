package com.superawesomestuff.craft.cart;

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
 * The minecart settings (docs/season-1/getting-around/README.md#settings), like {@code villages.json}. The live settings come
 * from {@code config/superawesomecraft/minecarts.json}, written with these defaults the first time the game starts. The
 * server reads it on start and on {@code /reload}; a broken file keeps the previous settings. Fields missing from the
 * file keep their defaults.
 */
public final class CartConfig {
	public static final String FILE_NAME = "minecarts.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
		.setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
	private static final String README = "Minecart settings. Edit, then run /reload or restart; delete this file to get the defaults back. "
		+ "max_speed: the top speed of normal minecarts in blocks a second, 1 to 1000 (vanilla's experiment uses 8 by default). "
		+ "Classic (copper) minecarts always keep vanilla's 8.";
	public static final int VERSION = 1;

	public static final class Settings {
		public String _readme = README;
		public int version = VERSION;
		public int maxSpeed = 1000;
	}

	private static volatile Settings current = new Settings();
	private static @Nullable FileTime loadedAt;

	private CartConfig() {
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
				SuperAwesomeCraft.LOGGER.info("Wrote default minecart settings to {}", file);
			}
			Settings settings = fromJson(Files.readString(file, StandardCharsets.UTF_8));
			loadedAt = Files.getLastModifiedTime(file);
			install(settings);
		} catch (IOException | RuntimeException e) {
			SuperAwesomeCraft.LOGGER.error("Couldn't read {}; keeping the previous minecart settings", file, e);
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
		if (settings.maxSpeed < 1 || settings.maxSpeed > 1000) {
			throw new IllegalArgumentException("max_speed must be 1 to 1000");
		}
		settings._readme = README;
		return settings;
	}
}
