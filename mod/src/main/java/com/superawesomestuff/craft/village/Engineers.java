package com.superawesomestuff.craft.village;

import com.google.common.collect.ImmutableSet;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Blocks;

/**
 * The Engineer: a new Villager type that sells redstone, split off the Cleric so both menus stay short
 * (docs/season-1/villages/README.md#trades). His job block is vanilla's Crafter, which otherwise works exactly as
 * before.
 */
public final class Engineers {
	public static final ResourceKey<VillagerProfession> KEY = ResourceKey.create(Registries.VILLAGER_PROFESSION, SuperAwesomeCraft.id("engineer"));
	public static final ResourceKey<PoiType> POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, SuperAwesomeCraft.id("engineer"));

	private Engineers() {
	}

	public static void init() {
		PoiTypes.register(POI, ImmutableSet.copyOf(Blocks.CRAFTER.getStateDefinition().getPossibleStates()), 1, 1);
		Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, KEY, new VillagerProfession(
			Component.translatable("entity.superawesomecraft.villager.engineer"),
			poi -> poi.is(POI),
			poi -> poi.is(POI),
			ImmutableSet.of(),
			ImmutableSet.of(),
			SoundEvents.VILLAGER_WORK_TOOLSMITH,
			new Int2ObjectOpenHashMap<>()
		));
	}
}
