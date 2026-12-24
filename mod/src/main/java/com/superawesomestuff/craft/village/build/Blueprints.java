package com.superawesomestuff.craft.village.build;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.VillageConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import org.jspecify.annotations.Nullable;

/**
 * Blueprints (docs/season-1/villages/README.md#the-builder): how players tell the Builder what to build and where.
 *
 * <ul>
 * <li>Craft a blank blueprint (Paper and Blue Dye). Put it in the Builder's Bench and choose a building.</li>
 * <li>Right-click a block with it to place the building's ghost there, door facing you; right-click again to move it.</li>
 * <li>Put it in the Builder's slot: he shows what it needs and what's in the way. Start, then take it back.</li>
 * <li>Or copy your own build: with a blank blueprint, right-click two opposite corners (any blocks, natural or not), sneak
 * and scroll to grow or shrink the side you face (so the box can reach into the air), then stand facing where the door
 * should be and shift-right-click to lock it in ({@link CustomBlueprints}).</li>
 * <li>A blueprint alone in the crafting grid goes back to blank.</li>
 * </ul>
 */
public final class Blueprints {
	/** The outline of a blueprint, shown in empty slots that take one. */
	static final Identifier EMPTY_SLOT = SuperAwesomeCraft.id("container/slot/blueprint");

	/** What a blueprint holds. All empty is a blank blueprint. */
	public record Data(Optional<Identifier> building, String label, Optional<GlobalPos> cornerA, Optional<GlobalPos> cornerB,
		Optional<GlobalPos> origin, Rotation rotation) {
		public static final Data BLANK = new Data(Optional.empty(), "", Optional.empty(), Optional.empty(), Optional.empty(), Rotation.NONE);
		public static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.optionalFieldOf("building").forGetter(Data::building),
			Codec.STRING.optionalFieldOf("label", "").forGetter(Data::label),
			GlobalPos.CODEC.optionalFieldOf("corner_a").forGetter(Data::cornerA),
			GlobalPos.CODEC.optionalFieldOf("corner_b").forGetter(Data::cornerB),
			GlobalPos.CODEC.optionalFieldOf("origin").forGetter(Data::origin),
			Rotation.CODEC.optionalFieldOf("rotation", Rotation.NONE).forGetter(Data::rotation)
		).apply(i, Data::new));

		public boolean blank() {
			return this.building.isEmpty();
		}

		public boolean custom() {
			return this.building.map(CustomBlueprints::isCustom).orElse(false);
		}

		Data withBuilding(Identifier building, String label) {
			return new Data(Optional.of(building), label, Optional.empty(), Optional.empty(), Optional.empty(), Rotation.NONE);
		}

		Data withCorners(Optional<GlobalPos> a, Optional<GlobalPos> b) {
			return new Data(this.building, this.label, a, b, this.origin, this.rotation);
		}

		Data placed(@Nullable GlobalPos origin, Rotation rotation) {
			return new Data(this.building, this.label, this.cornerA, this.cornerB, Optional.ofNullable(origin), rotation);
		}
	}

	public static final DataComponentType<Data> DATA = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, SuperAwesomeCraft.id("blueprint"),
		DataComponentType.<Data>builder().persistent(Data.CODEC).networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Data.CODEC)).build());
	public static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id("blueprint"));
	public static final Item BLUEPRINT = Registry.register(BuiltInRegistries.ITEM, KEY, new BlueprintItem(new Item.Properties().setId(KEY).stacksTo(1)));
	/** The ghost key for a held blueprint's placement, shown only to its holder (Builders' ghosts use their entity ids). */
	public static final int GHOST = -1;
	/** What each player was last sent as their held blueprint's ghost. */
	private static final Map<UUID, String> SHOWN = new HashMap<>();

	private Blueprints() {
	}

	static void init() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(Blueprints::forget);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(Nudge.TYPE, Nudge.CODEC);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(Nudge.TYPE, (nudge, context) ->
			nudge(context.player().level(), held(context.player()), nudge.side(), nudge.amount()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 5 == 0) {
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					showGhost(player);
				}
			}
		});
	}

	public static Data data(ItemStack stack) {
		return stack.getOrDefault(DATA, Data.BLANK);
	}

	/** The blueprint {@code player} is holding, main hand first, or empty. */
	public static ItemStack held(Player player) {
		for (InteractionHand hand : InteractionHand.values()) {
			if (player.getItemInHand(hand).is(BLUEPRINT)) {
				return player.getItemInHand(hand);
			}
		}
		return ItemStack.EMPTY;
	}

	/** Picks a building for a blueprint, at the bench. A blueprint that already had one starts over. */
	public static void choose(ItemStack stack, BuildingCatalogue.Building building) {
		stack.set(DATA, data(stack).withBuilding(building.id(), building.name()));
		drawn(stack);
	}

	/** A blueprint with a building on it looks drawn on: a blue map instead of blank blue paper. */
	private static void drawn(ItemStack stack) {
		stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, SuperAwesomeCraft.id("blueprint_drawn"));
	}

	/**
	 * Places a blueprint's building at {@code anchor} (the block next to the face clicked): its door side faces
	 * {@code player}, centred on the anchor and running away from them, its floor level with it.
	 */
	public static boolean place(ServerLevel level, Player player, ItemStack stack, BlockPos anchor) {
		Data data = data(stack);
		BuildingCatalogue.Building building = data.building().map(id -> BuildingCatalogue.get(level.getServer(), id)).orElse(null);
		if (building == null) {
			return false;
		}
		Direction facing = player.getDirection();
		Rotation rotation = Builders.facingYou(building, facing);
		BlockPos origin = Builders.originInFront(building, rotation, anchor, facing, 0);
		stack.set(DATA, data.placed(GlobalPos.of(level.dimension(), origin), rotation));
		level.playSound(null, anchor, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
		if (player instanceof ServerPlayer serverPlayer) {
			showGhost(serverPlayer);
		}
		return true;
	}

	/**
	 * Marks a corner for a custom blueprint: the first, then the opposite one; a third click starts again. Any block
	 * clicked is part of the box, natural or not.
	 */
	public static void corner(ServerLevel level, Player player, ItemStack stack, BlockPos pos) {
		Data data = data(stack);
		GlobalPos here = GlobalPos.of(level.dimension(), pos);
		boolean second = data.cornerA().isPresent() && data.cornerB().isEmpty() && data.cornerA().get().dimension().equals(level.dimension());
		if (!second) {
			stack.set(DATA, data.withCorners(Optional.of(here), Optional.empty()));
			player.sendSystemMessage(Component.translatable("superawesomecraft.blueprint.corner_one", pos.getX(), pos.getY(), pos.getZ()));
			return;
		}
		BlockPos a = data.cornerA().get().pos();
		stack.set(DATA, data.withCorners(Optional.of(GlobalPos.of(level.dimension(), BlockPos.min(a, pos))), Optional.of(GlobalPos.of(level.dimension(), BlockPos.max(a, pos)))));
		int[] size = size(a, pos);
		int max = maxSize();
		if (size[0] > max || size[1] > max || size[2] > max) {
			player.sendSystemMessage(Component.translatable("superawesomecraft.blueprint.too_big", size[0], size[1], size[2], max));
		} else {
			player.sendSystemMessage(Component.translatable("superawesomecraft.blueprint.corner_two", size[0], size[1], size[2]));
		}
	}

	/**
	 * Grows (or with a negative {@code amount}, shrinks) a custom blueprint's box on its {@code side}, a block at a time,
	 * so it can reach into the air without marker blocks. It never shrinks below one block thick nor grows past
	 * {@link #maxSize}. Returns false if there's no box to change.
	 */
	public static boolean nudge(ServerLevel level, ItemStack stack, Direction side, int amount) {
		Data data = data(stack);
		if (!data.blank() || data.cornerA().isEmpty() || data.cornerB().isEmpty() || !data.cornerA().get().dimension().equals(level.dimension())) {
			return false;
		}
		BlockPos min = BlockPos.min(data.cornerA().get().pos(), data.cornerB().get().pos());
		BlockPos max = BlockPos.max(data.cornerA().get().pos(), data.cornerB().get().pos());
		int step = Integer.signum(amount);
		if (side.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
			max = max.relative(side, step);
		} else {
			min = min.relative(side, step);
		}
		int[] size = size(min, max);
		if (max.getX() < min.getX() || max.getY() < min.getY() || max.getZ() < min.getZ()
			|| size[0] > maxSize() || size[1] > maxSize() || size[2] > maxSize()) {
			return false;
		}
		stack.set(DATA, data.withCorners(Optional.of(GlobalPos.of(level.dimension(), min)), Optional.of(GlobalPos.of(level.dimension(), max))));
		return true;
	}

	/** Sneak-scrolling with a blueprint: grow or shrink its box on the side the player faces. */
	public record Nudge(Direction side, int amount) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Nudge> TYPE = new Type<>(SuperAwesomeCraft.id("blueprint_nudge"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Nudge> CODEC =
			net.minecraft.network.codec.StreamCodec.composite(
				Direction.STREAM_CODEC, Nudge::side,
				ByteBufCodecs.VAR_INT, Nudge::amount,
				Nudge::new);

		@Override
		public Type<Nudge> type() {
			return TYPE;
		}
	}

	private static int[] size(BlockPos a, BlockPos b) {
		return new int[] {Math.abs(a.getX() - b.getX()) + 1, Math.abs(a.getY() - b.getY()) + 1, Math.abs(a.getZ() - b.getZ()) + 1};
	}

	/** The biggest custom blueprint, in blocks along each side (config). */
	public static int maxSize() {
		return VillageConfig.get().builder.maxBlueprintSize;
	}

	/**
	 * Locks in a custom blueprint: copies the box between its corners, with the door on the side {@code player} faces
	 * from. Returns false (and says why) if the corners aren't set, the box is too big or holds nothing to build.
	 */
	public static boolean lock(ServerLevel level, Player player, ItemStack stack) {
		Data data = data(stack);
		if (data.cornerA().isEmpty() || data.cornerB().isEmpty() || !data.cornerA().get().dimension().equals(level.dimension())
			|| !data.cornerB().get().dimension().equals(level.dimension())) {
			player.sendSystemMessage(Component.translatable("superawesomecraft.blueprint.need_corners"));
			return false;
		}
		BlockPos a = data.cornerA().get().pos();
		BlockPos b = data.cornerB().get().pos();
		int[] size = size(a, b);
		int max = maxSize();
		if (size[0] > max || size[1] > max || size[2] > max) {
			player.sendSystemMessage(Component.translatable("superawesomecraft.blueprint.too_big", size[0], size[1], size[2], max));
			return false;
		}
		Identifier id = CustomBlueprints.capture(level, a, b, player.getDirection().getOpposite());
		if (id == null) {
			player.sendSystemMessage(Component.translatable("superawesomecraft.blueprint.nothing_to_copy"));
			return false;
		}
		BuildingCatalogue.Building building = BuildingCatalogue.get(level.getServer(), id);
		stack.set(DATA, data.withBuilding(id, CustomBlueprints.label(building.size())));
		drawn(stack);
		level.playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1.0F, 1.0F);
		player.sendSystemMessage(Component.translatable("superawesomecraft.blueprint.locked", CustomBlueprints.label(building.size()), building.blocks()));
		if (player instanceof ServerPlayer serverPlayer) {
			JsonObject log = new JsonObject();
			log.addProperty("building", id.toString());
			log.addProperty("blocks", building.blocks());
			PlaytestLog.event(serverPlayer, "blueprint_copied", log);
		}
		return true;
	}

	/** Takes a blueprint's placement off it. */
	public static void unplace(ItemStack stack) {
		stack.set(DATA, data(stack).placed(null, Rotation.NONE));
	}

	/** Sends {@code player} the ghost of the placed blueprint they're holding, or takes it away once they aren't. */
	static void showGhost(ServerPlayer player) {
		ServerLevel level = player.level();
		ItemStack stack = held(player);
		Data data = data(stack);
		BuildingCatalogue.Building building = null;
		String key = null;
		if (!stack.isEmpty() && data.origin().isPresent() && data.origin().get().dimension().equals(level.dimension())) {
			building = data.building().map(id -> BuildingCatalogue.get(level.getServer(), id)).orElse(null);
			if (building != null) {
				key = building.id() + "@" + data.origin().get().pos() + "/" + data.rotation();
			}
		}
		String shown = SHOWN.get(player.getUUID());
		if (key == null) {
			if (shown != null) {
				SHOWN.remove(player.getUUID());
				BuildGhosts.sendBlueprint(player, null, BlockPos.ZERO, Rotation.NONE);
			}
			return;
		}
		if (!key.equals(shown)) {
			SHOWN.put(player.getUUID(), key);
			BuildGhosts.sendBlueprint(player, building, data.origin().get().pos(), data.rotation());
		}
	}

	/** Forgets what was shown, for example when the server stops. */
	static void forget(MinecraftServer server) {
		SHOWN.clear();
	}

	/** The blueprint item: what right-clicking does depends on what's on it. */
	public static final class BlueprintItem extends Item {
		public BlueprintItem(Properties properties) {
			super(properties);
		}

		@Override
		public Component getName(ItemStack stack) {
			Data data = data(stack);
			if (data.blank()) {
				return Component.translatable("item.superawesomecraft.blueprint.blank");
			}
			return Component.translatable(data.custom() ? "item.superawesomecraft.blueprint.custom" : "item.superawesomecraft.blueprint.named", data.label());
		}

		@Override
		public boolean isFoil(ItemStack stack) {
			return data(stack).origin().isPresent();
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			Player player = context.getPlayer();
			if (player == null || !Builders.enabled()) {
				return InteractionResult.PASS;
			}
			if (context.getLevel().getBlockState(context.getClickedPos()).is(Builders.BENCH)) {
				// The bench's own handler opens the catalogue.
				return InteractionResult.PASS;
			}
			if (!(context.getLevel() instanceof ServerLevel level)) {
				return InteractionResult.SUCCESS;
			}
			ItemStack stack = context.getItemInHand();
			Data data = data(stack);
			if (data.blank()) {
				if (player.isSecondaryUseActive()) {
					lock(level, player, stack);
				} else {
					corner(level, player, stack, context.getClickedPos());
				}
			} else if (player.isSecondaryUseActive()) {
				unplace(stack);
			} else {
				place(level, player, stack, context.getClickedPos().relative(context.getClickedFace()));
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!player.isSecondaryUseActive() || !Builders.enabled()) {
				return InteractionResult.PASS;
			}
			if (level instanceof ServerLevel serverLevel) {
				ItemStack stack = player.getItemInHand(hand);
				if (data(stack).blank()) {
					lock(serverLevel, player, stack);
				} else {
					unplace(stack);
				}
			}
			return InteractionResult.SUCCESS;
		}
	}

}
