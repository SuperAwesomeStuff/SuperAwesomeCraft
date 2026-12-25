package com.superawesomestuff.craft.stronghold;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * A zombified piglin of the necromancer's. It either fights, or worships: a worshipper stands in a circle, shaking, and only his
 * shield comes of it. It isn't vanilla's, because those call every zombified piglin nearby to help them.
 */
public class RaisedPiglin extends Zombie {
	/** How long it takes to climb out of the floor. */
	public static final int RISING = 20;
	private static final EntityDataAccessor<Boolean> WORSHIPS = SynchedEntityData.defineId(RaisedPiglin.class, EntityDataSerializers.BOOLEAN);

	public RaisedPiglin(EntityType<? extends RaisedPiglin> type, Level level) {
		super(type, level);
		this.xpReward = 0;
		this.setNoAi(true);
		this.setPersistenceRequired();
	}

	static AttributeSupplier.Builder attributes() {
		return Zombie.createAttributes().add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0).add(Attributes.MOVEMENT_SPEED, 0.27)
			.add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 96);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(WORSHIPS, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(2, new ZombieAttackGoal(this, 1, false));
		this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1));
	}

	public boolean worships() {
		return this.entityData.get(WORSHIPS);
	}

	void worship() {
		this.entityData.set(WORSHIPS, true);
	}

	void arm() {
		this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
		this.setDropChance(EquipmentSlot.MAINHAND, 0);
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide() && !this.worships() && this.isNoAi() && this.tickCount >= RISING) {
			this.setNoAi(false);
		}
	}

	@Override
	public boolean killedEntity(ServerLevel level, net.minecraft.world.entity.LivingEntity entity, DamageSource source) {
		return true;
	}

	@Override
	protected boolean considersEntityAsAlly(Entity other) {
		return HordeMobs.isHorde(other) || super.considersEntityAsAlly(other);
	}

	@Override
	protected boolean convertsInWater() {
		return false;
	}

	@Override
	protected boolean isSunSensitive() {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return this.worships() ? SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT : SoundEvents.ZOMBIFIED_PIGLIN_ANGRY;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ZOMBIFIED_PIGLIN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ZOMBIFIED_PIGLIN_DEATH;
	}
}
