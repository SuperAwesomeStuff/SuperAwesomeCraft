package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Armored Elytra in a real game (docs/season-1/getting-around/README.md#armored-elytra): a player wears one made from a
 * diamond chestplate, and the screenshots show the chestplate on the body with the wings behind, and the layered icon in
 * the inventory. Run with {@code ./gradlew runClientGametest}.
 */
public class ArmoredElytraClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			var server = singleplayer.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode survival @a");
			server.runOnServer(s -> {
				var player = s.getPlayerList().getPlayers().getFirst();
				ItemStack worn = ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.DIAMOND_CHESTPLATE));
				player.setItemSlot(EquipmentSlot.CHEST, worn);
				player.getInventory().setItem(0, ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.NETHERITE_CHESTPLATE)));
				player.connection.teleport(0.5, player.getY(), 0.5, 30, 10);
			});
			context.waitTicks(20);
			boolean armour = context.computeOnClient(client -> client.player.getArmorValue() == 8);
			if (!armour) {
				throw new AssertionError("the client should see the chestplate's 8 armour");
			}
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(5);
			context.takeScreenshot("armored-elytra-front");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(5);
			context.takeScreenshot("armored-elytra-back");
			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.FIRST_PERSON);
				client.gui.setScreen(new InventoryScreen(client.player));
			});
			context.waitTicks(5);
			context.takeScreenshot("armored-elytra-inventory");
			context.runOnClient(client -> client.gui.setScreen(null));
		}
	}
}
