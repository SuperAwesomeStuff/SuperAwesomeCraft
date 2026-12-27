package com.superawesomestuff.craft.tweaks;

import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerRecipeBook;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Small tweaks the group always played with as Vanilla Tweaks data packs, built into the mod (docs/season-1/tweaks.md).
 * The data-only ones live in resources: endermen can't pick up blocks, shulkers drop two shells, the dragon drops an Elytra
 * and its egg every time, players drop their heads when killed by a player, tools are effective on more blocks, and the
 * stonecutter strips logs. This class does the rest: every recipe is unlocked, sleeping doesn't skip the night and Phantoms
 * are off (set once per world), mobs can drop their heads (the More Mob Heads tables), items thrown into a water cauldron turn concrete
 * powder into concrete and dirt into mud. Ghast fireballs and fast leaf decay are mixins.
 */
public final class Tweaks {
	private static final String MORE_MOB_HEADS = "more_mob_heads";
	private static Map<Item, Item> cauldron = Map.of();

	private Tweaks() {
	}

	public static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> unlockRecipes(handler.player));
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> server.getPlayerList().getPlayers().forEach(Tweaks::unlockRecipes));
		ServerLifecycleEvents.SERVER_STARTED.register(Tweaks::applyWorldDefaults);
		EntitySleepEvents.START_SLEEPING.register((entity, pos) -> {
			// Only worth saying when a sleeper can skip the night; by default nights can't be skipped (docs/season-1/day-and-night.md).
			if (entity instanceof ServerPlayer player && player.level().getGameRules().get(GameRules.PLAYERS_SLEEPING_PERCENTAGE) <= 100) {
				player.level().getServer().getPlayerList().broadcastSystemMessage(
					Component.translatable("superawesomecraft.tweaks.sleeping", player.getDisplayName()), false);
			}
		});
		// Registered before Beheading's drop hook, so Beheading sees a head that already dropped and doesn't add another.
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> mobHead(table, context, drops));
	}

	/**
	 * Every recipe in the recipe book, as the "unlock all recipes" pack did. The game compares each recipe it gives with every
	 * advancement still waiting for one, which stops the server for a tenth of a second, so those advancements are finished first.
	 */
	public static void unlockRecipes(ServerPlayer player) {
		ServerRecipeBook book = player.getRecipeBook();
		List<RecipeHolder<?>> locked = player.level().getServer().getRecipeManager().getRecipes().stream()
			.filter(recipe -> !book.contains(recipe.id()) && !recipe.value().isSpecial()).toList();
		Set<ResourceKey<Recipe<?>>> ids = locked.stream().map(RecipeHolder::id).collect(Collectors.toSet());
		// While the book has them, the advancements don't give them again one at a time.
		ids.forEach(book::add);
		var waiting = player.getAdvancements().getTriggerMapForType(CriteriaTriggers.RECIPE_UNLOCKED);
		if (waiting != null) {
			List.copyOf(waiting.entrySet()).stream()
				.filter(entry -> entry.getValue().player().isEmpty() && entry.getValue().recipes().stream().anyMatch(recipe -> recipe.unwrapKey().filter(ids::contains).isPresent()))
				.map(Map.Entry::getKey).toList()
				.forEach(criterion -> player.getAdvancements().award(criterion.advancement(), criterion.criterion()));
		}
		ids.forEach(book::remove);
		player.awardRecipes(locked);
	}

	/** The item a water cauldron turns {@code item} into, or null. */
	public static Item cauldronResult(Item item) {
		if (cauldron.isEmpty()) {
			java.util.HashMap<Item, Item> map = new java.util.HashMap<>();
			for (Block block : BuiltInRegistries.BLOCK) {
				if (block instanceof ConcretePowderBlock powder) {
					Identifier id = BuiltInRegistries.BLOCK.getKey(powder);
					Item concrete = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath().replace("_concrete_powder", "_concrete")));
					if (concrete != Items.AIR) {
						map.put(powder.asItem(), concrete);
					}
				}
			}
			map.put(Items.DIRT, Items.MUD);
			map.put(Items.COARSE_DIRT, Items.MUD);
			map.put(Items.ROOTED_DIRT, Items.MUD);
			cauldron = Map.copyOf(map);
		}
		return cauldron.get(item);
	}

	/** A player's kill rolls the mob's head table (each has its own small chance), as the More Mob Heads pack did. */
	private static void mobHead(Holder<LootTable> table, LootContext context, List<ItemStack> drops) {
		Entity victim = context.getOptional(LootContextParams.THIS_ENTITY);
		if (victim == null || !(context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof Player)) {
			return;
		}
		Optional<ResourceKey<LootTable>> own = victim.getType().getDefaultLootTable();
		if (own.isEmpty() || !table.unwrapKey().map(own.get()::equals).orElse(false)) {
			return;
		}
		Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
		LootTable heads = context.getLevel().getServer().reloadableRegistries().getLootTable(
			ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath(MORE_MOB_HEADS, "entities/" + type.getPath())));
		if (heads != LootTable.EMPTY) {
			List<ItemStack> rolled = new ArrayList<>();
			heads.getRandomItems(context, rolled::add);
			drops.addAll(rolled);
		}
	}

	/** The sleep rule that means nobody can skip the night: more than 100% of players would have to sleep. */
	public static final int NO_NIGHT_SKIP = 101;

	/**
	 * World defaults, set once when the mod first runs on a world so a server can change them after. Version 1 let one
	 * sleeper skip the night; version 2 (0.9.0) stops sleep skipping the night, and moves worlds still on version 1's
	 * value to it; version 3 (0.9.1) turns Phantoms off, since nights can no longer be slept away (docs/season-1/tweaks.md).
	 */
	public static void applyWorldDefaults(MinecraftServer server) {
		Defaults defaults = server.overworld().getDataStorage().computeIfAbsent(Defaults.TYPE);
		GameRules rules = server.overworld().getGameRules();
		if (defaults.version < 2) {
			if (defaults.version == 0 || rules.get(GameRules.PLAYERS_SLEEPING_PERCENTAGE) == 0) {
				rules.set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, NO_NIGHT_SKIP, server);
			}
			defaults.version = 2;
			defaults.setDirty();
		}
		if (defaults.version < 3) {
			rules.set(GameRules.SPAWN_PHANTOMS, false, server);
			defaults.version = 3;
			defaults.setDirty();
		}
	}

	/** The newest world defaults version. */
	public static final int DEFAULTS_VERSION = 3;

	/** Whether the world defaults have been set on this world. */
	public static final class Defaults extends SavedData {
		/** Saved as a version number; worlds from before 0.9.0 saved a flag, which reads as version 1. */
		public static final Codec<Defaults> CODEC = Codec.withAlternative(Codec.INT, Codec.BOOL.xmap(applied -> applied ? 1 : 0, version -> version > 0))
			.xmap(Defaults::new, d -> d.version);
		@SuppressWarnings("DataFlowIssue")
		public static final SavedDataType<Defaults> TYPE = new SavedDataType<>(SuperAwesomeCraft.id("world_defaults"), Defaults::new, CODEC, null);
		public int version;

		public Defaults() {
		}

		private Defaults(int version) {
			this.version = version;
		}
	}
}
