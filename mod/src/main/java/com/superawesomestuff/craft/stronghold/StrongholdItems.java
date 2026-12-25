package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.PushReaction;

/** The blocks and items of the Nether Stronghold: the way to it, the way through it, and what winning gives. */
public final class StrongholdItems {
	/** Explosions and pistons do nothing to it. See {@link CryingPortalBlock}. */
	public static final Block PORTAL = block("crying_obsidian_portal", CryingPortalBlock::new, BlockBehaviour.Properties.of()
		.noCollision().strength(-1, 3600000).noLootTable().sound(BlockSoundSets.GLASS).lightLevel(state -> 11).pushReaction(PushReaction.IMMOVEABLE));
	public static final Block HEAD = block("necromancer_head", NecromancerHeadBlock::new, BlockBehaviour.Properties.of()
		.strength(1).noOcclusion().pushReaction(PushReaction.POPPED));

	public static final Item HEAD_ITEM = item("necromancer_head", properties -> new BlockItem(HEAD, properties),
		new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.EPIC).fireResistant().equippableUnswappable(EquipmentSlot.HEAD));
	public static final Item SOUL_FLINT_AND_STEEL = item("soul_flint_and_steel", SoulFlintAndSteelItem::new, new Item.Properties().durability(64).repairable(Items.IRON_INGOT)
		.dispensed(SoulFlintAndSteelItem.Dispensed.KEY));
	public static final Item EYE_OF_NETHER = item("eye_of_nether", EyeOfNetherItem::new, new Item.Properties());

	private StrongholdItems() {
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, SuperAwesomeCraft.id(name)), make, properties);
	}

	private static Item item(String name, Function<Item.Properties, Item> make, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, make.apply(properties.setId(key)));
	}

	static void init() {
		SoulFlintAndSteelItem.Dispensed.init();
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.insertAfter(Items.FLINT_AND_STEEL, SOUL_FLINT_AND_STEEL);
			output.insertAfter(Items.ENDER_EYE, EYE_OF_NETHER);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.insertAfter(Items.PIGLIN_HEAD, HEAD_ITEM));
	}
}
