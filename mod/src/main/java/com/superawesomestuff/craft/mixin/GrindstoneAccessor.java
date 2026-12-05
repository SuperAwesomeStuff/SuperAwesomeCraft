package com.superawesomestuff.craft.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GrindstoneMenu.class)
public interface GrindstoneAccessor {
	@Accessor("repairSlots")
	Container superawesomecraft$repairSlots();
}
