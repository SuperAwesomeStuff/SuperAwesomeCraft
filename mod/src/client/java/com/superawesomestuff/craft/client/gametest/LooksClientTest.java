package com.superawesomestuff.craft.client.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.superawesomestuff.craft.client.StewardScreen;
import com.superawesomestuff.craft.elytra.ArmoredElytra;
import com.superawesomestuff.craft.nether.NetherFurnace;
import com.superawesomestuff.craft.stronghold.StrongholdItems;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.VillageComponents;
import com.superawesomestuff.craft.village.VillageMark;
import com.superawesomestuff.craft.village.build.Blueprints;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Things of ours that only need looking at, all in one world: armour points over 20, villagers' outfits, an Armored
 * Elytra worn and in the inventory, broken gear in the hotbar, the pieces of a broken Eye of Nether, the Nether furnace and
 * its screen, the Steward's screen at each stage of a Village, and tooltips. Run with {@code ./gradlew runClientGametest};
 * screenshots land in build/clientgametest/screenshots.
 */
public class LooksClientTest implements FabricClientGameTest {
	/** The Steward's blue robe. The sky is lighter. */
	private static final Pixels.Colour ROBE = (r, g, b) -> b > r * 2 && b > g * 1.5 && b < 200;
	private static final Pixels.Colour WINGS = (r, g, b) -> r > 45 && r < 140 && b > g + 4 && g > r + 4 && b < r + 45;

	/** The iris of an Eye of Nether, and of an Eye of Ender. The portal particles round a breaking Eye are purple. */
	private static final Pixels.Colour RED_IRIS = (r, g, b) -> r > 120 && r > g * 2 && r > b * 1.5;
	private static final Pixels.Colour GREEN_IRIS = (r, g, b) -> g > 100 && g > r * 1.15 && g > b * 1.3;

	/** Eyes of Nether that break against the sky leave red pieces, and Eyes of Ender still leave green ones. */
	private static void brokenEyes(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		// Hearts are red, and the crosshair turns purple to green.
		context.runOnClient(client -> client.gui.hud.toggle());
		for (Item item : List.of(StrongholdItems.EYE_OF_NETHER, Items.ENDER_EYE)) {
			singleplayer.getServer().runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, -40);
				// One that was never told where to fly always breaks.
				for (int i = 0; i < 8; i++) {
					EyeOfEnder eye = new EyeOfEnder(player.level(), player.getX(), player.getEyeY() + 1.9, player.getZ() + 2.3);
					eye.setItem(new ItemStack(item));
					player.level().addFreshEntity(eye);
				}
			});
			context.waitFor(client -> eyes(client) == 8);
			context.waitFor(client -> eyes(client) == 0);
			// They're gone a moment before their pieces appear.
			context.waitTicks(2);
			boolean nether = item == StrongholdItems.EYE_OF_NETHER;
			Pixels pieces = Pixels.shoot(context, nether ? "broken-eye-of-nether" : "broken-eye-of-ender")
				.shows("the pieces of its iris", 200, nether ? RED_IRIS : GREEN_IRIS);
			int wrong = pieces.count(0, 0, pieces.width(), pieces.height(), nether ? GREEN_IRIS : RED_IRIS);
			if (wrong > 0) {
				throw new AssertionError(pieces.name() + ".png shows the other Eye's pieces: " + wrong + " pixels");
			}
		}
		context.runOnClient(client -> client.gui.hud.toggle());
	}

	private static final Pixels.Colour NETHER_BRICKS = (r, g, b) -> r > 20 && r < 75 && r > g * 1.5 && b >= g && b < r * 0.8;
	private static final Pixels.Colour CRIMSON_WOOD = (r, g, b) -> r > 50 && r > g * 1.7 && b > g * 1.2 && b < r * 0.9;
	private static final Pixels.Colour FIRE = (r, g, b) -> r > 180 && g > 90 && g < r && b < 60;

	/** A cold and a lit Nether furnace, then a lit furnace of vanilla's to compare, and what's inside while it smelts. */
	private static void netherFurnace(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		var server = singleplayer.getServer();
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, 25);
			BlockPos front = player.blockPosition().south(3);
			player.level().setBlockAndUpdate(front.east(), NetherFurnace.BLOCK.defaultBlockState());
			for (BlockPos at : List.of(front, front.west())) {
				Block block = at.equals(front) ? NetherFurnace.BLOCK : Blocks.FURNACE;
				player.level().setBlockAndUpdate(at, block.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.NORTH));
				AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) player.level().getBlockEntity(at);
				furnace.setItem(0, new ItemStack(Items.RAW_IRON, 32));
				furnace.setItem(1, new ItemStack(Items.COAL, 8));
			}
			player.getInventory().setItem(0, new ItemStack(NetherFurnace.ITEM));
		});
		// Two and a half items in, so the arrow is half way.
		context.waitTicks(330);
		Pixels.shoot(context, "nether-furnace")
			.shows("the nether bricks", 10_000, NETHER_BRICKS)
			.shows("the crimson corners", 1000, CRIMSON_WOOD)
			.shows("the fire", 1000, FIRE);
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			BlockPos front = player.blockPosition().south(3);
			player.level().getBlockState(front).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(front), Direction.NORTH, front, false));
		});
		context.waitForScreen(FurnaceScreen.class);
		context.waitTicks(3);
		String title = context.computeOnClient(client -> client.gui.screen().getTitle().getString());
		if (!title.equals("Nether Furnace")) {
			throw new AssertionError("The screen should be called Nether Furnace, not " + title);
		}
		Pixels.shoot(context, "nether-furnace-screen").shows("the furnace screen", 30_000, Pixels.exactly(0xC6C6C6));
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.closeContainer();
			player.getInventory().clearContent();
			BlockPos front = player.blockPosition().south(3);
			for (BlockPos at : List.of(front.east(), front, front.west())) {
				((net.minecraft.world.Container) player.level().getBlockEntity(at)).clearContent();
				player.level().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
			}
		});
		context.waitFor(client -> client.gui.screen() == null);
	}

	private static int eyes(Minecraft client) {
		return client.level.getEntitiesOfClass(EyeOfEnder.class, client.player.getBoundingBox().inflate(8)).size();
	}

	/** The armour bar's full icon, vanilla's and ours. Most of an icon is one colour: 28 of its pixels, or 16 in the left half. */
	private static final Pixels.Colour ARMOUR = Pixels.exactly(0xB8B9C4);
	private static final Pixels.Colour OVER_TWENTY = (r, g, b) -> Math.abs(r - 58) <= 2 && Math.abs(g - 185) <= 2 && Math.abs(b - 184) <= 2;

	/** Points over 20 colour the armour bar's icons from the left, and nothing else about the bar changes. */
	private static void armourOverTwenty(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		armourBar(context, singleplayer, "armour-bar-20", 20, 0, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
		armourBar(context, singleplayer, "armour-bar-23", 23, 0, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.DIAMOND_BOOTS);
		armourBar(context, singleplayer, "armour-bar-24", 24, 0, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
		// A second row of hearts moves the bar up.
		singleplayer.getServer().runCommand("effect give @a absorption infinite 0 true");
		context.waitFor(client -> client.player.getAbsorptionAmount() == 4);
		armourBar(context, singleplayer, "armour-bar-24-absorption", 24, 10, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
		singleplayer.getServer().runCommand("effect clear @a");
		singleplayer.getServer().runCommand("clear @a");
		context.waitFor(client -> client.player.getArmorValue() == 0 && client.player.getAbsorptionAmount() == 0);
	}

	private static void armourBar(ClientGameTestContext context, TestSingleplayerContext singleplayer, String name, int points, int raised,
		Item helmet, Item chestplate, Item leggings, Item boots) {
		singleplayer.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chestplate));
			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(leggings));
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
		});
		context.waitFor(client -> client.player.getArmorValue() == points);
		context.waitTicks(2);
		int scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
		int left = (context.computeOnClient(client -> client.getWindow().getGuiScaledWidth()) / 2 - 91) * scale;
		int top = (context.computeOnClient(client -> client.getWindow().getGuiScaledHeight()) - 49 - raised) * scale;
		Pixels bar = Pixels.shoot(context, name);
		for (int icon = 0; icon < 10; icon++) {
			int over = Math.clamp(points - 20 - icon * 2, 0, 2);
			int coloured = over == 2 ? 28 : over * 16;
			int x = left + icon * 8 * scale;
			int ours = bar.count(x, top, x + 8 * scale, top + 9 * scale, OVER_TWENTY);
			int vanillas = bar.count(x, top, x + 8 * scale, top + 9 * scale, ARMOUR);
			if (ours != coloured * scale * scale || vanillas != (28 - coloured) * scale * scale) {
				throw new AssertionError(name + ".png, icon " + icon + ": " + ours + " pixels in our colour and " + vanillas + " in vanilla's, at scale " + scale);
			}
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			var server = singleplayer.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode survival @a");
			brokenEyes(context, singleplayer);
			netherFurnace(context, singleplayer);
			// A message about new armour would cover the armour bar.
			server.runCommand("gamerule show_advancement_messages false");
			armourOverTwenty(context, singleplayer);
			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, 10);
				player.level().setBlockAndUpdate(player.blockPosition().south(3).east(), Blocks.BELL.defaultBlockState());
				player.setItemSlot(EquipmentSlot.CHEST, ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.DIAMOND_CHESTPLATE)));
				player.getInventory().setItem(1, ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.NETHERITE_CHESTPLATE)));
				ItemStack broken = new ItemStack(Items.IRON_PICKAXE);
				broken.setDamageValue(broken.getMaxDamage());
				player.getInventory().setItem(8, broken);
			});
			server.runCommand("execute at @p run summon minecraft:villager ~ ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:steward\",level:1,type:\"minecraft:plains\"}}");
			server.runCommand("execute at @p run summon minecraft:villager ~-1.5 ~ ~3 "
				+ "{NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:\"superawesomecraft:engineer\",level:1,type:\"minecraft:plains\"}}");
			context.waitFor(client -> client.level.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class,
				client.player.getBoundingBox().inflate(8)).size() == 2);
			context.waitTicks(5);
			Pixels.shoot(context, "looks-villagers")
				.shows("the Steward's blue robe", 3000, ROBE)
				.shows("the broken pickaxe in red", 100, 850, 650, 920, 720, Pixels.exactly(0xFF2020));

			// The Armored Elytra: the chestplate on the body, the wings behind it, and both in its icon.
			boolean armour = context.computeOnClient(client -> client.player.getArmorValue() == 8);
			if (!armour) {
				throw new AssertionError("the client should see the chestplate's 8 armour");
			}
			context.runOnClient(client -> {
				client.player.setYRot(180);
				client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			});
			context.waitTicks(5);
			Pixels.shoot(context, "armored-elytra-front").shows("the diamond chestplate on the body", 2000, 540, 200, 740, 600, Pixels.DIAMOND);
			context.runOnClient(client -> {
				client.player.setYRot(0);
				client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			});
			context.waitTicks(5);
			Pixels.shoot(context, "armored-elytra-back").shows("the wings", 5000, 540, 200, 740, 600, WINGS);
			context.runOnClient(client -> {
				client.options.setCameraType(CameraType.FIRST_PERSON);
				client.gui.setScreen(new InventoryScreen(client.player));
			});
			context.waitTicks(2);
			Pixels.shoot(context, "armored-elytra-inventory").shows("the chestplate in the worn Elytra's icon", 200, 396, 184, 450, 238, Pixels.DIAMOND);
			context.setScreen(() -> null);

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
			Pixels.shoot(context, "steward-screen-level-1").shows("the Steward's screen", 30_000, Pixels.exactly(0xC6C6C6));
			VillageInputClientTest.hover(context, context.computeOnClient(client -> ((StewardScreen) client.gui.screen()).offerCenter(3)));
			context.takeScreenshot("steward-screen-visit-tooltip");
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
				screen.mouseClicked(new MouseButtonEvent(at[0], at[1], new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
			});
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-quest-picked");

			context.setScreen(() -> new StewardScreen(new StewardScreenSync.Payload(44, "", 0, 0, 0, 0, 0, 0, 0, 0, "", 0, List.of(), 0, 0, false, false, 0, 0, 0, 0, 0, 2, 6, 0, 0, 0, 0)));
			context.waitTicks(2);
			context.takeScreenshot("steward-screen-no-village");
			context.setScreen(() -> null);

			context.runOnClient(client -> {
				ItemStack bell = new ItemStack(Items.BELL);
				bell.set(VillageComponents.VILLAGE, new VillageMark(UUID.randomUUID(), "Hazelmere"));
				tooltip(client, bell, "Bell of Hazelmere");
				tooltip(client, client.player.getInventory().getItem(8), "Broken: repair it in a crafting grid", "Repair with: Iron Ingot");
				tooltip(client, client.player.getInventory().getItem(1), "Armored with Netherite Chestplate", "+9 Armor");
				tooltip(client, new ItemStack(Items.NETHERITE_CHESTPLATE), "+9 Armor", "+3 Armor Toughness");
				tooltip(client, new ItemStack(Blueprints.BLUEPRINT), "Pick a building at a Builder's Bench");
			});
		}
	}

	private static void tooltip(net.minecraft.client.Minecraft client, ItemStack stack, String... expected) {
		List<String> lines = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
			.stream().map(Component::getString).toList();
		for (String line : expected) {
			if (!lines.contains(line)) {
				throw new AssertionError("The tooltip should say \"" + line + "\", got " + lines);
			}
		}
	}
}
