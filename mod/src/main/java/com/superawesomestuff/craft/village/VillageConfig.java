package com.superawesomestuff.craft.village;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.serialization.MapCodec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.village.quest.QuestTemplate;
import com.superawesomestuff.craft.village.quest.QuestTemplates;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.RegistryOps;
import org.jspecify.annotations.Nullable;

/**
 * The Villages' tunable numbers (docs/season-1/villages/README.md), like {@code enchanting.json} for the enchanting
 * table. The live settings come from {@code config/superawesomecraft/villages.json}, written with these defaults the
 * first time the game starts. The server reads it on start and on {@code /reload}; a broken file keeps the previous
 * settings. Fields missing from the file keep their defaults, so an older file still loads.
 *
 * <p>{@code builder.enabled} also decides, through the {@code superawesomecraft:builder_enabled} resource condition,
 * whether the Builder's Bench recipe and job site exist, so it takes effect for those on the next {@code /reload}.
 */
public final class VillageConfig {
	public static final String FILE_NAME = "villages.json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
		.setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).serializeNulls().create();
	private static final String README = "Village settings. Edit, then run /reload or restart; delete this file to get the "
		+ "defaults back. builder.enabled turns the Builder villager, his Builder's Bench and blueprints (recipes and job site) "
		+ "on or off; existing Builders lose the job while he's off. builder.work_range: how close to a building's edge he "
		+ "must be to work on it; builder.max_blueprint_size: the longest side of a custom blueprint. prosperity.levels: what each level needs; max_waves caps the "
		+ "level-up raid's waves (0 = vanilla's). quests.templates: each quest's base amount, pay and first level; set "
		+ "enabled false to stop offering it (it leaves boards it's on). standing.bands: standing needed and percent off. "
		+ "crowding: other beds allowed within horizontal/vertical blocks of a villager's bed, then per_extra percent each, "
		+ "up to max. quests.max_per_category and max_dimension cap how many of one category and how many Nether or End "
		+ "quests the board shows. trades.market_day_minutes: how often the Market's daily demand resets (25 = one "
		+ "Minecraft day with the mod's longer daytime; 20 for vanilla's).";
	/** Bump when a default changes in a way older files should pick up (see {@link #migrate}). */
	public static final int VERSION = 5;

	/** Everything in the file. Public fields so Gson can fill them; read them through {@link #get()}. */
	public static final class Settings {
		public String _readme = README;
		/** Which defaults the file was written with. Files from before versions existed read as 1. */
		public int version = VERSION;
		public BuilderSettings builder = new BuilderSettings();
		public ProsperitySettings prosperity = new ProsperitySettings();
		public QuestSettings quests = new QuestSettings();
		public StandingSettings standing = new StandingSettings();
		public CrowdingSettings crowding = new CrowdingSettings();
		public TradeSettings trades = new TradeSettings();
		public CharterSettings charters = new CharterSettings();
	}

	public static final class BuilderSettings {
		/** The Builder villager, his bench and blueprints. On by default again from 0.2.20 (blueprints). */
		public boolean enabled = true;
		/** How often he places a block. */
		public double secondsPerBlock = 0.5;
		/** He builds while he's within this many blocks of the building's edge, and walks over when he's not resting. */
		public int workRange = 6;
		/** The biggest custom blueprint, in blocks along each side. */
		public int maxBlueprintSize = 32;
		/** Players within this many blocks see a plan's ghost. */
		public int ghostRange = 96;
	}

	public static final class ProsperitySettings {
		public List<Level> levels = new ArrayList<>(List.of(
			new Level(2, 5, 5, 0, null, 1, 3),
			new Level(3, 10, 15, 0, null, 2, 5),
			new Level(4, 16, 25, 6, "nether", 3, 0),
			new Level(5, 24, 35, 6, "end", 4, 0)));
		/** Raid standing each Hero of the Village gets for winning a level-up raid, times the level reached. */
		public int raidStandingPerLevel = 10;
	}

	/** What one level needs. {@code maxWaves} 0 means vanilla's raid. */
	public static final class Level {
		public int level;
		public int villagers;
		public int quests;
		public int dimensionQuests;
		public @Nullable String dimension;
		public int raidOmen;
		public int maxWaves;

		public Level() {
		}

		Level(int level, int villagers, int quests, int dimensionQuests, @Nullable String dimension, int raidOmen, int maxWaves) {
			this.level = level;
			this.villagers = villagers;
			this.quests = quests;
			this.dimensionQuests = dimensionQuests;
			this.dimension = dimension;
			this.raidOmen = raidOmen;
			this.maxWaves = maxWaves;
		}
	}

	public static final class QuestSettings {
		public int offers = 6;
		public int maxInProgress = 6;
		public int minCategories = 4;
		public int refreshMinutes = 60;
		public int rerollFee = 2;
		/** Each level a Village is above a quest's own adds this much of the base amount (and pay). */
		public double growthPerLevel = 0.5;
		/** The most quests of one category the board shows at once. */
		public int maxPerCategory = 2;
		/** The most Nether and End quests the board shows at once; it always has at least one once they're unlocked. */
		public int maxDimension = 2;
		/** Every quest, by id. Filled with the built-in list when the file is written. */
		public Map<String, QuestOverride> templates = new LinkedHashMap<>();
	}

	public static final class QuestOverride {
		public boolean enabled = true;
		public int amount;
		public int emeralds;
		public int minLevel;

		public QuestOverride() {
		}

		QuestOverride(QuestTemplate template) {
			this.amount = template.amount();
			this.emeralds = template.emeralds();
			this.minLevel = template.minLevel();
		}
	}

	public static final class StandingSettings {
		public Map<String, Band> bands = new LinkedHashMap<>(Map.of());
		/** The most standing being in a Village (time and kills together) can give in a day. */
		public int dailyCap = 5;
		/** Minutes in a Village for one point. */
		public int minutesPerPoint = 10;

		public StandingSettings() {
			this.bands.put("friend", new Band(20, 10));
			this.bands.put("trusted", new Band(60, 20));
			this.bands.put("hero", new Band(150, 30));
			this.bands.put("champion", new Band(400, 40));
			this.bands.put("legend", new Band(1000, 50));
		}
	}

	public static final class Band {
		public int from;
		public int percentOff;

		public Band() {
		}

		Band(int from, int percentOff) {
			this.from = from;
			this.percentOff = percentOff;
		}
	}

	public static final class CrowdingSettings {
		public int allowed = 3;
		public int perExtra = 10;
		public int max = 50;
		public int horizontal = 6;
		public int vertical = 3;
	}

	public static final class TradeSettings {
		/** Vanilla's Hero of the Village discount. */
		public boolean heroOfTheVillageDiscount = true;
		/** How often the Market's daily demand resets, in minutes of play: 20 is one Minecraft day. */
		public int marketDayMinutes = 25;
	}

	public static final class CharterSettings {
		/** Free Villager Charters each Wandering Trader hands out. */
		public int perWanderingTrader = 4;
	}

	/** The {@code superawesomecraft:builder_enabled} resource condition: true while the Builder is turned on. */
	public record BuilderEnabled() implements ResourceCondition {
		public static final ResourceConditionType<BuilderEnabled> TYPE = ResourceConditionType.create(
			SuperAwesomeCraft.id("builder_enabled"), MapCodec.unit(new BuilderEnabled()));

		@Override
		public ResourceConditionType<?> getType() {
			return TYPE;
		}

		@Override
		public boolean test(net.minecraft.core.HolderGetter.@Nullable Provider registries) {
			// Data packs load before the server's start event, so catch edits made since the last read.
			reloadIfChanged();
			return get().builder.enabled;
		}
	}

	private static volatile Settings current = defaults();
	private static @Nullable FileTime loadedAt;

	private VillageConfig() {
	}

	public static void init() {
		ResourceConditions.register(BuilderEnabled.TYPE);
		load();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> reloadIfChanged());
		ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resources) -> load());
	}

	public static Settings get() {
		return current;
	}

	/** Swaps in new settings (tests use this). Also rebuilds the live quest list. */
	public static void install(Settings settings) {
		current = settings;
		QuestTemplates.applyOverrides(settings.quests.templates);
	}

	/** The built-in settings, with every quest listed. */
	public static Settings defaults() {
		Settings settings = new Settings();
		for (QuestTemplate template : QuestTemplates.defaults()) {
			settings.quests.templates.put(template.id(), new QuestOverride(template));
		}
		return settings;
	}

	public static Path configFile() {
		return FabricLoader.getInstance().getConfigDir().resolve(SuperAwesomeCraft.MOD_ID).resolve(FILE_NAME);
	}

	/**
	 * Loads the file, writing the defaults first if it's missing. A broken file keeps the current settings. A file
	 * written by an older version is brought up to date (see {@link #migrate}) and written back.
	 */
	public static synchronized void load() {
		Path file = configFile();
		try {
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, toJson(defaults()), StandardCharsets.UTF_8);
				SuperAwesomeCraft.LOGGER.info("Wrote default village settings to {}", file);
			}
			Settings settings = fromJson(Files.readString(file, StandardCharsets.UTF_8));
			if (migrate(settings)) {
				Files.writeString(file, toJson(settings), StandardCharsets.UTF_8);
				SuperAwesomeCraft.LOGGER.info("Updated {} to the new village defaults", file);
			}
			loadedAt = Files.getLastModifiedTime(file);
			install(settings);
			SuperAwesomeCraft.LOGGER.info("Loaded village settings from {} (Builder {})", file, settings.builder.enabled ? "on" : "off");
		} catch (IOException | RuntimeException e) {
			SuperAwesomeCraft.LOGGER.error("Couldn't read {}; keeping the previous village settings", file, e);
		}
	}

	/** Loads the file again if it changed since it was last read. */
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

	/** Reads settings, filling anything missing with defaults, and checks them. Throws if they make no sense. */
	public static Settings fromJson(String json) {
		com.google.gson.JsonElement tree = com.google.gson.JsonParser.parseString(json);
		Settings settings = GSON.fromJson(tree, Settings.class);
		if (settings == null) {
			throw new IllegalArgumentException("empty file");
		}
		if (!tree.getAsJsonObject().has("version")) {
			settings.version = 1;
		}
		Settings fallback = defaults();
		if (settings.builder == null) settings.builder = fallback.builder;
		if (settings.prosperity == null) settings.prosperity = fallback.prosperity;
		if (settings.quests == null) settings.quests = fallback.quests;
		if (settings.standing == null) settings.standing = fallback.standing;
		if (settings.crowding == null) settings.crowding = fallback.crowding;
		if (settings.trades == null) settings.trades = fallback.trades;
		if (settings.charters == null) settings.charters = fallback.charters;
		if (settings.quests.templates == null) settings.quests.templates = new LinkedHashMap<>();
		// Quests added in a later build, missing from an older file, keep their built-in numbers.
		fallback.quests.templates.forEach(settings.quests.templates::putIfAbsent);
		// So do bands added later (Champion and Legend, 0.2.17).
		if (settings.standing.bands != null) {
			fallback.standing.bands.forEach(settings.standing.bands::putIfAbsent);
		}
		check(settings);
		return settings;
	}

	/**
	 * Brings settings written with older defaults up to date, changing only values still at the old default so a
	 * server's own choices stay. Returns true if anything changed. Version 2 (mod 0.2.15): level 4 needs 25 quests
	 * (was 30), level 5 35 (was 50) with 6 End quests (was 8).
	 */
	public static boolean migrate(Settings settings) {
		if (settings.version >= VERSION) {
			return false;
		}
		if (settings.version < 2) {
			Level four = settings.prosperity.levels.get(2);
			Level five = settings.prosperity.levels.get(3);
			if (four.quests == 30) four.quests = 25;
			if (five.quests == 50) five.quests = 35;
			if (five.dimensionQuests == 8) five.dimensionQuests = 6;
		}
		// Version 3 (0.2.17) only adds the Champion and Legend bands, which fromJson fills in; writing the file back shows them.
		if (settings.version < 4) {
			// 0.2.20: blueprints fix placing a building, so the Builder is back on; and he works at the site, so his
			// range is measured from the building's edge.
			if (!settings.builder.enabled) settings.builder.enabled = true;
			if (settings.builder.workRange == 48) settings.builder.workRange = 6;
		}
		if (settings.version < 5) {
			// 0.9.0: daytime is 50% longer (docs/season-1/day-and-night.md), so a Minecraft day is 25 minutes.
			if (settings.trades.marketDayMinutes == 20) settings.trades.marketDayMinutes = 25;
		}
		settings.version = VERSION;
		return true;
	}

	private static void check(Settings s) {
		List<Level> levels = s.prosperity.levels;
		if (levels == null || levels.size() != Prosperity.MAX_LEVEL - 1) {
			throw new IllegalArgumentException("prosperity.levels needs one entry for each of levels 2 to " + Prosperity.MAX_LEVEL);
		}
		for (int i = 0; i < levels.size(); i++) {
			Level level = levels.get(i);
			if (level == null || level.level != i + 2) {
				throw new IllegalArgumentException("prosperity.levels must list levels 2 to " + Prosperity.MAX_LEVEL + " in order");
			}
			if (level.dimension != null && !level.dimension.equals("nether") && !level.dimension.equals("end")) {
				throw new IllegalArgumentException("prosperity.levels dimension must be nether, end or null");
			}
		}
		int previous = 0;
		for (String band : List.of("friend", "trusted", "hero", "champion", "legend")) {
			if (s.standing.bands == null || s.standing.bands.get(band) == null) {
				throw new IllegalArgumentException("standing.bands needs " + band);
			}
			if (s.standing.bands.get(band).from <= previous) {
				throw new IllegalArgumentException("standing.bands: each band needs more standing than the one before");
			}
			previous = s.standing.bands.get(band).from;
		}
		if (s.quests.offers < 1 || s.quests.maxInProgress < 1 || s.quests.refreshMinutes < 1 || s.quests.rerollFee < 0 || s.quests.growthPerLevel < 0) {
			throw new IllegalArgumentException("quests: offers, max_in_progress and refresh_minutes must be at least 1; reroll_fee and growth_per_level at least 0");
		}
		if (s.quests.maxPerCategory < 1 || s.quests.maxDimension < 1) {
			throw new IllegalArgumentException("quests: max_per_category and max_dimension must be at least 1");
		}
		if (s.trades.marketDayMinutes < 1) {
			throw new IllegalArgumentException("trades.market_day_minutes must be at least 1");
		}
		if (s.builder.maxBlueprintSize < 1 || s.builder.workRange < 1) {
			throw new IllegalArgumentException("builder.max_blueprint_size and builder.work_range must be at least 1");
		}
		if (s.builder.secondsPerBlock <= 0) {
			throw new IllegalArgumentException("builder.seconds_per_block must be more than 0");
		}
	}
}
