package com.superawesomestuff.craft.client.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.client.SlotEnchantingScreen;
import com.superawesomestuff.craft.client.StewardScreen;
import com.superawesomestuff.craft.enchanting.EnchantRules;
import com.superawesomestuff.craft.enchanting.SlotEnchantingMenu;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuildingCatalogue;
import com.superawesomestuff.craft.village.build.Builders;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Takes the screenshots on the wiki, in a bigger window with notices cleared. It checks nothing, so
 * {@code tools/clienttest.sh} only runs it, and the other tests called Wiki, for {@code tools/clienttest.sh wiki}. Every name starts with "wiki-"; add the ones you want to the wiki
 * with {@code tools/site/pictures.py}.
 */
public class WikiScreenshotsClientTest implements FabricClientGameTest {
	private static final Identifier HOUSE = Identifier.withDefaultNamespace("village/plains/houses/plains_small_house_1");

	static void shot(ClientGameTestContext context, String name) {
		context.runOnClient(client -> {
			client.gui.toastManager().clear();
			if (!client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
		context.waitTicks(3);
		context.takeScreenshot("wiki-" + name);
	}

	private static void click(ClientGameTestContext context, int x, int y) {
		context.runOnClient(client -> client.gui.screen().mouseClicked(
			new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false));
		context.waitTicks(2);
	}

	/** Stands the player off to the front corner of the planned house, looking at all of it. */
	private static void lookAtHouse(ServerPlayer player) {
		Villager builder = builder(player);
		Builders.Job job = builder.getAttached(Builders.JOB);
		BuildingCatalogue.Building house = BuildingCatalogue.get(player.level().getServer(), HOUSE);
		Vec3 center = Builders.box(house, job).getCenter().add(0, 3.5, 0);
		Vec3 eye = center.add(10, 2, 12);
		Vec3 d = center.subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
	}

	private static Villager builder(ServerPlayer player) {
		return player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(32), Builders::isBuilder).getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		// The Builder is off by default for now; turn him on to test him.
		com.superawesomestuff.craft.village.VillageConfig.get().builder.enabled = true;
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> client.options.guiScale().set(3));
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			var server = singleplayer.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("weather clear");

			// The village's new villagers: the Steward by his bell, the Builder by his bench, and the Engineer.
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, 12);
				BlockPos front = player.blockPosition().south(4);
				player.level().setBlockAndUpdate(front.west(2), Blocks.BELL.defaultBlockState());
				player.level().setBlockAndUpdate(front.east(2), Builders.BENCH.defaultBlockState());
				player.level().setBlockAndUpdate(front.east(3), Blocks.CHEST.defaultBlockState());
				player.level().setBlockAndUpdate(front.south(1), Blocks.CRAFTER.defaultBlockState());
			});
			server.runCommand("execute at @p run summon minecraft:villager ~-1 ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:steward\",level:1,type:\"minecraft:plains\"}}");
			server.runCommand("execute at @p run summon minecraft:villager ~1 ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:builder\",level:1,type:\"minecraft:plains\"}}");
			server.runCommand("execute at @p run summon minecraft:villager ~0 ~ ~4.2 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:engineer\",level:1,type:\"minecraft:plains\"}}");
			context.waitTicks(30);
			shot(context, "village-villagers");

			// The Steward's screen, with a village part way to level 3. The quests are the ones the game has at level 2.
			List<StewardScreenSync.QuestView> quests = List.of(
				new StewardScreenSync.QuestView(1, Component.literal("Bring Flint"), new ItemStack(Items.FLINT), 0, true, 6, 12, 5, 6, true, 6, false, 1, Component.empty(), false, false),
				new StewardScreenSync.QuestView(2, Component.literal("Kill Pillagers at 120, -340"), new ItemStack(Items.IRON_SWORD), 2, false, 7, 10, 10, 4, true, 0, false, 2, Component.empty(), false, false),
				new StewardScreenSync.QuestView(3, Component.literal("Visit a shipwreck"), new ItemStack(Items.COMPASS), 3, false, 0, 1, 6, 0, false, 0, false, 2, Component.literal("About 700 blocks north-east"), true, false),
				new StewardScreenSync.QuestView(4, Component.literal("Make Composters"), new ItemStack(Items.COMPOSTER), 1, true, 0, 3, 5, 0, false, 0, false, 2, Component.empty(), false, false),
				new StewardScreenSync.QuestView(5, Component.literal("Breed Cows"), new ItemStack(Items.WHEAT), 4, false, 2, 3, 3, 0, true, 0, false, 2, Component.empty(), false, false),
				new StewardScreenSync.QuestView(6, Component.literal("Make Lanterns"), new ItemStack(Items.LANTERN), 1, true, 0, 4, 5, 0, false, 4, false, 2, Component.empty(), false, false));
			StewardScreenSync.Payload village = new StewardScreenSync.Payload(42, "Hazelmere", 2, 12, 11, 15, 0, 10, 15, 0, "", 2, quests, 3, 1500,
				true, false, 74, 20, 4, 2, 2, 2, 6, 5, 20, 150, 30);
			context.setScreen(() -> new StewardScreen(village));
			shot(context, "steward");
			// Picking the Flint quest puts the Flint in the trade slot and the Emeralds it pays in the output.
			int[] flint = context.computeOnClient(client -> ((StewardScreen) client.gui.screen()).offerCenter(1));
			click(context, flint[0], flint[1]);
			shot(context, "steward-hand-in");
			context.setScreen(() -> null);

			// The Builder's screen, with a house planned and its preview.
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				Villager builder = builder(player);
				builder.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(player.level().dimension(), player.blockPosition().south(4).east(2)));
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 180, 20);
			});
			context.waitTicks(5);
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				Villager builder = builder(player);
				Builders.plan(builder, BuildingCatalogue.get(s, HOUSE), player);
				// Something in the way, to show how it's marked.
				Builders.Job job = builder.getAttached(Builders.JOB);
				BuildingCatalogue.Building house = BuildingCatalogue.get(s, HOUSE);
				BlockPos inTheWay = house.place(house.steps().get(house.blocks() / 3), job.origin(), job.rotation());
				player.level().setBlockAndUpdate(inTheWay, Blocks.OAK_LOG.defaultBlockState());
				Builders.openBuilder(player, player.level(), builder);
			});
			context.waitForScreen(com.superawesomestuff.craft.client.BuilderMenuScreen.class);
			context.waitFor(client -> ((com.superawesomestuff.craft.client.BuilderMenuScreen) client.gui.screen()).previewReady(), 100);
			shot(context, "builder-screen");
			// The bench's catalogue, with the same house picked.
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.getInventory().add(new ItemStack(com.superawesomestuff.craft.village.build.Blueprints.BLUEPRINT));
				Builders.openBench(player, player.level(), Builders.benchOf(builder(player)).orElseThrow());
			});
			context.waitForScreen(com.superawesomestuff.craft.client.BenchScreen.class);
			int[] row = context.computeOnClient(client -> ((com.superawesomestuff.craft.client.BenchScreen) client.gui.screen()).rowCenter(HOUSE.toString()));
			if (row != null) {
				click(context, row[0], row[1]);
				context.waitFor(client -> ((com.superawesomestuff.craft.client.BenchScreen) client.gui.screen()).previewReady(), 100);
			}
			shot(context, "builder-bench");
			context.setScreen(() -> null);

			// The ghost in the world, from the side.
			server.runOnServer(s -> lookAtHouse(s.getPlayerList().getPlayers().getFirst()));
			context.waitTicks(20);
			shot(context, "builder-ghost");

			// He builds it.
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				ServerLevel level = player.level();
				Villager builder = builder(player);
				BuildingCatalogue.Building house = BuildingCatalogue.get(s, HOUSE);
				Builders.Job job = builder.getAttached(Builders.JOB);
				for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(Builders.box(house, job).getMinPosition()),
					BlockPos.containing(Builders.box(house, job).getMaxPosition()).offset(-1, -1, -1))) {
					if (level.getBlockState(pos).is(Blocks.OAK_LOG)) {
						level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
					}
				}
				Container chest = (Container) level.getBlockEntity(Builders.benchOf(builder).orElseThrow().east());
				int slot = 0;
				for (Map.Entry<Item, Integer> entry : house.materials().entrySet()) {
					int left = entry.getValue();
					while (left > 0) {
						int count = Math.min(left, new ItemStack(entry.getKey()).getMaxStackSize());
						chest.setItem(slot++, new ItemStack(entry.getKey(), count));
						left -= count;
					}
				}
				Builders.start(level, builder, player);
				for (int i = 0; i < house.blocks() * 2 && builder.getAttached(Builders.JOB) != null; i++) {
					Builders.step(level, builder);
				}
			});
			context.waitTicks(20);
			shot(context, "builder-finished");

			// The enchanting table.
			server.runCommand("gamemode survival @a");
			server.runCommand("give @a minecraft:amethyst_shard 64");
			server.runCommand("give @a minecraft:lapis_lazuli 40");
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().relative(player.getDirection().getOpposite(), 2);
				player.level().setBlockAndUpdate(pos, Blocks.ENCHANTING_TABLE.defaultBlockState());
				player.level().getBlockState(pos).useWithoutItem(player.level(), player,
					new BlockHitResult(Vec3.atCenterOf(pos), player.getDirection(), pos, false));
			});
			context.waitForScreen(SlotEnchantingScreen.class);
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
				var registry = s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				for (int i = 0; i < 3; i++) {
					EnchantRules.addLevel(sword, registry.getOrThrow(Enchantments.SHARPNESS));
				}
				player.containerMenu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(sword);
				player.containerMenu.broadcastChanges();
			});
			context.waitTicks(5);
			shot(context, "enchanting");
		}
		restore(context);
	}

	/** Puts the window back as the other tests expect it. */
	static void restore(ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.options.guiScale().set(0);
			if (client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
		context.getInput().resizeWindow(854, 480);
	}
}
