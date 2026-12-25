package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.teleport.Teleportation;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers the Potion of Teleportation (docs/season-1/teleportation/README.md). */
@SuppressWarnings("removal")
public class TeleportationTests {
	/** A survival player (the helper's mock player is always in creative). */
	private static ServerPlayer survivor(GameTestHelper helper, String name, BlockPos at) {
		var server = helper.getLevel().getServer();
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
			new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		BlockPos spot = helper.absolutePos(at);
		player.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		return player;
	}

	@GameTest
	public void anAwkwardPotionAndAnEnderPearlBrewIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BrewingInput input = new BrewingInput(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD), new ItemStack(Items.ENDER_PEARL));
		ItemStack brewed = level.getServer().getRecipeManager().getRecipeFor(RecipeType.BREWING, input, level)
			.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(Teleportation.isPotion(brewed), "the result is a Potion of Teleportation, got " + brewed);
		helper.assertTrue(brewed.is(Items.POTION), "a drinkable one");
		for (var reagent : List.of(Items.GUNPOWDER, Items.DRAGON_BREATH, Items.REDSTONE, Items.GLOWSTONE_DUST)) {
			BrewingInput more = new BrewingInput(Teleportation.potion(1), new ItemStack(reagent));
			helper.assertTrue(level.getServer().getRecipeManager().getRecipeFor(RecipeType.BREWING, more, level).isEmpty(), reagent + " does nothing to it");
		}
		helper.succeed();
	}

	@GameTest
	public void structureChestsSometimesHaveAStack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (String chest : List.of("minecraft:chests/simple_dungeon", "superawesomecraft:chests/nether_stronghold/armoury")) {
			LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(chest)));
			int found = 0;
			int rolls = 1000;
			for (int i = 0; i < rolls; i++) {
				List<ItemStack> items = new ArrayList<>();
				table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST), items::add);
				for (ItemStack stack : items) {
					if (Teleportation.isPotion(stack)) {
						found++;
						helper.assertTrue(stack.getCount() >= 3 && stack.getCount() <= 5, "a stack of 3 to 5, got " + stack.getCount());
					}
				}
			}
			helper.assertTrue(found > rolls * 0.10 && found < rolls * 0.20, "about 15% of " + chest + ", got " + found + " in " + rolls);
		}
		helper.succeed();
	}

	@GameTest
	public void itTakesYouToTheSelectedPlayer(GameTestHelper helper) {
		ServerPlayer you = survivor(helper, "teleport-you", new BlockPos(1, 1, 1));
		ServerPlayer friend = survivor(helper, "teleport-friend", new BlockPos(6, 1, 6));
		you.setItemInHand(InteractionHand.MAIN_HAND, Teleportation.potion(2));
		helper.assertTrue(Items.POTION.use(helper.getLevel(), you, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "nothing selected: it won't drink");
		Teleportation.select(you, new Teleportation.Selection(false, friend.getUUID()));
		helper.assertTrue(Teleportation.canDrink(you), "a friend selected: it drinks");
		helper.assertFalse(Items.POTION.use(helper.getLevel(), you, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "and starts drinking");
		you.stopUsingItem();
		Teleportation.teleport(you);
		helper.assertTrue(you.position().distanceTo(friend.position()) < 0.01, "you arrive where your friend is");
		Teleportation.select(you, new Teleportation.Selection(false, you.getUUID()));
		helper.assertFalse(Teleportation.canDrink(you), "you can't pick yourself");
		Teleportation.select(you, null);
		helper.succeed();
	}

	@GameTest
	public void itCantReachAnotherDimension(GameTestHelper helper) {
		ServerPlayer you = survivor(helper, "teleport-here", new BlockPos(1, 1, 1));
		ServerPlayer away = survivor(helper, "teleport-away", new BlockPos(2, 1, 2));
		ServerLevel nether = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
		away.teleportTo(nether, 0, 100, 0, java.util.Set.of(), 0, 0, true);
		Teleportation.select(you, new Teleportation.Selection(false, away.getUUID()));
		helper.assertFalse(Teleportation.canDrink(you), "a player in the Nether can't be reached from the Overworld");
		Teleportation.select(you, null);
		helper.succeed();
	}

	@GameTest
	public void lookingDownTakesYouHome(GameTestHelper helper) {
		ServerPlayer you = survivor(helper, "teleport-home", new BlockPos(1, 1, 1));
		// No bed or anchor: world spawn, which vanilla spreads over a few blocks around the spawn point.
		BlockPos spawn = helper.getLevel().getRespawnData().pos();
		Teleportation.select(you, Teleportation.Selection.HOME);
		helper.assertTrue(Teleportation.canDrink(you), "home is always reachable");
		Teleportation.teleport(you);
		double away = Math.hypot(you.getX() - spawn.getX(), you.getZ() - spawn.getZ());
		helper.assertTrue(away < 24, "you arrive at world spawn " + spawn + ", got " + you.position());
		Teleportation.select(you, null);
		helper.succeed();
	}
}
