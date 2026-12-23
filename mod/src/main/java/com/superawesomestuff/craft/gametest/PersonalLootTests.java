package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.loot.LootrConversion;
import com.superawesomestuff.craft.loot.PersonalContainer;
import com.superawesomestuff.craft.loot.PersonalLoot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers per-player loot (docs/season-1/loot/README.md) and converting Lootr worlds. */
public class PersonalLootTests {
	@SuppressWarnings("removal")
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		// Mock players report creative mode; what counts is the creative ability.
		player.getAbilities().instabuild = false;
		Vec3 pos = helper.absoluteVec(new Vec3(2.5, 1, 2.5));
		player.snapTo(pos.x, pos.y, pos.z, 0, 0);
		return player;
	}

	private static ChestBlockEntity lootChest(GameTestHelper helper, BlockPos at, long seed) {
		helper.setBlock(at, Blocks.CHEST);
		ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(at, ChestBlockEntity.class);
		chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, seed);
		return chest;
	}

	private static Container opened(GameTestHelper helper, ServerPlayer player) {
		helper.assertTrue(player.containerMenu instanceof ChestMenu, "a chest menu opened");
		return ((ChestMenu) player.containerMenu).getContainer();
	}

	private static int count(Container container) {
		int n = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			n += container.getItem(i).getCount();
		}
		return n;
	}

	@GameTest
	public void eachPlayerLootsTheirOwnCopy(GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 1, 1);
		ChestBlockEntity chest = lootChest(helper, at, 42L);
		ServerPlayer alice = player(helper);
		ServerPlayer bob = player(helper);

		alice.openMenu(chest);
		Container aliceCopy = opened(helper, alice);
		helper.assertTrue(aliceCopy instanceof PersonalContainer, "Alice sees her own copy");
		helper.assertTrue(count(aliceCopy) > 0, "her copy has loot");
		for (int i = 0; i < aliceCopy.getContainerSize(); i++) {
			aliceCopy.removeItemNoUpdate(i);
		}
		aliceCopy.setChanged();
		alice.closeContainer();

		helper.assertTrue(chest.getLootTable() != null, "the chest keeps its loot table");
		helper.assertTrue(chest.isEmpty(), "the chest's own inventory stays empty");

		bob.openMenu(chest);
		helper.assertTrue(count(opened(helper, bob)) > 0, "Bob still gets loot after Alice emptied hers");
		bob.closeContainer();

		alice.openMenu(chest);
		helper.assertValueEqual(count(opened(helper, alice)), 0, "Alice's emptied copy stays empty");
		alice.closeContainer();
		helper.assertTrue(PersonalLoot.stored(helper.getLevel(), helper.absolutePos(at), bob.getUUID()) != null, "Bob's copy is saved");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void hoppersAndPlayersCantTakeTheSharedLoot(GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 2, 1);
		ChestBlockEntity chest = lootChest(helper, at, 7L);
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.HOPPER);
		ServerPlayer player = player(helper);
		BlockPos abs = helper.absolutePos(at);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(chest.getLootTable() != null, "a hopper doesn't unpack the loot");
			helper.assertTrue(((Container) helper.getBlockEntity(new BlockPos(1, 1, 1), net.minecraft.world.level.block.entity.HopperBlockEntity.class)).isEmpty(),
				"the hopper pulled nothing");

			helper.assertFalse(player.gameMode.destroyBlock(abs), "a survival player can't break a loot chest without sneaking");
			helper.assertBlockPresent(Blocks.CHEST, at);
			player.setShiftKeyDown(true);
			helper.assertTrue(player.gameMode.destroyBlock(abs), "sneaking breaks it");
			helper.assertBlockNotPresent(Blocks.CHEST, at);
			helper.succeed();
		});
	}

	@GameTest
	public void explosionsSpareLootChests(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 1, 2);
		lootChest(helper, at, 1L);
		helper.setBlock(new BlockPos(3, 1, 2), Blocks.CHEST);
		Vec3 centre = helper.absoluteVec(new Vec3(2.5, 1.5, 3.5));
		helper.getLevel().explode(null, centre.x, centre.y, centre.z, 4.0F, Level.ExplosionInteraction.TNT);
		helper.assertBlockPresent(Blocks.CHEST, at);
		helper.assertBlockNotPresent(Blocks.CHEST, new BlockPos(3, 1, 2));
		helper.succeed();
	}

	@GameTest
	public void doubleLootChestsOpenAsOne(GameTestHelper helper) {
		// Facing south, the left half's partner is to its west.
		BlockPos left = new BlockPos(2, 1, 1);
		BlockPos right = new BlockPos(1, 1, 1);
		BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH);
		helper.setBlock(left, state.setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(right, state.setValue(ChestBlock.TYPE, ChestType.RIGHT));
		((ChestBlockEntity) helper.getBlockEntity(left, ChestBlockEntity.class)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 3L);
		((ChestBlockEntity) helper.getBlockEntity(right, ChestBlockEntity.class)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 4L);
		ServerPlayer player = player(helper);
		ServerLevel level = helper.getLevel();
		BlockPos abs = helper.absolutePos(left);
		player.openMenu(level.getBlockState(abs).getMenuProvider(level, abs));
		Container both = opened(helper, player);
		helper.assertValueEqual(both.getContainerSize(), 54, "both halves open together");
		helper.assertTrue(count(both) > 0, "with the player's own loot");
		player.closeContainer();
		helper.succeed();
	}

	@GameTest
	public void lootMinecartsArePerPlayerAndHardToBreak(GameTestHelper helper) {
		MinecartChest cart = helper.spawn(EntityTypes.CHEST_MINECART, new BlockPos(1, 1, 1));
		cart.setLootTable(BuiltInLootTables.ABANDONED_MINESHAFT, 9L);
		ServerPlayer alice = player(helper);
		ServerPlayer bob = player(helper);
		alice.openMenu(cart);
		Container aliceCopy = opened(helper, alice);
		helper.assertTrue(count(aliceCopy) > 0, "Alice gets mineshaft loot");
		alice.closeContainer();
		helper.assertTrue(cart.getContainerLootTable() != null, "the cart keeps its loot table");
		bob.openMenu(cart);
		helper.assertTrue(count(opened(helper, bob)) > 0, "so does Bob");
		bob.closeContainer();

		ServerLevel level = helper.getLevel();
		helper.assertFalse(cart.hurtServer(level, level.damageSources().playerAttack(alice), 100.0F), "a hit without sneaking does nothing");
		helper.assertTrue(cart.isAlive(), "the cart is still there");
		helper.succeed();
	}

	@GameTest
	public void endCityElytraFramesGiveEveryoneOne(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(new BlockPos(1, 1, 0), Blocks.STONE);
		ItemFrame frame = new ItemFrame(level, helper.absolutePos(new BlockPos(1, 1, 1)), Direction.SOUTH);
		frame.setItem(new ItemStack(Items.ELYTRA), false);
		frame.addTag(PersonalLoot.FRAME_TAG);
		level.addFreshEntity(frame);
		ServerPlayer alice = player(helper);
		ServerPlayer bob = player(helper);

		helper.assertTrue(frame.hurtServer(level, level.damageSources().playerAttack(alice), 1.0F), "Alice takes an Elytra");
		helper.assertFalse(frame.hurtServer(level, level.damageSources().playerAttack(alice), 1.0F), "but only one");
		helper.assertValueEqual(alice.getInventory().countItem(Items.ELYTRA), 1, "Alice has one Elytra");
		helper.assertTrue(frame.hurtServer(level, level.damageSources().playerAttack(bob), 1.0F), "Bob takes his own");
		helper.assertValueEqual(bob.getInventory().countItem(Items.ELYTRA), 1, "Bob has one Elytra");
		helper.assertTrue(frame.getItem().is(Items.ELYTRA), "the frame keeps its Elytra");
		helper.assertFalse(frame.hurtServer(level, level.damageSources().explosion(null, null), 10.0F), "explosions can't knock it down");
		helper.assertTrue(frame.isAlive(), "the frame is still there");
		helper.succeed();
	}

	@GameTest
	public void lootrChunksBecomeVanilla(GameTestHelper helper) {
		CompoundTag chunk = new CompoundTag();
		ListTag sections = new ListTag();
		CompoundTag section = new CompoundTag();
		CompoundTag states = new CompoundTag();
		ListTag palette = new ListTag();
		CompoundTag lootrChest = new CompoundTag();
		lootrChest.putString("Name", "lootr:chest");
		palette.add(lootrChest);
		CompoundTag trophy = new CompoundTag();
		trophy.putString("Name", "lootr:trophy");
		trophy.put("Properties", new CompoundTag());
		palette.add(trophy);
		states.put("palette", palette);
		section.put("block_states", states);
		sections.add(section);
		chunk.put("sections", sections);
		ListTag blockEntities = new ListTag();
		CompoundTag blockEntity = new CompoundTag();
		blockEntity.putString("id", "lootr:barrel");
		blockEntity.putString("LootTable", "minecraft:chests/simple_dungeon");
		blockEntities.add(blockEntity);
		chunk.put("block_entities", blockEntities);
		LootrConversion.convert(chunk, DataFixTypes.CHUNK);
		helper.assertValueEqual(lootrChest.getStringOr("Name", ""), "minecraft:chest", "Lootr chests become chests");
		helper.assertValueEqual(trophy.getStringOr("Name", ""), "minecraft:air", "the trophy goes");
		helper.assertValueEqual(blockEntity.getStringOr("id", ""), "minecraft:barrel", "Lootr barrels become barrels");
		helper.assertValueEqual(blockEntity.getStringOr("LootTable", ""), "minecraft:chests/simple_dungeon", "keeping their loot table");

		CompoundTag entities = new CompoundTag();
		ListTag list = new ListTag();
		CompoundTag frame = new CompoundTag();
		frame.putString("id", "lootr:item_frame");
		ListTag items = new ListTag();
		CompoundTag elytra = new CompoundTag();
		elytra.putByte("Slot", (byte) 0);
		elytra.putString("id", "minecraft:elytra");
		elytra.putInt("count", 1);
		items.add(elytra);
		frame.put("Items", items);
		list.add(frame);
		CompoundTag cart = new CompoundTag();
		cart.putString("id", "lootr:chest_minecart");
		list.add(cart);
		entities.put("Entities", list);
		LootrConversion.convert(entities, DataFixTypes.ENTITY_CHUNK);
		helper.assertValueEqual(frame.getStringOr("id", ""), "minecraft:item_frame", "Lootr frames become item frames");
		helper.assertValueEqual(frame.getCompoundOrEmpty("Item").getStringOr("id", ""), "minecraft:elytra", "holding their item");
		helper.assertTrue(frame.getListOrEmpty("Tags").stream().anyMatch(t -> t.asString().orElse("").equals(PersonalLoot.FRAME_TAG)), "marked per player");
		helper.assertValueEqual(cart.getStringOr("id", ""), "minecraft:chest_minecart", "Lootr carts become chest minecarts");
		helper.succeed();
	}

	@GameTest
	public void lootrCopiesCarryOver(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = new BlockPos(1, 1, 1);
		BlockPos abs = helper.absolutePos(at);
		ChestBlockEntity chest = lootChest(helper, at, 5L);
		ServerPlayer player = player(helper);

		// A Lootr data file holding this player's copy of the chest: 3 Diamonds.
		var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		CompoundTag info = new CompoundTag();
		info.putString("type", "lootr:chest");
		info.store("uuid", UUIDUtil.CODEC, UUID.randomUUID());
		info.putString("identifier", "lootr:a/a1");
		info.store("position", BlockPos.CODEC, abs);
		info.putString("dimension", level.dimension().identifier().toString());
		info.putInt("size", 27);
		ListTag inventory = new ListTag();
		inventory.add(ItemStack.OPTIONAL_CODEC.encodeStart(ops, new ItemStack(Items.DIAMOND, 3)).getOrThrow());
		for (int i = 1; i < 27; i++) {
			inventory.add(ItemStack.OPTIONAL_CODEC.encodeStart(ops, ItemStack.EMPTY).getOrThrow());
		}
		CompoundTag inventories = new CompoundTag();
		inventories.put(player.getUUID().toString(), inventory);
		CompoundTag store = new CompoundTag();
		store.putBoolean("hasInventories", true);
		store.put("info", info);
		store.put("inventories", inventories);
		ListTag stores = new ListTag();
		stores.add(store);
		CompoundTag root = new CompoundTag();
		root.put("data", stores);
		try {
			Path folder = Files.createTempDirectory("lootr");
			Files.createDirectories(folder.resolve("a"));
			NbtIo.writeCompressed(root, folder.resolve("a").resolve("a1.dat"));
			helper.assertValueEqual(LootrConversion.importFolder(level.getServer(), folder), 1, "one Lootr container read");
		} catch (IOException e) {
			throw new RuntimeException(e);
		}

		List<ItemStack> stored = PersonalLoot.stored(level, abs, player.getUUID());
		helper.assertTrue(stored != null && stored.getFirst().is(Items.DIAMOND), "the player's Lootr copy carried over");
		player.openMenu(chest);
		Container copy = opened(helper, player);
		helper.assertValueEqual(count(copy), 3, "opening the chest shows what they left in it under Lootr");
		player.closeContainer();
		helper.succeed();
	}
}
