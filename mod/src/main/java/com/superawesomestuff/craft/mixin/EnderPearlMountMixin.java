package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.mount.MountTeleport;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An Ender Pearl brings the thrower's mount (docs/season-1/getting-around/README.md#horses-donkeys-and-mules). */
@Mixin(ThrownEnderpearl.class)
public abstract class EnderPearlMountMixin {
	@WrapOperation(method = "onHit", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerPlayer;teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;"))
	private ServerPlayer superawesomecraft$bringMount(ServerPlayer player, TeleportTransition to, Operation<ServerPlayer> original) {
		return MountTeleport.teleport(player, to) ? player : original.call(player, to);
	}
}
