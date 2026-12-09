package com.superawesomestuff.craft.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every loot container's per-player contents, for the whole server. A container is keyed by where it is (a block) or
 * by its UUID (a chest minecart or item frame), so nothing has to be written into the container itself.
 */
public final class PersonalLootData extends SavedData {
	/** One container: each player's own copy of its loot, and who has taken the item from a loot item frame. */
	public static final class Entry {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.OPTIONAL_CODEC.listOf()).optionalFieldOf("inventories", Map.of())
				.forGetter(e -> e.inventories),
			UUIDUtil.CODEC_LINKED_SET.optionalFieldOf("taken", Set.of()).forGetter(e -> e.taken)
		).apply(i, Entry::new));

		final Map<UUID, List<ItemStack>> inventories = new HashMap<>();
		final Set<UUID> taken = new LinkedHashSet<>();

		Entry() {
		}

		private Entry(Map<UUID, List<ItemStack>> inventories, Set<UUID> taken) {
			inventories.forEach((player, items) -> this.inventories.put(player, new ArrayList<>(items)));
			this.taken.addAll(taken);
		}
	}

	private record Stored(Map<String, Entry> entries, boolean lootrImported) {
	}

	private static final Codec<PersonalLootData> CODEC = RecordCodecBuilder.<Stored>create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, Entry.CODEC).optionalFieldOf("containers", Map.of()).forGetter(Stored::entries),
		Codec.BOOL.optionalFieldOf("lootr_imported", false).forGetter(Stored::lootrImported)
	).apply(i, Stored::new)).xmap(PersonalLootData::new, d -> new Stored(d.entries, d.lootrImported));
	// Fabric API allows a null data fix type for mod data.
	@SuppressWarnings("DataFlowIssue")
	public static final SavedDataType<PersonalLootData> TYPE = new SavedDataType<>(SuperAwesomeCraft.id("personal_loot"), PersonalLootData::new, CODEC, null);

	private final Map<String, Entry> entries = new HashMap<>();
	boolean lootrImported;

	private PersonalLootData() {
	}

	private PersonalLootData(Stored stored) {
		this.entries.putAll(stored.entries());
		this.lootrImported = stored.lootrImported();
	}

	public static PersonalLootData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	Entry entry(String key) {
		return entries.computeIfAbsent(key, k -> new Entry());
	}

	/** The player's copy of a container, or null if they haven't opened it yet. */
	public List<ItemStack> inventory(String key, UUID player) {
		Entry entry = entries.get(key);
		return entry == null ? null : entry.inventories.get(player);
	}

	void putInventory(String key, UUID player, List<ItemStack> items) {
		entry(key).inventories.put(player, items);
		setDirty();
	}

	/** Whether the player has taken the item from this loot item frame. */
	public boolean hasTaken(String key, UUID player) {
		Entry entry = entries.get(key);
		return entry != null && entry.taken.contains(player);
	}

	void markTaken(String key, UUID player) {
		entry(key).taken.add(player);
		setDirty();
	}

	/** Forgets a container that's gone (broken, or a cart destroyed). */
	void remove(String key) {
		if (entries.remove(key) != null) {
			setDirty();
		}
	}

	/** How many containers have any per-player record, for tests. */
	public int size() {
		return entries.size();
	}
}
