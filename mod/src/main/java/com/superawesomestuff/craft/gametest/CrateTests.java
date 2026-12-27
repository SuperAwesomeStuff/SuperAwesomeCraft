package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.crate.CrateBlockEntity;
import com.superawesomestuff.craft.crate.CrateMenu;
import com.superawesomestuff.craft.crate.Crates;
import com.superawesomestuff.craft.grave.GraveBlockEntity;
import com.superawesomestuff.craft.grave.Graves;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers crates (docs/season-1/nether.md#crates). */
public class CrateTests {
	private static final BlockPos AT = new BlockPos(3, 1, 3);

	@SuppressWarnings("removal")
	private static ServerPlayer player(GameTestHelper helper, boolean creative) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = creative;
		player.getAbilities().invulnerable = false;
		Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(AT.west(2)));
		player.snapTo(pos.x, pos.y, pos.z, 0, 0);
		return player;
	}

	/** A crate called Tools with 5 Diamonds and a Diamond Pickaxe in it. */
	private static ItemStack full() {
		ItemStack crate = new ItemStack(Crates.ITEM);
		crate.set(DataComponents.CUSTOM_NAME, Component.literal("Tools"));
		crate.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(
			new ItemStack(Items.DIAMOND, 5), ItemStack.EMPTY, new ItemStack(Items.DIAMOND_PICKAXE))));
		return crate;
	}

	private static CrateBlockEntity placed(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, Crates.BLOCK);
		CrateBlockEntity crate = helper.getBlockEntity(at, CrateBlockEntity.class);
		crate.applyComponentsFromItemStack(full());
		return crate;
	}

	private static boolean isFull(ItemStack stack) {
		return ItemStack.isSameItemSameComponents(stack, full()) && stack.getCount() == 1;
	}

	/** Exactly one item lies about: the crate with everything still in it. */
	private static void assertDroppedFull(GameTestHelper helper, String how) {
		List<ItemStack> drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
		helper.assertTrue(drops.size() == 1 && isFull(drops.getFirst()), how + " should drop one full crate, got " + drops);
	}

	@GameTest
	public void miningItKeepsItsContentsAndName(GameTestHelper helper) {
		placed(helper, AT);
		ServerPlayer player = player(helper, false);
		helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(AT)), "it breaks");
		assertDroppedFull(helper, "mining");

		// Placed again, everything's in the slot it was in.
		ItemStack item = helper.getEntities(EntityTypes.ITEM).getFirst().getItem().copy();
		helper.setBlock(AT.below(), Blocks.STONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, item);
		helper.placeAt(player, item, AT.below(), Direction.UP);
		CrateBlockEntity again = helper.getBlockEntity(AT, CrateBlockEntity.class);
		helper.assertValueEqual(again.getItem(0).getCount(), 5, "diamonds in the first slot");
		helper.assertTrue(again.getItem(2).is(Items.DIAMOND_PICKAXE), "the pickaxe is in the third slot");
		helper.assertValueEqual(again.getDisplayName().getString(), "Tools", "the name on its screen");
		helper.assertTrue(item.isEmpty(), "the item is used up");
		helper.succeed();
	}

	@GameTest
	public void itOpensUnderABlockAndCountsAsAContainer(GameTestHelper helper) {
		placed(helper, AT);
		helper.setBlock(AT.above(), Blocks.STONE);
		ServerPlayer player = player(helper, false);
		helper.useBlock(AT, player);
		helper.assertTrue(player.containerMenu instanceof CrateMenu, "it opens with a block on top");
		helper.assertValueEqual(player.getStats().getValue(Stats.CUSTOM.get(Crates.OPEN_STAT)), 1, "Crates Opened");
		helper.assertBlockTag(BlockTags.GUARDED_BY_PIGLINS, AT);
		helper.assertBlockTag(BlockTags.MINEABLE_WITH_AXE, AT);
		helper.succeed();
	}

	@GameTest
	public void creativePlayersDropItOnceAndOnlyWhenFull(GameTestHelper helper) {
		ServerPlayer player = player(helper, true);
		helper.setBlock(AT, Crates.BLOCK);
		player.gameMode.destroyBlock(helper.absolutePos(AT));
		helper.assertEntityNotPresent(EntityTypes.ITEM);
		placed(helper, AT);
		player.gameMode.destroyBlock(helper.absolutePos(AT));
		assertDroppedFull(helper, "breaking it in creative");
		helper.succeed();
	}

	@GameTest
	public void explosionsDropItFull(GameTestHelper helper) {
		placed(helper, AT);
		Vec3 centre = helper.absoluteVec(Vec3.atCenterOf(AT.above(2)));
		// A creeper's blast destroys some of the blocks it breaks.
		helper.getLevel().explode(null, centre.x, centre.y, centre.z, 5.0F, Level.ExplosionInteraction.MOB);
		helper.assertBlockNotPresent(Crates.BLOCK, AT);
		assertDroppedFull(helper, "an explosion");
		helper.succeed();
	}

	@GameTest
	public void pistonsBreakIt(GameTestHelper helper) {
		placed(helper, AT);
		helper.setBlock(AT.west(), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
		helper.setBlock(AT.west(2), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(6, () -> {
			helper.assertBlockNotPresent(Crates.BLOCK, AT);
			helper.assertBlockNotPresent(Crates.BLOCK, AT.east());
			assertDroppedFull(helper, "a piston");
			helper.succeed();
		});
	}

	@GameTest
	public void aDestroyedItemSpillsWhatsInside(GameTestHelper helper) {
		Vec3 pos = helper.absoluteVec(Vec3.atCenterOf(AT));
		ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, full());
		helper.getLevel().addFreshEntity(item);
		item.hurtServer(helper.getLevel(), helper.getLevel().damageSources().cactus(), 100);
		helper.assertItemEntityCountIs(Items.DIAMOND, AT, 3, 5);
		helper.assertItemEntityCountIs(Items.DIAMOND_PICKAXE, AT, 3, 1);
		helper.assertItemEntityNotPresent(Crates.ITEM);
		helper.succeed();
	}

	@GameTest
	public void breakingItClosesItForEveryoneElse(GameTestHelper helper) {
		CrateBlockEntity crate = placed(helper, AT);
		ServerPlayer looking = player(helper, false);
		ServerPlayer mining = player(helper, false);
		looking.openMenu(crate);
		AbstractContainerMenu menu = looking.containerMenu;
		helper.assertTrue(menu.getSlot(0).getItem().is(Items.DIAMOND) && menu.stillValid(looking), "it's open");
		// Picks the diamonds up, and the crate goes while they're on the cursor.
		menu.clicked(0, 0, ContainerInput.PICKUP, looking);
		mining.gameMode.destroyBlock(helper.absolutePos(AT));
		// The server ignores clicks in a menu that isn't valid, and closes it on the player's next tick.
		helper.assertFalse(menu.stillValid(looking), "the screen no longer works");
		looking.doTick();
		helper.assertTrue(looking.containerMenu == looking.inventoryMenu, "it closed");
		int held = looking.getInventory().countItem(Items.DIAMOND);
		ItemContainerContents left = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(Crates.ITEM))
			.findFirst().orElseThrow().get(DataComponents.CONTAINER);
		int inside = left.nonEmptyItemCopyStream().filter(stack -> stack.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
		helper.assertValueEqual(held, 5, "diamonds the player keeps");
		helper.assertValueEqual(inside, 0, "diamonds still in the crate");
		helper.succeed();
	}

	/** Neither box goes into the other through a machine, but anything else does. */
	@GameTest(maxTicks = 100)
	public void machinesCantNestThem(GameTestHelper helper) {
		Block[] boxes = {Crates.BLOCK, Blocks.SHULKER_BOX};
		ItemStack[][] cases = {{new ItemStack(Crates.ITEM), new ItemStack(Items.SHULKER_BOX)}, {new ItemStack(Crates.ITEM)}};
		List<Runnable> checks = new ArrayList<>();
		int x = 0;
		for (int box = 0; box < boxes.length; box++) {
			for (ItemStack nested : cases[box]) {
				// A hopper and a dropper, each over a box. The hopper moves on to the Emerald.
				BlockPos hopper = new BlockPos(x, 2, 0), dropper = new BlockPos(x, 2, 2);
				helper.setBlock(hopper.below(), boxes[box]);
				helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
				Container inHopper = helper.getBlockEntity(hopper, BaseContainerBlockEntity.class);
				inHopper.setItem(0, nested.copy());
				inHopper.setItem(1, new ItemStack(Items.EMERALD));
				helper.setBlock(dropper.below(), boxes[box]);
				helper.setBlock(dropper, Blocks.DROPPER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.DOWN));
				helper.getBlockEntity(dropper, BaseContainerBlockEntity.class).setItem(0, nested.copy());
				helper.setBlock(dropper.above(), Blocks.REDSTONE_BLOCK);
				checks.add(() -> {
					helper.assertContainerContainsSingle(hopper.below(), Items.EMERALD);
					helper.assertContainerContainsSingle(hopper, nested.getItem());
					helper.assertContainerEmpty(dropper.below());
					helper.assertContainerContainsSingle(dropper, nested.getItem());
				});
				x += 2;
			}
			// A crafter that makes a crate throws it on the ground instead.
			BlockPos crafter = new BlockPos(box * 3, 2, 5);
			helper.setBlock(crafter.below(), boxes[box]);
			helper.setBlock(crafter, Blocks.CRAFTER.defaultBlockState().setValue(BlockStateProperties.ORIENTATION, FrontAndTop.DOWN_SOUTH));
			Container grid = helper.getBlockEntity(crafter, BaseContainerBlockEntity.class);
			for (int slot = 0; slot < 9; slot++) {
				grid.setItem(slot, new ItemStack(slot == 4 ? Items.CHEST : Items.WARPED_PLANKS));
			}
			helper.setBlock(crafter.above(), Blocks.REDSTONE_BLOCK);
			checks.add(() -> {
				helper.assertContainerEmpty(crafter);
				helper.assertContainerEmpty(crafter.below());
			});
		}
		helper.runAfterDelay(40, () -> {
			checks.forEach(Runnable::run);
			helper.assertItemEntityCountIs(Crates.ITEM, new BlockPos(2, 2, 5), 8, 2);
			helper.succeed();
		});
	}

	@GameTest
	public void playersCantNestThem(GameTestHelper helper) {
		ServerPlayer player = player(helper, false);
		for (Block box : List.of(Crates.BLOCK, Blocks.SHULKER_BOX)) {
			helper.setBlock(AT, box);
			BaseContainerBlockEntity container = helper.getBlockEntity(AT, BaseContainerBlockEntity.class);
			player.openMenu(container);
			AbstractContainerMenu menu = player.containerMenu;
			int first = container.getContainerSize();
			for (ItemStack nested : List.of(new ItemStack(Crates.ITEM), full(), new ItemStack(Items.SHULKER_BOX))) {
				String what = nested + " into " + box;
				menu.getSlot(first).set(nested.copy());
				menu.clicked(first, 0, ContainerInput.QUICK_MOVE, player);
				helper.assertTrue(container.isEmpty(), "shift-clicking " + what);
				player.getInventory().clearContent();

				player.getInventory().setItem(0, nested.copy());
				menu.clicked(0, 0, ContainerInput.SWAP, player);
				helper.assertTrue(container.isEmpty(), "the 1 key for " + what);
				player.getInventory().clearContent();

				menu.setCarried(nested.copy());
				menu.clicked(0, 0, ContainerInput.PICKUP, player);
				helper.assertTrue(container.isEmpty() && !menu.getCarried().isEmpty(), "clicking " + what);
				menu.setCarried(ItemStack.EMPTY);
			}
			// Bundles go in a Shulker box, so they go in a crate.
			menu.getSlot(first).set(new ItemStack(Items.BUNDLE));
			menu.clicked(first, 0, ContainerInput.QUICK_MOVE, player);
			helper.assertTrue(container.getItem(0).is(Items.BUNDLE), "a Bundle goes into " + box);
			container.clearContent();
			player.closeContainer();
		}
		helper.assertFalse(BundleContents.canItemBeInBundle(new ItemStack(Crates.ITEM)), "a crate doesn't go in a Bundle");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void hoppersEmptyItAndComparatorsReadIt(GameTestHelper helper) {
		BlockPos at = AT.above();
		helper.setBlock(at.east().below(), Blocks.STONE);
		helper.setBlock(at.east(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
		CrateBlockEntity crate = placed(helper, at);
		for (int slot = 0; slot < Crates.SIZE; slot++) {
			crate.setItem(slot, new ItemStack(Items.DIAMOND, 64));
		}
		helper.runAfterDelay(4, () -> {
			helper.assertValueEqual(helper.getBlockEntity(at.east(), ComparatorBlockEntity.class).getOutputSignal(), 15, "a full crate's signal");
			helper.setBlock(at.below(), Blocks.HOPPER);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertContainerContains(at.below(), Items.DIAMOND);
			helper.assertValueEqual(helper.getBlockEntity(at.east(), ComparatorBlockEntity.class).getOutputSignal(), 14, "the signal once it's less than full");
			helper.succeed();
		});
	}

	@GameTest
	public void dispensersPlaceIt(GameTestHelper helper) {
		helper.setBlock(AT.west(), Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		helper.getBlockEntity(AT.west(), BaseContainerBlockEntity.class).setItem(0, full());
		helper.setBlock(AT.west(2), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(8, () -> {
			helper.assertBlockPresent(Crates.BLOCK, AT);
			helper.assertValueEqual(helper.getBlockEntity(AT, CrateBlockEntity.class).getItem(0).getCount(), 5, "diamonds inside");
			helper.assertContainerEmpty(AT.west());
			helper.succeed();
		});
	}

	@GameTest
	public void aGraveKeepsAFullCrate(GameTestHelper helper) {
		BlockPos at = AT.west(2);
		helper.setBlock(at.below(), Blocks.STONE);
		ServerPlayer player = player(helper, false);
		player.getInventory().setItem(4, full());
		player.setHealth(0);
		player.die(helper.getLevel().damageSources().generic());
		GraveBlockEntity grave = helper.getBlockEntity(at, GraveBlockEntity.class);
		// As if the server had restarted.
		var saved = grave.saveWithFullMetadata(helper.getLevel().registryAccess());
		GraveBlockEntity loaded = (GraveBlockEntity) BlockEntity.loadStatic(helper.absolutePos(at), grave.getBlockState(), saved, helper.getLevel().registryAccess());
		helper.assertTrue(loaded.stackCount() == 1 && isFull(loaded.items().getFirst().stack()), "the grave holds the full crate");
		Graves.collect(player, helper.getLevel(), helper.absolutePos(at), grave);
		helper.assertTrue(isFull(player.getInventory().getItem(4)), "it's back in its slot, still full");
		helper.assertEntityNotPresent(EntityTypes.ITEM);
		helper.succeed();
	}

	@GameTest
	public void theCrateSavesWithTheWorld(GameTestHelper helper) {
		CrateBlockEntity crate = placed(helper, AT);
		var saved = crate.saveWithFullMetadata(helper.getLevel().registryAccess());
		var loaded = (CrateBlockEntity) BlockEntity.loadStatic(helper.absolutePos(AT), crate.getBlockState(), saved, helper.getLevel().registryAccess());
		helper.assertTrue(loaded.getItem(0).getCount() == 5 && loaded.getItem(2).is(Items.DIAMOND_PICKAXE), "its items");
		helper.assertValueEqual(loaded.getDisplayName().getString(), "Tools", "its name");
		helper.succeed();
	}

	@GameTest
	public void anAnvilRenamesItAndTheRecipeMakesIt(GameTestHelper helper) {
		ServerPlayer player = player(helper, false);
		AnvilMenu anvil = new AnvilMenu(1, player.getInventory());
		anvil.getSlot(AnvilMenu.INPUT_SLOT).set(full());
		anvil.setItemName("Ores");
		ItemStack renamed = anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem();
		helper.assertValueEqual(renamed.getHoverName().getString(), "Ores", "the new name");
		helper.assertValueEqual(renamed.get(DataComponents.CONTAINER), full().get(DataComponents.CONTAINER), "the contents");

		var w = Items.WARPED_PLANKS;
		ItemStack made = CartTests.craft(helper, 3, 3, w, w, w, w, Items.CHEST, w, w, w, w);
		helper.assertTrue(made.is(Crates.ITEM) && made.getCount() == 1, "8 warped planks round a chest make a crate, got " + made);
		var c = Items.CRIMSON_PLANKS;
		helper.assertTrue(CartTests.craft(helper, 3, 3, c, c, c, c, Items.CHEST, c, c, c, c).isEmpty(), "crimson planks don't");
		helper.succeed();
	}
}
