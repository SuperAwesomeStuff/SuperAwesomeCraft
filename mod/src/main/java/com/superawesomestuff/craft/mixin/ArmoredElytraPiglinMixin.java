package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A gold chestplate inside an armored Elytra still keeps Piglins calm, as in the Armored Elytra mod (MIT). */
@Mixin(PiglinAi.class)
public abstract class ArmoredElytraPiglinMixin {
	@Inject(method = "isWearingSafeArmor(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private static void superawesomecraft$goldInside(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
		if (ArmoredElytra.chestplate(entity.getItemBySlot(EquipmentSlot.CHEST)).is(ItemTags.PIGLIN_SAFE_ARMOR)) {
			cir.setReturnValue(true);
		}
	}
}
