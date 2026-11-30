package com.superawesomestuff.craft.village;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.UUID;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class VillageComponents {
	/** The Village a bell carries. */
	public static final DataComponentType<VillageMark> VILLAGE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		SuperAwesomeCraft.id("village"),
		DataComponentType.<VillageMark>builder().persistent(VillageMark.CODEC).networkSynchronized(VillageMark.STREAM_CODEC).build()
	);

	/**
	 * On the result of clearing a bell: the Village to delete once the player actually takes the result. Removed as
	 * soon as it's used, so it never lingers on an item.
	 */
	public static final DataComponentType<UUID> CLEARS_VILLAGE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		SuperAwesomeCraft.id("clears_village"),
		DataComponentType.<UUID>builder().persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build()
	);

	private VillageComponents() {
	}

	public static void init() {
	}
}
