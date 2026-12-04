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
import org.joml.Vector3f;
import org.joml.Vector3fc;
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
 * The hook side of {@link Grapple}. A Grapple rod casts like any fishing rod (same speed, same arc), and the server
 * sticks the hook to the first block it touches; touching water first leaves it a normal bobber, so fishing works. The
 * spot it stuck at is synced, and both sides hold the hook exactly there with no physics, so it doesn't wobble. While it
 * holds, the server keeps the owner from fall damage and the floating kick, and lets go when they jump.
 */
@Mixin(FishingHook.class)
public abstract class GrappleHookMixin extends Projectile implements GrappleRope {
	@Unique
	private static final EntityDataAccessor<Boolean> SUPERAWESOMECRAFT_ANCHORED = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.BOOLEAN);
	@Unique
	private static final EntityDataAccessor<Vector3fc> SUPERAWESOMECRAFT_ANCHOR = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.VECTOR3);

	@Shadow
	private @Nullable Entity hookedIn;

	/** The Grapple level, or -1 while not yet known (a client copy works it out on its first tick). */
	@Unique
	private int superawesomecraft$grapple = -1;
	/** Touched water or hooked a mob: it's a normal bobber from now on. */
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

	@Shadow
	private boolean shouldStopFishing(Player owner) {
		throw new AssertionError();
	}

	@Override
	public int superawesomecraft$grappleLevel() {
		return Math.max(superawesomecraft$grapple, 0);
	}

	@Override
	public boolean superawesomecraft$anchored() {
		return this.getEntityData().get(SUPERAWESOMECRAFT_ANCHORED);
	}

	@Override
	public Vec3 superawesomecraft$anchor() {
		Vector3fc at = this.getEntityData().get(SUPERAWESOMECRAFT_ANCHOR);
		return new Vec3(at.x(), at.y(), at.z());
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void superawesomecraft$defineAnchor(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(SUPERAWESOMECRAFT_ANCHORED, false);
		builder.define(SUPERAWESOMECRAFT_ANCHOR, new Vector3f());
	}

	@Inject(method = "<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V", at = @At("TAIL"))
	private void superawesomecraft$cast(Player player, Level level, int luck, int lureSpeed, CallbackInfo ci) {
		superawesomecraft$grapple = Grapple.level(player);
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$beforeTick(CallbackInfo ci) {
		Player owner = this.getPlayerOwner();
		if (superawesomecraft$grapple < 0 && owner != null) {
			superawesomecraft$grapple = Grapple.level(owner);
		}
		if (superawesomecraft$grapple <= 0 || superawesomecraft$fishing) {
			return;
		}
		if (superawesomecraft$anchored()) {
			// Held fast: no bobber physics at all, just the synced spot.
			ci.cancel();
			Vec3 anchor = superawesomecraft$anchor();
			this.setPos(anchor);
			this.setOldPos();
			this.setDeltaMovement(Vec3.ZERO);
			if (!this.level().isClientSide()) {
				if (owner == null) {
					this.discard();
				} else if (!this.shouldStopFishing(owner)) {
					superawesomecraft$hold(owner);
				}
			}
			return;
		}
		// Look ahead along this tick's movement, so the hook sticks where it first touches.
		if (!this.level().isClientSide() && hookedIn == null) {
			Vec3 from = this.position();
			Vec3 to = from.add(this.getDeltaMovement());
			BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, this));
			if (hit.getType() == HitResult.Type.BLOCK) {
				if (this.level().getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
					superawesomecraft$fishing = true;
				} else {
					Direction face = hit.getDirection();
					superawesomecraft$stick(hit.getLocation().add(face.getStepX() * 0.05, face.getStepY() * 0.05, face.getStepZ() * 0.05));
					ci.cancel();
				}
			}
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$afterTick(CallbackInfo ci) {
		if (this.level().isClientSide() || superawesomecraft$grapple <= 0 || superawesomecraft$fishing || this.isRemoved() || superawesomecraft$anchored()) {
			return;
		}
		if (this.level().getFluidState(this.blockPosition()).is(FluidTags.WATER) || hookedIn != null) {
			superawesomecraft$fishing = true;
		} else if (this.onGround() || this.horizontalCollision || this.verticalCollision) {
			superawesomecraft$stick(this.position());
		}
	}

	@Unique
	private void superawesomecraft$stick(Vec3 at) {
		this.setPos(at);
		this.setDeltaMovement(Vec3.ZERO);
		this.setNoGravity(true);
		this.getEntityData().set(SUPERAWESOMECRAFT_ANCHOR, new Vector3f((float) at.x, (float) at.y, (float) at.z));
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

	/** While the rope holds: no fall damage or floating kick for the owner, and a fresh jump lets go. */
	@Unique
	private void superawesomecraft$hold(Player player) {
		if (!(player instanceof ServerPlayer owner)) {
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

	/** The rope may be let out past vanilla's 32 blocks without the line snapping. */
	@ModifyConstant(method = "shouldStopFishing", constant = @Constant(doubleValue = 1024.0))
	private double superawesomecraft$longerLine(double original) {
		if (superawesomecraft$grapple > 0) {
			double reach = Grapple.RANGE[Grapple.clampLevel(superawesomecraft$grapple)] + 8;
			return Math.max(original, reach * reach);
		}
		return original;
	}
}
