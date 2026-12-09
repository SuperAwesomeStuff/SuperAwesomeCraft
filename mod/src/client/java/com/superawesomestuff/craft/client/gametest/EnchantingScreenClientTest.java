package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.SlotEnchantingScreen;
import com.superawesomestuff.craft.enchanting.EnchantRules;
import com.superawesomestuff.craft.enchanting.SlotEnchantingMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Opens the enchanting table in a real client and takes screenshots: empty, a sword with an enchantment selected,
 * and the materials filled in. Then the anvil, moving enchantments to a sword with too few slots and to one with room. Run with {@code ./gradlew runClientGametest}; screenshots land in
 * build/clientgametest/screenshots.
 */
public class EnchantingScreenClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			singleplayer.getServer().runCommand("gamemode survival @a");
			singleplayer.getServer().runCommand("give @a minecraft:amethyst_shard 64");
			singleplayer.getServer().runCommand("give @a minecraft:lapis_lazuli 40");

			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
				player.level().setBlockAndUpdate(pos, Blocks.ENCHANTING_TABLE.defaultBlockState());
				player.level().getBlockState(pos).useWithoutItem(player.level(), player,
					new BlockHitResult(Vec3.atCenterOf(pos), player.getDirection().getOpposite(), pos, false));
			});
			context.waitForScreen(SlotEnchantingScreen.class);
			context.takeScreenshot("enchanting-empty");

			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
				var registry = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				for (int i = 0; i < 3; i++) {
					EnchantRules.addLevel(sword, registry.getOrThrow(Enchantments.SHARPNESS));
				}
				player.containerMenu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(sword);
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			// Select the first tile (Bane of Arthropods).
			context.runOnClient(client -> {
				SlotEnchantingScreen screen = (SlotEnchantingScreen) client.gui.screen();
				int left = (screen.width - 256) / 2;
				int top = (screen.height - 222) / 2;
				screen.mouseClicked(new MouseButtonEvent(left + 70, top + 12, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
			});
			context.waitTicks(2);
			context.takeScreenshot("enchanting-selected");

			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				var bane = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BANE_OF_ARTHROPODS);
				player.containerMenu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(
					net.minecraft.world.item.enchantment.EnchantmentHelper.createBook(new net.minecraft.world.item.enchantment.EnchantmentInstance(bane, 2)));
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			context.takeScreenshot("enchanting-materials");

			// No bookshelves round this table: with materials instead of a book, the Enchant button is off and says why.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.containerMenu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.SPIDER_EYE, 64));
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			boolean blocked = context.computeOnClient(client -> {
				SlotEnchantingMenu menu = ((SlotEnchantingScreen) client.gui.screen()).getMenu();
				var registry = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				// Level I of Bane costs 5, under the table's base power of 8, so it needs none; Sharpness IV needs a full table.
				return menu.shelves() == 0 && menu.missingShelves(registry.getOrThrow(Enchantments.BANE_OF_ARTHROPODS)) == 0
					&& menu.missingShelves(registry.getOrThrow(Enchantments.SHARPNESS)) > 0;
			});
			if (!blocked) {
				throw new AssertionError("with no bookshelves, Bane of Arthropods I should need none and Sharpness IV more");
			}
			context.takeScreenshot("enchanting-needs-bookshelves");

			// The anvil: a transfer that doesn't fit, then one that does.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.closeContainer();
				BlockPos pos = player.blockPosition().relative(player.getDirection().getClockWise(), 2);
				player.level().setBlockAndUpdate(pos, Blocks.ANVIL.defaultBlockState());
				player.level().getBlockState(pos).useWithoutItem(player.level(), player,
					new BlockHitResult(Vec3.atCenterOf(pos), player.getDirection().getOpposite(), pos, false));
			});
			context.waitForScreen(net.minecraft.client.gui.screens.inventory.AnvilScreen.class);
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				var registry = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				ItemStack old = new ItemStack(Items.DIAMOND_SWORD);
				EnchantRules.addLevel(old, registry.getOrThrow(Enchantments.SHARPNESS));
				EnchantRules.addLevel(old, registry.getOrThrow(Enchantments.LOOTING));
				EnchantRules.addLevel(old, registry.getOrThrow(Enchantments.UNBREAKING));
				player.containerMenu.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
				player.containerMenu.getSlot(1).set(old);
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			context.takeScreenshot("anvil-too-few-slots");
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.containerMenu.getSlot(0).set(new ItemStack(Items.NETHERITE_SWORD));
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			context.takeScreenshot("anvil-transfer");
		}
	}
}
