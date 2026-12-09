package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A loot chest minecart only takes damage from a sneaking player, so nobody loses its loot for everyone by accident. */
@Mixin(VehicleEntity.class)
public abstract class PersonalLootVehicleMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$protect(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
		if (PersonalLoot.isPersonal((VehicleEntity) (Object) this) && !PersonalLoot.mayBreak(source)) {
			if (source.getEntity() instanceof ServerPlayer player) {
				player.sendOverlayMessage(Component.translatable("superawesomecraft.loot.sneak_to_break"));
			}
			cir.setReturnValue(false);
		}
	}
}
