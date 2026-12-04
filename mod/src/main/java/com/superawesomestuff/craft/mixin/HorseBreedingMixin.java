package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.mount.MountStats;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Horse, donkey and mule breeding and the floor (docs/season-1/getting-around/README.md#horses-donkeys-and-mules):
 * plain carrots and apples breed, foals vary more and never fall under the floor, and mounts saved before the floor
 * existed are lifted to it when they load.
 */
@Mixin(AbstractHorse.class)
public abstract class HorseBreedingMixin {
	@Unique
	private boolean superawesomecraft$fellInLove;

	@Inject(method = "handleEating", at = @At("HEAD"))
	private void superawesomecraft$plainFoodBreeds(Player player, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		AbstractHorse self = (AbstractHorse) (Object) this;
		superawesomecraft$fellInLove = false;
		if (MountStats.applies(self) && (stack.is(Items.CARROT) || stack.is(Items.APPLE)) && !self.level().isClientSide()
			&& self.isTamed() && self.getAge() == 0 && !self.isInLove()) {
			self.setInLove(player);
			superawesomecraft$fellInLove = true;
		}
	}

	@Inject(method = "handleEating", at = @At("RETURN"), cancellable = true)
	private void superawesomecraft$plainFoodUsed(Player player, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (superawesomecraft$fellInLove) {
			superawesomecraft$fellInLove = false;
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "setOffspringAttributes", at = @At("TAIL"))
	private void superawesomecraft$breed(AgeableMob partner, AbstractHorse baby, CallbackInfo ci) {
		AbstractHorse self = (AbstractHorse) (Object) this;
		if (MountStats.applies(baby)) {
			MountStats.breed(self, partner, baby, self.getRandom());
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void superawesomecraft$liftOnLoad(ValueInput input, CallbackInfo ci) {
		AbstractHorse self = (AbstractHorse) (Object) this;
		if (MountStats.applies(self)) {
			MountStats.lift(self);
		}
	}
}
