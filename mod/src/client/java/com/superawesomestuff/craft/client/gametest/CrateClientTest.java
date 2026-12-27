package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.crate.CrateBlockEntity;
import com.superawesomestuff.craft.crate.Crates;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A crate in a real game (docs/season-1/nether.md#crates): how it looks beside a barrel, a chest and a Shulker box, opened
 * with a real right-click under a solid block, and its tooltip. What it keeps and refuses are server rules that
 * {@code CrateTests} covers. Run with {@code ./gradlew runClientGametest}.
 */
public class CrateClientTest implements FabricClientGameTest {
	/** The crate's teal wood. The sky is bluer, and grass has less blue. */
	private static final Pixels.Colour TEAL = (r, g, b) -> g > 40 && g > r * 1.7 && b > r * 1.6 && Math.abs(g - b) < 25;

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
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				BlockPos feet = player.blockPosition();
				BlockPos row = feet.south(3);
				player.connection.teleport(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 25);
				player.level().setBlockAndUpdate(row.east(2), Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH));
				player.level().setBlockAndUpdate(row.east(), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
				player.level().setBlockAndUpdate(row, Crates.BLOCK.defaultBlockState());
				player.level().setBlockAndUpdate(row.west(), Blocks.WARPED_PLANKS.defaultBlockState());
				player.level().setBlockAndUpdate(row.west(2), Blocks.SHULKER_BOX.defaultBlockState());
				CrateBlockEntity crate = (CrateBlockEntity) player.level().getBlockEntity(row);
				crate.setItem(0, new ItemStack(Items.QUARTZ, 40));
				crate.setItem(4, new ItemStack(Items.GOLD_INGOT, 12));
				player.getInventory().setItem(0, full());
				player.getInventory().setItem(1, new ItemStack(Items.SHULKER_BOX));
			});
			context.waitFor(client -> client.level.getBlockState(client.player.blockPosition().south(3)).is(Crates.BLOCK));
			context.waitTicks(10);
			Pixels.shoot(context, "crate-in-the-world")
				.shows("the crate's side", 4000, 540, 330, 740, 620, TEAL)
				.shows("the crate in the hotbar", 200, 372, 660, 428, 716, TEAL);

			// A closer look at the top and two sides.
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.level().setBlockAndUpdate(player.blockPosition().south(3).east(), Blocks.AIR.defaultBlockState());
				player.connection.teleport(player.getX() + 1.6, player.getY(), player.getZ() + 1.4, 45, 35);
			});
			context.waitTicks(10);
			Pixels.shoot(context, "crate-close-up").shows("the crate up close", 40_000, TEAL);

			// A block on top doesn't keep it shut.
			BlockPos at = context.computeOnClient(client -> BlockPos.containing(client.player.getX() - 1.6, client.player.getY(), client.player.getZ() + 1.6));
			server.runOnServer(s -> s.overworld().setBlockAndUpdate(at.above(), Blocks.STONE.defaultBlockState()));
			context.waitTicks(5);
			VillageInputClientTest.rightClick(context, Vec3.atCenterOf(at));
			context.waitForScreen(ContainerScreen.class);
			context.waitTicks(5);
			Pixels.shoot(context, "crate-screen").shows("the crate's screen", 30_000, Pixels.exactly(0xC6C6C6));

			// Its slots refuse a crate and a Shulker box before the server says so, and the tooltip lists what's inside.
			int[] mouse = context.computeOnClient(client -> {
				ContainerScreen screen = (ContainerScreen) client.gui.screen();
				List<Slot> slots = screen.getMenu().slots;
				check(slots.size() == 9 + 36, "the crate should have 9 slots");
				check(screen.getTitle().getString().equals("Crate"), "the screen should be called Crate");
				check(slots.getFirst().getItem().is(Items.QUARTZ), "the quartz should be in the first slot");
				check(!slots.get(1).mayPlace(full()) && !slots.get(1).mayPlace(new ItemStack(Items.SHULKER_BOX)), "its slots should refuse boxes");
				check(slots.get(1).mayPlace(new ItemStack(Items.STICK)), "its slots should take anything else");
				List<String> lines = full().getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
					.stream().map(Component::getString).toList();
				check(lines.contains("5 x Diamond") && lines.contains("and 1 more..."), "the tooltip should list what's inside, got " + lines);
				// The first hotbar slot. The screen is 176 by 132.
				Slot slot = slots.get(9 + 27);
				check(slot.getItem().is(Crates.ITEM), "the first hotbar slot should have the crate");
				return new int[] {(client.getWindow().getGuiScaledWidth() - 176) / 2 + slot.x + 8, (client.getWindow().getGuiScaledHeight() - 132) / 2 + slot.y + 8};
			});
			VillageInputClientTest.hover(context, mouse);
			context.waitTicks(2);
			context.takeScreenshot("crate-tooltip");
			context.setScreen(() -> null);
		}
	}

	/** Six different things, so the tooltip runs out of lines, and a name from an anvil. */
	private static ItemStack full() {
		ItemStack crate = new ItemStack(Crates.ITEM);
		crate.set(DataComponents.CUSTOM_NAME, Component.literal("Mining Trip"));
		crate.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.TORCH, 64),
			new ItemStack(Items.COOKED_BEEF, 32), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.LADDER, 16), new ItemStack(Items.TNT, 20))));
		return crate;
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
