package com.superawesomestuff.craft.village.build;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;

/**
 * The Builder's screens (docs/season-1/villages/README.md#the-builder), which are container menus ({@link BenchMenu},
 * {@link BuilderMenu}). This carries what the menus don't: the catalogue entries, the state of a Builder's job (sent when
 * his screen opens and on each refresh), the bench's Choose and Preview ({@link #BENCH} in place of a Builder's id), and
 * the Builder's Start and Stop.
 */
public final class BuilderScreenSync {
	public record Material(Item item, int count) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Material> CODEC = StreamCodec.composite(
			ByteBufCodecs.registry(Registries.ITEM), Material::item,
			ByteBufCodecs.VAR_INT, Material::count,
			Material::new
		);
	}

	public record Entry(String id, String biome, String name, int sizeX, int sizeY, int sizeZ, int blocks, List<Material> materials) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = new StreamCodec<>() {
			@Override
			public Entry decode(RegistryFriendlyByteBuf buf) {
				return new Entry(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
					Material.CODEC.apply(ByteBufCodecs.list()).decode(buf));
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, Entry e) {
				ByteBufCodecs.STRING_UTF8.encode(buf, e.id);
				ByteBufCodecs.STRING_UTF8.encode(buf, e.biome);
				ByteBufCodecs.STRING_UTF8.encode(buf, e.name);
				ByteBufCodecs.VAR_INT.encode(buf, e.sizeX);
				ByteBufCodecs.VAR_INT.encode(buf, e.sizeY);
				ByteBufCodecs.VAR_INT.encode(buf, e.sizeZ);
				ByteBufCodecs.VAR_INT.encode(buf, e.blocks);
				Material.CODEC.apply(ByteBufCodecs.list()).encode(buf, e.materials);
			}
		};
	}

	/** The "builder" of the bench's screen, which belongs to no Builder. */
	public static final int BENCH = -1;
	public static final int NONE = 0;
	public static final int PLANNED = 1;
	public static final int BUILDING = 2;

	/**
	 * The Builder's job. {@code state} is {@link #NONE}, {@link #PLANNED} or {@link #BUILDING}; {@code problems} are lines
	 * saying what's stopping him (no bench, no chest, something in the way); {@code needs} is what the chest is short of.
	 */
	public record Status(int state, String building, String name, int sizeX, int sizeY, int sizeZ, int x, int y, int z, int placed, int total, int inTheWay,
		List<Component> problems, List<Material> needs) {
		public static final Status EMPTY = new Status(NONE, "", "", 0, 0, 0, 0, 0, 0, 0, 0, 0, List.of(), List.of());
		public static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = new StreamCodec<>() {
			@Override
			public Status decode(RegistryFriendlyByteBuf buf) {
				return new Status(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf), Material.CODEC.apply(ByteBufCodecs.list()).decode(buf));
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, Status s) {
				ByteBufCodecs.VAR_INT.encode(buf, s.state);
				ByteBufCodecs.STRING_UTF8.encode(buf, s.building);
				ByteBufCodecs.STRING_UTF8.encode(buf, s.name);
				ByteBufCodecs.VAR_INT.encode(buf, s.sizeX);
				ByteBufCodecs.VAR_INT.encode(buf, s.sizeY);
				ByteBufCodecs.VAR_INT.encode(buf, s.sizeZ);
				ByteBufCodecs.VAR_INT.encode(buf, s.x);
				ByteBufCodecs.VAR_INT.encode(buf, s.y);
				ByteBufCodecs.VAR_INT.encode(buf, s.z);
				ByteBufCodecs.VAR_INT.encode(buf, s.placed);
				ByteBufCodecs.VAR_INT.encode(buf, s.total);
				ByteBufCodecs.VAR_INT.encode(buf, s.inTheWay);
				ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, s.problems);
				Material.CODEC.apply(ByteBufCodecs.list()).encode(buf, s.needs);
			}
		};
	}

	/** {@code buildings} is empty on refreshes: the screen keeps the catalogue it was opened with. */
	public record Payload(int builder, List<Entry> buildings, Status status) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(SuperAwesomeCraft.id("builder"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Payload::builder,
			Entry.CODEC.apply(ByteBufCodecs.list()), Payload::buildings,
			Status.CODEC, Payload::status,
			Payload::new
		);

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	/** A button on the Builder's screen. {@code building} is only used by {@link #PLAN}. */
	public record Action(int builder, int action, String building) implements CustomPacketPayload {
		public static final int PLAN = 1;
		public static final int ROTATE = 2;
		public static final int UP = 3;
		public static final int DOWN = 4;
		public static final int START = 5;
		public static final int CANCEL = 6;
		public static final int REFRESH = 7;
		public static final int PREVIEW = 8;
		/** The screen was closed: the Builder can go back to work. */
		public static final int CLOSE = 9;
		/** At the bench: put {@code building} on the blueprint in hand. */
		public static final int CHOOSE = 10;
		public static final Type<Action> TYPE = new Type<>(SuperAwesomeCraft.id("builder_action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Action::builder,
			ByteBufCodecs.VAR_INT, Action::action,
			ByteBufCodecs.STRING_UTF8, Action::building,
			Action::new
		);

		@Override
		public Type<Action> type() {
			return TYPE;
		}
	}

	private BuilderScreenSync() {
	}

	static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (action, context) -> handle(context.player(), action));
	}

	/** Sends the state of a Builder's job to the player whose screen shows it. */
	public static void sendStatus(ServerPlayer player, ServerLevel level, Villager builder) {
		if (ServerPlayNetworking.canSend(player, Payload.TYPE)) {
			ServerPlayNetworking.send(player, new Payload(builder.getId(), List.of(), status(level, builder)));
		}
	}

	private static void handleBench(ServerPlayer player, ServerLevel level, Action action) {
		Identifier id = Identifier.tryParse(action.building);
		BuildingCatalogue.Building building = id == null ? null : BuildingCatalogue.get(level.getServer(), id);
		if (building == null) {
			return;
		}
		if (action.action == Action.PREVIEW) {
			BuildGhosts.sendPreview(player, building);
		}
	}

	private static void handle(ServerPlayer player, Action action) {
		ServerLevel level = player.level();
		Entity entity = level.getEntity(action.builder);
		if (action.builder == BENCH) {
			handleBench(player, level, action);
			return;
		}
		if (action.action == Action.CLOSE) {
			if (entity instanceof Villager villager) {
				com.superawesomestuff.craft.village.Talking.stop(villager, player);
			}
			return;
		}
		if (!(entity instanceof Villager builder) || !Builders.isBuilder(builder) || !builder.isAlive() || builder.distanceToSqr(player) > 16 * 16) {
			return;
		}
		switch (action.action) {
			case Action.PLAN -> {
				Identifier id = Identifier.tryParse(action.building);
				BuildingCatalogue.Building building = id == null ? null : BuildingCatalogue.get(level.getServer(), id);
				if (building != null) {
					Builders.plan(builder, building, player);
				}
			}
			case Action.ROTATE -> Builders.adjust(builder, 1, 0);
			case Action.UP -> Builders.adjust(builder, 0, 1);
			case Action.DOWN -> Builders.adjust(builder, 0, -1);
			case Action.START -> {
				Builders.Start result = Builders.start(level, builder, player);
				if (result != Builders.Start.STARTED) {
					player.sendSystemMessage(Component.translatable("superawesomecraft.builder.start_" + result.name().toLowerCase()));
				} else {
					// He's started: the blueprint's placement comes off, so it can come back out and be placed again.
					var blueprint = Builders.blueprintOf(builder).copy();
					if (!blueprint.isEmpty()) {
						Blueprints.unplace(blueprint);
						if (player.containerMenu instanceof BuilderMenu menu && menu.builderId() == builder.getId()) {
							menu.replaceBlueprint(blueprint);
						} else {
							Builders.setBlueprint(builder, blueprint);
						}
					}
				}
			}
			case Action.CANCEL -> Builders.cancel(builder);
			case Action.PREVIEW -> {
				Identifier id = Identifier.tryParse(action.building);
				BuildingCatalogue.Building building = id == null ? null : BuildingCatalogue.get(level.getServer(), id);
				if (building != null) {
					BuildGhosts.sendPreview(player, building);
				}
				return;
			}
			default -> {
			}
		}
		sendStatus(player, level, builder);
	}

	public static List<Entry> catalogue(ServerLevel level) {
		List<Entry> entries = new ArrayList<>();
		for (BuildingCatalogue.Building building : BuildingCatalogue.all(level.getServer())) {
			List<Material> materials = new ArrayList<>();
			building.materials().forEach((item, count) -> materials.add(new Material(item, count)));
			entries.add(new Entry(building.id().toString(), building.biome(), building.name(), building.size().getX(), building.size().getY(),
				building.size().getZ(), building.blocks(), materials));
		}
		return entries;
	}

	/** No plan: says what's wrong with the blueprint in his slot, if there is one. */
	private static Status idle(ServerLevel level, Villager builder) {
		var blueprint = Builders.blueprintOf(builder);
		if (blueprint.isEmpty()) {
			return Status.EMPTY;
		}
		Blueprints.Data data = Blueprints.data(blueprint);
		String why;
		if (data.blank()) {
			why = "superawesomecraft.blueprint.blank_to_builder";
		} else if (data.building().map(id -> BuildingCatalogue.get(level.getServer(), id)).orElse(null) == null) {
			why = "superawesomecraft.blueprint.unknown";
		} else if (data.origin().isEmpty()) {
			why = "superawesomecraft.blueprint.not_placed";
		} else {
			why = "superawesomecraft.blueprint.other_dimension";
		}
		return new Status(NONE, "", "", 0, 0, 0, 0, 0, 0, 0, 0, 0, List.of(Component.translatable(why)), List.of());
	}

	public static Status status(ServerLevel level, Villager builder) {
		Builders.Job job = builder.getAttached(Builders.JOB);
		BuildingCatalogue.Building building = job == null ? null : BuildingCatalogue.get(level.getServer(), job.building());
		if (job == null || building == null) {
			return idle(level, builder);
		}
		List<Component> problems = new ArrayList<>();
		var bench = Builders.benchOf(builder);
		if (bench.isEmpty()) {
			problems.add(Component.translatable("superawesomecraft.builder.problem.no_bench"));
		} else if (Builders.chests(level, bench.get()).isEmpty()) {
			problems.add(Component.translatable("superawesomecraft.builder.problem.no_chest"));
		}
		List<BlockPos> inTheWay = Builders.inTheWay(level, building, job, job.started() ? job.next() : 0, job.started() ? 1 : Builders.SHOW_IN_THE_WAY);
		if (!inTheWay.isEmpty()) {
			BlockPos first = inTheWay.get(0);
			Component what = level.getBlockState(first).getBlock().getName();
			problems.add(job.started()
				? Component.translatable("superawesomecraft.builder.problem.waiting_in_the_way", what, first.getX(), first.getY(), first.getZ())
				: Component.translatable("superawesomecraft.builder.problem.in_the_way", inTheWay.size() == 1 ? Component.translatable("superawesomecraft.builder.one_block")
					: Component.translatable("superawesomecraft.builder.blocks", inTheWay.size() >= Builders.SHOW_IN_THE_WAY ? inTheWay.size() + "+" : String.valueOf(inTheWay.size())),
					what, first.getX(), first.getY(), first.getZ()));
		}
		if (job.started() && !Builders.atSite(builder, building, job)) {
			problems.add(Component.translatable("superawesomecraft.builder.problem.too_far"));
		}
		List<Material> needs = new ArrayList<>();
		for (Map.Entry<Item, Integer> entry : Builders.stillNeeds(level, builder).entrySet()) {
			needs.add(new Material(entry.getKey(), entry.getValue()));
		}
		BlockPos corner = job.origin().offset(building.minCorner(job.rotation()));
		return new Status(job.started() ? BUILDING : PLANNED, building.id().toString(), building.name(), building.size().getX(), building.size().getY(),
			building.size().getZ(), corner.getX(), corner.getY(), corner.getZ(),
			job.started() ? job.next() : 0, building.blocks(), inTheWay.size(), problems, needs);
	}
}
