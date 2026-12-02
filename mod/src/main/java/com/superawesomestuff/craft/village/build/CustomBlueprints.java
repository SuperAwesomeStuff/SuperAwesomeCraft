package com.superawesomestuff.craft.village.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * Custom blueprints (docs/season-1/villages/README.md#the-builder): a player marks two corners with a blank blueprint and
 * locks it in, and every block in the box is copied here, saved with the world (a big build would be too heavy to carry
 * on the item and send to every client). The item only names the design ({@code superawesomecraft:custom/<id>}).
 *
 * <p>Each design becomes an ordinary catalogue {@link BuildingCatalogue.Building}, so placing it, its ghost, what it costs
 * and how the Builder builds it all work exactly as for a vanilla house. Only blocks are copied: not what's in chests, nor
 * item frames, armour stands or paintings.
 */
public final class CustomBlueprints extends SavedData {
	/** One copied block, relative to the box's lowest corner. */
	public record Block(BlockPos pos, BlockState state) {
		public static final Codec<Block> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Block::pos),
			BlockState.CODEC.fieldOf("state").forGetter(Block::state)
		).apply(i, Block::new));
	}

	/** A copied build: its size, the side its door is on, and its blocks. */
	public record Design(UUID id, Vec3i size, Direction front, List<Block> blocks) {
		public static final Codec<Design> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Design::id),
			Vec3i.CODEC.fieldOf("size").forGetter(Design::size),
			Direction.CODEC.fieldOf("front").forGetter(Design::front),
			Block.CODEC.listOf().fieldOf("blocks").forGetter(Design::blocks)
		).apply(i, Design::new));
	}

	public static final Codec<CustomBlueprints> CODEC = Design.CODEC.listOf().xmap(CustomBlueprints::new, data -> List.copyOf(data.designs.values()));
	@SuppressWarnings("DataFlowIssue")
	public static final SavedDataType<CustomBlueprints> TYPE = new SavedDataType<>(SuperAwesomeCraft.id("custom_blueprints"), CustomBlueprints::new, CODEC, null);
	public static final String PREFIX = "custom/";

	private final Map<UUID, Design> designs = new LinkedHashMap<>();
	/** Designs turned into buildings, made when first asked for. */
	private final Map<UUID, BuildingCatalogue.Building> buildings = new HashMap<>();

	public CustomBlueprints() {
	}

	private CustomBlueprints(List<Design> designs) {
		designs.forEach(d -> this.designs.put(d.id(), d));
	}

	public static CustomBlueprints get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public static boolean isCustom(Identifier id) {
		return id.getNamespace().equals(SuperAwesomeCraft.MOD_ID) && id.getPath().startsWith(PREFIX);
	}

	public static Identifier idOf(UUID design) {
		return SuperAwesomeCraft.id(PREFIX + design);
	}

	/** The building for a custom blueprint id, or null if there's no such design. */
	public static BuildingCatalogue.@Nullable Building building(MinecraftServer server, Identifier id) {
		UUID design;
		try {
			design = UUID.fromString(id.getPath().substring(PREFIX.length()));
		} catch (IllegalArgumentException e) {
			return null;
		}
		CustomBlueprints data = get(server);
		Design found = data.designs.get(design);
		return found == null ? null : data.buildings.computeIfAbsent(design, d -> toBuilding(found));
	}

	/** The label a custom blueprint shows: its size, width × height × length. */
	public static String label(Vec3i size) {
		return size.getX() + "×" + size.getY() + "×" + size.getZ();
	}

	/**
	 * Copies every block between {@code a} and {@code b} into a new design whose door is on side {@code front}. Returns
	 * its id, or null if the box holds nothing the Builder could build.
	 */
	public static @Nullable Identifier capture(ServerLevel level, BlockPos a, BlockPos b, Direction front) {
		BlockPos min = BlockPos.min(a, b);
		BlockPos max = BlockPos.max(a, b);
		Vec3i size = new Vec3i(max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1);
		List<Block> blocks = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			BlockState state = level.getBlockState(pos);
			if (BuildingCatalogue.step(BlockPos.ZERO, state) != null) {
				blocks.add(new Block(pos.subtract(min).immutable(), state));
			}
		}
		if (blocks.isEmpty()) {
			return null;
		}
		UUID id = UUID.randomUUID();
		CustomBlueprints data = get(level.getServer());
		data.designs.put(id, new Design(id, size, front, List.copyOf(blocks)));
		data.setDirty();
		return idOf(id);
	}

	private static BuildingCatalogue.Building toBuilding(Design design) {
		List<BuildingCatalogue.Step> steps = new ArrayList<>();
		for (Block block : design.blocks()) {
			BuildingCatalogue.Step step = BuildingCatalogue.step(block.pos(), block.state());
			if (step != null) {
				steps.add(step);
			}
		}
		// Bottom up, a layer at a time: each layer's solid blocks first, then what hangs on them (torches, doors, ladders).
		steps.sort(Comparator.comparingInt((BuildingCatalogue.Step step) -> step.pos().getY())
			.thenComparing(step -> !step.state().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))
			.thenComparingInt(step -> step.pos().getZ())
			.thenComparingInt(step -> step.pos().getX()));
		Map<Item, Integer> materials = new LinkedHashMap<>();
		for (BuildingCatalogue.Step step : steps) {
			for (ItemStack cost : step.costs()) {
				materials.merge(cost.getItem(), cost.getCount(), Integer::sum);
			}
		}
		List<Map.Entry<Item, Integer>> sorted = new ArrayList<>(materials.entrySet());
		sorted.sort(Map.Entry.<Item, Integer>comparingByValue().reversed());
		Map<Item, Integer> ordered = new LinkedHashMap<>();
		sorted.forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
		return new BuildingCatalogue.Building(idOf(design.id()), "custom", "Custom (" + label(design.size()) + ")", design.size(), List.copyOf(steps), ordered, design.front());
	}
}
