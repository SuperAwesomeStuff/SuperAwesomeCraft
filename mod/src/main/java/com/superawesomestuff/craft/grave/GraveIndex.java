package com.superawesomestuff.craft.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every grave in the world, without its items: whose it is, where, when, and how many stacks. The items live in the
 * grave itself ({@link GraveBlockEntity}); this list is for finding graves from far away, such as the abandoned-grave
 * count on server stop now and a locate tool later. Stored with the overworld's data.
 */
public final class GraveIndex extends SavedData {
	public record Entry(UUID owner, String ownerName, GlobalPos pos, long deathMillis, int stacks) {
		public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("owner").forGetter(Entry::owner),
			Codec.STRING.fieldOf("owner_name").forGetter(Entry::ownerName),
			GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
			Codec.LONG.fieldOf("death_millis").forGetter(Entry::deathMillis),
			Codec.INT.fieldOf("stacks").forGetter(Entry::stacks)
		).apply(i, Entry::new));
	}

	public static final Codec<GraveIndex> CODEC = Entry.CODEC.listOf().xmap(GraveIndex::new, index -> List.copyOf(index.entries));
	// Fabric API allows a null data fix type for mod data.
	@SuppressWarnings("DataFlowIssue")
	public static final SavedDataType<GraveIndex> TYPE = new SavedDataType<>(SuperAwesomeCraft.id("graves"), GraveIndex::new, CODEC, null);

	private final List<Entry> entries = new ArrayList<>();

	public GraveIndex() {
	}

	private GraveIndex(List<Entry> entries) {
		this.entries.addAll(entries);
	}

	public static GraveIndex get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public List<Entry> all() {
		return List.copyOf(this.entries);
	}

	public List<Entry> of(UUID owner) {
		return this.entries.stream().filter(e -> e.owner().equals(owner)).toList();
	}

	void add(Entry entry) {
		this.entries.removeIf(e -> e.pos().equals(entry.pos()));
		this.entries.add(entry);
		this.setDirty();
	}

	void remove(ResourceKey<Level> dimension, BlockPos pos) {
		if (this.entries.removeIf(e -> e.pos().dimension().equals(dimension) && e.pos().pos().equals(pos))) {
			this.setDirty();
		}
	}
}
