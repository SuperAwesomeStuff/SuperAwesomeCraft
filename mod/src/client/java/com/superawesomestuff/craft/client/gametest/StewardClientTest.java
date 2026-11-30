package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.StewardScreen;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.VillageComponents;
import com.superawesomestuff.craft.village.VillageMark;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;

/**
 * Shows the Village pieces in a real client: a Steward next to his bell (his gold chain), the Steward's screen, and the
 * marked bell's tooltip. Run with {@code ./gradlew runClientGametest}; screenshots land in
 * build/clientgametest/screenshots.
 */
public class StewardClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			singleplayer.getServer().runCommand("time set day");
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setYRot(0);
				player.setXRot(10);
				BlockPos front = player.blockPosition().south(3);
				player.level().setBlockAndUpdate(front.east(), Blocks.BELL.defaultBlockState());
			});
			singleplayer.getServer().runCommand("execute at @p run summon minecraft:villager ~ ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:steward\",level:1,type:\"minecraft:plains\"}}");
			context.waitTicks(20);
			context.takeScreenshot("steward-villager");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload(
				"Hazelmere", 1, 7, 4, 3, 2, 5, 3, 5, 0, "", 1)));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-level-1");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload(
				"Hazelmere", 3, 18, 16, 8, 31, 16, 8, 30, 6, "nether", 3)));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-level-3");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload("", 0, 0, 0, 0, 0, 0, 0, 0, 0, "", 0)));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-no-village");
			context.setScreen(() -> null);

			// The marked bell's tooltip names its Village.
			context.runOnClient(client -> {
				ItemStack bell = new ItemStack(Items.BELL);
				bell.set(VillageComponents.VILLAGE, new VillageMark(UUID.randomUUID(), "Hazelmere"));
				List<Component> lines = bell.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
				boolean named = lines.stream().anyMatch(line -> line.getString().equals("Bell of Hazelmere"));
				if (!named) {
					throw new AssertionError("The marked bell's tooltip should say \"Bell of Hazelmere\", got " + lines);
				}
			});
		}
	}
}
