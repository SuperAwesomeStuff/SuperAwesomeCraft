package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.SlotEnchantingScreen;
import com.superawesomestuff.craft.enchanting.EnchantRules;
import com.superawesomestuff.craft.enchanting.SlotEnchantingMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The enchanting table in a real client: pick an enchantment with the mouse, fill in the materials and press Enchant.
 * Then the anvil, moving enchantments to a sword with too few slots and to one with room. Run with
 * {@code ./gradlew runClientGametest}; screenshots land in build/clientgametest/screenshots.
 */
public class EnchantingScreenClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(854, 480);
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
			click(context, 70, 12);
			context.waitTicks(2);
			Pixels.shoot(context, "enchanting-selected")
				.shows("the enchanting screen", 20_000, Pixels.exactly(0xC6C6C6))
				.shows("the picked enchantment", 3000, Pixels.exactly(0xC9839B));

			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				var bane = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BANE_OF_ARTHROPODS);
				player.containerMenu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(
					EnchantmentHelper.createBook(new EnchantmentInstance(bane, 2)));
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

			// So the Enchant button works.
			click(context, 190, 112);
			context.waitTicks(3);
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				var bane = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BANE_OF_ARTHROPODS);
				int level = EnchantmentHelper.getItemEnchantmentLevel(bane, player.containerMenu.getSlot(SlotEnchantingMenu.ITEM_SLOT).getItem());
				int eyes = player.containerMenu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).getItem().getCount();
				if (level != 1 || eyes != 48) {
					throw new AssertionError("Enchant should add Bane of Arthropods I for 16 of 64 Spider Eyes, got level " + level + " and " + eyes + " left");
				}
			});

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
			Pixels.shoot(context, "anvil-too-few-slots").shows("why the enchantments won't move", 300, 370, 205, 585, 235, Pixels.exactly(0xFF6060));
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.containerMenu.getSlot(0).set(new ItemStack(Items.NETHERITE_SWORD));
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			context.takeScreenshot("anvil-transfer");
		}
	}

	/** Clicks the enchanting screen, at a spot measured from its top left corner. */
	private static void click(ClientGameTestContext context, int x, int y) {
		VillageInputClientTest.click(context, context.computeOnClient(client -> {
			var screen = client.gui.screen();
			return new int[] {(screen.width - 256) / 2 + x, (screen.height - 222) / 2 + y};
		}));
	}
}
