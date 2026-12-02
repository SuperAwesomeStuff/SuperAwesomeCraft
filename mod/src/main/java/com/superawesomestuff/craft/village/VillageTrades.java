package com.superawesomestuff.craft.village;

import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.mixin.AbstractVillagerInvoker;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import com.superawesomestuff.craft.village.trade.Catalogue;
import com.superawesomestuff.craft.village.trade.Market;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;

/**
 * Villagers trade at their Village's level (docs/season-1/villages/README.md#prosperity and #trades): every Villager in
 * a Village offers the trades of every level up to the Village's, and a Villager with no Village offers level 1 trades.
 * There's no trading XP and no per-Villager levelling.
 *
 * <p>The Villager's own level stays vanilla's (normally 1), so vanilla's job rules still apply; only the offers and the
 * level shown on the trade screen follow the Village. Prices are fixed: demand, gossip and curing don't move them. The discounts are the player's standing band ({@link Standing}) and vanilla's Hero of the Village;
 * the only surcharge is {@link Crowding}. All are applied by {@link #price}.
 */
public final class VillageTrades {
	/** The highest level whose trades a Villager's offers currently include. */
	public static final AttachmentType<Integer> OFFERS_LEVEL = AttachmentRegistry.create(SuperAwesomeCraft.id("offers_level"),
		builder -> builder.persistent(Codec.INT).copyOnDeath());
	/** Which catalogue version a Villager's offers were built from. */
	public static final AttachmentType<Integer> CATALOGUE_VERSION = AttachmentRegistry.create(SuperAwesomeCraft.id("catalogue_version"),
		builder -> builder.persistent(Codec.INT).copyOnDeath());
	/** How often (in ticks) each Villager checks its Village's level. */
	private static final int SYNC_INTERVAL = 200;

	private VillageTrades() {
	}

	public static void init() {
		// Bring a Villager's trades up to date the moment someone tries to trade, not just on the next check.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (entity instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader
				&& player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
				// No Village's demand on a Wandering Trader's trades.
				com.superawesomestuff.craft.village.trade.MarketSync.send(serverPlayer, null);
			}
			if (entity instanceof Villager villager && level instanceof ServerLevel serverLevel && !Stewards.isSteward(villager)) {
				sync(serverLevel, villager);
				if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && trades(villager) && !villager.isBaby()
					&& player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
					Crowding.complain(serverLevel, villager, serverPlayer);
					com.superawesomestuff.craft.village.trade.MarketSync.send(serverPlayer, VillageMembers.cachedVillageOf(serverLevel, villager));
				}
			}
			return InteractionResult.PASS;
		});
	}

	/** Called every server tick for each Villager. */
	public static void tick(ServerLevel level, Villager villager) {
		if ((villager.tickCount + villager.getId()) % SYNC_INTERVAL == 0) {
			sync(level, villager);
		}
	}

	/** Whether a Villager trades at all: not unemployed, a Nitwit, a Steward or a Builder. */
	public static boolean trades(Villager villager) {
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		return !profession.is(VillagerProfession.NONE) && !profession.is(VillagerProfession.NITWIT) && !Stewards.isSteward(villager)
			&& !com.superawesomestuff.craft.village.build.Builders.isBuilder(villager);
	}

	/** The level a Villager trades at: its Village's, or 1 with no Village. */
	public static int tradeLevel(ServerLevel level, Villager villager) {
		Village village = VillageMembers.cachedVillageOf(level, villager);
		return village == null ? 1 : village.level;
	}

	/** Makes a Villager's offers match its Village's level. Adds the missing levels' trades, or rebuilds when the level fell. */
	public static void sync(ServerLevel level, Villager villager) {
		if (!trades(villager)) {
			return;
		}
		int target = tradeLevel(level, villager);
		Integer recorded = villager.getAttached(OFFERS_LEVEL);
		int built = recorded != null ? recorded : villager.getVillagerData().level();
		boolean catalogued = Catalogue.has(villager.getVillagerData().profession());
		boolean stale = catalogued && villager.getAttachedOrElse(CATALOGUE_VERSION, 0) != Catalogue.VERSION;
		if (built == target && !stale) {
			return;
		}
		VillagerProfession profession = villager.getVillagerData().profession().value();
		MerchantOffers offers;
		int from;
		if (target > built && !stale) {
			offers = villager.getOffers();
			from = built + 1;
		} else {
			offers = new MerchantOffers();
			from = 1;
		}
		for (int tradeLevel = from; tradeLevel <= target; tradeLevel++) {
			if (catalogued) {
				Catalogue.addOffers(level, villager, tradeLevel, offers);
				continue;
			}
			ResourceKey<TradeSet> set = profession.getTrades(tradeLevel);
			if (set != null) {
				((AbstractVillagerInvoker) villager).superawesomecraft$addOffersFromTradeSet(level, offers, set);
			}
		}
		villager.setOffers(offers);
		villager.setAttached(OFFERS_LEVEL, target);
		if (catalogued) {
			villager.setAttached(CATALOGUE_VERSION, Catalogue.VERSION);
		}
		Player trading = villager.getTradingPlayer();
		if (trading != null) {
			updatePrices(villager, trading);
		}
	}

	/** Records that vanilla just built a Villager's offers for its own level (a new Villager, or a new job). */
	public static void vanillaBuiltOffers(Villager villager) {
		villager.setAttached(OFFERS_LEVEL, villager.getVillagerData().level());
	}

	/**
	 * Replaces vanilla's offer building for professions with a catalogue: the catalogue's trades for the Villager's own
	 * level. Returns false for professions without one, so vanilla builds them.
	 */
	public static boolean buildCatalogueOffers(ServerLevel level, Villager villager) {
		if (!Catalogue.has(villager.getVillagerData().profession())) {
			return false;
		}
		int own = villager.getVillagerData().level();
		MerchantOffers offers = villager.getOffers();
		for (int tradeLevel = 1; tradeLevel <= own; tradeLevel++) {
			Catalogue.addOffers(level, villager, tradeLevel, offers);
		}
		villager.setAttached(OFFERS_LEVEL, own);
		villager.setAttached(CATALOGUE_VERSION, Catalogue.VERSION);
		return true;
	}

	/** A sell offer's price after standing, Hero of the Village and crowding: how many items it gives for how many Emeralds. */
	public record Price(int count, int emeralds) {
	}

	/**
	 * Moves a sell offer's price by {@code percent} (negative is cheaper; see {@link #percent}). Most
	 * offers are a handful of items for 1 Emerald, where a percentage of the Emeralds would round to nothing, so a
	 * stackable offer changes how many items you get instead: 16 for 1 Emerald at 30% off becomes 23. When the count
	 * is too small to move (or the item doesn't stack), the Emeralds change instead, never below 1.
	 */
	public static Price price(int count, int emeralds, int maxStack, int percent) {
		if (percent == 0) {
			return new Price(count, emeralds);
		}
		if (maxStack > 1) {
			int adjusted = Math.max(1, Math.min(maxStack, Math.round(count * 100.0F / (100 + percent))));
			if (adjusted != count) {
				return new Price(adjusted, emeralds);
			}
		}
		return new Price(count, Math.max(1, emeralds + Math.round(emeralds * percent / 100.0F)));
	}

	/**
	 * The percent a player's prices move at {@code villager}: crowding up; the standing discount and Hero of the
	 * Village down. They multiply, so a Hero band (30% off) with Hero of the Village I (30% off) pays 49% of the price.
	 */
	public static int percent(Villager villager, Player player) {
		double factor = (100 + Crowding.surchargeOf(villager)) / 100.0 * (1 - heroDiscount(player));
		if (villager.level() instanceof ServerLevel level) {
			Village village = VillageMembers.cachedVillageOf(level, villager);
			if (village != null) {
				factor *= (100 - Standing.band(village, player.getUUID()).percentOff()) / 100.0;
			}
		}
		return (int) Math.round((factor - 1) * 100);
	}

	/** Vanilla's Hero of the Village discount: 30% at level I, 6.25% more per level. 0 without the effect. */
	public static double heroDiscount(Player player) {
		MobEffectInstance hero = player.getEffect(MobEffects.HERO_OF_THE_VILLAGE);
		return hero == null || !VillageConfig.get().trades.heroOfTheVillageDiscount ? 0 : 0.3F + 0.0625F * hero.getAmplifier();
	}

	/**
	 * How many fewer goods a buy trade asks of a Hero of the Village, exactly as vanilla works it out: the discount times
	 * the count, rounded down, at least 1.
	 */
	public static int heroBuyReduction(int count, double heroDiscount) {
		return heroDiscount <= 0 ? 0 : Math.max(1, (int) Math.floor(heroDiscount * count));
	}

	/** The level the trade screen shows. */
	public static int displayLevel(Villager villager) {
		Integer recorded = villager.getAttached(OFFERS_LEVEL);
		return recorded != null ? recorded : villager.getVillagerData().level();
	}

	/**
	 * Replaces vanilla's price update: prices are fixed, so every special price is cleared. Sends the offers to the
	 * trading player if there is one.
	 */
	public static void updatePrices(Villager villager, Player player) {
		MerchantOffers offers = villager.getOffers();
		Village village = villager.level() instanceof ServerLevel level ? VillageMembers.cachedVillageOf(level, villager) : null;
		int percent = percent(villager, player);
		for (MerchantOffer offer : offers) {
			offer.resetSpecialPriceDiff();
			if (offer.getBaseCostA().is(Items.EMERALD)) {
				int base = Catalogue.baseCount(villager, offer);
				int count = base > 0 ? base : offer.getResult().getCount();
				int maxStack = base > 0 ? offer.getResult().getMaxStackSize() : 1;
				Price price = price(count, offer.getBaseCostA().getCount(), maxStack, percent);
				offer.getResult().setCount(price.count());
				offer.addToSpecialPriceDiff(price.emeralds() - offer.getBaseCostA().getCount());
			} else {
				int surcharge = village == null ? 0 : Market.surcharge(village, offer);
				// Hero of the Village also lowers what a Villager asks for an Emerald, as in vanilla, while the Village
				// still wants the goods today. Past the daily demand it stays a full stack.
				offer.addToSpecialPriceDiff(surcharge > 0 ? surcharge : -heroBuyReduction(offer.getBaseCostA().getCount(), heroDiscount(player)));
			}
		}
		Player trading = villager.getTradingPlayer();
		if (trading != null && !offers.isEmpty()) {
			if (trading.containerMenu instanceof MerchantMenu menu) {
				menu.updateSellItem();
			}
			trading.sendMerchantOffers(trading.containerMenu.containerId, offers, displayLevel(villager), villager.getVillagerXp(), false,
				villager.canRestock());
		}
	}
}
