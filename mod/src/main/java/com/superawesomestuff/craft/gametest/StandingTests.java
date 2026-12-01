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
		helper.assertValueEqual(Standing.Band.HERO.percentOff(), 30, "Heroes get 30% off");
		helper.assertValueEqual(Standing.Band.of(399), Standing.Band.HERO, "399 still a Hero");
		helper.assertValueEqual(Standing.Band.of(400), Standing.Band.CHAMPION, "400 is a Champion");
		helper.assertValueEqual(Standing.Band.CHAMPION.percentOff(), 40, "Champions get 40% off");
		helper.assertValueEqual(Standing.Band.of(1000), Standing.Band.LEGEND, "1000 is a Legend");
		helper.assertValueEqual(Standing.Band.LEGEND.percentOff(), 50, "Legends get 50% off");
		helper.assertTrue(Standing.Band.LEGEND.next() == null, "Legend is the top band");
		helper.assertValueEqual(VillageTrades.price(16, 1, 64, -50), new VillageTrades.Price(32, 1), "a Legend: 16 for 1 Emerald becomes 32");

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

		// Discounts: a stack gives more items for the same Emerald; a single item costs fewer Emeralds.
		helper.assertValueEqual(VillageTrades.price(16, 1, 64, -30), new VillageTrades.Price(23, 1), "Hero: 16 for 1 Emerald becomes 23");
		helper.assertValueEqual(VillageTrades.price(16, 1, 64, -10), new VillageTrades.Price(18, 1), "Friend: 18");
		helper.assertValueEqual(VillageTrades.price(8, 1, 64, -20), new VillageTrades.Price(10, 1), "Trusted: 8 becomes 10");
		helper.assertValueEqual(VillageTrades.price(2, 1, 64, -30), new VillageTrades.Price(3, 1), "even small stacks: 2 becomes 3");
		helper.assertValueEqual(VillageTrades.price(1, 10, 1, -30), new VillageTrades.Price(1, 7), "a pickaxe: 30% off 10 Emeralds is 7");
		helper.assertValueEqual(VillageTrades.price(1, 2, 64, -30), new VillageTrades.Price(1, 1), "too few to add one: the Emeralds drop instead");
		helper.assertValueEqual(VillageTrades.price(1, 1, 1, -30), new VillageTrades.Price(1, 1), "never below 1 Emerald");
		helper.assertValueEqual(VillageTrades.price(16, 1, 64, 0), new VillageTrades.Price(16, 1), "Newcomers pay full price");
		// Hero of the Village is back, as in vanilla: on buy trades it asks for fewer goods, rounded down, at least 1.
		helper.assertValueEqual(VillageTrades.heroBuyReduction(16, 0.3), 4, "Hero I: 16 Wheat becomes 12");
		helper.assertValueEqual(VillageTrades.heroBuyReduction(16, 0.55), 8, "Hero V: 16 becomes 8");
		helper.assertValueEqual(VillageTrades.heroBuyReduction(2, 0.3), 1, "always at least 1 fewer");
		helper.assertValueEqual(VillageTrades.heroBuyReduction(16, 0), 0, "nothing without the effect");
		helper.assertValueEqual(VillageTrades.price(16, 1, 64, -51), new VillageTrades.Price(33, 1),
			"a Hero band with Hero of the Village I multiply: 49% of the price, 33 for 1 Emerald");
		helper.assertValueEqual(VillageTrades.price(16, 1, 16, -30), new VillageTrades.Price(16, 1), "never more than a stack"
			+ " (and a full stack can't grow, but 1 Emerald can't drop either)");

		VillageData.get(level.getServer()).remove(village.id);
		helper.succeed();
	}
}
