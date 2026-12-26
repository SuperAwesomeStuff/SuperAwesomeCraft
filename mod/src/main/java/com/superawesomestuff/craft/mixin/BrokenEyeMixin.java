package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.stronghold.StrongholdItems;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** An Eye of Nether that breaks tells clients which item it was, in a number vanilla leaves at 0. {@code BrokenEyePiecesMixin} reads it. */
@Mixin(EyeOfEnder.class)
public abstract class BrokenEyeMixin {
	@Shadow
	public abstract ItemStack getItem();

	@ModifyArg(method = "tick", index = 2, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;levelEvent(ILnet/minecraft/core/BlockPos;I)V"))
	private int superawesomecraft$whichEye(int data) {
		return this.getItem().is(StrongholdItems.EYE_OF_NETHER) ? Item.getId(StrongholdItems.EYE_OF_NETHER) : data;
	}
}
