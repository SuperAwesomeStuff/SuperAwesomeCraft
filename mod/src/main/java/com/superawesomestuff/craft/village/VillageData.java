package com.superawesomestuff.craft.village;

import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/** Every Village's record, stored with the overworld's data (one list for the whole world, every dimension). */
public final class VillageData extends SavedData {
	public static final Codec<VillageData> CODEC = Village.CODEC.listOf().xmap(VillageData::new, d -> List.copyOf(d.villages.values()));
	// Fabric API allows a null data fix type for mod data.
	@SuppressWarnings("DataFlowIssue")
	public static final SavedDataType<VillageData> TYPE = new SavedDataType<>(SuperAwesomeCraft.id("villages"), VillageData::new, CODEC, null);

	private final Map<UUID, Village> villages = new LinkedHashMap<>();

	public VillageData() {
	}

	private VillageData(List<Village> villages) {
		villages.forEach(v -> this.villages.put(v.id, v));
	}

	public static VillageData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public @Nullable Village get(UUID id) {
		return this.villages.get(id);
	}

	public Collection<Village> all() {
		return this.villages.values();
	}

	public void add(Village village) {
		this.villages.put(village.id, village);
		this.setDirty();
	}

	public @Nullable Village remove(UUID id) {
		Village removed = this.villages.remove(id);
		if (removed != null) {
			this.setDirty();
		}
		return removed;
	}

	public void changed() {
		this.setDirty();
	}
}
