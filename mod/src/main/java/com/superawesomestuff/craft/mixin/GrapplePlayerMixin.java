package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleRider;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The player's side of the Grapple rope: the {@link GrappleRider} memory, and what the rope replaces while it holds: the
 * Elytra, sneaking at edges and the server's own falling.
 */
@Mixin(Player.class)
public abstract class GrapplePlayerMixin implements GrappleRider {
	@Unique
	private boolean superawesomecraft$roped;

	@Override
	public boolean superawesomecraft$roped() {
		return superawesomecraft$roped;
	}

	@Override
	public void superawesomecraft$setRoped() {
		superawesomecraft$roped = true;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$rememberTheRope(CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (GrappleRope.holding(player.fishing) != null) {
			superawesomecraft$roped = true;
		} else if (superawesomecraft$roped && Grapple.grounded(player)) {
			superawesomecraft$roped = false;
		}
	}

	/** A hook that sticks while they glide ends the glide: the rope swings them instead. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void superawesomecraft$swingInsteadOfGliding(CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (player.isFallFlying() && GrappleRope.holding(player.fishing) != null) {
			player.stopFallFlying();
		}
	}

	/** Jump winches the rope, so pressing it while the rope holds mustn't open an Elytra too. */
	@Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$stayOnTheRope(CallbackInfoReturnable<Boolean> cir) {
		if (GrappleRope.holding(((Player) (Object) this).fishing) != null) {
			cir.setReturnValue(false);
		}
	}

	/**
	 * Sneak lets out rope, so while they hang it mustn't also keep them from moving out over an edge, as it does on the
	 * ground. Vanilla does that up to a step above the ground too, and the server would refuse the move. What counts here
	 * is what's right under their feet, which is the same on both sides.
	 */
	@Inject(method = "isStayingOnGroundSurface", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$lowerPastEdges(CallbackInfoReturnable<Boolean> cir) {
		Player player = (Player) (Object) this;
		if (GrappleRope.holding(player.fishing) != null && player.level().noCollision(player, player.getBoundingBox().move(0, -0.001, 0))) {
			cir.setReturnValue(false);
		}
	}

	/**
	 * Each tick the server lets its copy of a player fall a bit, and puts it back where the client last said. What it met
	 * on the way sticks: it takes a player on the rope to have landed, or to have room to stand up, and refuses their next
	 * move. So it doesn't fall while the rope holds. Its speed still fades, because a hit that knocks them back adds to it.
	 */
	@Inject(method = "travel", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$hang(CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && GrappleRope.holding(player.fishing) != null) {
			player.setDeltaMovement(player.getDeltaMovement().scale(0.91));
			ci.cancel();
		}
	}
}
