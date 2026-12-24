package com.superawesomestuff.craft.village.build;

import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Builder's Bench (docs/season-1/villages/README.md#the-builder), laid out like a villager's trade screen and
 * working like a stonecutter: a blueprint goes in, picking a building from the list shows the drawn blueprint in the
 * output, and taking it uses up the one that went in. The bench keeps nothing.
 */
public class BenchMenu extends AbstractContainerMenu {
	public static final int INPUT = 0;
	public static final int OUTPUT = 1;
	public static final int INPUT_X = 136;
	public static final int OUTPUT_X = 220;
	public static final int SLOT_Y = 92;
	public static final int INVENTORY_X = 108;
	public static final int INVENTORY_Y = 124;

	private final List<BuilderScreenSync.Entry> catalogue;
	private final ContainerLevelAccess access;
	private final Level level;
	/** The picked building, as an index into the catalogue, or -1. */
	private final DataSlot selected = DataSlot.standalone();
	private final Container input = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			BenchMenu.this.slotsChanged(this);
		}
	};
	private final Container output = new SimpleContainer(1);
	private long lastSound;

	/** On the client: the catalogue comes with the screen. */
	public BenchMenu(int containerId, Inventory inventory, List<BuilderScreenSync.Entry> catalogue) {
		this(containerId, inventory, ContainerLevelAccess.NULL, catalogue);
	}

	public BenchMenu(int containerId, Inventory inventory, ContainerLevelAccess access, List<BuilderScreenSync.Entry> catalogue) {
		super(Builders.BENCH_MENU, containerId);
		this.access = access;
		this.catalogue = catalogue;
		this.level = inventory.player.level();
		this.selected.set(-1);
		this.addSlot(new Slot(this.input, 0, INPUT_X, SLOT_Y, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(Blueprints.BLUEPRINT);
			}

			@Override
			public Identifier getNoItemIcon() {
				return Blueprints.EMPTY_SLOT;
			}
		});
		this.addSlot(new Slot(this.output, 0, OUTPUT_X, SLOT_Y, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}

			@Override
			public void onTake(Player player, ItemStack carried) {
				BenchMenu.this.input.removeItem(0, 1);
				BenchMenu.this.updateOutput();
				BenchMenu.this.access.execute((level, pos) -> {
					if (BenchMenu.this.lastSound != level.getGameTime()) {
						level.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.0F);
						BenchMenu.this.lastSound = level.getGameTime();
					}
				});
				super.onTake(player, carried);
			}
		});
		this.addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		this.addDataSlot(this.selected);
	}

	public List<BuilderScreenSync.Entry> catalogue() {
		return this.catalogue;
	}

	/** The picked building's index in the catalogue, or -1. */
	public int selected() {
		return this.selected.get();
	}

	public ItemStack blueprint() {
		return this.input.getItem(0);
	}

	@Override
	public boolean clickMenuButton(Player player, int index) {
		if (index < 0 || index >= this.catalogue.size()) {
			return false;
		}
		this.selected.set(index);
		this.updateOutput();
		return true;
	}

	@Override
	public void slotsChanged(Container container) {
		super.slotsChanged(container);
		if (container == this.input) {
			this.updateOutput();
		}
	}

	/** The drawn blueprint: a copy of the one in the input with the picked building on it. Worked out on the server. */
	private void updateOutput() {
		if (!(this.level instanceof ServerLevel server)) {
			return;
		}
		ItemStack in = this.input.getItem(0);
		int index = this.selected.get();
		BuildingCatalogue.Building building = index < 0 || index >= this.catalogue.size() ? null
			: BuildingCatalogue.get(server.getServer(), Identifier.parse(this.catalogue.get(index).id()));
		if (in.isEmpty() || building == null) {
			this.output.setItem(0, ItemStack.EMPTY);
		} else {
			ItemStack drawn = in.copyWithCount(1);
			Blueprints.choose(drawn, building);
			this.output.setItem(0, drawn);
		}
		this.broadcastChanges();
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.output.setItem(0, ItemStack.EMPTY);
		this.access.execute((level, pos) -> this.clearContainer(player, this.input));
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(this.access, player, Builders.BENCH);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot from = this.slots.get(index);
		if (from == null || !from.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = from.getItem();
		ItemStack original = stack.copy();
		if (index == OUTPUT) {
			if (!this.moveItemStackTo(stack, 2, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
			from.onTake(player, original);
			return original;
		}
		if (index == INPUT) {
			if (!this.moveItemStackTo(stack, 2, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!stack.is(Blueprints.BLUEPRINT) || !this.moveItemStackTo(stack, INPUT, INPUT + 1, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			from.setByPlayer(ItemStack.EMPTY);
		} else {
			from.setChanged();
		}
		return original;
	}
}
