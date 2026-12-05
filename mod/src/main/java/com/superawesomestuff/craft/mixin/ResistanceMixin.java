package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.superawesomestuff.craft.beacon.Resistance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Resistance multiplies (docs/season-1/beacons/README.md#effects): each level takes 20% off the damage still left, so no
 * level reaches immunity. Swaps vanilla's {@code damage * (25 - 5 * level) / 25} for {@link Resistance#damageAfter}; the
 * stats for damage resisted still work from the result.
 */
@Mixin(LivingEntity.class)
public abstract class ResistanceMixin {
	@WrapOperation(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F", ordinal = 0))
	private float superawesomecraft$multiply(float resisted, float zero, Operation<Float> original, @Local(argsOnly = true) float damage) {
		MobEffectInstance resistance = ((LivingEntity) (Object) this).getEffect(MobEffects.RESISTANCE);
		if (resistance == null) {
			return original.call(resisted, zero);
		}
		return Resistance.damageAfter(damage, resistance.getAmplifier() + 1);
	}
}
