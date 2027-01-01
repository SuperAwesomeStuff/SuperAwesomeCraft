package com.superawesomestuff.craft.client.gametest;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.superawesomestuff.craft.client.StewardScreen;
import com.superawesomestuff.craft.stronghold.StrongholdItems;
import com.superawesomestuff.craft.village.StewardScreenSync;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Small sets built with commands, one for each wiki page that has nothing else to show. The tests called Wiki run it, each in a game of its own. */
final class WikiScenes {
	/** The flat world's lowest free block. */
	private static final int GROUND = -60;
	private static final int NETHER_FLOOR = 60;
	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	/** Where the current set stands, and its dimension. */
	private String dimension = "minecraft:overworld";
	private int x, y = GROUND;

	private WikiScenes(ClientGameTestContext context, TestSingleplayerContext game) {
		this.context = context;
		this.game = game;
	}

	static void play(ClientGameTestContext context, Consumer<WikiScenes> sets) {
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> client.options.guiScale().set(3));
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getConnection().waitForChunksRender();
			WikiScenes scenes = new WikiScenes(context, game);
			scenes.run("gamemode spectator @a", "gamerule spawn_mobs false", "gamerule spawn_monsters false", "gamerule advance_time false",
				"gamerule show_advancement_messages false", "time set noon", "weather clear");
			sets.accept(scenes);
		}
		WikiScreenshotsClientTest.restore(context);
	}

	void overworld() {
		this.beacon();
		this.mounts();
		this.carts();
		this.portals();
		this.heads();
		this.excavating();
		this.eyeOfNether();
		this.village();
	}

	private void beacon() {
		this.set(1000);
		this.at("fill ~-4 ~ ~-4 ~4 ~ ~4 iron_block", "fill ~-3 ~1 ~-3 ~3 ~1 ~3 gold_block", "fill ~-2 ~2 ~-2 ~2 ~2 ~2 emerald_block",
			"fill ~-1 ~3 ~-1 ~1 ~3 ~1 diamond_block", "setblock ~ ~4 ~ beacon");
		this.shoot("beacon", 9, 6, -11, 0, 4, 0, 120);
	}

	private void mounts() {
		this.set(1100);
		this.at("fill ~-7 ~ ~5 ~7 ~4 ~7 oak_leaves[persistent=true]",
			"summon horse ~3 ~ ~ {NoAI:1b,Rotation:[160f,0f],Variant:0,Tame:1b,equipment:{saddle:{id:\"minecraft:saddle\"}}}",
			"summon horse ~1 ~ ~1.5 {NoAI:1b,Rotation:[190f,0f],Variant:3,Tame:1b,equipment:{saddle:{id:\"minecraft:saddle\"}}}",
			"summon donkey ~-1 ~ ~ {NoAI:1b,Rotation:[175f,0f],Tame:1b,equipment:{saddle:{id:\"minecraft:saddle\"}}}",
			"summon mule ~-3 ~ ~1.2 {NoAI:1b,Rotation:[200f,0f],Tame:1b,equipment:{saddle:{id:\"minecraft:saddle\"}}}");
		this.shoot("horses", 0, 2.2, -5.5, 0, 1, 1, 20);
	}

	private void carts() {
		this.set(1200);
		for (int row : new int[] {0, 3}) {
			this.at("fill ~-8 ~ ~" + row + " ~8 ~ ~" + row + " gravel", "fill ~-8 ~1 ~" + row + " ~8 ~1 ~" + row + " powered_rail[shape=east_west,powered=false]");
		}
		List<String> kinds = List.of("minecart", "chest_minecart", "hopper_minecart", "furnace_minecart", "tnt_minecart");
		for (int i = 0; i < kinds.size(); i++) {
			int across = 4 - 2 * i;
			this.at("summon superawesomecraft:classic_" + kinds.get(i) + " ~" + across + " ~1.1 ~", "summon minecraft:" + kinds.get(i) + " ~" + across + " ~1.1 ~3");
		}
		this.shoot("classic-minecarts", 0, 4.2, -5.5, 0, 1, 1.4, 10);

		// A line that climbs, with redstone under it as players build them.
		this.set(1300);
		for (int i = -8; i <= 8; i++) {
			int up = Math.clamp(i, 0, 4);
			this.at("fill ~" + i + " ~ ~ ~" + i + " ~" + up + " ~ stone_bricks");
			boolean climbs = i > 0 && i <= 4;
			this.at("setblock ~" + i + " ~" + (up + (climbs ? 0 : 1)) + " ~ powered_rail[shape=" + (climbs ? "ascending_east" : "east_west") + ",powered=true] strict");
		}
		for (int i = 0; i < 3; i++) {
			this.at("setblock ~" + (-6 + 2 * i) + " ~ ~-1 lever[face=wall,facing=north,powered=true]");
		}
		this.at("summon minecart ~-3 ~1.1 ~ {Motion:[0d,0d,0d]}");
		this.shoot("powered-rails", 1, 4, -8.5, 0, 2, 0, 2);
	}

	private void portals() {
		this.set(1400);
		this.portal(4, "obsidian", "nether_portal");
		this.portal(-4, "crying_obsidian", "superawesomecraft:crying_obsidian_portal");
		this.at("fill ~-7 ~-1 ~-3 ~7 ~-1 ~3 blackstone");
		this.shoot("nether-portals", 0, 2.6, -9, 0, 2.3, 0, 20);

		this.set(1500);
		this.at("fill ~-6 ~-1 ~-4 ~6 ~-1 ~6 stone_bricks");
		this.portal(0, "obsidian", "nether_portal");
		for (String at : List.of("~3 ~ ~-1", "~2 ~ ~-2", "~-3 ~ ~-1", "~-2 ~ ~-2", "~4 ~ ~", "~-4 ~ ~")) {
			this.at("setblock " + at + " soul_fire strict");
		}
		this.shoot("soul-fire", 1.5, 2, -7, 0, 1.8, 0, 2);
	}

	private void portal(int across, String frame, String inside) {
		this.at("fill ~%d ~ ~ ~%d ~4 ~ %s".formatted(across - 1, across + 2, frame), "fill ~%d ~1 ~ ~%d ~3 ~ air".formatted(across, across + 1),
			"fill ~%d ~1 ~ ~%d ~3 ~ %s[axis=x] strict".formatted(across, across + 1, inside));
	}

	private void heads() {
		this.set(1600);
		List<String> names = List.of("allay", "blaze", "ghast", "axolotl", "enderman", "warden", "fox", "cow", "bee", "drowned", "shulker", "villager");
		this.at("fill ~-6 ~ ~1 ~6 ~ ~1 smooth_stone", "fill ~-6 ~ ~2 ~6 ~1 ~2 smooth_stone");
		for (int i = 0; i < names.size(); i++) {
			int row = i / 6;
			this.at("setblock ~%d ~%d ~%d player_head[rotation=0]{profile:{properties:[{name:\"textures\",value:\"%s\"}]}}"
				.formatted(5 - 2 * (i % 6) - (row == 0 ? 0 : 1), 1 + row, 1 + row, texture(names.get(i))));
		}
		this.shoot("mob-heads", 0, 2.4, -3.6, 0, 1.4, 1.5, 100);
	}

	/** The skin of the first head in a mob's table. */
	private static String texture(String mob) {
		var stream = WikiScenes.class.getResourceAsStream("/data/more_mob_heads/loot_table/entities/" + mob + ".json");
		String json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).toString();
		String mark = "\"name\":\"textures\",\"value\":\"";
		int from = json.indexOf(mark) + mark.length();
		return json.substring(from, json.indexOf('"', from));
	}

	/** A single block mined out of a wall, and one mined with Excavating. */
	private void excavating() {
		this.set(1700);
		this.at("fill ~-7 ~ ~ ~7 ~6 ~4 stone", "setblock ~-4 ~2 ~ air");
		this.game.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			player.connection.teleport(this.x + 0.5, this.y, -2.5, 0, 0);
		});
		this.run("item replace entity @p weapon.mainhand with netherite_pickaxe[enchantments={\"superawesomecraft:excavating\":1}]");
		this.context.waitTicks(10);
		this.game.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.gameMode.destroyBlock(new BlockPos(this.x + 2, this.y + 2, 0));
		});
		this.run("gamemode spectator @a", "clear @a", "kill @e[type=item]");
		this.shoot("excavating", 0, 2.5, -7, 0, 2.4, 0, 5);
	}

	private void eyeOfNether() {
		this.set(1800);
		this.at("place feature minecraft:oak ~-6 ~ ~14", "place feature minecraft:oak ~8 ~ ~18");
		this.look(0, 1.6, 0, 0, 2.6, 5);
		this.context.waitTicks(10);
		this.game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			EyeOfEnder eye = new EyeOfEnder(level, this.x + 0.5, this.y + 1.6, 2.5);
			eye.setItem(new ItemStack(StrongholdItems.EYE_OF_NETHER));
			eye.signalTo(new Vec3(this.x + 40, this.y, 400));
			level.addFreshEntity(eye);
		});
		this.context.waitTicks(4);
		WikiScreenshotsClientTest.shot(this.context, "eye-of-nether");
	}

	private void village() {
		this.set(3000);
		this.at("forceload add ~-100 ~-100 ~100 ~100");
		this.context.waitTicks(100);
		this.at("place structure minecraft:village_plains ~ ~ ~");
		this.shoot("village", 34, 30, -40, 0, 0, 0, 60);
		this.run("time set 12600");
		this.shoot("village-sunset", 42, 7, 8, 0, 6, 0, 30);
		this.run("time set noon");
	}

	void nether() {
		this.dimension = "minecraft:the_nether";
		this.y = NETHER_FLOOR;
		this.cave(600, "crimson_nylium");
		this.at("fill ~-2 ~-1 ~-2 ~2 ~-1 ~2 farmland[moisture=7]", "setblock ~ ~-1 ~ blue_ice", "setblock ~-4 ~ ~ shroomlight", "setblock ~4 ~ ~ shroomlight",
			"setblock ~ ~3 ~5 shroomlight", "place feature minecraft:crimson_fungus ~7 ~ ~8", "place feature minecraft:crimson_fungus ~-7 ~ ~7");
		this.context.waitTicks(20);   // Wheat pops off until the light has reached it.
		this.at("fill ~-2 ~ ~-2 ~2 ~ ~2 wheat[age=7]", "setblock ~ ~ ~ air", "kill @e[type=item]");
		this.shoot("blue-ice-field", 0, 4.6, -5.5, 0, 0, 0.3, 40);

		this.cave(700, "netherrack");
		List<String> mobs = List.of("blaze", "piglin", "piglin_brute", "hoglin", "zombified_piglin", "wither_skeleton", "magma_cube");
		for (int i = 0; i < mobs.size(); i++) {
			String gear = switch (mobs.get(i)) {
				case "piglin", "zombified_piglin" -> ",equipment:{mainhand:{id:\"minecraft:golden_sword\"}}";
				case "piglin_brute" -> ",equipment:{mainhand:{id:\"minecraft:golden_axe\"}}";
				case "wither_skeleton" -> ",equipment:{mainhand:{id:\"minecraft:stone_sword\"}}";
				case "magma_cube" -> ",Size:1";
				default -> "";
			};
			this.at("summon %s ~%s ~ ~%s {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]%s}".formatted(mobs.get(i), 5.4 - i * 1.8, i % 2 * 0.8, gear));
		}
		this.at("summon ghast ~ ~5 ~11 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
		this.shoot("nether-mobs", 0, 2, -7.5, 0, 1.6, 0, 20);

		// What one buried block of TNT clears in netherrack and in stone, cut in half to show it.
		this.cave(800, "netherrack");
		this.at("fill ~-12 ~ ~-6 ~-1 ~8 ~6 stone", "fill ~ ~ ~-6 ~12 ~8 ~6 netherrack");
		for (int across : new int[] {-6, 6}) {
			this.at("setblock ~" + across + " ~4 ~ air", "summon tnt ~" + across + " ~4 ~ {fuse:1}");
		}
		this.context.waitTicks(40);
		this.at("fill ~-12 ~ ~-6 ~12 ~8 ~-1 air", "fill ~-12 ~-1 ~-12 ~12 ~-1 ~-8 glowstone", "kill @e[type=item]");
		this.shoot("netherrack-crater", 0, 4.5, -11.5, 0, 4.2, 0, 80);
	}

	/** A cave to build in, wherever the Nether has rock or lava. */
	private void cave(int x, String floor) {
		this.set(x);
		this.run("effect give @a night_vision infinite 0 true");
		this.at("fill ~-16 ~-1 ~-12 ~16 ~-1 ~20 " + floor, "fill ~-16 ~ ~-12 ~16 ~12 ~20 air", "fill ~-16 ~13 ~-12 ~16 ~13 ~20 netherrack",
			"fill ~-17 ~-1 ~-13 ~17 ~13 ~-13 netherrack", "fill ~-17 ~-1 ~21 ~17 ~13 ~21 netherrack",
			"fill ~-17 ~-1 ~-13 ~-17 ~13 ~21 netherrack", "fill ~17 ~-1 ~-13 ~17 ~13 ~21 netherrack");
		this.context.waitTicks(20);
	}

	void locatorBar() {
		this.set(1900);
		this.run("clear @a");
		this.run("gamemode survival @a", "tp @p 1900 -60 0 0 0");
		this.game.getServer().runOnServer(s -> {
			for (int i = 0; i < 3; i++) {
				String name = "Friend" + (i + 1);
				var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.nameUUIDFromBytes(("wiki" + i * 5).getBytes(StandardCharsets.UTF_8)), name), false);
				ServerPlayer other = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
				Connection connection = new Connection(PacketFlow.SERVERBOUND);
				new EmbeddedChannel(connection);
				s.getPlayerList().placeNewPlayer(connection, other, cookie);
				other.teleportTo(1900 + 22 * (1 - i), GROUND, 60);
				other.baseTick();
				s.overworld().getWaypointManager().updateWaypoint(other);
			}
		});
		this.context.waitTicks(20);
		this.context.runOnClient(client -> {
			client.gui.toastManager().clear();
			client.gui.hud.getChat().clearMessages(true);
			if (client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
		this.context.waitTicks(3);
		this.context.takeScreenshot("wiki-locator-bar");
	}

	void screens() {
		this.set(2000);
		this.run("gamemode survival @a", "tp @a[limit=1,sort=arbitrary,name=!Friend1,name=!Friend2,name=!Friend3] 2000 -60 0 0 10");
		this.at("summon wandering_trader ~ ~ ~2 {NoAI:1b,Rotation:[180f,0f]}");
		this.context.waitTicks(10);
		VillageInputClientTest.rightClick(this.context, new Vec3(this.x + 0.5, this.y + 1.4, 2.5));
		this.context.waitForScreen(MerchantScreen.class);
		WikiScreenshotsClientTest.shot(this.context, "wandering-trader");
		this.close();

		this.at("setblock ~2 ~ ~2 stonecutter");
		this.open(2, 2);
		this.fill(new ItemStack(Items.OAK_LOG, 16));
		WikiScreenshotsClientTest.shot(this.context, "stonecutter");
		this.close();

		this.at("setblock ~-2 ~ ~2 brewing_stand{Items:[{Slot:0b,id:\"minecraft:potion\",components:{\"minecraft:potion_contents\":\"minecraft:awkward\"}},"
			+ "{Slot:1b,id:\"minecraft:potion\",components:{\"minecraft:potion_contents\":\"minecraft:awkward\"}},"
			+ "{Slot:2b,id:\"minecraft:potion\",components:{\"minecraft:potion_contents\":\"minecraft:awkward\"}},{Slot:4b,id:\"minecraft:blaze_powder\",count:8}],Fuel:20b}");
		String[] potions = {"swiftness", "fire_resistance", "healing", "strength", "night_vision", "water"};
		this.game.getServer().runOnServer(s -> this.player(s.getPlayerList().getPlayers()).getInventory().clearContent());
		for (int i = 0; i < potions.length; i++) {
			this.run("item replace entity @a[name=!Friend1,name=!Friend2,name=!Friend3] hotbar." + i + " with potion[potion_contents=\"minecraft:" + potions[i] + "\"] 16");
		}
		this.run("item replace entity @a[name=!Friend1,name=!Friend2,name=!Friend3] hotbar.6 with splash_potion[potion_contents=\"minecraft:poison\"] 16");
		this.open(-2, 2);
		WikiScreenshotsClientTest.shot(this.context, "potion-stacks");
		this.close();

		// A broken pickaxe being repaired, with its tooltip.
		this.game.getServer().runOnServer(s -> this.player(s.getPlayerList().getPlayers()).getInventory().clearContent());
		this.at("setblock ~3 ~ ~1 crafting_table");
		this.open(3, 1);
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.setDamageValue(pickaxe.getMaxDamage());
		this.fill(null, pickaxe, new ItemStack(Items.DIAMOND), new ItemStack(Items.DIAMOND), new ItemStack(Items.DIAMOND));
		this.game.getServer().runOnServer(s -> this.player(s.getPlayerList().getPlayers()).getInventory().setItem(9, pickaxe.copy()));
		int[] slot = this.context.computeOnClient(client -> {
			var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.gui.screen();
			var at = screen.getMenu().getSlot(10);
			return new int[] {(screen.width - 176) / 2 + at.x + 8, (screen.height - 166) / 2 + at.y + 8};
		});
		VillageInputClientTest.hover(this.context, slot);
		WikiScreenshotsClientTest.shot(this.context, "broken-pickaxe");
		this.close();

		// Where a player's standing comes from.
		StewardScreenSync.Payload village = new StewardScreenSync.Payload(42, "Hazelmere", 2, 12, 11, 15, 0, 10, 15, 0, "", 2, List.of(), 3, 1500,
			true, false, 74, 20, 4, 2, 2, 2, 6, 5, 20, 150, 30);
		this.context.setScreen(() -> new StewardScreen(village));
		this.context.waitTicks(3);
		int[] title = this.context.computeOnClient(client -> client.gui.screen().children().stream()
			.filter(child -> child instanceof AbstractWidget widget && widget.getMessage().getString().contains("Hazelmere"))
			.map(child -> (AbstractWidget) child).map(widget -> new int[] {widget.getX() + widget.getWidth() / 2, widget.getY() + 4}).findFirst().orElseThrow());
		VillageInputClientTest.hover(this.context, title);
		WikiScreenshotsClientTest.shot(this.context, "standing");
		this.context.setScreen(() -> null);
	}

	private ServerPlayer player(List<ServerPlayer> players) {
		return players.stream().filter(player -> !player.getGameProfile().name().startsWith("Friend")).findFirst().orElseThrow();
	}

	private void open(int across, int ahead) {
		this.context.waitTicks(3);
		this.game.getServer().runOnServer(s -> {
			ServerPlayer player = this.player(s.getPlayerList().getPlayers());
			BlockPos pos = new BlockPos(this.x + across, this.y, ahead);
			player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
		});
		this.context.waitFor(client -> client.gui.screen() != null);
	}

	/** Puts items in the open screen's first slots. Null leaves one alone. */
	private void fill(ItemStack... stacks) {
		this.game.getServer().runOnServer(s -> {
			var menu = this.player(s.getPlayerList().getPlayers()).containerMenu;
			for (int i = 0; i < stacks.length; i++) {
				if (stacks[i] != null) {
					menu.getSlot(i).set(stacks[i]);
				}
			}
			menu.broadcastChanges();
		});
		this.context.waitTicks(5);
	}

	private void close() {
		this.game.getServer().runOnServer(s -> this.player(s.getPlayerList().getPlayers()).closeContainer());
		this.context.waitFor(client -> client.gui.screen() == null);
	}

	/** Goes to an empty place for the next set. Commands only work once its chunks are there. */
	private void set(int x) {
		this.x = x;
		this.run("execute in " + this.dimension + " run tp @a " + x + " " + (this.y + 4) + " -8");
		this.context.waitTicks(40);
		this.game.getConnection().waitForChunksRender();
	}

	private void run(String... commands) {
		for (String command : commands) {
			this.game.getServer().runCommand(command);
		}
	}

	/** Runs commands with ~ ~ ~ in the middle of the set. */
	private void at(String... commands) {
		for (String command : commands) {
			this.run("execute in " + this.dimension + " positioned " + this.x + " " + this.y + " 0 run " + command);
		}
	}

	private void look(double fromX, double fromY, double fromZ, double atX, double atY, double atZ) {
		Vec3 eye = new Vec3(this.x + 0.5 + fromX, this.y + fromY, 0.5 + fromZ);
		Vec3 way = new Vec3(this.x + 0.5 + atX, this.y + atY, 0.5 + atZ).subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
		this.game.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
		});
	}

	private void shoot(String name, double fromX, double fromY, double fromZ, double atX, double atY, double atZ, int wait) {
		this.look(fromX, fromY, fromZ, atX, atY, atZ);
		this.context.waitTicks(Math.max(wait, 5));
		this.game.getConnection().waitForChunksRender();
		WikiScreenshotsClientTest.shot(this.context, name);
	}
}
