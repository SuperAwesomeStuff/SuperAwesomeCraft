package com.superawesomestuff.craft.village.build;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.mixin.StructureTemplateAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jspecify.annotations.Nullable;

/**
 * The Builder's catalogue (docs/season-1/villages/README.md#the-builder): every vanilla village building from every
 * biome, read straight from the game's own structure templates, so it's exactly what vanilla villages generate.
 *
 * <p>Each building becomes a list of {@link Step}s in build order, each costing the items you'd need to place that block
 * yourself. Pairs (doors, beds, tall flowers) cost one item, and a block holding several of an item (double slabs,
 * petals, each side of Glow Lichen) costs them all. Blocks you can't get as items in survival cost what you'd use
 * instead (Farmland and paths cost Dirt). Crops are planted as seeds. Water is free. Chests and
 * barrels are built empty: the templates' loot is never copied.
 */
public final class BuildingCatalogue {
	public static final List<String> BIOMES = List.of("plains", "desert", "savanna", "snowy", "taiga");
	private static final Pattern HOUSE = Pattern.compile("village/(plains|desert|savanna|snowy|taiga)/houses/([a-z0-9_]+)");

	/** One block to place, at its position in the unrotated template, and what it costs. */
	public record Step(BlockPos pos, BlockState state, List<ItemStack> costs) {
	}

	/** {@code front} is the side of the unturned building its door is on, or null if it has no door. */
	public record Building(Identifier id, String biome, String name, Vec3i size, List<Step> steps, Map<Item, Integer> materials, @Nullable Direction front) {
		/** Where a step goes when the building's origin is at {@code origin} and it's turned by {@code rotation}. */
		public BlockPos place(Step step, BlockPos origin, Rotation rotation) {
			return StructureTemplate.calculateRelativePosition(new StructurePlaceSettings().setRotation(rotation), step.pos()).offset(origin);
		}

		/** The lowest corner of the building relative to its origin, once turned by {@code rotation}. */
		public BlockPos minCorner(Rotation rotation) {
			StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
			BlockPos a = StructureTemplate.calculateRelativePosition(settings, BlockPos.ZERO);
			BlockPos b = StructureTemplate.calculateRelativePosition(settings, new BlockPos(this.size.getX() - 1, 0, this.size.getZ() - 1));
			return new BlockPos(Math.min(a.getX(), b.getX()), 0, Math.min(a.getZ(), b.getZ()));
		}

		/** The building's size once turned by {@code rotation}. */
		public Vec3i size(Rotation rotation) {
			return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
				? new Vec3i(this.size.getZ(), this.size.getY(), this.size.getX()) : this.size;
		}

		public int blocks() {
			return this.steps.size();
		}
	}

	private static @Nullable MinecraftServer loadedFor;
	private static List<Building> buildings = List.of();
	private static Map<Identifier, Building> byId = Map.of();

	private BuildingCatalogue() {
	}

	public static synchronized List<Building> all(MinecraftServer server) {
		if (loadedFor != server) {
			load(server);
		}
		return buildings;
	}

	/** A vanilla building by id, or a custom blueprint ({@link CustomBlueprints}). */
	public static @Nullable Building get(MinecraftServer server, Identifier id) {
		if (CustomBlueprints.isCustom(id)) {
			return CustomBlueprints.building(server, id);
		}
		all(server);
		return byId.get(id);
	}

	public static synchronized void clear() {
		loadedFor = null;
		buildings = List.of();
		byId = Map.of();
	}

	private static void load(MinecraftServer server) {
		var manager = server.getStructureTemplateManager();
		List<Building> list = new ArrayList<>();
		manager.listTemplates()
			.filter(id -> id.getNamespace().equals("minecraft") && HOUSE.matcher(id.getPath()).matches())
			.sorted(Comparator.comparing((Identifier id) -> BIOMES.indexOf(biomeOf(id))).thenComparing(Identifier::getPath))
			.forEach(id -> manager.get(id).ifPresent(template -> {
				Building building = read(server, id, template);
				if (building != null && !building.steps().isEmpty()) {
					list.add(building);
				}
			}));
		Map<Identifier, Building> map = new LinkedHashMap<>();
		for (Building building : list) {
			map.put(building.id(), building);
		}
		buildings = List.copyOf(list);
		byId = map;
		loadedFor = server;
		SuperAwesomeCraft.LOGGER.info("Builder catalogue: {} vanilla village buildings", list.size());
	}

	private static String biomeOf(Identifier id) {
		Matcher matcher = HOUSE.matcher(id.getPath());
		return matcher.matches() ? matcher.group(1) : "";
	}

	/** "plains_small_house_1" becomes "Small house 1". */
	static String nameOf(Identifier id) {
		Matcher matcher = HOUSE.matcher(id.getPath());
		if (!matcher.matches()) {
			return id.getPath();
		}
		String name = matcher.group(2);
		if (name.startsWith(matcher.group(1) + "_")) {
			name = name.substring(matcher.group(1).length() + 1);
		}
		name = name.replace('_', ' ');
		return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
	}

	private static @Nullable Building read(MinecraftServer server, Identifier id, StructureTemplate template) {
		List<StructureTemplate.Palette> palettes = ((StructureTemplateAccessor) template).superawesomecraft$palettes();
		if (palettes.isEmpty()) {
			return null;
		}
		List<Step> steps = new ArrayList<>();
		for (StructureTemplate.StructureBlockInfo info : palettes.get(0).blocks()) {
			BlockState state = info.state();
			if (state.is(Blocks.JIGSAW)) {
				state = finalState(server, info);
				if (state == null) {
					continue;
				}
			}
			Step step = step(info.pos(), state);
			if (step != null) {
				steps.add(step);
			}
		}
		// Bottom up, a layer at a time: each layer's solid blocks first, then what hangs on them (torches, doors, ladders).
		steps.sort(Comparator.comparingInt((Step step) -> step.pos().getY())
			.thenComparing(step -> !isSolid(step.state()))
			.thenComparingInt(step -> step.pos().getZ())
			.thenComparingInt(step -> step.pos().getX()));
		Map<Item, Integer> materials = new LinkedHashMap<>();
		for (Step step : steps) {
			for (ItemStack cost : step.costs()) {
				materials.merge(cost.getItem(), cost.getCount(), Integer::sum);
			}
		}
		List<Map.Entry<Item, Integer>> sorted = new ArrayList<>(materials.entrySet());
		sorted.sort(Map.Entry.<Item, Integer>comparingByValue().reversed());
		Map<Item, Integer> ordered = new LinkedHashMap<>();
		sorted.forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
		return new Building(id, biomeOf(id), nameOf(id), template.getSize(), List.copyOf(steps), ordered, front(steps, template.getSize()));
	}

	/** The side of the building its (first) door is nearest, in the unturned template. */
	static @Nullable Direction front(List<Step> steps, Vec3i size) {
		for (Step step : steps) {
			if (step.state().getBlock() instanceof DoorBlock && !step.costs().isEmpty()) {
				int x = step.pos().getX();
				int z = step.pos().getZ();
				int[] distance = {z, size.getZ() - 1 - z, x, size.getX() - 1 - x};
				Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
				int best = 0;
				for (int i = 1; i < 4; i++) {
					if (distance[i] < distance[best]) {
						best = i;
					}
				}
				return sides[best];
			}
		}
		return null;
	}

	private static boolean isSolid(BlockState state) {
		return state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	private static @Nullable BlockState finalState(MinecraftServer server, StructureTemplate.StructureBlockInfo info) {
		String text = info.nbt() == null ? "minecraft:air" : info.nbt().getStringOr("final_state", "minecraft:air");
		try {
			BlockState state = BlockStateParser.parseForBlock(server.registryAccess().lookupOrThrow(Registries.BLOCK), text, true).blockState();
			return state.is(Blocks.STRUCTURE_VOID) || state.isAir() ? null : state;
		} catch (CommandSyntaxException e) {
			return null;
		}
	}

	/** What placing {@code state} costs, or null if the Builder doesn't place it at all. */
	public static @Nullable Step step(BlockPos pos, BlockState state) {
		if (state.isAir() || state.is(Blocks.STRUCTURE_VOID) || state.is(Blocks.STRUCTURE_BLOCK) || state.is(Blocks.JIGSAW)) {
			return null;
		}
		state = emptied(planted(state));
		if (state.is(Blocks.WATER)) {
			return new Step(pos, state, List.of());
		}
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
			return new Step(pos, state, List.of());
		}
		if (state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) {
			return new Step(pos, state, List.of());
		}
		Block block = state.getBlock();
		if (block instanceof FlowerPotBlock pot) {
			List<ItemStack> costs = new ArrayList<>();
			costs.add(new ItemStack(Items.FLOWER_POT));
			if (pot.getPotted() != Blocks.AIR && pot.getPotted().asItem() != Items.AIR) {
				costs.add(new ItemStack(pot.getPotted().asItem()));
			}
			return new Step(pos, state, costs);
		}
		if (block instanceof AbstractCauldronBlock) {
			return new Step(pos, state, List.of(new ItemStack(Items.CAULDRON)));
		}
		Item item = substitute(block);
		if (item == Items.AIR) {
			return null;
		}
		int count = 1;
		if (state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE) {
			count = 2;
		}
		for (IntegerProperty counted : List.of(BlockStateProperties.CANDLES, BlockStateProperties.PICKLES, BlockStateProperties.EGGS,
			BlockStateProperties.FLOWER_AMOUNT, BlockStateProperties.SEGMENT_AMOUNT)) {
			if (state.hasProperty(counted)) {
				count = state.getValue(counted);
			}
		}
		if (state.is(Blocks.SNOW) && state.hasProperty(BlockStateProperties.LAYERS)) {
			count = state.getValue(BlockStateProperties.LAYERS);
		}
		if (block instanceof MultifaceBlock) {
			// Commands can place one that covers no sides.
			count = Math.max(1, MultifaceBlock.availableFaces(state).size());
		}
		return new Step(pos, state, List.of(new ItemStack(item, count)));
	}

	/** Blocks no survival player can place, so the Builder leaves them out. */
	private static final java.util.Set<Block> NOT_BUILT = java.util.Set.of(Blocks.BEDROCK, Blocks.SPAWNER, Blocks.TRIAL_SPAWNER, Blocks.VAULT,
		Blocks.BUDDING_AMETHYST, Blocks.REINFORCED_DEEPSLATE, Blocks.END_PORTAL_FRAME, Blocks.END_PORTAL, Blocks.END_GATEWAY, Blocks.NETHER_PORTAL,
		Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.LIGHT, Blocks.BARRIER, Blocks.COMMAND_BLOCK, Blocks.CHAIN_COMMAND_BLOCK, Blocks.REPEATING_COMMAND_BLOCK,
		Blocks.MOVING_PISTON, Blocks.PISTON_HEAD);

	/**
	 * Blocks you can't have as items in survival cost what you'd use to make them: a Fern for a Large Fern (bone meal
	 * grows it), Short Grass for Tall Grass, Dirt for Farmland and paths, the plain block for an infested one.
	 */
	private static Item substitute(Block block) {
		if (NOT_BUILT.contains(block)) {
			return Items.AIR;
		}
		if (block == Blocks.FARMLAND || block == Blocks.DIRT_PATH || block == Blocks.GRASS_BLOCK) {
			return Items.DIRT;
		}
		if (block == Blocks.TALL_GRASS) {
			return Items.SHORT_GRASS;
		}
		if (block == Blocks.LARGE_FERN) {
			return Items.FERN;
		}
		if (block == Blocks.TALL_SEAGRASS) {
			return Items.SEAGRASS;
		}
		if (block == Blocks.KELP_PLANT) {
			return Items.KELP;
		}
		if (block == Blocks.BAMBOO_SAPLING) {
			return Items.BAMBOO;
		}
		if (block == Blocks.PETRIFIED_OAK_SLAB) {
			return Items.OAK_SLAB;
		}
		if (block == Blocks.FROSTED_ICE) {
			return Items.ICE;
		}
		if (block == Blocks.CHORUS_PLANT) {
			return Items.CHORUS_FLOWER;
		}
		if (block instanceof net.minecraft.world.level.block.InfestedBlock infested) {
			return infested.getHostBlock().asItem();
		}
		return block.asItem();
	}

	/** Crops are planted, not grown: any "age" goes back to its start. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState planted(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property instanceof IntegerProperty age && property.getName().equals("age")) {
				int min = age.getPossibleValues().stream().min(Integer::compare).orElse(0);
				return state.setValue((Property) age, (Comparable) Integer.valueOf(min));
			}
		}
		return state;
	}

	/** Contents a block shows in its state. */
	private static final List<BooleanProperty> HOLDS_SOMETHING = List.of(BlockStateProperties.HAS_BOOK, BlockStateProperties.HAS_RECORD,
		BlockStateProperties.HAS_BOTTLE_0, BlockStateProperties.HAS_BOTTLE_1, BlockStateProperties.HAS_BOTTLE_2,
		BlockStateProperties.SLOT_0_OCCUPIED, BlockStateProperties.SLOT_1_OCCUPIED, BlockStateProperties.SLOT_2_OCCUPIED,
		BlockStateProperties.SLOT_3_OCCUPIED, BlockStateProperties.SLOT_4_OCCUPIED, BlockStateProperties.SLOT_5_OCCUPIED,
		BlockStateProperties.BERRIES);

	/** Blocks are built empty, because the cost is only for the block. A Cauldron keeps its water, which is free. */
	private static BlockState emptied(BlockState state) {
		if (state.is(Blocks.LAVA_CAULDRON) || state.is(Blocks.POWDER_SNOW_CAULDRON)) {
			return Blocks.CAULDRON.defaultBlockState();
		}
		if (state.getBlock() instanceof AbstractFurnaceBlock) {
			state = state.setValue(BlockStateProperties.LIT, false);
		}
		for (BooleanProperty property : HOLDS_SOMETHING) {
			state = state.trySetValue(property, false);
		}
		return state.trySetValue(BlockStateProperties.RESPAWN_ANCHOR_CHARGES, 0).trySetValue(BlockStateProperties.LEVEL_COMPOSTER, 0);
	}

	/** The item an id names, for the screen's sync. */
	public static Optional<Item> item(Identifier id) {
		return BuiltInRegistries.ITEM.getOptional(id);
	}
}
