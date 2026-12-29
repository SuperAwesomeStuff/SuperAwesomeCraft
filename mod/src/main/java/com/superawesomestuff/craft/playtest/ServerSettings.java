package com.superawesomestuff.craft.playtest;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.beacon.BeaconConfig;
import com.superawesomestuff.craft.cart.CartConfig;
import com.superawesomestuff.craft.daynight.DayNight;
import com.superawesomestuff.craft.enchanting.EnchantingRecipes;
import com.superawesomestuff.craft.grave.GraveConfig;
import com.superawesomestuff.craft.village.VillageConfig;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** What a server was running: the versions, and every rule and setting that someone or something has changed. */
final class ServerSettings {
	private record ConfigFile(String name, Supplier<String> current, Supplier<String> defaults) {
	}

	private static final List<ConfigFile> FILES = List.of(
		new ConfigFile(EnchantingRecipes.FILE_NAME, () -> EnchantingRecipes.toJson(EnchantingRecipes.current()),
			() -> EnchantingRecipes.toJson(EnchantingRecipes.defaults())),
		new ConfigFile(VillageConfig.FILE_NAME, () -> VillageConfig.toJson(VillageConfig.get()), () -> VillageConfig.toJson(VillageConfig.defaults())),
		new ConfigFile(GraveConfig.FILE_NAME, () -> GraveConfig.toJson(GraveConfig.get()), () -> GraveConfig.toJson(new GraveConfig.Settings())),
		new ConfigFile(BeaconConfig.FILE_NAME, () -> BeaconConfig.toJson(BeaconConfig.get()), () -> BeaconConfig.toJson(new BeaconConfig.Settings())),
		new ConfigFile(CartConfig.FILE_NAME, () -> CartConfig.toJson(CartConfig.get()), () -> CartConfig.toJson(new CartConfig.Settings())),
		new ConfigFile(DayNight.FILE_NAME, () -> DayNight.toJson(DayNight.get()), () -> DayNight.toJson(new DayNight.Settings()))
	);
	/** Every file has these, and neither says how the server plays. */
	private static final Set<String> IGNORED = Set.of("_readme", "version");

	private ServerSettings() {
	}

	static JsonObject describe(MinecraftServer server) {
		JsonObject data = new JsonObject();
		data.addProperty("mod_version", FabricLoader.getInstance().getModContainer(SuperAwesomeCraft.MOD_ID).orElseThrow()
			.getMetadata().getVersion().getFriendlyString());
		data.addProperty("minecraft_version", server.getServerVersion());
		data.addProperty("dedicated", server.isDedicatedServer());
		data.addProperty("difficulty", server.overworld().getDifficulty().getSerializedName());
		data.add("game_rules", changedRules(server.overworld().getGameRules()));
		JsonObject settings = new JsonObject();
		for (ConfigFile file : FILES) {
			JsonObject current = JsonParser.parseString(file.current.get()).getAsJsonObject();
			JsonObject defaults = JsonParser.parseString(file.defaults.get()).getAsJsonObject();
			IGNORED.forEach(current::remove);
			IGNORED.forEach(defaults::remove);
			JsonElement changed = changed(current, defaults);
			if (changed != null) {
				settings.add(file.name, changed);
			}
		}
		data.add("settings", settings);
		return data;
	}

	private static JsonObject changedRules(GameRules rules) {
		JsonObject changed = new JsonObject();
		rules.availableRules().sorted(java.util.Comparator.comparing(rule -> rule.getIdentifier().toString()))
			.forEach(rule -> addIfChanged(changed, rules, rule));
		return changed;
	}

	private static <T> void addIfChanged(JsonObject changed, GameRules rules, GameRule<T> rule) {
		T value = rules.get(rule);
		if (value.equals(rule.defaultValue())) {
			return;
		}
		String id = rule.getIdentifier().toString();
		switch (value) {
			case Boolean bool -> changed.addProperty(id, bool);
			case Number number -> changed.addProperty(id, number);
			default -> changed.addProperty(id, rule.serialize(value));
		}
	}

	/** The parts of {@code current} that differ from {@code defaults}, nested as they are, or null if nothing does. */
	private static @Nullable JsonElement changed(JsonElement current, JsonElement defaults) {
		if (current.equals(defaults)) {
			return null;
		}
		if (!current.isJsonObject() || !defaults.isJsonObject()) {
			return current;
		}
		JsonObject now = current.getAsJsonObject();
		JsonObject before = defaults.getAsJsonObject();
		JsonObject changed = new JsonObject();
		now.entrySet().forEach(entry -> {
			JsonElement difference = before.has(entry.getKey()) ? changed(entry.getValue(), before.get(entry.getKey())) : entry.getValue();
			if (difference != null) {
				changed.add(entry.getKey(), difference);
			}
		});
		before.keySet().stream().filter(key -> !now.has(key)).forEach(key -> changed.add(key, JsonNull.INSTANCE));
		return changed.isEmpty() ? null : changed;
	}
}
