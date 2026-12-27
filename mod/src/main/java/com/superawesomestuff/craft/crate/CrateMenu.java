package com.superawesomestuff.craft.crate;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.inventory.Slot;

/** One row of a chest, with slots that refuse crates and Shulker boxes. */
public class CrateMenu extends ChestMenu {
	/** On the client, where the server fills it in. */
	CrateMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(Crates.SIZE));
	}

	CrateMenu(int containerId, Inventory inventory, Container crate) {
		super(Crates.MENU, containerId, inventory, crate, 1);
	}

	/** ChestMenu's constructor adds its slots through here. */
	@Override
	protected Slot addSlot(Slot slot) {
		return super.addSlot(slot.getSection() == Slot.Section.CONTAINER
			? new ShulkerBoxSlot(slot.container, slot.getContainerSlot(), slot.x, slot.y)
			: slot);
	}
}
