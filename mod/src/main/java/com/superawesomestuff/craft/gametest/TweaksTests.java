package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.tweaks.Tweaks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers the built-in tweaks (docs/season-1/tweaks.md). */
@SuppressWarnings("removal")
public class TweaksTests {
	private static List<ItemStack> roll(GameTestHelper helper, String table, net.minecraft.world.entity.Entity victim) {
		ServerLevel level = helper.getLevel();
		LootTable loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(table)));
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, victim)
			.withParameter(LootContextParams.ORIGIN, victim.position())
			.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
			.create(LootContextParamSets.ENTITY);
		List<ItemStack> items = new ArrayList<>();
		loot.getRandomItems(params, items::add);
		return items;
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:" + id));
	}

	@GameTest
	public void lootTablesAndTagsMatchThePacks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var shulker = EntityTypes.SHULKER.create(level, EntitySpawnReason.COMMAND);
		List<ItemStack> shells = roll(helper, "minecraft:entities/shulker", shulker);
		helper.assertTrue(shells.size() == 1 && shells.get(0).is(Items.SHULKER_SHELL) && shells.get(0).getCount() == 2, "shulkers drop two shells, got " + shells);
		var dragon = EntityTypes.ENDER_DRAGON.create(level, EntitySpawnReason.COMMAND);
		List<ItemStack> dragonDrops = roll(helper, "minecraft:entities/ender_dragon", dragon);
		helper.assertTrue(dragonDrops.stream().anyMatch(s -> s.is(Items.ELYTRA)) && dragonDrops.stream().anyMatch(s -> s.is(Items.DRAGON_EGG)),
			"the dragon drops an Elytra and its egg, got " + dragonDrops);
		helper.assertFalse(Blocks.GRASS_BLOCK.defaultBlockState().is(BlockTags.ENDERMAN_HOLDABLE), "endermen can't pick up grass");
		helper.assertFalse(Blocks.TNT.defaultBlockState().is(BlockTags.ENDERMAN_HOLDABLE), "or TNT");
		helper.assertTrue(Blocks.GLASS.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "pickaxes break glass fast");
		helper.assertTrue(Blocks.CACTUS.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "axes break cactus fast");
		helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:white_carpet")).defaultBlockState().is(BlockTags.MINEABLE_WITH_HOE), "hoes break carpet fast");
		helper.assertTrue(Blocks.CAKE.defaultBlockState().is(BlockTags.MINEABLE_WITH_SHOVEL), "shovels break cake fast");
		helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.parse("more_mob_heads:entities/allay"))) != LootTable.EMPTY, "mob head tables are built in");
		helper.succeed();
	}

	private static Map<Item, Integer> takeEveryCut(GameTestHelper helper, Player player, Item input) {
		Map<Item, Integer> cuts = new HashMap<>();
		int options = 1;
		for (int option = 0; option < options; option++) {
			StonecutterMenu menu = new StonecutterMenu(0, player.getInventory());
			menu.getSlot(StonecutterMenu.INPUT_SLOT).set(new ItemStack(input, 2));
			options = menu.getVisibleRecipes().size();
			if (options == 0) {
				break;
			}
			menu.clickMenuButton(player, option);
			ItemStack result = menu.getSlot(StonecutterMenu.RESULT_SLOT).getItem().copy();
			menu.setCarried(ItemStack.EMPTY);
			menu.clicked(StonecutterMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
			helper.assertTrue(!result.isEmpty() && ItemStack.matches(menu.getCarried(), result), "taking a cut of " + input + " gives " + result + ", got " + menu.getCarried());
			helper.assertValueEqual(menu.getInputItem().getCount(), 1, "one " + input + " is used up for " + result);
			helper.assertTrue(cuts.put(result.getItem(), result.getCount()) == null, input + " offers " + result + " twice");
		}
		return cuts;
	}

	private static Map<Item, Integer> shapes(Item planks, int howMany) {
		String wood = BuiltInRegistries.ITEM.getKey(planks).getPath().replace("_planks", "");
		Map<Item, Integer> shapes = new HashMap<>();
		shapes.put(item(wood + "_stairs"), howMany);
		shapes.put(item(wood + "_slab"), 2 * howMany);
		shapes.put(item(wood + "_fence"), howMany);
		if (planks == Items.BAMBOO_PLANKS) {
			shapes.put(item("bamboo_mosaic"), howMany);
			shapes.put(item("bamboo_mosaic_stairs"), howMany);
			shapes.put(item("bamboo_mosaic_slab"), 2 * howMany);
		}
		return shapes;
	}

	@GameTest
	public void theStonecutterCutsPlanks(GameTestHelper helper) {
		var player = helper.makeMockServerPlayerInLevel();
		for (var planks : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.PLANKS)) {
			helper.assertValueEqual(takeEveryCut(helper, player, planks.value()), shapes(planks.value(), 1), "cuts of " + planks.value());
		}
		helper.assertValueEqual(takeEveryCut(helper, player, item("bamboo_mosaic")),
			Map.of(item("bamboo_mosaic_stairs"), 1, item("bamboo_mosaic_slab"), 2), "cuts of bamboo mosaic");
		helper.succeed();
	}

	@GameTest
	public void theStonecutterCutsAndStripsLogs(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var player = helper.makeMockServerPlayerInLevel();
		List<Item> logs = new ArrayList<>();
		BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.LOGS).forEach(log -> logs.add(log.value()));
		BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.BAMBOO_BLOCKS).forEach(log -> logs.add(log.value()));
		for (Item log : logs) {
			CraftingInput grid = CraftingInput.of(1, 1, List.of(new ItemStack(log)));
			ItemStack planks = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value().assemble(grid);
			Map<Item, Integer> expected = shapes(planks.getItem(), planks.getCount());
			expected.put(planks.getItem(), planks.getCount());
			String wood = BuiltInRegistries.ITEM.getKey(planks.getItem()).getPath().replace("_planks", "");
			expected.put(item(wood + "_door"), wood.equals("bamboo") ? 1 : 2);
			expected.put(item(wood + "_fence_gate"), 1);
			expected.put(item(wood + "_trapdoor"), 1);
			String name = BuiltInRegistries.ITEM.getKey(log).getPath();
			if (!name.startsWith("stripped_")) {
				expected.put(item("stripped_" + name), 1);
			}
			if (!name.startsWith("stripped_") && (name.endsWith("_wood") || name.endsWith("_hyphae"))) {
				expected.put(item(name.replace("_wood", "_log").replace("_hyphae", "_stem")), 1);
			}
			helper.assertValueEqual(takeEveryCut(helper, player, log), expected, "cuts of " + log);
		}
		helper.succeed();
	}

	@GameTest
	public void everyRecipeIsUnlockedSleepDoesntSkipTheNightAndPhantomsAreOff(GameTestHelper helper) {
		var player = helper.makeMockServerPlayerInLevel();
		Tweaks.unlockRecipes(player);
		helper.assertTrue(player.getRecipeBook().contains(ResourceKey.create(Registries.RECIPE, Identifier.parse("minecraft:beacon"))), "the beacon recipe is unlocked");
		var beacon = helper.getLevel().getServer().getAdvancements().get(Identifier.parse("minecraft:recipes/misc/beacon"));
		helper.assertTrue(player.getAdvancements().getOrStartProgress(beacon).isDone(), "so nothing waits for its ingredients any more");
		// The rule is set once per world at start-up (game tests reset rules between batches, so check the record and redo it).
		var server = helper.getLevel().getServer();
		var rules = helper.getLevel().getGameRules();
		var defaults = server.overworld().getDataStorage().computeIfAbsent(Tweaks.Defaults.TYPE);
		helper.assertValueEqual(defaults.version, Tweaks.DEFAULTS_VERSION, "the world defaults were applied at start-up");
		defaults.version = 0;
		Tweaks.applyWorldDefaults(server);
		helper.assertValueEqual(rules.get(GameRules.PLAYERS_SLEEPING_PERCENTAGE), Tweaks.NO_NIGHT_SKIP, "a new world: nobody can sleep through the night");
		helper.assertFalse(rules.get(GameRules.SPAWN_PHANTOMS), "a new world: no Phantoms");
		helper.assertValueEqual(defaults.version, Tweaks.DEFAULTS_VERSION, "and only once");
		// Turned off once: a server that turns them back on keeps them.
		rules.set(GameRules.SPAWN_PHANTOMS, true, server);
		Tweaks.applyWorldDefaults(server);
		helper.assertTrue(rules.get(GameRules.SPAWN_PHANTOMS), "a server can turn Phantoms back on");
		// A world from before 0.9.0, still on the old one-sleeper value, moves to the new one.
		defaults.version = 1;
		rules.set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, 0, server);
		Tweaks.applyWorldDefaults(server);
		helper.assertValueEqual(rules.get(GameRules.PLAYERS_SLEEPING_PERCENTAGE), Tweaks.NO_NIGHT_SKIP, "an old world on the old default moves");
		// One whose server picked its own value keeps it.
		defaults.version = 1;
		rules.set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, 50, server);
		Tweaks.applyWorldDefaults(server);
		helper.assertValueEqual(rules.get(GameRules.PLAYERS_SLEEPING_PERCENTAGE), 50, "a server's own value stays");
		rules.set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, Tweaks.NO_NIGHT_SKIP, server);
		rules.set(GameRules.SPAWN_PHANTOMS, false, server);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void aWaterCauldronTurnsPowderIntoConcreteAndDirtIntoMud(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER_CAULDRON);
		helper.setBlock(new BlockPos(3, 1, 1), Blocks.WATER_CAULDRON);
		BlockPos a = helper.absolutePos(new BlockPos(1, 1, 1));
		BlockPos b = helper.absolutePos(new BlockPos(3, 1, 1));
		ItemEntity powder = new ItemEntity(helper.getLevel(), a.getX() + 0.5, a.getY() + 0.4, a.getZ() + 0.5, new ItemStack(item("red_concrete_powder"), 12), 0, 0, 0);
		ItemEntity dirt = new ItemEntity(helper.getLevel(), b.getX() + 0.5, b.getY() + 0.4, b.getZ() + 0.5, new ItemStack(Items.DIRT, 5), 0, 0, 0);
		helper.getLevel().addFreshEntity(powder);
		helper.getLevel().addFreshEntity(dirt);
		helper.succeedWhen(() -> {
			helper.assertTrue(powder.getItem().is(item("red_concrete")) && powder.getItem().getCount() == 12, "12 red concrete, got " + powder.getItem());
			helper.assertTrue(dirt.getItem().is(Items.MUD) && dirt.getItem().getCount() == 5, "5 mud, got " + dirt.getItem());
		});
	}

	@GameTest(maxTicks = 200)
	public void leavesFallSoonAfterTheTrunkGoes(GameTestHelper helper) {
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.OAK_LOG);
		for (int x = 1; x <= 3; x++) {
			for (int z = 1; z <= 3; z++) {
				if (x != 2 || z != 2) {
					helper.setBlock(new BlockPos(x, 1, z), Blocks.OAK_LEAVES);
				}
				helper.setBlock(new BlockPos(x, 2, z), Blocks.OAK_LEAVES);
			}
		}
		helper.runAfterDelay(5, () -> helper.setBlock(new BlockPos(2, 1, 2), Blocks.AIR));
		helper.succeedWhen(() -> {
			for (int x = 1; x <= 3; x++) {
				for (int z = 1; z <= 3; z++) {
					helper.assertBlockNotPresent(Blocks.OAK_LEAVES, new BlockPos(x, 1, z));
					helper.assertBlockNotPresent(Blocks.OAK_LEAVES, new BlockPos(x, 2, z));
				}
			}
		});
	}

	@GameTest(maxTicks = 100)
	public void ghastFireballsDontBreakBlocks(GameTestHelper helper) {
		for (int y = 1; y <= 3; y++) {
			for (int z = 1; z <= 3; z++) {
				helper.setBlock(new BlockPos(4, y, z), Blocks.STONE);
			}
		}
		var ghast = EntityTypes.GHAST.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		BlockPos from = helper.absolutePos(new BlockPos(1, 2, 2));
		LargeFireball fireball = new LargeFireball(helper.getLevel(), ghast, new Vec3(1, 0, 0), 1);
		fireball.setPos(from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5);
		helper.getLevel().addFreshEntity(fireball);
		helper.succeedWhen(() -> {
			helper.assertTrue(fireball.isRemoved(), "the fireball hit the wall");
			for (int y = 1; y <= 3; y++) {
				for (int z = 1; z <= 3; z++) {
					helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, y, z));
				}
			}
		});
	}

	@GameTest
	public void theDayIsHalfAgainAsLong(GameTestHelper helper) {
		helper.assertValueEqual(com.superawesomestuff.craft.daynight.DayNight.rateAt(6_000), (float) (1 / 1.5), "noon runs at two thirds speed");
		helper.assertValueEqual(com.superawesomestuff.craft.daynight.DayNight.rateAt(18_000), 1.0F, "midnight at vanilla speed");
		helper.assertValueEqual(com.superawesomestuff.craft.daynight.DayNight.rateAt(24_000 * 3 + 100), (float) (1 / 1.5), "every day, not just the first");
		// 12,000 ticks of day at 2/3 take 18,000 ticks (15 minutes); 12,000 of night take 12,000 (10 minutes).
		helper.assertValueEqual(Math.round(com.superawesomestuff.craft.daynight.DayNight.SUNSET / com.superawesomestuff.craft.daynight.DayNight.rateAt(0)), 18_000, "a 15-minute day");
		var server = helper.getLevel().getServer();
		var overworld = server.registryAccess().getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
		com.superawesomestuff.craft.daynight.DayNight.tick(server);
		var clock = server.clockManager().getInstance(overworld);
		helper.assertValueEqual(clock.rate(), com.superawesomestuff.craft.daynight.DayNight.rateAt(clock.totalTicks()), "the Overworld clock runs at the rate for its time of day");
		helper.succeed();
	}
}
