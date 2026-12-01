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

			// Every quest's title fits on the board, at its biggest amount and with a long outpost position.
			context.runOnClient(client -> {
				List<String> tooLong = new java.util.ArrayList<>();
				for (QuestTemplate template : QuestTemplates.all()) {
					Component title = Component.translatableWithFallback(template.titleKey(), template.title(), template.amountAt(5), "-9999, -9999");
					if (client.font.width(title) > StewardScreen.TITLE_W) {
						tooLong.add(title.getString());
					}
				}
				if (!tooLong.isEmpty()) {
					throw new AssertionError("quest titles too long for the board: " + tooLong);
				}
			});

			List<StewardScreenSync.QuestView> quests = List.of(
				new StewardScreenSync.QuestView(1, Component.literal("Bring Logs"), new ItemStack(Items.OAK_LOG), 0, true, 20, 64, 6, 20, true, 12, false),
				new StewardScreenSync.QuestView(2, Component.literal("Kill Pillagers at 120, -340"), new ItemStack(Items.IRON_SWORD), 2, false, 7, 15, 12, 4, true, 0, false),
				new StewardScreenSync.QuestView(3, Component.literal("Visit a shipwreck"), new ItemStack(Items.COMPASS), 3, false, 0, 1, 8, 0, false, 0, false),
				new StewardScreenSync.QuestView(4, Component.literal("Brew potions"), new ItemStack(Items.POTION), 1, true, 0, 4, 10, 0, false, 0, true),
				new StewardScreenSync.QuestView(5, Component.literal("Breed Cows"), new ItemStack(Items.WHEAT), 4, false, 0, 5, 5, 0, false, 0, false),
				new StewardScreenSync.QuestView(6, Component.literal("Bake Bread"), new ItemStack(Items.BREAD), 1, true, 0, 16, 5, 0, false, 16, false));
			List<StewardScreenSync.MarketRow> market = List.of(
				new StewardScreenSync.MarketRow(new ItemStack(Items.WHEAT), 40, 64), new StewardScreenSync.MarketRow(new ItemStack(Items.CARROT), 64, 64),
				new StewardScreenSync.MarketRow(new ItemStack(Items.BEEF), 8, 32), new StewardScreenSync.MarketRow(new ItemStack(Items.COD), 0, 64),
				new StewardScreenSync.MarketRow(new ItemStack(Items.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE)), 16, 64), new StewardScreenSync.MarketRow(new ItemStack(Items.BONE), 64, 64));
			StewardScreenSync.Payload levelOne = new StewardScreenSync.Payload(42, "Hazelmere", 1, 7, 4, 2, 0, 5, 5, 0, "", 1, quests, 2, 1500, false, false, 26, 0, 3, 3, 1, 2, 6, 3, market, 754, 10, 60, 20);
			context.setScreen(() -> new StewardScreen(levelOne));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-level-1");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload(
				43, "Hazelmere", 3, 18, 16, 31, 6, 16, 30, 6, "nether", 3, quests, 2, 1500, true, false, 140, 60, 4, 2, 3, 2, 6, 0, market, 754, 20, 150, 30)));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-level-3");

			// The Quests tab.
			context.runOnClient(client -> {
				StewardScreen screen = (StewardScreen) client.gui.screen();
				int left = (screen.width - 300) / 2;
				int top = (screen.height - 222) / 2;
				screen.mouseClicked(new MouseButtonEvent(left + 300 - 124, top + 12, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
			});
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-quests");

			// The You tab: standing and discount band.
			context.runOnClient(client -> {
				StewardScreen screen = (StewardScreen) client.gui.screen();
				int left = (screen.width - 300) / 2;
				int top = (screen.height - 222) / 2;
				screen.mouseClicked(new MouseButtonEvent(left + 300 - 32, top + 12, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
			});
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-you");

			// The Market tab: today's demand.
			context.runOnClient(client -> {
				StewardScreen screen = (StewardScreen) client.gui.screen();
				int left = (screen.width - 300) / 2;
				int top = (screen.height - 222) / 2;
				screen.mouseClicked(new MouseButtonEvent(left + 300 - 78, top + 12, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
			});
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-market");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload(44, "", 0, 0, 0, 0, 0, 0, 0, 0, "", 0, List.of(), 0, 0, false, false, 0, 0, 0, 0, 0, 2, 6, 0, List.of(), 0, 0, 0, 0)));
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
