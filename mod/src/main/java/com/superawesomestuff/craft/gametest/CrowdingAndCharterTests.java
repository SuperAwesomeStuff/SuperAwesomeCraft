package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.village.Charters;
import com.superawesomestuff.craft.village.Crowding;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * crowding from beds and how it moves prices, Villager Charters, the Wandering Trader's free Charters, and leads on Villagers.
 */
public class CrowdingAndCharterTests {
	/** A bed whose head (where vanilla's bed point of interest is) is at {@code head}, foot to the south. */
	private static BlockPos bed(GameTestHelper helper, BlockPos head) {
		BlockState foot = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT);
		helper.setBlock(head.south(), foot);
		helper.setBlock(head, foot.setValue(BedBlock.PART, BedPart.HEAD));
		return helper.absolutePos(head);
	}

	private static Villager villagerWithBed(GameTestHelper helper, BlockPos at, BlockPos bed) {
		Villager villager = helper.spawn(EntityTypes.VILLAGER, at);
		villager.setNoAi(true);
		villager.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(helper.getLevel().dimension(), bed));
		return villager;
	}

	@GameTest
	public void crowdingCountsBedsNearHisBed(GameTestHelper helper) {
		var level = helper.getLevel();
		Villager homeless = helper.spawn(EntityTypes.VILLAGER, new BlockPos(7, 1, 7));
		homeless.setNoAi(true);
		helper.assertValueEqual(Crowding.surcharge(level, homeless), Crowding.max(), "a Villager with no bed is fully crowded");

		// A house of four: three other beds nearby is fine.
		BlockPos mine = bed(helper, new BlockPos(1, 1, 1));
		Villager me = villagerWithBed(helper, new BlockPos(7, 1, 0), mine);
		for (int i = 0; i < 3; i++) {
			bed(helper, new BlockPos(2 + i, 1, 1));
		}
		helper.assertValueEqual(Crowding.bedsAround(level, mine), 3, "three other beds");
		helper.assertValueEqual(Crowding.surcharge(level, me), 0, "3 other beds nearby: not crowded");
		bed(helper, new BlockPos(5, 1, 1));
		helper.assertValueEqual(Crowding.surcharge(level, me), 10, "4 others: +10%");
		// A bed 4 up is outside the box.
		bed(helper, new BlockPos(1, 5, 1));
		helper.assertValueEqual(Crowding.surcharge(level, me), 10, "beds more than 3 up don't count");
		for (int i = 0; i < 6; i++) {
			bed(helper, new BlockPos(1 + i, 1, 4));
		}
		helper.assertValueEqual(Crowding.surcharge(level, me), Crowding.max(), "a wall of beds: capped at +50%");

		// It's live: it doesn't wait for a night, and doesn't care who is awake.
		helper.assertValueEqual(Crowding.surchargeOf(me), Crowding.max(), "read straight from the beds, awake or not");

		// A crowded Villager shakes his head (vanilla's "no") when someone goes to trade; one who isn't stays calm.
		ServerPlayer trader = helper.makeMockServerPlayerInLevel();
		Crowding.complain(level, me, trader);
		helper.assertValueEqual(me.getUnhappyCounter(), 40, "a crowded Villager shakes his head");

		// It shows on real trades: a single item costs more Emeralds; a stack gives fewer items.
		Villager smith = helper.spawn(EntityTypes.VILLAGER, new BlockPos(7, 1, 3));
		smith.setNoAi(true);
		smith.setVillagerData(smith.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.TOOLSMITH));
		MerchantOffer shovel = new MerchantOffer(new ItemCost(Items.EMERALD, 8), new ItemStack(Items.IRON_SHOVEL), 12, 0, 0.2F);
		smith.getOffers().add(shovel);
		var buyer = helper.makeMockPlayer(GameType.SURVIVAL);
		smith.mobInteract(buyer, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(shovel.getCostA().getCount(), 12, "a Villager with no bed charges +50%");
		smith.setTradingPlayer(null);

		Villager mason = helper.spawn(EntityTypes.VILLAGER, new BlockPos(7, 1, 5));
		mason.setNoAi(true);
		mason.setVillagerData(mason.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.MASON));
		MerchantOffer cobble = new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.COBBLESTONE, 16), 12, 0, 0.2F);
		MerchantOffer buys = new MerchantOffer(new ItemCost(Items.WHEAT, 16), new ItemStack(Items.EMERALD), 16, 0, 0.05F);
		mason.getOffers().add(cobble);
		mason.getOffers().add(buys);
		mason.mobInteract(buyer, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(cobble.getResult().getCount(), 11, "16 Cobblestone for 1 Emerald becomes 11 at +50%");
		helper.assertValueEqual(cobble.getCostA().getCount(), 1, "for the same Emerald");
		helper.assertValueEqual(buys.getCostA().getCount(), 16, "what a Villager pays for goods never changes");
		mason.setTradingPlayer(null);
		// Opening the trade again starts from the catalogue's count, so it never drifts.
		mason.mobInteract(buyer, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(cobble.getResult().getCount(), 11, "the same again, not 11 * 2/3");
		mason.setTradingPlayer(null);
		// Hero of the Village works as in vanilla, on top: 1.5 x 0.7 is +5%, and buy trades ask for fewer goods.
		buyer.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 1000, 0));
		mason.mobInteract(buyer, InteractionHand.MAIN_HAND);
		helper.assertValueEqual(cobble.getResult().getCount(), 15, "a crowded Villager's 16 is 15 for a Hero of the Village");
		helper.assertValueEqual(buys.getCostA().getCount(), 12, "and he asks 12 Wheat, not 16, for an Emerald");
		mason.setTradingPlayer(null);

		homeless.discard();
		me.discard();
		smith.discard();
		mason.discard();
		helper.succeed();
	}

	@GameTest
	public void chartersAndLeads(GameTestHelper helper) {
		var level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);

		// The Wandering Trader's first trade gives away 4 Charters a visit, for nothing.
		WanderingTrader trader = helper.spawn(EntityTypes.WANDERING_TRADER, new BlockPos(1, 1, 1));
		trader.setNoAi(true);
		Charters.addFreeTrade(trader);
		Charters.addFreeTrade(trader);
		var offers = trader.getOffers();
		helper.assertTrue(Charters.isFree(offers.get(0)), "the free Charter trade is first");
		helper.assertValueEqual(offers.stream().filter(Charters::isFree).count(), 1L, "and only added once");
		trader.setTradingPlayer(player);
		var menu = new net.minecraft.world.inventory.MerchantMenu(1, player.getInventory(), trader);
		menu.setSelectionHint(0);
		helper.assertTrue(menu.getSlot(2).getItem().is(Charters.CHARTER), "selecting it offers a Charter with nothing paid");
		for (int i = 0; i < Charters.perVisit(); i++) {
			ItemStack taken = menu.getSlot(2).getItem().copy();
			menu.getSlot(2).set(ItemStack.EMPTY);
			menu.getSlot(2).onTake(player, taken);
			player.getInventory().add(taken);
			menu.setSelectionHint(0);
		}
		helper.assertTrue(offers.get(0).isOutOfStock(), "4 a visit");
		helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), "no fifth Charter");
		helper.assertValueEqual(player.getInventory().countItem(Charters.CHARTER), Charters.perVisit(), "4 Charters in the inventory");
		helper.assertTrue(offers.get(0).satisfiedBy(ItemStack.EMPTY, ItemStack.EMPTY) && !offers.get(0).satisfiedBy(new ItemStack(net.minecraft.world.item.Items.EMERALD), ItemStack.EMPTY),
			"the free trade only takes empty slots, so it never swallows another trade's payment");
		trader.setTradingPlayer(null);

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

	/** A Villager with no trades (a Steward or Builder) stays with the player whose screen is open, as a trader does. */
	@GameTest
	public void aVillagerStaysWithThePlayerWhoseScreenIsOpen(GameTestHelper helper) {
		Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(2, 1, 2));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 near = helper.absoluteVec(new Vec3(5, 1, 2));
		player.setPos(near.x, near.y, near.z);
		com.superawesomestuff.craft.village.Talking.start(villager, player);
		helper.startSequence()
			.thenIdle(10)
			.thenExecute(() -> {
				helper.assertTrue(villager.getTradingPlayer() == player, "still with the player after vanilla's no-trades check");
				helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.LOOK_TARGET).isPresent(), "looking at them, as vanilla traders do");
				player.setPos(near.x + 30, near.y, near.z);
			})
			.thenIdle(2)
			.thenExecute(() -> {
				helper.assertTrue(villager.getTradingPlayer() == null, "lets go once the player walks off");
				helper.assertTrue(com.superawesomestuff.craft.village.Talking.with(villager) == null, "and the conversation is over");
			})
			.thenSucceed();
	}
}
