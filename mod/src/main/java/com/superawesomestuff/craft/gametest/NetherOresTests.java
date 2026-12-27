package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.enchanting.ModEnchantments;
import com.superawesomestuff.craft.ore.NetherOres;
import com.superawesomestuff.craft.ore.OnReachableSurface;
import com.superawesomestuff.craft.ore.OutsideStructures;
import com.superawesomestuff.craft.stronghold.ArenaPiece;
import com.superawesomestuff.craft.stronghold.NetherArena;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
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
	/** Half the width of the hollow in it. */
	private static final int HOLLOW = 3;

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

	/** Every biome has every ore, and extra of its own on surfaces. Only the nether wastes get more gold than vanilla gives them. */
	@GameTest
	public void everyBiomeHasItsVeins(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Map<ResourceKey<Biome>, Set<Block>> favours = Map.of(Biomes.BASALT_DELTAS, Set.of(NetherOres.DIAMOND), Biomes.CRIMSON_FOREST, Set.of(NetherOres.IRON, NetherOres.REDSTONE),
			Biomes.WARPED_FOREST, Set.of(NetherOres.COPPER, NetherOres.LAPIS), Biomes.SOUL_SAND_VALLEY, Set.of(NetherOres.COAL), Biomes.NETHER_WASTES, Set.of(Blocks.NETHER_GOLD_ORE));
		favours.forEach((biome, extra) -> {
			String name = biome.identifier().getPath();
			List<Holder<PlacedFeature>> ours = biomes.getOrThrow(biome).value().getGenerationSettings().features().get(GenerationStep.Decoration.FLUID_SPRINGS.ordinal()).stream().toList();
			helper.assertValueEqual(ours.size(), 2, "kinds of veins in " + name);
			for (Holder<PlacedFeature> veins : ours) {
				boolean everywhere = veins.is(SuperAwesomeCraft.id("ore_veins/everywhere"));
				helper.assertTrue(everywhere || veins.is(SuperAwesomeCraft.id("ore_veins/" + name)), name + " has its own veins, not " + veins);
				Set<Block> ores = veins.value().getFeatures().map(Holder::value).filter(OreFeature.class::isInstance).flatMap(vein -> ((OreFeature) vein).targetStates().stream())
					.map(target -> target.state().getBlock()).collect(Collectors.toSet());
				helper.assertValueEqual(ores, everywhere ? Set.copyOf(NetherOres.ALL) : extra, "ores of " + veins);
				helper.assertValueEqual(veins.value().placement().stream().anyMatch(OnReachableSurface.class::isInstance), !everywhere, veins + " is on surfaces");
				helper.assertTrue(veins.value().placement().contains(OutsideStructures.INSTANCE), veins + " keeps out of structures");
			}
		});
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

	/** Where an extra vein goes from a spot in the middle of a hollow. Empty if it finds nowhere. */
	private static List<BlockPos> surface(ServerLevel level, BlockPos middle, int seed) {
		List<BlockPos> found = new ArrayList<>();
		new OnReachableSurface(ConstantHeight.of(VerticalAnchor.absolute(middle.getY())), 8)
			.modify(new PlacementContext(level, level.getChunkSource().getGenerator(), Optional.empty()), RandomSource.create(seed), middle, found::add);
		return found;
	}

	/** A cube of netherrack with a hollow in it, and a floor of something in the hollow. */
	private static BlockPos hollow(GameTestHelper helper, Block floor) {
		BlockPos middle = fill(helper, Blocks.NETHERRACK);
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-HOLLOW, -HOLLOW, -HOLLOW), middle.offset(HOLLOW, HOLLOW, HOLLOW))) {
			helper.getLevel().setBlock(pos, (pos.getY() == middle.getY() - HOLLOW ? floor : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		return middle;
	}

	@GameTest(maxTicks = 100)
	public void extraVeinsShowWherePlayersCanGetToThem(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int shows = 0;
		for (int seed = 1; seed <= 40; seed++) {
			BlockPos middle = hollow(helper, Blocks.SOUL_SAND);
			List<BlockPos> at = surface(level, middle, seed);
			helper.assertValueEqual(at.size(), 1, "surfaces found with seed " + seed);
			vein(level, "diamond").place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), at.getFirst());
			if (ores(level, middle, NetherOres.DIAMOND).stream().anyMatch(pos -> Direction.stream().anyMatch(side -> level.isEmptyBlock(pos.relative(side))))) {
				shows++;
			}
		}
		helper.assertTrue(shows >= 38, "only " + shows + " of 40 veins show");
		for (int seed = 1; seed <= 10; seed++) {
			helper.assertTrue(surface(level, hollow(helper, Blocks.LAVA), seed).isEmpty(), "no vein over lava");
			helper.assertTrue(surface(level, fill(helper, Blocks.NETHERRACK), seed).isEmpty(), "no vein inside rock");
			BlockPos middle = fill(helper, Blocks.AIR);
			level.setBlock(middle.below(ROCK), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			helper.assertTrue(surface(level, middle.above(12), seed).isEmpty(), "no vein high above the ground");
		}
		fill(helper, Blocks.AIR);
		helper.succeed();
	}

	/** The spot in the air can have ground below it when the face it finds doesn't. */
	@GameTest(maxTicks = 100)
	public void theFaceItselfHasGroundBelowIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int besideLava = 0, inTallRoom = 0;
		for (int seed = 1; seed <= 60; seed++) {
			// Soul sand below the spot, and lava on one side of it.
			BlockPos middle = hollow(helper, Blocks.SOUL_SAND);
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(1, -HOLLOW, -HOLLOW), middle.offset(HOLLOW, -HOLLOW, HOLLOW))) {
				level.setBlock(pos, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			for (BlockPos rock : surface(level, middle, seed)) {
				helper.assertTrue(rock.getX() <= middle.getX() + 1, "a vein over lava with seed " + seed);
				besideLava++;
			}
			// The spot is 6 blocks above the floor, and the ceiling 13.
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-HOLLOW, 1 - ROCK, -HOLLOW), middle.offset(HOLLOW, ROCK - 1, HOLLOW))) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			for (BlockPos rock : surface(level, middle, seed)) {
				// A block above the floor's 8, one more for a ceiling, and the one the vein is moved up by.
				helper.assertTrue(rock.getY() <= middle.getY() - ROCK + 8 + 2, "a vein high above the ground with seed " + seed);
				inTallRoom++;
			}
		}
		helper.assertTrue(besideLava > 50 && inTallRoom > 50, "most still find a face: " + besideLava + " and " + inTallRoom + " of 60");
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
