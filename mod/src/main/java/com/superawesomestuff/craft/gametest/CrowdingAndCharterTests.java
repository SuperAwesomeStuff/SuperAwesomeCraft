package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.village.Charters;
import com.superawesomestuff.craft.village.Crowding;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Run with {@code ./gradlew runGametest}. Covers docs/season-1/villages/README.md#crowding and #getting-villagers:
 * crowding's count and surcharge, Villager Charters, the Wandering Trader's free Charters, and leads on Villagers.
 */
public class CrowdingAndCharterTests {
	private static Villager sleeper(GameTestHelper helper, BlockPos at) {
		Villager villager = helper.spawn(EntityTypes.VILLAGER, at);
		villager.setNoAi(true);
		// Asleep without needing a bed: the count only looks at who is asleep.
		villager.setSleepingPos(helper.absolutePos(at));
		return villager;
	}

	@GameTest
	public void crowdingCountsSleepersNearby(GameTestHelper helper) {
		var level = helper.getLevel();
		Villager awake = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
		awake.setNoAi(true);
		helper.assertValueEqual(Crowding.surcharge(level, awake), Crowding.MAX, "a Villager who isn't asleep at midnight is fully crowded");

		// A house of four: three others nearby is fine.
		List<Villager> sleepers = new ArrayList<>();
		Villager me = sleeper(helper, new BlockPos(3, 1, 3));
		for (int i = 0; i < 3; i++) {
			sleepers.add(sleeper(helper, new BlockPos(4 + i, 1, 3)));
		}
		helper.assertValueEqual(Crowding.surcharge(level, me), 0, "3 others asleep nearby: not crowded");
		sleepers.add(sleeper(helper, new BlockPos(3, 1, 5)));
		helper.assertValueEqual(Crowding.surcharge(level, me), 10, "4 others: +10%");
		for (int i = 0; i < 6; i++) {
			sleepers.add(sleeper(helper, new BlockPos(4 + i % 3, 1, 5 + i / 3)));
		}
		helper.assertValueEqual(Crowding.surcharge(level, me), Crowding.MAX, "a wall of beds: capped at +50%");

		// The check records the surcharge for prices until the next night.
		Crowding.check(level, me);
		helper.assertValueEqual(Crowding.surchargeOf(me), Crowding.MAX, "recorded");

		// It only raises what a Villager sells for Emeralds, rounded.
		MerchantOffer sells = new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.IRON_AXE), 12, 0, 0.2F);
		MerchantOffer buys = new MerchantOffer(new ItemCost(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 16, 0, 0.05F);
		MerchantOffer cheap = new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.BREAD), 16, 0, 0.05F);
		helper.assertValueEqual(Crowding.extra(sells, 20), 2, "+20% on 10 Emeralds is 2");
		helper.assertValueEqual(Crowding.extra(buys, 50), 0, "what a Villager pays for goods never changes");
		helper.assertValueEqual(Crowding.extra(cheap, 10), 0, "+10% on 1 Emerald rounds to nothing");

		// And it shows on real trades.
		Villager smith = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 7));
		smith.setNoAi(true);
		smith.setVillagerData(smith.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.TOOLSMITH));
		smith.setAttached(Crowding.SURCHARGE, 50);
		MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 8), new ItemStack(Items.IRON_SHOVEL), 12, 0, 0.2F);
		smith.getOffers().add(offer);
		var buyer = helper.makeMockPlayer(GameType.SURVIVAL);
		smith.mobInteract(buyer, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(offer.getCostA().getCount(), 12, "a crowded Villager charges +50%");
		smith.setTradingPlayer(null);

		awake.discard();
		me.discard();
		smith.discard();
		sleepers.forEach(Villager::discard);
		helper.succeed();
	}

	@GameTest
	public void chartersAndLeads(GameTestHelper helper) {
		var level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);

		// The Wandering Trader gives away 4 Charters a visit.
		WanderingTrader trader = helper.spawn(EntityTypes.WANDERING_TRADER, new BlockPos(1, 1, 1));
		trader.setNoAi(true);
		for (int i = 0; i < Charters.PER_VISIT; i++) {
			helper.assertTrue(Charters.give(trader, player), "Charter " + (i + 1));
		}
		helper.assertFalse(Charters.give(trader, player), "no fifth Charter this visit");
		helper.assertValueEqual(player.getInventory().countItem(Charters.CHARTER), Charters.PER_VISIT, "4 Charters in the inventory");

		// A Charter spawns an adult, unemployed Villager and is used up.
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Charters.CHARTER, 2));
		BlockPos ground = helper.absolutePos(new BlockPos(3, 0, 3));
		int before = level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(ground).inflate(3)).size();
		var result = Charters.CHARTER.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
		helper.assertTrue(result.consumesAction(), "the Charter is used");
		List<Villager> villagers = level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(ground).inflate(3));
		helper.assertValueEqual(villagers.size(), before + 1, "a Villager appears");
		Villager arrived = villagers.getLast();
		helper.assertFalse(arrived.isBaby(), "an adult");
		helper.assertTrue(arrived.getVillagerData().profession().is(VillagerProfession.NONE), "with no job");
		helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "one Charter used up");

		// Leads work on Villagers (not on the Wandering Trader).
		helper.assertTrue(arrived.canBeLeashed(), "Villagers can be leashed");
		helper.assertFalse(trader.canBeLeashed(), "the Wandering Trader still can't");

		trader.discard();
		villagers.forEach(Villager::discard);
		helper.succeed();
	}
}
