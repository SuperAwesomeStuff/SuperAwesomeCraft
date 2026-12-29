package com.superawesomestuff.craft.teleport;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.mount.MountTeleport;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.InstantaneousMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetPotionFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Potion of Teleportation (docs/season-1/teleportation/README.md). Holding it, a player picks a target on screen: another
 * player's head, or the home symbol straight down. The client tells the server what's selected ({@link Select}); the potion
 * can only be drunk while that's a valid target, and finishing it teleports there: to the player (same dimension), or to the
 * respawn point (any dimension), with the mount they ride ({@link MountTeleport}). Brewed from an Awkward Potion and an Ender
 * Pearl ({@code data/superawesomecraft/recipe/brewing/teleportation.json}); structure chests get an extra 15% roll of 3–5.
 */
public final class Teleportation {
	public static final float CHEST_CHANCE = 0.15F;
	public static final int CHEST_MIN = 3;
	public static final int CHEST_MAX = 5;

	public static final Holder<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, SuperAwesomeCraft.id("teleportation"),
		new TeleportEffect());
	public static final Holder<Potion> POTION = Registry.registerForHolder(BuiltInRegistries.POTION, SuperAwesomeCraft.id("teleportation"),
		new Potion("teleportation", new MobEffectInstance(EFFECT, 1)));

	/** What a player has selected while holding the potion: home, or a player. */
	public record Selection(boolean home, @Nullable UUID player) {
		public static final Selection HOME = new Selection(true, null);
	}

	/** Client to server: the current selection ({@code home}, a player, or nothing). */
	public record Select(boolean home, Optional<UUID> player) implements CustomPacketPayload {
		public static final Type<Select> TYPE = new Type<>(SuperAwesomeCraft.id("teleport_select"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Select> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, Select::home, ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Select::player, Select::new);

		@Override
		public Type<Select> type() {
			return TYPE;
		}
	}

	private static final Map<UUID, Selection> SELECTED = new ConcurrentHashMap<>();
	/** Set by the client: whether its player has something selected. The server never uses it. */
	public static BooleanSupplier clientHasSelection = () -> false;

	private Teleportation() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(Select.TYPE, Select.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Select.TYPE, (payload, context) ->
			select(context.player(), payload.home() ? Selection.HOME : payload.player().map(id -> new Selection(false, id)).orElse(null)));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SELECTED.remove(handler.player.getUUID()));
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (Set.of("minecraft", SuperAwesomeCraft.MOD_ID).contains(key.identifier().getNamespace()) && key.identifier().getPath().startsWith("chests/")) {
				table.withPool(LootPool.lootPool()
					.setRolls(Holder.direct(new ConstantValue(1)))
					.when(LootItemRandomChanceCondition.randomChance(CHEST_CHANCE))
					.add(LootItem.lootTableItem(net.minecraft.world.item.Items.POTION)
						.apply(SetPotionFunction.setPotion(POTION))
						.apply(SetItemCountFunction.setCount(Holder.direct(new UniformGenerator(Holder.direct(new ConstantValue(CHEST_MIN)), Holder.direct(new ConstantValue(CHEST_MAX))))))));
			}
		});
	}

	public static boolean isPotion(ItemStack stack) {
		PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
		return contents != null && contents.is(POTION);
	}

	public static ItemStack potion(int count) {
		ItemStack stack = PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, POTION);
		stack.setCount(count);
		return stack;
	}

	/** Records what {@code player} has selected (null for nothing). */
	public static void select(ServerPlayer player, @Nullable Selection selection) {
		if (selection == null) {
			SELECTED.remove(player.getUUID());
		} else {
			SELECTED.put(player.getUUID(), selection);
		}
	}

	/** Whether the potion may be drunk now: something is selected, and a selected player is reachable. */
	public static boolean canDrink(Player player) {
		if (player.level().isClientSide()) {
			return clientHasSelection.getAsBoolean();
		}
		return player instanceof ServerPlayer server && target(server) != null;
	}

	/** Where the selection leads, or null if nothing valid is selected. */
	private static @Nullable Object target(ServerPlayer player) {
		Selection selection = SELECTED.get(player.getUUID());
		if (selection == null) {
			return null;
		}
		if (selection.home()) {
			return Selection.HOME;
		}
		ServerPlayer other = player.level().getServer().getPlayerList().getPlayer(selection.player());
		if (other == null || other == player || other.level() != player.level() || other.isSpectator()) {
			return null;
		}
		return other;
	}

	/** The potion was drunk: go where the selection leads. */
	public static void teleport(ServerPlayer player) {
		Object target = target(player);
		if (target == null) {
			return;
		}
		ServerLevel from = player.level();
		Vec3 start = player.position();
		from.playSound(null, start.x, start.y, start.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
		JsonObject data = new JsonObject();
		data.addProperty("from_dimension", from.dimension().identifier().toString());
		data.addProperty("from_x", (int) start.x);
		data.addProperty("from_y", (int) start.y);
		data.addProperty("from_z", (int) start.z);
		TeleportTransition to;
		if (target instanceof ServerPlayer other) {
			to = new TeleportTransition(other.level(), other.position(), Vec3.ZERO, 0, 0, Relative.ROTATION, TeleportTransition.DO_NOTHING);
			data.addProperty("to", "player");
			data.addProperty("target", other.getUUID().toString());
			data.addProperty("target_name", other.getPlainTextName());
		} else {
			to = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
			data.addProperty("to", "home");
		}
		if (!MountTeleport.teleport(player, to)) {
			player.teleport(to);
		}
		player.resetFallDistance();
		Vec3 end = player.position();
		player.level().playSound(null, end.x, end.y, end.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
		data.addProperty("to_dimension", player.level().dimension().identifier().toString());
		if (player.level() == from) {
			data.addProperty("distance", (int) start.distanceTo(end));
		} else {
			data.addProperty("dimension_change", true);
		}
		PlaytestLog.event(player, "teleport_used", data);
	}

	/** The potion's effect: drinking it teleports (splashes and arrows don't exist for it). */
	private static final class TeleportEffect extends InstantaneousMobEffect {
		TeleportEffect() {
			super(MobEffectCategory.BENEFICIAL, 0x8A4FD8);
		}

		@Override
		public void applyInstantaneousEffect(ServerLevel level, @Nullable Entity source, @Nullable Entity owner, LivingEntity mob, int amplification, double scale) {
			if (mob instanceof ServerPlayer player) {
				teleport(player);
			}
		}
	}
}
