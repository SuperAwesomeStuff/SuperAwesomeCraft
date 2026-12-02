package com.superawesomestuff.craft.village.build;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The ghost of a planned building (docs/season-1/villages/README.md#the-builder), drawn like a Litematica schematic
 * (docs/research/litematica-rendering.md): every block of the design where it will go, so players can see which way it
 * faces before the Builder starts.
 *
 * <p>The server sends the plan's blocks to players nearby; their client draws them ({@code BuildGhostRenderer}) and
 * compares each with the world as it is, so blocks placed or in the way show at once. The same block list, unturned,
 * feeds the 3D preview on the Builder's screen ({@link Preview}).
 */
public final class BuildGhosts {
	/** Ghosts in 0.2.9 were block display entities with this tag; any left in a world are removed when they load. */
	public static final String OLD_ENTITY_TAG = "superawesomecraft_build_ghost";
	/** How far from the building players see its ghost. */
	/** Players within this many blocks of a plan see its ghost (config). */
	public static int range() {
		return com.superawesomestuff.craft.village.VillageConfig.get().builder.ghostRange;
	}

	/** One block of a building: where it goes and what goes there. */
	public record GhostBlock(BlockPos pos, BlockState state) {
		public static final StreamCodec<RegistryFriendlyByteBuf, GhostBlock> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, GhostBlock::pos,
			ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY), GhostBlock::state,
			GhostBlock::new
		);
	}

	/** A Builder's plan to draw in the world. No blocks means the plan is gone. {@code min}/{@code max} bound it. */
	public record Payload(int builder, List<GhostBlock> blocks, BlockPos min, BlockPos max) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(SuperAwesomeCraft.id("build_ghost"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Payload::builder,
			GhostBlock.CODEC.apply(ByteBufCodecs.list()), Payload::blocks,
			BlockPos.STREAM_CODEC, Payload::min,
			BlockPos.STREAM_CODEC, Payload::max,
			Payload::new
		);

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	/** A building's blocks, unturned and relative to its corner, for the preview on the Builder's screen. */
	public record Preview(String building, int sizeX, int sizeY, int sizeZ, List<GhostBlock> blocks) implements CustomPacketPayload {
		public static final Type<Preview> TYPE = new Type<>(SuperAwesomeCraft.id("building_preview"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Preview> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Preview::building,
			ByteBufCodecs.VAR_INT, Preview::sizeX,
			ByteBufCodecs.VAR_INT, Preview::sizeY,
			ByteBufCodecs.VAR_INT, Preview::sizeZ,
			GhostBlock.CODEC.apply(ByteBufCodecs.list()), Preview::blocks,
			Preview::new
		);

		@Override
		public Type<Preview> type() {
			return TYPE;
		}
	}

	/** Which players each Builder's ghost has been sent to. */
	private static final Map<UUID, Set<UUID>> VIEWERS = new HashMap<>();

	private BuildGhosts() {
	}

	static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Preview.TYPE, Preview.CODEC);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(OLD_ENTITY_TAG)) {
				entity.discard();
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Villager villager && entity.level() instanceof ServerLevel level) {
				clear(level, villager);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> VIEWERS.clear());
	}

	/** Every block of the Builder's plan where it will go, or nothing if there's no plan or he's started. */
	public static List<GhostBlock> blocks(ServerLevel level, Villager builder) {
		Builders.Job job = builder.getAttached(Builders.JOB);
		BuildingCatalogue.Building building = job == null ? null : BuildingCatalogue.get(level.getServer(), job.building());
		if (job == null || job.started() || building == null) {
			return List.of();
		}
		List<GhostBlock> blocks = new ArrayList<>(building.blocks());
		for (BuildingCatalogue.Step step : building.steps()) {
			blocks.add(new GhostBlock(building.place(step, job.origin(), job.rotation()), step.state().rotate(job.rotation())));
		}
		return blocks;
	}

	public static boolean showing(Villager builder) {
		return VIEWERS.containsKey(builder.getUUID());
	}

	/** The players who've been sent this Builder's ghost. */
	public static Set<UUID> viewers(Villager builder) {
		return VIEWERS.getOrDefault(builder.getUUID(), Set.of());
	}

	/** Sends the plan's ghost to everyone nearby (or tells them it's gone). */
	public static void show(ServerLevel level, Villager builder) {
		List<GhostBlock> blocks = blocks(level, builder);
		if (blocks.isEmpty()) {
			clear(level, builder);
			return;
		}
		Payload payload = payload(level, builder, blocks);
		Set<UUID> viewers = VIEWERS.computeIfAbsent(builder.getUUID(), id -> new HashSet<>());
		for (ServerPlayer player : level.players()) {
			if (near(payload, player)) {
				send(player, payload);
				viewers.add(player.getUUID());
			}
		}
	}

	/** Sends the ghost to players who've come near since it was last sent. */
	static void showNewcomers(ServerLevel level, Villager builder) {
		Set<UUID> viewers = VIEWERS.get(builder.getUUID());
		if (viewers == null) {
			show(level, builder);
			return;
		}
		Payload payload = null;
		for (ServerPlayer player : level.players()) {
			if (viewers.contains(player.getUUID())) {
				continue;
			}
			if (payload == null) {
				List<GhostBlock> blocks = blocks(level, builder);
				if (blocks.isEmpty()) {
					return;
				}
				payload = payload(level, builder, blocks);
			}
			if (near(payload, player)) {
				send(player, payload);
				viewers.add(player.getUUID());
			}
		}
	}

	/** Tells everyone who saw the ghost that it's gone. */
	public static void clear(ServerLevel level, Villager builder) {
		Set<UUID> viewers = VIEWERS.remove(builder.getUUID());
		if (viewers == null) {
			return;
		}
		Payload gone = new Payload(builder.getId(), List.of(), BlockPos.ZERO, BlockPos.ZERO);
		for (UUID id : viewers) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null) {
				send(player, gone);
			}
		}
	}

	private static boolean near(Payload payload, ServerPlayer player) {
		return new AABB(net.minecraft.world.phys.Vec3.atLowerCornerOf(payload.min), net.minecraft.world.phys.Vec3.atLowerCornerOf(payload.max).add(1, 1, 1)).inflate(range()).contains(player.position());
	}

	private static Payload payload(ServerLevel level, Villager builder, List<GhostBlock> blocks) {
		Builders.Job job = builder.getAttached(Builders.JOB);
		BuildingCatalogue.Building building = BuildingCatalogue.get(level.getServer(), job.building());
		AABB box = Builders.box(building, job);
		return new Payload(builder.getId(), blocks, BlockPos.containing(box.minX, box.minY, box.minZ),
			BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1));
	}

	private static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/**
	 * Sends {@code player} the ghost of the blueprint they're holding, placed at {@code origin}, or (with no building)
	 * takes it away. It's keyed {@link Blueprints#GHOST}, so it never clashes with a Builder's ghost.
	 */
	static void sendBlueprint(ServerPlayer player, BuildingCatalogue.@org.jspecify.annotations.Nullable Building building, BlockPos origin,
		net.minecraft.world.level.block.Rotation rotation) {
		if (building == null) {
			send(player, new Payload(Blueprints.GHOST, List.of(), BlockPos.ZERO, BlockPos.ZERO));
			return;
		}
		List<GhostBlock> blocks = new ArrayList<>(building.blocks());
		for (BuildingCatalogue.Step step : building.steps()) {
			blocks.add(new GhostBlock(building.place(step, origin, rotation), step.state().rotate(rotation)));
		}
		AABB box = Builders.box(building, new Builders.Job(building.id(), origin, rotation, false, 0, java.util.Optional.empty()));
		send(player, new Payload(Blueprints.GHOST, blocks, BlockPos.containing(box.minX, box.minY, box.minZ),
			BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1)));
	}

	/** Sends a building's blocks for the Builder's screen to show. */
	static void sendPreview(ServerPlayer player, BuildingCatalogue.Building building) {
		List<GhostBlock> blocks = new ArrayList<>(building.blocks());
		for (BuildingCatalogue.Step step : building.steps()) {
			blocks.add(new GhostBlock(step.pos(), step.state()));
		}
		send(player, new Preview(building.id().toString(), building.size().getX(), building.size().getY(), building.size().getZ(), blocks));
	}
}
