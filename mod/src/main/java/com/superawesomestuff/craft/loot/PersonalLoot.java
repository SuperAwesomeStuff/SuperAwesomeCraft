package com.superawesomestuff.craft.loot;

import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Generated loot is per player (docs/season-1/loot/README.md). A structure's chest, barrel, shulker box or chest minecart
 * still holding its loot table never unpacks it: each player who opens it gets their own copy, rolled the first time
 * they open it and kept in {@link PersonalLootData}, so a friend who got there first never empties it for everyone. The
 * Elytra in an End City's item frame works the same way: each player can take one.
 *
 * <p>So one player can't lose it for the others, a loot container only breaks for a player who's sneaking (it then drops
 * nothing but itself), explosions leave it alone, hoppers can't reach in, and a loot chest minecart only takes damage
 * from a sneaking player. This replaces the Lootr mod, which the modpack carried until 26.4; worlds that had it are
 * converted by {@link LootrConversion}.
 */
public final class PersonalLoot {
	/** The entity tag that marks an item frame as per player (End City Elytra). */
	public static final String FRAME_TAG = "superawesomecraft.personal_loot";
	/** The containers each player has open, so a lid stays open while they look inside their copy. */
	private static final Map<ContainerUser, Set<PersonalContainer>> OPEN = new WeakHashMap<>();

	private PersonalLoot() {
	}

	public static void init() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(level instanceof ServerLevel server) || !isPersonal(blockEntity)) {
				return true;
			}
			if (!player.getAbilities().instabuild && !player.isShiftKeyDown()) {
				player.sendOverlayMessage(Component.translatable("superawesomecraft.loot.sneak_to_break"));
				return false;
			}
			PersonalLootData.get(server.getServer()).remove(key(server, pos));
			return true;
		});
		ServerLifecycleEvents.SERVER_STARTED.register(LootrConversion::importData);
	}

	/** Whether a block entity is a loot container that each player loots separately. */
	public static boolean isPersonal(@Nullable BlockEntity blockEntity) {
		return blockEntity instanceof RandomizableContainerBlockEntity container
			&& (container instanceof ChestBlockEntity || container instanceof BarrelBlockEntity || container instanceof ShulkerBoxBlockEntity)
			&& container.getLootTable() != null && container.getLevel() instanceof ServerLevel;
	}

	/** Whether an entity is a loot chest minecart that each player loots separately. */
	public static boolean isPersonal(Entity entity) {
		return entity instanceof MinecartChest cart && cart.getContainerLootTable() != null && cart.level() instanceof ServerLevel;
	}

	public static boolean isPersonalAt(Level level, BlockPos pos) {
		return isPersonal(level.getBlockEntity(pos));
	}

	/** Whether a damage source may break a loot container: a sneaking or creative player, or /kill. */
	public static boolean mayBreak(DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return true;
		}
		return source.getEntity() instanceof Player player && (player.getAbilities().instabuild || player.isShiftKeyDown());
	}

	static String key(Level level, BlockPos pos) {
		return level.dimension().identifier() + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	static String key(Entity entity) {
		return "entity@" + entity.getUUID();
	}

	/** The menu a player sees when they open a loot block: their own copy of it. */
	public static AbstractContainerMenu blockMenu(int containerId, Inventory inventory, ServerPlayer player, RandomizableContainerBlockEntity block) {
		PersonalContainer container = forBlock(player, block);
		return block instanceof ShulkerBoxBlockEntity
			? new ShulkerBoxMenu(containerId, inventory, container)
			: ChestMenu.threeRows(containerId, inventory, container);
	}

	/** The player's copy of a loot block. */
	public static PersonalContainer forBlock(ServerPlayer player, RandomizableContainerBlockEntity block) {
		ServerLevel level = (ServerLevel) block.getLevel();
		BlockPos pos = block.getBlockPos();
		return copy(player, level, key(level, pos), block, pos, block.getLootTable(), block.getLootTableSeed(), Vec3.atCenterOf(pos));
	}

	/** The menu a player sees when they open a loot chest minecart. */
	public static AbstractContainerMenu cartMenu(int containerId, Inventory inventory, ServerPlayer player, MinecartChest cart) {
		ServerLevel level = (ServerLevel) cart.level();
		PersonalContainer container = copy(player, level, key(cart), cart, null, cart.getContainerLootTable(), cart.getContainerLootTableSeed(),
			cart.position());
		return ChestMenu.threeRows(containerId, inventory, container);
	}

	/**
	 * A double chest where either half still has its loot: each looted half is the player's copy, so the two halves open
	 * together as in vanilla. Null if neither half is a loot chest.
	 */
	public static @Nullable MenuProvider doubleChest(BlockState state, Level level, BlockPos pos) {
		if (state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
			return null;
		}
		BlockPos otherPos = pos.relative(ChestBlock.getConnectedDirection(state));
		if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity here) || !(level.getBlockEntity(otherPos) instanceof ChestBlockEntity other)
			|| (!isPersonal(here) && !isPersonal(other))) {
			return null;
		}
		// Vanilla puts the right-hand half first.
		ChestBlockEntity first = state.getValue(ChestBlock.TYPE) == ChestType.RIGHT ? here : other;
		ChestBlockEntity second = first == here ? other : here;
		return new MenuProvider() {
			@Override
			public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
				if (!(player instanceof ServerPlayer serverPlayer) || !first.canOpen(player) || !second.canOpen(player)) {
					return null;
				}
				return ChestMenu.sixRows(containerId, inventory, new net.minecraft.world.CompoundContainer(half(serverPlayer, first), half(serverPlayer, second)));
			}

			@Override
			public Component getDisplayName() {
				if (first.hasCustomName()) {
					return first.getDisplayName();
				}
				return second.hasCustomName() ? second.getDisplayName() : Component.translatable("container.chestDouble");
			}
		};
	}

	private static Container half(ServerPlayer player, ChestBlockEntity chest) {
		return isPersonal(chest) ? forBlock(player, chest) : chest;
	}

	private static PersonalContainer copy(ServerPlayer player, ServerLevel level, String key, Container source, @Nullable BlockPos pos,
		ResourceKey<LootTable> lootTable, long seed, Vec3 origin) {
		PersonalLootData data = PersonalLootData.get(level.getServer());
		List<ItemStack> items = data.inventory(key, player.getUUID());
		if (items == null) {
			items = roll(player, level, source.getContainerSize(), lootTable, seed, origin);
			data.putInventory(key, player.getUUID(), items);
			PlaytestLog.count(player, "loot_containers_opened", 1);
		}
		return new PersonalContainer(source, data, key, player.getUUID(), pos, items);
	}

	/**
	 * The player's own roll of a loot table, as vanilla's unpacking would fill the container for them. A seeded container
	 * still gives each player a different roll, but always the same one for the same player.
	 */
	static List<ItemStack> roll(ServerPlayer player, ServerLevel level, int size, ResourceKey<LootTable> lootTable, long seed, Vec3 origin) {
		LootTable table = level.getServer().reloadableRegistries().getLootTable(lootTable);
		CriteriaTriggers.GENERATE_LOOT.trigger(player, lootTable);
		LootParams params = new LootParams.Builder(level)
			.withParameter(LootContextParams.ORIGIN, origin)
			.withLuck(player.getLuck())
			.withParameter(LootContextParams.THIS_ENTITY, player)
			.create(LootContextParamSets.CHEST);
		SimpleContainer filled = new SimpleContainer(size);
		long playerSeed = seed == 0L ? 0L : seed ^ player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits();
		table.fill(filled, params, playerSeed == 0L ? 1L : playerSeed);
		List<ItemStack> items = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			items.add(filled.getItem(i).copy());
		}
		return items;
	}

	/**
	 * A player hits a loot item frame: they get their own copy of its item (once), and the frame keeps it for everyone
	 * else. Returns whether they got something.
	 */
	public static boolean takeFromFrame(ServerPlayer player, ItemFrame frame) {
		ServerLevel level = (ServerLevel) frame.level();
		PersonalLootData data = PersonalLootData.get(level.getServer());
		String key = key(frame);
		if (data.hasTaken(key, player.getUUID())) {
			player.sendOverlayMessage(Component.translatable("superawesomecraft.loot.already_taken"));
			return false;
		}
		data.markTaken(key, player.getUUID());
		ItemStack item = frame.getItem().copyWithCount(1);
		player.getInventory().placeItemBackInInventory(item, net.minecraft.util.Prediction.SERVER_ONLY);
		level.playSound(null, frame.getX(), frame.getY(), frame.getZ(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.PLAYERS, 1.0F, 1.0F);
		PlaytestLog.count(player, "loot_frames_taken", 1);
		return true;
	}

	public static boolean isPersonalFrame(Entity entity) {
		return entity instanceof ItemFrame frame && frame.entityTags().contains(FRAME_TAG) && !frame.getItem().isEmpty();
	}

	/** Forgets a loot chest minecart that's been destroyed. */
	public static void forget(Entity entity) {
		if (entity.level() instanceof ServerLevel level) {
			PersonalLootData.get(level.getServer()).remove(key(entity));
		}
	}

	static void opened(ContainerUser user, PersonalContainer container) {
		OPEN.computeIfAbsent(user, u -> new HashSet<>()).add(container);
	}

	static void closed(ContainerUser user, PersonalContainer container) {
		Set<PersonalContainer> open = OPEN.get(user);
		if (open != null) {
			open.remove(container);
			if (open.isEmpty()) {
				OPEN.remove(user);
			}
		}
	}

	/** Whether the user is looking into their copy of the loot block at {@code pos}, so its lid stays open. */
	public static boolean hasOpen(ContainerUser user, BlockPos pos) {
		Set<PersonalContainer> open = OPEN.get(user);
		if (open == null) {
			return false;
		}
		for (PersonalContainer container : open) {
			if (pos.equals(container.pos())) {
				return true;
			}
		}
		return false;
	}

	/** For tests: the per-player copy a player has of a container, or null. */
	public static @Nullable List<ItemStack> stored(ServerLevel level, BlockPos pos, UUID player) {
		return PersonalLootData.get(level.getServer()).inventory(key(level, pos), player);
	}
}
