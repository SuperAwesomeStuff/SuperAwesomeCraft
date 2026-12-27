package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.enchanting.ModEnchantments;
import com.superawesomestuff.craft.ore.NetherOres;
import com.superawesomestuff.craft.ore.OutsideStructures;
import com.superawesomestuff.craft.stronghold.ArenaPiece;
import com.superawesomestuff.craft.stronghold.NetherArena;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** Run with {@code ./gradlew runGametest}. Covers the Overworld's ores in the Nether (docs/season-1/nether.md). */
@SuppressWarnings("removal")
public class NetherOresTests {
	private static final Map<Block, Block> HOME = Map.of(NetherOres.COAL, Blocks.DEEPSLATE_COAL_ORE, NetherOres.IRON, Blocks.DEEPSLATE_IRON_ORE,
		NetherOres.COPPER, Blocks.DEEPSLATE_COPPER_ORE, NetherOres.REDSTONE, Blocks.DEEPSLATE_REDSTONE_ORE, NetherOres.LAPIS, Blocks.DEEPSLATE_LAPIS_ORE,
		NetherOres.DIAMOND, Blocks.DEEPSLATE_DIAMOND_ORE);
	/** Half the width of the cube the vein tests fill. */
	private static final int ROCK = 7;

	private static ItemStack pick(GameTestHelper helper, Item item, ResourceKey<Enchantment> enchantment, int level) {
		ItemStack pick = new ItemStack(item);
		pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
		return pick;
	}

	private static List<ItemStack> drops(GameTestHelper helper, Block block, ItemStack tool) {
		return Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(BlockPos.ZERO), null, null, tool);
	}

	/** Items from mining a lot of them. */
	private static int dropped(GameTestHelper helper, Block block, ItemStack tool) {
		int count = 0;
		for (int i = 0; i < 1500; i++) {
			count += drops(helper, block, tool).stream().mapToInt(ItemStack::getCount).sum();
		}
		return count;
	}

	@GameTest
	public void eachOreWorksAsItDoesAtHome(GameTestHelper helper) {
		HOME.forEach((ore, home) -> {
			String name = ore.getName().getString();
			for (Item item : List.of(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_SHOVEL)) {
				helper.assertValueEqual(new ItemStack(item).isCorrectToolForDrops(ore.defaultBlockState()), new ItemStack(item).isCorrectToolForDrops(home.defaultBlockState()), name + " mined with " + item);
			}
			List<ItemStack> silk = drops(helper, ore, pick(helper, Items.DIAMOND_PICKAXE, Enchantments.SILK_TOUCH, 1));
			helper.assertTrue(silk.size() == 1 && silk.getFirst().is(ore.asItem()), name + " drops itself with Silk Touch, not " + silk);
			for (ItemStack tool : List.of(new ItemStack(Items.IRON_PICKAXE), pick(helper, Items.IRON_PICKAXE, Enchantments.FORTUNE, 3),
				pick(helper, Items.IRON_PICKAXE, ModEnchantments.SMELTING, 1))) {
				helper.assertTrue(drops(helper, ore, tool).getFirst().is(drops(helper, home, tool).getFirst().getItem()), name + " drops what it does at home");
				double share = (double) dropped(helper, ore, tool) / dropped(helper, home, tool);
				helper.assertTrue(share > 0.9 && share < 1.1, name + " drops " + share + " times as much as at home with " + tool);
			}
			for (RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
				helper.assertTrue(cooked(helper, type, ore).is(cooked(helper, type, home).getItem()), name + " cooks into what it does at home");
			}
		});
		helper.succeed();
	}

	private static ItemStack cooked(GameTestHelper helper, RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type, Block ore) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(ore));
		return helper.getLevel().recipeAccess().getRecipeFor(type, input, helper.getLevel()).orElseThrow().value().assemble(input);
	}

	/** Other mods, and our own enchantments and quests, find ores by their tags. */
	@GameTest
	public void eachOreHasTheTagsItHasAtHome(GameTestHelper helper) {
		HOME.forEach((ore, home) -> {
			Set<Identifier> wanted = tags(home.defaultBlockState().tags()), items = tags(new ItemStack(home).tags());
			wanted.remove(Identifier.parse("c:ores_in_ground/deepslate"));
			items.remove(Identifier.parse("c:ores_in_ground/deepslate"));
			wanted.add(Identifier.parse("c:ores_in_ground/netherrack"));
			items.add(Identifier.parse("c:ores_in_ground/netherrack"));
			helper.assertValueEqual(tags(ore.defaultBlockState().tags()), wanted, ore.getName().getString() + "'s block tags");
			helper.assertValueEqual(tags(new ItemStack(ore).tags()), items, ore.getName().getString() + "'s item tags");
		});
		helper.succeed();
	}

	private static Set<Identifier> tags(Stream<? extends TagKey<?>> tags) {
		return tags.map(TagKey::location).collect(Collectors.toCollection(HashSet::new));
	}

	/** Every biome has its veins, and only the nether wastes get more gold than vanilla gives them. */
	@GameTest
	public void everyBiomeHasItsVeins(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		for (ResourceKey<Biome> biome : List.of(Biomes.BASALT_DELTAS, Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST, Biomes.SOUL_SAND_VALLEY, Biomes.NETHER_WASTES)) {
			String name = biome.identifier().getPath();
			var steps = biomes.getOrThrow(biome).value().getGenerationSettings().features();
			List<Holder<PlacedFeature>> ours = steps.get(GenerationStep.Decoration.FLUID_SPRINGS.ordinal()).stream().toList();
			helper.assertTrue(ours.size() == 1 && ours.getFirst().is(SuperAwesomeCraft.id("ore_veins/" + name)), name + " has its veins, not " + ours);
			Set<Block> ores = ours.getFirst().value().getFeatures().map(Holder::value).filter(OreFeature.class::isInstance)
				.flatMap(vein -> ((OreFeature) vein).targetStates().stream()).map(target -> target.state().getBlock()).collect(Collectors.toSet());
			helper.assertTrue(ours.getFirst().value().placement().contains(OutsideStructures.INSTANCE), name + "'s veins keep out of structures");
			helper.assertTrue(ores.containsAll(NetherOres.ALL), name + " can have every ore, not only " + ores);
			helper.assertValueEqual(ores.contains(Blocks.NETHER_GOLD_ORE), biome == Biomes.NETHER_WASTES, "more gold in " + name);
		}
		helper.succeed();
	}

	private static OreFeature vein(ServerLevel level, String ore) {
		return (OreFeature) level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(ResourceKey.create(Registries.FEATURE, SuperAwesomeCraft.id("ore_vein/" + ore))).value();
	}

	private static Set<BlockPos> ores(ServerLevel level, BlockPos middle, Block ore) {
		return BlockPos.betweenClosedStream(middle.offset(-ROCK, -ROCK, -ROCK), middle.offset(ROCK, ROCK, ROCK)).filter(pos -> level.getBlockState(pos).is(ore))
			.map(BlockPos::immutable).collect(Collectors.toSet());
	}

	private static BlockPos fill(GameTestHelper helper, Block block) {
		BlockPos middle = helper.absolutePos(new BlockPos(ROCK, ROCK + 1, ROCK));
		BlockPos.betweenClosed(middle.offset(-ROCK, -ROCK, -ROCK), middle.offset(ROCK, ROCK, ROCK)).forEach(pos -> helper.getLevel().setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS));
		return middle;
	}

	/** Soul sand valleys and the forests' floors have little netherrack showing, so veins that kept to it would hardly be seen there. */
	@GameTest(maxTicks = 100)
	public void veinsReplaceTheGroundOfEveryBiome(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (Block rock : List.of(Blocks.NETHERRACK, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.CRIMSON_NYLIUM, Blocks.WARPED_NYLIUM)) {
			BlockPos middle = fill(helper, rock);
			vein(level, "coal").place(level, level.getChunkSource().getGenerator(), RandomSource.create(1), middle);
			helper.assertTrue(ores(level, middle, NetherOres.COAL).size() >= 5, "a vein in " + rock.getName().getString());
		}
		for (Block other : List.of(Blocks.AIR, Blocks.OAK_PLANKS, Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_BRICKS, Blocks.GLOWSTONE)) {
			BlockPos middle = fill(helper, other);
			vein(level, "coal").place(level, level.getChunkSource().getGenerator(), RandomSource.create(1), middle);
			helper.assertTrue(ores(level, middle, NetherOres.COAL).isEmpty(), "no vein in " + other.getName().getString());
		}
		fill(helper, Blocks.AIR);
		helper.succeed();
	}

	/** {@link OutsideStructures} only checks that far, so a bigger vein could get into a structure. */
	@GameTest(maxTicks = 100)
	public void noVeinReachesFurtherThanTheStructureCheck(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Map<String, Block> veins = Map.of("coal", NetherOres.COAL, "iron", NetherOres.IRON, "copper", NetherOres.COPPER, "redstone", NetherOres.REDSTONE, "lapis", NetherOres.LAPIS,
			"diamond", NetherOres.DIAMOND, "gold", Blocks.NETHER_GOLD_ORE);
		veins.forEach((name, ore) -> {
			for (int seed = 1; seed <= 20; seed++) {
				BlockPos middle = fill(helper, Blocks.NETHERRACK);
				vein(level, name).place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), middle);
				int reach = ores(level, middle, ore).stream().mapToInt(pos -> pos.distChessboard(middle)).max().orElse(0);
				helper.assertTrue(reach > 0 && reach <= OutsideStructures.VEIN_REACH, name + " reaches " + reach + " with seed " + seed);
			}
		});
		fill(helper, Blocks.AIR);
		helper.succeed();
	}

	/** A Bastion's blackstone and the arena's basalt look like rock to a vein. */
	@GameTest
	public void veinsKeepOutOfStructures(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = helper.absolutePos(new BlockPos(ROCK, ROCK + 1, ROCK));
		LevelChunk chunk = level.getChunkAt(middle);
		var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).stream().filter(NetherArena.class::isInstance).findFirst().orElseThrow();
		ArenaPiece piece = new ArenaPiece(middle, 1);
		BlockPos above = middle.atY(piece.getBoundingBox().maxY() + OutsideStructures.VEIN_REACH);
		PlacementContext context = new PlacementContext(level, level.getChunkSource().getGenerator(), Optional.empty());
		ChunkPos.rangeClosed(chunk.getPos(), 1).forEach(near -> level.getChunk(near.x(), near.z()).addReferenceForStructure(arena, chunk.getPos().pack()));
		chunk.setStartForStructure(arena, new StructureStart(arena, chunk.getPos(), 0, new PiecesContainer(List.of(piece))));
		List<Boolean> with = Stream.of(middle, above, above.above()).map(pos -> OutsideStructures.INSTANCE.shouldPlace(context, level.getRandom(), pos)).toList();
		ChunkPos.rangeClosed(chunk.getPos(), 1).forEach(near -> level.getChunk(near.x(), near.z()).getReferencesForStructure(arena).clear());
		chunk.setAllStarts(Map.of());
		helper.assertValueEqual(with, List.of(false, false, true), "veins in a structure, just in reach of it, and clear of it");
		helper.assertTrue(OutsideStructures.INSTANCE.shouldPlace(context, level.getRandom(), middle), "and one in the same place without it");
		helper.succeed();
	}
}
