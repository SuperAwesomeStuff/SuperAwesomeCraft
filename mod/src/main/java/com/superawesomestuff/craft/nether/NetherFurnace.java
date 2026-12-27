package com.superawesomestuff.craft.nether;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The Nether furnace (docs/season-1/nether.md#the-nether-furnace): a furnace that smelts everything 1.5 times as fast. */
public final class NetherFurnace {
	private static final Identifier ID = SuperAwesomeCraft.id("nether_furnace");
	private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, ID);

	public static final Block BLOCK = Blocks.register(ResourceKey.create(Registries.BLOCK, ID), NetherFurnaceBlock::new,
		BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE).mapColor(MapColor.NETHER).sound(BlockSoundSets.NETHER_BRICKS));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY, new BlockItem(BLOCK, new Item.Properties()
		.setId(ITEM_KEY).useBlockDescriptionPrefix().component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)));
	public static final BlockEntityType<NetherFurnaceBlockEntity> BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		ID, new BlockEntityType<>(NetherFurnaceBlockEntity::new, Set.of(BLOCK)));

	private NetherFurnace() {
	}

	public static void init() {
		for (var tab : List.of(CreativeModeTabs.FUNCTIONAL_BLOCKS, CreativeModeTabs.REDSTONE_BLOCKS)) {
			CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.insertAfter(Items.FURNACE, ITEM));
		}
	}
}
