package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.enchanting.ModEnchantments;
import com.superawesomestuff.craft.ore.NetherOres;
import com.superawesomestuff.craft.ore.OreVein;
import com.superawesomestuff.craft.stronghold.ArenaPiece;
import com.superawesomestuff.craft.stronghold.NetherArena;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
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
import net.minecraft.util.valueproviders.ConstantInt;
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
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** Run with {@code ./gradlew runGametest}. Covers the Overworld's ores in the Nether (docs/season-1/nether.md). */
@SuppressWarnings("removal")
public class NetherOresTests {
	private static final Map<Block, Block> HOME = Map.of(NetherOres.COAL, Blocks.DEEPSLATE_COAL_ORE, NetherOres.IRON, Blocks.DEEPSLATE_IRON_ORE,
		NetherOres.COPPER, Blocks.DEEPSLATE_COPPER_ORE, NetherOres.REDSTONE, Blocks.DEEPSLATE_REDSTONE_ORE, NetherOres.LAPIS, Blocks.DEEPSLATE_LAPIS_ORE,
		NetherOres.DIAMOND, Blocks.DEEPSLATE_DIAMOND_ORE);
	/** Half the width of the block of netherrack that the vein tests hollow out, and of the hollow. */
	private static final int ROCK = 7, HOLLOW = 3;
	private static final int GROUND = 8;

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

	private static Set<Identifier> tags(java.util.stream.Stream<? extends TagKey<?>> tags) {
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
			Set<Block> ores = ours.getFirst().value().getFeatures().map(Holder::value).filter(OreVein.class::isInstance).map(vein -> ((OreVein) vein).ore().getBlock()).collect(Collectors.toSet());
			helper.assertTrue(ores.containsAll(NetherOres.ALL), name + " can have every ore, not only " + ores);
			helper.assertValueEqual(ores.contains(Blocks.NETHER_GOLD_ORE), biome == Biomes.NETHER_WASTES, "more gold in " + name);
		}
		helper.succeed();
	}

	/** Netherrack with a hollow in it, in the middle of a chunk. Returns the middle of the hollow. */
	private static BlockPos hollow(GameTestHelper helper) {
		BlockPos middle = helper.absolutePos(new BlockPos(ROCK, ROCK + 1, ROCK));
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ROCK, -ROCK, -ROCK), middle.offset(ROCK, ROCK, ROCK))) {
			boolean open = pos.distChessboard(middle) <= HOLLOW;
			helper.getLevel().setBlockAndUpdate(pos, (open ? Blocks.AIR : Blocks.NETHERRACK).defaultBlockState());
		}
		return middle;
	}

	private static boolean place(ServerLevel level, BlockPos at, int blocks, int seed) {
		return new OreVein(NetherOres.DIAMOND.defaultBlockState(), ConstantInt.of(blocks), ConstantHeight.of(VerticalAnchor.absolute(at.getY())), GROUND)
			.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), at);
	}

	private static Set<BlockPos> ores(ServerLevel level, BlockPos middle) {
		return BlockPos.betweenClosedStream(middle.offset(-ROCK, -ROCK, -ROCK), middle.offset(ROCK, ROCK, ROCK)).filter(pos -> level.getBlockState(pos).is(NetherOres.DIAMOND))
			.map(BlockPos::immutable).collect(Collectors.toSet());
	}

	@GameTest(maxTicks = 100)
	public void aVeinShowsOnTheWallInOnePiece(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int seed = 1; seed <= 10; seed++) {
			BlockPos middle = hollow(helper);
			// Quartz and planks in the walls stay.
			Set<BlockPos> kept = Set.of(middle.offset(HOLLOW + 1, 0, 0), middle.offset(-HOLLOW - 1, 0, 0), middle.offset(0, HOLLOW + 1, 0));
			kept.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.NETHER_QUARTZ_ORE.defaultBlockState()));
			BlockPos planks = middle.offset(0, 0, HOLLOW + 1);
			level.setBlockAndUpdate(planks, Blocks.OAK_PLANKS.defaultBlockState());

			helper.assertTrue(place(level, middle, 40, seed), "a vein with seed " + seed);
			Set<BlockPos> ores = ores(level, middle);
			helper.assertValueEqual(ores.size(), 40, "blocks in the vein with seed " + seed);
			long open = ores.stream().filter(pos -> Direction.stream().anyMatch(side -> level.isEmptyBlock(pos.relative(side)))).count();
			helper.assertTrue(open >= 10, "only " + open + " blocks show with seed " + seed);
			helper.assertTrue(ores.stream().noneMatch(pos -> pos.distChessboard(middle) <= HOLLOW), "nothing hangs in the air");
			helper.assertTrue(kept.stream().allMatch(pos -> level.getBlockState(pos).is(Blocks.NETHER_QUARTZ_ORE)) && level.getBlockState(planks).is(Blocks.OAK_PLANKS), "it only replaces rock");

			Set<BlockPos> joined = new HashSet<>(Set.of(ores.iterator().next()));
			ArrayDeque<BlockPos> next = new ArrayDeque<>(joined);
			while (!next.isEmpty()) {
				BlockPos pos = next.poll();
				Direction.stream().map(pos::relative).filter(ores::contains).filter(joined::add).forEach(next::add);
			}
			helper.assertValueEqual(joined.size(), 40, "blocks joined together with seed " + seed);
		}
		helper.assertFalse(place(level, middleOfRock(helper), 40, 1), "none from inside rock");
		helper.succeed();
	}

	/** Nobody should need a bridge or a tower for one vein. */
	@GameTest(maxTicks = 100)
	public void veinsNeedGroundNearby(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = hollow(helper);
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-HOLLOW, -HOLLOW, -HOLLOW), middle.offset(HOLLOW, -HOLLOW, HOLLOW))) {
			level.setBlock(pos, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		for (int seed = 1; seed <= 10; seed++) {
			helper.assertFalse(place(level, middle, 40, seed), "a vein over lava with seed " + seed);
		}
		helper.assertTrue(place(level, hollow(helper), 40, 1), "a vein over rock");
		helper.succeed();
	}

	private static BlockPos middleOfRock(GameTestHelper helper) {
		BlockPos middle = hollow(helper);
		return middle.offset(HOLLOW + 2, 0, HOLLOW + 2);
	}

	/** A Bastion's blackstone and the arena's basalt look like rock to a vein. */
	@GameTest(maxTicks = 100)
	public void veinsKeepOutOfStructures(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = hollow(helper);
		LevelChunk chunk = level.getChunkAt(middle);
		var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).stream().filter(NetherArena.class::isInstance).findFirst().orElseThrow();
		ChunkPos.rangeClosed(chunk.getPos(), 1).forEach(near -> level.getChunk(near.x(), near.z()).addReferenceForStructure(arena, chunk.getPos().pack()));
		chunk.setStartForStructure(arena, new StructureStart(arena, chunk.getPos(), 0, new PiecesContainer(List.of(new ArenaPiece(middle, 1)))));
		boolean placed = place(level, middle, 40, 1);
		ChunkPos.rangeClosed(chunk.getPos(), 1).forEach(near -> level.getChunk(near.x(), near.z()).getReferencesForStructure(arena).clear());
		chunk.setAllStarts(Map.of());
		helper.assertTrue(!placed && ores(level, middle).isEmpty(), "no vein inside a structure");
		helper.assertTrue(place(level, middle, 40, 1), "and one in the same place without it");
		helper.succeed();
	}
}
