package com.superawesomestuff.craft.cart;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A classic minecart with TNT: vanilla's old minecart physics. See {@link ClassicCart}. */
public class ClassicTntMinecart extends MinecartTNT implements ClassicCart {
	public ClassicTntMinecart(EntityType<? extends ClassicTntMinecart> type, Level level) {
		super(type, level);
	}

	@Override
	protected Item getDropItem() {
		return Carts.CLASSIC_TNT_MINECART_ITEM;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(Carts.CLASSIC_TNT_MINECART_ITEM);
	}
}
