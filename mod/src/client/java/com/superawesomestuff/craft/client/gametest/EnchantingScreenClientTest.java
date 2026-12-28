package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.SlotEnchantingScreen;
import com.superawesomestuff.craft.enchanting.BlazingBookshelf;
import com.superawesomestuff.craft.enchanting.EnchantRules;
import com.superawesomestuff.craft.enchanting.SlotEnchantingMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.phys.AABB;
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
			shot(context, "enchanting-empty");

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
			VillageInputClientTest.click(context, row(context, "Bane of Arthropods"));
			VillageInputClientTest.hover(context, new int[] {2, 2});
			context.runOnClient(client -> client.gui.toastManager().clear());
			Pixels.shoot(context, "enchanting-selected")
				.shows("the enchanting screen", 20_000, Pixels.exactly(0xC6C6C6))
				.shows("the picked enchantment", 200, Pixels.exactly(0xFFFF80));
			VillageInputClientTest.hover(context, context.computeOnClient(client -> screen(client).enchantCenter()));
			shot(context, "enchanting-enchant-tooltip");
			VillageInputClientTest.hover(context, row(context, "Sharpness"));
			shot(context, "enchanting-row-tooltip");

			int[] cross = context.computeOnClient(client -> screen(client).crossCenter("Sharpness"));
			VillageInputClientTest.hover(context, cross);
			shot(context, "enchanting-remove-tooltip");
			VillageInputClientTest.click(context, cross);
			shot(context, "enchanting-remove-confirm");
			if (level(singleplayer, Enchantments.SHARPNESS) != 3) {
				throw new AssertionError("one click on the cross should only ask to confirm");
			}
			VillageInputClientTest.click(context, cross);
			context.waitTicks(3);
			if (level(singleplayer, Enchantments.SHARPNESS) != 0) {
				throw new AssertionError("the second click on the cross should take Sharpness off");
			}
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ItemStack sword = player.containerMenu.getSlot(SlotEnchantingMenu.ITEM_SLOT).getItem().copy();
				for (int i = 0; i < 3; i++) {
					EnchantRules.addLevel(sword, server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS));
				}
				player.containerMenu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(sword);
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			VillageInputClientTest.click(context, row(context, "Bane of Arthropods"));

			// A book needs the bookshelves of the level it gives: II needs 7, and there are none.
			putBaneBook(singleplayer, 2);
			context.waitTicks(5);
			VillageInputClientTest.hover(context, row(context, "Bane of Arthropods"));
			shot(context, "enchanting-book-needs-bookshelves");
			if (context.computeOnClient(client -> screen(client).canEnchant())) {
				throw new AssertionError("Enchant should be off for a Bane of Arthropods II book with no bookshelves");
			}
			putBaneBook(singleplayer, 1);
			context.waitTicks(5);
			shot(context, "enchanting-materials");
			if (!context.computeOnClient(client -> screen(client).canEnchant())) {
				throw new AssertionError("a Bane of Arthropods I book should be enough to press Enchant");
			}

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
			VillageInputClientTest.click(context, row(context, "Sharpness"));
			if (context.computeOnClient(client -> screen(client).canEnchant())) {
				throw new AssertionError("Enchant should be off for Sharpness IV with no bookshelves");
			}
			shot(context, "enchanting-needs-bookshelves");

			// Holding Delete isn't a second click.
			context.getInput().pressKey(InputConstants.KEY_DELETE);
			context.waitTicks(10);
			context.runOnClient(client -> screen(client).keyPressed(new KeyEvent(InputConstants.KEY_DELETE, 0, 0, true)));
			context.waitTicks(3);
			if (level(singleplayer, Enchantments.SHARPNESS) != 3) {
				throw new AssertionError("holding Delete should only ask to confirm");
			}

			// With bookshelves and materials for two levels, two quick clicks on Enchant buy one, and a later click the other.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos table = player.blockPosition().relative(player.getDirection(), 2);
				for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
					BlockPos pos = table.offset(offset);
					if (!player.getBoundingBox().intersects(new AABB(pos))) {
						player.level().setBlockAndUpdate(pos, Blocks.BOOKSHELF.defaultBlockState());
					}
				}
			});
			context.waitTicks(3);
			VillageInputClientTest.click(context, row(context, "Bane of Arthropods"));
			int[] enchant = context.computeOnClient(client -> screen(client).enchantCenter());
			VillageInputClientTest.click(context, enchant);
			VillageInputClientTest.click(context, enchant);
			if (level(singleplayer, Enchantments.BANE_OF_ARTHROPODS) != 1) {
				throw new AssertionError("two quick clicks on Enchant should buy one level");
			}
			// The table loads the next level's price from the inventory, so count both.
			int eyes = singleplayer.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst()
				.containerMenu.slots.stream().map(net.minecraft.world.inventory.Slot::getItem).filter(stack -> stack.is(Items.SPIDER_EYE))
				.mapToInt(ItemStack::getCount).sum());
			if (eyes != 48) {
				throw new AssertionError("Bane of Arthropods I should take 16 of 64 Spider Eyes, and left " + eyes);
			}
			context.waitTicks(10);
			shot(context, "enchanting-enchanted");
			VillageInputClientTest.click(context, enchant);
			if (level(singleplayer, Enchantments.BANE_OF_ARTHROPODS) != 2) {
				throw new AssertionError("a later click should buy the next level");
			}

			// Sharpness V costs 80 Amethyst Shards, more than one slot holds, and needs 10 Blazing Bookshelves.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
				for (int i = 0; i < 4; i++) {
					EnchantRules.addLevel(sword, server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS));
				}
				player.containerMenu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(sword);
				player.containerMenu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.AMETHYST_SHARD, 64));
				player.containerMenu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT + 1).set(new ItemStack(Items.AMETHYST_SHARD, 16));
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			VillageInputClientTest.click(context, row(context, "Sharpness"));
			VillageInputClientTest.hover(context, row(context, "Sharpness"));
			shot(context, "enchanting-needs-blazing-bookshelves");
			if (context.computeOnClient(client -> screen(client).canEnchant())) {
				throw new AssertionError("Enchant should be off for Sharpness V with only ordinary bookshelves");
			}
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos table = player.blockPosition().relative(player.getDirection(), 2);
				for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
					if (player.level().getBlockState(table.offset(offset)).is(Blocks.BOOKSHELF)) {
						player.level().setBlockAndUpdate(table.offset(offset), BlazingBookshelf.BLOCK.defaultBlockState());
					}
				}
			});
			context.waitTicks(5);
			VillageInputClientTest.hover(context, new int[] {2, 2});
			shot(context, "enchanting-sharpness-five");
			VillageInputClientTest.click(context, enchant);
			if (level(singleplayer, Enchantments.SHARPNESS) != 5) {
				throw new AssertionError("80 shards in two slots should pay for Sharpness V with Blazing Bookshelves");
			}
			singleplayer.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().closeContainer());
			context.waitTicks(10);
			// Nothing else in view is the gold of their Blaze Rods.
			Pixels.shoot(context, "blazing-bookshelves").shows("the Blazing Bookshelves behind the table", 300,
				(red, green, blue) -> red > 120 && green > red * 0.7 && green < red * 0.95 && blue < red * 0.15);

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
			context.runOnClient(client -> client.gui.toastManager().clear());
			Pixels.shoot(context, "anvil-too-few-slots").shows("why the enchantments won't move", 300, 370, 205, 585, 235, Pixels.exactly(0xFF6060));
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ItemStack enchanted = new ItemStack(Items.IRON_SWORD);
				EnchantRules.addLevel(enchanted, server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING));
				player.containerMenu.getSlot(0).set(enchanted);
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			shot(context, "anvil-already-enchanted");
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.containerMenu.getSlot(0).set(new ItemStack(Items.NETHERITE_SWORD));
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			shot(context, "anvil-transfer");
		}
	}

	private static void putBaneBook(TestSingleplayerContext singleplayer, int level) {
		singleplayer.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			var bane = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BANE_OF_ARTHROPODS);
			player.containerMenu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(
				EnchantmentHelper.createBook(new EnchantmentInstance(bane, level)));
			player.containerMenu.broadcastChanges();
		});
	}

	/** Takes a screenshot without the recipe toasts, which cover the screen's corner. */
	private static void shot(ClientGameTestContext context, String name) {
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.takeScreenshot(name);
	}

	private static SlotEnchantingScreen screen(Minecraft client) {
		return (SlotEnchantingScreen) client.gui.screen();
	}

	private static int[] row(ClientGameTestContext context, String name) {
		return context.computeOnClient(client -> screen(client).rowCenter(name));
	}

	/** The level of an enchantment on the sword in the table, as the server has it. */
	private static int level(TestSingleplayerContext singleplayer, ResourceKey<Enchantment> enchantment) {
		return singleplayer.getServer().computeOnServer(server -> {
			ItemStack sword = server.getPlayerList().getPlayers().getFirst().containerMenu.getSlot(SlotEnchantingMenu.ITEM_SLOT).getItem();
			return EnchantRules.enchantments(sword).getLevel(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment));
		});
	}
}
