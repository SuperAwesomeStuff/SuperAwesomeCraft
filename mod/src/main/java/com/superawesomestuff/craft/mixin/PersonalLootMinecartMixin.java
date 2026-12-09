package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecartContainer;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Loot chest minecarts (mineshafts) are per player too ({@link PersonalLoot}). */
@Mixin(AbstractMinecartContainer.class)
public abstract class PersonalLootMinecartMixin {
	@Inject(method = "createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",
		at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$ownCopy(int containerId, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
		Object self = this;
		if (player instanceof ServerPlayer serverPlayer && !player.isSpectator() && self instanceof MinecartChest cart && PersonalLoot.isPersonal(cart)) {
			cir.setReturnValue(PersonalLoot.cartMenu(containerId, inventory, serverPlayer, cart));
		}
	}

	@Inject(method = "destroy", at = @At("HEAD"))
	private void superawesomecraft$forget(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if (PersonalLoot.isPersonal((AbstractMinecartContainer) (Object) this)) {
			PersonalLoot.forget((AbstractMinecartContainer) (Object) this);
		}
	}
}
