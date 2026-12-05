package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.brewing.StackingPotions;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

/** Run with {@code ./gradlew runGametest}. Covers stacking potions (docs/season-1/brewing/README.md). */
@SuppressWarnings("removal")
public class BrewingTests {
	private static ItemStack potion(net.minecraft.world.item.Item item, net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> type, int count) {
		ItemStack stack = new ItemStack(item, count);
		stack.set(DataComponents.POTION_CONTENTS, new PotionContents(type));
		return stack;
	}

	@GameTest
	public void identicalPotionsStackAndDifferentOnesDont(GameTestHelper helper) {
		for (var item : StackingPotions.POTIONS) {
			helper.assertValueEqual(new ItemStack(item).getMaxStackSize(), StackingPotions.STACK, item + " stacks to 16");
		}
		ItemStack swiftness = potion(Items.POTION, Potions.SWIFTNESS, 1);
		helper.assertTrue(ItemStack.isSameItemSameComponents(swiftness, potion(Items.POTION, Potions.SWIFTNESS, 1)), "two Swiftness potions stack");
		helper.assertFalse(ItemStack.isSameItemSameComponents(swiftness, potion(Items.POTION, Potions.LONG_SWIFTNESS, 1)), "long Swiftness is different");
		helper.assertFalse(ItemStack.isSameItemSameComponents(swiftness, potion(Items.SPLASH_POTION, Potions.SWIFTNESS, 1)), "splash is different");
		helper.succeed();
	}

	@GameTest
	public void drinkingFromAStackLeavesTheRestAndGivesABottle(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		player.getInventory().clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, potion(Items.POTION, Potions.SWIFTNESS, 3));
		ItemStack left = player.getMainHandItem().finishUsingItem(helper.getLevel(), player);
		player.setItemInHand(InteractionHand.MAIN_HAND, left);
		helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "two potions left in hand");
		helper.assertTrue(player.getInventory().contains(new ItemStack(Items.GLASS_BOTTLE)), "the empty bottle goes to the inventory");
		helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.SPEED), "the potion worked");
		helper.succeed();
	}

	@GameTest
	public void theBrewingStandStillTakesOnePotionPerSlot(GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 1, 1);
		helper.setBlock(at, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = helper.getBlockEntity(at, BrewingStandBlockEntity.class);
		ItemStack awkward = potion(Items.POTION, Potions.AWKWARD, 1);
		helper.assertTrue(stand.canPlaceItem(0, awkward), "an empty bottle slot takes a potion");
		stand.setItem(0, awkward.copy());
		helper.assertFalse(stand.canPlaceItem(0, awkward), "a hopper can't add a second potion to a full slot");

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().clearContent();
		BrewingStandBlockEntity empty = stand;
		empty.setItem(0, ItemStack.EMPTY);
		ContainerData data = new SimpleContainerData(4);
		BrewingStandMenu menu = new BrewingStandMenu(1, player.getInventory(), empty, data);
		int inventorySlot = 5 + 27;  // the first hotbar slot in the menu
		menu.getSlot(inventorySlot).set(potion(Items.POTION, Potions.AWKWARD, 16));
		menu.clicked(inventorySlot, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
		for (int slot = 0; slot < 3; slot++) {
			helper.assertValueEqual(empty.getItem(slot).getCount(), 1, "bottle slot " + slot + " holds one potion");
		}
		helper.assertValueEqual(menu.getSlot(inventorySlot).getItem().getCount(), 13, "the other 13 stay in the inventory");
		helper.succeed();
	}
}
