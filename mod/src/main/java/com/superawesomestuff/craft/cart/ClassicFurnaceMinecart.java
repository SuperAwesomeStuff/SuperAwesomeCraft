package com.superawesomestuff.craft.cart;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartFurnace;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A classic minecart with furnace: vanilla's old minecart physics. See {@link ClassicCart}. */
public class ClassicFurnaceMinecart extends MinecartFurnace implements ClassicCart {
	public ClassicFurnaceMinecart(EntityType<? extends ClassicFurnaceMinecart> type, Level level) {
		super(type, level);
	}

	@Override
	protected Item getDropItem() {
		return Carts.CLASSIC_FURNACE_MINECART_ITEM;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(Carts.CLASSIC_FURNACE_MINECART_ITEM);
	}
}
