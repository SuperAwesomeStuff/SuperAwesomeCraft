package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.Grapple;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The hook side of {@link Grapple}: cast from a Grapple rod, the hook flies straight and fast, sticks to the first block
 * it touches, and reeling in pulls the owner to it. Touching water first turns it back into a normal bobber, so fishing
 * works. Runs on both sides; the client works out the level from the rod its owner holds.
 */
@Mixin(FishingHook.class)
public abstract class GrappleHookMixin extends Projectile {
	@Shadow
	private @Nullable Entity hookedIn;

	/** The Grapple level, or -1 while not yet known (a client copy works it out on its first tick). */
	@Unique
	private int superawesomecraft$grapple = -1;
	/** Where the hook stuck, or null while flying. */
	@Unique
	private @Nullable Vec3 superawesomecraft$anchor;
	/** The hook's flight speed, kept up every tick (no gravity, no drag). */
	@Unique
	private @Nullable Vec3 superawesomecraft$flight;
	/** Where it was cast from. */
	@Unique
	private @Nullable Vec3 superawesomecraft$start;
	/** Touched water: it's a normal bobber from now on. */
	@Unique
	private boolean superawesomecraft$fishing;

	protected GrappleHookMixin(EntityType<? extends Projectile> type, Level level) {
		super(type, level);
	}

	@Shadow
	public abstract @Nullable Player getPlayerOwner();

	@Inject(method = "<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V", at = @At("TAIL"))
	private void superawesomecraft$cast(Player player, Level level, int luck, int lureSpeed, CallbackInfo ci) {
		superawesomecraft$grapple = Grapple.level(player);
		if (superawesomecraft$grapple > 0) {
			Vec3 aim = player.getViewVector(1.0F);
			superawesomecraft$flight = aim.scale(Grapple.HOOK_SPEED[superawesomecraft$grapple]);
			superawesomecraft$start = this.position();
			this.setDeltaMovement(superawesomecraft$flight);
		}
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void superawesomecraft$beforeTick(CallbackInfo ci) {
		if (superawesomecraft$grapple < 0) {
			Player owner = this.getPlayerOwner();
			if (owner != null) {
				superawesomecraft$grapple = Grapple.level(owner);
				superawesomecraft$start = this.position();
				Vec3 movement = this.getDeltaMovement();
				superawesomecraft$flight = superawesomecraft$grapple > 0 && movement.lengthSqr() > 1e-6
					? movement.normalize().scale(Grapple.HOOK_SPEED[superawesomecraft$grapple]) : null;
			}
		}
		// Look ahead along this tick's flight: at this speed vanilla's own hit check can slip past a block's edge.
		if (superawesomecraft$grapple > 0 && !superawesomecraft$fishing && superawesomecraft$anchor == null && superawesomecraft$flight != null
			&& hookedIn == null) {
			Vec3 from = this.position();
			BlockHitResult hit = this.level().clip(new ClipContext(from, from.add(superawesomecraft$flight), ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, this));
			if (hit.getType() == HitResult.Type.BLOCK && this.level().getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
				// Water first: drop in at the surface and slow to a normal bobber, so it fishes instead of skipping across.
				superawesomecraft$fishing = true;
				this.setPos(hit.getLocation());
				this.setDeltaMovement(superawesomecraft$flight.scale(0.1));
			} else if (hit.getType() == HitResult.Type.BLOCK) {
				Direction face = hit.getDirection();
				superawesomecraft$stick(hit.getLocation().add(face.getStepX() * 0.1, face.getStepY() * 0.1, face.getStepZ() * 0.1));
			}
		}
	}

	@Unique
	private void superawesomecraft$stick(Vec3 at) {
		superawesomecraft$anchor = at;
		this.setPos(at);
		this.setDeltaMovement(Vec3.ZERO);
		this.setNoGravity(true);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$afterTick(CallbackInfo ci) {
		if (superawesomecraft$grapple <= 0 || superawesomecraft$fishing || this.isRemoved()) {
			return;
		}
		if (superawesomecraft$anchor != null) {
			this.setPos(superawesomecraft$anchor);
			this.setDeltaMovement(Vec3.ZERO);
			return;
		}
		if (this.level().getFluidState(this.blockPosition()).is(FluidTags.WATER) || hookedIn != null) {
			superawesomecraft$fishing = true;
			return;
		}
		if (this.onGround() || this.horizontalCollision || this.verticalCollision) {
			superawesomecraft$stick(this.position());
			return;
		}
		if (superawesomecraft$start != null && this.position().distanceTo(superawesomecraft$start) > Grapple.RANGE[superawesomecraft$grapple]) {
			// Out of reach: drop like a normal bobber.
			superawesomecraft$fishing = true;
			return;
		}
		if (superawesomecraft$flight != null) {
			this.setDeltaMovement(superawesomecraft$flight);
		}
	}

	/** A Grapple hook may be further away than vanilla's 32 blocks without the line snapping. */
	@ModifyConstant(method = "shouldStopFishing", constant = @Constant(doubleValue = 1024.0))
	private double superawesomecraft$longerLine(double original) {
		if (superawesomecraft$grapple > 0) {
			double reach = Grapple.RANGE[superawesomecraft$grapple] + 8;
			return Math.max(original, reach * reach);
		}
		return original;
	}

	@Inject(method = "retrieve", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$pull(ItemStack rod, CallbackInfoReturnable<Integer> cir) {
		Player owner = this.getPlayerOwner();
		if (superawesomecraft$anchor != null && owner != null && !this.level().isClientSide()) {
			Grapple.pullPlayer(owner, superawesomecraft$anchor, superawesomecraft$grapple);
			this.discard();
			cir.setReturnValue(1);
		}
	}
}
