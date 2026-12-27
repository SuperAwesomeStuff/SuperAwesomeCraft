package com.superawesomestuff.craft.crate;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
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
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The crate (docs/season-1/nether.md#crates): a small Shulker box made of warped wood and a chest. It has 9 slots, keeps
 * its contents when broken, and can't go inside another crate, a Shulker box or a Bundle.
 */
public final class Crates {
	private static final Identifier ID = SuperAwesomeCraft.id("crate");
	public static final int SIZE = 9;

	public static final Block BLOCK = Blocks.register(ResourceKey.create(Registries.BLOCK, ID), CrateBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.WARPED_STEM).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(BlockSoundSets.NETHER_WOOD)
		.pushReaction(PushReaction.POPPED));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ID, new BlockItem(BLOCK, new Item.Properties()
		.setId(ResourceKey.create(Registries.ITEM, ID)).useBlockDescriptionPrefix().stacksTo(1)
		.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY).dispensed(DispenseBehaviorIds.SHULKER_BOX)) {
		@Override
		public boolean canFitInsideContainerItems() {
			return false;
		}
	});
	public static final BlockEntityType<CrateBlockEntity> BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ID,
		new BlockEntityType<>(CrateBlockEntity::new, Set.of(BLOCK)));
	public static final MenuType<ChestMenu> MENU = Registry.register(BuiltInRegistries.MENU, ID,
		new MenuType<>(CrateMenu::new, FeatureFlags.VANILLA_SET));
	public static final Identifier OPEN_STAT = Registry.register(BuiltInRegistries.CUSTOM_STAT, SuperAwesomeCraft.id("open_crate"),
		SuperAwesomeCraft.id("open_crate"));

	private Crates() {
	}

	public static void init() {
		Stats.CUSTOM.get(OPEN_STAT, StatFormatter.DEFAULT);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.insertAfter(Items.ENDER_CHEST, ITEM));
	}
}
