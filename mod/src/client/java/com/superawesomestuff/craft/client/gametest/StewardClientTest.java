package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.StewardScreen;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.VillageComponents;
import com.superawesomestuff.craft.village.VillageMark;
import com.superawesomestuff.craft.village.quest.QuestTemplate;
import com.superawesomestuff.craft.village.quest.QuestTemplates;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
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
			singleplayer.getServer().runCommand("give @a superawesomecraft:villager_charter 4");
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setYRot(0);
				player.setXRot(10);
				BlockPos front = player.blockPosition().south(3);
				player.level().setBlockAndUpdate(front.east(), Blocks.BELL.defaultBlockState());
			});
			singleplayer.getServer().runCommand("execute at @p run summon minecraft:villager ~ ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:steward\",level:1,type:\"minecraft:plains\"}}");
			singleplayer.getServer().runCommand("execute at @p run summon minecraft:villager ~-1.5 ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:engineer\",level:1,type:\"minecraft:plains\"}}");
			context.waitTicks(20);
			context.takeScreenshot("steward-villager");

			List<StewardScreenSync.QuestView> quests = List.of(
				new StewardScreenSync.QuestView(1, Component.literal("Bring Logs"), new ItemStack(Items.OAK_LOG), 0, true, 20, 64, 6, 20, true, 12, false, 2, Component.empty(), false, false),
				new StewardScreenSync.QuestView(2, Component.literal("Kill Pillagers at 120, -340"), new ItemStack(Items.IRON_SWORD), 2, false, 7, 15, 12, 4, true, 0, false, 2, Component.empty(), false, false),
				new StewardScreenSync.QuestView(3, Component.literal("Visit a shipwreck"), new ItemStack(Items.COMPASS), 3, false, 0, 1, 8, 0, false, 0, false, 2, Component.literal("About 700 blocks north-east"), true, false),
				new StewardScreenSync.QuestView(4, Component.literal("Brew potions"), new ItemStack(Items.POTION), 1, true, 0, 4, 10, 0, false, 0, true, 2, Component.empty(), false, false),
				new StewardScreenSync.QuestView(5, Component.literal("Breed Cows"), new ItemStack(Items.WHEAT), 4, false, 0, 5, 5, 0, false, 0, false, 2, Component.empty(), false, false),
				new StewardScreenSync.QuestView(6, Component.literal("Bake Bread"), new ItemStack(Items.BREAD), 1, true, 0, 16, 5, 0, false, 16, false, 2, Component.empty(), false, false));
			StewardScreenSync.Payload levelOne = new StewardScreenSync.Payload(42, "Hazelmere", 1, 7, 4, 2, 0, 5, 5, 0, "", 1, quests, 2, 1500, false, false, 26, 0, 3, 3, 1, 2, 6, 3, 10, 60, 20);
			context.setScreen(() -> new StewardScreen(levelOne));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-level-1");
			VillageInputClientTest.hover(context, context.computeOnClient(client -> ((StewardScreen) client.gui.screen()).offerCenter(3)));
			context.takeScreenshot("steward-screen-visit-tooltip");
			VillageInputClientTest.click(context, context.computeOnClient(client -> ((StewardScreen) client.gui.screen()).offerCenter(4)));
			VillageInputClientTest.hover(context, context.computeOnClient(client -> ((StewardScreen) client.gui.screen()).rerollCenter()));
			context.takeScreenshot("steward-screen-nothing-to-hand-in");
			VillageInputClientTest.click(context, context.computeOnClient(client -> ((StewardScreen) client.gui.screen()).offerCenter(0)));
			context.takeScreenshot("steward-screen-level-up-not-ready");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload(
				43, "Hazelmere", 3, 18, 16, 31, 6, 16, 30, 6, "nether", 3, quests, 2, 1500, true, false, 140, 60, 4, 2, 3, 2, 6, 0, 20, 150, 30)));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-level-3");

			// Picking a hand-in quest fills the trade slots, as picking a vanilla trade does.
			context.runOnClient(client -> {
				StewardScreen screen = (StewardScreen) client.gui.screen();
				int[] at = screen.offerCenter(1);
				screen.mouseClicked(new MouseButtonEvent(at[0], at[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
			});
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-quest-picked");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload(44, "", 0, 0, 0, 0, 0, 0, 0, 0, "", 0, List.of(), 0, 0, false, false, 0, 0, 0, 0, 0, 2, 6, 0, 0, 0, 0)));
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
