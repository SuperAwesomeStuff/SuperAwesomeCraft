package com.superawesomestuff.craft.stronghold;

import java.util.Comparator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A piglin under the necromancer's command. It fights like vanilla's, but gold means nothing to it. */
public class HordePiglin extends Piglin {
	private static final double SIGHT = 60;

	/** Where it keeps watch, if it does. */
	private @Nullable Vec3 post;
	private int aiming;

	public HordePiglin(EntityType<? extends HordePiglin> type, Level level) {
		super(type, level);
		this.xpReward = 0;
		this.setImmuneToZombification(true);
		this.setCanPickUpLoot(false);
		this.setPersistenceRequired();
	}

	static AttributeSupplier.Builder attributes() {
		return Piglin.createAttributes().add(Attributes.FOLLOW_RANGE, 96);
	}

	void arm(boolean crossbow) {
		this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(crossbow ? Items.CROSSBOW : Items.GOLDEN_SWORD));
		this.setDropChance(EquipmentSlot.MAINHAND, 0);
	}

	/** Piglins attack whoever angered them before they look at what anyone wears. */
	void hunt(LivingEntity target) {
		this.getBrain().setMemory(MemoryModuleType.ANGRY_AT, target.getUUID());
	}

	/** Stays here and shoots at whoever it sees, from much further away than piglins do. Nothing can knock it off. */
	void keepWatch(@Nullable Vec3 post) {
		this.post = post;
		this.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(post == null ? 0 : 1);
		this.getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(post == null ? 0 : 1);
	}

	/** Not any more once the floor is gone from under it. */
	public boolean keepsWatch() {
		return this.post != null;
	}

	@Override
	public boolean isPushable() {
		return this.post == null && super.isPushable();
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (this.post != null) {
			if (HordeFight.floor(level, this.post, 0, 0) == null) {
				this.keepWatch(null);
				this.stopUsingItem();
				this.setChargingCrossbow(false);
			} else if (this.distanceToSqr(this.post) > 0.01) {
				this.snapTo(this.post.x, this.post.y, this.post.z, this.getYRot(), this.getXRot());
				this.setDeltaMovement(Vec3.ZERO);
			}
		}
		if (this.post == null) {
			super.customServerAiStep(level);
		} else {
			this.watch(level);
		}
		if ((this.tickCount + this.getId()) % 30 == 0) {
			level.sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getEyeY() + 0.4, this.getZ(), 1, 0.2, 0.1, 0.2, 0);
		}
	}

	/** Its brain would send it after them, so this takes the brain's place. */
	private void watch(ServerLevel level) {
		ServerPlayer seen = level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.closerThan(this, SIGHT) && this.hasLineOfSight(p))
			.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		if (seen != null) {
			this.getLookControl().setLookAt(seen, 30, 60);
		}
		ItemStack crossbow = this.getMainHandItem();
		if (!CrossbowItem.isCharged(crossbow)) {
			if (!this.isUsingItem()) {
				this.startUsingItem(InteractionHand.MAIN_HAND);
				this.setChargingCrossbow(true);
			} else if (this.getTicksUsingItem() >= CrossbowItem.getChargeDuration(crossbow, this)) {
				this.releaseUsingItem();
				this.setChargingCrossbow(false);
				this.aiming = 25 + this.random.nextInt(25);
			}
		} else if (seen == null) {
			this.aiming = Math.max(this.aiming, 15);
		} else if (--this.aiming <= 0) {
			crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
			AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), 1, crossbow);
			Vec3 way = seen.getEyePosition().add(0, -0.4, 0).subtract(arrow.position());
			double far = way.horizontalDistance();
			// High enough to make up for what it falls on the way.
			arrow.shoot(way.x, way.y + far * far * 0.0075, way.z, 2, 2.5F);
			level.addFreshEntity(arrow);
			this.playSound(SoundEvents.CROSSBOW_SHOOT, 2, 0.9F);
		}
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		return InteractionResult.PASS;
	}

	@Override
	public boolean wantsToPickUp(ServerLevel level, ItemStack stack) {
		return false;
	}

	@Override
	protected boolean canHunt() {
		return false;
	}

	@Override
	protected boolean considersEntityAsAlly(Entity other) {
		return HordeMobs.isHorde(other) || super.considersEntityAsAlly(other);
	}
}
