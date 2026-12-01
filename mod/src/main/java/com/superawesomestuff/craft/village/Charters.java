package com.superawesomestuff.craft.village;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Villager Charters (docs/season-1/villages/README.md#getting-villagers): each one spawns an adult, unemployed
 * Villager. The Wandering Trader gives away {@link #perVisit} per visit, free, because a player with no Village has no
 * way to earn Emeralds yet. A trade can't cost nothing, so he hands one over when a player right-clicks him.
 */
public final class Charters {
	public static int perVisit() {
		return VillageConfig.get().charters.perWanderingTrader;
	}
	public static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id("villager_charter"));
	public static final Item CHARTER = Registry.register(BuiltInRegistries.ITEM, KEY, new CharterItem(new Item.Properties().setId(KEY).stacksTo(16)));
	/** How many Charters a Wandering Trader still has to give. */
	public static final AttachmentType<Integer> LEFT = AttachmentRegistry.create(SuperAwesomeCraft.id("charters_left"),
		builder -> builder.persistent(Codec.INT));

	private Charters() {
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.accept(CHARTER));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (entity instanceof WanderingTrader trader && player instanceof ServerPlayer serverPlayer && !player.isSpectator()) {
				give(trader, serverPlayer);
			}
			return InteractionResult.PASS;
		});
	}

	/** The Wandering Trader hands {@code player} a Charter if he has any left. Returns true if he did. */
	public static boolean give(WanderingTrader trader, ServerPlayer player) {
		int left = trader.getAttachedOrElse(LEFT, perVisit());
		if (left <= 0) {
			return false;
		}
		trader.setAttached(LEFT, left - 1);
		ItemStack charter = new ItemStack(CHARTER);
		if (!player.getInventory().add(charter)) {
			player.spawnAtLocation(player.level(), charter);
		}
		player.sendSystemMessage(Component.translatable("superawesomecraft.charter.given", left - 1));
		JsonObject data = new JsonObject();
		data.addProperty("left", left - 1);
		PlaytestLog.event(player, "charter_given", data);
		return true;
	}

	/** A Charter: use it on a block to spawn an adult, unemployed Villager there. */
	public static final class CharterItem extends Item {
		public CharterItem(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			if (!(context.getLevel() instanceof ServerLevel level)) {
				return InteractionResult.SUCCESS;
			}
			BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
			Villager villager = EntityTypes.VILLAGER.spawn(level, pos, EntitySpawnReason.SPAWN_ITEM_USE);
			if (villager == null) {
				return InteractionResult.FAIL;
			}
			villager.setAge(0);
			if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
				context.getItemInHand().shrink(1);
			}
			if (context.getPlayer() instanceof ServerPlayer player) {
				JsonObject data = new JsonObject();
				data.addProperty("x", pos.getX());
				data.addProperty("y", pos.getY());
				data.addProperty("z", pos.getZ());
				PlaytestLog.event(player, "charter_used", data);
			}
			return InteractionResult.SUCCESS;
		}
	}
}
