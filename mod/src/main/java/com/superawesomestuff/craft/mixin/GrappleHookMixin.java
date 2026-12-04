package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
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

/**
 * The hook side of {@link Grapple}. Cast from a Grapple rod, the hook flies straight and fast and the server sticks it
 * to the first block it reaches; touching water first turns it back into a normal bobber, so fishing works. While it
 * holds, the server keeps the owner from taking fall damage or being kicked for floating, and lets go when they jump.
 */
@Mixin(FishingHook.class)
public abstract class GrappleHookMixin extends Projectile implements GrappleRope {
	@Unique
	private static final EntityDataAccessor<Boolean> SUPERAWESOMECRAFT_ANCHORED = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.BOOLEAN);

	@Shadow
	private @Nullable Entity hookedIn;
	@Shadow
	private int life;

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
	/** Whether the owner was holding jump last tick, so only a fresh press lets go. */
	@Unique
	private boolean superawesomecraft$jumpHeld = true;

	protected GrappleHookMixin(EntityType<? extends Projectile> type, Level level) {
		super(type, level);
	}

	@Shadow
	public abstract @Nullable Player getPlayerOwner();

	@Override
	public int superawesomecraft$grappleLevel() {
		return Math.max(superawesomecraft$grapple, 0);
	}

	@Override
	public boolean superawesomecraft$anchored() {
		return this.getEntityData().get(SUPERAWESOMECRAFT_ANCHORED);
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void superawesomecraft$defineAnchored(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(SUPERAWESOMECRAFT_ANCHORED, false);
	}

	@Inject(method = "<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V", at = @At("TAIL"))
	private void superawesomecraft$cast(Player player, Level level, int luck, int lureSpeed, CallbackInfo ci) {
		superawesomecraft$grapple = Grapple.level(player);
		if (superawesomecraft$grapple > 0) {
			superawesomecraft$flight = player.getViewVector(1.0F).scale(Grapple.HOOK_SPEED[superawesomecraft$grapple]);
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
		if (!this.level().isClientSide() && superawesomecraft$grapple > 0 && !superawesomecraft$fishing && superawesomecraft$anchor == null
			&& superawesomecraft$flight != null && hookedIn == null) {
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
		this.getEntityData().set(SUPERAWESOMECRAFT_ANCHORED, true);
		Player owner = this.getPlayerOwner();
		if (owner != null) {
			superawesomecraft$jumpHeld = true;
			PlaytestLog.count(owner, "grapple_hooks", 1);
			// Each hold wears the rod a little, like a reel in.
			InteractionHand hand = owner.getMainHandItem().is(Items.FISHING_ROD) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
			owner.getItemInHand(hand).hurtAndBreak(1, owner, hand.asEquipmentSlot());
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$afterTick(CallbackInfo ci) {
		if (superawesomecraft$grapple <= 0 || superawesomecraft$fishing || this.isRemoved()) {
			return;
		}
		if (this.level().isClientSide()) {
			// The server says where the hook is; a stuck one just stays put between updates.
			if (superawesomecraft$anchored()) {
				this.setDeltaMovement(Vec3.ZERO);
			} else if (superawesomecraft$flight != null && hookedIn == null && !this.level().getFluidState(this.blockPosition()).is(FluidTags.WATER)) {
				this.setDeltaMovement(superawesomecraft$flight);
			}
			return;
		}
		if (superawesomecraft$anchor != null) {
			this.setPos(superawesomecraft$anchor);
			this.setDeltaMovement(Vec3.ZERO);
			this.life = 0;
			superawesomecraft$hold();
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

	/** While the rope holds: no fall damage or floating kick for the owner, and a fresh jump lets go. */
	@Unique
	private void superawesomecraft$hold() {
		if (!(this.getPlayerOwner() instanceof ServerPlayer owner)) {
			return;
		}
		boolean jump = owner.getLastClientInput().jump();
		if (jump && !superawesomecraft$jumpHeld) {
			this.discard();
			return;
		}
		superawesomecraft$jumpHeld = jump;
		owner.resetFallDistance();
		((ServerGamePacketListenerAccessor) owner.connection).superawesomecraft$setAboveGroundTickCount(0);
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
}
