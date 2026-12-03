package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.grave.Graves;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Graves (docs/season-1/graves/README.md): just before vanilla drops a dead player's inventory, move it into a grave.
 * Runs after the loot table (so a head from Beheading stays on the ground for the killer) and before vanilla destroys
 * Curse of Vanishing items, which {@link Graves#onDeath} leaves behind for it.
 */
@Mixin(LivingEntity.class)
public class GraveDeathMixin {
	@Inject(method = "dropAllDeathLoot", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;dropEquipment(Lnet/minecraft/server/level/ServerLevel;)V"))
	private void superawesomecraft$fillGrave(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player) {
			Graves.onDeath(player, source);
		}
	}
}
