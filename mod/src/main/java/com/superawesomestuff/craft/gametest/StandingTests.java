package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.village.Standing;
import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageData;
import com.superawesomestuff.craft.village.VillageTrades;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Run with {@code ./gradlew runGametest}. Covers docs/season-1/villages/README.md#standing-and-discounts: bands, the
 * daily cap and fading on standing from being here, where standing comes from, and the size of discounts.
 */
public class StandingTests {
	@GameTest
	public void bandsCapsFadingAndDiscounts(GameTestHelper helper) {
		helper.assertValueEqual(Standing.Band.of(0), Standing.Band.NEWCOMER, "0 is a Newcomer");
		helper.assertValueEqual(Standing.Band.of(19), Standing.Band.NEWCOMER, "19 still a Newcomer");
		helper.assertValueEqual(Standing.Band.of(20), Standing.Band.FRIEND, "20 is a Friend");
		helper.assertValueEqual(Standing.Band.of(60), Standing.Band.TRUSTED, "60 is Trusted");
		helper.assertValueEqual(Standing.Band.of(150), Standing.Band.HERO, "150 is a Hero");
		helper.assertValueEqual(Standing.Band.HERO.percentOff, 30, "Heroes get 30% off");

		var level = helper.getLevel();
		Village village = new Village(UUID.randomUUID(), "Testmere", GlobalPos.of(level.dimension(), helper.absolutePos(new BlockPos(1, 1, 1))), 1, 0);
		VillageData.get(level.getServer()).add(village);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		UUID id = player.getUUID();

		// Being here: capped each day.
		helper.assertValueEqual(Standing.gainPresence(level.getServer(), village, player, 3, "time"), 3, "3 from being here");
		helper.assertValueEqual(Standing.gainPresence(level.getServer(), village, player, 3, "kill"), 2, "only 2 more today (cap 5)");
		helper.assertValueEqual(Standing.gainPresence(level.getServer(), village, player, 1, "kill"), 0, "nothing more today");
		helper.assertValueEqual(Standing.presenceToday(village, id), 5, "5 of 5 today");
		helper.assertValueEqual(Standing.presence(village, id), 5, "5 from being here");

		// It fades by one a day back down, while quest and raid standing stay.
		Standing.Presence presence = village.presence.get(id);
		long today = Standing.today();
		helper.assertValueEqual(presence.effective(today + 2), 3, "two days later: 3");
		helper.assertValueEqual(presence.effective(today + 30), 0, "a month later: gone");
		helper.assertValueEqual(presence.gainedToday(today + 1), 0, "a new day's cap starts fresh");

		// The total adds every source; the band follows.
		village.questStanding.put(id, 40);
		village.raidStanding.put(id, 20);
		helper.assertValueEqual(Standing.total(village, id), 65, "quests 40 + raids 20 + being here 5");
		helper.assertValueEqual(Standing.band(village, id), Standing.Band.TRUSTED, "Trusted");

		// Discounts: only on what Villagers sell for Emeralds, rounded.
		MerchantOffer sells = new MerchantOffer(new ItemCost(Items.EMERALD, 10), new ItemStack(Items.IRON_PICKAXE), 12, 0, 0.2F);
		MerchantOffer buys = new MerchantOffer(new ItemCost(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 16, 0, 0.05F);
		helper.assertValueEqual(VillageTrades.discount(sells, 30), 3, "30% off 10 Emeralds is 3");
		helper.assertValueEqual(VillageTrades.discount(sells, 10), 1, "10% off 10 Emeralds is 1");
		helper.assertValueEqual(VillageTrades.discount(sells, 0), 0, "Newcomers pay full price");
		helper.assertValueEqual(VillageTrades.discount(buys, 30), 0, "what a Villager pays for goods never changes");

		VillageData.get(level.getServer()).remove(village.id);
		helper.succeed();
	}
}
