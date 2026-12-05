package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.tweaks.Tweaks;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Concrete powder or dirt thrown into a water cauldron turns into concrete or mud, checked once a second (docs/season-1/tweaks.md). */
@Mixin(ItemEntity.class)
public abstract class TweaksCauldronMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$cauldron(CallbackInfo ci) {
		ItemEntity self = (ItemEntity) (Object) this;
		if (self.level().isClientSide() || self.isRemoved() || self.tickCount % 20 != 0
			|| !self.level().getBlockState(self.blockPosition()).is(Blocks.WATER_CAULDRON)) {
			return;
		}
		ItemStack stack = self.getItem();
		Item result = Tweaks.cauldronResult(stack.getItem());
		if (result != null) {
			self.setItem(new ItemStack(result, stack.getCount()));
		}
	}
}
