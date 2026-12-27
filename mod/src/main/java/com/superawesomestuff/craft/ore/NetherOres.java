package com.superawesomestuff.craft.ore;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;

/**
 * The Overworld's ores in the Nether (docs/season-1/nether.md). Their looks and data come from {@code tools/ores/build.py}. Where
 * and how big the veins are is data too: {@code worldgen/feature/ore_vein/} and {@code worldgen/placed_feature/ore_veins/}.
 */
public final class NetherOres {
	public static final Block COAL = ore("coal", Block::new, ore());
	public static final Block IRON = ore("iron", Block::new, ore());
	public static final Block COPPER = ore("copper", Block::new, ore());
	public static final Block REDSTONE = ore("redstone", properties -> new RedStoneOreBlock(ConstantInt.of(0), properties),
		ore().randomTicks().lightLevel(state -> state.getValue(RedStoneOreBlock.LIT) ? 9 : 0));
	public static final Block LAPIS = ore("lapis", Block::new, ore());
	public static final Block DIAMOND = ore("diamond", Block::new, ore());
	public static final List<Block> ALL = List.of(COAL, IRON, COPPER, REDSTONE, LAPIS, DIAMOND);

	private NetherOres() {
	}

	private static BlockBehaviour.Properties ore() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.NETHER).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(3, 3)
			.sound(BlockSoundSets.NETHER_GOLD_ORE);
	}

	private static Block ore(String name, Function<BlockBehaviour.Properties, Block> make, BlockBehaviour.Properties properties) {
		String id = "nether_" + name + "_ore";
		Block block = Blocks.register(ResourceKey.create(Registries.BLOCK, SuperAwesomeCraft.id(id)), make, properties);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id(id));
		Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
		return block;
	}

	public static void init() {
		Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, SuperAwesomeCraft.id("outside_structures"), OutsideStructures.CODEC);
		Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, SuperAwesomeCraft.id("on_reachable_surface"), OnReachableSurface.CODEC);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS)
			.register(output -> output.insertAfter(Items.NETHER_QUARTZ_ORE, ALL.toArray(Block[]::new)));
		for (ResourceKey<Biome> biome : List.of(Biomes.BASALT_DELTAS, Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST, Biomes.SOUL_SAND_VALLEY, Biomes.NETHER_WASTES)) {
			// A step of their own, which vanilla leaves empty in the Nether. It comes after vanilla's ores, and adding to vanilla's own
			// step would change the random numbers of everything in it, so Ancient Debris, quartz and gold would all move.
			for (String veins : List.of("everywhere", biome.identifier().getPath())) {
				BiomeModifications.addFeature(BiomeSelectors.includeByKey(biome), GenerationStep.Decoration.FLUID_SPRINGS,
					ResourceKey.create(Registries.PLACED_FEATURE, SuperAwesomeCraft.id("ore_veins/" + veins)));
			}
		}
	}
}
