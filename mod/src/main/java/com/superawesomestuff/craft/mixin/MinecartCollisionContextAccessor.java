package com.superawesomestuff.craft.mixin;

import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.shapes.MinecartCollisionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MinecartCollisionContext.class)
public interface MinecartCollisionContextAccessor {
	@Invoker("<init>")
	static MinecartCollisionContext superawesomecraft$create(AbstractMinecart minecart, boolean alwaysStandOnFluid) {
		throw new AssertionError();
	}
}
