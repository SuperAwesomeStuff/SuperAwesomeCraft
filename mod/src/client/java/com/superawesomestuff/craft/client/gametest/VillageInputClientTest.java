package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.village.build.Blueprints;
import com.superawesomestuff.craft.client.BuildGhostRenderer;
import com.superawesomestuff.craft.client.StewardScreen;
import com.superawesomestuff.craft.village.Stewards;
import com.superawesomestuff.craft.village.Village;
import com.superawesomestuff.craft.village.VillageData;
import com.superawesomestuff.craft.village.VillageMembers;
import com.superawesomestuff.craft.village.build.BuildGhosts;
import com.superawesomestuff.craft.village.build.BuilderScreenSync;
import com.superawesomestuff.craft.village.build.BuildingCatalogue;
import com.superawesomestuff.craft.village.build.Builders;
import com.superawesomestuff.craft.village.quest.Quest;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;

/**
 * Plays the Village the way a player does, with real input: a real Villager takes a real bell, the player right-clicks
 * him with the use key, and presses every button on the Steward's and the Builder's screens with the mouse, then checks
 * on the server that each press did what it says. Nothing here calls the screens directly. It runs on a
 * dedicated server, as the playtest does. Run with {@code ./gradlew runClientGametest}.
 */
public class VillageInputClientTest implements FabricClientGameTest {
	/** The planks and logs of the house, in any light. */
	private static final Pixels.Colour WOOD = (red, green, blue) -> red > 60 && red > green * 1.1 && green > blue * 1.2;
	private static final Identifier HOUSE = Identifier.withDefaultNamespace("village/plains/houses/plains_small_house_1");

	@Override
	public void runTest(ClientGameTestContext context) {
		// The Builder is off by default for now; turn him on to test him.
		com.superawesomestuff.craft.village.VillageConfig.get().builder.enabled = true;
		context.getInput().resizeWindow(854, 480);
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			play(context, server, "server");
		}
	}

	private static void play(ClientGameTestContext context, TestServerContext server, String where) {
		server.runCommand("time set day");
		steward(context, server, where);
		builder(context, server, where);
	}

	// Input

	private static double[] raw(ClientGameTestContext context, double guiX, double guiY) {
		return context.computeOnClient(client -> new double[] {
			guiX * client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth(),
			guiY * client.getWindow().getScreenHeight() / client.getWindow().getGuiScaledHeight()});
	}

	/** Moves the real cursor to a point on the screen (in GUI coordinates) and clicks the left button. */
	static void click(ClientGameTestContext context, int[] at) {
		if (at == null) {
			throw new AssertionError("The button to click isn't on screen (or can't be pressed)");
		}
		hover(context, at);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	/** Moves the real cursor to a point on the screen (in GUI coordinates). */
	static void hover(ClientGameTestContext context, int[] at) {
		double[] raw = raw(context, at[0] + 0.5, at[1] + 0.5);
		context.getInput().setCursorPos(raw[0], raw[1]);
		context.waitTicks(2);
	}

	/** Turns the player to look at a point and presses the use key, as a right-click would. */
	static void rightClick(ClientGameTestContext context, Vec3 target) {
		context.runOnClient(client -> {
			Vec3 d = target.subtract(client.player.getEyePosition());
			client.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
			client.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
		});
		context.waitTicks(2);
		context.getInput().pressKey(options -> options.keyUse);
	}

	private static <T> T onServer(TestServerContext server, Function<ServerPlayer, T> action) {
		return server.computeOnServer(s -> action.apply(s.getPlayerList().getPlayers().getFirst()));
	}

	private static boolean waitOnServer(TestServerContext server, Function<ServerPlayer, Boolean> condition) {
		server.waitFor(s -> condition.apply(s.getPlayerList().getPlayers().getFirst()), 60);
		return true;
	}

	private static void check(boolean ok, String where, String what) {
		if (!ok) {
			throw new AssertionError(where + ": " + what);
		}
	}

	// The Steward

	private static Villager stewardNear(ServerPlayer player) {
		return player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(24), Stewards::isSteward)
			.stream().findFirst().orElse(null);
	}

	private static Village villageOf(ServerPlayer player) {
		Villager steward = stewardNear(player);
		return steward == null ? null : VillageMembers.villageOf(player.level(), steward);
	}

	/** The Flint quest's id on the open Steward screen. */
	private static int villageOfClient(Minecraft client) {
		return stewardScreen(client).info().quests().getFirst().id();
	}

	private static StewardScreen stewardScreen(Minecraft client) {
		return client.gui.screen() instanceof StewardScreen screen ? screen : null;
	}

	private static void openSteward(ClientGameTestContext context, TestServerContext server) {
		rightClick(context, onServer(server, player -> stewardNear(player).getEyePosition()));
		context.waitForScreen(StewardScreen.class);
	}

	private static void steward(ClientGameTestContext context, TestServerContext server, String where) {
		onServer(server, player -> player.level().setBlockAndUpdate(player.blockPosition().south(4), Blocks.BELL.defaultBlockState()));
		// An ordinary unemployed Villager, with AI, takes the bell by himself.
		server.runCommand("execute at @p run summon minecraft:villager ~ ~ ~3");
		server.waitFor(s -> stewardNear(s.getPlayerList().getPlayers().getFirst()) != null, 600);
		onServer(server, player -> {
			Villager steward = stewardNear(player);
			// Keep him still so the clicks land.
			steward.setNoAi(true);
			steward.teleportTo(player.getX(), player.getY(), player.getZ() + 2.5);
			// A known quest on the board, and the items for it.
			Village village = villageOf(player);
			village.quests.clear();
			village.quests.add(new Quest(village.nextQuestId++, "flint", 32, 0, null, new HashMap<>(), new HashMap<>()));
			village.nextRefresh = Long.MAX_VALUE;
			player.getInventory().add(new ItemStack(Items.FLINT, 16));
			return null;
		});
		context.waitTicks(5);
		openSteward(context, server);
		Pixels.shoot(context, where + "-steward-opened").shows("the Steward's screen", 30_000, Pixels.exactly(0xC6C6C6));

		// Hand in, as a trade: pick the Flint quest (offer 1, after the level-up), then take the Emeralds.
		int flint = context.computeOnClient(client -> stewardScreen(client).indexOf(villageOfClient(client)));
		check(flint == 1, where, "the Flint quest should be the offer after the level-up, but it's at " + flint);
		click(context, context.computeOnClient(client -> stewardScreen(client).offerCenter(1)));
		context.takeScreenshot(where + "-steward-quest-picked");
		click(context, context.computeOnClient(client -> stewardScreen(client).outputCenter()));
		waitOnServer(server, player -> villageOf(player).quests.getFirst().progress == 16);
		check(onServer(server, player -> player.getInventory().countItem(Items.FLINT)) == 0, where, "taking the Emeralds should hand in the Flint");
		context.waitFor(client -> stewardScreen(client) != null && stewardScreen(client).info().quests().getFirst().progress() == 16, 40);
		context.takeScreenshot(where + "-steward-handed-in");

		// Reroll takes two clicks and the fee.
		onServer(server, player -> player.getInventory().add(new ItemStack(Items.EMERALD, QuestBoard.rerollFee())));
		int emeraldsBefore = onServer(server, player -> player.getInventory().countItem(Items.EMERALD));
		context.waitTicks(3);
		click(context, context.computeOnClient(client -> stewardScreen(client).rerollCenter()));
		context.waitTicks(5);
		context.takeScreenshot(where + "-steward-reroll-confirm");
		check(onServer(server, player -> villageOf(player).quests.getFirst().template.equals("flint")), where,
			"one click should only ask to confirm");
		click(context, context.computeOnClient(client -> stewardScreen(client).rerollCenter()));
		waitOnServer(server, player -> !villageOf(player).quests.getFirst().template.equals("flint"));
		check(onServer(server, player -> player.getInventory().countItem(Items.EMERALD)) == emeraldsBefore - QuestBoard.rerollFee(), where,
			"Reroll should take the fee");
		check(onServer(server, player -> villageOf(player).quests.size()) == 1, where, "a new quest should take the rerolled one's place");
		onServer(server, player -> {
			villageOf(player).quests.clear();
			return true;
		});
		context.setScreen(() -> null);

		// Start the level-up, once the Village has everything level 2 needs.
		onServer(server, player -> {
			ServerLevel level = player.level();
			Village village = villageOf(player);
			BlockPos bell = village.bellPos();
			List<ResourceKey<VillagerProfession>> jobs = List.of(VillagerProfession.FARMER, VillagerProfession.MASON,
				VillagerProfession.LIBRARIAN, VillagerProfession.FARMER, VillagerProfession.MASON);
			for (int i = 0; i < jobs.size(); i++) {
				Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
				villager.setNoAi(true);
				villager.setPos(bell.getX() + 6 + i, bell.getY(), bell.getZ() + 6);
				villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), jobs.get(i)));
				villager.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bell.offset(6 + i, 0, 8)));
				villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), bell.offset(6 + i, 0, 10)));
				level.addFreshEntity(villager);
			}
			village.questsAtLevel = 5;
			VillageData.get(level.getServer()).changed();
			return null;
		});
		context.waitTicks(5);
		openSteward(context, server);
		check(context.computeOnClient(client -> stewardScreen(client).info().ready()), where, "the Village should be ready to level up");
		click(context, context.computeOnClient(client -> stewardScreen(client).offerCenter(0)));
		context.takeScreenshot(where + "-steward-ready");
		click(context, context.computeOnClient(client -> stewardScreen(client).outputCenter()));
		waitOnServer(server, player -> villageOf(player).raidId > 0);
		context.waitTicks(3);
		context.takeScreenshot(where + "-steward-raid-started");
		context.setScreen(() -> null);
		server.runCommand("raid stop");
		server.runCommand("kill @e[type=!player,type=!villager]");
		context.waitTicks(5);

		// A Farmer in the Village: his trade screen shows how much Wheat the Village still wants today.
		onServer(server, player -> {
			Villager farmer = EntityTypes.VILLAGER.create(player.level(), EntitySpawnReason.COMMAND);
			farmer.setNoAi(true);
			farmer.setPos(player.getX() + 2.5, player.getY(), player.getZ());
			farmer.setVillagerData(farmer.getVillagerData().withProfession(player.level().registryAccess(), VillagerProfession.FARMER));
			// A job site by the bell makes him one of the Village's Villagers.
			BlockPos bell = villageOf(player).bellPos();
			farmer.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(player.level().dimension(), bell.offset(2, 0, 2)));
			player.level().addFreshEntity(farmer);
			// The Village has already bought 40 of its 64 Wheat today.
			villageOf(player).market = new com.superawesomestuff.craft.village.trade.Market.Sales(
				com.superawesomestuff.craft.village.trade.Market.today(), new HashMap<>(java.util.Map.of("minecraft:wheat", 40)));
			return null;
		});
		context.waitTicks(5);
		rightClick(context, onServer(server, player -> player.position().add(2.5, 1.6, 0)));
		context.waitForScreen(net.minecraft.client.gui.screens.inventory.MerchantScreen.class);
		context.waitTicks(5);
		check(context.computeOnClient(client -> com.superawesomestuff.craft.client.ClientMarket.rows().stream()
			.anyMatch(row -> row.item().is(Items.WHEAT) && row.sold() == 40 && row.demand() == 64)), where,
			"the Farmer's trade screen should know the Village has bought 40 of its 64 Wheat today");
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.waitTicks(20);
		// 40 of 64 sold: the bar is 63 of its 102 pixels long.
		Pixels.shoot(context, where + "-trade-demand").shows("how much Wheat the Village has bought, as a bar", 150, 415, 100, 635, 120, Pixels.exactly(0xAEEE7A));
		context.setScreen(() -> null);
	}

	// The Builder

	private static Villager builderNear(ServerPlayer player) {
		return player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(24), Builders::isBuilder)
			.stream().findFirst().orElse(null);
	}

	private static Builders.Job job(ServerPlayer player) {
		return builderNear(player).getAttached(Builders.JOB);
	}

	private static com.superawesomestuff.craft.client.BuilderMenuScreen builderScreen(Minecraft client) {
		return client.gui.screen() instanceof com.superawesomestuff.craft.client.BuilderMenuScreen screen ? screen : null;
	}

	private static com.superawesomestuff.craft.client.BenchScreen benchScreen(Minecraft client) {
		return client.gui.screen() instanceof com.superawesomestuff.craft.client.BenchScreen screen ? screen : null;
	}

	private static void openBuilder(ClientGameTestContext context, TestServerContext server) {
		rightClick(context, onServer(server, player -> builderNear(player).getEyePosition()));
		context.waitForScreen(com.superawesomestuff.craft.client.BuilderMenuScreen.class);
	}

	/** The menu index of the hotbar slot the player is holding (after the Builder's slot and the 27 inventory slots). */
	private static int heldSlot(Minecraft client) {
		return 1 + 27 + client.player.getInventory().getSelectedSlot();
	}

	/** The same at the bench, which has two slots of its own (blueprint in, drawn blueprint out). */
	private static int benchHeldSlot(Minecraft client) {
		return 2 + 27 + client.player.getInventory().getSelectedSlot();
	}

	/** Picks a stack up from one slot and puts it down in another, with the real mouse. */
	private static void move(ClientGameTestContext context, int[] from, int[] to) {
		click(context, from);
		click(context, to);
	}

	/** Puts the blueprint in the player's inventory back in their main hand. */
	private static void holdBlueprint(TestServerContext server) {
		onServer(server, player -> {
			var inventory = player.getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				if (inventory.getItem(i).is(Blueprints.BLUEPRINT) && i != inventory.getSelectedSlot()) {
					ItemStack stack = inventory.removeItemNoUpdate(i);
					inventory.setItem(inventory.getSelectedSlot(), stack);
					break;
				}
			}
			return null;
		});
	}

	private static void button(ClientGameTestContext context, int action) {
		click(context, context.computeOnClient(client -> builderScreen(client).buttonCenter(action)));
	}

	private static Blueprints.Data heldBlueprint(TestServerContext server) {
		return onServer(server, player -> Blueprints.data(player.getMainHandItem()));
	}

	private static void builder(ClientGameTestContext context, TestServerContext server, String where) {
		// Somewhere fresh, away from the Steward's bell.
		onServer(server, player -> {
			player.connection.teleport(player.getX() + 48, player.getY(), player.getZ(), 0, 0);
			return null;
		});
		context.waitTicks(20);
		onServer(server, player -> {
			ServerLevel level = player.level();
			BlockPos bench = player.blockPosition().south(3).east();
			level.setBlockAndUpdate(bench, Builders.BENCH.defaultBlockState());
			level.setBlockAndUpdate(bench.east(), Blocks.CHEST.defaultBlockState());
			Villager builder = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
			builder.setNoAi(true);
			builder.setPos(player.getX(), player.getY(), player.getZ() + 2.5);
			builder.setVillagerData(builder.getVillagerData().withProfession(level.registryAccess(), Builders.KEY));
			builder.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), bench));
			level.addFreshEntity(builder);
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Blueprints.BLUEPRINT));
			return null;
		});
		context.waitTicks(5);

		// Right-click the bench: it opens with a slot for the blueprint; put the blueprint in.
		rightClick(context, onServer(server, player -> Vec3.atCenterOf(player.blockPosition().south(3).east()).add(0, 0.5, 0)));
		context.waitForScreen(com.superawesomestuff.craft.client.BenchScreen.class);
		move(context, context.computeOnClient(client -> benchScreen(client).slotCenter(benchHeldSlot(client))), context.computeOnClient(client -> benchScreen(client).slotCenter(0)));
		waitOnServer(server, player -> player.containerMenu instanceof com.superawesomestuff.craft.village.build.BenchMenu bench && !bench.blueprint().isEmpty());

		// The biome tabs, and scrolling the list to a building.
		click(context, context.computeOnClient(client -> benchScreen(client).biomeCenter("desert")));
		click(context, context.computeOnClient(client -> benchScreen(client).biomeCenter("plains")));
		int[] tab = context.computeOnClient(client -> benchScreen(client).biomeCenter("plains"));
		double[] overList = raw(context, tab[0] + 0.5, tab[1] + 60.5);
		context.getInput().setCursorPos(overList[0], overList[1]);
		for (int i = 0; i < 40 && context.computeOnClient(client -> benchScreen(client).rowCenter(HOUSE.toString())) == null; i++) {
			context.getInput().scroll(-1);
			context.waitTick();
		}
		click(context, context.computeOnClient(client -> benchScreen(client).rowCenter(HOUSE.toString())));
		check(context.computeOnClient(client -> benchScreen(client).selected()).equals(HOUSE.toString()), where, "clicking a building should select it");
		// Its 3D preview arrives, and dragging turns it.
		context.waitFor(client -> benchScreen(client).previewReady(), 60);
		context.waitTicks(3);
		Pixels.shoot(context, where + "-builder-bench").shows("the house in 3D", 1000, 370, 110, 510, 230, WOOD);
		float yawBefore = context.computeOnClient(client -> benchScreen(client).yaw());
		int[] middle = context.computeOnClient(client -> benchScreen(client).previewCenter());
		double[] from = raw(context, middle[0] + 0.5, middle[1] + 0.5);
		context.getInput().setCursorPos(from[0], from[1]);
		context.waitTick();
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		double[] to = raw(context, middle[0] + 30.5, middle[1] + 0.5);
		context.getInput().setCursorPos(to[0], to[1]);
		context.waitTicks(2);
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		check(context.computeOnClient(client -> benchScreen(client).yaw()) != yawBefore, where, "dragging the preview should turn it");

		// Picking the house put the drawn blueprint in the output: take it, and the blank one is used up.
		waitOnServer(server, player -> player.containerMenu instanceof com.superawesomestuff.craft.village.build.BenchMenu bench
			&& HOUSE.equals(Blueprints.data(bench.getSlot(com.superawesomestuff.craft.village.build.BenchMenu.OUTPUT).getItem()).building().orElse(null)));
		move(context, context.computeOnClient(client -> benchScreen(client).slotCenter(1)), context.computeOnClient(client -> benchScreen(client).slotCenter(benchHeldSlot(client))));
		waitOnServer(server, player -> player.getInventory().hasAnyMatching(stack -> HOUSE.equals(Blueprints.data(stack).building().orElse(null))));
		check(onServer(server, player -> player.containerMenu instanceof com.superawesomestuff.craft.village.build.BenchMenu bench && bench.blueprint().isEmpty()), where,
			"taking the drawn blueprint uses up the one that went in");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(client -> client.gui.screen() == null, 40);
		holdBlueprint(server);

		// Right-click the ground, looking away from the bench: the ghost appears, door facing the player.
		BlockPos ground = onServer(server, player -> player.blockPosition().north(3).below());
		rightClick(context, Vec3.atCenterOf(ground).add(0, 0.5, 0));
		waitOnServer(server, player -> Blueprints.data(player.getMainHandItem()).origin().isPresent());
		context.waitFor(client -> BuildGhostRenderer.showing() == 1, 60);
		Blueprints.Data placed = heldBlueprint(server);
		boolean doorFacesYou = onServer(server, player -> {
			BuildingCatalogue.Building house = BuildingCatalogue.get(player.level().getServer(), HOUSE);
			Builders.Job planned = new Builders.Job(HOUSE, placed.origin().get().pos(), placed.rotation(), false, 0, java.util.Optional.empty());
			BuildingCatalogue.Step door = house.steps().stream()
				.filter(step -> step.state().getBlock() instanceof DoorBlock && !step.costs().isEmpty()).findFirst().orElseThrow();
			return house.place(door, planned.origin(), planned.rotation()).getZ() >= Builders.box(house, planned).maxZ - 2;
		});
		check(doorFacesYou, where, "the placed house's door should face the player");
		context.waitTicks(10);
		Pixels.shoot(context, where + "-builder-blueprint-placed").shows("the house's outline", 200, Pixels.exactly(0x33B3E6));
		// Something in the way shows in red.
		BlockPos inTheWay = onServer(server, player -> {
			BuildingCatalogue.Building house = BuildingCatalogue.get(player.level().getServer(), HOUSE);
			BlockPos pos = house.place(house.steps().getFirst(), placed.origin().get().pos(), placed.rotation());
			player.level().setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
			return pos;
		});
		context.waitFor(client -> BuildGhostRenderer.lookAt(inTheWay) == BuildGhostRenderer.Look.IN_THE_WAY, 40);

		// Clear the site and fill the chest by his bench.
		onServer(server, player -> {
			ServerLevel level = player.level();
			BuildingCatalogue.Building house = BuildingCatalogue.get(level.getServer(), HOUSE);
			Builders.Job planned = new Builders.Job(HOUSE, placed.origin().get().pos(), placed.rotation(), false, 0, java.util.Optional.empty());
			var box = Builders.box(house, planned);
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1))) {
				if (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).canBeReplaced()) {
					level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}
			BlockPos bench = Builders.benchOf(builderNear(player)).orElseThrow();
			Container chest = (Container) level.getBlockEntity(bench.east());
			int slot = 0;
			for (Map.Entry<Item, Integer> entry : house.materials().entrySet()) {
				int left = entry.getValue();
				while (left > 0) {
					int count = Math.min(left, new ItemStack(entry.getKey()).getMaxStackSize());
					chest.setItem(slot++, new ItemStack(entry.getKey(), count));
					left -= count;
				}
			}
			return null;
		});

		// His screen: put the blueprint in his slot, and it's his plan, with what it needs.
		openBuilder(context, server);
		move(context, context.computeOnClient(client -> builderScreen(client).slotCenter(heldSlot(client))), context.computeOnClient(client -> builderScreen(client).slotCenter(0)));
		waitOnServer(server, player -> job(player) != null && !job(player).started());
		context.waitFor(client -> builderScreen(client).status().state() == BuilderScreenSync.PLANNED && builderScreen(client).status().inTheWay() == 0, 60);
		context.waitFor(client -> builderScreen(client).previewReady(), 60);
		context.takeScreenshot(where + "-builder-planned");

		// Start, then take the blueprint back out: he carries on.
		button(context, BuilderScreenSync.Action.START);
		waitOnServer(server, player -> job(player) != null && job(player).started());
		check(onServer(server, player -> Blueprints.data(Builders.blueprintOf(builderNear(player))).origin().isEmpty()), where,
			"starting takes the placement off the blueprint in his slot");
		move(context, context.computeOnClient(client -> builderScreen(client).slotCenter(0)), context.computeOnClient(client -> builderScreen(client).slotCenter(heldSlot(client))));
		waitOnServer(server, player -> Builders.blueprintOf(builderNear(player)).isEmpty());
		check(onServer(server, player -> job(player) != null && job(player).started()), where, "taking the blueprint out doesn't stop him");
		onServer(server, player -> {
			for (int i = 0; i < 40; i++) {
				Builders.step(player.level(), builderNear(player));
			}
			return null;
		});
		context.waitFor(client -> builderScreen(client).status().state() == BuilderScreenSync.BUILDING, 40);
		context.waitTicks(10);
		context.takeScreenshot(where + "-builder-building");
		button(context, BuilderScreenSync.Action.CANCEL);
		waitOnServer(server, player -> job(player) == null);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitFor(client -> client.gui.screen() == null, 40);
		context.waitTicks(2);

		// A custom blueprint: right-click two corners, sneak-scroll to reach the planks in the air above, then lock it in.
		BlockPos[] build = onServer(server, player -> {
			ServerLevel level = player.level();
			BlockPos base = player.blockPosition().west(3).south();
			level.setBlockAndUpdate(base, Blocks.STONE_BRICKS.defaultBlockState());
			level.setBlockAndUpdate(base.north(2), Blocks.STONE_BRICKS.defaultBlockState());
			level.setBlockAndUpdate(base.north(2).above(2), Blocks.OAK_PLANKS.defaultBlockState());
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Blueprints.BLUEPRINT));
			return new BlockPos[] {base, base.north(2), base.north(2).above(2)};
		});
		rightClick(context, Vec3.atCenterOf(build[0]).add(0, 0.5, 0));
		waitOnServer(server, player -> Blueprints.data(player.getMainHandItem()).cornerA().isPresent());
		rightClick(context, Vec3.atCenterOf(build[1]).add(0, 0.5, 0));
		waitOnServer(server, player -> Blueprints.data(player.getMainHandItem()).cornerB().isPresent());
		int slotBefore = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
		context.runOnClient(client -> client.player.setXRot(-80));
		context.waitTicks(2);
		context.getInput().holdShift();
		for (int i = 0; i < 2; i++) {
			context.getInput().scroll(1);
			context.waitTicks(3);
		}
		context.getInput().releaseShift();
		waitOnServer(server, player -> Blueprints.data(player.getMainHandItem()).cornerB().map(b -> b.pos().getY() == build[2].getY()).orElse(false));
		check(context.computeOnClient(client -> client.player.getInventory().getSelectedSlot()) == slotBefore, where,
			"sneak-scrolling sizes the box instead of changing the hotbar slot");
		context.runOnClient(client -> client.player.setXRot(20));
		context.waitTicks(3);
		context.takeScreenshot(where + "-builder-custom-box");
		context.getInput().holdShift();
		rightClick(context, Vec3.atCenterOf(build[0]).add(0, 0.5, 0));
		context.getInput().releaseShift();
		waitOnServer(server, player -> Blueprints.data(player.getMainHandItem()).custom());
		check(onServer(server, player -> BuildingCatalogue.get(player.level().getServer(), Blueprints.data(player.getMainHandItem()).building().orElseThrow()).blocks()) == 3,
			where, "the custom blueprint should copy the three blocks in its box");
		onServer(server, player -> {
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return null;
		});
	}
}
