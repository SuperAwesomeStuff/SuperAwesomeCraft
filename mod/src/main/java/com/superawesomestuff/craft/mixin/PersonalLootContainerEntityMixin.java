package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nothing but a player opening it unpacks a loot chest minecart's shared loot table ({@link PersonalLoot}). */
@Mixin(ContainerEntity.class)
public interface PersonalLootContainerEntityMixin {
	@Inject(method = "unpackChestVehicleLootTable", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$keepLootTable(@Nullable Player player, CallbackInfo ci) {
		if (player == null && this instanceof Entity entity && PersonalLoot.isPersonal(entity)) {
			ci.cancel();
		}
	}
}
