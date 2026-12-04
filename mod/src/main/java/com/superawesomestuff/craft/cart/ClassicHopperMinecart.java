package com.superawesomestuff.craft.cart;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A classic minecart with hopper: vanilla's old minecart physics. See {@link ClassicCart}. */
public class ClassicHopperMinecart extends MinecartHopper implements ClassicCart {
	public ClassicHopperMinecart(EntityType<? extends ClassicHopperMinecart> type, Level level) {
		super(type, level);
	}

	@Override
	protected Item getDropItem() {
		return Carts.CLASSIC_HOPPER_MINECART_ITEM;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(Carts.CLASSIC_HOPPER_MINECART_ITEM);
	}
}
