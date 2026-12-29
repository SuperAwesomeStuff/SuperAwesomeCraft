package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleLine;
import com.superawesomestuff.craft.enchanting.GrappleRider;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.fishing.RodCast;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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
 * owner takes no fall damage and isn't kicked for floating.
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
	private static final EntityDataAccessor<List<Vec3>> SUPERAWESOMECRAFT_CORNERS = SynchedEntityData.defineId(FishingHook.class, Grapple.CORNERS);
	/** The size of the box around a stuck hook that has to touch a block. A hook under a roof hangs 0.25 below it. */
	@Unique
	private static final double SUPERAWESOMECRAFT_GRIP = 0.6;

	@Shadow
	private @Nullable Entity hookedIn;

	/** Touched water or hooked an entity: it's vanilla's bobber from now on. */
	@Unique
	private boolean superawesomecraft$fishing;
	@Unique
	private boolean superawesomecraft$released;

	/** Where a Grapple hook has flown, the line's first shape. */
	@Unique
	private final List<Vec3> superawesomecraft$flight = new ArrayList<>();
	/** This side's line, once it has moved one. */
	@Unique
	private @Nullable GrappleLine superawesomecraft$line;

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
	public List<Vec3> superawesomecraft$corners() {
		return superawesomecraft$line != null ? superawesomecraft$line.corners() : this.getEntityData().get(SUPERAWESOMECRAFT_CORNERS);
	}

	@Override
	public GrappleLine superawesomecraft$moveLine(Vec3 hold) {
		if (superawesomecraft$line == null) {
			superawesomecraft$line = GrappleLine.along(this.level(), superawesomecraft$anchor(), superawesomecraft$flight, hold);
		} else {
			superawesomecraft$line.moveTo(this.level(), hold);
		}
		return superawesomecraft$line;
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
		this.discard();
	}

	@Override
	public boolean superawesomecraft$released() {
		return superawesomecraft$released;
	}

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void superawesomecraft$defineRope(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(SUPERAWESOMECRAFT_GRAPPLE, 0);
		builder.define(SUPERAWESOMECRAFT_ANCHORED, false);
		builder.define(SUPERAWESOMECRAFT_BLOCK, BlockPos.ZERO);
		builder.define(SUPERAWESOMECRAFT_OFFSET, new Vector3f());
		builder.define(SUPERAWESOMECRAFT_CORNERS, List.of());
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
				} else if (this.level().noBlockCollision(this, AABB.ofSize(anchor, SUPERAWESOMECRAFT_GRIP, SUPERAWESOMECRAFT_GRIP, SUPERAWESOMECRAFT_GRIP))) {
					// The block it stuck to is gone.
					superawesomecraft$letGo();
				} else if (!this.shouldStopFishing(owner) && owner instanceof ServerPlayer rider) {
					GrappleLine line = superawesomecraft$moveLine(rider.position().add(0, Grapple.HOLD_HEIGHT, 0));
					this.getEntityData().set(SUPERAWESOMECRAFT_CORNERS, line.corners());
					rider.resetFallDistance();
					((ServerGamePacketListenerAccessor) rider.connection).superawesomecraft$setAboveGroundTickCount(0);
				}
			}
			return;
		}
		superawesomecraft$noticeFishing();
		if (superawesomecraft$fishing || superawesomecraft$grappleLevel() == 0) {
			return;
		}
		superawesomecraft$flight.add(this.position());
		if (this.level().isClientSide()) {
			return;
		}
		if (ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity).getType() == HitResult.Type.ENTITY) {
			// Something to hook in front of any block: vanilla's tick does that.
			return;
		}
		// Look ahead along this tick's movement, so the hook sticks where it first touches.
		Vec3 from = this.position();
		Vec3 to = from.add(this.getDeltaMovement()).add(0, -RodCast.GRAVITY, 0);
		BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, this));
		if (hit.getType() == HitResult.Type.BLOCK && !this.level().getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
			Direction face = hit.getDirection();
			// Right next to a block the clip starts inside it, and says any face. The hook is still clear of it there.
			superawesomecraft$stick(hit.isInside() ? from : hit.getLocation().add(face.getStepX() * 0.05, face.getStepY() * 0.05, face.getStepZ() * 0.05));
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
