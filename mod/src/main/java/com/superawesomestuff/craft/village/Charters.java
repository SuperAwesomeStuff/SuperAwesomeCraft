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
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Villager Charters (docs/season-1/villages/README.md#getting-villagers): each one spawns an adult, unemployed
 * Villager. The Wandering Trader gives away {@link #perVisit} per visit, free, because a player with no Village has no
 * way to earn Emeralds yet: the first trade on his list costs {@link #FREE}, a placeholder that stands for nothing, so
 * the trade takes empty payment slots (FreeTradeMixin and FreeTradeContainerMixin). Before 0.9.0 he handed one over
 * on each right-click instead.
 */
public final class Charters {
	public static int perVisit() {
		return VillageConfig.get().charters.perWanderingTrader;
	}
	public static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id("villager_charter"));
	public static final Item CHARTER = Registry.register(BuiltInRegistries.ITEM, KEY, new CharterItem(new Item.Properties().setId(KEY).stacksTo(16)));
	/** The cost shown on a free trade. It pays for nothing and can't be obtained. */
	public static final ResourceKey<Item> FREE_KEY = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id("free_trade"));
	public static final Item FREE = Registry.register(BuiltInRegistries.ITEM, FREE_KEY, new Item(new Item.Properties().setId(FREE_KEY)));
	/**
	 * How many Charters a Wandering Trader still had to give, from before 0.9.0, when he handed them out on right-click.
	 * Read once to set up the free trade on a trader saved then.
	 */
	public static final AttachmentType<Integer> LEFT = AttachmentRegistry.create(SuperAwesomeCraft.id("charters_left"),
		builder -> builder.persistent(Codec.INT));

	private Charters() {
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.accept(CHARTER));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (entity instanceof WanderingTrader trader && !level.isClientSide() && !player.isSpectator()) {
				addFreeTrade(trader);
			}
			return InteractionResult.PASS;
		});
	}

	/** Whether {@code offer} is a free trade (it costs {@link #FREE}). */
	public static boolean isFree(MerchantOffer offer) {
		return offer.getItemCostA().item().value() == FREE;
	}

	/**
	 * Puts the free Charter trade first on a Wandering Trader's list, if it isn't there already, with this visit's
	 * Charters. Called when a player goes to trade, so every trader has it, whenever he spawned.
	 */
	public static void addFreeTrade(WanderingTrader trader) {
		MerchantOffers offers = trader.getOffers();
		if (perVisit() <= 0 || offers.stream().anyMatch(Charters::isFree)) {
			return;
		}
		MerchantOffer offer = new MerchantOffer(new ItemCost(FREE), new ItemStack(CHARTER), perVisit(), 0, 0.0F);
		int given = perVisit() - Math.clamp(trader.getAttachedOrElse(LEFT, perVisit()), 0, perVisit());
		for (int i = 0; i < given; i++) {
			offer.increaseUses();
		}
		offers.add(0, offer);
	}

	/** Records a Charter taken from the free trade. */
	public static void taken(MerchantOffer offer, @Nullable Player player) {
		if (isFree(offer) && player instanceof ServerPlayer serverPlayer) {
			JsonObject data = new JsonObject();
			data.addProperty("left", offer.getMaxUses() - offer.getUses());
			PlaytestLog.event(serverPlayer, "charter_given", data);
		}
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
