package com.superawesomestuff.craft.enchanting;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;

/**
 * The Season 1 enchanting table. Slots: the item, and three material slots the player fills from their inventory to pay for
 * the selected enchantment. An enchanted book in a material slot takes one of its enchantments straight up to the book's
 * level instead, and that enchantment comes off the book. Actions arrive as menu button ids: {@code action * 1000 + argument}.
 */
public class SlotEnchantingMenu extends AbstractContainerMenu {
	public static final int ITEM_SLOT = 0;
	public static final int FIRST_MATERIAL_SLOT = 1;
	public static final int LAST_MATERIAL_SLOT = 3;
	private static final int TABLE_SLOTS = 4;

	public static final int ACTION_ADD = 0;
	public static final int ACTION_REMOVE = 1;
	public static final int ACTION_UPGRADE = 3;
	/** Selecting an enchantment or upgrade moves what it costs from the inventory into the material slots. */
	public static final int ACTION_FILL_ENCHANTMENT = 4;
	public static final int ACTION_FILL_UPGRADE = 5;
	/** The same for taking an enchantment off: only curses cost anything. */
	public static final int ACTION_FILL_REMOVE = 6;

	public static final int ITEM_X = 29;
	public static final int ITEM_Y = 49;
	public static final int MATERIAL_X = 11;
	public static final int MATERIAL_Y = 81;
	public static final int MATERIAL_GAP = 18;
	public static final int INVENTORY_X = 47;
	public static final int INVENTORY_Y = 140;

	private final Container table = new SimpleContainer(TABLE_SLOTS) {
		@Override
		public void setChanged() {
			super.setChanged();
			SlotEnchantingMenu.this.slotsChanged(this);
		}
	};
	private final ContainerLevelAccess access;
	/** Bookshelves around the table, worked out on the server and synced to the screen. */
	private final net.minecraft.world.inventory.DataSlot shelves;
	private final net.minecraft.world.inventory.DataSlot blazingShelves;

	public SlotEnchantingMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public SlotEnchantingMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
		super(ModMenus.SLOT_ENCHANTING, containerId);
		this.access = access;
		this.shelves = this.addDataSlot(aroundTheTable(access, EnchantRules::countShelves));
		this.blazingShelves = this.addDataSlot(aroundTheTable(access, EnchantRules::countBlazingShelves));
		this.addSlot(new Slot(this.table, ITEM_SLOT, ITEM_X, ITEM_Y, Slot.Section.INPUT) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return canEnchant(stack);
			}
		});
		for (int i = 0; i <= LAST_MATERIAL_SLOT - FIRST_MATERIAL_SLOT; i++) {
			this.addSlot(new Slot(this.table, FIRST_MATERIAL_SLOT + i, MATERIAL_X + i * MATERIAL_GAP, MATERIAL_Y, Slot.Section.SECOND_INPUT));
		}
		this.addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
	}

	private static net.minecraft.world.inventory.DataSlot aroundTheTable(ContainerLevelAccess access,
		java.util.function.BiFunction<net.minecraft.world.level.Level, net.minecraft.core.BlockPos, Integer> count) {
		return access == ContainerLevelAccess.NULL ? net.minecraft.world.inventory.DataSlot.standalone() : new net.minecraft.world.inventory.DataSlot() {
			@Override
			public int get() {
				return access.evaluate(count, 0);
			}

			@Override
			public void set(int value) {
			}
		};
	}

	/** Tools, weapons and armour go in the item slot. Books don't: they're used from a material slot. */
	public static boolean canEnchant(ItemStack stack) {
		return !stack.is(Items.BOOK) && !stack.is(Items.ENCHANTED_BOOK)
			&& (stack.isDamageableItem() || stack.has(DataComponents.ENCHANTABLE));
	}

	public static int button(int action, int argument) {
		return action * 1000 + argument;
	}

	/** Bookshelves powering the table (0 to {@link EnchantRules#MAX_SHELVES}). */
	public int shelves() {
		return this.shelves.get();
	}

	/** Blazing Bookshelves powering the table. They're in {@link #shelves()} too. */
	public int blazingShelves() {
		return this.blazingShelves.get();
	}

	/** Sets the bookshelves of a menu with no table behind it (tests): how many, and how many of those are Blazing. */
	public void setShelves(int shelves, int blazing) {
		this.shelves.set(shelves);
		this.blazingShelves.set(blazing);
	}

	/**
	 * Bookshelves the next level of {@code enchantment} needs, or 0 if this table has enough (or a book in the material
	 * slots pays for it: found books skip the check).
	 */
	public int missingShelves(Holder<Enchantment> enchantment) {
		if (this.bookSlot(enchantment) >= 0) {
			return 0;
		}
		int next = EnchantRules.enchantments(this.item()).getLevel(enchantment) + 1;
		int needed = EnchantRules.requiredShelves(enchantment, next);
		return this.shelves() >= needed ? 0 : needed;
	}

	/** As {@link #missingShelves}, for the Blazing Bookshelves among them. */
	public int missingBlazingShelves(Holder<Enchantment> enchantment) {
		if (this.bookSlot(enchantment) >= 0) {
			return 0;
		}
		int next = EnchantRules.enchantments(this.item()).getLevel(enchantment) + 1;
		int needed = EnchantRules.requiredBlazingShelves(enchantment, next);
		return this.blazingShelves() >= needed ? 0 : needed;
	}

	/** Whether the table has the bookshelves for the next level of {@code enchantment}. */
	public boolean hasShelvesFor(Holder<Enchantment> enchantment) {
		return this.missingShelves(enchantment) == 0 && this.missingBlazingShelves(enchantment) == 0;
	}

	public ItemStack item() {
		return this.table.getItem(ITEM_SLOT);
	}

	/** How many of {@code cost} sit in the material slots. */
	public int materialCount(Cost cost) {
		return Payment.count(this.table, FIRST_MATERIAL_SLOT, LAST_MATERIAL_SLOT, cost);
	}

	// Books

	/**
	 * The material slot holding the best book for {@code enchantment}, or -1. A book takes the enchantment straight up to
	 * the book's level, so it only counts if that's higher than the item's current level.
	 */
	public int bookSlot(Holder<Enchantment> enchantment) {
		int current = EnchantRules.enchantments(this.item()).getLevel(enchantment);
		int best = -1;
		int bestLevel = current;
		for (int i = FIRST_MATERIAL_SLOT; i <= LAST_MATERIAL_SLOT; i++) {
			ItemStack stack = this.table.getItem(i);
			int level = stack.is(Items.ENCHANTED_BOOK)
				? stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(enchantment) : 0;
			if (level > bestLevel) {
				best = i;
				bestLevel = level;
			}
		}
		return best;
	}

	/** The level a book in the material slots would take {@code enchantment} to, or 0 if there's no usable book. */
	public int bookTarget(Holder<Enchantment> enchantment) {
		int slot = this.bookSlot(enchantment);
		if (slot < 0) {
			return 0;
		}
		int level = this.table.getItem(slot).getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(enchantment);
		return Math.min(level, enchantment.value().getMaxLevel());
	}

	/** What adding {@code enchantment} costs right now. A book pays for every level it adds. */
	public List<Cost> addCosts(Holder<Enchantment> enchantment, EnchantRules.Check check) {
		return this.bookSlot(enchantment) >= 0 ? List.of() : check.costs();
	}

	/** Takes {@code enchantment} off the book in {@code slot}. A book with nothing left becomes a plain Book. */
	private void spendBook(int slot, Holder<Enchantment> enchantment) {
		ItemStack book = this.table.getItem(slot);
		ItemEnchantments.Mutable left = new ItemEnchantments.Mutable(
			book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY));
		left.removeIf(enchantment::equals);
		ItemEnchantments rest = left.toImmutable();
		if (rest.isEmpty()) {
			this.table.setItem(slot, book.transmuteCopy(Items.BOOK));
		} else {
			book.set(DataComponents.STORED_ENCHANTMENTS, rest);
		}
	}

	public boolean canPay(Player player, List<Cost> costs) {
		return Payment.canAfford(player, this.table, FIRST_MATERIAL_SLOT, LAST_MATERIAL_SLOT, costs);
	}

	@Override
	public boolean clickMenuButton(Player player, int buttonId) {
		int action = buttonId / 1000;
		int argument = buttonId % 1000;
		ItemStack item = this.item();
		Registry<Enchantment> registry = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

		if (action == ACTION_FILL_ENCHANTMENT || action == ACTION_FILL_UPGRADE || action == ACTION_FILL_REMOVE) {
			List<Cost> wanted = this.fillCosts(action, argument, registry);
			if (wanted == null || wanted.isEmpty() || player.hasInfiniteMaterials() || this.canPay(player, wanted)) {
				return false;
			}
			if (!player.level().isClientSide()) {
				this.fill(player, wanted);
			}
			return true;
		}

		EnchantRules.Check check;
		List<Cost> costs;
		Runnable apply;
		String event;
		JsonObject details = new JsonObject();
		switch (action) {
			case ACTION_ADD, ACTION_REMOVE -> {
				Optional<? extends Holder<Enchantment>> holder = registry.get(argument);
				if (holder.isEmpty()) {
					return false;
				}
				Holder<Enchantment> enchantment = holder.get();
				if (action == ACTION_ADD) {
					check = EnchantRules.checkAddLevel(item, enchantment);
					costs = this.addCosts(enchantment, check);
					int bookSlot = this.bookSlot(enchantment);
					int target = this.bookTarget(enchantment);
					int from = EnchantRules.enchantments(item).getLevel(enchantment);
					event = "enchant";
					details.addProperty("enchantment", String.valueOf(EnchantRules.id(enchantment)));
					details.addProperty("from", from);
					details.addProperty("to", bookSlot >= 0 ? target : from + 1);
					details.addProperty("via", bookSlot >= 0 ? "book" : "materials");
					apply = () -> {
						if (bookSlot >= 0) {
							this.spendBook(bookSlot, enchantment);
							EnchantRules.setLevel(item, enchantment, target);
						} else {
							EnchantRules.addLevel(item, enchantment);
						}
					};
				} else {
					check = EnchantRules.checkRemove(item, enchantment);
					costs = check.costs();
					event = "unenchant";
					details.addProperty("enchantment", String.valueOf(EnchantRules.id(enchantment)));
					details.addProperty("from", EnchantRules.enchantments(item).getLevel(enchantment));
					apply = () -> EnchantRules.remove(item, enchantment);
				}
			}
			case ACTION_UPGRADE -> {
				if (argument < 0 || argument >= SlotUpgrade.values().length) {
					return false;
				}
				SlotUpgrade upgrade = SlotUpgrade.values()[argument];
				check = EnchantRules.checkUpgrade(item, upgrade);
				costs = check.costs();
				event = "slot_upgrade";
				details.addProperty("upgrade", upgrade.key());
				apply = () -> EnchantRules.applyUpgrade(item, upgrade);
			}
			default -> {
				return false;
			}
		}

		if (!check.ok() || !this.canPay(player, costs)) {
			return false;
		}
		if (action == ACTION_ADD && !this.hasShelvesFor(registry.get(argument).get())) {
			return false;
		}
		if (player.level().isClientSide()) {
			return true;
		}
		Payment.take(player, this.table, FIRST_MATERIAL_SLOT, LAST_MATERIAL_SLOT, costs);
		apply.run();
		this.record(player, event, details, costs);
		this.table.setChanged();
		this.broadcastChanges();
		this.access.execute((level, pos) -> level.playSound(
			null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F
		));
		return true;
	}

	/** What a fill action should put in the material slots. Null or empty if there's nothing to pay for. */
	private @Nullable List<Cost> fillCosts(int action, int argument, Registry<Enchantment> registry) {
		ItemStack item = this.item();
		if (action != ACTION_FILL_UPGRADE) {
			Optional<? extends Holder<Enchantment>> holder = registry.get(argument);
			if (holder.isEmpty()) {
				return null;
			}
			if (action == ACTION_FILL_REMOVE) {
				return EnchantRules.checkRemove(item, holder.get()).costs();
			}
			EnchantRules.Check check = EnchantRules.checkAddLevel(item, holder.get());
			return check.ok() ? this.addCosts(holder.get(), check) : null;
		}
		if (argument < 0 || argument >= SlotUpgrade.values().length) {
			return null;
		}
		EnchantRules.Check check = EnchantRules.checkUpgrade(item, SlotUpgrade.values()[argument]);
		return check.ok() ? check.costs() : null;
	}

	/**
	 * Moves what {@code costs} needs from the player's inventory into the material slots, as far as it has it and the slots
	 * hold it. What's in the slots goes back to the inventory first, except enchanted books, so stacks don't end up split.
	 */
	private void fill(Player player, List<Cost> costs) {
		net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
		for (int slot = FIRST_MATERIAL_SLOT; slot <= LAST_MATERIAL_SLOT; slot++) {
			ItemStack stack = this.table.getItem(slot);
			if (!stack.isEmpty() && !stack.is(Items.ENCHANTED_BOOK)) {
				ItemStack back = stack.copy();
				if (inventory.add(back) && back.isEmpty()) {
					this.table.setItem(slot, ItemStack.EMPTY);
				} else {
					stack.setCount(back.getCount());
				}
			}
		}
		for (Cost cost : costs) {
			int missing = cost.count() - this.materialCount(cost);
			for (int i = 0; i < net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE && missing > 0; i++) {
				ItemStack source = inventory.getItem(i);
				if (!cost.matches(source)) {
					continue;
				}
				for (int slot = FIRST_MATERIAL_SLOT; slot <= LAST_MATERIAL_SLOT && missing > 0 && !source.isEmpty(); slot++) {
					ItemStack target = this.table.getItem(slot);
					if (target.isEmpty()) {
						int moved = Math.min(missing, Math.min(source.getCount(), source.getMaxStackSize()));
						this.table.setItem(slot, source.split(moved));
						missing -= moved;
					} else if (ItemStack.isSameItemSameComponents(target, source)) {
						int moved = Math.min(missing, Math.min(source.getCount(), target.getMaxStackSize() - target.getCount()));
						if (moved > 0) {
							target.grow(moved);
							source.shrink(moved);
							missing -= moved;
						}
					}
				}
			}
		}
		inventory.setChanged();
		this.table.setChanged();
		this.broadcastChanges();
	}

	/** Writes what was just done at the table, what it cost and the item afterwards to the playtest log. */
	private void record(Player player, String event, JsonObject details, List<Cost> costs) {
		JsonArray paid = new JsonArray();
		for (Cost cost : costs) {
			JsonObject json = new JsonObject();
			json.addProperty("item", cost.tag() != null ? "#" + cost.tag().location() : BuiltInRegistries.ITEM.getKey(cost.display()).toString());
			json.addProperty("count", cost.count());
			paid.add(json);
		}
		details.add("cost", paid);
		if (player.hasInfiniteMaterials()) {
			details.addProperty("creative", true);
		}
		details.add("item", PlaytestLog.item(this.item()));
		PlaytestLog.event(player, event, details);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.access.execute((level, pos) -> this.clearContainer(player, this.table));
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(this.access, player, Blocks.ENCHANTING_TABLE);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (slot == null || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		int inventoryEnd = this.slots.size();
		if (slotIndex < TABLE_SLOTS) {
			if (!this.moveItemStackTo(stack, TABLE_SLOTS, inventoryEnd, true)) {
				return ItemStack.EMPTY;
			}
		} else if (canEnchant(stack) && !this.slots.get(ITEM_SLOT).hasItem()) {
			this.slots.get(ITEM_SLOT).setByPlayer(stack.split(1));
		} else if (!this.moveItemStackTo(stack, FIRST_MATERIAL_SLOT, LAST_MATERIAL_SLOT + 1, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		if (stack.getCount() == original.getCount()) {
			return ItemStack.EMPTY;
		}
		slot.onTake(player, stack);
		return original;
	}
}
