package com.superawesomestuff.craft.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.superawesomestuff.craft.beacon.BeaconConfig;
import com.superawesomestuff.craft.elytra.ArmoredElytra;
import com.superawesomestuff.craft.enchanting.SlotEnchantingMenu;
import com.superawesomestuff.craft.grave.GraveConfig;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.tweaks.Tweaks;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/** Run with {@code ./gradlew runGametest}. Covers the playtest log (docs/season-1/enchanting/README.md#playtest-measures). */
public class PlaytestLogTests {
	/** Every event written for {@code player}, or with no player if null, while {@code body} runs. */
	private static List<JsonObject> recording(@Nullable Player player, Runnable body) {
		List<JsonObject> events = new CopyOnWriteArrayList<>();
		String id = player == null ? null : player.getUUID().toString();
		Consumer<JsonObject> listener = line -> {
			if (Objects.equals(id, line.has("player") ? line.get("player").getAsString() : null)) {
				events.add(line);
			}
		};
		PlaytestLog.addListener(listener);
		try {
			body.run();
		} finally {
			PlaytestLog.removeListener(listener);
		}
		return events;
	}

	@GameTest
	public void enchantingRecordsWhatWasAddedAndWhatItCost(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SlotEnchantingMenu menu = new SlotEnchantingMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
		menu.setShelves(15, 0);
		menu.getSlot(SlotEnchantingMenu.ITEM_SLOT).set(new ItemStack(Items.IRON_PICKAXE));
		menu.getSlot(SlotEnchantingMenu.FIRST_MATERIAL_SLOT).set(new ItemStack(Items.REDSTONE, 64));
		var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		int efficiency = registry.getId(registry.getOrThrow(Enchantments.EFFICIENCY).value());

		List<JsonObject> events = recording(player, () -> {
			helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_ADD, efficiency)), "add Efficiency");
			helper.assertTrue(menu.clickMenuButton(player, SlotEnchantingMenu.button(SlotEnchantingMenu.ACTION_REMOVE, efficiency)), "remove it");
		});

		helper.assertValueEqual(events.size(), 2, "events");
		JsonObject added = events.get(0);
		helper.assertValueEqual(added.get("type").getAsString(), "enchant", "first event");
		helper.assertValueEqual(added.get("enchantment").getAsString(), "minecraft:efficiency", "enchantment");
		helper.assertValueEqual(added.get("to").getAsInt(), 1, "new level");
		helper.assertValueEqual(added.get("via").getAsString(), "materials", "paid with");
		helper.assertTrue(added.getAsJsonArray("cost").size() > 0, "the cost is recorded");
		helper.assertValueEqual(added.getAsJsonObject("item").get("id").getAsString(), "minecraft:iron_pickaxe", "item");
		helper.assertValueEqual(events.get(1).get("type").getAsString(), "unenchant", "second event");
		helper.succeed();
	}

	@GameTest
	public void gearHittingZeroIsRecordedOnce(GameTestHelper helper) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
		List<JsonObject> events = recording(player, () -> {
			pick.hurtAndBreak(10_000, helper.getLevel(), player, broken -> helper.fail("The pickaxe broke"));
			pick.hurtAndBreak(1, helper.getLevel(), player, broken -> helper.fail("The pickaxe broke"));
		});
		helper.assertValueEqual(events.size(), 1, "events");
		helper.assertValueEqual(events.get(0).get("type").getAsString(), "gear_broken", "event");
		helper.succeed();
	}

	@GameTest
	public void itemsRecordEnchantmentsSlotsAndDamage(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
		sword.setDamageValue(10);
		JsonObject item = PlaytestLog.item(sword);
		helper.assertValueEqual(item.getAsJsonObject("ench").get("minecraft:sharpness").getAsInt(), 3, "sharpness");
		helper.assertValueEqual(item.get("damage").getAsInt(), 10, "damage");
		helper.assertValueEqual(item.get("slots").getAsInt(), 3, "diamond slots");
		helper.assertValueEqual(item.get("slots_used").getAsInt(), 1, "slots used");
		helper.assertFalse(item.has("maxed"), "a sword with free slots isn't maxed");

		ItemStack pick = new ItemStack(Items.WOODEN_PICKAXE);
		pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		helper.assertTrue(PlaytestLog.item(pick).has("maxed"), "a one-slot pick with Silk Touch is maxed");

		ItemStack wings = ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.DIAMOND_CHESTPLATE));
		helper.assertValueEqual(PlaytestLog.item(wings).get("chestplate").getAsString(), "minecraft:diamond_chestplate", "the chestplate inside an Elytra");
		helper.succeed();
	}

	@GameTest
	public void buyingFromAVillagerRecordsWhatAndThePrice(GameTestHelper helper) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		var villager = net.minecraft.world.entity.EntityTypes.VILLAGER.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		var offer = new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 3),
			new ItemStack(Items.BREAD, 4), 10, 1, 0);
		List<JsonObject> events = recording(player, () -> com.superawesomestuff.craft.village.trade.Market.recordPurchase(villager, null, offer, player));
		helper.assertValueEqual(events.size(), 1, "events");
		JsonObject sold = events.get(0);
		helper.assertValueEqual(sold.get("type").getAsString(), "village_sold", "event");
		helper.assertValueEqual(sold.get("item").getAsString(), "minecraft:bread", "item");
		helper.assertValueEqual(sold.get("count").getAsInt(), 4, "count");
		helper.assertValueEqual(sold.getAsJsonArray("cost").get(0).getAsJsonObject().get("count").getAsInt(), 3, "price");
		helper.assertValueEqual(sold.get("full_price").getAsInt(), 3, "full price");
		helper.succeed();
	}

	@GameTest
	public void breedingHorsesRecordsTheFoalAndParents(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var a = net.minecraft.world.entity.EntityTypes.HORSE.spawn(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2)), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		var b = net.minecraft.world.entity.EntityTypes.HORSE.spawn(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(3, 1, 2)), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		a.setInLove(player);
		List<JsonObject> events = recording(player, () -> a.spawnChildFromBreeding(helper.getLevel(), b));
		JsonObject bred = events.stream().filter(e -> e.get("type").getAsString().equals("mount_bred")).findFirst().orElse(null);
		helper.assertTrue(bred != null, "a mount_bred event, got " + events);
		helper.assertValueEqual(bred.get("kind").getAsString(), "minecraft:horse", "kind");
		helper.assertTrue(bred.getAsJsonObject("foal").get("speed").getAsDouble() >= 7.5, "the foal's speed in blocks a second");
		helper.assertValueEqual(bred.getAsJsonArray("parents").size(), 2, "both parents");
		helper.succeed();
	}

	@GameTest
	public void ridingIsSortedByWhatYouRide(GameTestHelper helper) {
		var level = helper.getLevel();
		helper.assertTrue(PlaytestLog.rideKind(null) == null, "walking");
		helper.assertValueEqual(PlaytestLog.rideKind(net.minecraft.world.entity.EntityTypes.DONKEY.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND)), "horse", "donkey");
		helper.assertValueEqual(PlaytestLog.rideKind(net.minecraft.world.entity.EntityTypes.MINECART.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND)), "minecart", "minecart");
		helper.assertValueEqual(PlaytestLog.rideKind(com.superawesomestuff.craft.cart.Carts.CLASSIC_MINECART.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND)), "minecart", "classic minecart");
		helper.assertValueEqual(PlaytestLog.rideKind(net.minecraft.world.entity.EntityTypes.OAK_BOAT.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND)), "boat", "boat");
		helper.assertValueEqual(PlaytestLog.rideKind(net.minecraft.world.entity.EntityTypes.CAMEL.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND)), "other", "camel");
		helper.succeed();
	}

	@GameTest
	public void statsAreWrittenOnceAndOnlyWhatRose(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var death = helper.getLevel().damageSources().generic();
		List<JsonObject> events = recording(player, () -> {
			player.awardStat(Stats.BLOCK_MINED.get(Blocks.STONE), 12);
			player.awardStat(Stats.PLAY_TIME, 200);
			player.awardStat(Stats.TOTAL_WORLD_TIME, 200);
			player.die(death);
			player.die(death);
			player.awardStat(Stats.BLOCK_MINED.get(Blocks.STONE), 3);
			player.die(death);
		});
		leave(helper, player);

		helper.assertValueEqual(events.stream().map(e -> e.get("type").getAsString()).toList(),
			List.of("counts", "death", "counts", "death", "counts", "death"), "each death writes what came before it");
		JsonObject first = events.get(0);
		helper.assertValueEqual(mined(first), 12, "stone mined");
		helper.assertValueEqual(first.get("played").getAsInt(), 200, "ticks played");
		helper.assertValueEqual(first.get("dim").getAsString(), "minecraft:overworld", "where it happened");
		JsonObject custom = first.getAsJsonObject("stats").getAsJsonObject("minecraft:custom");
		helper.assertValueEqual(custom.get("minecraft:play_time").getAsInt(), 200, "play time");
		helper.assertFalse(custom.has("minecraft:total_world_time"), "a clock isn't something the player did");
		helper.assertValueEqual(mined(events.get(2)), 0, "the same stone again");
		helper.assertValueEqual(mined(events.get(4)), 3, "only what rose since");
		helper.assertTrue(events.get(1).has("biome"), "a death has a biome");
		helper.succeed();
	}

	@GameTest
	public void leavingADimensionWritesWhatWasDoneThere(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var server = helper.getLevel().getServer();
		ServerLevel nether = server.getLevel(Level.NETHER);
		ServerPlayer[] respawned = new ServerPlayer[1];
		List<JsonObject> events = recording(player, () -> {
			player.awardStat(Stats.BLOCK_MINED.get(Blocks.STONE), 12);
			player.teleportTo(nether, 0, 100, 0, Set.of(), 0, 0, false);
			player.die(helper.getLevel().damageSources().generic());
			// Time on the death screen counts in the dimension they died in.
			player.awardStat(Stats.PLAY_TIME, 40);
			respawned[0] = server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		});
		leave(helper, respawned[0]);

		helper.assertValueEqual(events.stream().map(e -> e.get("type").getAsString()).toList(),
			List.of("counts", "change_dimension", "counts", "death", "counts", "change_dimension"), "events");
		helper.assertValueEqual(events.get(0).get("dim").getAsString(), "minecraft:overworld", "the stone was mined before leaving");
		helper.assertValueEqual(mined(events.get(0)), 12, "stone mined");
		helper.assertValueEqual(events.get(4).get("dim").getAsString(), "minecraft:the_nether", "respawning leaves the Nether");
		helper.succeed();
	}

	private static int mined(JsonObject counts) {
		JsonObject mined = counts.getAsJsonObject("stats").getAsJsonObject("minecraft:mined");
		return mined == null ? 0 : mined.get("minecraft:stone").getAsInt();
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	@GameTest(skyAccess = true)
	public void monsterKillsAreCountedByWhereAndWhen(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos open = new BlockPos(1, 1, 1), roofed = new BlockPos(3, 1, 1), treed = new BlockPos(5, 1, 1), path = new BlockPos(7, 1, 1);
		helper.setBlock(roofed.above(3), Blocks.STONE);
		helper.setBlock(treed.above(3), Blocks.OAK_LEAVES);
		helper.setBlock(path, Blocks.DIRT_PATH);
		var wasNight = QuestBoard.isNight;
		List<JsonObject> events = recording(player, () -> {
			try {
				QuestBoard.isNight = level -> false;
				kill(helper, player, EntityTypes.ZOMBIE, open);
				kill(helper, player, EntityTypes.ZOMBIE, treed);
				kill(helper, player, EntityTypes.ZOMBIE, path);
				kill(helper, player, EntityTypes.PIG, open);
				QuestBoard.isNight = level -> true;
				kill(helper, player, EntityTypes.ZOMBIE, open);
				kill(helper, player, EntityTypes.ZOMBIE, open);
				kill(helper, player, EntityTypes.ZOMBIE, open);
				kill(helper, player, EntityTypes.ZOMBIE, roofed);
			} finally {
				QuestBoard.isNight = wasNight;
			}
			leave(helper, player);
		});
		JsonObject counts = only(helper, events, "counts").getAsJsonObject("counts");
		helper.assertValueEqual(counts.get("monster_kills_surface_day").getAsInt(), 3, "by day, one under leaves and one on a path; the pig isn't a monster");
		helper.assertValueEqual(counts.get("monster_kills_surface_night").getAsInt(), 3, "by night");
		helper.assertValueEqual(counts.get("monster_kills_covered").getAsInt(), 1, "under a roof");
		helper.succeed();
	}

	private static void kill(GameTestHelper helper, ServerPlayer player, EntityType<? extends Mob> type, BlockPos pos) {
		Mob mob = helper.spawnWithNoFreeWill(type, pos);
		mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		helper.assertTrue(mob.isDeadOrDying(), "the mob died");
	}

	private static JsonObject only(GameTestHelper helper, List<JsonObject> events, String type) {
		List<JsonObject> found = events.stream().filter(e -> e.get("type").getAsString().equals(type)).toList();
		helper.assertValueEqual(found.size(), 1, type + " events in " + events);
		return found.getFirst();
	}

	@GameTest(maxTicks = 1500)
	public void standingStillIsIdleButLookingAroundOrHoldingForwardIsNot(GameTestHelper helper) {
		ServerPlayer still = helper.makeMockServerPlayerInLevel();
		ServerPlayer looking = helper.makeMockServerPlayerInLevel();
		ServerPlayer riding = helper.makeMockServerPlayerInLevel();
		still.setLastClientInput(new Input(false, false, false, false, false, false, true));
		riding.setLastClientInput(new Input(true, false, false, false, false, false, false));
		for (int tick = 100; tick < 1300; tick += 400) {
			float pitch = tick / 100;
			helper.runAtTickTime(tick, () -> looking.setXRot(pitch));
		}
		helper.runAtTickTime(1300, () -> {
			JsonObject idle = only(helper, recording(still, () -> leave(helper, still)), "counts").getAsJsonObject("counts");
			List<JsonObject> looked = recording(looking, () -> leave(helper, looking));
			List<JsonObject> rode = recording(riding, () -> leave(helper, riding));
			int seconds = idle.get("idle_seconds").getAsInt();
			// A minute passes first, and only the seconds after it count.
			helper.assertTrue(seconds >= 3 && seconds <= 6, "idle for the 5 seconds past the first minute, got " + seconds);
			helper.assertTrue(looked.stream().noneMatch(e -> e.has("counts") && e.getAsJsonObject("counts").has("idle_seconds")),
				"looking around isn't idle: " + looked);
			helper.assertTrue(rode.stream().noneMatch(e -> e.has("counts") && e.getAsJsonObject("counts").has("idle_seconds")),
				"holding forward isn't idle: " + rode);
			helper.succeed();
		});
	}

	@GameTest
	public void aNoteIsRecordedWithWhereItWasWritten(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		List<JsonObject> events = recording(player, () -> helper.getLevel().getServer().getCommands()
			.performPrefixedCommand(player.createCommandSourceStack(), "note too dark, can't see \"anything\""));
		leave(helper, player);
		JsonObject note = only(helper, events, "note");
		helper.assertValueEqual(note.get("text").getAsString(), "too dark, can't see \"anything\"", "text");
		helper.assertValueEqual(note.get("dim").getAsString(), "minecraft:overworld", "dimension");
		helper.assertValueEqual(note.get("x").getAsInt(), player.getBlockX(), "position");
		helper.assertValueEqual(note.get("biome").getAsString(),
			helper.getLevel().getBiome(player.blockPosition()).getRegisteredName(), "biome");
		helper.succeed();
	}

	@GameTest
	public void theServerEventShowsOnlyWhatWasChanged(GameTestHelper helper) {
		GraveConfig.Settings graves = GraveConfig.get();
		BeaconConfig.Settings beacons = BeaconConfig.get();
		GraveConfig.Settings shortSearch = GraveConfig.fromJson("{\"search_distance\": 3}");
		BeaconConfig.Settings noIron = BeaconConfig.fromJson(BeaconConfig.toJson(new BeaconConfig.Settings()));
		noIron.blockPower.remove("minecraft:iron_block");
		JsonObject changed, unchanged;
		try {
			GraveConfig.install(shortSearch);
			BeaconConfig.install(noIron);
			changed = serverEvent(helper);
			GraveConfig.install(new GraveConfig.Settings());
			BeaconConfig.install(new BeaconConfig.Settings());
			unchanged = serverEvent(helper);
		} finally {
			GraveConfig.install(graves);
			BeaconConfig.install(beacons);
		}
		JsonObject settings = changed.getAsJsonObject("settings");
		helper.assertValueEqual(settings.get("graves.json"), JsonParser.parseString("{\"search_distance\": 3}"), "graves");
		helper.assertTrue(settings.getAsJsonObject("beacons.json").getAsJsonObject("block_power").get("minecraft:iron_block").isJsonNull(),
			"a block taken out is null");
		helper.assertFalse(unchanged.getAsJsonObject("settings").has("graves.json"), "default graves");
		helper.assertFalse(unchanged.getAsJsonObject("settings").has("beacons.json"), "default beacons");
		helper.assertValueEqual(changed.getAsJsonObject("game_rules").get("minecraft:players_sleeping_percentage").getAsInt(),
			Tweaks.NO_NIGHT_SKIP, "the sleeping rule");
		helper.assertTrue(changed.get("mod_version").getAsString().matches("\\d+\\..*"), "mod version");
		helper.succeed();
	}

	private static JsonObject serverEvent(GameTestHelper helper) {
		return only(helper, recording(null, () -> PlaytestLog.recordServer(helper.getLevel().getServer(), "server_started")),
			"server_started");
	}
}
