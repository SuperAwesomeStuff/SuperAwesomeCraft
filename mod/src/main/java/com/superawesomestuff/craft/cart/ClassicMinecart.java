package com.superawesomestuff.craft.cart;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A classic minecart: vanilla's old minecart physics. See {@link ClassicCart}. */
public class ClassicMinecart extends Minecart implements ClassicCart {
	public ClassicMinecart(EntityType<? extends ClassicMinecart> type, Level level) {
		super(type, level);
	}

	@Override
	protected Item getDropItem() {
		return Carts.CLASSIC_MINECART_ITEM;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(Carts.CLASSIC_MINECART_ITEM);
	}
}
