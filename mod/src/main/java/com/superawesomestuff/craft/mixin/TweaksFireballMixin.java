package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Ghast fireballs don't break blocks (docs/season-1/tweaks.md). They still explode, hurt what they hit and start fires as
 * in vanilla (fire follows the mobGriefing game rule), so fights stay the same.
 */
@Mixin(LargeFireball.class)
public abstract class TweaksFireballMixin {
	@WrapOperation(method = "explode", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)V"))
	private void superawesomecraft$noGrief(Level level, Entity source, double x, double y, double z, float power, boolean fire,
		Level.ExplosionInteraction interaction, Operation<Void> original) {
		original.call(level, source, x, y, z, power, fire, Level.ExplosionInteraction.NONE);
	}
}
