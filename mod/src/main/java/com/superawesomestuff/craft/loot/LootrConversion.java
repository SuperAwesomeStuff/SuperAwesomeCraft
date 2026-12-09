package com.superawesomestuff.craft.loot;

import com.mojang.serialization.DynamicOps;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Worlds that ran Lootr (the modpack's per-player loot mod until 26.4) keep working without it. As each chunk loads, its
 * Lootr chests, barrels, shulker boxes, pots and suspicious blocks become their vanilla blocks, still holding their loot
 * tables, and its Lootr chest minecarts and item frames become vanilla ones (the frames marked per player). Once, when
 * the server starts, every player's copy Lootr kept ({@code data/lootr}) is copied into {@link PersonalLootData}, so
 * nobody gets a second roll of a chest they already opened. Lootr's files are left where they are.
 */
public final class LootrConversion {
	private static final Map<String, String> BLOCKS = Map.ofEntries(
		Map.entry("lootr:chest", "minecraft:chest"),
		Map.entry("lootr:trapped_chest", "minecraft:trapped_chest"),
		Map.entry("lootr:barrel", "minecraft:barrel"),
		Map.entry("lootr:shulker_box", "minecraft:shulker_box"),
		Map.entry("lootr:inventory", "minecraft:chest"),
		Map.entry("lootr:decorated_pot", "minecraft:decorated_pot"),
		Map.entry("lootr:suspicious_sand", "minecraft:suspicious_sand"),
		Map.entry("lootr:suspicious_gravel", "minecraft:suspicious_gravel"),
		Map.entry("lootr:copper_chest", "minecraft:waxed_copper_chest"),
		Map.entry("lootr:exposed_copper_chest", "minecraft:waxed_exposed_copper_chest"),
		Map.entry("lootr:weathered_copper_chest", "minecraft:waxed_weathered_copper_chest"),
		Map.entry("lootr:oxidized_copper_chest", "minecraft:waxed_oxidized_copper_chest"),
		// Lootr's advancement trophy has no vanilla equivalent.
		Map.entry("lootr:trophy", "minecraft:air"));
	private static final Map<String, String> BLOCK_ENTITIES = Map.of(
		"lootr:chest", "minecraft:chest",
		"lootr:trapped_chest", "minecraft:trapped_chest",
		"lootr:barrel", "minecraft:barrel",
		"lootr:shulker_box", "minecraft:shulker_box",
		"lootr:inventory", "minecraft:chest",
		"lootr:decorated_pot", "minecraft:decorated_pot",
		"lootr:brushable_block", "minecraft:brushable_block");
	private static final String CART = "lootr:chest_minecart";
	private static final String FRAME = "lootr:item_frame";

	private LootrConversion() {
	}

	/** Rewrites a chunk or entity chunk as it loads, after vanilla's own upgrades. */
	public static void convert(CompoundTag tag, DataFixTypes type) {
		if (type == DataFixTypes.CHUNK) {
			convertChunk(tag);
		} else if (type == DataFixTypes.ENTITY_CHUNK) {
			convertEntities(tag.getListOrEmpty("Entities"));
		}
	}

	private static void convertChunk(CompoundTag tag) {
		for (Tag section : tag.getListOrEmpty("sections")) {
			if (section instanceof CompoundTag sectionTag) {
				for (Tag state : sectionTag.getCompoundOrEmpty("block_states").getListOrEmpty("palette")) {
					if (state instanceof CompoundTag stateTag) {
						String to = BLOCKS.get(stateTag.getStringOr("Name", ""));
						if (to != null) {
							stateTag.putString("Name", to);
							if (to.equals("minecraft:air")) {
								stateTag.remove("Properties");
							}
						}
					}
				}
			}
		}
		for (Tag blockEntity : tag.getListOrEmpty("block_entities")) {
			if (blockEntity instanceof CompoundTag blockEntityTag) {
				String to = BLOCK_ENTITIES.get(blockEntityTag.getStringOr("id", ""));
				if (to != null) {
					blockEntityTag.putString("id", to);
				}
			}
		}
	}

	private static void convertEntities(ListTag entities) {
		for (Tag entity : entities) {
			if (!(entity instanceof CompoundTag entityTag)) {
				continue;
			}
			String id = entityTag.getStringOr("id", "");
			if (id.equals(CART)) {
				entityTag.putString("id", "minecraft:chest_minecart");
			} else if (id.equals(FRAME)) {
				entityTag.putString("id", "minecraft:item_frame");
				if (!entityTag.contains("Item")) {
					entityTag.getListOrEmpty("Items").compoundStream().findFirst().ifPresent(item -> {
						CompoundTag copy = item.copy();
						copy.remove("Slot");
						entityTag.put("Item", copy);
					});
				}
				ListTag tags = entityTag.getListOrEmpty("Tags");
				tags.add(StringTag.valueOf(PersonalLoot.FRAME_TAG));
				entityTag.put("Tags", tags);
			}
			convertEntities(entityTag.getListOrEmpty("Passengers"));
		}
	}

	/** Copies Lootr's per-player inventories into ours, once per world. */
	static void importData(MinecraftServer server) {
		PersonalLootData data = PersonalLootData.get(server);
		if (data.lootrImported) {
			return;
		}
		Path folder = server.getWorldPath(LevelResource.DATA).resolve("lootr");
		if (Files.isDirectory(folder)) {
			try {
				SuperAwesomeCraft.LOGGER.info("Copied {} Lootr containers' per-player loot", importFolder(server, folder));
			} catch (IOException e) {
				SuperAwesomeCraft.LOGGER.error("Couldn't read Lootr's data in {}", folder, e);
				return;
			}
		}
		data.lootrImported = true;
		data.setDirty();
	}

	/** Copies every Lootr data file under {@code folder}; returns how many containers it found. Public for tests. */
	public static int importFolder(MinecraftServer server, Path folder) throws IOException {
		PersonalLootData data = PersonalLootData.get(server);
		DynamicOps<Tag> ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		int containers = 0;
		try (Stream<Path> files = Files.walk(folder)) {
			for (Path file : files.filter(p -> p.toString().endsWith(".dat")).toList()) {
				containers += importFile(file, data, ops);
			}
		}
		return containers;
	}

	private static int importFile(Path file, PersonalLootData data, DynamicOps<Tag> ops) {
		CompoundTag root;
		try {
			root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
		} catch (IOException e) {
			SuperAwesomeCraft.LOGGER.warn("Skipping unreadable Lootr file {}", file, e);
			return 0;
		}
		int count = 0;
		for (Tag store : root.getListOrEmpty("data")) {
			if (store instanceof CompoundTag storeTag && importStore(storeTag, data, ops)) {
				count++;
			}
		}
		return count;
	}

	private static boolean importStore(CompoundTag store, PersonalLootData data, DynamicOps<Tag> ops) {
		CompoundTag info = store.getCompoundOrEmpty("info");
		Optional<UUID> id = info.read("uuid", UUIDUtil.CODEC);
		if (id.isEmpty()) {
			return false;
		}
		String type = info.getStringOr("type", "");
		boolean entity = type.contains("minecart") || type.contains("item_frame");
		String key;
		if (entity) {
			key = "entity@" + id.get();
		} else {
			Optional<BlockPos> pos = info.read("position", BlockPos.CODEC);
			String dimension = info.getStringOr("dimension", "");
			if (pos.isEmpty() || dimension.isEmpty()) {
				return false;
			}
			key = dimension + "@" + pos.get().getX() + "," + pos.get().getY() + "," + pos.get().getZ();
		}
		CompoundTag inventories = store.getCompoundOrEmpty("inventories");
		for (String player : inventories.keySet()) {
			UUID uuid;
			try {
				uuid = UUID.fromString(player);
			} catch (IllegalArgumentException e) {
				continue;
			}
			if (type.contains("item_frame")) {
				data.markTaken(key, uuid);
				continue;
			}
			List<ItemStack> items = new ArrayList<>();
			for (Tag item : inventories.getListOrEmpty(player)) {
				items.add(ItemStack.OPTIONAL_CODEC.parse(ops, item).resultOrPartial(error ->
					SuperAwesomeCraft.LOGGER.warn("Dropping an unreadable item from Lootr's data: {}", error)).orElse(ItemStack.EMPTY));
			}
			data.putInventory(key, uuid, items);
		}
		if (type.contains("item_frame")) {
			store.read("actualOpeners", UUIDUtil.CODEC_LINKED_SET).ifPresent(openers -> openers.forEach(uuid -> data.markTaken(key, uuid)));
		}
		return true;
	}
}
