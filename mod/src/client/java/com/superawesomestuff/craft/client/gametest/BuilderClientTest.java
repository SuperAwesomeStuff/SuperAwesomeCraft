package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuildingCatalogue;
import com.superawesomestuff.craft.village.build.Builders;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Shows the Builder in a real client: him and his bench, his screen with the catalogue, a planned building's preview,
 * and the building he builds. Run with {@code ./gradlew runClientGametest}; screenshots land in
 * build/clientgametest/screenshots.
 */
public class BuilderClientTest implements FabricClientGameTest {
	private static final Identifier HOUSE = Identifier.withDefaultNamespace("village/plains/houses/plains_small_house_1");

	private static Villager builder(ServerPlayer player) {
		return player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(16), Builders::isBuilder).getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		com.superawesomestuff.craft.village.VillageConfig.get().builder.enabled = true;
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			singleplayer.getServer().runCommand("time set day");
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setYRot(0);
				player.setXRot(15);
				BlockPos front = player.blockPosition().south(3);
				player.level().setBlockAndUpdate(front.east(), Builders.BENCH.defaultBlockState());
				player.level().setBlockAndUpdate(front.east(2), Blocks.CHEST.defaultBlockState());
			});
			singleplayer.getServer().runCommand("execute at @p run summon minecraft:villager ~ ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:builder\",level:1,type:\"minecraft:plains\"}}");
			context.waitTicks(20);
			context.takeScreenshot("builder-villager");

			// His screen, opened the way a right-click opens it.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Villager builder = builder(player);
				BlockPos bench = player.blockPosition().south(3).east();
				builder.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(player.level().dimension(), bench));
				Builders.openBuilder(player, player.level(), builder);
			});
			context.waitTicks(5);
			context.runOnClient(client -> {
				if (!(client.gui.screen() instanceof com.superawesomestuff.craft.client.BuilderMenuScreen)) {
					throw new AssertionError("Right-clicking the Builder should open his screen, got " + client.gui.screen());
				}
			});
			context.runOnClient(client -> client.gui.toastManager().clear());
			context.takeScreenshot("builder-screen");

			// The bench's catalogue, where a blueprint gets its building.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Builders.openBench(player, player.level(), player.blockPosition().south(3).east());
			});
			context.waitTicks(5);
			context.runOnClient(client -> client.gui.toastManager().clear());
			context.takeScreenshot("builder-bench");

			// Plan a house behind the player, facing away from the bench.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setYRot(180);
				player.setXRot(35);
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 180, 35);
				Villager builder = builder(player);
				BuildingCatalogue.Building house = BuildingCatalogue.get(server, HOUSE);
				Builders.plan(builder, house, player);
				Builders.openBuilder(player, player.level(), builder);
			});
			context.waitTicks(25);
			context.takeScreenshot("builder-screen-planned");
			context.setScreen(() -> null);
			// A plan shows its outline (and anything in the way, in red) while it waits to start.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.level().setBlockAndUpdate(player.blockPosition().north(4), Blocks.OAK_LOG.defaultBlockState());
				Builders.showPreview(player.level(), builder(player));
			});
			context.waitTicks(3);
			context.takeScreenshot("builder-plan-preview");
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.level().setBlockAndUpdate(player.blockPosition().north(4), Blocks.AIR.defaultBlockState());
			});

			// Fill the chest by his bench, start, and let him build it.
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ServerLevel level = player.level();
				Villager builder = builder(player);
				BuildingCatalogue.Building house = BuildingCatalogue.get(server, HOUSE);
				Container chest = (Container) level.getBlockEntity(player.blockPosition().south(3).east(2));
				int slot = 0;
				for (Map.Entry<Item, Integer> entry : house.materials().entrySet()) {
					int left = entry.getValue();
					while (left > 0 && slot < chest.getContainerSize()) {
						int count = Math.min(left, new ItemStack(entry.getKey()).getMaxStackSize());
						chest.setItem(slot++, new ItemStack(entry.getKey(), count));
						left -= count;
					}
				}
				Builders.Start start = Builders.start(level, builder, player);
				if (start != Builders.Start.STARTED) {
					throw new AssertionError("The Builder should start, got " + start);
				}
				for (int i = 0; i < house.blocks() / 2; i++) {
					Builders.step(level, builder);
				}
			});
			context.waitTicks(10);
			context.takeScreenshot("builder-half-built");
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Villager builder = builder(player);
				for (int i = 0; i < 2000 && builder.getAttached(Builders.JOB) != null; i++) {
					Builders.Result result = Builders.step(player.level(), builder);
					if (result != Builders.Result.PLACED && result != Builders.Result.DONE) {
						throw new AssertionError("The Builder got stuck: " + result + " " + Builders.stillNeeds(player.level(), builder));
					}
				}
				player.connection.teleport(player.getX() + 8, player.getY() + 4, player.getZ() + 6, 145, 20);
			});
			context.waitTicks(20);
			context.takeScreenshot("builder-house");
		}
	}
}
