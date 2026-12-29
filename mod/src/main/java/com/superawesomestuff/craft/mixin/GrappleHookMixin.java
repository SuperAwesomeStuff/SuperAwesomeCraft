package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleRider;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.fishing.RodCast;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.FishingRodItem;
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
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The hook's flight and, with Grapple, its anchor. Every bobber flies the arc of {@link RodCast} until it touches water
 * or hooks something, and is vanilla's from then on. A Grapple hook that reaches a block first sticks to it: the server
 * syncs the spot, both sides hold the hook exactly there with no physics so it doesn't wobble, and while it holds the
 * owner takes no fall damage and isn't kicked for floating. Let go of in mid air, it drops loose and is taken back once
 * the owner is grounded.
 */
@Mixin(FishingHook.class)
public abstract class GrappleHookMixin extends Projectile implements GrappleRope {
	@Unique
	private static final EntityDataAccessor<Integer> SUPERAWESOMECRAFT_GRAPPLE = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.INT);
	@Unique
	private static final EntityDataAccessor<Boolean> SUPERAWESOMECRAFT_ANCHORED = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.BOOLEAN);
	/** The anchor, as a block and a spot inside it: floats alone are blocks out far from spawn. */
	@Unique
	private static final EntityDataAccessor<BlockPos> SUPERAWESOMECRAFT_BLOCK = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.BLOCK_POS);
	@Unique
	private static final EntityDataAccessor<Vector3fc> SUPERAWESOMECRAFT_OFFSET = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.VECTOR3);

	@Unique
	private static final EntityDataAccessor<Boolean> SUPERAWESOMECRAFT_LOOSE = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.BOOLEAN);

	@Shadow
	private @Nullable Entity hookedIn;

	/** Touched water, hooked an entity or came loose: it's vanilla's bobber from now on. */
	@Unique
	private boolean superawesomecraft$fishing;
	@Unique
	private boolean superawesomecraft$released;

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
		return this.getEntityData().get(SUPERAWESOMECRAFT_GRAPPLE);
	}

	@Override
	public void superawesomecraft$setGrappleLevel(int level) {
		this.getEntityData().set(SUPERAWESOMECRAFT_GRAPPLE, level);
	}

	@Override
	public boolean superawesomecraft$anchored() {
		return this.getEntityData().get(SUPERAWESOMECRAFT_ANCHORED);
	}

	@Override
	public Vec3 superawesomecraft$anchor() {
		Vector3fc offset = this.getEntityData().get(SUPERAWESOMECRAFT_OFFSET);
		return Vec3.atLowerCornerOf(this.getEntityData().get(SUPERAWESOMECRAFT_BLOCK)).add(offset.x(), offset.y(), offset.z());
	}

	@Override
	public void superawesomecraft$letGo() {
		superawesomecraft$released = true;
		Player owner = this.getPlayerOwner();
		if (owner == null) {
			return;
		}
		((GrappleRider) owner).superawesomecraft$setRoped();
		if (this.level().isClientSide()) {
			return;
		}
		// Wear on letting go, not on sticking: a rod that broke while stuck couldn't be used to let go.
		InteractionHand hand = owner.getMainHandItem().getItem() instanceof FishingRodItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		owner.getItemInHand(hand).hurtAndBreak(1, owner, hand.asEquipmentSlot());
		if (Grapple.grounded(owner)) {
			this.discard();
		} else {
			this.getEntityData().set(SUPERAWESOMECRAFT_ANCHORED, false);
			this.getEntityData().set(SUPERAWESOMECRAFT_LOOSE, true);
			superawesomecraft$comeUnstuck();
		}
	}

	@Override
	public boolean superawesomecraft$loose() {
		return superawesomecraft$released || this.getEntityData().get(SUPERAWESOMECRAFT_LOOSE);
	}

	/** A stuck hook overlaps the block it's in. Clear of it, or it would come to rest on the next block down the wall. */
	@Unique
	private void superawesomecraft$comeUnstuck() {
		for (Direction way : new Direction[] {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
			Vec3 step = new Vec3(way.getStepX(), way.getStepY(), way.getStepZ()).scale(0.21);
			if (this.level().noCollision(this, this.getBoundingBox().move(step))) {
				this.setPos(this.position().add(step));
				return;
			}
		}
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void superawesomecraft$defineRope(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(SUPERAWESOMECRAFT_GRAPPLE, 0);
		builder.define(SUPERAWESOMECRAFT_ANCHORED, false);
		builder.define(SUPERAWESOMECRAFT_BLOCK, BlockPos.ZERO);
		builder.define(SUPERAWESOMECRAFT_OFFSET, new Vector3f());
		builder.define(SUPERAWESOMECRAFT_LOOSE, false);
	}

	@Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$looseHooksNothing(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		// It drops right past its owner, and mustn't catch on them.
		if (superawesomecraft$loose()) {
			cir.setReturnValue(false);
		}
	}

	@ModifyConstant(method = "shouldStopFishing", constant = @Constant(doubleValue = 1024.0))
	private double superawesomecraft$longerLine(double vanilla) {
		double line = RodCast.lineLength(superawesomecraft$grappleLevel());
		return line * line;
	}

	@Inject(method = "getDefaultGravity", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$castGravity(CallbackInfoReturnable<Double> cir) {
		if (!superawesomecraft$fishing) {
			cir.setReturnValue(RodCast.GRAVITY);
		}
	}

	@ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
	private double superawesomecraft$castDrag(double vanilla) {
		return superawesomecraft$fishing ? vanilla : 1.0;
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$beforeTick(CallbackInfo ci) {
		if (superawesomecraft$anchored()) {
			// Held fast: no bobber physics at all, just the synced spot.
			ci.cancel();
			Vec3 anchor = superawesomecraft$anchor();
			this.setPos(anchor);
			this.setOldPos();
			this.setDeltaMovement(Vec3.ZERO);
			if (!this.level().isClientSide()) {
				Player owner = this.getPlayerOwner();
				if (owner == null) {
					this.discard();
				} else if (!this.shouldStopFishing(owner) && owner instanceof ServerPlayer rider) {
					rider.resetFallDistance();
					((ServerGamePacketListenerAccessor) rider.connection).superawesomecraft$setAboveGroundTickCount(0);
				}
			}
			return;
		}
		if (superawesomecraft$loose()) {
			superawesomecraft$fishing = true;
			Player owner = this.getPlayerOwner();
			if (!this.level().isClientSide() && owner != null && Grapple.grounded(owner)) {
				this.discard();
				ci.cancel();
			}
			return;
		}
		superawesomecraft$noticeFishing();
		if (superawesomecraft$fishing || this.level().isClientSide() || superawesomecraft$grappleLevel() == 0) {
			return;
		}
		// Look ahead along this tick's movement, so the hook sticks where it first touches.
		Vec3 from = this.position();
		Vec3 to = from.add(this.getDeltaMovement()).add(0, -RodCast.GRAVITY, 0);
		BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, this));
		if (hit.getType() == HitResult.Type.BLOCK && !this.level().getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
			Direction face = hit.getDirection();
			superawesomecraft$stick(hit.getLocation().add(face.getStepX() * 0.05, face.getStepY() * 0.05, face.getStepZ() * 0.05));
			ci.cancel();
		}
	}

	/** Sticks a hook that the look-ahead missed but that ran into something anyway. */
	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$afterTick(CallbackInfo ci) {
		if (this.level().isClientSide() || superawesomecraft$grappleLevel() == 0 || this.isRemoved()) {
			return;
		}
		superawesomecraft$noticeFishing();
		if (!superawesomecraft$fishing && (this.onGround() || this.horizontalCollision || this.verticalCollision)) {
			superawesomecraft$stick(this.position());
		}
	}

	@Unique
	private void superawesomecraft$noticeFishing() {
		if (hookedIn != null || this.level().getFluidState(this.blockPosition()).is(FluidTags.WATER)) {
			superawesomecraft$fishing = true;
		}
	}

	@Unique
	private void superawesomecraft$stick(Vec3 at) {
		BlockPos block = BlockPos.containing(at);
		this.getEntityData().set(SUPERAWESOMECRAFT_BLOCK, block);
		this.getEntityData().set(SUPERAWESOMECRAFT_OFFSET,
			new Vector3f((float) (at.x - block.getX()), (float) (at.y - block.getY()), (float) (at.z - block.getZ())));
		this.getEntityData().set(SUPERAWESOMECRAFT_ANCHORED, true);
		// The synced spot, so the hook doesn't shift by the rounding on its next tick.
		this.setPos(superawesomecraft$anchor());
		this.setDeltaMovement(Vec3.ZERO);
		Player owner = this.getPlayerOwner();
		if (owner != null) {
			PlaytestLog.count(owner, "grapple_hooks", 1);
		}
	}
}
