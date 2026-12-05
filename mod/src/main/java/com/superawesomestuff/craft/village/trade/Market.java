package com.superawesomestuff.craft.village.trade;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.VillageConfig;
import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageData;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Buy trades with daily demand, shared per Village (docs/season-1/villages/README.md#trades): each item has a visible
 * daily amount the Village buys at full price. Past it, the price falls to almost nothing (a full stack for the same
 * pay) until the next day. Prices aren't per player, so nobody nags friends to sell, and a farm earns a known, limited
 * amount. A day is one Minecraft day of play (20 minutes, {@code trades.market_day_minutes}), counted on the
 * overworld's game clock, so it keeps going with the daylight cycle off and sleeping doesn't skip it.
 */
public final class Market {
	/** What a Village has bought today, per item id. */
	public record Sales(long day, Map<String, Integer> sold) {
		public static final Codec<Sales> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("day").forGetter(Sales::day),
			Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("sold").forGetter(Sales::sold)
		).apply(i, (day, sold) -> new Sales(day, new HashMap<>(sold))));

		public static Sales empty() {
			return new Sales(0, new HashMap<>());
		}
	}

	/** The game time, in ticks, the Market's days are counted on: the overworld's, while a server runs. */
	public static LongSupplier ticks = () -> 0L;

	private Market() {
	}

	public static void init() {
		MarketSync.init();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> ticks = () -> server.overworld() == null ? 0L : server.overworld().getGameTime());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ticks = () -> 0L);
	}

	private static long dayTicks() {
		return Math.max(1, VillageConfig.get().trades.marketDayMinutes) * 60L * 20L;
	}

	/** Which Market day it is. */
	public static long today() {
		return Math.floorDiv(ticks.getAsLong(), dayTicks());
	}

	/** Real seconds until the next Market day, at 20 ticks a second. */
	public static long secondsToNextDay() {
		long ticks = Market.ticks.getAsLong();
		return (dayTicks() - Math.floorMod(ticks, dayTicks()) + 19) / 20;
	}

	/** Whether an offer is a buy trade: the Villager pays Emeralds for goods. */
	public static boolean isBuy(MerchantOffer offer) {
		return offer.getResult().is(Items.EMERALD) && !offer.getBaseCostA().is(Items.EMERALD);
	}

	/** How many of {@code item} the Village has bought today. */
	public static int soldToday(Village village, Item item) {
		Sales sales = village.market;
		return sales.day() == today() ? sales.sold().getOrDefault(BuiltInRegistries.ITEM.getKey(item).toString(), 0) : 0;
	}

	/** How many more the Village buys at full price today. */
	public static int left(Village village, Item item) {
		return Math.max(0, Catalogue.dailyDemand(item) - soldToday(village, item));
	}

	/**
	 * The extra items a buy trade asks for once today's demand is met: enough to make it a full stack for the same
	 * pay. 0 while the Village still wants the item.
	 */
	public static int surcharge(Village village, MerchantOffer offer) {
		if (!isBuy(offer) || Catalogue.dailyDemand(offer.getBaseCostA().getItem()) == 0) {
			return 0;
		}
		if (left(village, offer.getBaseCostA().getItem()) > 0) {
			return 0;
		}
		return offer.getBaseCostA().getMaxStackSize() - offer.getBaseCostA().getCount();
	}

	/** Records that the Village bought {@code count} of an item through {@code offer}. */
	public static void recordSale(MinecraftServer server, Village village, MerchantOffer offer, Player player) {
		if (!isBuy(offer)) {
			return;
		}
		long today = today();
		if (village.market.day() != today) {
			village.market = new Sales(today, new HashMap<>());
		}
		Item item = offer.getBaseCostA().getItem();
		String id = BuiltInRegistries.ITEM.getKey(item).toString();
		int count = offer.getCostA().getCount();
		village.market.sold().merge(id, count, Integer::sum);
		VillageData.get(server).changed();
		JsonObject data = new JsonObject();
		data.addProperty("village", village.id.toString());
		data.addProperty("item", id);
		data.addProperty("count", count);
		data.addProperty("emeralds", offer.getResult().getCount());
		data.addProperty("sold_today", village.market.sold().get(id));
		PlaytestLog.event(player, "village_bought", data);
	}

	/**
	 * Records that a player bought from a Villager (a sell trade): what, the price paid after discounts, the full price, the
	 * profession and the Village ({@code null} outside every Village).
	 */
	public static void recordPurchase(net.minecraft.world.entity.npc.villager.Villager villager, @org.jspecify.annotations.Nullable Village village,
		MerchantOffer offer, Player player) {
		JsonObject data = new JsonObject();
		if (village != null) {
			data.addProperty("village", village.id.toString());
		}
		data.addProperty("profession", villager.getVillagerData().profession().unwrapKey()
			.map(key -> key.identifier().toString()).orElse("?"));
		data.addProperty("item", BuiltInRegistries.ITEM.getKey(offer.getResult().getItem()).toString());
		data.addProperty("count", offer.getResult().getCount());
		com.google.gson.JsonArray cost = new com.google.gson.JsonArray();
		for (net.minecraft.world.item.ItemStack paid : new net.minecraft.world.item.ItemStack[] {offer.getCostA(), offer.getCostB()}) {
			if (!paid.isEmpty()) {
				JsonObject c = new JsonObject();
				c.addProperty("item", BuiltInRegistries.ITEM.getKey(paid.getItem()).toString());
				c.addProperty("count", paid.getCount());
				cost.add(c);
			}
		}
		data.add("cost", cost);
		data.addProperty("full_price", offer.getBaseCostA().getCount());
		PlaytestLog.event(player, "village_sold", data);
	}
}
