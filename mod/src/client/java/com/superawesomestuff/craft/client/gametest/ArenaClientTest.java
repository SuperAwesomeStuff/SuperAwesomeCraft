package com.superawesomestuff.craft.client.gametest;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.gametest.ArenaGallery;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.stronghold.ArenaPortal;
import com.superawesomestuff.craft.stronghold.Arenas;
import com.superawesomestuff.craft.stronghold.EyeOfNetherItem;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.NetherStronghold;
import com.superawesomestuff.craft.stronghold.StrongholdItems;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * The arena in the Nether of an ordinary generated world. Checks that it's there and whole, and takes pictures of it: the outside from
 * several places, every room, how its edges fit three kinds of land, and the blocks and items that come with it.
 */
public class ArenaClientTest implements FabricClientGameTest {
	/** Where to stand and what to look at, counted from the middle of the floor. */
	private record View(String name, BlockPos from, BlockPos at) {
		View(String name, int x, int y, int z, int atX, int atY, int atZ) {
			this(name, new BlockPos(x, y, z), new BlockPos(atX, atY, atZ));
		}
	}

	/** The necromancer's hood and his burning eye. */
	private static final Pixels.Colour HOOD = (r, g, b) -> b > 70 && b > g * 1.25 && b > r * 1.1 && r > g, EYE = (r, g, b) -> g > 150 && b > 150 && r < 110;

	private static final List<View> INSIDE = List.of(new View("arrival", 0, 9, 4, 0, 3, 30), new View("yard", 19, 4, 17, -4, 6, -6),
		new View("side", -16, 3, 5, -12, 5, -29), new View("portal", 5, 10, 9, 0, 13, 0), new View("front", 0, 14, 15, 0, 13, 0), new View("landing", 8, 9, 20, 2, 7, 11), new View("drum", 7, 2, 4, -4, -1, -3), new View("watch", 27, 12, -12, 0, 9, 0),
		new View("stairs-south", 9, 6, 32, 0, 0, 21), new View("stairs-north", -9, 6, -32, 0, 0, -21), new View("tower", 27, 1, -12, 31, 4, -10), new View("stair", -9, 2, -23, 2, -7, -28), new View("crypt", -5, -7, -7, 6, -9, 6),
		new View("gallery", 14, -8, 0, 11, -8, 9), new View("forge", 18, -6, -4, 27, -8, 2), new View("breach", 13, -7, 13, 26, -7, 25),
		new View("south", 0, -7, 18, -4, -8, 28), new View("garden", -13, -8, 13, -20, -9, 17), new View("pens", -16, -8, 1, -24, -8, -1),
		new View("maps", -13, -6, -13, -19, -9, -17), new View("north", 0, -7, -18, 5, -8, -28), new View("vault", 13, -8, -13, 19, -9, -17));

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed("3")).create()) {
			for (String command : List.of("gamemode spectator @a", "gamerule spawn_monsters false")) {
				game.getServer().runCommand(command);
			}
			context.runOnClient(client -> client.options.gamma().set(1.0));
			game.getServer().computeOnServer(server -> {
				isGenerated(server);
				return true;
			});
			finds(context, game);
			for (int place = 0; place < ArenaGallery.PLACES; place++) {
				int at = place;
				game.getServer().computeOnServer(server -> {
					ArenaGallery.build(server.getLevel(Level.NETHER), at);
					return true;
				});
				// Far away it's all fog without this. The rooms are pictured as dark as they are.
				game.getServer().runCommand("effect give @a minecraft:night_vision infinite 0 true");
				shoot(context, game, place, new View("above", 32, 26, 32, 0, -6, 0));
				shoot(context, game, place, new View("lake", -44, -8, 20, 0, 4, 0));
				shoot(context, game, place, new View("edge", 0, 16, 50, 6, -8, 90));
				shoot(context, game, place, new View("edge2", -45, 16, -14, -88, -8, -28));
				shoot(context, game, place, new View("shore", 10, 2, 78, 0, 2, 0));
				if (place == 0) {
					game.getServer().runCommand("effect clear @a");
					INSIDE.forEach(view -> shoot(context, game, 0, view));
				}
			}
			prizes(context, game);
		}
	}

	/** The world put it at 0, 0 itself, with nothing cut off and nothing of the Nether's grown into it, and an Eye of Nether finds a fort. */
	private static void isGenerated(MinecraftServer server) {
		ServerLevel nether = server.getLevel(Level.NETHER);
		BlockPos middle = ArenaPortal.ARENA;
		ChunkPos.rangeClosed(ChunkPos.containing(middle), 8).forEach(chunk -> nether.getChunk(chunk.x(), chunk.z()));
		long seed = Arenas.get(nether).at(Vec3.atCenterOf(middle)).orElseThrow(() -> new AssertionError("The Nether has no arena")).seed();
		List<String> differ = BlockPos.betweenClosedStream(middle.offset(-116, -36, -116), middle.offset(116, 62, 116)).filter(pos -> {
			// At its shore, the Nether's own gravel and mushrooms may reach in.
			Block old = Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ()) < 80 ? Island.blockAt(seed, pos.subtract(middle)) : null;
			return old != null && !nether.getBlockState(pos).is(old);
		}).map(pos -> pos.subtract(middle) + " is " + nether.getBlockState(pos) + ", not " + Island.blockAt(seed, pos.subtract(middle))).toList();
		if (!differ.isEmpty()) {
			throw new AssertionError(differ.size() + " blocks of the arena differ: " + differ.stream().limit(12).toList());
		}
		BlockPos fort = server.overworld().findNearestMapStructure(EyeOfNetherItem.LOCATED, BlockPos.ZERO, 100, false);
		if (fort == null || Math.hypot(fort.getX(), fort.getZ()) > 600) {
			throw new AssertionError("The Eye of Nether should lead to the fort near 0, 0, not " + fort);
		}
	}

	/** The playtest log says so once when someone gets to a fort, and that they had used an Eye. */
	private static void finds(ClientGameTestContext context, TestSingleplayerContext game) {
		List<JsonObject> found = new CopyOnWriteArrayList<>();
		Consumer<JsonObject> listener = event -> {
			if (event.get("type").getAsString().equals("stronghold_found")) {
				found.add(event);
			}
		};
		PlaytestLog.addListener(listener);
		game.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos fort = level.findNearestMapStructure(EyeOfNetherItem.LOCATED, BlockPos.ZERO, 100, false);
			ChunkPos chunk = ChunkPos.containing(fort);
			BlockPos room = level.getChunk(chunk.x(), chunk.z()).getAllStarts().values().stream().filter(start -> start.getStructure() instanceof NetherStronghold).findFirst().orElseThrow()
				.getPieces().getFirst().getBoundingBox().getCenter();
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.awardStat(Stats.ITEM_USED.get(StrongholdItems.EYE_OF_NETHER));
			player.teleportTo(level, room.getX(), room.getY(), room.getZ(), Set.of(), 0, 0, true);
			player.setGameMode(GameType.SURVIVAL);
			return true;
		});
		context.waitTicks(60);
		PlaytestLog.removeListener(listener);
		game.getServer().runCommand("gamemode spectator @a");
		if (found.size() != 1 || !found.getFirst().get("used_eye").getAsBoolean()) {
			throw new AssertionError("Finding a fort after using an Eye should be logged once, not " + found);
		}
	}

	/** The portal once it's lit, the necromancer's head on the floor, on a wall and on a player, and the items. */
	private static void prizes(ClientGameTestContext context, TestSingleplayerContext game) {
		BlockPos middle = ArenaGallery.middle(0);
		game.getServer().computeOnServer(server -> {
			// As it is after a win.
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-2, 9, 0), middle.offset(2, 16, 0))) {
				server.getLevel(Level.NETHER).setBlock(pos, StrongholdItems.PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
			return true;
		});
		look(game, middle, new BlockPos(0, 9, 13), new BlockPos(0, 13, 0));
		context.waitTicks(20);
		game.getConnection().waitForChunksRender();
		Pixels.shoot(context, "arena-lit").shows("the lit portal", 20000, (r, g, b) -> b > 90 && b > g * 1.6 && r > g);

		game.getServer().runCommand("effect give @a minecraft:night_vision infinite 0 true");
		String set = "execute in minecraft:overworld run setblock %d %d %d ";
		// Up in the Overworld's sky, where nothing is in the way.
		BlockPos stand = new BlockPos(0, 200, 0);
		game.getServer().runCommand("execute in minecraft:overworld run tp @a 0.5 201 4.5 180 5");
		context.waitTicks(40);
		game.getServer().runCommand("execute in minecraft:overworld run fill %d %d %d %d %d %d minecraft:polished_blackstone".formatted(-5, stand.getY() - 1, -3, 5, stand.getY() - 1, 6));
		game.getServer().runCommand("execute in minecraft:overworld run fill %d %d %d %d %d %d minecraft:polished_blackstone".formatted(-5, stand.getY(), -3, 5, stand.getY() + 4, -3));
		String[] facings = {"south", "east", "north", "west"};
		for (int i = 0; i < facings.length; i++) {
			game.getServer().runCommand((set + "superawesomecraft:necromancer_head[facing=%s,hanging=false]").formatted(-3 + i * 2, stand.getY(), 0, facings[i]));
		}
		game.getServer().runCommand((set + "superawesomecraft:necromancer_head[facing=south,hanging=true]").formatted(-1, stand.getY() + 2, -2));
		game.getServer().runCommand((set + "minecraft:piglin_wall_head[facing=south]").formatted(1, stand.getY() + 2, -2));
		context.waitTicks(20);
		game.getConnection().waitForChunksRender();
		Pixels.shoot(context, "head-blocks").shows("his hoods", 4000, HOOD);

		game.getServer().runCommand("execute in minecraft:overworld run tp @a 0.5 200 2.5 0 0");
		for (String command : List.of("gamemode creative @a", "clear @a", "item replace entity @p armor.head with superawesomecraft:necromancer_head",
			"give @p superawesomecraft:soul_flint_and_steel", "give @p superawesomecraft:eye_of_nether 3", "give @p superawesomecraft:necromancer_head",
			"give @p minecraft:flint_and_steel", "give @p minecraft:ender_eye 3", "give @p minecraft:piglin_head")) {
			game.getServer().runCommand(command);
		}
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(20);
		Pixels.shoot(context, "head-worn").shows("his hood on a player", 300, HOOD).shows("his glowing eye, on the front", 20, EYE);
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(5);
		context.takeScreenshot("head-worn-back");
		context.runOnClient(client -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			client.gui.hud.toggle();
		});
		context.waitTicks(10);
		context.takeScreenshot("prizes-in-hand");
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.takeScreenshot("prizes-inventory");
		context.setScreen(() -> null);
	}

	/** Moves only the player who's watching. Anyone else would stand in the camera, and their skin would be in the picture. */
	static void look(TestSingleplayerContext game, BlockPos middle, BlockPos fromMiddle, BlockPos atMiddle) {
		BlockPos from = middle.offset(fromMiddle), at = middle.offset(atMiddle);
		String viewer = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getScoreboardName());
		game.getServer().runCommand("execute in minecraft:the_nether run tp %s %d.5 %d %d.5 facing %d.5 %d.5 %d.5".formatted(
			viewer, from.getX(), from.getY(), from.getZ(), at.getX(), at.getY(), at.getZ()));
	}

	private static void shoot(ClientGameTestContext context, TestSingleplayerContext game, int place, View view) {
		look(game, ArenaGallery.middle(place), view.from, view.at);
		context.waitTicks(15);
		game.getConnection().waitForChunksRender();
		context.runOnClient(client -> {
			client.gui.toastManager().clear();
			if (!client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
		context.takeScreenshot("arena-" + place + "-" + view.name);
	}
}
