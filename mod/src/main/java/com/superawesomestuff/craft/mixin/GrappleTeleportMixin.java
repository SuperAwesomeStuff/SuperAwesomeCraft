package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.GrappleRope;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A teleport lets go of the Grapple rope, which would otherwise pull the player straight back. It lets go first, so
 * their client hears the hook is gone before it hears where they are.
 */
@Mixin(ServerPlayer.class)
public abstract class GrappleTeleportMixin {
	/** Getting off a mount is a teleport too, of a block or two, and keeps the rope. */
	@Unique
	private static final double SUPERAWESOMECRAFT_DISMOUNT = 3;

	/** Ender Pearls, portals, commands and our own teleports. */
	@Inject(method = "teleport", at = @At("HEAD"))
	private void superawesomecraft$letGoToTeleport(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
		superawesomecraft$letGo();
	}

	/** Chorus Fruit. */
	@Inject(method = "teleportTo(DDD)V", at = @At("HEAD"))
	private void superawesomecraft$letGoToMove(double x, double y, double z, CallbackInfo ci) {
		if (((ServerPlayer) (Object) this).distanceToSqr(x, y, z) > SUPERAWESOMECRAFT_DISMOUNT * SUPERAWESOMECRAFT_DISMOUNT) {
			superawesomecraft$letGo();
		}
	}

	@Unique
	private void superawesomecraft$letGo() {
		GrappleRope rope = GrappleRope.holding(((ServerPlayer) (Object) this).fishing);
		if (rope != null) {
			rope.superawesomecraft$letGo();
		}
	}
}
