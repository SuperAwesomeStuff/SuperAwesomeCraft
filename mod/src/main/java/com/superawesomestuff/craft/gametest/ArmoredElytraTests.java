package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.durability.MaterialRepairRecipe;
import com.superawesomestuff.craft.elytra.ArmoredElytra;
import com.superawesomestuff.craft.enchanting.EnchantRules;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** Run with {@code ./gradlew runGametest}. Covers Armored Elytra (docs/season-1/getting-around/README.md#armored-elytra). */
@SuppressWarnings("removal")
public class ArmoredElytraTests {
	private static Holder<Enchantment> ench(GameTestHelper helper, ResourceKey<Enchantment> key) {
		return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
	}

	/** A diamond chestplate with Protection IV and an Elytra with Unbreaking III, combined at an anvil. */
	private static ItemStack armored(GameTestHelper helper, ServerPlayer player) {
		ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
		chest.enchant(ench(helper, Enchantments.PROTECTION), 4);
		ItemStack elytra = new ItemStack(Items.ELYTRA);
		elytra.enchant(ench(helper, Enchantments.UNBREAKING), 3);
		AnvilMenu anvil = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		anvil.getSlot(AnvilMenu.INPUT_SLOT).set(elytra);
		anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(chest);
		anvil.createResult();
		return anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem().copy();
	}

	/** A survival player (the helper's mock player is always in creative, so it can't be hurt). */
	private static ServerPlayer survivor(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
			new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "armored-elytra-test"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.getInventory().clearContent();
		var spot = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
		player.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		return player;
	}

	/** Wears {@code stack} and lets the game notice, as it does on the player's next tick. */
	private static void wear(ServerPlayer player, ItemStack stack) {
		player.setItemSlot(EquipmentSlot.CHEST, stack);
		player.doTick();
	}

	@GameTest
	public void theAnvilCombinesAnElytraAndAChestplateInEitherOrder(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack result = armored(helper, player);
		helper.assertTrue(result.is(Items.ELYTRA) && ArmoredElytra.isArmored(result), "the result is an armored Elytra");
		helper.assertTrue(ArmoredElytra.chestplate(result).is(Items.DIAMOND_CHESTPLATE), "with the chestplate inside");
		helper.assertValueEqual(result.getHoverName().getString(), "Armored Elytra", "name");
		helper.assertValueEqual(result.getEnchantments().getLevel(ench(helper, Enchantments.PROTECTION)), 4, "the chestplate's Protection works");
		helper.assertValueEqual(result.getEnchantments().getLevel(ench(helper, Enchantments.UNBREAKING)), 3, "the Elytra's Unbreaking works");

		AnvilMenu anvil = new AnvilMenu(2, player.getInventory(), ContainerLevelAccess.NULL);
		anvil.getSlot(AnvilMenu.INPUT_SLOT).set(new ItemStack(Items.IRON_CHESTPLATE));
		anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.ELYTRA));
		anvil.createResult();
		helper.assertTrue(ArmoredElytra.chestplate(anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem()).is(Items.IRON_CHESTPLATE), "chestplate first works too");

		anvil.getSlot(AnvilMenu.INPUT_SLOT).set(new ItemStack(Items.ELYTRA));
		anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.DIAMOND_LEGGINGS));
		anvil.createResult();
		helper.assertFalse(ArmoredElytra.isArmored(anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem()), "leggings don't combine");
		helper.succeed();
	}

	@GameTest
	public void wornItGlidesAndGivesTheChestplatesArmour(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		wear(player, armored(helper, player));
		helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR), 8.0, "a diamond chestplate's 8 armour");
		helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 2.0, "and its toughness");
		helper.assertTrue(net.minecraft.world.entity.LivingEntity.canGlideUsing(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST), "it glides");
		helper.succeed();
	}

	@GameTest
	public void hitsWearTheChestplateAndFlyingWearsTheWings(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		wear(player, armored(helper, player));
		// The armour-wear step of a hit (a test player counts as still loading, so a real hit would miss).
		((net.minecraft.world.entity.LivingEntity) player).hurtArmor(helper.getLevel().damageSources().generic(), 12);
		ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
		helper.assertTrue(ArmoredElytra.chestplate(worn).getDamageValue() > 0, "a hit wears the chestplate");
		helper.assertValueEqual(worn.getDamageValue(), 0, "and not the wings");
		worn.hurtAndBreak(1, helper.getLevel(), null, item -> {
		});
		helper.assertTrue(worn.getDamageValue() > 0 || worn.getEnchantments().getLevel(ench(helper, Enchantments.UNBREAKING)) > 0, "flying wears the wings");
		helper.succeed();
	}

	@GameTest
	public void aBrokenHalfOnlyStopsItself(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack armored = armored(helper, player);
		ItemStack chest = ArmoredElytra.chestplate(armored).copy();
		chest.setDamageValue(chest.getMaxDamage());
		ArmoredElytra.setChestplate(armored, chest);
		wear(player, armored);
		helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR), 0.0, "a broken chestplate gives no armour");
		helper.assertValueEqual(armored.getEnchantments().getLevel(ench(helper, Enchantments.PROTECTION)), 0, "or Protection");
		helper.assertTrue(ArmoredElytra.wingsWork(armored), "but the wings still work");

		ItemStack other = armored(helper, player);
		other.setDamageValue(other.getMaxDamage() - 1);
		wear(player, other);
		helper.assertFalse(ArmoredElytra.wingsWork(other), "broken wings don't glide");
		helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR), 8.0, "but the armour still works");
		helper.assertValueEqual(other.getEnchantments().getLevel(ench(helper, Enchantments.PROTECTION)), 4, "and so does Protection");
		helper.assertValueEqual(other.getEnchantments().getLevel(ench(helper, Enchantments.UNBREAKING)), 0, "the wings' Unbreaking stops");
		helper.succeed();
	}

	@GameTest
	public void eachHalfRepairsWithItsOwnMaterial(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack armored = armored(helper, player);
		armored.setDamageValue(300);
		ItemStack chest = ArmoredElytra.chestplate(armored).copy();
		chest.setDamageValue(400);
		ArmoredElytra.setChestplate(armored, chest);

		ItemStack wings = MaterialRepairRecipe.INSTANCE.assemble(CraftingInput.of(2, 1, List.of(armored, new ItemStack(Items.PHANTOM_MEMBRANE))));
		helper.assertValueEqual(wings.getDamageValue(), 300 - MaterialRepairRecipe.perMaterial(armored), "Phantom Membrane repairs the wings");
		helper.assertValueEqual(ArmoredElytra.chestplate(wings).getDamageValue(), 400, "and leaves the chestplate");

		ItemStack body = MaterialRepairRecipe.INSTANCE.assemble(CraftingInput.of(2, 1, List.of(armored, new ItemStack(Items.DIAMOND))));
		helper.assertValueEqual(ArmoredElytra.chestplate(body).getDamageValue(), 400 - MaterialRepairRecipe.perMaterial(chest), "a Diamond repairs the chestplate");
		helper.assertValueEqual(body.getDamageValue(), 300, "and leaves the wings");

		helper.assertTrue(MaterialRepairRecipe.find(CraftingInput.of(3, 1, List.of(armored, new ItemStack(Items.DIAMOND), new ItemStack(Items.PHANTOM_MEMBRANE)))) == null,
			"mixed materials aren't a repair");
		helper.succeed();
	}

	@GameTest
	public void itCantBeEnchantedWhileCombined(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack armored = armored(helper, player);
		helper.assertFalse(EnchantRules.checkAddLevel(armored, ench(helper, Enchantments.MENDING)).ok(), "no adding");
		helper.assertFalse(EnchantRules.checkRemove(armored, ench(helper, Enchantments.PROTECTION)).ok(), "no removing");
		helper.succeed();
	}

	@GameTest
	public void theGrindstoneSplitsItBackAsItIs(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack armored = armored(helper, player);
		armored.setDamageValue(50);
		ItemStack chest = ArmoredElytra.chestplate(armored).copy();
		chest.setDamageValue(70);
		ArmoredElytra.setChestplate(armored, chest);

		GrindstoneMenu grindstone = new GrindstoneMenu(3, player.getInventory(), ContainerLevelAccess.NULL);
		grindstone.getSlot(0).set(armored);
		ItemStack result = grindstone.getSlot(2).getItem();
		helper.assertTrue(result.is(Items.DIAMOND_CHESTPLATE), "the result is the chestplate, got " + result);
		helper.assertValueEqual(result.getDamageValue(), 70, "with its wear");
		helper.assertValueEqual(result.getEnchantments().getLevel(ench(helper, Enchantments.PROTECTION)), 4, "and its Protection");
		grindstone.getSlot(2).onTake(player, result);
		ItemStack left = grindstone.getSlot(0).getItem();
		helper.assertTrue(left.is(Items.ELYTRA) && !ArmoredElytra.isArmored(left), "a plain Elytra is left");
		helper.assertTrue(!left.has(DataComponents.ITEM_NAME) || left.get(DataComponents.ITEM_NAME).equals(Items.ELYTRA.components().get(DataComponents.ITEM_NAME)), "called Elytra again");
		helper.assertValueEqual(left.getDamageValue(), 50, "with its wear");
		helper.assertValueEqual(left.getEnchantments().getLevel(ench(helper, Enchantments.UNBREAKING)), 3, "and only its own enchantments");
		helper.assertValueEqual(left.getEnchantments().getLevel(ench(helper, Enchantments.PROTECTION)), 0, "Protection went with the chestplate");
		helper.assertTrue(left.get(DataComponents.ATTRIBUTE_MODIFIERS).equals(Items.ELYTRA.components().get(DataComponents.ATTRIBUTE_MODIFIERS)), "no armour left on it");
		helper.succeed();
	}

	@GameTest
	public void netheriteKeepsItSafeFromFireAndGoldKeepsPiglinsCalm(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack netherite = ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.NETHERITE_CHESTPLATE));
		helper.assertTrue(netherite.has(DataComponents.DAMAGE_RESISTANT), "a Netherite chestplate makes it fireproof");
		ItemStack gold = ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.GOLDEN_CHESTPLATE));
		helper.assertFalse(gold.has(DataComponents.DAMAGE_RESISTANT), "gold doesn't");
		player.setItemSlot(EquipmentSlot.CHEST, gold);
		helper.assertTrue(PiglinAi.isWearingSafeArmor(player), "a gold chestplate inside keeps Piglins calm");
		helper.succeed();
	}

	@GameTest
	public void phantomMembraneComesFromLeatherAndChorusFruit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.LEATHER), new ItemStack(Items.CHORUS_FRUIT)));
		ItemStack made = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
			.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(made.is(Items.PHANTOM_MEMBRANE), "Leather and Chorus Fruit make Phantom Membrane, got " + made);
		helper.assertTrue(new ItemStack(Items.ELYTRA).get(DataComponents.REPAIRABLE).isValidRepairItem(new ItemStack(Items.PHANTOM_MEMBRANE)),
			"the Elytra repairs with Phantom Membrane again");
		helper.succeed();
	}
}
