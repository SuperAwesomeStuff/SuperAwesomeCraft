package com.superawesomestuff.craft.beacon;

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
 * The beacon settings (docs/season-1/beacons/README.md#settings), like {@code villages.json}. The live settings come
 * from {@code config/superawesomecraft/beacons.json}, written with these defaults the first time the game starts. The
 * server reads it on start and on {@code /reload}; a broken file keeps the previous settings. Fields missing from the
 * file keep their defaults.
 */
public final class BeaconConfig {
	public static final String FILE_NAME = "beacons.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
		.setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
	private static final String README = "Beacon settings. Edit, then run /reload or restart; delete this file to get the defaults back. "
		+ "block_power: the power each pyramid block gives (block id to power; any other beacon base block gives 1). "
		+ "base_range: the range in blocks with no power left over. step_cost: the power each extra effect or level costs "
		+ "(the first effect at level I is free). max_layers: the most pyramid layers counted, 1 to 10.";
	public static final int VERSION = 1;

	public static final class Settings {
		public String _readme = README;
		public int version = VERSION;
		public java.util.Map<String, Integer> blockPower = defaultPower();
		public int baseRange = 20;
		public int stepCost = 100;
		public int maxLayers = 6;
	}

	private static java.util.Map<String, Integer> defaultPower() {
		java.util.Map<String, Integer> power = new java.util.LinkedHashMap<>();
		for (net.minecraft.world.level.block.Block copper : net.minecraft.world.level.block.Blocks.COPPER_BLOCK.asList()) {
			power.put(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(copper).toString(), 1);
		}
		power.put("minecraft:iron_block", 1);
		power.put("minecraft:gold_block", 2);
		power.put("minecraft:emerald_block", 4);
		power.put("minecraft:diamond_block", 8);
		power.put("minecraft:netherite_block", 32);
		return power;
	}

	private static volatile Settings current = new Settings();
	private static @Nullable FileTime loadedAt;

	private BeaconConfig() {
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
				SuperAwesomeCraft.LOGGER.info("Wrote default beacon settings to {}", file);
			}
			Settings settings = fromJson(Files.readString(file, StandardCharsets.UTF_8));
			loadedAt = Files.getLastModifiedTime(file);
			install(settings);
		} catch (IOException | RuntimeException e) {
			SuperAwesomeCraft.LOGGER.error("Couldn't read {}; keeping the previous beacon settings", file, e);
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
		if (settings.blockPower == null) {
			settings.blockPower = defaultPower();
		}
		for (var entry : settings.blockPower.entrySet()) {
			if (entry.getValue() == null || entry.getValue() < 0 || entry.getValue() > 10000) {
				throw new IllegalArgumentException("block_power for " + entry.getKey() + " must be 0 to 10000");
			}
		}
		if (settings.baseRange < 0 || settings.baseRange > 10000) {
			throw new IllegalArgumentException("base_range must be 0 to 10000");
		}
		if (settings.stepCost < 1 || settings.stepCost > 10000) {
			throw new IllegalArgumentException("step_cost must be 1 to 10000");
		}
		if (settings.maxLayers < 1 || settings.maxLayers > 10) {
			throw new IllegalArgumentException("max_layers must be 1 to 10");
		}
		settings._readme = README;
		return settings;
	}
}
