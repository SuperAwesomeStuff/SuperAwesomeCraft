package com.superawesomestuff.craft.enchanting;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * The Blazing Bookshelf (docs/season-1/enchanting/README.md#blazing-bookshelves): a bookshelf that also lets the enchanting
 * table make levels IV and V. The {@code enchantment_power_provider} tag makes it count as an ordinary one.
 */
public final class BlazingBookshelf {
	private static final Identifier ID = SuperAwesomeCraft.id("blazing_bookshelf");
	private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, ID);

	public static final Block BLOCK = Blocks.register(ResourceKey.create(Registries.BLOCK, ID), Block::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.CRIMSON_STEM).instrument(NoteBlockInstrument.BASS).strength(1.5F).sound(BlockSoundSets.NETHER_WOOD)
		.lightLevel(state -> 3));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
		new BlockItem(BLOCK, new Item.Properties().setId(ITEM_KEY).useBlockDescriptionPrefix()));

	private BlazingBookshelf() {
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.insertAfter(Items.BOOKSHELF, ITEM));
	}
}
