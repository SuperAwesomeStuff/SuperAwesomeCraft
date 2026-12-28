package com.superawesomestuff.craft.village.build;

import com.superawesomestuff.craft.village.VillageConfig;
import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageMembers;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The Builder (docs/season-1/villages/README.md#the-builder): a Villager whose job block is the Builder's Bench. Pick a
 * building on a {@link Blueprints blueprint} at his bench, place it, give it to him, put the materials in the chest next
 * to his bench, and he builds it block by block. He works at the site, walking over when he's not resting, and builds
 * only while he's there. He only builds into air or replaceable blocks (grass, flowers) and never removes anything; if
 * something's in the way he waits and says what. He takes items only from the chest next to his bench.
 */
public final class Builders {
	public static final ResourceKey<VillagerProfession> KEY = ResourceKey.create(Registries.VILLAGER_PROFESSION, SuperAwesomeCraft.id("builder"));
	public static final ResourceKey<PoiType> POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, SuperAwesomeCraft.id("builder"));
	public static final ResourceKey<Block> BENCH_KEY = ResourceKey.create(Registries.BLOCK, SuperAwesomeCraft.id("builders_bench"));
	public static final ResourceKey<Item> BENCH_ITEM_KEY = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id("builders_bench"));
	public static final Block BENCH = Blocks.register(BENCH_KEY, Block::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.5F).sound(BlockSoundSets.WOOD).ignitedByLava());
	public static final Item BENCH_ITEM = Registry.register(BuiltInRegistries.ITEM, BENCH_ITEM_KEY,
		new BlockItem(BENCH, new Item.Properties().setId(BENCH_ITEM_KEY).useBlockDescriptionPrefix()));

	/** Ticks between blocks (config: 0.5 seconds). */
	public static int buildInterval() {
		return Math.max(1, (int) Math.round(VillageConfig.get().builder.secondsPerBlock * 20));
	}
	/** He builds while he's within this many blocks of the building's edge (config). */
	public static int buildRange() {
		return VillageConfig.get().builder.workRange;
	}

	/**
	 * Whether the Builder is turned on ({@code builder.enabled} in {@link VillageConfig}). While he's off nobody can take
	 * the job, his bench has no recipe and isn't a job site, and existing Builders lose the job. Everything else stays,
	 * to expand on later.
	 */
	public static boolean enabled() {
		return VillageConfig.get().builder.enabled;
	}
	/** How many blocks already in place he can skip past in one go. */
	private static final int SKIP_PER_STEP = 64;
	/** How many blocks in the way the preview marks and the screen lists. */
	public static final int SHOW_IN_THE_WAY = 40;
	/** How far in front of the player a planned building starts. */
	private static final int PLAN_GAP = 2;

	/**
	 * A building the Builder has been asked for. {@code next} is the step he's on, and {@code ahead} the later ones he's
	 * already placed, having skipped something before them.
	 */
	public record Job(Identifier building, BlockPos origin, Rotation rotation, boolean started, int next, Set<Integer> ahead, Optional<UUID> owner) {
		public static final Codec<Job> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.fieldOf("building").forGetter(Job::building),
			BlockPos.CODEC.fieldOf("origin").forGetter(Job::origin),
			Rotation.CODEC.fieldOf("rotation").forGetter(Job::rotation),
			Codec.BOOL.fieldOf("started").forGetter(Job::started),
			Codec.INT.fieldOf("next").forGetter(Job::next),
			Codec.INT.listOf().<Set<Integer>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("ahead", Set.of()).forGetter(Job::ahead),
			UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(Job::owner)
		).apply(i, Job::new));

		/** A job with nothing placed yet. */
		public Job(Identifier building, BlockPos origin, Rotation rotation, boolean started, Optional<UUID> owner) {
			this(building, origin, rotation, started, 0, Set.of(), owner);
		}

		Job withNext(int next) {
			Set<Integer> ahead = this.ahead.stream().filter(step -> step >= next).collect(Collectors.toUnmodifiableSet());
			return new Job(this.building, this.origin, this.rotation, this.started, next, ahead, this.owner);
		}

		Job withPlaced(int step) {
			if (step == this.next) {
				return this.withNext(step + 1);
			}
			Set<Integer> ahead = new HashSet<>(this.ahead);
			ahead.add(step);
			return new Job(this.building, this.origin, this.rotation, this.started, this.next, Set.copyOf(ahead), this.owner);
		}
	}

	public static final AttachmentType<Job> JOB = AttachmentRegistry.create(SuperAwesomeCraft.id("build_job"), b -> b.persistent(Job.CODEC));
	/** The blueprint in the Builder's slot: placed, it's his plan. Saved with him. */
	public static final AttachmentType<ItemStack> BLUEPRINT = AttachmentRegistry.create(SuperAwesomeCraft.id("builder_blueprint"),
		b -> b.persistent(ItemStack.OPTIONAL_CODEC));
	public static final net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<BenchMenu, List<BuilderScreenSync.Entry>> BENCH_MENU = Registry.register(
		BuiltInRegistries.MENU, SuperAwesomeCraft.id("builders_bench"),
		new net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<>(BenchMenu::new, BuilderScreenSync.Entry.CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list())));
	public static final net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<BuilderMenu, Integer> BUILDER_MENU = Registry.register(
		BuiltInRegistries.MENU, SuperAwesomeCraft.id("builder"),
		new net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<>(BuilderMenu::new, net.minecraft.network.codec.ByteBufCodecs.VAR_INT.map(i -> i, i -> i)));

	/** What happened when the Builder tried his next block. */
	public enum Result {
		PLACED, DONE, NO_JOB, NOT_STARTED, NO_BENCH, NO_CHEST, MISSING, IN_THE_WAY, SOMEONE_IN_THE_WAY, UNKNOWN_BUILDING
	}

	public enum Start {
		STARTED, NO_PLAN, ALREADY_STARTED, IN_THE_WAY, UNKNOWN_BUILDING
	}

	private Builders() {
	}

	public static void init() {
		PoiTypes.register(POI, ImmutableSet.copyOf(BENCH.getStateDefinition().getPossibleStates()), 1, 1);
		Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, KEY, new VillagerProfession(
			Component.translatable("entity.superawesomecraft.villager.builder"),
			poi -> enabled() && poi.is(POI),
			poi -> enabled() && poi.is(POI),
			ImmutableSet.of(),
			ImmutableSet.of(),
			SoundEvents.VILLAGER_WORK_MASON,
			new Int2ObjectOpenHashMap<>()
		));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			if (enabled()) {
				output.accept(BENCH_ITEM);
				output.accept(Blueprints.BLUEPRINT);
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (entity instanceof Villager villager && enabled() && isBuilder(villager) && !villager.isBaby() && !player.isSpectator()) {
				if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
					openBuilder(serverPlayer, serverLevel, villager);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
		// Right-click the Builder's Bench to open it (crouch with a block to build against it instead).
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!enabled() || !level.getBlockState(hit.getBlockPos()).is(BENCH) || player.isSpectator()
				|| player.isSecondaryUseActive() && !player.getItemInHand(hand).isEmpty()) {
				return InteractionResult.PASS;
			}
			if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
				openBench(serverPlayer, serverLevel, hit.getBlockPos());
			}
			return InteractionResult.SUCCESS;
		});
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Villager villager && entity.level() instanceof ServerLevel level) {
				dropBlueprint(level, villager);
			}
		});
		BuilderScreenSync.init();
		BuildGhosts.init();
		Blueprints.init();
	}

	/** Opens the Builder's Bench: a slot for a blueprint, and the catalogue to choose from. */
	public static void openBench(ServerPlayer player, ServerLevel level, BlockPos bench) {
		List<BuilderScreenSync.Entry> catalogue = BuilderScreenSync.catalogue(level);
		player.openMenu(new net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider<List<BuilderScreenSync.Entry>>() {
			@Override
			public List<BuilderScreenSync.Entry> getScreenOpeningData(ServerPlayer opener) {
				return catalogue;
			}

			@Override
			public Component getDisplayName() {
				return Component.translatable("superawesomecraft.builder.bench_title");
			}

			@Override
			public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inventory, Player opener) {
				return new BenchMenu(id, inventory, net.minecraft.world.inventory.ContainerLevelAccess.create(level, bench), catalogue);
			}
		});
	}

	/** Opens the Builder's screen, with the blueprint slot in his inventory. One player at a time. */
	public static void openBuilder(ServerPlayer player, ServerLevel level, Villager builder) {
		ServerPlayer other = com.superawesomestuff.craft.village.Talking.with(builder);
		if (other != null && other != player) {
			player.sendSystemMessage(Component.translatable("superawesomecraft.builder.talking", other.getDisplayName()));
			return;
		}
		player.openMenu(new net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider<Integer>() {
			@Override
			public Integer getScreenOpeningData(ServerPlayer opener) {
				return builder.getId();
			}

			@Override
			public Component getDisplayName() {
				return builder.getDisplayName();
			}

			@Override
			public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inventory, Player opener) {
				return new BuilderMenu(id, inventory, builder);
			}
		});
		com.superawesomestuff.craft.village.Talking.start(builder, player);
		BuilderScreenSync.sendStatus(player, level, builder);
	}

	/** The blueprint in his slot, or empty. */
	public static ItemStack blueprintOf(Villager builder) {
		return builder.getAttachedOrElse(BLUEPRINT, ItemStack.EMPTY);
	}

	/**
	 * Puts {@code stack} in his slot. A placed blueprint becomes his plan (ghost and all), unless he's already building;
	 * taking it out drops a plan that hasn't started. A started building carries on either way.
	 */
	public static void setBlueprint(Villager builder, ItemStack stack) {
		if (stack.isEmpty()) {
			builder.removeAttached(BLUEPRINT);
		} else {
			builder.setAttached(BLUEPRINT, stack);
		}
		Job job = builder.getAttached(JOB);
		if (job != null && job.started() || !(builder.level() instanceof ServerLevel level)) {
			return;
		}
		Blueprints.Data data = Blueprints.data(stack);
		BuildingCatalogue.Building building = data.building().map(id -> BuildingCatalogue.get(level.getServer(), id)).orElse(null);
		if (!stack.isEmpty() && building != null && data.origin().isPresent() && data.origin().get().dimension().equals(level.dimension())) {
			Job planned = builder.getAttached(JOB);
			if (planned == null || !planned.building().equals(building.id()) || !planned.origin().equals(data.origin().get().pos()) || planned.rotation() != data.rotation()) {
				planOrigin(builder, building, data.origin().get().pos(), data.rotation(), null);
			}
		} else if (job != null) {
			cancel(builder);
		}
	}

	/** Drops the blueprint in his slot where he stands (he died or lost the job). */
	static void dropBlueprint(ServerLevel level, Villager builder) {
		ItemStack blueprint = blueprintOf(builder);
		if (!blueprint.isEmpty()) {
			builder.removeAttached(BLUEPRINT);
			builder.spawnAtLocation(level, blueprint);
		}
	}

	public static boolean isBuilder(Villager villager) {
		return villager.getVillagerData().profession().is(KEY);
	}

	public static Optional<BlockPos> benchOf(Villager villager) {
		return villager.getBrain().getMemory(MemoryModuleType.JOB_SITE)
			.filter(pos -> pos.dimension().equals(villager.level().dimension()))
			.map(GlobalPos::pos)
			.filter(pos -> villager.level().getBlockState(pos).is(BENCH));
	}

	// Planning

	/**
	 * Plans {@code building} in front of {@code player}: its near edge {@link #PLAN_GAP} blocks ahead, centred on where
	 * they look, its floor level with their feet, turned to face them. Replaces any plan that hasn't started.
	 */
	public static boolean plan(Villager builder, BuildingCatalogue.Building building, Player player) {
		Job current = builder.getAttached(JOB);
		if (current != null && current.started()) {
			return false;
		}
		Direction facing = player.getDirection();
		Rotation rotation = facingYou(building, facing);
		BlockPos origin = originInFront(building, rotation, player.blockPosition(), facing, PLAN_GAP);
		builder.setAttached(JOB, new Job(building.id(), origin, rotation, false, Optional.of(player.getUUID())));
		changed(builder);
		return true;
	}

	/** The turn that puts the building's door on the side facing a player who looks {@code facing}. */
	public static Rotation facingYou(BuildingCatalogue.Building building, Direction facing) {
		if (building.front() == null || !facing.getAxis().isHorizontal()) {
			return Rotation.NONE;
		}
		for (Rotation rotation : Rotation.values()) {
			if (rotation.rotate(building.front()) == facing.getOpposite()) {
				return rotation;
			}
		}
		return Rotation.NONE;
	}

	/** The plan changed: redraw its ghost (or remove it, if there's no plan or he's started). */
	private static void changed(Villager builder) {
		if (builder.level() instanceof ServerLevel level) {
			BuildGhosts.show(level, builder);
		}
	}

	/** Plans {@code building} with its origin at {@code origin}, as a placed blueprint has it. */
	public static void planOrigin(Villager builder, BuildingCatalogue.Building building, BlockPos origin, Rotation rotation, @Nullable UUID owner) {
		builder.setAttached(JOB, new Job(building.id(), origin, rotation, false, Optional.ofNullable(owner)));
		changed(builder);
	}

	/** Plans {@code building} with its lowest corner at {@code corner}. */
	public static void planAt(Villager builder, BuildingCatalogue.Building building, BlockPos corner, Rotation rotation, @Nullable UUID owner) {
		BlockPos origin = corner.subtract(building.minCorner(rotation));
		builder.setAttached(JOB, new Job(building.id(), origin, rotation, false, Optional.ofNullable(owner)));
		changed(builder);
	}

	/**
	 * The origin that puts {@code building}'s near edge {@code gap} blocks ahead of {@code feet} (looking {@code facing}),
	 * centred across, floor level with {@code feet}.
	 */
	public static BlockPos originInFront(BuildingCatalogue.Building building, Rotation rotation, BlockPos feet, Direction facing, int gap) {
		var size = building.size(rotation);
		int w = Math.abs(size.getX());
		int l = Math.abs(size.getZ());
		int minX;
		int minZ;
		switch (facing) {
			case NORTH -> {
				minX = feet.getX() - w / 2;
				minZ = feet.getZ() - gap - (l - 1);
			}
			case EAST -> {
				minX = feet.getX() + gap;
				minZ = feet.getZ() - l / 2;
			}
			case WEST -> {
				minX = feet.getX() - gap - (w - 1);
				minZ = feet.getZ() - l / 2;
			}
			default -> {
				minX = feet.getX() - w / 2;
				minZ = feet.getZ() + gap;
			}
		}
		return new BlockPos(minX, feet.getY(), minZ).subtract(building.minCorner(rotation));
	}

	/** Turns or moves a plan that hasn't started. Returns false if there's nothing to change. */
	public static boolean adjust(Villager builder, int turns, int up) {
		Job job = builder.getAttached(JOB);
		BuildingCatalogue.Building building = job == null ? null : BuildingCatalogue.get(((ServerLevel) builder.level()).getServer(), job.building());
		if (job == null || job.started() || building == null) {
			return false;
		}
		BlockPos corner = job.origin().offset(building.minCorner(job.rotation())).above(up);
		Rotation rotation = job.rotation();
		for (int i = 0; i < turns; i++) {
			rotation = rotation.getRotated(Rotation.CLOCKWISE_90);
		}
		builder.setAttached(JOB, new Job(job.building(), corner.subtract(building.minCorner(rotation)), rotation, false, job.owner()));
		changed(builder);
		return true;
	}

	public static void cancel(Villager builder) {
		builder.removeAttached(JOB);
		changed(builder);
	}

	/** The building's box in the world. */
	public static AABB box(BuildingCatalogue.Building building, Job job) {
		BlockPos corner = job.origin().offset(building.minCorner(job.rotation()));
		var size = building.size(job.rotation());
		return new AABB(corner.getX(), corner.getY(), corner.getZ(),
			corner.getX() + Math.abs(size.getX()), corner.getY() + Math.abs(size.getY()), corner.getZ() + Math.abs(size.getZ()));
	}

	/** True if the Builder may place {@code target} where {@code current} is: air, or something replaceable like grass. */
	static boolean canBuildInto(BlockState current, BlockState target) {
		return current.isAir() || current.canBeReplaced() && !current.equals(target);
	}

	/**
	 * What the blueprint decides about a block. Everything else in its state comes from the item (a hive's honey) or
	 * changes once it's placed (an open door, a grown crop).
	 */
	private static final List<Property<?>> HOW_ITS_PLACED = List.of(BlockStateProperties.FACING, BlockStateProperties.HORIZONTAL_FACING,
		BlockStateProperties.FACING_HOPPER, BlockStateProperties.VERTICAL_DIRECTION, BlockStateProperties.AXIS, BlockStateProperties.HORIZONTAL_AXIS,
		BlockStateProperties.ROTATION_16, BlockStateProperties.ORIENTATION, BlockStateProperties.ATTACH_FACE, BlockStateProperties.HANGING,
		BlockStateProperties.HALF, BlockStateProperties.DOUBLE_BLOCK_HALF, BlockStateProperties.BED_PART, BlockStateProperties.DOOR_HINGE,
		BlockStateProperties.SLAB_TYPE, BlockStateProperties.CANDLES, BlockStateProperties.PICKLES, BlockStateProperties.EGGS, BlockStateProperties.LAYERS,
		BlockStateProperties.FLOWER_AMOUNT, BlockStateProperties.SEGMENT_AMOUNT, BlockStateProperties.COPPER_GOLEM_POSE);

	/** Whether {@code current} is the block {@code target} asks for, placed the same way, whatever has happened to it since. */
	public static boolean isBuilt(BlockState current, BlockState target) {
		return current.equals(target) || !canBuildInto(current, target) && isSameBlock(current, target)
			&& HOW_ITS_PLACED.stream().allMatch(property -> current.getOptionalValue(property).equals(target.getOptionalValue(property)));
	}

	/** A Cauldron turns into another block when it's filled or emptied. */
	private static boolean isSameBlock(BlockState current, BlockState target) {
		return current.is(target.getBlock())
			|| current.getBlock() instanceof AbstractCauldronBlock && target.getBlock() instanceof AbstractCauldronBlock;
	}

	/** Whether step {@code i} is done: the right block is there, or he placed it and it's turned into another (Dirt into Grass). */
	private static boolean isBuilt(Job job, int i, BlockState current, BlockState target) {
		return isBuilt(current, target) || job.ahead().contains(i) && !canBuildInto(current, target);
	}

	/** Blocks in the way of the rest of the building, from step {@code from}, nearest first, up to {@code limit}. */
	public static List<BlockPos> inTheWay(ServerLevel level, BuildingCatalogue.Building building, Job job, int from, int limit) {
		List<BlockPos> blocked = new ArrayList<>();
		List<BuildingCatalogue.Step> steps = building.steps();
		for (int i = Math.max(0, from); i < steps.size() && blocked.size() < limit; i++) {
			BuildingCatalogue.Step step = steps.get(i);
			BlockPos pos = building.place(step, job.origin(), job.rotation());
			BlockState target = step.state().rotate(job.rotation());
			BlockState current = level.getBlockState(pos);
			if (!isBuilt(job, i, current, target) && !canBuildInto(current, target)) {
				blocked.add(pos);
			}
		}
		return blocked;
	}

	public static Start start(ServerLevel level, Villager builder, @Nullable ServerPlayer player) {
		Job job = builder.getAttached(JOB);
		if (job == null) {
			return Start.NO_PLAN;
		}
		if (job.started()) {
			return Start.ALREADY_STARTED;
		}
		BuildingCatalogue.Building building = BuildingCatalogue.get(level.getServer(), job.building());
		if (building == null) {
			return Start.UNKNOWN_BUILDING;
		}
		if (!inTheWay(level, building, job, 0, 1).isEmpty()) {
			return Start.IN_THE_WAY;
		}
		builder.setAttached(JOB, new Job(job.building(), job.origin(), job.rotation(), true, player == null ? job.owner() : Optional.of(player.getUUID())));
		BuildGhosts.clear(level, builder);
		JsonObject data = describe(level, builder, building, job);
		if (player != null) {
			PlaytestLog.event(player, "builder_commissioned", data);
		} else {
			PlaytestLog.worldEvent("builder_commissioned", data);
		}
		return Start.STARTED;
	}

	private static JsonObject describe(ServerLevel level, Villager builder, BuildingCatalogue.Building building, Job job) {
		JsonObject data = new JsonObject();
		data.addProperty("building", building.id().toString());
		data.addProperty("blocks", building.blocks());
		data.addProperty("x", job.origin().getX());
		data.addProperty("y", job.origin().getY());
		data.addProperty("z", job.origin().getZ());
		Village village = VillageMembers.cachedVillageOf(level, builder);
		if (village != null) {
			data.addProperty("village", village.id.toString());
		}
		return data;
	}

	// The chest next to the bench

	/** Every container next to the Builder's bench (both halves of a double chest count once each). */
	public static List<Container> chests(ServerLevel level, BlockPos bench) {
		Set<BlockPos> positions = new LinkedHashSet<>();
		for (Direction direction : Direction.values()) {
			BlockPos pos = bench.relative(direction);
			BlockEntity entity = level.getBlockEntity(pos);
			if (!(entity instanceof Container)) {
				continue;
			}
			positions.add(pos);
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
				BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
				if (level.getBlockEntity(other) instanceof Container) {
					positions.add(other);
				}
			}
		}
		List<Container> containers = new ArrayList<>();
		for (BlockPos pos : positions) {
			containers.add((Container) level.getBlockEntity(pos));
		}
		return containers;
	}

	/** Whether he can use {@code stack} as {@code item}. Not if there are items in it: that's a player's storage, not a material. */
	private static boolean usable(ItemStack stack, Item item) {
		return stack.is(item) && !stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().hasNext();
	}

	/** How many of {@code item} he can use from {@code containers}. */
	public static int count(List<Container> containers, Item item) {
		int total = 0;
		for (Container container : containers) {
			for (int slot = 0; slot < container.getContainerSize(); slot++) {
				ItemStack stack = container.getItem(slot);
				if (usable(stack, item)) {
					total += stack.getCount();
				}
			}
		}
		return total;
	}

	/** Takes every cost and returns what he took, or takes nothing and returns nothing if any is short. */
	static List<ItemStack> take(List<Container> containers, List<ItemStack> costs) {
		for (ItemStack cost : costs) {
			if (count(containers, cost.getItem()) < cost.getCount()) {
				return List.of();
			}
		}
		List<ItemStack> taken = new ArrayList<>();
		for (ItemStack cost : costs) {
			int left = cost.getCount();
			for (Container container : containers) {
				for (int slot = 0; slot < container.getContainerSize() && left > 0; slot++) {
					ItemStack stack = container.getItem(slot);
					if (usable(stack, cost.getItem())) {
						ItemStack part = container.removeItem(slot, Math.min(left, stack.getCount()));
						taken.add(part);
						left -= part.getCount();
					}
				}
				container.setChanged();
			}
		}
		return taken;
	}

	/** What the rest of the building still needs beyond what's in the chest, most first. */
	public static Map<Item, Integer> stillNeeds(ServerLevel level, Villager builder) {
		Job job = builder.getAttached(JOB);
		BuildingCatalogue.Building building = job == null ? null : BuildingCatalogue.get(level.getServer(), job.building());
		if (building == null) {
			return Map.of();
		}
		Map<Item, Integer> needed = new LinkedHashMap<>();
		List<BuildingCatalogue.Step> steps = building.steps();
		for (int i = job.started() ? job.next() : 0; i < steps.size(); i++) {
			BuildingCatalogue.Step step = steps.get(i);
			if (job.started() && isBuilt(job, i, level.getBlockState(building.place(step, job.origin(), job.rotation())), step.state().rotate(job.rotation()))) {
				continue;
			}
			for (ItemStack cost : step.costs()) {
				needed.merge(cost.getItem(), cost.getCount(), Integer::sum);
			}
		}
		List<Container> chests = benchOf(builder).map(bench -> chests(level, bench)).orElse(List.of());
		Map<Item, Integer> short_ = new LinkedHashMap<>();
		needed.entrySet().stream()
			.map(entry -> Map.entry(entry.getKey(), entry.getValue() - count(chests, entry.getKey())))
			.filter(entry -> entry.getValue() > 0)
			.sorted(Map.Entry.<Item, Integer>comparingByValue().reversed())
			.forEach(entry -> short_.put(entry.getKey(), entry.getValue()));
		return short_;
	}

	// Building

	/**
	 * While the Builder is turned off: a Builder loses the job, as if his bench were gone. His plan goes, what's built
	 * stays, he lets go of the bench, and he's free to take another job.
	 */
	public static void retire(ServerLevel level, Villager villager) {
		dropBlueprint(level, villager);
		villager.removeAttached(JOB);
		BuildGhosts.clear(level, villager);
		villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).ifPresent(site -> {
			ServerLevel siteLevel = level.getServer().getLevel(site.dimension());
			if (siteLevel != null) {
				siteLevel.getPoiManager().release(site.pos());
			}
		});
		villager.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
		villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.NONE));
	}

	/** Called every server tick for each Villager. */
	public static void tick(ServerLevel level, Villager villager) {
		if (!enabled() && isBuilder(villager)) {
			retire(level, villager);
			return;
		}
		Job job = villager.getAttached(JOB);
		if (job == null) {
			return;
		}
		if (!isBuilder(villager)) {
			// He lost his job: the plan goes with it, and what's built stays.
			dropBlueprint(level, villager);
			villager.removeAttached(JOB);
			BuildGhosts.clear(level, villager);
			return;
		}
		if (!job.started()) {
			if ((villager.tickCount + villager.getId()) % 10 == 0) {
				BuildGhosts.showNewcomers(level, villager);
			}
			return;
		}
		BuildingCatalogue.Building building = BuildingCatalogue.get(level.getServer(), job.building());
		if (building != null && (villager.tickCount + villager.getId()) % 20 == 0) {
			goToSite(level, villager, building, job);
		}
		if ((villager.tickCount + villager.getId()) % buildInterval() != 0 || villager.isSleeping()) {
			return;
		}
		if (building != null && !atSite(villager, building, job)) {
			return;
		}
		step(level, villager);
	}

	/** How far {@code builder} is from the building's edge, in blocks. */
	public static double distanceToSite(Villager builder, BuildingCatalogue.Building building, Job job) {
		return Math.sqrt(box(building, job).distanceToSqr(builder.position()));
	}

	/** Whether he's close enough to the building to work on it ({@link #buildRange}). */
	public static boolean atSite(Villager builder, BuildingCatalogue.Building building, Job job) {
		return distanceToSite(builder, building, job) <= buildRange();
	}

	/** Whether he'd walk to the site now: not resting, sheltering from a raid, fleeing, or talking to someone. */
	public static boolean working(Villager builder) {
		var brain = builder.getBrain();
		return !builder.isSleeping() && com.superawesomestuff.craft.village.Talking.with(builder) == null
			&& !brain.isActive(net.minecraft.world.entity.schedule.Activity.REST) && !brain.isActive(net.minecraft.world.entity.schedule.Activity.PANIC)
			&& !brain.isActive(net.minecraft.world.entity.schedule.Activity.RAID) && !brain.isActive(net.minecraft.world.entity.schedule.Activity.PRE_RAID)
			&& !brain.isActive(net.minecraft.world.entity.schedule.Activity.HIDE);
	}

	/**
	 * While he has a building under way, he goes and stands near it whenever he's working, rather than at his bench. At
	 * night he goes to bed as usual, and the building waits until he's back.
	 */
	public static void goToSite(ServerLevel level, Villager builder, BuildingCatalogue.Building building, Job job) {
		if (!working(builder) || distanceToSite(builder, building, job) <= 3) {
			return;
		}
		AABB around = box(building, job).inflate(2);
		int x = (int) Math.floor(Math.max(around.minX, Math.min(around.maxX - 1, builder.getX())));
		int z = (int) Math.floor(Math.max(around.minZ, Math.min(around.maxZ - 1, builder.getZ())));
		BlockPos ground = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, (int) around.minY, z));
		builder.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new net.minecraft.world.entity.ai.memory.WalkTarget(ground, 0.6F, 1));
	}

	/** Tries the Builder's next block. */
	public static Result step(ServerLevel level, Villager builder) {
		Job job = builder.getAttached(JOB);
		if (job == null) {
			return Result.NO_JOB;
		}
		if (!job.started()) {
			return Result.NOT_STARTED;
		}
		BuildingCatalogue.Building building = BuildingCatalogue.get(level.getServer(), job.building());
		if (building == null) {
			return Result.UNKNOWN_BUILDING;
		}
		int next = job.next();
		List<BuildingCatalogue.Step> steps = building.steps();
		for (int skipped = 0; next < steps.size() && skipped < SKIP_PER_STEP; skipped++) {
			BuildingCatalogue.Step step = steps.get(next);
			if (!isBuilt(job, next, level.getBlockState(building.place(step, job.origin(), job.rotation())), step.state().rotate(job.rotation()))) {
				break;
			}
			next++;
		}
		if (next != job.next()) {
			job = job.withNext(next);
			builder.setAttached(JOB, job);
		}
		if (next >= steps.size()) {
			finish(level, builder, building, job);
			return Result.DONE;
		}
		Optional<BlockPos> bench = benchOf(builder);
		if (bench.isEmpty()) {
			return Result.NO_BENCH;
		}
		List<Container> chests = chests(level, bench.get());
		// The next block he can place: anything whose items are missing, or whose spot is blocked, is skipped for now
		// and comes round again once he's placed the rest.
		Result waiting = null;
		for (int i = next; i < steps.size(); i++) {
			BuildingCatalogue.Step step = steps.get(i);
			BlockPos pos = building.place(step, job.origin(), job.rotation());
			BlockState target = step.state().rotate(job.rotation());
			if (!level.isLoaded(pos)) {
				waiting = waiting == null ? Result.IN_THE_WAY : waiting;
				continue;
			}
			BlockState current = level.getBlockState(pos);
			if (isBuilt(job, i, current, target)) {
				continue;
			}
			if (!canBuildInto(current, target)) {
				waiting = waiting == null ? Result.IN_THE_WAY : waiting;
				continue;
			}
			if (!target.getCollisionShape(level, pos).isEmpty()
				&& !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty()) {
				waiting = waiting == null ? Result.SOMEONE_IN_THE_WAY : waiting;
				continue;
			}
			if (step.costs().isEmpty() && !partnerPlaced(level, pos, target)) {
				// A door's top half or a bed's head waits for the half that carries the cost.
				continue;
			}
			ItemStack item = ItemStack.EMPTY;
			if (!step.costs().isEmpty()) {
				if (chests.isEmpty()) {
					return Result.NO_CHEST;
				}
				List<ItemStack> taken = take(chests, step.costs());
				if (taken.isEmpty()) {
					waiting = Result.MISSING;
					continue;
				}
				item = taken.getFirst();
			}
			place(level, pos, target, item);
			BlockSoundSet sound = target.getSounds(level);
			sound.placeSound().ifPresent(place ->
				level.playSound(null, pos, place, SoundSource.BLOCKS, (sound.volume() + 1.0F) / 2.0F, sound.pitch() * 0.8F));
			level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.0);
			builder.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			builder.setAttached(JOB, job.withPlaced(i));
			if (i == next && next + 1 >= steps.size()) {
				finish(level, builder, building, job);
				return Result.DONE;
			}
			return Result.PLACED;
		}
		if (waiting != null) {
			return waiting;
		}
		// All that can be left is half of a door or bed whose other half was broken after he placed it.
		finish(level, builder, building, job);
		return Result.DONE;
	}

	/**
	 * Places {@code target} with everything {@code item} carries, as vanilla does when a player places it: its block state
	 * (a hive's honey), then its block entity's data (a hive's bees, a banner's pattern, a name).
	 */
	private static void place(ServerLevel level, BlockPos pos, BlockState target, ItemStack item) {
		BlockState state = item.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).apply(target);
		for (Property<?> property : HOW_ITS_PLACED) {
			state = copy(property, target, state);
		}
		// Without updating neighbours, so torches and doors stay put while the walls they hang on go up around them.
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		BlockItem.updateCustomBlockEntityTag(level, null, pos, item);
		BlockEntity entity = level.getBlockEntity(pos);
		if (entity != null) {
			entity.applyComponentsFromItemStack(item);
			entity.setChanged();
		}
	}

	private static <T extends Comparable<T>> BlockState copy(Property<T> property, BlockState from, BlockState to) {
		return from.getOptionalValue(property).map(value -> to.trySetValue(property, value)).orElse(to);
	}

	/** For the free half of a pair (a door's or tall plant's top, a bed's head): whether the other half is already there. */
	private static boolean partnerPlaced(ServerLevel level, BlockPos pos, BlockState target) {
		if (target.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return level.getBlockState(pos.below()).is(target.getBlock());
		}
		if (target.hasProperty(BlockStateProperties.BED_PART)
			&& target.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			Direction facing = target.getValue(BlockStateProperties.HORIZONTAL_FACING);
			return level.getBlockState(pos.relative(facing.getOpposite())).is(target.getBlock());
		}
		return true;
	}

	private static void finish(ServerLevel level, Villager builder, BuildingCatalogue.Building building, Job job) {
		builder.removeAttached(JOB);
		level.broadcastEntityEvent(builder, (byte) 14);
		JsonObject data = describe(level, builder, building, job);
		PlaytestLog.worldEvent("builder_finished", data);
		job.owner().map(level.getServer().getPlayerList()::getPlayer).ifPresent(owner ->
			owner.sendSystemMessage(Component.translatable("superawesomecraft.builder.finished", building.name())));
	}

	/** Shows the Builder's plan to players nearby, if he has one that hasn't started. */
	public static void showPreview(ServerLevel level, Villager builder) {
		BuildGhosts.show(level, builder);
	}
}
