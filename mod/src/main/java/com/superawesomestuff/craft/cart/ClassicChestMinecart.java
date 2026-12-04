package com.superawesomestuff.craft.cart;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A classic minecart with chest: vanilla's old minecart physics. See {@link ClassicCart}. */
public class ClassicChestMinecart extends MinecartChest implements ClassicCart {
	public ClassicChestMinecart(EntityType<? extends ClassicChestMinecart> type, Level level) {
		super(type, level);
	}

	@Override
	protected Item getDropItem() {
		return Carts.CLASSIC_CHEST_MINECART_ITEM;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(Carts.CLASSIC_CHEST_MINECART_ITEM);
	}
}
