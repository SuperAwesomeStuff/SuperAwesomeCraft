package com.superawesomestuff.craft.nether;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla's furnace, with vanilla's recipes, fuel and screen. Only the speed is different. */
public class NetherFurnaceBlockEntity extends AbstractFurnaceBlockEntity {
	/**
	 * 1.5, and a little more because vanilla rounds cooking times up. At exactly 1.5 an item would take 134 ticks, and a
	 * coal's 1,600 ticks would run out during the twelfth. This makes it 133.
	 */
	private static final float SPEED = 1.504F;

	public NetherFurnaceBlockEntity(BlockPos pos, BlockState state) {
		super(NetherFurnace.BLOCK_ENTITY, pos, state, RecipeType.SMELTING);
	}

	@Override
	protected float getSpeedMultiplier(ServerLevel level, ItemStack fuel) {
		return super.getSpeedMultiplier(level, fuel) * SPEED;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.superawesomecraft.nether_furnace");
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new FurnaceMenu(containerId, inventory, this, this.dataAccess);
	}
}
