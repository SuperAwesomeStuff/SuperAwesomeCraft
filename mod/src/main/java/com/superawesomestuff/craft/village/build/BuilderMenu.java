package com.superawesomestuff.craft.village.build;

import com.superawesomestuff.craft.village.Talking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The Builder's screen (docs/season-1/villages/README.md#the-builder): a slot in his own inventory for a blueprint. A
 * placed blueprint there becomes his plan: its ghost shows to everyone nearby and the screen lists what it needs and
 * anything in the way. Start sets him to work, and the blueprint can come back out. Close the screen with it still in
 * his slot and he throws it back to you; a plan he hadn't started goes with it.
 */
public class BuilderMenu extends AbstractContainerMenu {
	public static final int SLOT_X = 136;
	public static final int SLOT_Y = 92;
	public static final int INVENTORY_X = 108;
	public static final int INVENTORY_Y = 124;

	private final int builderId;
	private final @Nullable Villager builder;

	/** On the client: the slot's contents are synced like any container's. */
	public BuilderMenu(int containerId, Inventory inventory, Integer builderId) {
		this(containerId, inventory, builderId, null, new SimpleContainer(1));
	}

	/** On the server: the slot is the Builder's own. */
	public BuilderMenu(int containerId, Inventory inventory, Villager builder) {
		this(containerId, inventory, builder.getId(), builder, new SimpleContainer(1) {
			/** True while the slot is being filled from him, which isn't a change. */
			private boolean loading = true;

			{
				this.setItem(0, Builders.blueprintOf(builder).copy());
				this.loading = false;
			}

			@Override
			public void setChanged() {
				super.setChanged();
				if (!this.loading) {
					Builders.setBlueprint(builder, this.getItem(0).copy());
				}
			}
		});
	}

	private BuilderMenu(int containerId, Inventory inventory, int builderId, @Nullable Villager builder, Container slot) {
		super(Builders.BUILDER_MENU, containerId);
		this.builderId = builderId;
		this.builder = builder;
		this.addSlot(new Slot(slot, 0, SLOT_X, SLOT_Y, Slot.Section.INPUT) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(Blueprints.BLUEPRINT);
			}

			@Override
			public Identifier getNoItemIcon() {
				return Blueprints.EMPTY_SLOT;
			}
		});
		this.addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
	}

	public int builderId() {
		return this.builderId;
	}

	/** Puts a changed blueprint (a started plan takes its placement off) back in the slot, for everyone to see. */
	void replaceBlueprint(ItemStack stack) {
		this.slots.get(0).set(stack);
		this.broadcastChanges();
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (this.builder != null && player instanceof ServerPlayer serverPlayer) {
			Talking.stop(this.builder, serverPlayer);
			// Closing his screen, he throws the blueprint back: a plan that hasn't started goes with it.
			ItemStack blueprint = Builders.blueprintOf(this.builder);
			if (!blueprint.isEmpty()) {
				Builders.setBlueprint(this.builder, ItemStack.EMPTY);
				net.minecraft.world.entity.ai.behavior.BehaviorUtils.throwItem(this.builder, blueprint, player.position());
			}
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return this.builder == null || this.builder.isAlive() && Builders.isBuilder(this.builder)
			&& player.distanceToSqr(this.builder) <= Talking.RANGE * Talking.RANGE;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot from = this.slots.get(index);
		if (from == null || !from.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = from.getItem();
		ItemStack original = stack.copy();
		if (index == 0) {
			if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!stack.is(Blueprints.BLUEPRINT) || !this.moveItemStackTo(stack, 0, 1, false)) {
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
