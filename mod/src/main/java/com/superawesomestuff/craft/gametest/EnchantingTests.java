package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.enchanting.EnchantingRecipes;
import com.superawesomestuff.craft.enchanting.Cost;
import com.superawesomestuff.craft.enchanting.EnchantRules;
import com.superawesomestuff.craft.enchanting.EnchantRules.Status;
import com.superawesomestuff.craft.enchanting.SlotEnchantingMenu;
import com.superawesomestuff.craft.enchanting.SlotUpgrade;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** Run with {@code ./gradlew runGametest}. Covers docs/season-1/enchanting/recipes.md. */
public class EnchantingTests {
	private static Holder<Enchantment> ench(GameTestHelper helper, ResourceKey<Enchantment> key) {
		return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
	}

	private static void add(GameTestHelper helper, ItemStack stack, ResourceKey<Enchantment> key, int levels) {
		Holder<Enchantment> holder = ench(helper, key);
		for (int i = 0; i < levels; i++) {
			EnchantRules.Check check = EnchantRules.checkAddLevel(stack, holder);
			helper.assertTrue(check.ok(), "Expected to add " + key.identifier() + " but got " + check.status());
			EnchantRules.addLevel(stack, holder);
		}
	}

	private static void expect(GameTestHelper helper, ItemStack stack, ResourceKey<Enchantment> key, Status status) {
		helper.assertValueEqual(EnchantRules.checkAddLevel(stack, ench(helper, key)).status(), status, key.identifier().toString());
	}

	@GameTest
	public void slotsComeFromMaterial(GameTestHelper helper) {
		helper.assertValueEqual(EnchantRules.totalSlots(new ItemStack(Items.WOODEN_PICKAXE)), 1, "wood");
		helper.assertValueEqual(EnchantRules.totalSlots(new ItemStack(Items.IRON_SWORD)), 2, "iron");
		helper.assertValueEqual(EnchantRules.totalSlots(new ItemStack(Items.BOW)), 2, "bow");
		helper.assertValueEqual(EnchantRules.totalSlots(new ItemStack(Items.DIAMOND_CHESTPLATE)), 3, "diamond");
		helper.assertValueEqual(EnchantRules.totalSlots(new ItemStack(Items.NETHERITE_AXE)), 4, "netherite");
		helper.assertValueEqual(EnchantRules.totalSlots(new ItemStack(Items.GOLDEN_PICKAXE)), 4, "gold tool");
		helper.assertValueEqual(EnchantRules.totalSlots(new ItemStack(Items.GOLDEN_CHESTPLATE)), 4, "gold armour");
		helper.succeed();
	}

	@GameTest
	public void oneSlotPerEnchantmentAtAnyLevel(GameTestHelper helper) {
		ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
		add(helper, pick, Enchantments.EFFICIENCY, 3);
		add(helper, pick, Enchantments.UNBREAKING, 3);
		add(helper, pick, Enchantments.SILK_TOUCH, 1);
		helper.assertValueEqual(EnchantRules.usedSlots(pick), 3, "used slots");
		expect(helper, pick, Enchantments.EFFICIENCY, Status.OK);
		expect(helper, pick, Enchantments.SILK_TOUCH, Status.MAX_LEVEL);
		helper.succeed();
	}

	@GameTest
	public void fullItemHasNoSlotForANewEnchantment(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		add(helper, sword, Enchantments.SHARPNESS, 1);
		add(helper, sword, Enchantments.LOOTING, 1);
		expect(helper, sword, Enchantments.KNOCKBACK, Status.NO_SLOT);
		helper.succeed();
	}

	@GameTest
	public void silkTouchAndFortuneStillConflict(GameTestHelper helper) {
		ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
		add(helper, pick, Enchantments.SILK_TOUCH, 1);
		expect(helper, pick, Enchantments.FORTUNE, Status.INCOMPATIBLE);
		helper.succeed();
	}

	@GameTest
	public void damageEnchantmentsAndProtectionsMixFreely(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
		add(helper, sword, Enchantments.SHARPNESS, 5);
		add(helper, sword, Enchantments.SMITE, 5);
		add(helper, sword, Enchantments.BANE_OF_ARTHROPODS, 1);
		helper.assertValueEqual(EnchantRules.usedSlots(sword), 3, "each damage enchantment takes a slot");

		ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
		add(helper, chest, Enchantments.PROTECTION, 4);
		add(helper, chest, Enchantments.BLAST_PROTECTION, 4);
		add(helper, chest, Enchantments.FIRE_PROTECTION, 1);
		helper.succeed();
	}

	@GameTest
	public void fourthAndFifthLevelsNeedBlazingBookshelves(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		Holder<Enchantment> sharpness = ench(helper, Enchantments.SHARPNESS);
		int id = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getId(sharpness.value());
		int buy = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, id);
		ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
		EnchantRules.setLevel(sword, sharpness, 2);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(sword);
		for (int slot = SlotEnchantingMenu.FIRST_MATERIAL_SLOT; slot <= SlotEnchantingMenu.LAST_MATERIAL_SLOT; slot++) {
			menu.getSlot(slot).set(new ItemStack(Items.AMETHYST_SHARD, 64));
		}
		menu.setShelves(15, 0);
		helper.assertTrue(menu.clickMenuButton(player, buy), "Sharpness III needs no Blazing Bookshelves");
		menu.setShelves(15, 4);
		helper.assertFalse(menu.clickMenuButton(player, buy), "4 Blazing Bookshelves are too few for level IV");
		menu.setShelves(15, 5);
		helper.assertTrue(menu.clickMenuButton(player, buy), "5 are enough, with Amethyst Shards alone");
		menu.setShelves(15, 9);
		helper.assertFalse(menu.clickMenuButton(player, buy), "9 are too few for level V");
		menu.setShelves(15, 10);
		helper.assertTrue(menu.clickMenuButton(player, buy), "10 are enough");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(sharpness), 5, "Sharpness V");
		helper.assertValueEqual(menu.getSlot(SlotEnchantingMenu.LAST_MATERIAL_SLOT).getItem().getCount(), 0, "48 + 64 + 80 shards were spent");

		menu.setShelves(15, 0);
		ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
		EnchantRules.setLevel(pick, ench(helper, Enchantments.EFFICIENCY), 4);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(pick);
		helper.assertTrue(menu.hasShelvesFor(ench(helper, Enchantments.EFFICIENCY)), "Efficiency V needs no Blazing Bookshelves");
		helper.succeed();
	}

	@GameTest
	public void cursesUseNoSlotAndMendingCannotBeMade(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.enchant(ench(helper, Enchantments.VANISHING_CURSE), 1);
		helper.assertValueEqual(EnchantRules.usedSlots(sword), 0, "curse slots");
		expect(helper, sword, Enchantments.MENDING, Status.NO_RECIPE);
		helper.succeed();
	}

	@GameTest
	public void slotUpgradeAddsOneSlotOnce(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		helper.assertTrue(EnchantRules.checkUpgrade(sword, SlotUpgrade.NETHER).ok(), "first upgrade");
		EnchantRules.applyUpgrade(sword, SlotUpgrade.NETHER);
		helper.assertValueEqual(EnchantRules.totalSlots(sword), 4, "slots after upgrade");
		helper.assertValueEqual(EnchantRules.checkUpgrade(sword, SlotUpgrade.NETHER).status(), Status.ALREADY_APPLIED, "second upgrade");
		helper.succeed();
	}

	private static ResourceKey<Enchantment> sac(String name) {
		return ResourceKey.create(Registries.ENCHANTMENT, com.superawesomestuff.craft.SuperAwesomeCraft.id(name));
	}

	@GameTest
	public void booksTakeAnEnchantmentUpToTheirLevel(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		menu.setShelves(13, 0);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.IRON_SWORD));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(book(helper, Enchantments.KNOCKBACK, 2));
		var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		int knockback = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, registry.getId(ench(helper, Enchantments.KNOCKBACK).value()));

		helper.assertTrue(menu.clickMenuButton(player, knockback), "a Knockback II book takes a fresh sword to Knockback II");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(ench(helper, Enchantments.KNOCKBACK)), 2, "knockback level");
		helper.assertTrue(menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).getItem().is(Items.BOOK), "the used book is a plain book");

		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(book(helper, Enchantments.KNOCKBACK, 2));
		helper.assertValueEqual(menu.bookSlot(ench(helper, Enchantments.KNOCKBACK)), -1, "a Knockback II book can't raise Knockback II");
		helper.assertFalse(menu.clickMenuButton(player, knockback), "and there are no materials either");

		// A book pays for high levels too, but needs the bookshelves of the level it gives.
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.NETHERITE_SWORD));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(book(helper, Enchantments.SHARPNESS, 5));
		int sharpness = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, registry.getId(ench(helper, Enchantments.SHARPNESS).value()));
		menu.setShelves(15, 9);
		helper.assertFalse(menu.clickMenuButton(player, sharpness), "9 Blazing Bookshelves are too few for a Sharpness V book");
		menu.setShelves(15, 10);
		helper.assertTrue(menu.clickMenuButton(player, sharpness), "10 are enough, and the book is all it costs");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(ench(helper, Enchantments.SHARPNESS)), 5, "sharpness level");
		helper.succeed();
	}

	@GameTest
	public void aMergedBookNeedsTheBookshelvesOfItsLevel(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		Holder<Enchantment> falling = ench(helper, Enchantments.FEATHER_FALLING);
		int id = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getId(falling.value());
		int buy = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, id);
		ItemStack three = book(helper, Enchantments.FEATHER_FALLING, 1);
		for (int i = 0; i < 2; i++) {
			three = com.superawesomestuff.craft.enchanting.BookMerging.merge(three, three.copy());
		}
		ItemStack four = com.superawesomestuff.craft.enchanting.BookMerging.merge(three, three.copy());

		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.DIAMOND_BOOTS));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(four);
		for (int blazing : new int[] {0, 4}) {
			menu.setShelves(15, blazing);
			helper.assertFalse(menu.clickMenuButton(player, buy), blazing + " Blazing Bookshelves are too few for a Feather Falling IV book");
			helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(falling), 0, "boots unchanged");
			helper.assertTrue(menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).getItem().is(Items.ENCHANTED_BOOK), "the book is still there");
		}
		menu.setShelves(15, 5);
		helper.assertTrue(menu.clickMenuButton(player, buy), "5 are enough");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(falling), 4, "Feather Falling IV");

		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.DIAMOND_BOOTS));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(three);
		menu.setShelves(8, 0);
		helper.assertFalse(menu.clickMenuButton(player, buy), "a Feather Falling III book needs 9 bookshelves");
		menu.setShelves(9, 0);
		helper.assertTrue(menu.clickMenuButton(player, buy), "and no Blazing ones");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(falling), 3, "Feather Falling III");
		helper.succeed();
	}

	private static ItemStack book(GameTestHelper helper, ResourceKey<Enchantment> key, int level) {
		return net.minecraft.world.item.enchantment.EnchantmentHelper.createBook(
			new net.minecraft.world.item.enchantment.EnchantmentInstance(ench(helper, key), level));
	}

	@GameTest
	public void anvilCombinesBooksWithVanillaRules(GameTestHelper helper) {
		var stored = net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS;
		ItemStack two = com.superawesomestuff.craft.enchanting.BookMerging.merge(book(helper, Enchantments.EFFICIENCY, 1), book(helper, Enchantments.EFFICIENCY, 1));
		helper.assertValueEqual(two.get(stored).getLevel(ench(helper, Enchantments.EFFICIENCY)), 2, "I + I = II");
		ItemStack higher = com.superawesomestuff.craft.enchanting.BookMerging.merge(book(helper, Enchantments.EFFICIENCY, 3), book(helper, Enchantments.EFFICIENCY, 1));
		helper.assertTrue(higher.isEmpty(), "III + I would just keep III, so the anvil offers nothing rather than eat a book");
		ItemStack capped = com.superawesomestuff.craft.enchanting.BookMerging.merge(book(helper, Enchantments.SILK_TOUCH, 1), book(helper, Enchantments.SILK_TOUCH, 1));
		helper.assertTrue(capped.isEmpty(), "Silk Touch can't go past I, so nothing changes");
		ItemStack mixed = com.superawesomestuff.craft.enchanting.BookMerging.merge(book(helper, Enchantments.SILK_TOUCH, 1), book(helper, Enchantments.FORTUNE, 1));
		helper.assertTrue(mixed.isEmpty(), "Fortune conflicts with Silk Touch and is left out");
		ItemStack two_kinds = com.superawesomestuff.craft.enchanting.BookMerging.merge(book(helper, Enchantments.UNBREAKING, 1), book(helper, Enchantments.EFFICIENCY, 2));
		helper.assertValueEqual(two_kinds.get(stored).size(), 2, "different enchantments join");
		helper.assertTrue(com.superawesomestuff.craft.enchanting.BookMerging.merge(new ItemStack(Items.DIAMOND_PICKAXE), book(helper, Enchantments.EFFICIENCY, 1)).isEmpty(), "gear can't be enchanted at the anvil");
		helper.succeed();
	}

	@GameTest
	public void excavatingStillInstantMinesWhenFastEnough(GameTestHelper helper) {
		float stone = net.minecraft.world.level.block.Blocks.STONE.defaultDestroyTime();
		// Diamond pickaxe (8) + Efficiency V (26) = 34, times 1.4 for Haste II = 47.6: instant on stone (needs 45).
		helper.assertValueEqual(com.superawesomestuff.craft.enchanting.ToolAbilities.excavatingSpeed(47.6F, stone), 47.6F, "instant stays instant");
		helper.assertValueEqual(com.superawesomestuff.craft.enchanting.ToolAbilities.excavatingSpeed(34.0F, stone), 34.0F * 0.3F, "slower otherwise");
		helper.succeed();
	}

	@GameTest
	public void magnetismSendsMinedBlocksToTheInventory(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, net.minecraft.world.level.block.Blocks.COBBLESTONE);
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
		pick.enchant(ench(helper, sac("magnetism")), 1);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick);
		player.gameMode.destroyBlock(helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1)));
		helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 1, "cobblestone in the inventory");
		helper.assertItemEntityNotPresent(Items.COBBLESTONE);
		helper.succeed();
	}

	@GameTest
	public void harvestingReplantsRipeCrops(GameTestHelper helper) {
		helper.setBlock(1, 0, 1, net.minecraft.world.level.block.Blocks.FARMLAND);
		helper.setBlock(1, 1, 1, net.minecraft.world.level.block.Blocks.WHEAT.defaultBlockState()
			.setValue(net.minecraft.world.level.block.CropBlock.AGE, 7));
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ItemStack hoe = new ItemStack(Items.IRON_HOE);
		hoe.enchant(ench(helper, sac("harvesting")), 1);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, hoe);
		// A ripe neighbour is harvested too; an unripe one is left alone.
		helper.setBlock(2, 0, 1, net.minecraft.world.level.block.Blocks.FARMLAND);
		helper.setBlock(2, 1, 1, net.minecraft.world.level.block.Blocks.CARROTS.defaultBlockState()
			.setValue(net.minecraft.world.level.block.CropBlock.AGE, 7));
		helper.setBlock(0, 0, 1, net.minecraft.world.level.block.Blocks.FARMLAND);
		helper.setBlock(0, 1, 1, net.minecraft.world.level.block.Blocks.WHEAT.defaultBlockState()
			.setValue(net.minecraft.world.level.block.CropBlock.AGE, 3));
		net.minecraft.core.BlockPos pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
		com.superawesomestuff.craft.enchanting.Harvesting.harvestArea(helper.getLevel(), player, pos, hoe,
			net.minecraft.world.InteractionHand.MAIN_HAND);
		helper.assertValueEqual(helper.getLevel().getBlockState(pos).getValue(net.minecraft.world.level.block.CropBlock.AGE), 0, "replanted");
		helper.assertValueEqual(helper.getLevel().getBlockState(pos.east()).getValue(net.minecraft.world.level.block.CropBlock.AGE), 0, "the ripe carrots next to it too");
		helper.assertValueEqual(helper.getLevel().getBlockState(pos.west()).getValue(net.minecraft.world.level.block.CropBlock.AGE), 3, "unripe wheat is left alone");
		helper.assertItemEntityPresent(Items.WHEAT);
		helper.assertItemEntityPresent(Items.CARROT);
		helper.succeed();
	}

	@GameTest
	public void newEnchantmentsExistAndFollowTheRules(GameTestHelper helper) {
		for (String name : new String[]{"bane_of_illagers", "frost_aspect", "reach", "step_assist", "rebounding", "bulwark",
			"beheading", "smelting", "excavating", "felling", "grapple"}) {
			ench(helper, sac(name));
		}
		ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
		add(helper, sword, Enchantments.SHARPNESS, 4);
		add(helper, sword, sac("bane_of_illagers"), 1);
		add(helper, sword, sac("frost_aspect"), 1);
		expect(helper, sword, Enchantments.FIRE_ASPECT, Status.INCOMPATIBLE);

		// Frost Aspect freezes what it hits, with 26.4's Freezing effect.
		@SuppressWarnings("removal")
		net.minecraft.server.level.ServerPlayer attacker = helper.makeMockServerPlayerInLevel();
		attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
		var cow = helper.spawn(net.minecraft.world.entity.EntityTypes.COW, new net.minecraft.core.BlockPos(1, 1, 1));
		net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffects(helper.getLevel(), cow, helper.getLevel().damageSources().playerAttack(attacker));
		helper.assertTrue(cow.hasEffect(net.minecraft.world.effect.MobEffects.FREEZING), "Frost Aspect freezes the target");
		helper.assertValueEqual(cow.getEffect(net.minecraft.world.effect.MobEffects.FREEZING).getDuration(), 80, "for 4 seconds at level I");

		ItemStack axe = new ItemStack(Items.IRON_AXE);
		add(helper, axe, Enchantments.BREACH, 1);

		ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
		add(helper, pick, sac("smelting"), 1);
		expect(helper, pick, Enchantments.SILK_TOUCH, Status.INCOMPATIBLE);
		helper.succeed();
	}

	@GameTest
	public void fellingCutsTheWholeTreeUnlessCrouching(GameTestHelper helper) {
		var log = net.minecraft.world.level.block.Blocks.OAK_LOG;
		var leaves = net.minecraft.world.level.block.Blocks.OAK_LEAVES;
		for (int y = 1; y <= 4; y++) {
			helper.setBlock(1, y, 1, log);
			helper.setBlock(3, y, 1, log);
			helper.setBlock(5, y, 1, log);
		}
		// Two trees with natural leaves on top, and a log pillar under leaves a player placed (a building, not a tree).
		helper.setBlock(1, 5, 1, leaves);
		helper.setBlock(3, 5, 1, leaves);
		helper.setBlock(5, 5, 1, leaves.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		ItemStack axe = new ItemStack(Items.IRON_AXE);
		axe.enchant(ench(helper, sac("felling")), 1);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, axe);

		player.gameMode.destroyBlock(helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1)));
		helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, 1, 4, 1);

		player.gameMode.destroyBlock(helper.absolutePos(new net.minecraft.core.BlockPos(5, 1, 1)));
		helper.assertBlockPresent(log, 5, 2, 1);

		player.setShiftKeyDown(true);
		player.gameMode.destroyBlock(helper.absolutePos(new net.minecraft.core.BlockPos(3, 1, 1)));
		helper.assertBlockPresent(log, 3, 4, 1);
		helper.succeed();
	}

	@GameTest
	public void fellingLeavesLogBuildingsStanding(GameTestHelper helper) {
		// A savanna-house-style frame: corner posts joined by a log beam, no leaves anywhere.
		var log = net.minecraft.world.level.block.Blocks.ACACIA_LOG;
		for (int y = 1; y <= 3; y++) {
			helper.setBlock(1, y, 1, log);
			helper.setBlock(4, y, 1, log);
		}
		for (int x = 1; x <= 4; x++) {
			helper.setBlock(x, 4, 1, log);
		}
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		ItemStack axe = new ItemStack(Items.IRON_AXE);
		axe.enchant(ench(helper, sac("felling")), 1);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, axe);
		player.gameMode.destroyBlock(helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1)));
		helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, 1, 1, 1);
		helper.assertBlockPresent(log, 1, 2, 1);
		helper.assertBlockPresent(log, 4, 4, 1);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void beheadingDropsVanillaHeads(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.enchant(ench(helper, sac("beheading")), 3);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
		for (int i = 0; i < 40; i++) {
			var zombie = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(2, 2, 2));
			zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		}
		helper.runAfterDelay(5, () -> {
			helper.assertItemEntityPresent(Items.ZOMBIE_HEAD);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void beheadingDropsFrostbiteHeads(GameTestHelper helper) {
		// 26.4's Frostbite has no vanilla head; ours is a More Mob Heads-style table (docs/research/more-mob-heads.md).
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.enchant(ench(helper, sac("beheading")), 3);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
		for (int i = 0; i < 40; i++) {
			var frostbite = helper.spawn(net.minecraft.world.entity.EntityTypes.FROSTBITE, new net.minecraft.core.BlockPos(2, 2, 2));
			frostbite.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		}
		helper.runAfterDelay(5, () -> {
			boolean head = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)).inflate(16))
				.stream().map(net.minecraft.world.entity.item.ItemEntity::getItem)
				.anyMatch(stack -> stack.is(Items.PLAYER_HEAD) && stack.getHoverName().getString().equals("Frostbite Head"));
			helper.assertTrue(head, "a Frostbite Head drops");
			helper.succeed();
		});
	}

	@GameTest
	public void randomSourcesCapAtThreeAndDropMending(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.enchant(ench(helper, Enchantments.SHARPNESS), 5);
		sword.enchant(ench(helper, Enchantments.MENDING), 1);
		sword.enchant(ench(helper, Enchantments.VANISHING_CURSE), 1);
		com.superawesomestuff.craft.enchanting.RandomEnchantLimits.limit(sword);
		helper.assertValueEqual(EnchantRules.enchantments(sword).getLevel(ench(helper, Enchantments.SHARPNESS)), 3, "sharpness");
		helper.assertValueEqual(EnchantRules.enchantments(sword).getLevel(ench(helper, Enchantments.MENDING)), 0, "mending");
		helper.assertValueEqual(EnchantRules.enchantments(sword).getLevel(ench(helper, Enchantments.VANISHING_CURSE)), 1, "curse");
		helper.succeed();
	}

	@GameTest
	public void villagersSellOnlyConvenienceBooksAndPlainGear(GameTestHelper helper) {
		ItemStack powerBook = net.minecraft.world.item.enchantment.EnchantmentHelper.createBook(
			new net.minecraft.world.item.enchantment.EnchantmentInstance(ench(helper, Enchantments.SHARPNESS), 2));
		helper.assertTrue(com.superawesomestuff.craft.enchanting.RandomEnchantLimits.limitOffer(offer(powerBook)) == null, "sharpness book refused");

		ItemStack comfortBook = net.minecraft.world.item.enchantment.EnchantmentHelper.createBook(
			new net.minecraft.world.item.enchantment.EnchantmentInstance(ench(helper, Enchantments.EFFICIENCY), 5));
		var kept = com.superawesomestuff.craft.enchanting.RandomEnchantLimits.limitOffer(offer(comfortBook));
		helper.assertTrue(kept != null, "efficiency book kept");
		helper.assertValueEqual(kept.getResult().getOrDefault(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS,
			net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).getLevel(ench(helper, Enchantments.EFFICIENCY)), 3, "efficiency capped");

		ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
		pick.enchant(ench(helper, Enchantments.EFFICIENCY), 2);
		var plain = com.superawesomestuff.craft.enchanting.RandomEnchantLimits.limitOffer(offer(pick));
		helper.assertTrue(EnchantRules.enchantments(plain.getResult()).isEmpty(), "gear sold unenchanted");
		helper.succeed();
	}

	private static net.minecraft.world.item.trading.MerchantOffer offer(ItemStack result) {
		return new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 1), result, 1, 1, 0.05F);
	}

	@GameTest
	public void tablePaysFromMaterialSlotsAndRefusesWhenShort(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		menu.setShelves(15, 0);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.IRON_PICKAXE));
		int efficiency = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
			.getId(ench(helper, Enchantments.EFFICIENCY).value());
		int button = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, efficiency);

		player.getInventory().add(new ItemStack(Items.REDSTONE, 64));
		helper.assertFalse(menu.clickMenuButton(player, button), "redstone in the inventory doesn't count");

		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.REDSTONE, 10));
		helper.assertFalse(menu.clickMenuButton(player, button), "10 redstone is not enough");

		menu.getSlot(SlotEnchantingMenu.LAST_MATERIAL_SLOT).set(new ItemStack(Items.REDSTONE, 30));
		helper.assertTrue(menu.clickMenuButton(player, button), "40 redstone across both slots pays for level I (16)");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(ench(helper, Enchantments.EFFICIENCY)), 1, "efficiency level");
		helper.assertValueEqual(menu.materialCount(com.superawesomestuff.craft.enchanting.Cost.of(Items.REDSTONE, 1)), 24, "redstone left in the slots");
		helper.assertFalse(menu.clickMenuButton(player, button), "24 redstone is not enough for level II (32)");
		helper.assertValueEqual(player.getInventory().countItem(Items.REDSTONE), 64, "inventory untouched");
		helper.succeed();
	}

	@GameTest
	public void booksCannotBeEnchanted(GameTestHelper helper) {
		helper.assertFalse(SlotEnchantingMenu.canEnchant(new ItemStack(Items.BOOK)), "book");
		helper.assertFalse(SlotEnchantingMenu.canEnchant(new ItemStack(Items.ENCHANTED_BOOK)), "enchanted book");
		helper.assertTrue(SlotEnchantingMenu.canEnchant(new ItemStack(Items.SHIELD)), "shield");
		helper.assertTrue(SlotEnchantingMenu.canEnchant(new ItemStack(Items.IRON_SWORD)), "sword");
		helper.assertFalse(EnchantRules.checkUpgrade(new ItemStack(Items.BOOK), SlotUpgrade.OVERWORLD).ok(), "no slot upgrades on books");
		helper.succeed();
	}

	@GameTest
	public void recipeConfigRoundTrips(GameTestHelper helper) {
		EnchantingRecipes.Table defaults = EnchantingRecipes.defaults();
		EnchantingRecipes.Table parsed = EnchantingRecipes.fromJson(EnchantingRecipes.toJson(defaults));
		helper.assertValueEqual(parsed, defaults, "defaults survive writing and reading the config");
		helper.succeed();
	}

	@GameTest
	public void olderRecipeFilesMoveFellingToFlint(GameTestHelper helper) {
		Identifier felling = Identifier.parse("superawesomecraft:felling");
		Identifier protection = Identifier.parse("minecraft:protection");
		String old = """
			{ "enchantments": {
				"superawesomecraft:felling": { "item": "minecraft:iron_ingot", "count": 16, "per_level": 16 },
				"minecraft:protection": { "item": "minecraft:iron_ingot", "count": 16, "per_level": 16 } } }
			""";
		String migrated = EnchantingRecipes.migrate(old);
		helper.assertTrue(migrated != null, "an old file is updated");
		EnchantingRecipes.Table table = EnchantingRecipes.fromJson(migrated);
		helper.assertValueEqual(table.perLevel().get(felling).display(), Items.FLINT, "Felling now costs Flint");
		helper.assertValueEqual(table.perLevel().get(protection).display(), Items.IRON_INGOT, "Protection is untouched");
		helper.assertTrue(EnchantingRecipes.migrate(migrated) == null, "and only once");
		String own = old.replaceFirst("iron_ingot\", \"count\": 16, \"per_level\": 16", "gold_ingot\", \"count\": 8");
		helper.assertValueEqual(EnchantingRecipes.fromJson(EnchantingRecipes.migrate(own)).perLevel().get(felling).display(), Items.GOLD_INGOT,
			"a server's own Felling cost stays");
		helper.succeed();
	}

	@GameTest
	public void olderRecipeFilesSwapBlazeRodsForBlazingBookshelves(GameTestHelper helper) {
		String migrated = EnchantingRecipes.migrate("""
			{ "version": 2, "high_levels": { "from_level": 5, "cost": { "item": "minecraft:blaze_rod", "count": 4 }, "except": [ "minecraft:power" ] } }
			""");
		helper.assertTrue(migrated != null, "an old file is updated");
		helper.assertFalse(migrated.contains("high_levels"), "the old section is gone");
		EnchantingRecipes.BlazingShelves shelves = EnchantingRecipes.fromJson(migrated).blazingShelves();
		Identifier sharpness = Identifier.withDefaultNamespace("sharpness");
		helper.assertValueEqual(shelves.required(sharpness, 4), 0, "the server's own first level stays");
		helper.assertValueEqual(shelves.required(sharpness, 5), 5, "5 for the first level that needs them");
		helper.assertValueEqual(shelves.required(Identifier.withDefaultNamespace("power"), 5), 0, "and so do its exceptions");
		helper.succeed();
	}

	@GameTest
	public void olderRecipeFilesGainGrapple(GameTestHelper helper) {
		Identifier grapple = Identifier.parse("superawesomecraft:grapple");
		String migrated = EnchantingRecipes.migrate("""
			{ "version": 3, "enchantments": { "minecraft:knockback": { "item": "minecraft:slime_ball", "count": 5 } } }
			""");
		helper.assertTrue(migrated != null, "an old file is updated");
		var costs = EnchantingRecipes.fromJson(migrated).perLevel();
		helper.assertValueEqual(costs.get(grapple).display(), Items.SLIME_BALL, "Grapple can be made at the table");
		helper.assertValueEqual(costs.get(Identifier.parse("minecraft:knockback")).count(), 5, "a server's own Knockback cost stays");
		helper.assertValueEqual(costs.size(), 2, "enchantments a server took off the list stay off");
		String removed = migrated.replace("superawesomecraft:grapple", "superawesomecraft:reach");
		helper.assertTrue(EnchantingRecipes.migrate(removed) == null, "Grapple can be taken off the list after that");
		helper.succeed();
	}

	@GameTest
	public void grappleIsMadeFromSlimeBalls(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		Holder<Enchantment> grapple = ench(helper, sac("grapple"));
		int id = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getId(grapple.value());
		int buy = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, id);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.FISHING_ROD));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.SLIME_BALL, 48));
		menu.setShelves(4, 0);
		helper.assertFalse(menu.clickMenuButton(player, buy), "4 bookshelves are too few for Grapple I");
		menu.setShelves(5, 0);
		helper.assertTrue(menu.clickMenuButton(player, buy), "5 are enough");
		menu.setShelves(9, 0);
		helper.assertFalse(menu.clickMenuButton(player, buy), "9 are too few for Grapple II");
		menu.setShelves(10, 0);
		helper.assertTrue(menu.clickMenuButton(player, buy), "10 are enough");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(grapple), 2, "Grapple II");
		helper.assertTrue(menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).getItem().isEmpty(), "16 + 32 slime balls were spent");
		helper.succeed();
	}

	@GameTest
	public void recipeConfigChangesCosts(GameTestHelper helper) {
		EnchantingRecipes.Table table = EnchantingRecipes.fromJson("""
			{
			  "blazing_bookshelves": { "from_level": 3, "per_level": 2 },
			  "enchantments": {
			    "minecraft:sharpness": { "item": "minecraft:quartz", "count": 10, "per_level": 5 },
			    "minecraft:silk_touch": { "tag": "#minecraft:wool", "item": "minecraft:white_wool", "count": 5 },
			    "minecraft:smite": { "item": "minecraft:not_an_item", "count": 10 },
			    "minecraft:knockback": { "item": "minecraft:slime_ball" }
			  }
			}
			""");
		helper.assertValueEqual(table.perLevel().get(Identifier.withDefaultNamespace("sharpness")).atLevel(3), Cost.of(Items.QUARTZ, 20), "sharpness III is 10 + 5 + 5");
		helper.assertTrue(table.perLevel().get(Identifier.withDefaultNamespace("silk_touch")).matches(new ItemStack(Items.WOOL.pick(net.minecraft.world.item.DyeColor.RED))), "any wool");
		helper.assertFalse(table.perLevel().containsKey(Identifier.withDefaultNamespace("smite")), "unknown items are skipped");
		helper.assertFalse(table.perLevel().containsKey(Identifier.withDefaultNamespace("knockback")), "entries without a count are skipped");
		helper.assertFalse(table.perLevel().containsKey(Identifier.withDefaultNamespace("power")), "left-out enchantments can't be made");
		Identifier power = Identifier.withDefaultNamespace("power");
		helper.assertValueEqual(table.blazingShelves().required(power, 2), 0, "Blazing Bookshelves for level II");
		helper.assertValueEqual(table.blazingShelves().required(power, 3), 2, "Blazing Bookshelves for level III");
		helper.assertValueEqual(table.blazingShelves().required(power, 5), 6, "Blazing Bookshelves for level V");
		helper.assertValueEqual(table.blazingShelves().required(Identifier.withDefaultNamespace("efficiency"), 5), 0, "a left-out 'except' keeps the default");
		helper.assertValueEqual(table.curseRemoval(), EnchantingRecipes.defaults().curseRemoval(), "missing sections keep the defaults");
		helper.succeed();
	}

	@GameTest
	public void bulwarkStopsKnockbackWhileHeld(GameTestHelper helper) {
		var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(1, 1, 1));
		double bare = zombie.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
		ItemStack shield = new ItemStack(Items.SHIELD);
		shield.enchant(ench(helper, sac("bulwark")), 1);
		zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, shield);
		helper.runAfterDelay(5, () -> {
			helper.assertValueEqual(zombie.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), bare + 0.5,
				"Bulwark I halves knockback");
			helper.succeed();
		});
	}

	@GameTest
	public void bulwarkDisarmsBlockedMeleeAttackers(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5)), 0, 0);
		// Blocking checks the angle from the head, which snapTo doesn't turn.
		player.setYHeadRot(0);
		ItemStack shield = new ItemStack(Items.SHIELD);
		shield.enchant(ench(helper, sac("bulwark")), 2);
		raiseShield(player, shield);
		helper.assertTrue(player.isBlocking(), "the player is blocking");

		var piglin = helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIFIED_PIGLIN, new net.minecraft.core.BlockPos(1, 1, 3));
		for (int i = 0; i < 60 && !piglin.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS); i++) {
			// The shield-block step of a real hit (mock players can't take damage, so call it directly).
			player.applyItemBlocking(helper.getLevel(), helper.getLevel().damageSources().mobAttack(piglin), 5.0F);
		}
		helper.assertTrue(piglin.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "60 blocked hits at 30% should disarm the piglin");
		helper.assertValueEqual(piglin.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), 0.0, "a disarmed mob's hits do nothing");
		helper.succeed();
	}

	@GameTest
	public void disarmedPlayersAttacksDoNothing(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer attacker = playerFacingTheShield(helper);
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);

		attacker.getCooldowns().addCooldown(sword, 100);
		helper.assertTrue(damageFromAttack(helper, attacker) > 0, "a cooldown that isn't from a disarm doesn't stop attacks");
		attacker.getCooldowns().removeCooldown(attacker.getCooldowns().getCooldownGroup(sword));

		disarm(helper, attacker, sword);
		helper.assertValueEqual(damageFromAttack(helper, attacker), 0.0F, "damage from a disarmed player's hit");
		helper.assertValueEqual(damageFromStab(helper, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND), 0.0F, "damage from a disarmed player's spear attack");

		attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		helper.assertTrue(damageFromAttack(helper, attacker) > 0, "a different weapon still works");
		attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
		helper.assertValueEqual(damageFromAttack(helper, attacker), 0.0F, "damage from another weapon of the same type");

		for (int i = 0; i < 100; i++) {
			attacker.getCooldowns().tick();
		}
		helper.assertTrue(damageFromAttack(helper, attacker) > 0, "attacks work again after 5 seconds");
		helper.assertTrue(damageFromStab(helper, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND) > 0, "spear attacks work again after 5 seconds");
		attacker.getCooldowns().addCooldown(sword, 100);
		helper.assertTrue(damageFromAttack(helper, attacker) > 0, "a later cooldown on the same weapon isn't a disarm");
		helper.succeed();
	}

	@GameTest
	public void bulwarkDisarmsAnOffhandSpear(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer attacker = playerFacingTheShield(helper);
		ItemStack spear = new ItemStack(Items.IRON_SPEAR);
		attacker.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, spear);
		attacker.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
		disarm(helper, attacker, spear);
		helper.assertValueEqual(damageFromStab(helper, attacker, net.minecraft.world.entity.EquipmentSlot.OFFHAND), 0.0F, "damage from a disarmed off-hand spear");
		helper.assertTrue(damageFromStab(helper, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND) > 0, "the main hand isn't disarmed");
		helper.succeed();
	}

	@GameTest
	public void disarmedSpearsDontLunge(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer attacker = playerFacingTheShield(helper);
		ItemStack spear = new ItemStack(Items.IRON_SPEAR);
		spear.enchant(ench(helper, Enchantments.LUNGE), 3);
		attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, spear);
		disarm(helper, attacker, spear);
		var jab = spear.get(net.minecraft.core.component.DataComponents.PIERCING_WEAPON);

		int wear = spear.getDamageValue();
		attacker.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
		jab.attack(attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
		helper.assertValueEqual(attacker.getDeltaMovement().length(), 0.0, "speed after a disarmed jab");
		helper.assertValueEqual(spear.getDamageValue(), wear, "spear wear after a disarmed jab");

		for (int i = 0; i < 100; i++) {
			attacker.getCooldowns().tick();
		}
		jab.attack(attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
		helper.assertTrue(attacker.getDeltaMovement().length() > 0, "Lunge works again after 5 seconds");
		helper.succeed();
	}

	@GameTest
	public void bulwarkIgnoresBareHands(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer attacker = playerFacingTheShield(helper);
		var defender = shieldedZombie(helper, 2);
		for (int i = 0; i < 60; i++) {
			attacker.attack(defender);
		}
		helper.assertValueEqual(defender.getHealth(), defender.getMaxHealth(), "health behind the shield");
		helper.assertFalse(attacker.getCooldowns().isOnCooldown(ItemStack.EMPTY), "there is no weapon to put on cooldown");
		helper.assertTrue(damageFromAttack(helper, attacker) > 0, "a bare-handed player can keep punching");
		helper.succeed();
	}

	@GameTest
	public void plainShieldBlocksInFullAndNeverDisarms(GameTestHelper helper) {
		var defender = shieldedZombie(helper, 0);
		net.minecraft.server.level.ServerPlayer attacker = playerFacingTheShield(helper);
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
		var piglin = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIFIED_PIGLIN, new net.minecraft.core.BlockPos(1, 1, 3));
		for (int i = 0; i < 60; i++) {
			attacker.attack(defender);
			defender.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(piglin), 5.0F);
		}
		helper.assertValueEqual(defender.getHealth(), defender.getMaxHealth(), "health after 120 blocked hits");
		helper.assertFalse(attacker.getCooldowns().isOnCooldown(sword), "a plain shield never disarms a player");
		helper.assertFalse(piglin.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "a plain shield never disarms a mob");
		helper.succeed();
	}

	@GameTest
	public void bulwarkIgnoresThorns(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer wearer = playerFacingTheShield(helper);
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		wearer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
		var piglin = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIFIED_PIGLIN, new net.minecraft.core.BlockPos(1, 1, 3));
		var defender = shieldedZombie(helper, 2);
		for (int i = 0; i < 60; i++) {
			// Too weak to wear the shield out, so every one of them is blocked.
			defender.hurtServer(helper.getLevel(), helper.getLevel().damageSources().thorns(wearer), 1.0F);
			defender.hurtServer(helper.getLevel(), helper.getLevel().damageSources().thorns(piglin), 1.0F);
		}
		helper.assertValueEqual(defender.getHealth(), defender.getMaxHealth(), "health after 120 blocked Thorns hits");
		helper.assertFalse(wearer.getCooldowns().isOnCooldown(sword), "blocked Thorns damage disarmed the player wearing the armour");
		helper.assertFalse(piglin.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "blocked Thorns damage disarmed the mob wearing the armour");
		helper.succeed();
	}

	/** Hits a Bulwark II shield with real attacks until it puts {@code weapon} on cooldown. */
	private static void disarm(GameTestHelper helper, net.minecraft.server.level.ServerPlayer attacker, ItemStack weapon) {
		var defender = shieldedZombie(helper, 2);
		for (int i = 0; i < 60 && !attacker.getCooldowns().isOnCooldown(weapon); i++) {
			attacker.attack(defender);
		}
		helper.assertTrue(attacker.getCooldowns().isOnCooldown(weapon), "60 blocked hits at 30% should disarm the player");
		defender.discard();
	}

	/** A zombie behind a raised shield, looking along +z at {@link #playerFacingTheShield}. */
	private static net.minecraft.world.entity.monster.zombie.Zombie shieldedZombie(GameTestHelper helper, int bulwark) {
		var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(1, 1, 1));
		zombie.setYHeadRot(0);
		ItemStack shield = new ItemStack(Items.SHIELD);
		if (bulwark > 0) {
			shield.enchant(ench(helper, sac("bulwark")), bulwark);
		}
		raiseShield(zombie, shield);
		helper.assertTrue(zombie.isBlocking(), "the zombie is blocking");
		return zombie;
	}

	private static net.minecraft.server.level.ServerPlayer playerFacingTheShield(GameTestHelper helper) {
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 3.5)), 180, 0);
		return player;
	}

	private static float damageFromAttack(GameTestHelper helper, net.minecraft.server.level.ServerPlayer attacker) {
		return damageTo(helper, attacker::attack);
	}

	private static float damageFromStab(GameTestHelper helper, net.minecraft.server.level.ServerPlayer attacker, net.minecraft.world.entity.EquipmentSlot slot) {
		return damageTo(helper, cow -> attacker.stabAttack(slot, cow, 5.0F, true, true, false));
	}

	private static float damageTo(GameTestHelper helper, java.util.function.Consumer<net.minecraft.world.entity.LivingEntity> hit) {
		var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.COW, new net.minecraft.core.BlockPos(1, 1, 5));
		hit.accept(cow);
		float damage = cow.getMaxHealth() - cow.getHealth();
		cow.discard();
		return damage;
	}

	/** Raises a shield in the off hand, past its raise delay. */
	static void raiseShield(net.minecraft.world.entity.LivingEntity holder, ItemStack shield) {
		holder.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, shield);
		holder.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
		try {
			java.lang.reflect.Field remaining = net.minecraft.world.entity.LivingEntity.class.getDeclaredField("useItemRemaining");
			remaining.setAccessible(true);
			remaining.setInt(holder, remaining.getInt(holder) - 40);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}

	@GameTest
	public void harvestingHoesMine3x3LikeExcavating(GameTestHelper helper) {
		for (int x = 0; x <= 2; x++) {
			for (int y = 1; y <= 3; y++) {
				helper.setBlock(x, y, 2, net.minecraft.world.level.block.Blocks.HAY_BLOCK);
			}
		}
		helper.setBlock(1, 4, 2, net.minecraft.world.level.block.Blocks.HAY_BLOCK);
		net.minecraft.server.level.ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 0.5)), 0, 0);
		ItemStack hoe = new ItemStack(Items.IRON_HOE);
		hoe.enchant(ench(helper, sac("harvesting")), 1);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, hoe);
		player.gameMode.destroyBlock(helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 2)));
		helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, 0, 1, 2);
		helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, 2, 3, 2);
		helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.HAY_BLOCK, 1, 4, 2);
		helper.succeed();
	}

	// Moving enchantments at the anvil

	/** An anvil with {@code left} and {@code right} in its input slots. */
	private static net.minecraft.world.inventory.AnvilMenu anvil(Player player, ItemStack left, ItemStack right) {
		var menu = new net.minecraft.world.inventory.AnvilMenu(1, player.getInventory());
		menu.getSlot(net.minecraft.world.inventory.AnvilMenu.INPUT_SLOT).set(left);
		menu.getSlot(net.minecraft.world.inventory.AnvilMenu.ADDITIONAL_SLOT).set(right);
		return menu;
	}

	@GameTest
	public void anvilMovesEnchantmentsUpATierAndUsesUpTheOldItem(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack iron = new ItemStack(Items.IRON_PICKAXE);
		add(helper, iron, Enchantments.EFFICIENCY, 3);
		add(helper, iron, Enchantments.UNBREAKING, 1);
		EnchantRules.applyUpgrade(iron, SlotUpgrade.OVERWORLD);
		iron.enchant(ench(helper, Enchantments.VANISHING_CURSE), 1);
		ItemStack diamond = new ItemStack(Items.DIAMOND_PICKAXE);
		diamond.setDamageValue(7);

		var menu = anvil(player, diamond, iron);
		ItemStack result = menu.getSlot(net.minecraft.world.inventory.AnvilMenu.RESULT_SLOT).getItem();
		helper.assertTrue(result.is(Items.DIAMOND_PICKAXE), "the result is the diamond pickaxe");
		helper.assertValueEqual(EnchantRules.enchantments(result).getLevel(ench(helper, Enchantments.EFFICIENCY)), 3, "efficiency");
		helper.assertValueEqual(EnchantRules.enchantments(result).getLevel(ench(helper, Enchantments.UNBREAKING)), 1, "unbreaking");
		helper.assertValueEqual(EnchantRules.enchantments(result).getLevel(ench(helper, Enchantments.VANISHING_CURSE)), 1, "curses move too");
		helper.assertTrue(EnchantRules.hasUpgrade(result, SlotUpgrade.OVERWORLD), "slot upgrades move");
		helper.assertValueEqual(EnchantRules.totalSlots(result), 4, "diamond 3 + the upgrade");
		helper.assertValueEqual(result.getDamageValue(), 7, "keeps its own durability");

		menu.getSlot(net.minecraft.world.inventory.AnvilMenu.RESULT_SLOT).onTake(player, result);
		helper.assertTrue(menu.getSlot(net.minecraft.world.inventory.AnvilMenu.ADDITIONAL_SLOT).getItem().isEmpty(), "the old pickaxe is used up");
		helper.assertTrue(menu.getSlot(net.minecraft.world.inventory.AnvilMenu.INPUT_SLOT).getItem().isEmpty(), "the left slot is taken");
		helper.succeed();
	}

	@GameTest
	public void anvilTransferNeedsRoomTheSameKindAndABlankItem(GameTestHelper helper) {
		ItemStack diamond = new ItemStack(Items.DIAMOND_SWORD);
		add(helper, diamond, Enchantments.SHARPNESS, 1);
		add(helper, diamond, Enchantments.LOOTING, 1);
		add(helper, diamond, Enchantments.UNBREAKING, 1);
		var tooSmall = com.superawesomestuff.craft.enchanting.EnchantTransfer.check(new ItemStack(Items.IRON_SWORD), diamond);
		helper.assertValueEqual(tooSmall.status(), com.superawesomestuff.craft.enchanting.EnchantTransfer.Status.TOO_FEW_SLOTS, "3 enchantments into 2 slots");
		helper.assertValueEqual(tooSmall.needed(), 3, "needed");
		helper.assertValueEqual(tooSmall.available(), 2, "available");

		EnchantRules.applyUpgrade(diamond, SlotUpgrade.NETHER);
		helper.assertTrue(com.superawesomestuff.craft.enchanting.EnchantTransfer.check(new ItemStack(Items.IRON_SWORD), diamond).ok(),
			"the upgrade moves with them, so an iron sword fits 3");

		helper.assertValueEqual(com.superawesomestuff.craft.enchanting.EnchantTransfer.check(new ItemStack(Items.IRON_AXE), diamond).status(),
			com.superawesomestuff.craft.enchanting.EnchantTransfer.Status.DIFFERENT_KIND, "sword to axe");
		ItemStack enchanted = new ItemStack(Items.NETHERITE_SWORD);
		add(helper, enchanted, Enchantments.SMITE, 1);
		helper.assertValueEqual(com.superawesomestuff.craft.enchanting.EnchantTransfer.check(enchanted, diamond).status(),
			com.superawesomestuff.craft.enchanting.EnchantTransfer.Status.TARGET_ENCHANTED, "onto an enchanted sword");

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertTrue(anvil(player, new ItemStack(Items.IRON_AXE), diamond)
			.getSlot(net.minecraft.world.inventory.AnvilMenu.RESULT_SLOT).getItem().isEmpty(), "no result for a blocked transfer");
		helper.assertTrue(com.superawesomestuff.craft.enchanting.EnchantTransfer.check(new ItemStack(Items.TURTLE_HELMET), helmet(helper)).ok(),
			"helmets count as one kind, turtle shell included");
		helper.succeed();
	}

	private static ItemStack helmet(GameTestHelper helper) {
		ItemStack helmet = new ItemStack(Items.IRON_HELMET);
		add(helper, helmet, Enchantments.RESPIRATION, 1);
		return helmet;
	}

	private static Holder<Enchantment> sacEnch(GameTestHelper helper, String name) {
		return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
			.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("superawesomecraft", name)));
	}

	@GameTest
	public void bookshelvesGateLevelsByVanillaCost(GameTestHelper helper) {
		Holder<Enchantment> efficiency = ench(helper, Enchantments.EFFICIENCY);
		int[] shelves = new int[5];
		for (int level = 1; level <= 5; level++) {
			shelves[level - 1] = EnchantRules.requiredShelves(efficiency, level);
		}
		helper.assertTrue(java.util.Arrays.equals(shelves, new int[] {0, 6, 11, 15, 15}), "Efficiency needs 0, 6, 11, 15, 15, got " + java.util.Arrays.toString(shelves));
		helper.assertValueEqual(EnchantRules.requiredShelves(ench(helper, Enchantments.UNBREAKING), 1), 0, "Unbreaking I needs none (cost 5, under the base 8)");
		helper.assertValueEqual(EnchantRules.requiredShelves(ench(helper, Enchantments.UNBREAKING), 2), 7, "Unbreaking II");
		helper.assertValueEqual(EnchantRules.requiredShelves(ench(helper, Enchantments.SILK_TOUCH), 1), 8, "Silk Touch");
		helper.assertValueEqual(EnchantRules.requiredShelves(ench(helper, Enchantments.FORTUNE), 2), 12, "Fortune II");
		helper.assertValueEqual(EnchantRules.requiredShelves(ench(helper, Enchantments.FORTUNE), 3), 15, "Fortune III costs over 30");
		helper.assertValueEqual(EnchantRules.requiredShelves(ench(helper, Enchantments.FROST_WALKER), 1), 15, "a loot-only enchantment needs a full table");
		helper.assertValueEqual(EnchantRules.requiredShelves(sacEnch(helper, "excavating"), 1), 5, "Excavating uses its own cost");
		helper.assertValueEqual(EnchantRules.requiredShelves(sacEnch(helper, "reach"), 2), 10, "Reach II");
		helper.assertValueEqual(EnchantRules.requiredShelves(sacEnch(helper, "beheading"), 3), 15, "Beheading III");
		helper.succeed();
	}

	@GameTest
	public void selectingAnEnchantmentMovesItsMaterialIntoTheSlots(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.IRON_PICKAXE));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.COBBLESTONE, 5));
		player.getInventory().setItem(3, new ItemStack(Items.REDSTONE, 40));
		var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		Holder<Enchantment> efficiency = ench(helper, Enchantments.EFFICIENCY);
		int fill = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_FILL_ENCHANTMENT, registry.getId(efficiency.value()));
		helper.assertTrue(menu.clickMenuButton(player, fill), "selecting Efficiency fills the slots");
		helper.assertValueEqual(menu.materialCount(EnchantingRecipes.perLevel(Identifier.parse("minecraft:efficiency"))), 16, "16 Redstone for Efficiency I");
		helper.assertValueEqual(player.getInventory().getItem(3).getCount(), 24, "taken from the inventory");
		helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 5, "the Cobblestone went back to the inventory");
		helper.assertFalse(menu.clickMenuButton(player, fill), "nothing more to move once the slots hold enough");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(efficiency), 0, "selecting doesn't enchant by itself");
		helper.succeed();
	}

	@GameTest
	public void fillingMergesSplitStacksSoABigPriceFits(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		Holder<Enchantment> sharpness = ench(helper, Enchantments.SHARPNESS);
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		EnchantRules.setLevel(sword, sharpness, 4);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(sword);
		// 80 shards need two of the three slots, and something else is in the way in two of them.
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.REDSTONE, 5));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT + 1).set(new ItemStack(Items.AMETHYST_SHARD, 10));
		menu.getSlot(SlotEnchantingMenu.LAST_MATERIAL_SLOT).set(new ItemStack(Items.SPIDER_EYE, 5));
		player.getInventory().setItem(3, new ItemStack(Items.AMETHYST_SHARD, 40));
		player.getInventory().setItem(4, new ItemStack(Items.AMETHYST_SHARD, 30));
		int id = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getId(sharpness.value());
		menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_FILL_ENCHANTMENT, id));
		helper.assertTrue(menu.canPay(player, EnchantRules.checkAddLevel(sword, sharpness).costs()), "all 80 shards should be in the slots");
		helper.succeed();
	}

	@GameTest
	public void theOverworldSlotUpgradeTakesBothItsPrices(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.DIAMOND_SWORD));
		player.getInventory().setItem(3, new ItemStack(Items.DIAMOND_BLOCK, 2));
		player.getInventory().setItem(4, new ItemStack(Items.GOLD_BLOCK, 2));
		int upgrade = SlotUpgrade.OVERWORLD.ordinal();
		int buy = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_UPGRADE, upgrade);
		helper.assertFalse(menu.clickMenuButton(player, buy), "nothing is in the material slots yet");
		helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_FILL_UPGRADE, upgrade)), "both materials move in");
		helper.assertTrue(menu.clickMenuButton(player, buy), "and buy the slot");
		helper.assertValueEqual(EnchantRules.totalSlots(menu.item()), 4, "slots on the diamond sword");
		helper.assertTrue(menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).getItem().isEmpty()
			&& menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT + 1).getItem().isEmpty(), "both were spent");
		helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND_BLOCK), 1, "Diamond Blocks left");
		helper.assertValueEqual(player.getInventory().countItem(Items.GOLD_BLOCK), 1, "Gold Blocks left");
		helper.succeed();
	}

	@GameTest
	public void everyPriceFitsInTheMaterialSlots(GameTestHelper helper) {
		int slots = SlotEnchantingMenu.LAST_MATERIAL_SLOT - SlotEnchantingMenu.FIRST_MATERIAL_SLOT + 1;
		var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		for (Holder<Enchantment> enchantment : registry.listElements().toList()) {
			ItemStack item = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().map(ItemStack::new)
				.filter(stack -> EnchantRules.checkAddLevel(stack, enchantment).ok()).findFirst().orElse(null);
			for (int level = 0; item != null && level < enchantment.value().getMaxLevel(); level++) {
				if (level > 0) {
					EnchantRules.setLevel(item, enchantment, level);
				}
				int stacks = EnchantRules.checkAddLevel(item, enchantment).costs().stream()
					.mapToInt(cost -> net.minecraft.util.Mth.positiveCeilDiv(cost.count(), new ItemStack(cost.display()).getMaxStackSize())).sum();
				helper.assertTrue(stacks <= slots, EnchantRules.id(enchantment) + " " + (level + 1) + " needs " + stacks + " stacks");
			}
		}
		helper.succeed();
	}

	@GameTest
	public void sharpnessFiveCanBeBoughtWithMaterials(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		menu.setShelves(EnchantRules.MAX_SHELVES, 10);
		Holder<Enchantment> sharpness = ench(helper, Enchantments.SHARPNESS);
		ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
		EnchantRules.setLevel(sword, sharpness, 4);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(sword);
		player.getInventory().setItem(0, new ItemStack(Items.AMETHYST_SHARD, 64));
		player.getInventory().setItem(1, new ItemStack(Items.AMETHYST_SHARD, 64));
		int id = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getId(sharpness.value());
		helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_FILL_ENCHANTMENT, id)), "the materials move in");
		helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, id)), "and buy Sharpness V");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(sharpness), 5, "Sharpness V");
		helper.succeed();
	}

	@GameTest
	public void takingACurseOffPullsItsPriceFromTheInventory(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		Holder<Enchantment> curse = ench(helper, Enchantments.VANISHING_CURSE);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		EnchantRules.setLevel(pickaxe, curse, 1);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(pickaxe);
		int id = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getId(curse.value());
		int remove = SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_REMOVE, id);
		var price = EnchantRules.checkRemove(pickaxe, curse).costs().getFirst();
		player.getInventory().setItem(3, new ItemStack(price.display(), price.count()));
		helper.assertFalse(menu.clickMenuButton(player, remove), "the curse stays while its price isn't in the slots");
		helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_FILL_REMOVE, id)), "the price moves in");
		helper.assertTrue(menu.clickMenuButton(player, remove), "then the curse comes off");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(curse), 0, "no curse left");
		helper.assertValueEqual(player.getInventory().countItem(price.display()), 0, "and it was paid for");
		helper.succeed();
	}

	@GameTest
	public void theTableWontEnchantWithoutEnoughBookshelvesEvenWithABook(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		menu.setShelves(7, 0);
		var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		Holder<Enchantment> silk = ench(helper, Enchantments.SILK_TOUCH);
		Holder<Enchantment> efficiency = ench(helper, Enchantments.EFFICIENCY);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.IRON_PICKAXE));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.REDSTONE, 64));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT + 1).set(new ItemStack(Items.AMETHYST_SHARD, 64));
		helper.assertValueEqual(menu.missingShelves(efficiency), 0, "7 shelves are enough for Efficiency I");
		helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, registry.getId(efficiency.value()))), "Efficiency I");
		helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, registry.getId(efficiency.value()))), "Efficiency II needs 6");
		helper.assertValueEqual(menu.missingShelves(efficiency), 11, "Efficiency III needs 11");
		helper.assertFalse(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, registry.getId(efficiency.value()))), "so it won't go on with 7");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(efficiency), 2, "still Efficiency II");
		helper.assertValueEqual(menu.missingShelves(silk), 8, "Silk Touch needs 8");

		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(book(helper, Enchantments.EFFICIENCY, 3));
		helper.assertValueEqual(menu.missingShelves(efficiency), 11, "an Efficiency III book needs 11 too");
		helper.assertFalse(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, registry.getId(efficiency.value()))), "so the book won't go on with 7");
		menu.setShelves(11, 0);
		helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, registry.getId(efficiency.value()))), "with 11 the book raises it");
		helper.assertValueEqual(EnchantRules.enchantments(menu.item()).getLevel(efficiency), 3, "to Efficiency III");
		helper.succeed();
	}

	@GameTest
	public void bookshelvesAroundATableAreCountedTheVanillaWay(GameTestHelper helper) {
		net.minecraft.core.BlockPos table = new net.minecraft.core.BlockPos(3, 1, 3);
		helper.setBlock(table, net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE);
		// One layer of the ring: 16 shelves, which counts as the most, 15.
		for (net.minecraft.core.BlockPos offset : net.minecraft.world.level.block.EnchantingTableBlock.BOOKSHELF_OFFSETS) {
			if (offset.getY() == 0) {
				helper.setBlock(table.offset(offset), net.minecraft.world.level.block.Blocks.BOOKSHELF);
			}
		}
		net.minecraft.core.BlockPos at = helper.absolutePos(table);
		helper.assertValueEqual(EnchantRules.countShelves(helper.getLevel(), at), 15, "16 shelves count as 15 (the most)");
		helper.setBlock(table.offset(1, 0, 0), net.minecraft.world.level.block.Blocks.STONE);
		helper.assertTrue(EnchantRules.countShelves(helper.getLevel(), at) < 15, "a block between the table and its shelves blocks them");
		helper.succeed();
	}

	@GameTest
	public void blazingBookshelvesCountAsBothKinds(GameTestHelper helper) {
		net.minecraft.core.BlockPos table = new net.minecraft.core.BlockPos(3, 1, 3);
		helper.setBlock(table, net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE);
		int placed = 0;
		for (net.minecraft.core.BlockPos offset : net.minecraft.world.level.block.EnchantingTableBlock.BOOKSHELF_OFFSETS) {
			if (offset.getY() == 0 && placed < 15) {
				helper.setBlock(table.offset(offset), placed++ < 5 ? com.superawesomestuff.craft.enchanting.BlazingBookshelf.BLOCK
					: net.minecraft.world.level.block.Blocks.BOOKSHELF);
			}
		}
		// The real table's own menu, as a player opens it.
		net.minecraft.core.BlockPos at = helper.absolutePos(table);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), at));
		helper.assertValueEqual(menu.shelves(), 15, "10 ordinary and 5 Blazing");
		helper.assertValueEqual(menu.blazingShelves(), 5, "Blazing");

		for (net.minecraft.core.BlockPos offset : net.minecraft.world.level.block.EnchantingTableBlock.BOOKSHELF_OFFSETS) {
			if (offset.getY() == 0) {
				helper.setBlock(table.offset(offset), com.superawesomestuff.craft.enchanting.BlazingBookshelf.BLOCK);
			}
		}
		helper.assertValueEqual(menu.shelves(), 15, "a ring of Blazing Bookshelves needs no ordinary ones");
		helper.assertValueEqual(menu.blazingShelves(), 16, "a ring of Blazing Bookshelves");
		helper.setBlock(table.offset(1, 0, 0), net.minecraft.world.level.block.Blocks.STONE);
		helper.assertTrue(menu.blazingShelves() < 16, "a block in between stops them, as with ordinary ones");
		helper.succeed();
	}

	@GameTest
	public void blazingBookshelvesAreCraftedAndDropThemselves(GameTestHelper helper) {
		ItemStack planks = new ItemStack(Items.CRIMSON_PLANKS);
		ItemStack rod = new ItemStack(Items.BLAZE_ROD);
		var grid = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(
			planks, rod, planks, rod, new ItemStack(Items.BOOKSHELF), rod, planks, rod, planks));
		var recipe = helper.getLevel().recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, helper.getLevel());
		helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(grid).is(com.superawesomestuff.craft.enchanting.BlazingBookshelf.ITEM),
			"a bookshelf, 4 Blaze Rods and 4 Crimson Planks make one");

		net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(1, 1, 1);
		helper.setBlock(pos, com.superawesomestuff.craft.enchanting.BlazingBookshelf.BLOCK);
		helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
		helper.assertItemEntityPresent(com.superawesomestuff.craft.enchanting.BlazingBookshelf.ITEM);
		helper.assertItemEntityNotPresent(Items.BOOK);
		helper.succeed();
	}
}
