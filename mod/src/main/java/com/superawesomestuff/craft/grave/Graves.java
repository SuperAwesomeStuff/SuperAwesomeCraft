package com.superawesomestuff.craft.grave;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Graves (docs/season-1/graves/README.md). When a player dies, everything they carry goes into a grave that looks like
 * their body, lying where they died. Only they can open it: sneak-right-click puts every item back in the slot it came
 * from, and mining it spills everything. It never despawns. There's no XP in it, because there's no XP.
 */
public final class Graves {
	static final Logger LOGGER = LoggerFactory.getLogger(SuperAwesomeCraft.MOD_ID + "/graves");

	public static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, SuperAwesomeCraft.id("grave"));
	public static final Block BLOCK = Blocks.register(BLOCK_KEY, GraveBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_BROWN).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().noCollision()
		.pushReaction(PushReaction.IMMOVEABLE).sound(BlockSoundSets.WOOL));
	public static final BlockEntityType<GraveBlockEntity> BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		SuperAwesomeCraft.id("grave"), new BlockEntityType<>(GraveBlockEntity::new, Set.of(BLOCK)));

	private Graves() {
	}

	public static void init() {
		GraveConfig.init();
		UseBlockCallback.EVENT.register(Graves::use);
		ServerLifecycleEvents.SERVER_STOPPING.register(Graves::logOpenGraves);
	}

	public static boolean canOpen(Player player, GraveBlockEntity grave) {
		boolean openToAll = player.level().isClientSide() ? grave.openToAll() : !GraveConfig.get().ownerOnly;
		return player.isCreative() || player.getAbilities().instabuild || openToAll || player.getUUID().equals(grave.owner());
	}

	// Dying

	/**
	 * Called just before vanilla drops a dead player's inventory. Moves everything (but Curse of Vanishing items, which
	 * vanilla then destroys) into a new grave, so vanilla drops nothing. Leaves the inventory alone if there's no grave
	 * to make: keepInventory, nothing to keep, graves off, or no room.
	 */
	public static void onDeath(ServerPlayer player, DamageSource source) {
		ServerLevel level = player.level();
		if (!GraveConfig.get().enabled || player.isSpectator() || level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}
		Inventory inventory = player.getInventory();
		List<GraveBlockEntity.Stored> items = new ArrayList<>();
		List<Integer> taken = new ArrayList<>();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (!stack.isEmpty() && !vanishes(stack)) {
				items.add(new GraveBlockEntity.Stored(slot, stack.copy()));
				taken.add(slot);
			}
		}
		// The item on the cursor and in the 2x2 crafting grid would otherwise drop when the screen closes.
		ItemStack carried = player.containerMenu.getCarried();
		boolean takeCarried = !carried.isEmpty() && !vanishes(carried);
		if (takeCarried) {
			items.add(new GraveBlockEntity.Stored(-1, carried.copy()));
		}
		var craft = player.inventoryMenu.getCraftSlots();
		List<Integer> craftTaken = new ArrayList<>();
		for (int i = 0; i < craft.getContainerSize(); i++) {
			ItemStack stack = craft.getItem(i);
			if (!stack.isEmpty() && !vanishes(stack)) {
				items.add(new GraveBlockEntity.Stored(-1, stack.copy()));
				craftTaken.add(i);
			}
		}
		if (items.isEmpty()) {
			return;
		}

		GraveConfig.Settings config = GraveConfig.get();
		BlockPos deathPos = BlockPos.containing(player.position());
		BlockPos pos = GravePlacement.find(level, deathPos, config.searchDistance, config.protectVoidDeaths, config.protectLavaDeaths);
		if (pos == null) {
			JsonObject data = where(level, deathPos);
			data.addProperty("stacks", items.size());
			PlaytestLog.event(player, "grave_placement_failed", data);
			player.sendSystemMessage(Component.translatable("superawesomecraft.grave.no_room").withStyle(ChatFormatting.RED));
			return;
		}

		ItemStack[] worn = new ItemStack[GraveBlockEntity.WORN];
		worn[GraveBlockEntity.WORN_HEAD] = shown(player.getItemBySlot(EquipmentSlot.HEAD));
		worn[GraveBlockEntity.WORN_CHEST] = shown(player.getItemBySlot(EquipmentSlot.CHEST));
		worn[GraveBlockEntity.WORN_LEGS] = shown(player.getItemBySlot(EquipmentSlot.LEGS));
		worn[GraveBlockEntity.WORN_FEET] = shown(player.getItemBySlot(EquipmentSlot.FEET));
		worn[GraveBlockEntity.WORN_MAINHAND] = shown(player.getItemBySlot(EquipmentSlot.MAINHAND));
		worn[GraveBlockEntity.WORN_OFFHAND] = shown(player.getItemBySlot(EquipmentSlot.OFFHAND));

		GraveCause cause = GraveCause.of(player, source);
		float yaw = player.getYRot();
		boolean onBack = true;
		if (cause == GraveCause.DROWN) {
			onBack = false;
		} else if (source.getSourcePosition() != null && (cause == GraveCause.ATTACK || cause == GraveCause.ARROW || cause == GraveCause.EXPLOSION)) {
			// Knocked away from the hit: the head points away from it.
			var from = source.getSourcePosition();
			double dx = player.getX() - from.x;
			double dz = player.getZ() - from.z;
			if (dx * dx + dz * dz > 1.0E-4) {
				float away = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
				// A hit from in front throws you on your back; from behind, on your front.
				float diff = net.minecraft.util.Mth.wrapDegrees(away - player.getYRot());
				onBack = Math.abs(diff) > 90;
				yaw = away;
			}
		}

		// Nobody falls perfectly straight.
		yaw += (level.getRandom().nextFloat() - 0.5F) * 30;
		BlockState state = BLOCK.defaultBlockState().setValue(GraveBlock.WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
		level.setBlock(pos, state, Block.UPDATE_ALL);
		if (!(level.getBlockEntity(pos) instanceof GraveBlockEntity grave)) {
			LOGGER.error("Couldn't make a grave for {} at {}", player.getPlainTextName(), pos);
			return;
		}
		// Only now that the grave exists, take the items, so nothing is ever lost between the two.
		for (int slot : taken) {
			inventory.setItem(slot, ItemStack.EMPTY);
		}
		if (takeCarried) {
			player.containerMenu.setCarried(ItemStack.EMPTY);
		}
		for (int i : craftTaken) {
			craft.setItem(i, ItemStack.EMPTY);
		}
		grave.fill(player.getUUID(), player.getPlainTextName(), player.getProfile(), items, cause, yaw, onBack, level.getRandom().nextLong(),
			player.getArrowCount(), player.getStingerCount(), worn, System.currentTimeMillis(), level.getGameTime());
		GraveDroop.settle(level, pos, grave);
		GraveIndex.get(level.getServer()).add(new GraveIndex.Entry(player.getUUID(), player.getPlainTextName(),
			GlobalPos.of(level.dimension(), pos), grave.deathMillis(), items.size()));
		if (cause == GraveCause.EXPLOSION) {
			// The blast carves its crater after this: settle into it a moment later.
			level.scheduleTick(pos, BLOCK, 2);
		}

		if (config.locationInChat) {
			player.sendSystemMessage(locationMessage(level, pos));
		}
		JsonObject data = where(level, pos);
		data.addProperty("cause", cause.getSerializedName());
		data.addProperty("stacks", items.size());
		data.addProperty("distance", Math.sqrt(pos.distSqr(deathPos)));
		JsonArray gear = new JsonArray();
		for (GraveBlockEntity.Stored stored : items) {
			if (stored.stack().isDamageableItem() || stored.stack().isEnchanted()) {
				gear.add(PlaytestLog.item(stored.stack()));
			}
		}
		data.add("gear", gear);
		PlaytestLog.event(player, "grave_created", data);
	}

	private static boolean vanishes(ItemStack stack) {
		return EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP);
	}

	/** What the body wears: the item if it goes in the grave, nothing if it vanishes. */
	private static ItemStack shown(ItemStack stack) {
		return stack.isEmpty() || vanishes(stack) ? ItemStack.EMPTY : stack.copyWithCount(1);
	}

	private static Component locationMessage(ServerLevel level, BlockPos pos) {
		Component coords = Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()).withStyle(style -> style
			.withColor(ChatFormatting.GREEN)
			.withClickEvent(new ClickEvent.CopyToClipboard(pos.getX() + " " + pos.getY() + " " + pos.getZ()))
			.withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.copy.click"))));
		return Component.translatable("superawesomecraft.grave.location", coords, dimensionName(level.dimension()))
			.withStyle(ChatFormatting.GRAY);
	}

	private static Component dimensionName(ResourceKey<Level> dimension) {
		if (dimension == Level.OVERWORLD) {
			return Component.translatable("superawesomecraft.grave.dimension.overworld");
		}
		if (dimension == Level.NETHER) {
			return Component.translatable("superawesomecraft.grave.dimension.nether");
		}
		if (dimension == Level.END) {
			return Component.translatable("superawesomecraft.grave.dimension.end");
		}
		return Component.literal(dimension.identifier().toString());
	}

	// Opening

	private static InteractionResult use(Player player, Level level, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		if (!(level.getBlockState(pos).getBlock() instanceof GraveBlock) || player.isSpectator()) {
			return InteractionResult.PASS;
		}
		boolean sneaking = player.isSecondaryUseActive();
		if (!sneaking && !player.getItemInHand(hand).isEmpty()) {
			// Holding something without sneaking: place or use it as usual.
			return InteractionResult.PASS;
		}
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!(level.getBlockEntity(pos) instanceof GraveBlockEntity grave) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}
		if (!canOpen(player, grave)) {
			player.sendOverlayMessage(Component.translatable("superawesomecraft.grave.not_yours", grave.ownerName()));
			return InteractionResult.SUCCESS;
		}
		if (!sneaking) {
			player.sendOverlayMessage(Component.translatable(player.getUUID().equals(grave.owner())
				? "superawesomecraft.grave.how_to_open" : "superawesomecraft.grave.whose", grave.ownerName()));
			return InteractionResult.SUCCESS;
		}
		collect(serverPlayer, (ServerLevel) level, pos, grave);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Gives everything in the grave back to {@code player}: each item into the slot it came from if that slot is empty,
	 * the rest anywhere it fits, and what doesn't fit drops at their feet for them alone. Then the grave goes.
	 */
	public static void collect(ServerPlayer player, ServerLevel level, BlockPos pos, GraveBlockEntity grave) {
		boolean restore = GraveConfig.get().restoreSlots;
		List<GraveBlockEntity.Stored> items = grave.takeItems();
		Inventory inventory = player.getInventory();
		List<ItemStack> rest = new ArrayList<>();
		int putBack = 0;
		for (GraveBlockEntity.Stored stored : items) {
			int slot = stored.slot();
			if (restore && slot >= 0 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
				inventory.setItem(slot, stored.stack().copy());
				putBack++;
			} else {
				rest.add(stored.stack().copy());
			}
		}
		int dropped = 0;
		for (ItemStack stack : rest) {
			inventory.add(stack);
			if (!stack.isEmpty()) {
				ItemEntity item = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), stack);
				item.setTarget(player.getUUID());
				item.setNoPickUpDelay();
				level.addFreshEntity(item);
				dropped++;
			}
		}
		player.inventoryMenu.broadcastChanges();
		logCollected(player, grave, pos, "collected", items.size(), putBack, dropped);
		BlockState state = level.getBlockState(pos);
		level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	static void logCollected(ServerPlayer player, GraveBlockEntity grave, BlockPos pos, String how, int stacks, int putBack, int dropped) {
		JsonObject data = where(player.level(), pos);
		data.addProperty("how", how);
		data.addProperty("own", player.getUUID().equals(grave.owner()));
		data.addProperty("seconds_since_death", grave.deathMillis() == 0 ? -1 : (System.currentTimeMillis() - grave.deathMillis()) / 1000);
		data.addProperty("stacks", stacks);
		data.addProperty("put_back", putBack);
		data.addProperty("dropped", dropped);
		PlaytestLog.event(player, "grave_collected", data);
	}

	// Settling

	/** Lets the body settle again after something next to it changed, and (just after an explosion) sink into the crater. */
	static void resettle(ServerLevel level, BlockPos pos, GraveBlockEntity grave) {
		boolean justDied = level.getGameTime() - grave.deathGameTime() < 40;
		if (justDied && grave.cause() == GraveCause.EXPLOSION) {
			BlockPos target = pos;
			while (target.getY() > level.getMinY() && GravePlacement.hasRoom(level, target.below())
				&& level.getBlockState(target.below()).isAir()) {
				target = target.below();
			}
			if (!target.equals(pos)) {
				move(level, pos, target, grave);
				return;
			}
		}
		GraveDroop.settle(level, pos, grave);
	}

	private static void move(ServerLevel level, BlockPos from, BlockPos to, GraveBlockEntity grave) {
		var registries = level.registryAccess();
		var tag = grave.saveCustomOnly(registries);
		GraveIndex.Entry entry = GraveIndex.get(level.getServer()).all().stream()
			.filter(e -> e.pos().dimension().equals(level.dimension()) && e.pos().pos().equals(from)).findFirst().orElse(null);
		// Skip side effects so removing the old block doesn't drop the items.
		level.setBlock(from, level.getBlockState(from).getFluidState().createLegacyBlock(),
			Block.UPDATE_ALL | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
		level.setBlock(to, BLOCK.defaultBlockState().setValue(GraveBlock.WATERLOGGED, level.getFluidState(to).is(Fluids.WATER)), Block.UPDATE_ALL);
		if (level.getBlockEntity(to) instanceof GraveBlockEntity moved) {
			try (var reporter = new net.minecraft.util.ProblemReporter.ScopedCollector(moved.problemPath(), LOGGER)) {
				moved.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(reporter, registries, tag));
			}
			moved.setChanged();
			GraveDroop.settle(level, to, moved);
			GraveIndex index = GraveIndex.get(level.getServer());
			index.remove(level.dimension(), from);
			if (entry != null) {
				index.add(new GraveIndex.Entry(entry.owner(), entry.ownerName(), GlobalPos.of(level.dimension(), to), entry.deathMillis(), entry.stacks()));
			}
		}
	}

	// Playtest log

	private static JsonObject where(Level level, BlockPos pos) {
		JsonObject data = new JsonObject();
		data.addProperty("dimension", level.dimension().identifier().toString());
		data.addProperty("x", pos.getX());
		data.addProperty("y", pos.getY());
		data.addProperty("z", pos.getZ());
		return data;
	}

	/** On server stop, every grave that still holds items, so the dashboard can show abandoned ones. */
	private static void logOpenGraves(MinecraftServer server) {
		long now = System.currentTimeMillis();
		for (GraveIndex.Entry entry : GraveIndex.get(server).all()) {
			JsonObject data = new JsonObject();
			data.addProperty("owner", entry.owner().toString());
			data.addProperty("name", entry.ownerName());
			data.addProperty("dimension", entry.pos().dimension().identifier().toString());
			data.addProperty("x", entry.pos().pos().getX());
			data.addProperty("y", entry.pos().pos().getY());
			data.addProperty("z", entry.pos().pos().getZ());
			data.addProperty("stacks", entry.stacks());
			data.addProperty("seconds_since_death", (now - entry.deathMillis()) / 1000);
			PlaytestLog.worldEvent("grave_open", data);
		}
	}
}
